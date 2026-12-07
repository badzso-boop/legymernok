package com.legymernok.backend.dto.h5p;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/** A lejátszónak: a tartalom a helyes válaszok NÉLKÜL. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class H5PPlayResponse {
    private UUID missionId;
    private String title;
    private String mainLibrary;
    private JsonNode content;
    /** Típusfüggő számított adatok (pl. MultiChoice: singleAnswer). */
    private JsonNode meta;
    private H5PAttemptResponse lastAttempt;
    /** Lépésenkénti típusoknál a munkamenet állása (folytatáshoz), egyébként null. */
    private JsonNode session;
}
