package com.legymernok.backend.service.h5p.scoring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.legymernok.backend.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** A hivatalos h5p-drag-text drag-text.js calculateScore/getMaxScore és droppable.js isCorrect viselkedése. */
class DragTextScorerTest {

    private final ObjectMapper om = new ObjectMapper();
    private final DragTextScorer scorer = new DragTextScorer(om);

    private JsonNode content(String textField, String distractors, String behaviour) {
        ObjectNode c = om.createObjectNode();
        c.put("taskDescription", "<p>Drag the words</p>");
        c.put("textField", textField);
        c.put("distractors", distractors);
        try {
            c.set("behaviour", om.readTree(behaviour));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return c;
    }

    private JsonNode placements(String... words) {
        ObjectNode a = om.createObjectNode();
        ArrayNode arr = a.putArray("placements");
        for (String w : words) {
            if (w == null) arr.addNull();
            else arr.add(w);
        }
        return a;
    }

    @Test
    void scoreIsCorrectZones_maxIsZoneCount() {
        JsonNode c = content("The *cat* sat on the *mat*.\nA *dog* ran.", "", "{}");
        H5PScorer.ScoreResult r = scorer.score(c, placements("cat", "dog", null), true);
        assertThat(r.maxScore()).isEqualTo(3);
        assertThat(r.score()).isEqualTo(1);
        assertThat(r.passed()).isFalse();
        assertThat(scorer.score(c, placements("cat", "mat", "dog"), true).passed()).isTrue();
        assertThat(scorer.playerMeta(c).path("blankCount").asInt()).isEqualTo(3);
    }

    @Test
    void duplicateWords_areInterchangeable_butLimitedByPoolCount() {
        JsonNode c = content("*a* and *a* and *b*", "", "{}");
        assertThat(scorer.score(c, placements("a", "a", "b"), true).score()).isEqualTo(3);
        // „b” csak egyszer van a pool-ban
        assertThrows(InvalidRequestException.class, () -> scorer.score(c, placements("b", "b", null), true));
        // „a” kétszer van — háromszor nem tehető le
        JsonNode c2 = content("*a* *a* *b*", "", "{}");
        assertThrows(InvalidRequestException.class, () -> scorer.score(c2, placements("a", "a", "a"), true));
    }

    @Test
    void distractors_arePlaceableButNeverCorrect() {
        JsonNode c = content("The *cat* sat.", "*dog* *mouse:hint* not-a-distractor", "{}");
        H5PScorer.ScoreResult r = scorer.score(c, placements("mouse"), true);
        assertThat(r.score()).isZero();
        assertThrows(InvalidRequestException.class, () -> scorer.score(c, placements("not-a-distractor"), true));
    }

    @Test
    void tipAndFeedbackMarkup_wordIsTheRest_feedbackOnlyForPlacedZones() {
        JsonNode c = content("A *cat:pet\\+Yes\\-No* and a *dog\\-Nope*.", "", "{}");
        H5PScorer.ScoreResult r = scorer.score(c, placements("cat", null), false);
        assertThat(r.score()).isEqualTo(1);
        JsonNode blanks = r.feedback().path("blanks");
        assertThat(blanks.get(0).path("feedback").asText()).isEqualTo("Yes");
        assertThat(blanks.get(1).has("feedback")).isFalse();
        JsonNode wrong = scorer.score(c, placements("dog", "cat"), false).feedback().path("blanks");
        assertThat(wrong.get(0).path("feedback").asText()).isEqualTo("No");
        assertThat(wrong.get(1).path("feedback").asText()).isEqualTo("Nope");
    }

    @Test
    void sanitize_hasNoTextFieldOrMapping_wordsArePoolMultiset() throws Exception {
        JsonNode c = content("Line *one:t1\\+secretok\\-secretno*\nand *two*.", "*three* *one*", "{}");
        JsonNode s = scorer.sanitizeForPlayer(c);
        String json = om.writeValueAsString(s);
        assertThat(s.has("textField")).isFalse();
        assertThat(s.has("distractors")).isFalse();
        assertThat(json).doesNotContain("secretok").doesNotContain("secretno");

        JsonNode segments = s.path("segments");
        assertThat(segments.get(0).path("text").asText()).isEqualTo("Line ");
        assertThat(segments.get(1).path("type").asText()).isEqualTo("blank");
        assertThat(segments.get(1).path("tip").asText()).isEqualTo("t1");
        assertThat(segments.get(1).has("text")).isFalse();
        assertThat(segments.get(2).path("text").asText()).isEqualTo("\nand ");
        assertThat(segments.get(3).path("index").asInt()).isEqualTo(1);

        List<String> words = new ArrayList<>();
        s.path("words").forEach(w -> words.add(w.asText()));
        assertThat(words).containsExactlyInAnyOrder("one", "two", "three", "one");
    }

    @Test
    void htmlSpecialcharsEscapedTextField_isDecodedForPlayerAndScoring() {
        // a H5P a textField-et htmlspecialchars-szal tárolja (pl. h5p.org export)
        JsonNode c = content("It&#039;s a *don&#039;t* &amp; *x*", "*&lt;b&gt;*", "{}");
        JsonNode s = scorer.sanitizeForPlayer(c);
        assertThat(s.path("segments").get(0).path("text").asText()).isEqualTo("It's a ");
        List<String> words = new ArrayList<>();
        s.path("words").forEach(w -> words.add(w.asText()));
        assertThat(words).containsExactlyInAnyOrder("don't", "x", "<b>");
        assertThat(scorer.score(c, placements("don't", "x"), true).passed()).isTrue();
    }

    @Test
    void solutions_onlyWhenRevealedOrPassed() {
        JsonNode c = content("*a* *b*", "", "{}");
        JsonNode hidden = scorer.score(c, placements("b", "a"), false).feedback();
        assertThat(hidden.path("showSolutions").asBoolean()).isFalse();
        assertThat(hidden.path("blanks").get(0).has("solution")).isFalse();
        JsonNode revealed = scorer.score(c, placements("b", null), true).feedback();
        assertThat(revealed.path("blanks").get(0).path("solution").asText()).isEqualTo("a");
        assertThat(revealed.path("blanks").get(1).path("solution").asText()).isEqualTo("b");
        JsonNode disabled = scorer.score(content("*a*", "", "{\"enableSolutionsButton\":false}"), placements((String) null), true).feedback();
        assertThat(disabled.path("blanks").get(0).has("solution")).isFalse();
    }

    @Test
    void invalidAnswerFormat_rejected() {
        JsonNode c = content("*a* *b*", "", "{}");
        assertThrows(InvalidRequestException.class, () -> scorer.score(c, placements("a"), true));
        assertThrows(InvalidRequestException.class, () -> scorer.score(c, om.createObjectNode().put("placements", "a"), true));
        assertThrows(InvalidRequestException.class, () -> scorer.score(c, placements("zzz", null), true));
    }

    @Test
    void validateContent_requiresAZone() {
        assertThrows(InvalidRequestException.class, () -> scorer.validateContent(content("no zones", "*x*", "{}")));
        scorer.validateContent(content("one *zone*", "", "{}"));
    }
}
