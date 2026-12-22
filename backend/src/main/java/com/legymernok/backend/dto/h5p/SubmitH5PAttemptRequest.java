package com.legymernok.backend.dto.h5p;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmitH5PAttemptRequest {
    /** Típusfüggő: MultiChoice {@code {"selected":[0,2]}}, TrueFalse {@code {"answer":true}}. */
    @NotNull
    private JsonNode answers;
}
