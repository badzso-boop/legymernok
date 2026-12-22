package com.legymernok.backend.dto.h5p;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/** Egy telepített hivatalos H5P-library (admin felület). {@code action} csak telepítés válaszában. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class H5PLibraryResponse {
    private UUID id;
    private String machineName;
    private int majorVersion;
    private int minorVersion;
    private int patchVersion;
    private String title;
    private boolean runnable;
    private boolean enabled;
    private Instant updatedAt;
    private String action;
}
