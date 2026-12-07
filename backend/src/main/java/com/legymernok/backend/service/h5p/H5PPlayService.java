package com.legymernok.backend.service.h5p;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.legymernok.backend.dto.h5p.H5PAttemptResponse;
import com.legymernok.backend.dto.h5p.H5PPlayResponse;
import com.legymernok.backend.exception.InvalidRequestException;
import com.legymernok.backend.exception.ResourceNotFoundException;
import com.legymernok.backend.model.ConnectTable.CadetMission;
import com.legymernok.backend.model.cadet.Cadet;
import com.legymernok.backend.model.h5p.H5PAttempt;
import com.legymernok.backend.model.h5p.H5PContent;
import com.legymernok.backend.model.mission.Mission;
import com.legymernok.backend.model.mission.MissionStatus;
import com.legymernok.backend.model.mission.MissionType;
import com.legymernok.backend.repository.ConnectTables.CadetMissionRepository;
import com.legymernok.backend.repository.cadet.CadetRepository;
import com.legymernok.backend.repository.h5p.H5PAttemptRepository;
import com.legymernok.backend.repository.h5p.H5PContentRepository;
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
import java.time.Instant;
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
    private final MissionRepository missionRepository;
    private final CadetRepository cadetRepository;
    private final CadetMissionRepository cadetMissionRepository;
    private final H5PScorerRegistry scorerRegistry;
    private final H5PStorageService storageService;
    private final StreakService streakService;
    private final ObjectMapper objectMapper;

    public record MediaFile(InputStream stream, String contentType) {}

    @Transactional(readOnly = true)
    public H5PPlayResponse getPlay(UUID missionId) {
        Cadet cadet = getCurrentAuthenticatedUser();
        H5PContent content = loadContent(missionId);
        H5PScorer scorer = scorerFor(content);
        JsonNode contentJson = readJson(content.getContentJson());

        return H5PPlayResponse.builder()
                .missionId(missionId)
                .title(content.getTitle())
                .mainLibrary(content.getMainLibrary())
                .content(scorer.sanitizeForPlayer(contentJson))
                .meta(scorer.playerMeta(contentJson))
                .lastAttempt(attemptRepository.findFirstByCadetIdAndMissionIdOrderBySubmittedAtDesc(cadet.getId(), missionId)
                        .map(attempt -> toResponse(attempt, null))
                        .orElse(null))
                .build();
    }

    @Transactional
    public H5PAttemptResponse submit(UUID missionId, JsonNode answers) {
        Cadet cadet = getCurrentAuthenticatedUser();
        H5PContent content = loadContent(missionId);
        String answersJson = writeJson(answers);
        if (answersJson.length() > MAX_ANSWERS_JSON) {
            throw new InvalidRequestException("A beküldött válasz túl nagy.");
        }
        H5PScorer.ScoreResult result = scorerFor(content).score(readJson(content.getContentJson()), answers);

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

    private void markCompleted(Cadet cadet, Mission mission) {
        CadetMission cadetMission = cadetMissionRepository.findByCadetIdAndMissionId(cadet.getId(), mission.getId())
                .orElseGet(() -> CadetMission.builder()
                        .cadet(cadet)
                        .mission(mission)
                        .startedAt(Instant.now())
                        .build());
        if (cadetMission.getStatus() != MissionStatus.COMPLETED) {
            cadetMission.setStatus(MissionStatus.COMPLETED);
            cadetMission.setCompletedAt(Instant.now());
            cadetMissionRepository.save(cadetMission);
        }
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
