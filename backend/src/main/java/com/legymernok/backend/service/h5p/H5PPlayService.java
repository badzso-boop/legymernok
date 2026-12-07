package com.legymernok.backend.service.h5p;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.legymernok.backend.dto.h5p.H5PAttemptResponse;
import com.legymernok.backend.dto.h5p.H5PPlayResponse;
import com.legymernok.backend.exception.InvalidRequestException;
import com.legymernok.backend.exception.ResourceConflictException;
import com.legymernok.backend.exception.ResourceNotFoundException;
import com.legymernok.backend.model.cadet.Cadet;
import com.legymernok.backend.model.h5p.H5PAttempt;
import com.legymernok.backend.model.h5p.H5PContent;
import com.legymernok.backend.model.h5p.H5PSession;
import com.legymernok.backend.model.mission.Mission;
import com.legymernok.backend.model.mission.MissionType;
import com.legymernok.backend.repository.ConnectTables.CadetMissionRepository;
import com.legymernok.backend.repository.cadet.CadetRepository;
import com.legymernok.backend.repository.h5p.H5PAttemptRepository;
import com.legymernok.backend.repository.h5p.H5PContentRepository;
import com.legymernok.backend.repository.h5p.H5PSessionRepository;
import com.legymernok.backend.repository.mission.MissionRepository;
import com.legymernok.backend.service.h5p.scoring.H5PScorer;
import com.legymernok.backend.service.h5p.scoring.H5PScorerRegistry;
import com.legymernok.backend.service.streak.StreakService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.UUID;

/**
 * H5P-missziók lejátszása: tartalom a helyes válaszok nélkül, beküldés szerver oldali
 * pontozással, médiafájlok kiszolgálása. A szerkesztés a {@link H5PContentService}-ben van.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class H5PPlayService {

    /** Egy beküldött válasz legfeljebb ekkora lehet (JSON, bájt). */
    static final int MAX_ANSWERS_JSON = 64 * 1024;

    private final H5PContentRepository contentRepository;
    private final H5PAttemptRepository attemptRepository;
    private final H5PSessionRepository sessionRepository;
    private final MissionRepository missionRepository;
    private final CadetRepository cadetRepository;
    private final CadetMissionRepository cadetMissionRepository;
    private final H5PScorerRegistry scorerRegistry;
    private final H5PStorageService storageService;
    private final StreakService streakService;
    private final ObjectMapper objectMapper;

    public record MediaFile(InputStream stream, String contentType) {}

    /** Nem readOnly: lépésenkénti típusnál itt jön létre (vagy folytatódik) a munkamenet. */
    @Transactional
    public H5PPlayResponse getPlay(UUID missionId) {
        Cadet cadet = getCurrentAuthenticatedUser();
        H5PContent content = loadContent(missionId);
        H5PScorer scorer = scorerFor(content);
        JsonNode contentJson = readJson(content.getContentJson());

        JsonNode playerContent;
        JsonNode sessionView = null;
        if (scorer.usesSession()) {
            H5PSession session = sessionRepository.findByCadetIdAndMissionId(cadet.getId(), missionId)
                    .orElseGet(() -> sessionRepository.save(H5PSession.builder()
                            .cadet(cadet)
                            .mission(content.getMission())
                            .state(writeJson(scorer.newSessionState(contentJson)))
                            .build()));
            ObjectNode state = readState(session);
            playerContent = scorer.sanitizeForPlayer(contentJson, state);
            sessionView = scorer.sessionView(contentJson, state);
        } else {
            playerContent = scorer.sanitizeForPlayer(contentJson);
        }

        return H5PPlayResponse.builder()
                .missionId(missionId)
                .title(content.getTitle())
                .mainLibrary(content.getMainLibrary())
                .content(playerContent)
                .session(sessionView)
                .meta(scorer.playerMeta(contentJson))
                .lastAttempt(attemptRepository.findFirstByCadetIdAndMissionIdOrderBySubmittedAtDesc(cadet.getId(), missionId)
                        .map(attempt -> toResponse(attempt, null))
                        .orElse(null))
                .build();
    }

    /** Lépésenkénti típus egy lépése (pl. villámkvíz: egy kérdés megválaszolása); a választ zárolja. */
    @Transactional
    public JsonNode step(UUID missionId, JsonNode step) {
        Cadet cadet = getCurrentAuthenticatedUser();
        H5PContent content = loadContent(missionId);
        H5PScorer scorer = scorerFor(content);
        if (!scorer.usesSession()) {
            throw new InvalidRequestException("Ennél a feladattípusnál nincs lépésenkénti kiértékelés.");
        }
        if (writeJson(step).length() > MAX_ANSWERS_JSON) {
            throw new InvalidRequestException("A beküldött válasz túl nagy.");
        }
        H5PSession session = sessionRepository.findForUpdate(cadet.getId(), missionId)
                .orElseThrow(() -> new InvalidRequestException("Előbb nyisd meg a feladatot."));
        ObjectNode state = readState(session);
        ObjectNode feedback = scorer.checkStep(readJson(content.getContentJson()), state, step);
        session.setState(writeJson(state));
        sessionRepository.save(session);
        return feedback;
    }

    @Transactional
    public H5PAttemptResponse submit(UUID missionId, JsonNode answers) {
        Cadet cadet = getCurrentAuthenticatedUser();
        H5PContent content = loadContent(missionId);
        if (writeJson(answers).getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_ANSWERS_JSON) {
            throw new InvalidRequestException("A beküldött válasz túl nagy.");
        }
        H5PScorer scorer = scorerFor(content);
        JsonNode contentJson = readJson(content.getContentJson());
        // enableRetry=false: a hivatalos lejátszóban egyetlen próbálkozás van — a szerver is ezt érvényesíti,
        // különben újratöltéssel/közvetlen hívással korlátlanul lehetne próbálkozni.
        boolean retryEnabled = scorer.retryEnabled(contentJson);
        if (!retryEnabled && attemptRepository.existsByCadetIdAndMissionId(cadet.getId(), missionId)) {
            throw new ResourceConflictException("H5PAttempt", "missionId", missionId,
                    "Ennél a feladatnál csak egy próbálkozás engedélyezett.");
        }
        String answersJson;
        H5PScorer.ScoreResult result;
        if (scorer.usesSession()) {
            // A pontszám a szerveren zárolt lépésekből jön, a kliens által küldött adat nem számít.
            H5PSession session = sessionRepository.findForUpdate(cadet.getId(), missionId)
                    .orElseThrow(() -> new InvalidRequestException("Előbb nyisd meg a feladatot."));
            result = scorer.scoreSession(contentJson, readState(session));
            answersJson = session.getState();
            sessionRepository.delete(session);
        } else {
            result = scorer.score(contentJson, answers, !retryEnabled);
            answersJson = writeJson(result.normalizedAnswers());
        }

        Mission mission = content.getMission();
        H5PAttempt attempt = attemptRepository.save(H5PAttempt.builder()
                .cadet(cadet)
                .mission(mission)
                .score(result.score())
                .maxScore(result.maxScore())
                .percentage(result.percentage())
                .passed(result.passed())
                .answers(answersJson)
                .build());

        if (result.passed()) {
            markCompleted(cadet, mission);
            streakService.recordActivity(cadet.getId());
        }
        log.info("H5P attempt for mission {} by '{}': {}/{} passed={}",
                missionId, cadet.getUsername(), result.score(), result.maxScore(), result.passed());
        return toResponse(attempt, result.feedback());
    }

    /** Médiafájl a tartalom mappájából; az útvonalat ugyanúgy validáljuk, mint importnál. */
    @Transactional(readOnly = true)
    public MediaFile openMedia(UUID missionId, String path) {
        String relative = H5PPackageService.validateMediaPath(path);
        H5PContent content = loadContent(missionId);
        try {
            return new MediaFile(storageService.openContentFile(content.getStorageKey(), relative), contentType(relative));
        } catch (java.nio.file.NoSuchFileException e) {
            throw new ResourceNotFoundException("H5PMedia", "path", relative);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Upsert (ON CONFLICT): két egyidejű első sikeres beküldés se bukjon unique-sértéssel. */
    private void markCompleted(Cadet cadet, Mission mission) {
        cadetMissionRepository.upsertCompleted(cadet.getId(), mission.getId());
    }

    private ObjectNode readState(H5PSession session) {
        JsonNode node = readJson(session.getState());
        if (!(node instanceof ObjectNode state)) {
            throw new IllegalStateException("Corrupt H5P session state");
        }
        return state;
    }

    private H5PContent loadContent(UUID missionId) {
        Mission mission = missionRepository.findById(missionId)
                .orElseThrow(() -> new ResourceNotFoundException("Mission", "id", missionId));
        if (mission.getMissionType() != MissionType.H5P) {
            throw new InvalidRequestException("A misszió nem H5P típusú.");
        }
        return contentRepository.findByMissionId(missionId)
                .orElseThrow(() -> new ResourceNotFoundException("H5PContent", "missionId", missionId));
    }

    private H5PScorer scorerFor(H5PContent content) {
        return scorerRegistry.find(content.getMainLibrary())
                .orElseThrow(() -> new InvalidRequestException("Ez a H5P-típus még nem játszható le."));
    }

    private H5PAttemptResponse toResponse(H5PAttempt attempt, JsonNode feedback) {
        return H5PAttemptResponse.builder()
                .score(attempt.getScore())
                .maxScore(attempt.getMaxScore())
                .percentage(attempt.getPercentage())
                .passed(attempt.isPassed())
                .submittedAt(attempt.getSubmittedAt())
                .feedback(feedback)
                .build();
    }

    static String contentType(String path) {
        String lower = path.toLowerCase(java.util.Locale.ROOT);
        String ext = lower.substring(lower.lastIndexOf('.') + 1);
        return switch (ext) {
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            case "gif" -> "image/gif";
            case "webp" -> "image/webp";
            case "bmp" -> "image/bmp";
            case "mp3" -> "audio/mpeg";
            case "m4a" -> "audio/mp4";
            case "wav" -> "audio/wav";
            case "ogg", "oga" -> "audio/ogg";
            case "mp4" -> "video/mp4";
            case "webm" -> "video/webm";
            case "ogv" -> "video/ogg";
            case "vtt", "webvtt" -> "text/vtt";
            case "pdf" -> "application/pdf";
            default -> "text/plain";
        };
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
