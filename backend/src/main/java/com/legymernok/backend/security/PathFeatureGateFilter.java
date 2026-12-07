package com.legymernok.backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.legymernok.backend.service.featureflag.FeatureFlagService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Egy útvonal-előtag ({@code /api/<x>/**}) feature flag mögé zárása: kikapcsolt flagnél 404, még az
 * autentikáció előtt. Ugyanaz a viselkedés és normalizálás, mint az {@link AcademyFeatureGateFilter}-ben
 * (annak indoklását ld. ott); paraméterezve, hogy új funkciónként ne kelljen új osztály.
 */
public class PathFeatureGateFilter extends OncePerRequestFilter {

    private final String flagKey;
    private final String basePath;
    private final FeatureFlagService featureFlagService;
    private final ObjectMapper objectMapper;

    /** @param basePath pl. {@code /api/h5p} (záró perjel nélkül) */
    public PathFeatureGateFilter(String flagKey, String basePath,
                                 FeatureFlagService featureFlagService, ObjectMapper objectMapper) {
        this.flagKey = flagKey;
        this.basePath = basePath;
        this.featureFlagService = featureFlagService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = UrlPathHelper.defaultInstance.getPathWithinApplication(request);
        return !(path.startsWith(basePath + "/") || path.equals(basePath));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (featureFlagService.isEnabled(flagKey)) {
            filterChain.doFilter(request, response);
            return;
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.NOT_FOUND.value());
        body.put("error", "Not Found");
        body.put("message", "A kért erőforrás nem található.");

        response.setStatus(HttpStatus.NOT_FOUND.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), body);
    }
}
