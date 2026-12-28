package com.legymernok.backend.service.h5p.scoring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.legymernok.backend.exception.InvalidRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.InputStream;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BranchingScenarioScorerTest {

    private final ObjectMapper om = new ObjectMapper();
    private final BranchingScenarioScorer scorer = new BranchingScenarioScorer(om);

    private ObjectNode content;
    private ObjectNode state;

    /** 0 szöveg → 1 kérdés: A → 2 (visszajelzéssel, 5 pont), B → vége (saját, 1 pont); 2 kép (3 pont) → 3 kérdés: A → 1, B → vége. */
    @BeforeEach
    void setUp() throws Exception {
        content = (ObjectNode) om.readTree("""
                {"branchingScenario":{"title":"Cím",
                 "startScreen":{"startScreenTitle":"Kezdő","startScreenImage":{"path":"images/s.png","mime":"image/png"}},
                 "endScreens":[{"endScreenTitle":"titok-vége","endScreenSubtitle":"alap","endScreenScore":4,"contentId":-1}],
                 "content":[
                  {"type":{"library":"H5P.AdvancedText 1.1","params":{"text":"<p>nulla</p>"},"metadata":{"title":"Első"}},
                   "showContentTitle":true,"proceedButtonText":"Tovább","nextContentId":1},
                  {"type":{"library":"H5P.BranchingQuestion 1.0","params":{"branchingQuestion":{"question":"<p>egy?</p>","alternatives":[
                    {"text":"1A","nextContentId":2,"feedback":{"title":"titok-köztes","endScreenScore":5}},
                    {"text":"1B","nextContentId":-1,"feedback":{"title":"titok-saját","image":{"path":"images/e.png"},"endScreenScore":1}}]}}}},
                  {"type":{"library":"H5P.Image 1.1","params":{"file":{"path":"images/titok.png"},"alt":"kép"}},
                   "nextContentId":3,"feedback":{"endScreenScore":3},"contentBehaviour":"enabled"},
                  {"type":{"library":"H5P.BranchingQuestion 1.0","params":{"branchingQuestion":{"question":"<p>három?</p>","alternatives":[
                    {"text":"3A","nextContentId":1,"feedback":{}},{"text":"3B","feedback":{}}]}}}}
                 ],
                 "scoringOptionGroup":{"scoringOption":"static-end-score"},"behaviour":{},"l10n":{"backButtonText":"Vissza"}}}
                """);
        state = scorer.newSessionState(content);
    }

    private ObjectNode scenario() {
        return (ObjectNode) content.path("branchingScenario");
    }

    private void scoring(String option) {
        ((ObjectNode) scenario().path("scoringOptionGroup")).put("scoringOption", option);
    }

    private ObjectNode proceed(int node) {
        return scorer.checkStep(content, state, om.createObjectNode().put("action", "proceed").put("node", node));
    }

    private ObjectNode choose(int node, int alternative) {
        return scorer.checkStep(content, state,
                om.createObjectNode().put("action", "choose").put("node", node).put("alternative", alternative));
    }

    private ObjectNode act(String action) {
        return scorer.checkStep(content, state, om.createObjectNode().put("action", action));
    }

    private ObjectNode back(int node) {
        return scorer.checkStep(content, state, om.createObjectNode().put("action", "back").put("node", node));
    }

    private void assertRejected(Runnable step) {
        ObjectNode before = state.deepCopy();
        assertThatThrownBy(step::run).isInstanceOf(InvalidRequestException.class);
        assertThat(state).as("az elutasított lépés nem módosíthat").isEqualTo(before);
    }

    // ── Nézet és szivárgás ──

    @Test
    void play_containsOnlyStartScreenAndCurrentScene() throws Exception {
        JsonNode play = scorer.sanitizeForPlayer(content, state);

        assertThat(play.path("startScreen").path("title").asText()).isEqualTo("Kezdő");
        assertThat(play.path("startScreen").path("image").path("path").asText()).isEqualTo("images/s.png");
        assertThat(play.path("l10n").path("backButtonText").asText()).isEqualTo("Vissza");
        assertThat(play.path("scene").path("title").asText()).isEqualTo("Első");
        assertThat(play.path("scene").path("text").asText()).isEqualTo("<p>nulla</p>");
        assertThat(play.path("scene").path("canGoBack").asBoolean()).isFalse();
        assertThat(om.writeValueAsString(play)).doesNotContain("titok", "egy?", "nextContentId", "endScreenScore", "maxScore");
        assertThat(scorer.playerMeta(content)).isEqualTo(om.readTree("{\"scored\":true}"));
        assertThat(scorer.sessionView(content, state).path("started").asBoolean()).isFalse();
    }

    @Test
    void question_sendsOnlyAlternativeTexts() throws Exception {
        ObjectNode view = proceed(0);

        assertThat(view.path("scene").path("alternatives")).isEqualTo(om.readTree("[\"1A\",\"1B\"]"));
        assertThat(om.writeValueAsString(view)).doesNotContain("titok", "nulla", "nextContentId", "endScreenScore", "feedback");
        assertThat(scorer.sessionView(content, state).path("started").asBoolean()).isTrue();
    }

    @Test
    void choose_returnsIntermediateFeedbackWithoutItsScore() {
        proceed(0);
        ObjectNode view = choose(1, 0);

        assertThat(view.path("feedback").path("title").asText()).isEqualTo("titok-köztes");
        assertThat(view.path("feedback").size()).isEqualTo(1);
        assertThat(view.path("scene").path("type").asText()).isEqualTo("image");
        assertThat(view.path("scene").path("image").path("path").asText()).isEqualTo("images/titok.png");
        assertThat(view.path("scene").path("imageAlt").asText()).isEqualTo("kép");
        assertThat(view.path("stepCount").asInt()).isEqualTo(2);
    }

    @Test
    void ending_isSentAgainOnPlayUntilSubmitted() {
        proceed(0);
        JsonNode ending = choose(1, 1).path("ending");

        assertThat(ending.path("title").asText()).isEqualTo("titok-saját");
        assertThat(ending.path("score").asInt()).isEqualTo(1);
        assertThat(ending.path("maxScore").asInt()).isEqualTo(4);
        assertThat(ending.path("canReturnToDecision").asBoolean()).isTrue();
        assertThat(scorer.sanitizeForPlayer(content, state).path("ending")).isEqualTo(ending);
    }

    // ── Lépések ──

    @Test
    void staleOrMismatchedSteps_areRejectedAndLeaveStateUntouched() {
        assertRejected(() -> proceed(1));
        assertRejected(() -> choose(0, 0));
        assertRejected(() -> back(0));
        assertRejected(() -> act("lastDecision"));
        assertRejected(() -> act("valami"));
        assertRejected(() -> scorer.checkStep(content, state, om.createObjectNode().put("action", "proceed").put("node", "0")));
        proceed(0);
        assertRejected(() -> proceed(0));
        assertRejected(() -> proceed(1));
        assertRejected(() -> choose(1, 2));
        assertRejected(() -> choose(1, -1));
        assertRejected(() -> back(1));
        choose(1, 1);
        assertRejected(() -> choose(1, 0));
        assertRejected(() -> back(1));
    }

    @Test
    void back_isAllowedPerSceneOrGlobally() {
        proceed(0);
        assertThat(choose(1, 0).path("scene").path("canGoBack").asBoolean()).isTrue();
        ObjectNode view = back(2);
        assertThat(view.path("scene").path("node").asInt()).isEqualTo(1);
        assertThat(view.path("scene").path("canGoBack").asBoolean()).isFalse();
        assertThat(view.path("stepCount").asInt()).isEqualTo(1);

        ((ObjectNode) scenario().path("behaviour")).put("enableBackwardsNavigation", true);
        assertThat(back(1).path("scene").path("node").asInt()).isZero();
    }

    @Test
    void lastDecision_reopensTheChoiceAndScoresTheNewEnding() {
        proceed(0);
        choose(1, 1);
        assertThat(scorer.scoreSession(content, state).passed()).isFalse();

        assertThat(act("lastDecision").path("scene").path("node").asInt()).isEqualTo(1);
        assertThatThrownBy(() -> scorer.scoreSession(content, state)).isInstanceOf(InvalidRequestException.class);
        choose(1, 0);
        proceed(2);
        assertThat(choose(3, 1).path("ending").path("title").asText()).isEqualTo("titok-vége");

        H5PScorer.ScoreResult result = scorer.scoreSession(content, state);
        assertThat(result.score()).isEqualTo(4);
        assertThat(result.passed()).isTrue();
        assertThat(result.feedback()).isNull();
    }

    @Test
    void restart_keepsContentHash() {
        state.put("contentHash", "abc");
        proceed(0);
        ObjectNode view = act("restart");

        assertThat(view.path("scene").path("node").asInt()).isZero();
        assertThat(view.path("stepCount").asInt()).isZero();
        assertThat(state.path("contentHash").asText()).isEqualTo("abc");
    }

    @Test
    void pathLength_isLimited() {
        proceed(0);
        for (int i = 0; i < 166; i++) {
            choose(1, 0);
            proceed(2);
            choose(3, 0);
        }
        choose(1, 0);
        assertThat(state.path("path")).hasSize(BranchingScenarioScorer.MAX_PATH);
        assertThatThrownBy(() -> proceed(2)).hasMessageContaining("Túl hosszú");
        assertThat(act("restart").path("stepCount").asInt()).isZero();
    }

    @Test
    void randomizedAlternatives_mapBackToTheOriginalChoice() {
        ((ObjectNode) scenario().path("behaviour")).put("randomizeBranchingQuestions", true);
        boolean swapped = false;
        for (int i = 0; i < 60 && !swapped; i++) {
            state = scorer.newSessionState(content);
            JsonNode alternatives = proceed(0).path("scene").path("alternatives");
            assertThat(alternatives).hasSize(2);
            swapped = alternatives.get(0).asText().equals("1B");
        }
        assertThat(swapped).isTrue();
        assertThat(choose(1, 0).path("ending").path("title").asText()).isEqualTo("titok-saját");
        assertThat(state.path("path").get(1).path("alternative").asInt()).isEqualTo(1);
    }

    // ── Pontozás ──

    @Test
    void staticScore_ignoresUnreachableEnding() throws Exception {
        ((ArrayNode) scenario().path("content")).add(om.readTree("""
                {"type":{"library":"H5P.AdvancedText 1.1","params":{"text":"árva"}},"nextContentId":-1,"feedback":{"title":"x","endScreenScore":99}}
                """));
        scorer.validateContent(content);
        proceed(0);
        choose(1, 1);
        assertThat(scorer.scoreSession(content, state).maxScore()).isEqualTo(4);
    }

    @Test
    void dynamicScore_countsVisitedScenesOnceWithTheLastChoice() {
        scoring("dynamic-score");
        proceed(0);
        choose(1, 0);
        proceed(2);
        choose(3, 0);
        choose(1, 0);
        proceed(2);
        choose(3, 1);
        H5PScorer.ScoreResult result = scorer.scoreSession(content, state);
        assertThat(result.score()).isEqualTo(8);
        assertThat(result.maxScore()).isEqualTo(8);
        assertThat(result.passed()).isTrue();

        act("restart");
        proceed(0);
        choose(1, 0);
        proceed(2);
        choose(3, 0);
        choose(1, 1);
        // Az 1-es kérdés utolsó választása a befejezéshez vezet: nem ér pontot, de a maximumba beleszámít.
        result = scorer.scoreSession(content, state);
        assertThat(result.score()).isEqualTo(3);
        assertThat(result.maxScore()).isEqualTo(8);
        assertThat(result.passed()).isFalse();
    }

    @Test
    void dynamicScore_backDropsThePointsOfTheLeftBranch() {
        scoring("dynamic-score");
        proceed(0);
        choose(1, 0);
        back(2);
        choose(1, 1);
        assertThat(scorer.scoreSession(content, state).score()).isZero();
    }

    @Test
    void dynamicScore_leavingBeforeAnyPointIsNotCompletion() {
        scoring("dynamic-score");
        ((ObjectNode) alternative(1, 0).path("feedback")).remove("endScreenScore");
        scorer.validateContent(content);
        proceed(0);
        choose(1, 1);
        H5PScorer.ScoreResult result = scorer.scoreSession(content, state);
        assertThat(result.maxScore()).isZero();
        assertThat(result.passed()).isFalse();
    }

    @Test
    void noScore_anyEndingPasses() {
        scoring("no-score");
        proceed(0);
        choose(1, 1);
        H5PScorer.ScoreResult result = scorer.scoreSession(content, state);
        assertThat(result.maxScore()).isZero();
        assertThat(result.passed()).isTrue();
        assertThat(scorer.playerMeta(content).path("scored").asBoolean()).isFalse();
    }

    // ── Validáció ──

    private ObjectNode node(int index) {
        return (ObjectNode) scenario().path("content").get(index);
    }

    private ObjectNode alternative(int node, int index) {
        return (ObjectNode) node(node).path("type").path("params").path("branchingQuestion").path("alternatives").get(index);
    }

    private void assertInvalid(String message, Consumer<ObjectNode> change) {
        ObjectNode original = content.deepCopy();
        change.accept(scenario());
        assertThatThrownBy(() -> scorer.validateContent(content))
                .isInstanceOf(InvalidRequestException.class).hasMessageContaining(message);
        content = original;
    }

    @Test
    void validateContent_acceptsPlayableAndRejectsBrokenStories() throws Exception {
        scorer.validateContent(content);
        assertThatThrownBy(() -> scorer.validateContent(om.readTree("{}"))).isInstanceOf(InvalidRequestException.class);

        assertInvalid("legalább egy jelenet", s -> s.putArray("content"));
        assertInvalid("legfeljebb 200", s -> {
            for (int i = 0; i < 200; i++) ((ArrayNode) s.path("content")).add(node(0).deepCopy());
        });
        assertInvalid("típusa nem támogatott", s -> ((ObjectNode) node(0).path("type")).put("library", "H5P.Video 1.6"));
        assertInvalid("típusa nem támogatott", s -> ((ObjectNode) node(0).path("type")).put("library", "H5P.AdvancedText 2.0"));
        assertInvalid("szövege hiányzik", s -> ((ObjectNode) node(0).path("type").path("params")).put("text", " "));
        assertInvalid("képe hiányzik", s -> ((ObjectNode) node(2).path("type").path("params")).remove("file"));
        assertInvalid("fájltípus", s -> ((ObjectNode) node(2).path("type").path("params").path("file")).put("path", "a.svg"));
        assertInvalid("fájlnév", s -> ((ObjectNode) node(2).path("type").path("params").path("file")).put("path", ""));
        assertInvalid("nem létező jelenetre", s -> node(0).put("nextContentId", 4));
        assertInvalid("nem létező jelenetre", s -> node(0).put("nextContentId", "1"));
        assertInvalid("legalább két választás", s -> ((ArrayNode) node(1).path("type").path("params")
                .path("branchingQuestion").path("alternatives")).remove(0));
        assertInvalid("választása üres", s -> alternative(1, 0).put("text", ""));
        assertInvalid("pontszáma", s -> ((ObjectNode) alternative(1, 0).path("feedback")).put("endScreenScore", -1));
        assertInvalid("pontszáma", s -> ((ObjectNode) s.path("endScreens").get(0)).put("endScreenScore", 1.5));
        assertInvalid("nem lehet befejezéshez jutni", s -> node(2).put("nextContentId", 2));
        assertInvalid("nincs szöveg", s -> s.putArray("endScreens"));
        assertInvalid("befejezéshez pont kell", s -> {
            ((ObjectNode) s.path("endScreens").get(0)).put("endScreenScore", 0);
            ((ObjectNode) alternative(1, 1).path("feedback")).put("endScreenScore", 0);
        });
    }

    @Test
    void validateContent_dynamicScore_needsAWayToFinishWithTheBestChoices() {
        scoring("dynamic-score");
        scorer.validateContent(content);
        // A 3-asból a pontot érő döntés mindig visszavisz, a befejezéshez vezető pedig 0 pontos.
        assertInvalid("legtöbb pontot érő", s -> ((ObjectNode) alternative(3, 0).path("feedback")).put("endScreenScore", 2));
        // Sehol nincs pont.
        assertInvalid("legtöbb pontot érő", s -> {
            ((ObjectNode) alternative(1, 0).path("feedback")).remove("endScreenScore");
            node(2).remove("feedback");
        });
    }

    // ── „A szag nyomában” (plans/stories/a-szag-nyomaban.md) ──

    @ParameterizedTest
    @CsvSource({"Előbb megnézem,Kintről,3,true", "Lezárom,,2,false", "Bemegyek,,1,false"})
    void smellStory_everyEndingIsReachable(String atTheDoor, String atTheEnd, int score, boolean passed) throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/h5p/a-szag-nyomaban.content.json")) {
            content = (ObjectNode) om.readTree(in);
        }
        scorer.validateContent(content);
        state = scorer.newSessionState(content);

        JsonNode view = scorer.sanitizeForPlayer(content, state);
        while (view.has("scene")) {
            JsonNode scene = view.path("scene");
            int node = scene.path("node").asInt();
            view = switch (node) {
                case 1 -> choose(node, indexOf(scene, "Megkérem"));
                case 6 -> choose(node, indexOf(scene, "A molekula rákapcsolódik"));
                case 9 -> choose(node, indexOf(scene, "Több receptor"));
                case 12 -> choose(node, indexOf(scene, "Banán és élesztő"));
                case 15 -> choose(node, indexOf(scene, atTheDoor));
                case 18 -> choose(node, indexOf(scene, atTheEnd));
                default -> proceed(node);
            };
        }
        assertThat(view.path("ending").path("score").asInt()).isEqualTo(score);
        H5PScorer.ScoreResult result = scorer.scoreSession(content, state);
        assertThat(result.maxScore()).isEqualTo(3);
        assertThat(result.passed()).isEqualTo(passed);
    }

    private static int indexOf(JsonNode scene, String prefix) {
        JsonNode alternatives = scene.path("alternatives");
        for (int i = 0; i < alternatives.size(); i++) {
            if (alternatives.get(i).asText().startsWith(prefix)) return i;
        }
        throw new AssertionError("Nincs ilyen választás: " + prefix);
    }
}
