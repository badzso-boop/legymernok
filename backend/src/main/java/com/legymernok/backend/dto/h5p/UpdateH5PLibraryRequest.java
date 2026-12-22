package com.legymernok.backend.dto.h5p;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateH5PLibraryRequest {
    @NotNull
    private Boolean enabled;
}
