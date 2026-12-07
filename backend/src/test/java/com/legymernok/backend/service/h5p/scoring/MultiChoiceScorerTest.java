package com.legymernok.backend.service.h5p.scoring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.legymernok.backend.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** A hivatalos h5p-multi-choice js/multichoice.js calcScore/getMaxScore viselkedése. */
class MultiChoiceScorerTest {

    private final ObjectMapper om = new ObjectMapper();
    private final MultiChoiceScorer scorer = new MultiChoiceScorer(om);

    private JsonNode content(String behaviour, boolean... correct) throws Exception {
        StringBuilder answers = new StringBuilder();
        for (int i = 0; i < correct.length; i++) {
            if (i > 0) answers.append(',');
            answers.append("{\"text\":\"A").append(i).append("\",\"correct\":").append(correct[i])
                    .append(",\"tipsAndFeedback\":{\"tip\":\"t\",\"chosenFeedback\":\"cf").append(i)
                    .append("\",\"notChosenFeedback\":\"nf").append(i).append("\"}}");
        }
        return om.readTree("{\"question\":\"Q\",\"answers\":[" + answers + "],\"behaviour\":" + behaviour + "}");
    }

    private JsonNode selected(int... idx) throws Exception {
        StringBuilder s = new StringBuilder("{\"selected\":[");
        for (int i = 0; i < idx.length; i++) s.append(i > 0 ? "," : "").append(idx[i]);
        return om.readTree(s.append("]}").toString());
    }

    @Test
    void multiAnswer_withoutSinglePoint_scoresCorrectMinusWrong_clampedAtZero() throws Exception {
        JsonNode c = content("{\"type\":\"auto\",\"singlePoint\":false,\"passPercentage\":100}", true, true, false);

        assertThat(scorer.score(c, selected(0, 1)).score()).isEqualTo(2);
        assertThat(scorer.score(c, selected(0, 1)).maxScore()).isEqualTo(2);
        assertThat(scorer.score(c, selected(0, 1)).passed()).isTrue();
        assertThat(scorer.score(c, selected(0, 2)).score()).isZero();
        assertThat(scorer.score(c, selected(2)).score()).isZero();
        assertThat(scorer.score(c, selected(0)).passed()).isFalse();
    }

    @Test
    void multiAnswer_passPercentageBelow100_canPassPartially() throws Exception {
        JsonNode c = content("{\"type\":\"multi\",\"singlePoint\":false,\"passPercentage\":50}", true, true, false, false);
        H5PScorer.ScoreResult r = scorer.score(c, selected(0));
        assertThat(r.score()).isEqualTo(1);
        assertThat(r.maxScore()).isEqualTo(2);
        assertThat(r.passed()).isTrue();
    }

    @Test
    void singlePoint_givesOnePointOnlyWhenThresholdReached() throws Exception {
        JsonNode c = content("{\"type\":\"auto\",\"singlePoint\":true,\"passPercentage\":100}", true, true, false);
        assertThat(scorer.score(c, selected(0, 1)).score()).isEqualTo(1);
        assertThat(scorer.score(c, selected(0, 1)).maxScore()).isEqualTo(1);
        assertThat(scorer.score(c, selected(0)).score()).isZero();
    }

    @Test
    void singleAnswer_autoWithOneCorrect_maxIsOne_andRejectsMultipleSelections() throws Exception {
        JsonNode c = content("{\"type\":\"auto\",\"singlePoint\":false}", false, true, false);
        assertThat(scorer.playerMeta(c).path("singleAnswer").asBoolean()).isTrue();
        assertThat(scorer.score(c, selected(1)).score()).isEqualTo(1);
        assertThat(scorer.score(c, selected(1)).maxScore()).isEqualTo(1);
        assertThat(scorer.score(c, selected(0)).score()).isZero();
        assertThrows(InvalidRequestException.class, () -> scorer.score(c, selected(0, 1)));
    }

    @Test
    void blankIsCorrect_noSelectionGetsFullScore() throws Exception {
        JsonNode c = content("{\"type\":\"multi\",\"singlePoint\":false}", false, false);
        assertThat(scorer.score(c, selected()).score()).isEqualTo(1);
        assertThat(scorer.score(c, selected()).passed()).isTrue();
        assertThat(scorer.score(c, selected(0)).score()).isZero();
    }

    @Test
    void missingBehaviour_usesPlayerDefaults_singlePointAndPass100() throws Exception {
        JsonNode c = om.readTree("{\"answers\":[{\"text\":\"a\",\"correct\":true},{\"text\":\"b\",\"correct\":true}]}");
        assertThat(scorer.score(c, selected(0)).score()).isZero();
        assertThat(scorer.score(c, selected(0, 1)).score()).isEqualTo(1);
        assertThat(scorer.score(c, selected(0, 1)).maxScore()).isEqualTo(1);
    }

    @Test
    void invalidSelections_areRejected() throws Exception {
        JsonNode c = content("{\"type\":\"multi\"}", true, false);
        assertThrows(InvalidRequestException.class, () -> scorer.score(c, selected(5)));
        assertThrows(InvalidRequestException.class, () -> scorer.score(c, selected(-1)));
        assertThrows(InvalidRequestException.class, () -> scorer.score(c, selected(0, 0)));
        assertThrows(InvalidRequestException.class, () -> scorer.score(c, om.readTree("{\"selected\":\"0\"}")));
        assertThrows(InvalidRequestException.class, () -> scorer.score(c, om.readTree("{}")));
    }

    @Test
    void sanitize_removesCorrectFlagsAndRevealingFeedback_keepsTip() throws Exception {
        JsonNode c = content("{\"type\":\"multi\"}", true, false);
        JsonNode s = scorer.sanitizeForPlayer(c);
        String json = om.writeValueAsString(s);
        assertThat(json).doesNotContain("\"correct\"").doesNotContain("chosenFeedback").doesNotContain("notChosenFeedback");
        assertThat(s.path("answers").get(0).path("tipsAndFeedback").path("tip").asText()).isEqualTo("t");
        assertThat(c.path("answers").get(0).has("correct")).as("az eredeti tartalom nem módosul").isTrue();
    }

    @Test
    void feedback_hidesUnselectedCorrectnessWhenSolutionsDisabled() throws Exception {
        JsonNode c = content("{\"type\":\"multi\",\"singlePoint\":false,\"enableSolutionsButton\":false}", true, true);
        JsonNode fb = scorer.score(c, selected(0)).feedback();
        assertThat(fb.path("answers").get(0).path("correct").asBoolean()).isTrue();
        assertThat(fb.path("answers").get(0).path("feedback").asText()).isEqualTo("cf0");
        assertThat(fb.path("answers").get(1).has("correct")).isFalse();
        assertThat(fb.path("answers").get(1).path("feedback").asText()).isEqualTo("nf1");
    }
}
