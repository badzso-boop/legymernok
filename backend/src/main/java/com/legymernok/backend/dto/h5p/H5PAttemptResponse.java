package com.legymernok.backend.dto.h5p;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class H5PAttemptResponse {
    private Integer score;
    private Integer maxScore;
    private Integer percentage;
    private Boolean passed;
    private Instant submittedAt;
    /** Típusfüggő visszajelzés (csak beküldés után, a tartalom beállításai szerint). */
    private JsonNode feedback;
}
