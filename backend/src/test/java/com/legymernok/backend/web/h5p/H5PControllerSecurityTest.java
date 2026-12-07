package com.legymernok.backend.web.h5p;

import com.legymernok.backend.config.SecurityConfig;
import com.legymernok.backend.dto.h5p.H5PContentResponse;
import com.legymernok.backend.security.JwtAuthenticationFilter;
import com.legymernok.backend.security.JwtService;
import com.legymernok.backend.service.h5p.H5PContentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(H5PController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class H5PControllerSecurityTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private H5PContentService contentService;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private UserDetailsService userDetailsService;

    private final UUID missionId = UUID.randomUUID();
    private final MockMultipartFile file =
            new MockMultipartFile("file", "x.h5p", "application/zip", new byte[]{1, 2, 3});

    private static final String VALID_BODY = """
            {"mainLibrary":"H5P.MultiChoice","title":"Kvíz","content":{"question":"?"}}
            """;

    @Test
    void import_anonymous_isRejected() throws Exception {
        mockMvc.perform(multipart("/api/h5p/missions/{id}/import", missionId).file(file).with(csrf()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(contentService);
    }

    @Test
    @WithMockUser(authorities = {"mission:create", "mission:edit", "h5p:edit"})
    void import_withoutH5pImport_isForbidden() throws Exception {
        mockMvc.perform(multipart("/api/h5p/missions/{id}/import", missionId).file(file).with(csrf()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(contentService);
    }

    @Test
    @WithMockUser(authorities = {"h5p:import"})
    void import_withH5pImport_isAllowed() throws Exception {
        when(contentService.importPackage(eq(missionId), any())).thenReturn(H5PContentResponse.builder().build());
        mockMvc.perform(multipart("/api/h5p/missions/{id}/import", missionId).file(file).with(csrf()))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"h5p:import"})
    void import_emptyFile_isBadRequest() throws Exception {
        MockMultipartFile empty = new MockMultipartFile("file", "x.h5p", "application/zip", new byte[0]);
        mockMvc.perform(multipart("/api/h5p/missions/{id}/import", missionId).file(empty).with(csrf()))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(contentService);
    }

    @Test
    @WithMockUser(authorities = {"mission:read", "mission:edit"})
    void getContent_withoutH5pEdit_isForbidden() throws Exception {
        mockMvc.perform(get("/api/h5p/missions/{id}/content", missionId))
                .andExpect(status().isForbidden());
        verifyNoInteractions(contentService);
    }

    @Test
    @WithMockUser(authorities = {"h5p:edit_any"})
    void getContent_withEditAny_isAllowed() throws Exception {
        when(contentService.getForEditor(missionId)).thenReturn(H5PContentResponse.builder().build());
        mockMvc.perform(get("/api/h5p/missions/{id}/content", missionId))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"h5p:edit"})
    void putContent_withH5pEdit_isAllowed() throws Exception {
        when(contentService.saveContent(eq(missionId), any())).thenReturn(H5PContentResponse.builder().build());
        mockMvc.perform(put("/api/h5p/missions/{id}/content", missionId).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"h5p:edit"})
    void putContent_missingFields_isBadRequest() throws Exception {
        mockMvc.perform(put("/api/h5p/missions/{id}/content", missionId).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(contentService);
    }

    @Test
    @WithMockUser(authorities = {"mission:read"})
    void putContent_cadet_isForbidden() throws Exception {
        mockMvc.perform(put("/api/h5p/missions/{id}/content", missionId).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden());
        verifyNoInteractions(contentService);
    }

    @Test
    @WithMockUser(authorities = {"h5p:edit"})
    void export_withoutH5pExport_isForbidden() throws Exception {
        mockMvc.perform(get("/api/h5p/missions/{id}/export", missionId))
                .andExpect(status().isForbidden());
        verifyNoInteractions(contentService);
    }

    @Test
    @WithMockUser(authorities = {"h5p:export"})
    void export_withH5pExport_returnsAttachment() throws Exception {
        when(contentService.exportPackage(missionId))
                .thenReturn(new H5PContentService.ExportedPackage("mission-" + missionId + ".h5p", out -> out.write(1)));
        MvcResult result = mockMvc.perform(get("/api/h5p/missions/{id}/export", missionId))
                .andExpect(request().asyncStarted())
                .andReturn();
        mockMvc.perform(asyncDispatch(result))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"mission-" + missionId + ".h5p\""));
    }
}
