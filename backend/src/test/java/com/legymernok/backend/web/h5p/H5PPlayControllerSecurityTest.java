package com.legymernok.backend.web.h5p;

import com.legymernok.backend.config.SecurityConfig;
import com.legymernok.backend.dto.h5p.H5PAttemptResponse;
import com.legymernok.backend.dto.h5p.H5PPlayResponse;
import com.legymernok.backend.security.JwtAuthenticationFilter;
import com.legymernok.backend.security.JwtService;
import com.legymernok.backend.service.h5p.H5PPlayService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayInputStream;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(H5PPlayController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class H5PPlayControllerSecurityTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private H5PPlayService playService;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private UserDetailsService userDetailsService;

    private final UUID missionId = UUID.randomUUID();

    @Test
    void play_anonymous_isRejected() throws Exception {
        mockMvc.perform(get("/api/h5p/missions/{id}/play", missionId)).andExpect(status().isForbidden());
        verifyNoInteractions(playService);
    }

    @Test
    @WithMockUser(authorities = {"mission:read"})
    void play_cadet_isAllowed() throws Exception {
        when(playService.getPlay(missionId)).thenReturn(H5PPlayResponse.builder().build());
        mockMvc.perform(get("/api/h5p/missions/{id}/play", missionId)).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"mission:read"})
    void submit_withoutMissionStart_isForbidden() throws Exception {
        mockMvc.perform(post("/api/h5p/missions/{id}/attempts", missionId).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"answers\":{\"answer\":true}}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(playService);
    }

    @Test
    @WithMockUser(authorities = {"mission:start"})
    void submit_withMissionStart_isAllowed() throws Exception {
        when(playService.submit(eq(missionId), any())).thenReturn(H5PAttemptResponse.builder().passed(true).build());
        mockMvc.perform(post("/api/h5p/missions/{id}/attempts", missionId).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"answers\":{\"answer\":true}}"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"mission:start"})
    void submit_missingAnswers_isBadRequest() throws Exception {
        mockMvc.perform(post("/api/h5p/missions/{id}/attempts", missionId).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(playService);
    }

    @Test
    @WithMockUser(authorities = {"mission:read"})
    void media_setsNosniffAndSandboxHeaders() throws Exception {
        when(playService.openMedia(missionId, "images/a.png"))
                .thenReturn(new H5PPlayService.MediaFile(new ByteArrayInputStream(new byte[]{1}), "image/png"));
        MvcResult result = mockMvc.perform(get("/api/h5p/missions/{id}/media", missionId).param("path", "images/a.png"))
                .andExpect(request().asyncStarted())
                .andReturn();
        mockMvc.perform(asyncDispatch(result))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Content-Security-Policy", "sandbox; default-src 'none'"))
                .andExpect(content().contentType("image/png"));
    }

    /** Valódi (JWT-s) belépéssel: a fájl végén futó aszinkron dispatch már nem hordoz bejelentkezést. */
    @Test
    void media_withJwt_completesTheAsyncDispatch() throws Exception {
        when(jwtService.extractUsername("tok")).thenReturn("kadet");
        org.springframework.security.core.userdetails.UserDetails cadet =
                org.springframework.security.core.userdetails.User.withUsername("kadet").password("x").authorities("mission:read").build();
        when(userDetailsService.loadUserByUsername("kadet")).thenReturn(cadet);
        when(jwtService.isTokenValid("tok", cadet)).thenReturn(true);
        when(playService.openMedia(missionId, "images/a.png"))
                .thenReturn(new H5PPlayService.MediaFile(new ByteArrayInputStream(new byte[]{1, 2}), "image/png"));

        MvcResult result = mockMvc.perform(get("/api/h5p/missions/{id}/media", missionId).param("path", "images/a.png")
                        .header("Authorization", "Bearer tok"))
                .andExpect(request().asyncStarted())
                .andReturn();
        mockMvc.perform(asyncDispatch(result))
                .andExpect(status().isOk())
                .andExpect(content().bytes(new byte[]{1, 2}));
    }

    @Test
    void media_anonymous_isRejected() throws Exception {
        mockMvc.perform(get("/api/h5p/missions/{id}/media", missionId).param("path", "a.png"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(playService);
    }

    @Test
    @WithMockUser(authorities = {"mission:read"})
    void step_withoutMissionStart_isForbidden() throws Exception {
        mockMvc.perform(post("/api/h5p/missions/{id}/steps", missionId).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"step\":{\"question\":0,\"answer\":1}}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(playService);
    }

    @Test
    @WithMockUser(authorities = {"mission:start"})
    void step_missingBody_isBadRequest_andValidStepIsAllowed() throws Exception {
        mockMvc.perform(post("/api/h5p/missions/{id}/steps", missionId).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        when(playService.step(eq(missionId), any())).thenReturn(new com.fasterxml.jackson.databind.ObjectMapper().createObjectNode());
        mockMvc.perform(post("/api/h5p/missions/{id}/steps", missionId).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"step\":{\"question\":0,\"answer\":1}}"))
                .andExpect(status().isOk());
    }
}
