package com.legymernok.backend.service.h5p.scoring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Egy natív H5P-típus szerver oldali logikája. A pontozásnak a hivatalos H5P-lejátszóval
 * azonosnak kell lennie (ld. a típus JS-forrását), hogy az importált tartalom ugyanannyit érjen.
 */
public interface H5PScorer {

    /** Pl. {@code H5P.MultiChoice}. */
    String machineName();

    /** A lejátszónak küldhető tartalom: a helyes válaszokat és az azokat elárulló visszajelzéseket kivágja. */
    JsonNode sanitizeForPlayer(JsonNode content);

    /** A lejátszónak kellő, a helyes választ el nem áruló számított adatok (pl. rádió vagy jelölőnégyzet). */
    ObjectNode playerMeta(JsonNode content);

    /** @throws com.legymernok.backend.exception.InvalidRequestException érvénytelen válasz-formátumnál */
    ScoreResult score(JsonNode content, JsonNode answers);

    record ScoreResult(int score, int maxScore, boolean passed, JsonNode feedback) {
        public int percentage() {
            return maxScore <= 0 ? 100 : (int) Math.round(100.0 * score / maxScore);
        }
    }
}
