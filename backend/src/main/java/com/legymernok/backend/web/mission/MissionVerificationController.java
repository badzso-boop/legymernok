package com.legymernok.backend.web.mission;

import com.legymernok.backend.model.mission.VerificationStatus;
import com.legymernok.backend.service.mission.MissionLogService;
import com.legymernok.backend.service.mission.MissionService;
import com.legymernok.backend.service.mission.VerificationSecrets;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

@RestController
@RequestMapping("/api/mission-verification")
@RequiredArgsConstructor
@Slf4j
public class MissionVerificationController {

    private final MissionService missionService;
    private final MissionLogService missionLogService;

    @Value("${mission.verification.secret}")
    private String verificationSecret;

    private static final int MAX_LOG_LINES = 200;
    private static final int MAX_LINE_LENGTH = 500;
    private static final String RESERVED_LOG_PREFIX = "[STATUS_UPDATED]";

    private boolean isValidSecret(String secret) {
        return MessageDigest.isEqual(
                verificationSecret.getBytes(StandardCharsets.UTF_8),
                secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Honnan jön a CI-futás (#65): a misszió saját template repójából, vagy egy kadét munkarepójából
     * ({@code cadet-<username>-<missionId>}). A {@code repository} paramétert a mission-verifier action küldi;
     * hiányában (régi verifier) template-futásnak tekintjük, mint eddig.
     */
    record CallbackSource(String cadetUsername) {
        boolean isCadet() {
            return cadetUsername != null;
        }
    }

    /** @return a forrás, vagy null, ha a repónév nem ehhez a misszióhoz tartozik */
    static CallbackSource resolveSource(UUID missionId, String repository) {
        if (repository == null || repository.isBlank() || repository.equals(missionId.toString())) {
            return new CallbackSource(null);
        }
        String prefix = "cadet-";
        String suffix = "-" + missionId;
        if (repository.startsWith(prefix) && repository.endsWith(suffix)
                && repository.length() > prefix.length() + suffix.length()) {
            return new CallbackSource(repository.substring(prefix.length(), repository.length() - suffix.length()));
        }
        return null;
    }

    /**
     * A template-futás csak a globális titokkal hitelesíthet. A kadét-repó a saját, repónévből származtatott titkát
     * kapja (VerificationSecrets); a #65 előtt létrehozott kadét-repóknak még a globális van, ezt is elfogadjuk.
     */
    private boolean isAuthorized(CallbackSource source, String repository, String secret) {
        if (secret == null) return false;
        if (!source.isCadet()) return isValidSecret(secret);
        return VerificationSecrets.matches(VerificationSecrets.forRepository(verificationSecret, repository), secret)
                || isValidSecret(secret);
    }

    @PostMapping("/{missionId}/callback")
    public ResponseEntity<Void> handleVerificationCallback(
            @PathVariable UUID missionId,
            @RequestParam String status,
            @RequestParam(required = false) String repository,
            @RequestHeader("X-Verification-Secret") String secret) {

        CallbackSource source = resolveSource(missionId, repository);
        if (source == null) {
            log.warn("Verification callback for mission {} from an unrelated repository", missionId);
            return ResponseEntity.badRequest().build();
        }
        if (!isAuthorized(source, repository, secret)) {
            log.warn("Unauthorized access to mission verification callback for mission ID: {}. Invalid secret.", missionId);
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);
        }

        VerificationStatus verificationStatus;
        try {
            verificationStatus = VerificationStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            log.warn("Invalid verification status '{}' received for mission {}", status, missionId);
            return ResponseEntity.badRequest().build();
        }

        if (source.isCadet()) {
            // A kadét futása CSAK a saját eredményét érinti, a misszió globális státuszát nem (#65).
            if (verificationStatus != VerificationStatus.SUCCESS && verificationStatus != VerificationStatus.FAILED) {
                return ResponseEntity.badRequest().build();
            }
            log.info("Received cadet verification callback for mission {} (cadet '{}'): {}",
                    missionId, source.cadetUsername(), verificationStatus);
            missionService.recordCadetVerification(missionId, source.cadetUsername(), verificationStatus);
            return ResponseEntity.ok().build();
        }

        log.info("Received verification callback for mission {}: {}", missionId, verificationStatus);

        missionService.updateMissionVerificationStatus(missionId, verificationStatus);

        missionLogService.sendMissionLog(missionId, "[STATUS_UPDATED]:" + verificationStatus);

        return ResponseEntity.ok().build();
    }

    @PostMapping(value = "/{missionId}/logs", consumes = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<Void> streamLogs(
            @PathVariable UUID missionId,
            @RequestParam(required = false) String repository,
            @RequestHeader("X-Verification-Secret") String secret,
            HttpServletRequest request) {

        CallbackSource source = resolveSource(missionId, repository);
        if (source == null) {
            return ResponseEntity.badRequest().build();
        }
        if (!isAuthorized(source, repository, secret)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (source.isCadet()) {
            // A misszió közös topicját a Forge-szerkesztő (a misszió szerzője) figyeli: egy kadét tesztkimenete nem
            // kerülhet oda (#65). Kadét-oldali élő log-nézet még nincs, ezért a streamet itt nem továbbítjuk.
            return ResponseEntity.ok().build();
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(request.getInputStream()))) {
            String line;
            int lineCount = 0;
            while ((line = reader.readLine()) != null) {
                if (++lineCount > MAX_LOG_LINES) {
                    log.warn("Log stream exceeded max line limit ({}) for mission {}", MAX_LOG_LINES, missionId);
                    break;
                }
                if (line.startsWith(RESERVED_LOG_PREFIX)) {
                    log.warn("Filtered reserved log prefix '{}' in stream for mission {}", RESERVED_LOG_PREFIX, missionId);
                    continue;
                }
                if (line.length() > MAX_LINE_LENGTH) {
                    line = line.substring(0, MAX_LINE_LENGTH) + "...[TRUNCATED]";
                }
                missionLogService.sendMissionLog(missionId, line);
            }
        } catch (IOException e) {
            log.error("Error reading log stream for mission {}", missionId, e);
        }

        return ResponseEntity.ok().build();
    }
}
