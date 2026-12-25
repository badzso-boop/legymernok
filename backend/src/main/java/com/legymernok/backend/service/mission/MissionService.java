package com.legymernok.backend.service.mission;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.legymernok.backend.dto.mission.*;
import java.util.Arrays;
import com.legymernok.backend.dto.quiz.QuizDefinition;
import com.legymernok.backend.exception.ExternalServiceException;
import com.legymernok.backend.exception.ResourceConflictException;
import com.legymernok.backend.exception.ResourceNotFoundException;
import com.legymernok.backend.exception.UnauthorizedAccessException;
import com.legymernok.backend.integration.GiteaService;
import com.legymernok.backend.model.ConnectTable.CadetMission;
import com.legymernok.backend.model.cadet.Cadet;
import com.legymernok.backend.model.mission.Mission;
import com.legymernok.backend.model.mission.MissionResult;
import com.legymernok.backend.model.mission.MissionStatus;
import com.legymernok.backend.model.mission.MissionType;
import com.legymernok.backend.model.mission.VerificationStatus;
import com.legymernok.backend.model.starsystem.StarSystem;
import com.legymernok.backend.repository.ConnectTables.CadetMissionRepository;
import com.legymernok.backend.repository.cadet.CadetRepository;
import com.legymernok.backend.repository.fillinblank.FillInBlankAnswerDetailRepository;
import com.legymernok.backend.repository.fillinblank.FillInBlankAttemptRepository;
import com.legymernok.backend.repository.fillinblank.FillInBlankBlankRepository;
import com.legymernok.backend.repository.fillinblank.FillInBlankDefinitionRepository;
import com.legymernok.backend.repository.fillinblank.FillInBlankOptionRepository;
import com.legymernok.backend.repository.mission.MissionGroupRepository;
import com.legymernok.backend.repository.mission.MissionGroupStepCompletionRepository;
import com.legymernok.backend.repository.mission.MissionRepository;
import com.legymernok.backend.repository.mission.MissionResultRepository;
import com.legymernok.backend.repository.quiz.QuizSessionRepository;
import com.legymernok.backend.repository.starsystem.StarSystemRepository;
import com.legymernok.backend.config.H5PFeatureGateConfig;
import com.legymernok.backend.exception.InvalidRequestException;
import com.legymernok.backend.service.featureflag.FeatureFlagService;
import com.legymernok.backend.service.h5p.H5PContentService;
import com.legymernok.backend.service.h5p.H5PPermissions;
import com.legymernok.backend.service.streak.StreakService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MissionService {

    private final MissionRepository missionRepository;
    private final StarSystemRepository starSystemRepository;
    private final StreakService streakService;
    private final CadetMissionRepository cadetMissionRepository;
    private final CadetRepository cadetRepository;
    private final GiteaService giteaService;
    private final ObjectMapper objectMapper;
    private final MissionGroupStepCompletionRepository stepCompletionRepository;
    private final MissionResultRepository missionResultRepository;
    private final QuizSessionRepository quizSessionRepository;
    private final FillInBlankAnswerDetailRepository fillInBlankAnswerDetailRepository;
    private final FillInBlankAttemptRepository fillInBlankAttemptRepository;
    private final FillInBlankOptionRepository fillInBlankOptionRepository;
    private final FillInBlankBlankRepository fillInBlankBlankRepository;
    private final FillInBlankDefinitionRepository fillInBlankDefinitionRepository;
    private final MissionGroupRepository missionGroupRepository;
    private final FeatureFlagService featureFlagService;
    private final H5PContentService h5pContentService;

    @Value("${gitea.template.js.owner}")
    private String jsTemplateRepoOwner;

    @Value("${gitea.template.js.repo}")
    private String jsTemplateRepoName;

    @Value("${gitea.template.python.owner}")
    private String pythonTemplateRepoOwner;

    @Value("${gitea.template.python.repo}")
    private String pythonTemplateRepoName;

    /**
     * Inicializál egy új missziót a Mission Forge mechanizmuson keresztül.
     * Létrehozza az adatbázis rekordot és a Gitea repository-t a template alapján.
     *
     * @param request A kérés DTO, ami tartalmazza a misszió alapadatait és a választott nyelvet.
     * @return A létrehozott misszió válasz DTO-ja.
     * @throws ResourceNotFoundException Ha a csillagrendszer nem található.
     * @throws ResourceConflictException Ha már létezik azonos nevű misszió.
     * @throws UnauthorizedAccessException Ha a user nem jogosult a műveletre.
     * @throws ExternalServiceException Ha Gitea hiba történik.
     */
    @Transactional
    public MissionResponse initializeForgeMission(CreateMissionInitialRequest request) {
        Cadet currentUser = getCurrentAuthenticatedUser(); // Hitelesített user lekérése
        StarSystem starSystem = starSystemRepository.findById(request.getStarSystemId())
                .orElseThrow(() -> new ResourceNotFoundException("StarSystem", "id", request.getStarSystemId()));

        // Ellenőrzés: A user csak a saját rendszerébe tehet missziót, vagy ha van create_any_system joga
        if (!starSystem.getOwner().getId().equals(currentUser.getId()) && !hasAuthority(currentUser, "mission:create_any_system")) {
            throw new UnauthorizedAccessException("You can only add missions to your own star systems or if you have 'mission:create_any_system' permission.");
        }

        requireH5PCreationAllowed(request.getMissionType(), currentUser);

        // Ellenőrzés: Név egyedisége az adott rendszerben
        if (missionRepository.existsByStarSystemIdAndName(request.getStarSystemId(), request.getName())) {
            throw new ResourceConflictException("Mission", "name", request.getName());
        }

        // Ellenőrzés: Sorrend ütközés (missions ÉS groups ellen)
        if (missionRepository.existsByStarSystemIdAndOrderIndex(request.getStarSystemId(), request.getOrderIndex())
                || missionGroupRepository.existsByStarSystemIdAndOrderIndex(request.getStarSystemId(), request.getOrderIndex())) {
            missionRepository.shiftOrdersUp(request.getStarSystemId(), request.getOrderIndex());
            missionGroupRepository.shiftOrdersUp(request.getStarSystemId(), request.getOrderIndex());
            missionRepository.flush();
            missionGroupRepository.flush();
        }

        Mission mission = Mission.builder()
                .starSystem(starSystem)
                .name(request.getName())
                .descriptionMarkdown(request.getDescriptionMarkdown())
                .missionType(request.getMissionType())
                .difficulty(request.getDifficulty())
                .orderIndex(request.getOrderIndex())
                .owner(currentUser)
                .verificationStatus(VerificationStatus.DRAFT)
                .build();

        // CONTENT, FILL_IN_BLANK és H5P típusú missziókhoz nincs Gitea repo
        if (request.getMissionType() == MissionType.CONTENT
                || request.getMissionType() == MissionType.FILL_IN_BLANK
                || request.getMissionType() == MissionType.H5P) {
            Mission savedMission = missionRepository.save(mission);
            log.info("New {} mission '{}' created by user '{}'.",
                    request.getMissionType(), savedMission.getName(), currentUser.getUsername());
            return mapToResponse(savedMission);
        }

        mission.setTemplateRepositoryUrl("PENDING_INITIALIZATION");
        Mission savedMission = missionRepository.save(mission);

        String newRepoName = savedMission.getId().toString();

        String templateRepositoryUrl;
        try {
            templateRepositoryUrl = giteaService.createMissionRepository(
                    newRepoName,
                    request.getTemplateLanguage(),
                    currentUser,
                    savedMission.getMissionType()
            );
        } catch (Exception e) {
            log.error("Gitea repository creation failed for mission {}. Error: {}", newRepoName, e.getMessage());
            throw new ExternalServiceException("Gitea", "Failed to create repository: " + e.getMessage());
        }

        try {
            savedMission.setTemplateRepositoryUrl(templateRepositoryUrl);
            savedMission = missionRepository.save(savedMission);
        } catch (RuntimeException e) {
            deleteOrphanedGiteaRepository(newRepoName, e);
            throw e;
        }

        log.info("New mission '{}' created by user '{}' with repo '{}'.",
                savedMission.getName(), currentUser.getUsername(), savedMission.getTemplateRepositoryUrl());

        return mapToResponse(savedMission);
    }

    /**
     * Menti a user által szerkesztett fájlokat a Gitea repóba, és frissíti a misszió státuszát.
     *
     * @param request A DTO, ami tartalmazza a misszió ID-jét és a fájlok tartalmát.
     * @return A frissített misszió válasz DTO-ja.
     * @throws ResourceNotFoundException Ha a misszió nem található.
     * @throws UnauthorizedAccessException Ha a user nem jogosult a műveletre.
     * @throws ExternalServiceException Ha Gitea hiba történik.
     */
    @Transactional
    public MissionResponse saveForgeMissionContent(MissionForgeContentRequest request) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        Mission mission = missionRepository.findById(request.getMissionId())
                .orElseThrow(() -> new ResourceNotFoundException("Mission", "id", request.getMissionId()));

        requireMissionEditAccess(mission, currentUser);

        String repoName = mission.getId().toString(); // A repó neve a Mission UUID-ja
        String repoOwner = giteaService.getAdminUsername(); // Az admin a tulajdonos

        // Fájlok feltöltése/frissítése a Gitea repóban
        if (request.getFiles() != null && !request.getFiles().isEmpty()) {
            String commitMsg = "Forge Update - " + OffsetDateTime.now().toString();
            giteaService.uploadFiles(repoOwner, repoName, request.getFiles(), commitMsg, currentUser);
        } else {
            log.warn("Mission '{}' content saved without any files. Mission ID: {}", mission.getName(), mission.getId());
        }

        // Státusz frissítése PENDING-re, mert új kód került feltöltésre, amit tesztelni kell.
        mission.setVerificationStatus(VerificationStatus.PENDING);
        mission.setUpdatedAt(Instant.now());
        Mission updatedMission = missionRepository.save(mission);

        log.info("Mission '{}' (ID: {}) content saved by user '{}'. Status set to PENDING.",
                mission.getName(), mission.getId(), currentUser.getUsername());

        return mapToResponse(updatedMission);
    }

    // Ellenőrzés a mission "saját" (Forge/template) repójának módosításához:
    // tulajdonos vagy edit_any jog kell — ugyanaz a szabály, mint
    // saveForgeMissionContent-nél.
    private void requireMissionEditAccess(Mission mission, Cadet currentUser) {
        if (mission.getOwner() != null
                && !mission.getOwner().getId().equals(currentUser.getId())
                && !hasAuthority(currentUser, "mission:edit_any")) {
            throw new UnauthorizedAccessException("You do not have permission to edit this mission.");
        }
        // H5P-missziónál a sima mission-jog mellé a h5p:* jog is kell (plans/h5p_fejlesztesi_terv.md 1.1)
        if (mission.getMissionType() == MissionType.H5P) {
            H5PPermissions.requireEdit(currentUser, mission);
        }
    }

    /**
     * H5P-misszió csak bekapcsolt {@code h5p_missions} flaggel és {@code h5p:create} joggal jöhet létre,
     * különben a sima {@code mission:create} jogú user is létrehozhatna ilyet.
     */
    private void requireH5PCreationAllowed(MissionType missionType, Cadet currentUser) {
        if (missionType != MissionType.H5P) {
            return;
        }
        if (!featureFlagService.isEnabled(H5PFeatureGateConfig.FLAG_KEY)) {
            throw new InvalidRequestException("A H5P-missziók nincsenek engedélyezve.");
        }
        H5PPermissions.requireCreate(currentUser);
    }

    // A /ws-mission-logs STOMP feliratkozás-ellenőrzéshez (StompAuthChannelInterceptor):
    // ugyanaz az owner-vagy-edit_any szabály, mint a requireMissionEditAccess-ben, csak
    // boolean-t ad vissza kivétel helyett, mert itt nem HTTP kontextusban dől el a hozzáférés.
    public boolean canViewMissionLogs(UUID missionId, Cadet cadet) {
        return missionRepository.findById(missionId)
                .map(mission -> mission.getOwner() == null
                        || mission.getOwner().getId().equals(cadet.getId())
                        || hasAuthority(cadet, "mission:edit_any"))
                .orElse(false);
    }

    // Ha egy CODING misszióhoz (akár régi, még createMission()-nel, template
    // repó nélkül létrehozotthoz) még nincs Gitea repója, itt hozzuk létre —
    // Stage 2 "admin előre beállíthatja a fájlstruktúrát" ehhez a lusta
    // provisioninghoz kellett, hogy a meglévő missziók se törjenek.
    private Mission ensureMissionRepository(Mission mission) {
        if (mission.getTemplateRepositoryUrl() != null) return mission;

        String repoName = mission.getId().toString();
        String repoUrl = giteaService.createEmptyRepository(repoName, true);
        try {
            // Titok nélkül a később feltöltött workflow callbackje 401-et kapna (#65).
            giteaService.setVerificationSecret(repoName);
            mission.setTemplateRepositoryUrl(repoUrl);
            mission.setUpdatedAt(Instant.now());
            return missionRepository.save(mission);
        } catch (RuntimeException e) {
            deleteOrphanedGiteaRepository(repoName, e);
            throw e;
        }
    }

    /**
     * Töröl egy már létrehozott admin-tulajdonú Gitea repót, mert a hozzá tartozó
     * DB-tranzakció megbukott — enélkül a repo árván maradna (lásd issue #12).
     * A törlés saját hibáját csak logolja, az eredeti kivételt engedi tovább.
     */
    private void deleteOrphanedGiteaRepository(String repoName, Exception cause) {
        log.error("Follow-up step failed after Gitea repo '{}' was already created — deleting orphan repo. Cause: {}",
                repoName, cause.getMessage());
        try {
            giteaService.deleteAdminRepository(repoName);
        } catch (Exception cleanupException) {
            log.error("Failed to delete orphaned Gitea repo '{}' during cleanup. Manual cleanup needed. Error: {}",
                    repoName, cleanupException.getMessage());
        }
    }

    /**
     * Új (üres) fájlt hoz létre egy misszió saját (template) repójában —
     * admin/tulajdonos állíthatja elő előre a fájlstruktúrát, mielőtt egy
     * kadét elindítaná a missziót.
     */
    @Transactional
    public MissionResponse createMissionFile(UUID missionId, String path) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        Mission mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new ResourceNotFoundException("Mission", "id", missionId));
        requireMissionEditAccess(mission, currentUser);

        mission = ensureMissionRepository(mission);
        String repoOwner = giteaService.getAdminUsername();
        String repoName = mission.getId().toString();

        giteaService.uploadFile(repoOwner, repoName, path, "", currentUser);
        log.info("File '{}' created in mission '{}' (ID: {}) template repo by '{}'.",
                path, mission.getName(), mission.getId(), currentUser.getUsername());
        return mapToResponse(mission);
    }

    /** Töröl egy fájlt egy misszió saját (template) repójából. */
    @Transactional
    public void deleteMissionFile(UUID missionId, String path) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        Mission mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new ResourceNotFoundException("Mission", "id", missionId));
        requireMissionEditAccess(mission, currentUser);

        String repoOwner = giteaService.getAdminUsername();
        String repoName = mission.getId().toString();
        giteaService.deleteFile(repoOwner, repoName, path, currentUser);
        log.info("File '{}' deleted from mission '{}' (ID: {}) template repo by '{}'.",
                path, mission.getName(), mission.getId(), currentUser.getUsername());
    }

    /** Átnevez egy fájlt egy misszió saját (template) repójában. */
    @Transactional
    public void renameMissionFile(UUID missionId, String oldPath, String newPath) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        Mission mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new ResourceNotFoundException("Mission", "id", missionId));
        requireMissionEditAccess(mission, currentUser);

        String repoOwner = giteaService.getAdminUsername();
        String repoName = mission.getId().toString();
        giteaService.renameFile(repoOwner, repoName, oldPath, newPath, currentUser);
        log.info("File '{}' renamed to '{}' in mission '{}' (ID: {}) template repo by '{}'.",
                oldPath, newPath, mission.getName(), mission.getId(), currentUser.getUsername());
    }

    // ─── Play — a kadét SAJÁT (startMission által létrehozott) repója ───
    // Ugyanaz a fájlkezelés, mint a template/Forge oldalon, de itt a
    // CadetMission.repositoryUrl a cél, nem a Mission saját repója —
    // mert egy admin-készítette CODING missziót sok kadét is elindíthat,
    // mindenki a saját (admin-owned, ő maga collaborator) másolatában dolgozik.
    private CadetMission requirePlayRepository(UUID missionId, Cadet cadet) {
        CadetMission cadetMission = cadetMissionRepository.findByCadetIdAndMissionId(cadet.getId(), missionId)
                .orElseThrow(() -> new ResourceNotFoundException("CadetMission", "missionId", missionId));
        if (cadetMission.getRepositoryUrl() == null) {
            throw new ExternalServiceException("Gitea", "This mission has no repository yet — start it first.");
        }
        // Csak CODING missziónál engedélyezett — a QUIZ saját repó-másolata
        // a teljes megoldókulcsot (quiz.json, isCorrect mezőkkel) tartalmazza,
        // amit a getMissionFiles()-nél máshol tudatosan kiszűrünk. Ez a
        // végpontcsalád nem szűr, tehát QUIZ-re nem szabad kiszolgálnia.
        if (cadetMission.getMission().getMissionType() != MissionType.CODING) {
            throw new UnauthorizedAccessException("File management is only available for CODING missions.");
        }
        return cadetMission;
    }

    /** Lekéri a bejelentkezett kadét saját munkarepójának fájljait egy elindított misszióhoz. */
    @Transactional(readOnly = true)
    public Map<String, String> getPlayFiles(UUID missionId) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        CadetMission cadetMission = requirePlayRepository(missionId, currentUser);
        String repoOwner = giteaService.getAdminUsername();
        String repoName = extractRepoNameFromUrl(cadetMission.getRepositoryUrl());

        Map<String, String> filesContent = new HashMap<>();
        for (GiteaService.GiteaContent content : giteaService.getRepoContents(repoOwner, repoName, "")) {
            if ("file".equals(content.getType())) {
                String fileContent = giteaService.getFileContent(repoOwner, repoName, content.getPath());
                if (fileContent != null) filesContent.put(content.getName(), fileContent);
            }
        }
        return filesContent;
    }

    // A tesztfájlok (Jest/pytest felismerési konvenció, ugyanaz, mint a
    // gitea-templates/mission-*-template-ekben) írásvédettek a kadét saját
    // munkarepójában — a küldetés készítője adta meg őket, a kadét nem
    // trükközhet velük a CI megkerülésére. UI-oldali readOnly a Monaco-ban
    // (CodingMissionPlayer) csak kényelmi jelzés, az igazi határ ez itt.
    private static boolean isProtectedCadetFile(String path) {
        String fileName = path.contains("/") ? path.substring(path.lastIndexOf('/') + 1) : path;
        return fileName.matches(".*\\.test\\.(js|ts)$") || fileName.matches("^test_.*\\.py$");
    }

    private void requireMutablePlayFile(String path) {
        if (isProtectedCadetFile(path)) {
            throw new UnauthorizedAccessException("This file is read-only and cannot be modified.");
        }
    }

    /** Elmenti (batch) a kadét saját munkarepójának fájltartalmait. */
    @Transactional
    public void savePlayFiles(UUID missionId, Map<String, String> files) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        CadetMission cadetMission = requirePlayRepository(missionId, currentUser);
        String repoOwner = giteaService.getAdminUsername();
        String repoName = extractRepoNameFromUrl(cadetMission.getRepositoryUrl());

        if (files == null || files.isEmpty()) return;
        // Az írásvédett fájlokat (tesztek) kiszűrjük a batch-ből — a frontend
        // mindig a teljes, aktuálisan nyitott fájlkészletet küldi (a
        // változatlan tesztfájl tartalmát is), ezért ez nem hibaeset, csendben
        // figyelmen kívül hagyjuk azokat a bejegyzéseket.
        Map<String, String> mutableFiles = new HashMap<>();
        files.forEach((path, content) -> {
            if (!isProtectedCadetFile(path)) mutableFiles.put(path, content);
        });
        if (mutableFiles.isEmpty()) return;
        giteaService.uploadFiles(repoOwner, repoName, mutableFiles, "Save from mission player", currentUser);
    }

    /** Új (üres) fájlt hoz létre a kadét saját munkarepójában. */
    @Transactional
    public void createPlayFile(UUID missionId, String path) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        CadetMission cadetMission = requirePlayRepository(missionId, currentUser);
        requireMutablePlayFile(path);
        String repoOwner = giteaService.getAdminUsername();
        String repoName = extractRepoNameFromUrl(cadetMission.getRepositoryUrl());
        giteaService.uploadFile(repoOwner, repoName, path, "", currentUser);
    }

    /** Töröl egy fájlt a kadét saját munkarepójából. */
    @Transactional
    public void deletePlayFile(UUID missionId, String path) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        CadetMission cadetMission = requirePlayRepository(missionId, currentUser);
        requireMutablePlayFile(path);
        String repoOwner = giteaService.getAdminUsername();
        String repoName = extractRepoNameFromUrl(cadetMission.getRepositoryUrl());
        giteaService.deleteFile(repoOwner, repoName, path, currentUser);
    }

    /** Átnevez egy fájlt a kadét saját munkarepójában. */
    @Transactional
    public void renamePlayFile(UUID missionId, String oldPath, String newPath) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        CadetMission cadetMission = requirePlayRepository(missionId, currentUser);
        requireMutablePlayFile(oldPath);
        requireMutablePlayFile(newPath);
        String repoOwner = giteaService.getAdminUsername();
        String repoName = extractRepoNameFromUrl(cadetMission.getRepositoryUrl());
        giteaService.renameFile(repoOwner, repoName, oldPath, newPath, currentUser);
    }

    /**
     * Lekéri egy adott misszióhoz tartozó Gitea repó tartalmát a Monaco Editorba való betöltéshez.
     *
     * @param missionId A misszió ID-je.
     * @return Map<String, String>, ahol a kulcs a fájlnév, az érték a fájl tartalma.
     * @throws ResourceNotFoundException Ha a misszió nem található.
     * @throws UnauthorizedAccessException Ha a user nem jogosult a műveletre.
     * @throws ExternalServiceException Ha Gitea hiba történik.
     */
    @Transactional(readOnly = true)
    public Map<String, String> getMissionFiles(UUID missionId) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        Mission mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new ResourceNotFoundException("Mission", "id", missionId));

        // Ellenőrzés: User a tulajdonos, vagy van read joga
        // Itt dönthetünk, hogy csak az owner olvashatja, vagy bárki (ha van "mission:read" joga,
        // de az owner-specifikus fájlokat csak az owner látja)
        // Kezdésnek legyen csak owner vagy edit jog
        if (!mission.getOwner().getId().equals(currentUser.getId()) && !hasAuthority(currentUser, "mission:edit_any") && !hasAuthority(currentUser, "mission:read")) {
            throw new UnauthorizedAccessException("You do not have permission to view files for this mission.");
        }

        String repoName = mission.getId().toString(); // A repó neve a Mission UUID-ja
        String repoOwner = giteaService.getAdminUsername(); // Az admin a tulajdonos

        Map<String, String> filesContent = new HashMap<>();
        List<GiteaService.GiteaContent> contents = giteaService.getRepoContents(repoOwner, repoName, ""); // Gyökér mappa

        for (GiteaService.GiteaContent content : contents) {
            // Csak fájlokat olvasunk ki
            if ("file".equals(content.getType())) {
                String fileContent = giteaService.getFileContent(repoOwner, repoName, content.getPath());
                if (fileContent != null) {
                    filesContent.put(content.getName(), fileContent);
                }
            }
        }

        // QUIZ típusú missziónál a quiz.json helyes válaszait le kell szűrni,
        // ha a kérelmező nem az owner és nem admin – különben a megoldókulcs kiszivárog.
        boolean isOwner = mission.getOwner().getId().equals(currentUser.getId());
        boolean isAdmin = hasAuthority(currentUser, "mission:edit_any");
        if (mission.getMissionType() == MissionType.QUIZ && !isOwner && !isAdmin) {
            String quizJson = filesContent.get("quiz.json");
            if (quizJson != null) {
                try {
                    QuizDefinition quizDef = objectMapper.readValue(quizJson, QuizDefinition.class);
                    quizDef.getQuestions().forEach(q ->
                            q.getOptions().forEach(o -> o.setIsCorrect(null)));
                    filesContent.put("quiz.json", objectMapper.writeValueAsString(quizDef));
                } catch (Exception e) {
                    log.error("Failed to strip answers from quiz.json for mission {}", missionId, e);
                }
            }
        }

        log.info("Files for mission '{}' (ID: {}) fetched for user '{}'.", mission.getName(), mission.getId(), currentUser.getUsername());
        return filesContent;
    }

    @Transactional
    public MissionResponse createMission(CreateMissionRequest request) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        StarSystem starSystem = starSystemRepository.findById(request.getStarSystemId())
                .orElseThrow(() -> new ResourceNotFoundException("StarSystem", "id", request.getStarSystemId()));

        if (!starSystem.getOwner().getId().equals(currentUser.getId()) && !hasAuthority(currentUser, "mission:create_any_system")) {
            throw new UnauthorizedAccessException("You can only add missions to your own star systems.");
        }

        requireH5PCreationAllowed(request.getMissionType(), currentUser);

        if (missionRepository.existsByStarSystemIdAndName(request.getStarSystemId(), request.getName())) {
            throw new ResourceConflictException("Mission", "name", request.getName());
        }

        if (request.getOrderIndex() != null &&
                (missionRepository.existsByStarSystemIdAndOrderIndex(request.getStarSystemId(), request.getOrderIndex())
                || missionGroupRepository.existsByStarSystemIdAndOrderIndex(request.getStarSystemId(), request.getOrderIndex()))) {
            missionRepository.shiftOrdersUp(request.getStarSystemId(), request.getOrderIndex());
            missionGroupRepository.shiftOrdersUp(request.getStarSystemId(), request.getOrderIndex());
            missionRepository.flush();
            missionGroupRepository.flush();
        }

        Mission mission = Mission.builder()
                .starSystem(starSystem)
                .name(request.getName())
                .descriptionMarkdown(request.getDescriptionMarkdown())
                .missionType(request.getMissionType())
                .difficulty(request.getDifficulty())
                .orderIndex(request.getOrderIndex())
                .owner(currentUser)
                .verificationStatus(VerificationStatus.PENDING)
                .content(request.getContent())
                .build();

        Mission saved = missionRepository.save(mission);

        // CODING missziónál rögtön létrehozzuk az üres (admin-owned) template
        // repót is, hogy az admin a mentés után azonnal be tudja állítani a
        // kezdő fájlstruktúrát — enélkül nem lenne mit a kadét saját repójába
        // másolni startMission()-kor.
        if (saved.getMissionType() == MissionType.CODING) {
            saved = ensureMissionRepository(saved);
        }

        log.info("Admin mission '{}' (ID: {}) created by '{}'.", saved.getName(), saved.getId(), currentUser.getUsername());
        return mapToResponse(saved);
    }

    @Transactional
    public MissionResponse updateMission(UUID id, CreateMissionRequest request) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        Mission missionToUpdate = missionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mission", "id", id));

        requireMissionEditAccess(missionToUpdate, currentUser);

        // A H5P-tartalom a típushoz kötött (h5p_contents), ezért H5P-ből/H5P-be nem lehet típust váltani.
        if ((missionToUpdate.getMissionType() == MissionType.H5P) != (request.getMissionType() == MissionType.H5P)) {
            throw new InvalidRequestException("A H5P-misszió típusa nem módosítható, és más misszió sem alakítható H5P-vé.");
        }

        StarSystem newStarSystem = starSystemRepository.findById(request.getStarSystemId())
                .orElseThrow(() -> new ResourceNotFoundException("StarSystem", "id", request.getStarSystemId()));

        if (!newStarSystem.getOwner().getId().equals(currentUser.getId()) && !hasAuthority(currentUser, "mission:create_any_system")) {
            throw new UnauthorizedAccessException("You can only move missions to your own star systems or if you have 'mission:create_any_system' permission.");
        }

        // Név ütközés ellenőrzése (ha a név változik, és már létezik a célrendszerben)
        if (!missionToUpdate.getName().equals(request.getName()) &&
                missionRepository.existsByStarSystemIdAndName(request.getStarSystemId(), request.getName())) {
            throw new ResourceConflictException("Mission", "name", request.getName());
        }

        // Sorrend ütközés (ha a sorrend változik — missions ÉS groups ellen)
        if (!java.util.Objects.equals(missionToUpdate.getOrderIndex(), request.getOrderIndex())) {
            if (missionRepository.existsByStarSystemIdAndOrderIndex(request.getStarSystemId(), request.getOrderIndex())
                    || missionGroupRepository.existsByStarSystemIdAndOrderIndex(request.getStarSystemId(), request.getOrderIndex())) {
                missionRepository.shiftOrdersUp(request.getStarSystemId(), request.getOrderIndex());
                missionGroupRepository.shiftOrdersUp(request.getStarSystemId(), request.getOrderIndex());
                missionRepository.flush();
                missionGroupRepository.flush();
            }
        }

        // Fájlok frissítése a Gitea-ban (opcionális, ha az update request is tartalmazza)
        // Ez egy komplexebb rész lehet: fájl SHA lekérése, PUT hívás a Gitea API-ra.
        // Most feltételezzük, hogy az update request NEM tartalmazza a fájl tartalmát,
        // hanem a Mission Forge majd közvetlenül hívja a GiteaService-t, ha kell.
        // Ha mégis, akkor a GiteaService.updateFile() metódusát kell használni.

        missionToUpdate.setStarSystem(newStarSystem);
        missionToUpdate.setName(request.getName());
        missionToUpdate.setDescriptionMarkdown(request.getDescriptionMarkdown());
        missionToUpdate.setMissionType(request.getMissionType());
        missionToUpdate.setDifficulty(request.getDifficulty());
        missionToUpdate.setOrderIndex(request.getOrderIndex());
        if (request.getContent() != null) {
            missionToUpdate.setContent(request.getContent());
        }
        missionToUpdate.setUpdatedAt(Instant.now());

        Mission updatedMission = missionRepository.save(missionToUpdate);
        return mapToResponse(updatedMission);
    }

    @Transactional
    public String startMission(UUID missionId, String username) {
        // 1. Adatok és User lekérése
        Mission mission = missionRepository.findById(missionId).orElseThrow(() -> new ResourceNotFoundException("Mission", "id", missionId));

        Cadet cadet = cadetRepository.findByUsername(username).orElseThrow(() -> new ResourceNotFoundException("Cadet", "username", username));

        // 2. Ellenőrzés: Már elkezdte?
        Optional<CadetMission> existing = cadetMissionRepository.findByCadetIdAndMissionId(cadet.getId(), mission.getId());
        if (existing.isPresent()) {
            log.info("User '{}' resumed mission '{}'", username, mission.getName());
            return existing.get().getRepositoryUrl();
        }

        // 2a. H5P-missziónak nincs Gitea-repója: csak a kezdés tényét rögzítjük (a teljesítést a
        // H5PPlayService jelöli sikeres kitöltéskor).
        if (mission.getMissionType() == MissionType.H5P) {
            cadetMissionRepository.save(CadetMission.builder()
                    .cadet(cadet)
                    .mission(mission)
                    .status(MissionStatus.IN_PROGRESS)
                    .startedAt(Instant.now())
                    .build());
            log.info("User '{}' started H5P mission '{}'", username, mission.getName());
            return null;
        }

        // 2b. Régebbi (a Stage 2 lusta-provisioning bevezetése előtt létrehozott)
        // CODING misszióknak lehet, hogy még nincs template repójuk — enélkül
        // nem lenne mit másolni a kadét saját repójába.
        if (mission.getMissionType() == MissionType.CODING) {
            mission = ensureMissionRepository(mission);
        }

        // 3. User Repó Létrehozása Giteán (a mission template alapján)
        // A repo neve: cadet-[username]-[missionId]
        String userRepoName = "cadet-" + cadet.getUsername() + "-" + mission.getId().toString();
        String sourceMissionRepoUrl = mission.getTemplateRepositoryUrl(); // Ez az admin által birtokolt user-specifikus repó URL-je
        String sourceRepoOwner = giteaService.getAdminUsername(); // Az admin, mert övé a mission template repó
        String sourceRepoName = extractRepoNameFromUrl(sourceMissionRepoUrl); // Repó név kinyerése

        if (sourceRepoName == null) {
            throw new ExternalServiceException("Gitea", "Could not extract repository name from mission template URL: " + sourceMissionRepoUrl);
        }

        // Létrehozzuk az üres repót a usernek az admin alatt
        String userRepoUrl;
        try {
            userRepoUrl = giteaService.createEmptyRepository(userRepoName, true);
        } catch (Exception e) {
            log.error("Gitea repository creation failed for cadet mission repo '{}'. Error: {}", userRepoName, e.getMessage());
            throw new ExternalServiceException("Gitea", "Failed to create repository: " + e.getMessage());
        }

        try {
            // Átmásoljuk az eredeti misszió repójának tartalmát az új user-specifikus repóba.
            // CODING missziónál szűrt másolás kell (a referenciamegoldás sose kerüljön át,
            // a starter.<ext> a kadét solution.<ext>-jeként) — más típusoknál (pl. QUIZ)
            // marad a régi, teljes másolás.
            if (mission.getMissionType() == MissionType.CODING) {
                giteaService.copyMissionRepositoryForCadet(sourceRepoOwner, sourceRepoName, userRepoName, mission.getId().toString());
            } else {
                giteaService.copyRepositoryContents(sourceRepoOwner, sourceRepoName, userRepoName);
            }

            // User hozzáadása kollaborátorként (write joggal)
            giteaService.addCollaborator(userRepoName, cadet.getUsername(), "write");
        } catch (Exception e) {
            log.error("Gitea repository setup (copy/collaborator) failed for '{}'. Error: {}", userRepoName, e.getMessage());
            deleteOrphanedGiteaRepository(userRepoName, e);
            throw new ExternalServiceException("Gitea", "Failed to set up repository: " + e.getMessage());
        }

        // Mentés az adatbázisba
        CadetMission cadetMission = CadetMission.builder()
                .cadet(cadet)
                .mission(mission)
                .status(MissionStatus.IN_PROGRESS)
                .repositoryUrl(userRepoUrl)
                .startedAt(Instant.now())
                .build();

        try {
            cadetMissionRepository.save(cadetMission);
        } catch (RuntimeException e) {
            deleteOrphanedGiteaRepository(userRepoName, e);
            throw e;
        }
        log.info("User '{}' started mission '{}'. Repo: {}", username, mission.getName(),userRepoName);
        return userRepoUrl;
    }

    @Transactional(readOnly = true)
    public List<MissionResponse> getAllMissions() {
        return missionRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public MissionResponse getMissionById(UUID id) {
        Mission mission = missionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mission", "id", id));
        return mapToResponse(mission);
    }

    @Transactional(readOnly = true)
    public List<MissionResponse> getMissionsByStarSystem(UUID starSystemId) {
        return missionRepository.findAllByStarSystemIdAndGroupIsNullOrderByOrderIndexAsc(starSystemId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public Integer getNextOrderForStarSystem(UUID starSystemId) {
        int missionMax = missionRepository.findMaxOrderIndex(starSystemId);
        int groupMax = missionGroupRepository.findMaxOrderIndex(starSystemId);
        return Math.max(missionMax, groupMax) + 1;
    }

    @Transactional(readOnly = true)
    public ContentPageResponse getContentPage(UUID missionId, int page, int pageSize) {
        Mission mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new ResourceNotFoundException("Mission", "id", missionId));
        if (mission.getMissionType() != MissionType.CONTENT) {
            throw new IllegalArgumentException("Mission is not CONTENT type");
        }
        String rawContent = mission.getContent();
        String fullContent = (rawContent != null && !rawContent.isBlank())
                ? rawContent
                : (mission.getDescriptionMarkdown() != null ? mission.getDescriptionMarkdown() : "");
        String[] lines = fullContent.split("\n", -1);
        int totalLines = lines.length;
        int totalPages = Math.max(1, (int) Math.ceil((double) totalLines / pageSize));
        int from = page * pageSize;
        int to = Math.min(from + pageSize, totalLines);
        String pageContent = from < totalLines
                ? String.join("\n", Arrays.copyOfRange(lines, from, to))
                : "";
        return ContentPageResponse.builder()
                .missionId(missionId)
                .missionName(mission.getName())
                .content(pageContent)
                .page(page)
                .pageSize(pageSize)
                .totalLines(totalLines)
                .totalPages(totalPages)
                .hasNextPage(page < totalPages - 1)
                .hasPreviousPage(page > 0)
                .build();
    }

    @Transactional
    public MissionResponse updateMissionContent(UUID id, String content) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        Mission mission = missionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mission", "id", id));

        requireMissionEditAccess(mission, currentUser);

        mission.setContent(content);
        return mapToResponse(missionRepository.save(mission));
    }

    @Transactional
    public void updateMissionVerificationStatus(UUID missionId, VerificationStatus newStatus) {
        Mission mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new ResourceNotFoundException("Mission", "id", missionId));

        mission.setVerificationStatus(newStatus);
        missionRepository.save(mission);

        // A misszió szerzőjének (Forge-ben létrehozó kadétnak) sikeres CI-verifikáció
        // is számít aktivitásnak — lásd plans/frontend_redesign_2026.md 7.1.
        if (newStatus == VerificationStatus.SUCCESS && mission.getOwner() != null) {
            streakService.recordActivity(mission.getOwner().getId());
        }
    }

    /**
     * Egy kadét munkarepójának CI-eredménye (#65): a misszió globális {@code verificationStatus}-a NEM változik;
     * a kadétnak egy {@link MissionResult} sor készül (1/1 vagy 0/1), sikernél a {@code CadetMission} teljesített
     * lesz és a sorozata nő. Ha a kadét vagy a missziója nem ismert (pl. törölt kadét régi futása), nem történik semmi.
     */
    @Transactional
    public void recordCadetVerification(UUID missionId, String cadetUsername, VerificationStatus status) {
        Optional<Cadet> cadet = cadetRepository.findByUsername(cadetUsername);
        Optional<CadetMission> cadetMission = cadet.flatMap(c -> cadetMissionRepository.findByCadetIdAndMissionId(c.getId(), missionId));
        if (cadetMission.isPresent() && cadetMission.get().getMission().getMissionType() != MissionType.CODING) {
            // Csak a CODING-missziónak van CI-je — más típust (kvíz, H5P) így nem lehet megkerülni.
            log.warn("Cadet verification for non-CODING mission {} — ignored", missionId);
            return;
        }
        if (cadetMission.isEmpty()) {
            log.warn("Cadet verification for unknown cadet/mission (mission {}, cadet '{}') — ignored", missionId, cadetUsername);
            return;
        }
        boolean passed = status == VerificationStatus.SUCCESS;
        Instant now = Instant.now();
        missionResultRepository.save(MissionResult.builder()
                .cadet(cadet.get())
                .mission(cadetMission.get().getMission())
                .score(passed ? 1.0 : 0.0)
                .maxScore(1.0)
                .percentage(passed ? 100.0 : 0.0)
                .detailedAnswers("{\"source\":\"CI\",\"status\":\"" + status.name() + "\"}")
                .isLate(false)
                .completedAt(now)
                .submissionHash("ci-" + cadetMission.get().getId() + "-" + now.toEpochMilli())
                .build());
        if (passed) {
            cadetMissionRepository.upsertCompleted(cadet.get().getId(), missionId);
            streakService.recordActivity(cadet.get().getId());
        }
    }

    @Transactional(readOnly = true)
    public List<MissionResponse> getMissionsByCurrentUser() {
        Cadet currentUser = getCurrentAuthenticatedUser();
        return missionRepository.findAllByOwnerId(currentUser.getId()).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void deleteMission(UUID id) {
        Cadet currentUser = getCurrentAuthenticatedUser();
        Mission mission = missionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mission", "id", id));

        if (!mission.getOwner().getId().equals(currentUser.getId()) && !hasAuthority(currentUser, "mission:delete_any")) {
            throw new UnauthorizedAccessException("You do not have permission to delete this mission.");
        }
        if (mission.getMissionType() == MissionType.H5P) {
            H5PPermissions.requireDelete(currentUser, mission);
        }

        UUID starSystemId = mission.getStarSystem().getId();
        Integer deletedOrder = mission.getOrderIndex();
        String repoUrl = mission.getTemplateRepositoryUrl();

        // 1. Gitea Repo törlése (Best Effort - ha nem sikerül, nem állítjuk meg a folyamatot, csak logolunk)
        try {
            // URL-ből név kinyerése: http://gitea:3000/legymernok_admin/repo-name.git -> repo-name
            // Feltételezzük, hogy a saját adminunk a tulajdonos
            String repoName = extractRepoNameFromUrl(repoUrl);
            if (repoName != null) {
                giteaService.deleteAdminRepository(repoName);
            }
        } catch (Exception e) {
            System.err.println("Failed to delete Gitea repo: " + e.getMessage());
            // Nem dobunk hibát, hogy a DB törlés attól még végbemenjen
        }

        // 2. DB törlés — child rekordok helyes sorrendben
        fillInBlankAnswerDetailRepository.deleteAllByMissionId(id);
        fillInBlankAttemptRepository.deleteAllByMissionId(id);
        stepCompletionRepository.deleteAllByMissionId(id);
        missionResultRepository.deleteAllByMissionId(id);
        quizSessionRepository.deleteAllByMissionId(id);
        cadetMissionRepository.deleteAllByMissionId(id);
        fillInBlankOptionRepository.deleteAllByMissionId(id);
        fillInBlankBlankRepository.deleteAllByMissionId(id);
        fillInBlankDefinitionRepository.deleteByMissionId(id);
        if (mission.getMissionType() == MissionType.H5P) {
            h5pContentService.deleteForMission(id);
        }
        missionRepository.delete(mission);
        log.info("Mission deleted: ID {}, Name '{}'", id, mission.getName());

        // 3. Smart Delete: Sorszámok rendezése (hézag megszüntetése)
        missionRepository.shiftOrdersDown(starSystemId, deletedOrder);
        missionRepository.flush();
    }

    private boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return false;
        return auth.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private String extractRepoNameFromUrl(String url) {
        if (url == null || url.isEmpty()) return null;
        // Utolsó "/" utáni rész
        String lastPart = url.substring(url.lastIndexOf('/') + 1);
        // ".git" levágása
        if (lastPart.endsWith(".git")) {
            return lastPart.substring(0, lastPart.length() - 4);
        }
        return lastPart;
    }

    public MissionResponse mapToResponse(Mission mission) {
        String repoUrl = null;

        if (isAdmin()) {
            repoUrl = mission.getTemplateRepositoryUrl();
        }

        return MissionResponse.builder()
                .id(mission.getId())
                .starSystemId(mission.getStarSystem().getId())
                .name(mission.getName())
                .descriptionMarkdown(mission.getDescriptionMarkdown())
                .templateRepositoryUrl(repoUrl)
                .missionType(mission.getMissionType())
                .difficulty(mission.getDifficulty())
                .orderIndex(mission.getOrderIndex())
                .groupId(mission.getGroup() != null ? mission.getGroup().getId() : null)
                .groupOrder(mission.getGroupOrder())
                .ownerId(mission.getOwner() != null ? mission.getOwner().getId() : null)
                .ownerUsername(mission.getOwner() != null ? mission.getOwner().getUsername() : null)
                .verificationStatus(mission.getVerificationStatus())
                .createdAt(mission.getCreatedAt())
                .content(mission.getContent())
                .build();
    }

    private Cadet getCurrentAuthenticatedUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return cadetRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User", "username", username));
    }

    private boolean hasAuthority(Cadet user, String authorityName) {
        return user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority -> authority.equals(authorityName));
    }
}