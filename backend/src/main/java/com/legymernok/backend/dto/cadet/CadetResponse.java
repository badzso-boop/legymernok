package com.legymernok.backend.dto.cadet;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.legymernok.backend.model.audience.Audience;
import com.legymernok.backend.model.cadet.CadetRole;
import com.legymernok.backend.model.cadet.GuardianConsentStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Data
@Builder
public class CadetResponse {
    private UUID id;
    private String username;
    private String email;
    private String fullName;
    private Set<String> roles;
    // Csak a GET /api/auth/me tölti ki; a többi végpont válaszából kimarad
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Set<String> permissions;
    private Long giteaUserId;
    private String themePreference;
    private int currentStreak;
    private int longestStreak;
    private Audience audience;
    private Short birthYear;
    private GuardianConsentStatus guardianConsentStatus;
    private Instant createdAt;
    private Instant updatedAt;
}
