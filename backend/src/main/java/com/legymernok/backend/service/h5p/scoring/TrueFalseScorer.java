package com.legymernok.backend.service.h5p.scoring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.legymernok.backend.exception.InvalidRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * {@code H5P.TrueFalse} 1.x — a hivatalos {@code scripts/h5p-true-false.js} szerint: max 1 pont,
 * helyes válaszra 1, különben 0. A {@code correct} mező {@code "true"}/{@code "false"} szöveg.
 */
@Component
@RequiredArgsConstructor
public class TrueFalseScorer implements H5PScorer {

    private final ObjectMapper objectMapper;

    @Override
    public String machineName() {
        return "H5P.TrueFalse";
    }

    @Override
    public JsonNode sanitizeForPlayer(JsonNode content) {
        ObjectNode copy = content.deepCopy();
        copy.remove("correct");
        // A visszajelző szövegek gyakran elárulják a választ („Helyes, a víz 100 °C-on forr”).
        if (copy.get("behaviour") instanceof ObjectNode behaviour) {
            behaviour.remove("feedbackOnCorrect");
            behaviour.remove("feedbackOnWrong");
        }
        return copy;
    }

    @Override
    public ObjectNode playerMeta(JsonNode content) {
        return objectMapper.createObjectNode();
    }

    @Override
    public int maxScore(JsonNode content) {
        return 1;
    }

    @Override
    public ScoreResult score(JsonNode content, JsonNode answers, boolean revealSolutions) {
        JsonNode answer = answers.path("answer");
        if (!answer.isBoolean()) {
            throw new InvalidRequestException("Érvénytelen válasz.");
        }
        // A hivatalos lejátszó csak a "true" SZÖVEGET tekinti igaznak (params.correct === 'true').
        JsonNode correctNode = content.path("correct");
        boolean correctAnswer = correctNode.isMissingNode() || (correctNode.isTextual() && "true".equals(correctNode.asText()));
        boolean isCorrect = answer.asBoolean() == correctAnswer;
        JsonNode behaviour = content.path("behaviour");
        boolean showSolutions = behaviour.path("enableSolutionsButton").asBoolean(true) && (revealSolutions || isCorrect);

        ObjectNode feedback = objectMapper.createObjectNode().put("correct", isCorrect).put("showSolutions", showSolutions);
        if (showSolutions) {
            feedback.put("correctAnswer", correctAnswer);
        }
        String message = isCorrect ? behaviour.path("feedbackOnCorrect").asText("") : behaviour.path("feedbackOnWrong").asText("");
        if (!message.isBlank()) {
            feedback.put("message", message);
        }
        return new ScoreResult(isCorrect ? 1 : 0, 1, isCorrect, feedback,
                objectMapper.createObjectNode().put("answer", answer.asBoolean()));
    }
}
