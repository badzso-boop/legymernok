package com.legymernok.backend.service.h5p.scoring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.legymernok.backend.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** A hivatalos h5p-blanks js/blanks.js getScore/getMaxScore és js/cloze.js correct() viselkedése. */
class BlanksScorerTest {

    private final ObjectMapper om = new ObjectMapper();
    private final BlanksScorer scorer = new BlanksScorer(om);

    private JsonNode content(String behaviour, String... questions) {
        ObjectNode c = om.createObjectNode();
        c.put("text", "<p>Fill in</p>");
        ArrayNode q = c.putArray("questions");
        for (String question : questions) q.add(question);
        c.set("behaviour", read(behaviour));
        return c;
    }

    private JsonNode read(String json) {
        try {
            return om.readTree(json);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private JsonNode answers(String... values) {
        ObjectNode a = om.createObjectNode();
        ArrayNode arr = a.putArray("answers");
        for (String v : values) arr.add(v);
        return a;
    }

    @Test
    void maxIsBlankCountAcrossQuestions_scoreIsCorrectBlanks() {
        JsonNode c = content("{}", "<p>The *sky* is *blue*.</p>", "", "<p>Grass is *green*.</p>");
        H5PScorer.ScoreResult r = scorer.score(c, answers("sky", "red", "green"), true);
        assertThat(r.maxScore()).isEqualTo(3);
        assertThat(r.score()).isEqualTo(2);
        assertThat(r.passed()).isFalse();
        assertThat(scorer.score(c, answers("sky", "blue", "green"), true).passed()).isTrue();
        assertThat(scorer.playerMeta(c).path("blankCount").asInt()).isEqualTo(3);
    }

    @Test
    void alternativesAndTip_anyAlternativeIsCorrect() {
        JsonNode c = content("{}", "A *dog/hound:animal* barks.");
        assertThat(scorer.score(c, answers("hound"), true).score()).isEqualTo(1);
        assertThat(scorer.score(c, answers("animal"), true).score()).isZero();
    }

    @Test
    void caseSensitive_defaultTrue_falseLowercases() {
        assertThat(scorer.score(content("{}", "*Paris*"), answers("paris"), true).score()).isZero();
        assertThat(scorer.score(content("{\"caseSensitive\":false}", "*Paris*"), answers("PARIS"), true).score()).isEqualTo(1);
    }

    @Test
    void answerAndSolutionTrimmed_nbspEntityInAnswerIsSpace() {
        JsonNode c = content("{}", "* two words *");
        assertThat(scorer.score(c, answers("  two words\t"), true).score()).isEqualTo(1);
        assertThat(scorer.score(c, answers("two&nbsp;words"), true).score()).isEqualTo(1);
    }

    @Test
    void spellingErrors_lengthThresholds() {
        String b = "{\"acceptSpellingErrors\":true}";
        // 3 karakter: csak pontos egyezés
        assertThat(scorer.score(content(b, "*cat*"), answers("cot"), true).score()).isZero();
        // 4 karakter: 1 eltérés
        assertThat(scorer.score(content(b, "*bird*"), answers("bord"), true).score()).isEqualTo(1);
        assertThat(scorer.score(content(b, "*bird*"), answers("bxrx"), true).score()).isZero();
        // 9 karakter: még csak 1 eltérés
        assertThat(scorer.score(content(b, "*elephants*"), answers("elephents"), true).score()).isEqualTo(1);
        assertThat(scorer.score(content(b, "*elephant*"), answers("elaphent"), true).score()).isZero();
        // 10 karakter: 2 eltérés
        assertThat(scorer.score(content(b, "*television*"), answers("telewisian"), true).score()).isEqualTo(1);
        assertThat(scorer.score(content(b, "*television*"), answers("tolewisian"), true).score()).isZero();
        // csere (transzpozíció) egy lépés
        assertThat(scorer.score(content(b, "*bird*"), answers("brid"), true).score()).isEqualTo(1);
        // kikapcsolva nincs tűrés
        assertThat(scorer.score(content("{}", "*bird*"), answers("bord"), true).score()).isZero();
    }

    @Test
    void htmlInBlankAndEntities() {
        JsonNode c = content("{}", "<p>*<em>Tom</em> &amp; Jerry*</p>");
        assertThat(scorer.score(c, answers("Tom & Jerry"), true).score()).isEqualTo(1);
    }

    @Test
    void sanitize_hasNoSolutions_onlySegmentsAndTips() throws Exception {
        JsonNode c = content("{}", "<p>The *secretsky/hiddenalt:look up* is *bluesecret*.</p>");
        JsonNode s = scorer.sanitizeForPlayer(c);
        String json = om.writeValueAsString(s);
        assertThat(json).doesNotContain("secretsky").doesNotContain("hiddenalt").doesNotContain("bluesecret");
        assertThat(s.has("questions")).isFalse();
        JsonNode segments = s.path("segments").get(0);
        assertThat(segments.get(0).path("html").asText()).isEqualTo("<p>The ");
        assertThat(segments.get(1).path("type").asText()).isEqualTo("blank");
        assertThat(segments.get(1).path("index").asInt()).isZero();
        assertThat(segments.get(1).path("tip").asText()).isEqualTo("look up");
        assertThat(segments.get(3).path("index").asInt()).isEqualTo(1);
        assertThat(segments.get(3).has("tip")).isFalse();
    }

    @Test
    void sanitize_stripsFrontendMarkerChars() {
        JsonNode s = scorer.sanitizeForPlayer(content("{}", "a\uE0000\uE001 *x*"));
        assertThat(s.path("segments").get(0).get(0).path("html").asText()).isEqualTo("a0 ");
    }

    @Test
    void invalidAnswerFormat_rejected() {
        JsonNode c = content("{}", "*a* *b*");
        assertThrows(InvalidRequestException.class, () -> scorer.score(c, answers("a"), true));
        assertThrows(InvalidRequestException.class, () -> scorer.score(c, read("{\"answers\":[\"a\",1]}"), true));
        assertThrows(InvalidRequestException.class, () -> scorer.score(c, read("{\"answers\":\"a\"}"), true));
        assertThrows(InvalidRequestException.class, () -> scorer.score(c, answers("a", "x".repeat(201)), true));
    }

    @Test
    void solutions_onlyWhenRevealedOrPassed_andOnlyForWrongBlanks() {
        JsonNode c = content("{}", "*a/A* *b*");
        JsonNode hidden = scorer.score(c, answers("a", "x"), false).feedback();
        assertThat(hidden.path("showSolutions").asBoolean()).isFalse();
        assertThat(hidden.path("blanks").get(1).has("solution")).isFalse();

        JsonNode revealed = scorer.score(c, answers("x", "b"), true).feedback();
        assertThat(revealed.path("blanks").get(0).path("solution").asText()).isEqualTo("a/A");
        assertThat(revealed.path("blanks").get(1).has("solution")).isFalse();

        JsonNode disabled = scorer.score(content("{\"enableSolutionsButton\":false}", "*a*"), answers("x"), true).feedback();
        assertThat(disabled.path("blanks").get(0).has("solution")).isFalse();
    }

    @Test
    void solutions_requireAllBlanksFilled_whenShowSolutionsRequiresInput() {
        JsonNode c = content("{}", "*a* *b*");
        assertThat(scorer.score(c, answers("x", ""), true).feedback().path("showSolutions").asBoolean()).isFalse();
        JsonNode lenient = content("{\"showSolutionsRequiresInput\":false}", "*a* *b*");
        assertThat(scorer.score(lenient, answers("x", ""), true).feedback().path("showSolutions").asBoolean()).isTrue();
    }

    @Test
    void normalizedAnswersAreTrimmed() {
        JsonNode c = content("{}", "*a*");
        assertThat(scorer.score(c, answers("  a "), true).normalizedAnswers().path("answers").get(0).asText()).isEqualTo("a");
    }

    @Test
    void validateContent_requiresABlankWithSolution() {
        assertThrows(InvalidRequestException.class, () -> scorer.validateContent(content("{}", "no blanks")));
        assertThrows(InvalidRequestException.class, () -> scorer.validateContent(content("{}", "* / :tip*")));
        scorer.validateContent(content("{}", "ok *a*"));
    }
}
