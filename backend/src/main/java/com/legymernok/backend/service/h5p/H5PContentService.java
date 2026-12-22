package com.legymernok.backend.service.h5p;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.legymernok.backend.dto.h5p.H5PContentResponse;
import com.legymernok.backend.dto.h5p.SaveH5PContentRequest;
import com.legymernok.backend.exception.InvalidRequestException;
import com.legymernok.backend.exception.ResourceNotFoundException;
import com.legymernok.backend.model.cadet.Cadet;
import com.legymernok.backend.model.h5p.H5PContent;
import com.legymernok.backend.model.mission.Mission;
import com.legymernok.backend.model.mission.MissionType;
import com.legymernok.backend.repository.cadet.CadetRepository;
import com.legymernok.backend.repository.h5p.H5PContentRepository;
import com.legymernok.backend.repository.h5p.H5PSessionRepository;
import com.legymernok.backend.repository.mission.MissionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * H5P-missziók tartalmának kezelése: import, export, szerkesztői olvasás és mentés.
 * Minden művelet a {@link H5PPermissions} szerinti owner/any jogot ellenőrzi.
 *
 * <p>Fájl ↔ DB konzisztencia: az import új {@code storageKey}-be ír; a régi mappa csak a commit után,
 * az új mappa visszagörgetéskor törlődik. Misszió-törléskor a fájlok szintén csak commit után.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class H5PContentService {

    private static final int MAX_ECHOED_NAME = 100;

    private final H5PContentRepository contentRepository;
    private final MissionRepository missionRepository;
    private final CadetRepository cadetRepository;
    private final H5PPackageService packageService;
    private final H5PStorageService storageService;
    private final H5PNativeTypeRegistry nativeTypeRegistry;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;
    private final H5PSessionRepository sessionRepository;
    private final com.legymernok.backend.service.h5p.scoring.H5PScorerRegistry scorerRegistry;
    private final H5PLibraryService libraryService;

    /** Streamelt export: a hívó a {@code writer}-rel írja a zipet a válaszba. */
    public record ExportedPackage(String filename, ExportWriter writer) {}

    @FunctionalInterface
    public interface ExportWriter {
        void writeTo(OutputStream out) throws IOException;
    }

    /**
     * Szándékosan NEM egyetlen tranzakció: a (akár 50 MB-os) csomag beolvasása közben nem tartunk
     * nyitva DB-kapcsolatot. 1) jogellenőrzés, 2) beolvasás új tároló mappába, 3) rövid írási tranzakció.
     */
    public H5PContentResponse importPackage(UUID missionId, InputStream packageStream) {
        transactionTemplate.executeWithoutResult(status ->
                H5PPermissions.requireImport(getCurrentAuthenticatedUser(), loadH5PMission(missionId)));

        UUID newStorageKey = UUID.randomUUID();
        H5PPackageService.ParsedPackage parsed;
        try {
            parsed = packageService.parse(packageStream, storageService.sinkFor(newStorageKey));
            requireSupported(parsed);
            validateForPlayer(parsed.mainLibrary(), readJson(parsed.contentJson()));
        } catch (RuntimeException e) {
            storageService.deleteContent(newStorageKey);
            throw e;
        }

        try {
            return transactionTemplate.execute(status -> {
                Cadet currentUser = getCurrentAuthenticatedUser();
                Mission mission = loadH5PMission(missionId);
                H5PPermissions.requireImport(currentUser, mission);

                H5PContent content = contentRepository.findByMissionIdForUpdate(missionId)
                        .orElseGet(() -> H5PContent.builder().mission(mission).build());
                UUID oldStorageKey = content.getStorageKey();
                content.setMainLibrary(parsed.mainLibrary());
                content.setMajorVersion(parsed.majorVersion());
                content.setMinorVersion(parsed.minorVersion());
                content.setTitle(parsed.title());
                content.setContentJson(parsed.contentJson());
                content.setH5pJson(parsed.h5pJson());
                content.setStorageKey(newStorageKey);
                H5PContent saved = contentRepository.saveAndFlush(content);
                // A félbehagyott lépésenkénti kitöltések a régi tartalomhoz tartoznak.
                sessionRepository.deleteAllByMissionId(missionId);

                afterCompletion(committed -> {
                    if (!committed) {
                        storageService.deleteContent(newStorageKey);
                    } else if (oldStorageKey != null) {
                        storageService.deleteContent(oldStorageKey);
                    }
                });
                log.info("H5P package imported for mission {} by '{}' ({} {}.{}, {} media files)",
                        missionId, currentUser.getUsername(), parsed.mainLibrary(),
                        parsed.majorVersion(), parsed.minorVersion(), parsed.mediaFiles().size());
                return toResponse(saved);
            });
        } catch (RuntimeException e) {
            // Sikeres commit után nincs kivétel; minden más esetben az új mappa felesleges
            // (idempotens: a rollback-szinkronizáció már törölhette).
            storageService.deleteContent(newStorageKey);
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public ExportedPackage exportPackage(UUID missionId) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        Mission mission = loadH5PMission(missionId);
        H5PPermissions.requireExport(currentUser, mission);

        H5PContent content = contentRepository.findByMissionId(missionId)
                .orElseThrow(() -> new ResourceNotFoundException("H5PContent", "missionId", missionId));
        String h5pJson = content.getH5pJson();
        String contentJson = content.getContentJson();
        UUID storageKey = content.getStorageKey();
        List<String> mediaFiles = storageService.listContentFiles(storageKey);
        return new ExportedPackage("mission-" + missionId + ".h5p",
                out -> packageService.write(out, h5pJson, contentJson, mediaFiles,
                        path -> storageService.openContentFile(storageKey, path)));
    }

    @Transactional(readOnly = true)
    public H5PContentResponse getForEditor(UUID missionId) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        Mission mission = loadH5PMission(missionId);
        H5PPermissions.requireEdit(currentUser, mission);

        H5PContent content = contentRepository.findByMissionId(missionId)
                .orElseThrow(() -> new ResourceNotFoundException("H5PContent", "missionId", missionId));
        return toResponse(content);
    }

    @Transactional
    public H5PContentResponse saveContent(UUID missionId, SaveH5PContentRequest request) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        Mission mission = loadH5PMission(missionId);
        H5PPermissions.requireEdit(currentUser, mission);

        H5PNativeTypeRegistry.LibraryVersion version = nativeTypeRegistry.getVersion(request.getMainLibrary())
                .orElseThrow(() -> new InvalidRequestException("Ez a H5P-típus nem támogatott: "
                        + truncate(request.getMainLibrary())));
        if (!request.getContent().isObject()) {
            throw new InvalidRequestException("A H5P-tartalomnak JSON objektumnak kell lennie.");
        }
        String contentJson = writeJson(request.getContent());
        if (contentJson.getBytes(StandardCharsets.UTF_8).length > H5PPackageService.MAX_CONTENT_JSON) {
            throw new InvalidRequestException("A H5P-tartalom túl nagy.");
        }
        validateForPlayer(request.getMainLibrary(), request.getContent());

        H5PContent content = contentRepository.findByMissionIdForUpdate(missionId)
                .orElseGet(() -> H5PContent.builder().mission(mission).storageKey(UUID.randomUUID()).build());
        String title = request.getTitle().trim();
        content.setH5pJson(packageService.buildH5pJson(content.getH5pJson(), title,
                request.getMainLibrary(), version.major(), version.minor(), contentJson));
        content.setMainLibrary(request.getMainLibrary());
        content.setMajorVersion(version.major());
        content.setMinorVersion(version.minor());
        content.setTitle(title);
        // Csak tényleges tartalomváltozáskor szakítjuk meg a folyamatban lévő kitöltéseket (pl. címnél nem).
        boolean contentChanged = content.getContentJson() == null
                || !readJson(content.getContentJson()).equals(request.getContent());
        content.setContentJson(contentJson);
        H5PContent saved = contentRepository.saveAndFlush(content);
        if (contentChanged) {
            sessionRepository.deleteAllByMissionId(missionId);
        }
        log.info("H5P content saved for mission {} by '{}' ({})", missionId, currentUser.getUsername(), request.getMainLibrary());
        return toResponse(saved);
    }

    /**
     * Misszió-törléskor hívja a {@code MissionService} (a jogot az már ellenőrizte), a saját
     * tranzakciójában. A fájlok csak a commit után törlődnek, így egy visszagörgetett törlés
     * (pl. csillagrendszer-törlés közben egy másik misszió jogosultsági hibája) nem veszít adatot.
     */
    @Transactional
    public void deleteForMission(UUID missionId) {
        contentRepository.findByMissionId(missionId).ifPresent(content -> {
            contentRepository.delete(content);
            UUID storageKey = content.getStorageKey();
            afterCompletion(committed -> {
                if (committed) {
                    storageService.deleteContent(storageKey);
                }
            });
        });
    }

    /**
     * Commit/rollback utáni fájl-takarítás. Ha nincs aktív tranzakció-szinkronizáció (pl. teszt),
     * azonnal "commitoltnak" tekinti.
     */
    private void afterCompletion(Consumer<Boolean> action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.accept(true);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                action.accept(status == STATUS_COMMITTED);
            }
        });
    }

    /**
     * Natív típus (saját lejátszó és pontozó), vagy a hivatalos lejátszóval futó, telepített ÉS engedélyezett
     * library, minden függőségével (H5PLibraryService.requirePlayable).
     */
    private void requireSupported(H5PPackageService.ParsedPackage parsed) {
        if (nativeTypeRegistry.isSupported(parsed.mainLibrary(), parsed.majorVersion())) {
            return;
        }
        // Natív gépnév más főverzióval: a lejátszó és a pontozó név szerint választ, így a natív kapná — ne engedjük.
        if (nativeTypeRegistry.getVersion(parsed.mainLibrary()).isPresent()) {
            throw new InvalidRequestException("Ez a H5P-verzió nem támogatott: " + truncate(parsed.mainLibrary())
                    + " " + parsed.majorVersion() + "." + parsed.minorVersion());
        }
        libraryService.requirePlayable(parsed.mainLibrary(), parsed.majorVersion(), parsed.minorVersion(),
                readJson(parsed.h5pJson()));
    }

    /** A típus pontozója szerint lejátszható-e a tartalom (ha már van natív pontozója). */
    private void validateForPlayer(String mainLibrary, JsonNode content) {
        scorerRegistry.find(mainLibrary).ifPresent(scorer -> scorer.validateContent(content));
    }

    private Mission loadH5PMission(UUID missionId) {
        Mission mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new ResourceNotFoundException("Mission", "id", missionId));
        if (mission.getMissionType() != MissionType.H5P) {
            throw new InvalidRequestException("A misszió nem H5P típusú.");
        }
        return mission;
    }

    private H5PContentResponse toResponse(H5PContent content) {
        return H5PContentResponse.builder()
                .missionId(content.getMission().getId())
                .mainLibrary(content.getMainLibrary())
                .majorVersion(content.getMajorVersion())
                .minorVersion(content.getMinorVersion())
                .title(content.getTitle())
                .content(readJson(content.getContentJson()))
                .mediaFiles(content.getStorageKey() != null ? storageService.listContentFiles(content.getStorageKey()) : List.of())
                .updatedAt(content.getUpdatedAt())
                .build();
    }

    private static String truncate(String value) {
        return value.length() <= MAX_ECHOED_NAME ? value : value.substring(0, MAX_ECHOED_NAME) + "…";
    }

    private JsonNode readJson(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private String writeJson(JsonNode node) {
        try {
            return objectMapper.writeValueAsString(node);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Cadet getCurrentAuthenticatedUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return cadetRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User", "username", username));
    }
}
