package com.legymernok.backend.web.h5p;

import com.legymernok.backend.config.SecurityConfig;
import com.legymernok.backend.security.JwtAuthenticationFilter;
import com.legymernok.backend.security.JwtService;
import com.legymernok.backend.service.h5p.H5PLibraryService;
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

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A library-telepítés futtatható kódot hoz be: csak h5p:manage_libraries joggal. */
@WebMvcTest(H5PLibraryController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class H5PLibraryControllerSecurityTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private H5PLibraryService libraryService;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private UserDetailsService userDetailsService;

    private final MockMultipartFile file = new MockMultipartFile("file", "x.h5p", "application/zip", new byte[]{1});

    @Test
    void install_anonymous_isRejected() throws Exception {
        mockMvc.perform(multipart("/api/h5p/libraries").file(file).with(csrf())).andExpect(status().isForbidden());
        verifyNoInteractions(libraryService);
    }

    @Test
    @WithMockUser(authorities = {"h5p:create", "h5p:import", "h5p:edit_any"})
    void install_withoutManageLibraries_isForbidden() throws Exception {
        mockMvc.perform(multipart("/api/h5p/libraries").file(file).with(csrf())).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/h5p/libraries")).andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/h5p/libraries/{id}", UUID.randomUUID()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":true}")).andExpect(status().isForbidden());
        verifyNoInteractions(libraryService);
    }

    @Test
    @WithMockUser(authorities = {"h5p:manage_libraries"})
    void install_withManageLibraries_isAllowed() throws Exception {
        when(libraryService.install(any())).thenReturn(List.of());
        mockMvc.perform(multipart("/api/h5p/libraries").file(file).with(csrf())).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"h5p:manage_libraries"})
    void update_requiresEnabledField() throws Exception {
        mockMvc.perform(patch("/api/h5p/libraries/{id}", UUID.randomUUID()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
        verifyNoInteractions(libraryService);
    }
}
