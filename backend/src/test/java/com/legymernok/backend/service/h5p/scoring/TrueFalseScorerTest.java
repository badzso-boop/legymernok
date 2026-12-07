package com.legymernok.backend.service.h5p.scoring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.legymernok.backend.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TrueFalseScorerTest {

    private final ObjectMapper om = new ObjectMapper();
    private final TrueFalseScorer scorer = new TrueFalseScorer(om);

    private JsonNode content(String correct, String behaviour) throws Exception {
        return om.readTree("{\"question\":\"A Föld lapos.\",\"correct\":\"" + correct + "\",\"behaviour\":" + behaviour + "}");
    }

    @Test
    void correctAnswer_scoresOne_wrongScoresZero() throws Exception {
        JsonNode c = content("false", "{\"feedbackOnCorrect\":\"Szuper\",\"feedbackOnWrong\":\"Nem\"}");
        H5PScorer.ScoreResult ok = scorer.score(c, om.readTree("{\"answer\":false}"));
        H5PScorer.ScoreResult bad = scorer.score(c, om.readTree("{\"answer\":true}"));

        assertThat(ok.score()).isEqualTo(1);
        assertThat(ok.maxScore()).isEqualTo(1);
        assertThat(ok.passed()).isTrue();
        assertThat(ok.feedback().path("message").asText()).isEqualTo("Szuper");
        assertThat(bad.score()).isZero();
        assertThat(bad.passed()).isFalse();
        assertThat(bad.feedback().path("message").asText()).isEqualTo("Nem");
    }

    @Test
    void correctAnswerRevealedOnlyWhenSolutionsEnabled() throws Exception {
        assertThat(scorer.score(content("true", "{}"), om.readTree("{\"answer\":false}"))
                .feedback().path("correctAnswer").asBoolean()).isTrue();
        assertThat(scorer.score(content("true", "{\"enableSolutionsButton\":false}"), om.readTree("{\"answer\":false}"))
                .feedback().has("correctAnswer")).isFalse();
    }

    @Test
    void sanitize_removesCorrect() throws Exception {
        assertThat(scorer.sanitizeForPlayer(content("true", "{}")).has("correct")).isFalse();
    }

    @Test
    void nonBooleanAnswer_isRejected() throws Exception {
        JsonNode c = content("true", "{}");
        assertThrows(InvalidRequestException.class, () -> scorer.score(c, om.readTree("{\"answer\":\"true\"}")));
        assertThrows(InvalidRequestException.class, () -> scorer.score(c, om.readTree("{}")));
    }
}
