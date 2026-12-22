package com.legymernok.backend.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.legymernok.backend.security.PathFeatureGateFilter;
import com.legymernok.backend.service.featureflag.FeatureFlagService;
import org.springframework.boot.autoconfigure.security.SecurityProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * A {@code /api/h5p/**} végpontokat a {@code h5p_missions} flag mögé zárja, a security lánc ELŐTT
 * (ugyanúgy, mint az {@link AcademyFeatureGateConfig}).
 */
@Configuration
public class H5PFeatureGateConfig {

    public static final String FLAG_KEY = "h5p_missions";
    public static final String BASE_PATH = "/api/h5p";

    @Bean
    public FilterRegistrationBean<PathFeatureGateFilter> h5pFeatureGateFilter(
            FeatureFlagService featureFlagService, ObjectMapper objectMapper) {
        FilterRegistrationBean<PathFeatureGateFilter> registration = new FilterRegistrationBean<>(
                new PathFeatureGateFilter(FLAG_KEY, BASE_PATH, featureFlagService, objectMapper));
        registration.addUrlPatterns("/*");
        registration.setOrder(SecurityProperties.DEFAULT_FILTER_ORDER - 1);
        return registration;
    }
}
