package com.legymernok.backend.dto.h5p;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveH5PContentRequest {

    /** A natív-típus regiszter egyik gépneve, pl. {@code H5P.MultiChoice}. */
    @NotBlank
    @Size(max = 255)
    private String mainLibrary;

    @NotBlank
    @Size(max = 255)
    private String title;

    /** A H5P {@code content.json} tartalma (JSON objektum). */
    @NotNull
    private JsonNode content;
}
