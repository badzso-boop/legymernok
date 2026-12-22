package com.legymernok.backend.service.h5p.scoring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.legymernok.backend.exception.InvalidRequestException;
import com.legymernok.backend.service.h5p.H5PNativeTypeRegistry;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** A hivatalos h5p-question-set js/questionset.js getScore/getMaxScore, pool és override viselkedése. */
class QuestionSetScorerTest {

    private final ObjectMapper om = new ObjectMapper();
    private final QuestionSetScorer scorer = new QuestionSetScorer(om, new H5PNativeTypeRegistry(), new MultiChoiceScorer(om),
            new TrueFalseScorer(om), new BlanksScorer(om), new DragTextScorer(om));

    private static final String MC = "{\"library\":\"H5P.MultiChoice 1.16\",\"subContentId\":\"mc\",\"params\":{\"question\":\"<p>Q</p>\","
            + "\"answers\":[{\"text\":\"secretright\",\"correct\":true},{\"text\":\"wrong\",\"correct\":false}],\"behaviour\":{}}}";
    private static final String TF = "{\"library\":\"H5P.TrueFalse 1.8\",\"subContentId\":\"tf\",\"params\":{\"question\":\"<p>S</p>\","
            + "\"correct\":\"true\",\"behaviour\":{}}}";
    private static final String BLANKS = "{\"library\":\"H5P.Blanks 1.14\",\"subContentId\":\"bl\",\"params\":{\"text\":\"<p>F</p>\","
            + "\"questions\":[\"<p>*secreta* and *secretb*</p>\"],\"behaviour\":{}}}";

    private JsonNode content(String extra, String... questions) throws Exception {
        return om.readTree("{\"questions\":[" + String.join(",", questions) + "]" + (extra.isEmpty() ? "" : "," + extra) + "}");
    }

    private JsonNode step(int question, String answers) throws Exception {
        return om.readTree("{\"question\":" + question + ",\"answers\":" + answers + "}");
    }

    private static List<Integer> order(ObjectNode state) {
        List<Integer> order = new ArrayList<>();
        state.path("order").forEach(n -> order.add(n.asInt()));
        return order;
    }

    @Test
    void scoreIsSumOfChildren_unansweredChildrenCountTowardsMax() throws Exception {
        JsonNode c = content("", MC, TF, BLANKS);
        ObjectNode state = scorer.newSessionState(c);
        assertThat(order(state)).containsExactly(0, 1, 2);

        scorer.checkStep(c, state, step(0, "{\"selected\":[0]}"));
        scorer.checkStep(c, state, step(1, "{\"answer\":false}"));
        H5PScorer.ScoreResult r = scorer.scoreSession(c, state);
        assertThat(r.score()).isEqualTo(1);
        assertThat(r.maxScore()).isEqualTo(4);
        assertThat(r.passed()).isFalse();
        assertThat(r.feedback().path("questions").get(2).path("answered").asBoolean()).isFalse();

        scorer.checkStep(c, state, step(2, "{\"answers\":[\"secreta\",\"secretb\"]}"));
        r = scorer.scoreSession(c, state);
        assertThat(r.score()).isEqualTo(3);
        assertThat(r.passed()).isTrue();
    }

    @Test
    void passPercentage_defaultIs50_andConfigurable() throws Exception {
        JsonNode c = content("", MC, TF);
        ObjectNode state = scorer.newSessionState(c);
        scorer.checkStep(c, state, step(0, "{\"selected\":[0]}"));
        assertThat(scorer.scoreSession(c, state).passed()).isTrue();

        JsonNode strict = content("\"passPercentage\":100", MC, TF);
        ObjectNode s2 = scorer.newSessionState(strict);
        scorer.checkStep(strict, s2, step(0, "{\"selected\":[0]}"));
        assertThat(scorer.scoreSession(strict, s2).passed()).isFalse();
    }

    @Test
    void poolSize_picksDistinctSubset_andOnlyThoseCount() throws Exception {
        JsonNode c = content("\"poolSize\":2", MC, TF, BLANKS);
        for (int i = 0; i < 20; i++) {
            ObjectNode state = scorer.newSessionState(c);
            assertThat(order(state)).hasSize(2).doesNotHaveDuplicates().allMatch(x -> x >= 0 && x < 3);
            int expectedMax = order(state).stream().mapToInt(x -> x == 2 ? 2 : 1).sum();
            assertThat(scorer.scoreSession(c, state).maxScore()).isEqualTo(expectedMax);
        }
        assertThat(scorer.playerMeta(c).path("questionCount").asInt()).isEqualTo(2);
    }

    @Test
    void randomQuestions_keepsAllQuestions() throws Exception {
        JsonNode c = content("\"randomQuestions\":true", MC, TF, BLANKS);
        assertThat(order(scorer.newSessionState(c))).containsExactlyInAnyOrder(0, 1, 2);
    }

    @Test
    void sanitize_hasNoSolutionsOfAnyChild_andFollowsSessionOrder() throws Exception {
        JsonNode c = content("", MC, TF, BLANKS);
        ObjectNode state = scorer.newSessionState(c);
        state.putArray("order").add(2).add(0);
        JsonNode s = scorer.sanitizeForPlayer(c, state);
        String json = om.writeValueAsString(s);
        assertThat(json).doesNotContain("\"correct\"").doesNotContain("secreta").doesNotContain("secretb");
        assertThat(s.path("questions")).hasSize(2);
        assertThat(s.path("questions").get(0).path("library").asText()).isEqualTo("H5P.Blanks 1.14");
        assertThat(s.path("questions").get(0).path("meta").path("blankCount").asInt()).isEqualTo(2);
        assertThat(s.path("questions").get(1).path("params").path("answers")).hasSize(2);
    }

    @Test
    void childWithoutRetry_isLockedAfterCheck_withRetryItCanBeRechecked() throws Exception {
        JsonNode locked = content("\"override\":{\"retryButton\":\"off\"}", MC, TF);
        ObjectNode state = scorer.newSessionState(locked);
        JsonNode first = scorer.checkStep(locked, state, step(0, "{\"selected\":[1]}"));
        assertThat(first.path("locked").asBoolean()).isTrue();
        assertThrows(InvalidRequestException.class, () -> scorer.checkStep(locked, state, step(0, "{\"selected\":[0]}")));

        JsonNode open = content("", MC, TF);
        ObjectNode s2 = scorer.newSessionState(open);
        scorer.checkStep(open, s2, step(0, "{\"selected\":[1]}"));
        scorer.checkStep(open, s2, step(0, "{\"selected\":[0]}"));
        assertThat(scorer.scoreSession(open, s2).score()).isEqualTo(1);
    }

    @Test
    void solutionOverrideOff_hidesChildSolutions() throws Exception {
        JsonNode c = content("\"override\":{\"retryButton\":\"off\",\"showSolutionButton\":\"off\"}", BLANKS);
        ObjectNode state = scorer.newSessionState(c);
        JsonNode result = scorer.checkStep(c, state, step(0, "{\"answers\":[\"x\",\"y\"]}"));
        assertThat(result.path("feedback").path("showSolutions").asBoolean()).isFalse();
        assertThat(om.writeValueAsString(result)).doesNotContain("secreta");
    }

    @Test
    void lockedChild_doesNotRevealSolutions_whileTheWholeSetCanBeRetried() throws Exception {
        // a gyermek nem próbálható újra, de a kérdéssor igen (alap): a megoldás nem látszhat, különben
        // újrakezdéssel ingyen 100% lenne
        JsonNode c = content("\"override\":{\"retryButton\":\"off\"}", BLANKS);
        JsonNode result = scorer.checkStep(c, scorer.newSessionState(c), step(0, "{\"answers\":[\"x\",\"y\"]}"));
        assertThat(result.path("feedback").path("showSolutions").asBoolean()).isFalse();
        assertThat(om.writeValueAsString(result)).doesNotContain("secreta").doesNotContain("secretb");

        // ha a kérdéssor sem próbálható újra, ez a végleges kitöltés: a megoldás mutatható
        JsonNode finalOnly = content("\"override\":{\"retryButton\":\"off\"},\"endGame\":{\"showRetryButton\":false}", BLANKS);
        JsonNode revealed = scorer.checkStep(finalOnly, scorer.newSessionState(finalOnly), step(0, "{\"answers\":[\"x\",\"y\"]}"));
        assertThat(revealed.path("feedback").path("showSolutions").asBoolean()).isTrue();
    }

    @Test
    void clear_removesARetryableResult_soItCountsZero_butNotALockedOne() throws Exception {
        JsonNode c = content("", MC, TF);
        ObjectNode state = scorer.newSessionState(c);
        scorer.checkStep(c, state, step(0, "{\"selected\":[0]}"));
        scorer.checkStep(c, state, om.readTree("{\"question\":0,\"clear\":true}"));
        assertThat(scorer.scoreSession(c, state).score()).isZero();

        JsonNode locked = content("\"override\":{\"retryButton\":\"off\"}", MC);
        ObjectNode s2 = scorer.newSessionState(locked);
        scorer.checkStep(locked, s2, step(0, "{\"selected\":[0]}"));
        assertThrows(InvalidRequestException.class, () -> scorer.checkStep(locked, s2, om.readTree("{\"question\":0,\"clear\":true}")));
    }

    @Test
    void checkButtonOff_hidesScoresAndFeedbackUntilTheEnd() throws Exception {
        JsonNode c = content("\"override\":{\"checkButton\":false}", MC, TF);
        ObjectNode state = scorer.newSessionState(c);
        JsonNode result = scorer.checkStep(c, state, step(0, "{\"selected\":[1]}"));
        assertThat(result.has("score")).isFalse();
        assertThat(result.has("feedback")).isFalse();
        assertThat(result.path("hidden").asBoolean()).isTrue();
        assertThat(scorer.sessionView(c, state).path("results").get(0).has("score")).isFalse();
        assertThat(scorer.scoreSession(c, state).maxScore()).isEqualTo(2);
    }

    @Test
    void sessionView_hasResultsWithoutStoredAnswers() throws Exception {
        JsonNode c = content("", MC, TF);
        ObjectNode state = scorer.newSessionState(c);
        scorer.checkStep(c, state, step(1, "{\"answer\":true}"));
        JsonNode view = scorer.sessionView(c, state);
        assertThat(view.path("results").get(0).isNull()).isTrue();
        assertThat(view.path("results").get(1).path("score").asInt()).isEqualTo(1);
        assertThat(view.path("results").get(1).has("answers")).isFalse();
    }

    @Test
    void invalidSteps_rejected() throws Exception {
        JsonNode c = content("", MC);
        ObjectNode state = scorer.newSessionState(c);
        assertThrows(InvalidRequestException.class, () -> scorer.checkStep(c, state, step(1, "{\"selected\":[0]}")));
        assertThrows(InvalidRequestException.class, () -> scorer.checkStep(c, state, step(-1, "{\"selected\":[0]}")));
        assertThrows(InvalidRequestException.class, () -> scorer.checkStep(c, state, om.readTree("{\"question\":0,\"answers\":[0]}")));
        assertThrows(InvalidRequestException.class, () -> scorer.checkStep(c, state, step(0, "{\"selected\":[5]}")));
    }

    @Test
    void validateContent_rejectsEmptyUnsupportedWrongMajorAndInvalidChild() throws Exception {
        assertThrows(InvalidRequestException.class, () -> scorer.validateContent(content("")));
        assertThrows(InvalidRequestException.class, () -> scorer.validateContent(content("",
                "{\"library\":\"H5P.DragQuestion 1.14\",\"params\":{}}")));
        assertThrows(InvalidRequestException.class, () -> scorer.validateContent(content("",
                MC.replace("H5P.MultiChoice 1.16", "H5P.MultiChoice 2.0"))));
        assertThrows(InvalidRequestException.class, () -> scorer.validateContent(content("",
                BLANKS.replace("*secreta* and *secretb*", "no blanks"))));
        scorer.validateContent(content("", MC, TF, BLANKS));
    }

    @Test
    void retryEnabled_followsEndGameShowRetryButton() throws Exception {
        assertThat(scorer.retryEnabled(content("", MC))).isTrue();
        assertThat(scorer.retryEnabled(content("\"endGame\":{\"showRetryButton\":false}", MC))).isFalse();
    }
}
