package com.legymernok.backend.web.mission;

import com.legymernok.backend.config.SecurityConfig;
import com.legymernok.backend.model.mission.VerificationStatus;
import com.legymernok.backend.security.JwtAuthenticationFilter;
import com.legymernok.backend.security.JwtService;
import com.legymernok.backend.service.mission.MissionLogService;
import com.legymernok.backend.service.mission.MissionService;
import com.legymernok.backend.service.mission.VerificationSecrets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * #65: a CI-callback forrás szerint — a misszió template repója a misszió globális státuszát írja, egy kadét
 * munkarepója csak a kadét saját eredményét; a kadét-repó a repónevéből származtatott titokkal hitelesít.
 */
@WebMvcTest(MissionVerificationController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = "mission.verification.secret=global-test-secret")
class MissionVerificationControllerTest {

    private static final String GLOBAL = "global-test-secret";

    @Autowired private MockMvc mockMvc;

    @MockitoBean private MissionService missionService;
    @MockitoBean private MissionLogService missionLogService;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private UserDetailsService userDetailsService;

    private final UUID missionId = UUID.randomUUID();
    private final String cadetRepo = "cadet-kadet-" + missionId;

    private org.springframework.test.web.servlet.ResultActions callback(String status, String repository, String secret) throws Exception {
        var request = post("/api/mission-verification/{id}/callback", missionId).param("status", status)
                .header("X-Verification-Secret", secret);
        if (repository != null) request.param("repository", repository);
        return mockMvc.perform(request);
    }

    @Test
    void templateRun_withoutRepositoryParam_updatesTheMissionStatus_likeBefore() throws Exception {
        callback("SUCCESS", null, GLOBAL).andExpect(status().isOk());
        verify(missionService).updateMissionVerificationStatus(missionId, VerificationStatus.SUCCESS);
        verify(missionService, never()).recordCadetVerification(any(), any(), any());
    }

    @Test
    void templateRun_namedByMissionId_updatesTheMissionStatus() throws Exception {
        callback("FAILED", missionId.toString(), GLOBAL).andExpect(status().isOk());
        verify(missionService).updateMissionVerificationStatus(missionId, VerificationStatus.FAILED);
    }

    @Test
    void templateRun_withTheSecretDerivedFromTheMissionId_isAccepted_withOrWithoutRepositoryParam() throws Exception {
        String templateSecret = VerificationSecrets.forRepository(GLOBAL, missionId.toString());
        callback("SUCCESS", missionId.toString(), templateSecret).andExpect(status().isOk());
        callback("FAILED", null, templateSecret).andExpect(status().isOk());
        verify(missionService).updateMissionVerificationStatus(missionId, VerificationStatus.SUCCESS);
        verify(missionService).updateMissionVerificationStatus(missionId, VerificationStatus.FAILED);
    }

    @Test
    void aTemplateSecret_cannotReportForACadet_orForAnotherMission() throws Exception {
        String templateSecret = VerificationSecrets.forRepository(GLOBAL, missionId.toString());
        callback("SUCCESS", cadetRepo, templateSecret).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/mission-verification/{id}/callback", UUID.randomUUID()).param("status", "SUCCESS")
                        .header("X-Verification-Secret", templateSecret))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(missionService);
    }

    @Test
    void cadetRun_recordsOnlyTheCadetsResult_andNeverTheMissionStatus() throws Exception {
        callback("FAILED", cadetRepo, VerificationSecrets.forRepository(GLOBAL, cadetRepo)).andExpect(status().isOk());
        verify(missionService).recordCadetVerification(missionId, "kadet", VerificationStatus.FAILED);
        verify(missionService, never()).updateMissionVerificationStatus(any(), any());
        verify(missionLogService, never()).sendMissionLog(any(), any());
    }

    @Test
    void cadetRun_usernameWithDashes_isParsedFromTheRepositoryName() throws Exception {
        String repo = "cadet-nagy-bela-" + missionId;
        callback("SUCCESS", repo, VerificationSecrets.forRepository(GLOBAL, repo)).andExpect(status().isOk());
        verify(missionService).recordCadetVerification(missionId, "nagy-bela", VerificationStatus.SUCCESS);
    }

    @Test
    void cadetRun_fromALegacyRepoWithTheGlobalSecret_isStillAccepted() throws Exception {
        callback("SUCCESS", cadetRepo, GLOBAL).andExpect(status().isOk());
        verify(missionService).recordCadetVerification(missionId, "kadet", VerificationStatus.SUCCESS);
    }

    @Test
    void aCadetsSecret_cannotReportForTheTemplate_orForAnotherCadet() throws Exception {
        String cadetSecret = VerificationSecrets.forRepository(GLOBAL, cadetRepo);
        callback("SUCCESS", null, cadetSecret).andExpect(status().isUnauthorized());
        callback("SUCCESS", missionId.toString(), cadetSecret).andExpect(status().isUnauthorized());
        callback("SUCCESS", "cadet-masik-" + missionId, cadetSecret).andExpect(status().isUnauthorized());
        verifyNoInteractions(missionService);
    }

    @Test
    void unrelatedRepository_isRejected() throws Exception {
        callback("SUCCESS", "cadet-kadet-" + UUID.randomUUID(), GLOBAL).andExpect(status().isBadRequest());
        callback("SUCCESS", "something-else", GLOBAL).andExpect(status().isBadRequest());
        verifyNoInteractions(missionService);
    }

    @Test
    void cadetRun_onlySuccessOrFailedAreAccepted() throws Exception {
        callback("APPROVED", cadetRepo, VerificationSecrets.forRepository(GLOBAL, cadetRepo)).andExpect(status().isBadRequest());
        verifyNoInteractions(missionService);
    }

    @Test
    void cadetLogs_areNotBroadcastToTheMissionTopic_templateLogsAre() throws Exception {
        mockMvc.perform(post("/api/mission-verification/{id}/logs", missionId).param("repository", cadetRepo)
                        .header("X-Verification-Secret", VerificationSecrets.forRepository(GLOBAL, cadetRepo))
                        .contentType(MediaType.TEXT_PLAIN).content("FAIL test.js\n"))
                .andExpect(status().isOk());
        verify(missionLogService, never()).sendMissionLog(any(), any());

        mockMvc.perform(post("/api/mission-verification/{id}/logs", missionId)
                        .header("X-Verification-Secret", GLOBAL)
                        .contentType(MediaType.TEXT_PLAIN).content("PASS test.js\n"))
                .andExpect(status().isOk());
        verify(missionLogService).sendMissionLog(eq(missionId), eq("PASS test.js"));
    }

    @Test
    void derivedSecret_isStableAndRepositorySpecific() {
        assertThat(VerificationSecrets.forRepository(GLOBAL, cadetRepo)).isEqualTo(VerificationSecrets.forRepository(GLOBAL, cadetRepo));
        assertThat(VerificationSecrets.forRepository(GLOBAL, cadetRepo)).isNotEqualTo(VerificationSecrets.forRepository(GLOBAL, "cadet-x-" + missionId));
        assertThat(VerificationSecrets.forRepository(GLOBAL, cadetRepo)).isNotEqualTo(GLOBAL);
    }
}
