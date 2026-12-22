package com.legymernok.backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.legymernok.backend.service.featureflag.FeatureFlagService;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PathFeatureGateFilterTest {

    @Mock private FeatureFlagService featureFlagService;
    @Mock private FilterChain filterChain;

    private PathFeatureGateFilter filter;

    @BeforeEach
    void setUp() {
        filter = new PathFeatureGateFilter("h5p_missions", "/api/h5p", featureFlagService, new ObjectMapper());
    }

    @Test
    void gatedPath_whenFlagDisabled_shouldReturn404AndStopChain() throws Exception {
        when(featureFlagService.isEnabled("h5p_missions")).thenReturn(false);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(new MockHttpServletRequest("GET", "/api/h5p/missions/1/content"), response, filterChain);

        assertEquals(404, response.getStatus());
        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    void gatedPathWithMatrixParam_whenFlagDisabled_shouldStillReturn404() throws Exception {
        when(featureFlagService.isEnabled("h5p_missions")).thenReturn(false);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(new MockHttpServletRequest("GET", "/api/h5p;x=1/missions/1/content"), response, filterChain);

        assertEquals(404, response.getStatus());
        verify(filterChain, never()).doFilter(any(), any());
    }

    @Test
    void gatedPath_whenFlagEnabled_shouldPassThrough() throws Exception {
        when(featureFlagService.isEnabled("h5p_missions")).thenReturn(true);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/h5p/missions/1/content");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
    }

    @Test
    void otherPathWithSamePrefix_shouldNotBeGated() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/h5px/anything");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(featureFlagService);
    }
}
