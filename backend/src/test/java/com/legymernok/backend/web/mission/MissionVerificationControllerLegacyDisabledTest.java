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

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * #65: {@code mission.verification.accept-legacy-secret=false} mellett a globális titok semmilyen repó nevében nem
 * hitelesít (callback és log-stream), csak a repónévből származtatott.
 */
@WebMvcTest(MissionVerificationController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = {
        "mission.verification.secret=global-test-secret",
        "mission.verification.accept-legacy-secret=false"})
class MissionVerificationControllerLegacyDisabledTest {

    private static final String GLOBAL = "global-test-secret";

    @Autowired private MockMvc mockMvc;

    @MockitoBean private MissionService missionService;
    @MockitoBean private MissionLogService missionLogService;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private UserDetailsService userDetailsService;

    private final UUID missionId = UUID.randomUUID();
    private final String cadetRepo = "cadet-kadet-" + missionId;

    private org.springframework.test.web.servlet.ResultActions callback(String repository, String secret) throws Exception {
        var request = post("/api/mission-verification/{id}/callback", missionId).param("status", "SUCCESS")
                .header("X-Verification-Secret", secret);
        if (repository != null) request.param("repository", repository);
        return mockMvc.perform(request);
    }

    @Test
    void theGlobalSecret_isRejected_forTemplateAndCadetRuns() throws Exception {
        callback(null, GLOBAL).andExpect(status().isUnauthorized());
        callback(missionId.toString(), GLOBAL).andExpect(status().isUnauthorized());
        callback(cadetRepo, GLOBAL).andExpect(status().isUnauthorized());
        verifyNoInteractions(missionService);
    }

    @Test
    void theGlobalSecret_isRejected_onTheLogStream() throws Exception {
        mockMvc.perform(post("/api/mission-verification/{id}/logs", missionId)
                        .header("X-Verification-Secret", GLOBAL)
                        .contentType(MediaType.TEXT_PLAIN).content("PASS test.js\n"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(missionLogService);
    }

    @Test
    void derivedSecrets_stillWork() throws Exception {
        callback(null, VerificationSecrets.forRepository(GLOBAL, missionId.toString())).andExpect(status().isOk());
        callback(cadetRepo, VerificationSecrets.forRepository(GLOBAL, cadetRepo)).andExpect(status().isOk());
        verify(missionService).updateMissionVerificationStatus(missionId, VerificationStatus.SUCCESS);
        verify(missionService).recordCadetVerification(missionId, "kadet", VerificationStatus.SUCCESS);
    }
}
