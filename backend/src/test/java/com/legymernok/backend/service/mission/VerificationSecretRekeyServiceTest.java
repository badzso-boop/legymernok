package com.legymernok.backend.service.mission;

import com.legymernok.backend.integration.GiteaService;
import com.legymernok.backend.repository.ConnectTables.CadetMissionRepository;
import com.legymernok.backend.repository.mission.MissionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** #65: minden template és kadét-repó újrakulcsolása — hibánál nem áll meg, a végén összesít. */
@ExtendWith(MockitoExtension.class)
class VerificationSecretRekeyServiceTest {

    @Mock private GiteaService giteaService;
    @Mock private MissionRepository missionRepository;
    @Mock private CadetMissionRepository cadetMissionRepository;
    @InjectMocks private VerificationSecretRekeyService service;

    @Test
    void rekeysEveryTemplateAndCadetRepo_continuesPastFailures_andSummarizes() {
        UUID m1 = UUID.randomUUID();
        UUID m2 = UUID.randomUUID();
        when(missionRepository.findIdsWithTemplateRepository()).thenReturn(List.of(m1, m2));
        when(cadetMissionRepository.findAllRepositoryUrls()).thenReturn(Arrays.asList(
                "http://gitea:3000/legymernok_admin/cadet-anna-" + m1 + ".git",
                "http://gitea:3000/legymernok_admin/cadet-bela-" + m1,
                "",
                null));
        lenient().doThrow(new RuntimeException("404")).when(giteaService).setVerificationSecret(m2.toString());

        VerificationSecretRekeyService.Summary summary = service.rekeyAll();

        verify(giteaService).setVerificationSecret(m1.toString());
        verify(giteaService).setVerificationSecret(m2.toString());
        verify(giteaService).setVerificationSecret("cadet-anna-" + m1);
        verify(giteaService).setVerificationSecret("cadet-bela-" + m1);
        verifyNoMoreInteractions(giteaService);
        assertEquals(4, summary.total());
        assertEquals(3, summary.succeeded());
        assertEquals(List.of(m2.toString()), summary.failed());
    }

    @Test
    void doesNothingOnStartup_unlessEnabled() {
        service.rekeyOnStartupIfEnabled();
        verifyNoInteractions(giteaService, missionRepository, cadetMissionRepository);
    }
}
