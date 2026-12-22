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
public class H5PStepRequest {
    /** Típusfüggő, pl. villámkvíz: {@code {"question":0,"answer":2}} (a megjelenített sorrend szerinti index). */
    @NotNull
    private JsonNode step;
}
