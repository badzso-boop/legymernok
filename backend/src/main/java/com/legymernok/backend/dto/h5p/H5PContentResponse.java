package com.legymernok.backend.dto.h5p;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** A szerkesztőnek szóló teljes tartalom (helyes válaszokkal együtt — csak szerkesztési joggal érhető el). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class H5PContentResponse {
    private UUID missionId;
    private String mainLibrary;
    private Integer majorVersion;
    private Integer minorVersion;
    private String title;
    private JsonNode content;
    private List<String> mediaFiles;
    private Instant updatedAt;
}
