package com.legymernok.backend.service.h5p.scoring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.legymernok.backend.exception.InvalidRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * {@code H5P.MultiChoice} 1.x — a hivatalos {@code js/multichoice.js} pontozása:
 * <ul>
 *   <li>{@code singleAnswer} = {@code type == single}, vagy {@code type == auto} és pontosan 1 helyes válasz</li>
 *   <li>pont = Σ(kiválasztott helyes) − Σ(kiválasztott hibás), min. 0 (súly = 1)</li>
 *   <li>ha nincs helyes válasz ({@code blankIsCorrect}) és semmit nem jelölt: teljes pont</li>
 *   <li>max = helyes válaszok száma, kivéve {@code singleAnswer} vagy {@code singlePoint} esetén 1</li>
 *   <li>{@code singlePoint}: 1 pont, ha 100·pont/helyesek ≥ {@code passPercentage}, különben 0</li>
 *   <li>siker: 100·pont/max ≥ {@code passPercentage}</li>
 * </ul>
 * Alapértékek a lejátszó {@code defaults}-a szerint (singlePoint=true, passPercentage=100, type=auto).
 */
@Component
@RequiredArgsConstructor
public class MultiChoiceScorer implements H5PScorer {

    private final ObjectMapper objectMapper;

    @Override
    public String machineName() {
        return "H5P.MultiChoice";
    }

    @Override
    public JsonNode sanitizeForPlayer(JsonNode content) {
        ObjectNode copy = content.deepCopy();
        for (JsonNode answer : copy.path("answers")) {
            if (answer instanceof ObjectNode answerObject) {
                answerObject.remove("correct");
                if (answerObject.get("tipsAndFeedback") instanceof ObjectNode feedback) {
                    feedback.remove("chosenFeedback");
                    feedback.remove("notChosenFeedback");
                }
            }
        }
        return copy;
    }

    @Override
    public ObjectNode playerMeta(JsonNode content) {
        return objectMapper.createObjectNode()
                .put("singleAnswer", isSingleAnswer(content))
                .put("answerCount", content.path("answers").size());
    }

    @Override
    public ScoreResult score(JsonNode content, JsonNode answers, boolean revealSolutions) {
        JsonNode choices = content.path("answers");
        int count = choices.size();
        Set<Integer> selected = parseSelected(answers, count);
        boolean singleAnswer = isSingleAnswer(content);
        if (singleAnswer && selected.size() > 1) {
            throw new InvalidRequestException("Ennél a kérdésnél csak egy válasz jelölhető.");
        }

        JsonNode behaviour = content.path("behaviour");
        boolean singlePoint = behaviour.path("singlePoint").asBoolean(true);
        int passPercentage = behaviour.path("passPercentage").asInt(100);
        boolean solutionsEnabled = behaviour.path("enableSolutionsButton").asBoolean(true);
        boolean requiresInput = behaviour.path("showSolutionsRequiresInput").asBoolean(true);

        int numCorrect = 0;
        for (JsonNode choice : choices) {
            if (choice.path("correct").asBoolean(false)) numCorrect++;
        }
        boolean blankIsCorrect = numCorrect == 0;
        int calculatedMax = blankIsCorrect ? 1 : numCorrect;

        int score = 0;
        for (int index : selected) {
            score += choices.get(index).path("correct").asBoolean(false) ? 1 : -1;
        }
        score = Math.max(score, 0);
        if (selected.isEmpty() && blankIsCorrect) {
            score = 1;
        }
        if (singlePoint) {
            score = (100.0 * score / calculatedMax) >= passPercentage ? 1 : 0;
        }
        int maxScore = (!singleAnswer && !singlePoint) ? calculatedMax : 1;
        boolean passed = (100.0 * score / maxScore) >= passPercentage;
        // A hivatalos lejátszó válasz nélkül nem mutat megoldást (showSolutionsRequiresInput), és mi csak
        // végleges kitöltésnél mutatjuk a ki nem választott helyes válaszokat.
        boolean showSolutions = solutionsEnabled && (revealSolutions || passed)
                && !(requiresInput && selected.isEmpty() && !blankIsCorrect);

        ObjectNode feedback = objectMapper.createObjectNode();
        ArrayNode perAnswer = feedback.putArray("answers");
        for (int i = 0; i < count; i++) {
            JsonNode choice = choices.get(i);
            boolean isSelected = selected.contains(i);
            boolean isCorrect = choice.path("correct").asBoolean(false);
            ObjectNode item = perAnswer.addObject().put("index", i).put("selected", isSelected);
            // A kiválasztott válaszok helyessége mindig látszik; a ki nem választottaké csak megoldás-mutatásnál.
            if (isSelected || showSolutions) {
                item.put("correct", isCorrect);
            }
            JsonNode tips = choice.path("tipsAndFeedback");
            String text = isSelected ? tips.path("chosenFeedback").asText("") : tips.path("notChosenFeedback").asText("");
            if (!text.isBlank()) {
                item.put("feedback", text);
            }
        }
        feedback.put("showSolutions", showSolutions);
        ObjectNode normalized = objectMapper.createObjectNode();
        ArrayNode normalizedSelected = normalized.putArray("selected");
        selected.stream().sorted().forEach(normalizedSelected::add);
        return new ScoreResult(score, maxScore, passed, feedback, normalized);
    }

    @Override
    public int maxScore(JsonNode content) {
        int numCorrect = 0;
        for (JsonNode choice : content.path("answers")) {
            if (choice.path("correct").asBoolean(false)) numCorrect++;
        }
        boolean singlePoint = content.path("behaviour").path("singlePoint").asBoolean(true);
        return (!isSingleAnswer(content) && !singlePoint) ? (numCorrect == 0 ? 1 : numCorrect) : 1;
    }

    private static boolean isSingleAnswer(JsonNode content) {
        String type = content.path("behaviour").path("type").asText("auto");
        if ("auto".equals(type)) {
            int numCorrect = 0;
            for (JsonNode choice : content.path("answers")) {
                if (choice.path("correct").asBoolean(false)) numCorrect++;
            }
            return numCorrect == 1;
        }
        return "single".equals(type);
    }

    private static Set<Integer> parseSelected(JsonNode answers, int count) {
        JsonNode selectedNode = answers.path("selected");
        if (!selectedNode.isArray() || selectedNode.size() > count) {
            throw new InvalidRequestException("Érvénytelen válasz.");
        }
        Set<Integer> selected = new LinkedHashSet<>();
        for (JsonNode node : selectedNode) {
            if (!node.isInt() || node.asInt() < 0 || node.asInt() >= count || !selected.add(node.asInt())) {
                throw new InvalidRequestException("Érvénytelen válasz.");
            }
        }
        return selected;
    }
}
