package com.legymernok.backend.service.h5p.scoring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.legymernok.backend.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SingleChoiceSetScorerTest {

    private final ObjectMapper om = new ObjectMapper();
    private final SingleChoiceSetScorer scorer = new SingleChoiceSetScorer(om);

    private JsonNode content() throws Exception {
        return om.readTree("""
                {"choices":[{"question":"Q1","answers":["jó","rossz1","rossz2","rossz3"]},
                            {"question":"Q2","answers":["jó","rossz"]},
                            {"question":"Q3","answers":["jó","rossz"]}]}
                """);
    }

    private int displayOf(JsonNode sanitized, int q, String text) {
        JsonNode answers = sanitized.path("choices").get(q).path("answers");
        for (int i = 0; i < answers.size(); i++) if (answers.get(i).asText().equals(text)) return i;
        return -1;
    }

    private JsonNode step(int q, int a) throws Exception {
        return om.readTree("{\"question\":" + q + ",\"answer\":" + a + "}");
    }

    @Test
    void sanitize_keepsAllAnswersButShufflesPerSession() throws Exception {
        JsonNode c = content();
        boolean firstEverMoved = false;
        for (int i = 0; i < 30 && !firstEverMoved; i++) {
            JsonNode s = scorer.sanitizeForPlayer(c, scorer.newSessionState(c));
            assertThat(s.path("choices").get(0).path("answers")).hasSize(4);
            firstEverMoved = displayOf(s, 0, "jó") != 0;
        }
        assertThat(firstEverMoved).as("a helyes válasz nem mindig az első helyen áll").isTrue();
        assertThrows(InvalidRequestException.class, () -> scorer.sanitizeForPlayer(c));
    }

    @Test
    void steps_mustBeSequential_andScoreDefaultPass100() throws Exception {
        JsonNode c = content();
        ObjectNode state = scorer.newSessionState(c);
        JsonNode s = scorer.sanitizeForPlayer(c, state);

        assertThrows(InvalidRequestException.class, () -> scorer.checkStep(c, state, step(1, 0)));
        assertThrows(InvalidRequestException.class, () -> scorer.checkStep(c, state, step(0, 9)));
        assertThrows(InvalidRequestException.class, () -> scorer.checkStep(c, state, om.readTree("{\"question\":\"0\"}")));

        assertThat(scorer.checkStep(c, state, step(0, displayOf(s, 0, "jó"))).path("correct").asBoolean()).isTrue();
        assertThat(scorer.checkStep(c, state, step(1, displayOf(s, 1, "rossz"))).path("correct").asBoolean()).isFalse();
        assertThrows(InvalidRequestException.class, () -> scorer.scoreSession(c, state));
        JsonNode last = scorer.checkStep(c, state, step(2, displayOf(s, 2, "jó")));
        assertThat(last.path("done").asBoolean()).isTrue();

        H5PScorer.ScoreResult r = scorer.scoreSession(c, state);
        assertThat(r.score()).isEqualTo(2);
        assertThat(r.maxScore()).isEqualTo(3);
        assertThat(r.passed()).isFalse();
    }

    @Test
    void sessionView_reportsAnsweredSteps() throws Exception {
        JsonNode c = content();
        ObjectNode state = scorer.newSessionState(c);
        scorer.checkStep(c, state, step(0, 0));
        JsonNode view = scorer.sessionView(c, state);
        assertThat(view.path("nextQuestion").asInt()).isEqualTo(1);
        assertThat(view.path("answered")).hasSize(1);
    }

    @Test
    void clientAnswersPath_isNotSupported() throws Exception {
        assertThrows(InvalidRequestException.class, () -> scorer.score(content(), om.readTree("{}"), true));
    }

    @Test
    void validateContent_rejectsUnplayableContent() throws Exception {
        scorer.validateContent(content());
        for (String bad : new String[]{
                "{\"choices\":[]}",
                "{\"choices\":[{\"question\":\"Q\"}]}",
                "{\"choices\":[{\"question\":\"Q\",\"answers\":[\"a\"]}]}",
                "{\"choices\":[{\"question\":\"Q\",\"answers\":[\"a\",\" \"]}]}",
                "{\"choices\":[{\"question\":\"Q\",\"answers\":[\"a\",\"b\",\"c\",\"d\",\"e\"]}]}"}) {
            assertThrows(InvalidRequestException.class, () -> scorer.validateContent(om.readTree(bad)), bad);
        }
    }
}
