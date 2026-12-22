package com.legymernok.backend.service.h5p.scoring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.legymernok.backend.exception.InvalidRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * {@code H5P.SingleChoiceSet} 1.x (villámkvíz) — a hivatalos {@code scripts/single-choice-set.js} és
 * {@code single-choice.js} szerint:
 * <ul>
 *   <li>minden kérdésnél az ELSŐ válasz a helyes; a lejátszó megkeveri a válaszokat</li>
 *   <li>kérdésenként egy válasz, azonnali visszajelzés (a helyes válasz mindig megmutatva)</li>
 *   <li>pont = helyes válaszok száma, max = kérdések száma, siker: 100·pont/max ≥ passPercentage (alap 100)</li>
 * </ul>
 * Mivel a lejátszó kérdésenként azonnal visszajelez, a szerver munkamenetben ({@code h5p_sessions}) keveri
 * a válaszokat és zárolja kérdésenként az első választ — a pontszám ebből jön, így nem lehet előre
 * „kipuhatolni” a helyes válaszokat.
 */
@Component
@RequiredArgsConstructor
public class SingleChoiceSetScorer implements H5PScorer {

    private final ObjectMapper objectMapper;

    @Override
    public String machineName() {
        return "H5P.SingleChoiceSet";
    }

    @Override
    public boolean usesSession() {
        return true;
    }

    @Override
    public JsonNode sanitizeForPlayer(JsonNode content) {
        // Munkamenet nélkül nem játszható (a sorrend árulná el a helyes választ).
        throw new InvalidRequestException("A villámkvíz csak munkamenettel játszható.");
    }

    @Override
    public ObjectNode playerMeta(JsonNode content) {
        return objectMapper.createObjectNode().put("questionCount", content.path("choices").size());
    }

    @Override
    public void validateContent(JsonNode content) {
        JsonNode choices = content.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            throw new InvalidRequestException("A villámkvízben legalább egy kérdés kell.");
        }
        for (JsonNode choice : choices) {
            JsonNode answers = choice.path("answers");
            if (!choice.path("question").isTextual() || !answers.isArray() || answers.size() < 2 || answers.size() > 4) {
                throw new InvalidRequestException("Minden villámkvíz-kérdéshez szöveg és 2–4 válasz kell.");
            }
            for (JsonNode answer : answers) {
                if (!answer.isTextual() || answer.asText().isBlank()) {
                    throw new InvalidRequestException("A villámkvíz válaszai nem lehetnek üresek.");
                }
            }
        }
    }

    @Override
    public ObjectNode newSessionState(JsonNode content) {
        ObjectNode state = objectMapper.createObjectNode();
        ArrayNode order = state.putArray("order");
        ArrayNode responses = state.putArray("responses");
        for (JsonNode choice : content.path("choices")) {
            List<Integer> perm = new ArrayList<>();
            for (int i = 0; i < choice.path("answers").size(); i++) perm.add(i);
            Collections.shuffle(perm, ThreadLocalRandom.current());
            ArrayNode permNode = order.addArray();
            perm.forEach(permNode::add);
            responses.addNull();
        }
        return state;
    }

    @Override
    public JsonNode sanitizeForPlayer(JsonNode content, ObjectNode state) {
        ObjectNode copy = content.deepCopy();
        JsonNode choices = content.path("choices");
        ArrayNode sanitized = copy.putArray("choices");
        for (int q = 0; q < choices.size(); q++) {
            JsonNode choice = choices.get(q);
            ObjectNode out = sanitized.addObject();
            out.set("question", choice.path("question"));
            ArrayNode answers = out.putArray("answers");
            for (JsonNode original : state.path("order").get(q)) {
                answers.add(choice.path("answers").get(original.asInt()));
            }
        }
        return copy;
    }

    @Override
    public JsonNode sessionView(JsonNode content, ObjectNode state) {
        ObjectNode view = objectMapper.createObjectNode();
        ArrayNode answered = view.putArray("answered");
        JsonNode responses = state.path("responses");
        for (int q = 0; q < responses.size(); q++) {
            if (!responses.get(q).isNull()) {
                answered.add(stepFeedback(state, q, responses.get(q).asInt(), responses.size()));
            }
        }
        view.put("nextQuestion", nextUnanswered(state));
        return view;
    }

    @Override
    public ObjectNode checkStep(JsonNode content, ObjectNode state, JsonNode step) {
        JsonNode questionNode = step.path("question");
        JsonNode answerNode = step.path("answer");
        if (!questionNode.isInt() || !answerNode.isInt()) {
            throw new InvalidRequestException("Érvénytelen válasz.");
        }
        int question = questionNode.asInt();
        int answer = answerNode.asInt();
        if (question != nextUnanswered(state)) {
            throw new InvalidRequestException("Erre a kérdésre most nem lehet válaszolni.");
        }
        int answerCount = state.path("order").get(question).size();
        if (answer < 0 || answer >= answerCount) {
            throw new InvalidRequestException("Érvénytelen válasz.");
        }
        ((ArrayNode) state.get("responses")).set(question, objectMapper.getNodeFactory().numberNode(answer));
        return stepFeedback(state, question, answer, state.path("responses").size());
    }

    @Override
    public ScoreResult score(JsonNode content, JsonNode answers, boolean revealSolutions) {
        throw new InvalidRequestException("A villámkvíz kérdésenként, munkamenetben pontozódik.");
    }

    @Override
    public ScoreResult scoreSession(JsonNode content, ObjectNode state) {
        JsonNode responses = state.path("responses");
        int max = responses.size();
        if (max == 0 || nextUnanswered(state) != -1) {
            throw new InvalidRequestException("Még nem válaszoltál minden kérdésre.");
        }
        int score = 0;
        ObjectNode feedback = objectMapper.createObjectNode();
        ArrayNode questions = feedback.putArray("questions");
        for (int q = 0; q < max; q++) {
            boolean correct = isCorrect(state, q, responses.get(q).asInt());
            if (correct) score++;
            questions.addObject().put("question", q).put("correct", correct);
        }
        int passPercentage = content.path("behaviour").path("passPercentage").asInt(100);
        boolean passed = (100.0 * score / max) >= passPercentage;
        return new ScoreResult(score, max, passed, feedback, null);
    }

    private ObjectNode stepFeedback(ObjectNode state, int question, int answer, int total) {
        JsonNode perm = state.path("order").get(question);
        int correctDisplay = -1;
        for (int i = 0; i < perm.size(); i++) {
            if (perm.get(i).asInt() == 0) correctDisplay = i;
        }
        return objectMapper.createObjectNode()
                .put("question", question)
                .put("answer", answer)
                .put("correct", isCorrect(state, question, answer))
                .put("correctAnswer", correctDisplay)
                .put("done", nextUnanswered(state) == -1)
                .put("total", total);
    }

    private static boolean isCorrect(ObjectNode state, int question, int displayAnswer) {
        return state.path("order").get(question).get(displayAnswer).asInt() == 0;
    }

    /** Az első megválaszolatlan kérdés indexe, vagy -1, ha mind megvan. */
    private static int nextUnanswered(ObjectNode state) {
        JsonNode responses = state.path("responses");
        for (int q = 0; q < responses.size(); q++) {
            if (responses.get(q).isNull()) return q;
        }
        return -1;
    }
}
