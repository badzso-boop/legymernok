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

    // ── Lépésenkénti (munkamenetes) típusok — pl. a villámkvíz kérdésenként azonnal visszajelez ──

    /** Igaz, ha a típus szerver oldali munkamenetben, lépésenként pontoz (ld. {@code h5p_sessions}). */
    default boolean usesSession() {
        return false;
    }

    /** Új munkamenet kezdőállapota (pl. a válaszok kevert sorrendje). */
    default ObjectNode newSessionState(JsonNode content) {
        throw new UnsupportedOperationException();
    }

    /** A lejátszónak küldhető tartalom a munkamenet szerint (kevert sorrend, már megválaszolt lépések). */
    default JsonNode sanitizeForPlayer(JsonNode content, ObjectNode sessionState) {
        return sanitizeForPlayer(content);
    }

    /**
     * Egy lépés kiértékelése; a {@code sessionState}-et helyben módosítja (zárolja a választ).
     * @return a lépés visszajelzése a kliensnek
     */
    default ObjectNode checkStep(JsonNode content, ObjectNode sessionState, JsonNode step) {
        throw new UnsupportedOperationException();
    }

    /** A munkamenet kliensnek szóló nézete (folytatáshoz: hol tart, mit válaszolt már). */
    default JsonNode sessionView(JsonNode content, ObjectNode sessionState) {
        return null;
    }

    /** Végső pontszám a munkamenetből (a kliens válasza helyett). */
    default ScoreResult scoreSession(JsonNode content, ObjectNode sessionState) {
        throw new UnsupportedOperationException();
    }

    /**
     * Mentéskor/importkor: a tartalom szerkezetileg lejátszható-e (különben pl. egy hiányos kérdés miatt a
     * misszió teljesíthetetlen lenne). @throws InvalidRequestException ha nem
     */
    default void validateContent(JsonNode content) {
    }

    /**
     * Az elérhető pontszám válasz nélkül is (a kérdéssor a meg nem válaszolt gyermekek maximumát is beszámítja,
     * mint a hivatalos {@code questionset.js getMaxScore}). Csak a kérdéssor-gyermekként használható típusoknál.
     */
    default int maxScore(JsonNode content) {
        throw new UnsupportedOperationException(machineName() + " nem lehet kérdéssor-gyermek");
    }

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
