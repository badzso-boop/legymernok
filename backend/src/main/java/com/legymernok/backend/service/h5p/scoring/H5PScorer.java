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

    /**
     * @param revealSolutions mutathatja-e a visszajelzés a ki nem választott helyes válaszokat is (csak
     *                        végleges kitöltésnél: sikeres, vagy nincs több próbálkozás — különben az
     *                        újrapróbálással ingyen átmenne)
     * @throws com.legymernok.backend.exception.InvalidRequestException érvénytelen válasz-formátumnál
     */
    ScoreResult score(JsonNode content, JsonNode answers, boolean revealSolutions);

    /** Engedi-e a tartalom az újrapróbálást ({@code behaviour.enableRetry}, alapból igen). */
    default boolean retryEnabled(JsonNode content) {
        return content.path("behaviour").path("enableRetry").asBoolean(true);
    }

    /** @param normalizedAnswers a tárolandó válasz, a pontozó által normalizálva (nem a nyers kliens-JSON) */
    record ScoreResult(int score, int maxScore, boolean passed, JsonNode feedback, JsonNode normalizedAnswers) {
        public int percentage() {
            return maxScore <= 0 ? 100 : (int) Math.round(100.0 * score / maxScore);
        }
    }
}
