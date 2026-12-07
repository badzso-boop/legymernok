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
import com.legymernok.backend.repository.mission.MissionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * H5P-missziók tartalmának kezelése: import, export, szerkesztői olvasás és mentés.
 * Minden művelet a {@link H5PPermissions} szerinti owner/any jogot ellenőrzi.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class H5PContentService {

    private final H5PContentRepository contentRepository;
    private final MissionRepository missionRepository;
    private final CadetRepository cadetRepository;
    private final H5PPackageService packageService;
    private final H5PStorageService storageService;
    private final H5PNativeTypeRegistry nativeTypeRegistry;
    private final ObjectMapper objectMapper;

    public record ExportedPackage(String filename, byte[] data) {}

    @Transactional
    public H5PContentResponse importPackage(UUID missionId, InputStream packageStream) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        Mission mission = loadH5PMission(missionId);
        H5PPermissions.requireImport(currentUser, mission);

        H5PPackageService.ParsedPackage parsed = packageService.parse(packageStream);

        H5PContent content = contentRepository.findByMissionId(missionId)
                .orElseGet(() -> H5PContent.builder().mission(mission).build());
        content.setMainLibrary(parsed.mainLibrary());
        content.setMajorVersion(parsed.majorVersion());
        content.setMinorVersion(parsed.minorVersion());
        content.setTitle(parsed.title());
        content.setContentJson(parsed.contentJson());
        content.setH5pJson(parsed.h5pJson());
        H5PContent saved = contentRepository.save(content);

        storageService.replaceContentFiles(saved.getId(), parsed.mediaFiles());
        log.info("H5P package imported for mission {} by '{}' ({} {}.{}, {} media files)",
                missionId, currentUser.getUsername(), parsed.mainLibrary(),
                parsed.majorVersion(), parsed.minorVersion(), parsed.mediaFiles().size());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public ExportedPackage exportPackage(UUID missionId) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        Mission mission = loadH5PMission(missionId);
        H5PPermissions.requireExport(currentUser, mission);

        H5PContent content = contentRepository.findByMissionId(missionId)
                .orElseThrow(() -> new ResourceNotFoundException("H5PContent", "missionId", missionId));
        byte[] data = packageService.build(content.getH5pJson(), content.getContentJson(),
                storageService.readContentFiles(content.getId()));
        return new ExportedPackage("mission-" + missionId + ".h5p", data);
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
                .orElseThrow(() -> new InvalidRequestException("Ez a H5P-típus nem támogatott: " + request.getMainLibrary()));
        if (!request.getContent().isObject()) {
            throw new InvalidRequestException("A H5P-tartalomnak JSON objektumnak kell lennie.");
        }
        String contentJson = writeJson(request.getContent());
        if (contentJson.getBytes(StandardCharsets.UTF_8).length > H5PPackageService.MAX_CONTENT_JSON) {
            throw new InvalidRequestException("A H5P-tartalom túl nagy.");
        }

        H5PContent content = contentRepository.findByMissionId(missionId)
                .orElseGet(() -> H5PContent.builder().mission(mission).build());
        String title = request.getTitle().trim();
        content.setH5pJson(packageService.buildH5pJson(content.getH5pJson(), title,
                request.getMainLibrary(), version.major(), version.minor(), contentJson));
        content.setMainLibrary(request.getMainLibrary());
        content.setMajorVersion(version.major());
        content.setMinorVersion(version.minor());
        content.setTitle(title);
        content.setContentJson(contentJson);
        H5PContent saved = contentRepository.save(content);
        log.info("H5P content saved for mission {} by '{}' ({})", missionId, currentUser.getUsername(), request.getMainLibrary());
        return toResponse(saved);
    }

    /**
     * Misszió-törléskor hívja a {@code MissionService} (a jogot az már ellenőrizte). A DB-sor a hívó
     * tranzakciójában törlődik; a fájlok törlése best effort.
     */
    @Transactional
    public void deleteForMission(UUID missionId) {
        contentRepository.findByMissionId(missionId).ifPresent(content -> {
            contentRepository.delete(content);
            storageService.deleteContent(content.getId());
        });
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
                .mediaFiles(content.getId() != null ? storageService.listContentFiles(content.getId()) : List.of())
                .updatedAt(content.getUpdatedAt())
                .build();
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
