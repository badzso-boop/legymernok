package com.legymernok.backend.service.mission;

import com.legymernok.backend.integration.GiteaService;
import com.legymernok.backend.repository.ConnectTables.CadetMissionRepository;
import com.legymernok.backend.repository.mission.MissionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Újrakulcsolja a CI-verifikációs titkot minden admin-tulajdonú repóban (#65): minden misszió-template repó és minden
 * {@code CadetMission} munkarepó (típustól függetlenül — egy misszió típusa utólag változhat) a repónevéből származtatott titkot kapja ({@link VerificationSecrets}).
 * Idempotens (a Gitea PUT felülír), egy repó hibája nem állítja meg, a végén összesítő kerül a logba.
 *
 * <p>Futtatás: {@code mission.verification.rekey-on-startup=true} mellett az indulás után egyszer, háttérszálon. Nem
 * webes végpont, mert a művelet mindig a globális titok változásához (env var → újraindítás) vagy egy deployhoz
 * kötődik: így nem kell hozzá új permission, admin-token és nyitott HTTP-felület sem.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class VerificationSecretRekeyService {

    private final GiteaService giteaService;
    private final MissionRepository missionRepository;
    private final CadetMissionRepository cadetMissionRepository;

    @Value("${mission.verification.rekey-on-startup:false}")
    private boolean rekeyOnStartup;

    public record Summary(int total, int succeeded, List<String> failed) {
    }

    @EventListener(ApplicationReadyEvent.class)
    public void rekeyOnStartupIfEnabled() {
        if (!rekeyOnStartup) return;
        Thread thread = new Thread(() -> {
            try {
                rekeyAll();
            } catch (Exception e) {
                log.error("Verification secret rekey aborted", e);
            }
        }, "verification-secret-rekey");
        thread.setDaemon(true);
        thread.start();
    }

    public Summary rekeyAll() {
        Set<String> repoNames = new LinkedHashSet<>();
        for (UUID missionId : missionRepository.findIdsWithTemplateRepository()) {
            repoNames.add(missionId.toString());
        }
        for (String url : cadetMissionRepository.findAllRepositoryUrls()) {
            String name = repoNameFromUrl(url);
            if (name != null) repoNames.add(name);
        }

        log.info("Verification secret rekey started for {} repositories", repoNames.size());
        List<String> failed = new ArrayList<>();
        for (String repoName : repoNames) {
            try {
                giteaService.setVerificationSecret(repoName);
            } catch (Exception e) {
                failed.add(repoName);
                log.warn("Verification secret rekey failed for repository '{}': {}", repoName, e.getMessage());
            }
        }
        Summary summary = new Summary(repoNames.size(), repoNames.size() - failed.size(), failed);
        if (failed.isEmpty()) {
            log.info("Verification secret rekey finished: {}/{} repositories OK", summary.succeeded(), summary.total());
        } else {
            log.warn("Verification secret rekey finished WITH ERRORS: {}/{} repositories OK, failed: {}",
                    summary.succeeded(), summary.total(), failed);
        }
        return summary;
    }

    static String repoNameFromUrl(String url) {
        if (url == null || url.isBlank()) return null;
        String last = url.substring(url.lastIndexOf('/') + 1);
        if (last.endsWith(".git")) last = last.substring(0, last.length() - 4);
        return last.isBlank() ? null : last;
    }
}
