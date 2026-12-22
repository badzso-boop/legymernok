package com.legymernok.backend.service.h5p.scoring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.legymernok.backend.exception.InvalidRequestException;
import com.legymernok.backend.service.h5p.scoring.StarMarkupParser.BlanksSolution;
import com.legymernok.backend.service.h5p.scoring.StarMarkupParser.Part;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code H5P.Blanks} 1.x (hézagkitöltés) — a hivatalos {@code js/blanks.js} és {@code js/cloze.js} pontozása:
 * <ul>
 *   <li>max = a hézagok száma az összes kérdésben ({@code getMaxScore}), pont = a helyes hézagok száma
 *       ({@code getScore}), siker: pont == max;</li>
 *   <li>a válasz trimmelve ({@code getUserAnswer}, a {@code &nbsp;} szóközzé), a megoldás is trimmelve;</li>
 *   <li>{@code behaviour.caseSensitive} (alap: true) — ha nem true, kisbetűsítve hasonlít ({@code Cloze});</li>
 *   <li>{@code behaviour.acceptSpellingErrors} (alap: false): Damerau–Levenshtein — ha a megoldás hossza
 *       &gt; 9, ≤ 2 eltérés, ha &gt; 3, ≤ 1 eltérés is helyes ({@code cloze.js correct()}).</li>
 * </ul>
 * A lejátszó a kérdéseket {@code segments}-ként kapja (szöveg + üres hézag, tippel), megoldás nélkül.
 */
@Component
@RequiredArgsConstructor
public class BlanksScorer implements H5PScorer {

    static final int MAX_ANSWER_LENGTH = 200;
    /** A frontend ezekkel a karakterekkel jelöli a hézagokat a HTML-ben — a tartalomban nem maradhatnak. */
    private static final String MARKER_CHARS = "[\\uE000\\uE001]";

    private final ObjectMapper objectMapper;

    @Override
    public String machineName() {
        return "H5P.Blanks";
    }

    @Override
    public JsonNode sanitizeForPlayer(JsonNode content) {
        ObjectNode copy = content.deepCopy();
        copy.remove("questions");
        ArrayNode segments = copy.putArray("segments");
        int index = 0;
        for (String question : questions(content)) {
            ArrayNode questionSegments = segments.addArray();
            for (Part part : StarMarkupParser.splitBlanks(question)) {
                if (part.blank()) {
                    ObjectNode blank = questionSegments.addObject().put("type", "blank").put("index", index++);
                    String tip = StarMarkupParser.parseBlanks(part.text()).tip();
                    if (tip != null) {
                        blank.put("tip", tip);
                    }
                } else {
                    questionSegments.addObject().put("type", "text")
                            .put("html", part.text().replaceAll(MARKER_CHARS, ""));
                }
            }
        }
        return copy;
    }

    @Override
    public ObjectNode playerMeta(JsonNode content) {
        return objectMapper.createObjectNode().put("blankCount", blanks(content).size());
    }

    @Override
    public ScoreResult score(JsonNode content, JsonNode answers, boolean revealSolutions) {
        List<BlanksSolution> blanks = blanks(content);
        List<String> given = parseAnswers(answers, blanks.size());

        JsonNode behaviour = content.path("behaviour");
        boolean caseSensitive = behaviour.path("caseSensitive").asBoolean(true);
        boolean acceptSpellingErrors = behaviour.path("acceptSpellingErrors").asBoolean(false);
        boolean solutionsEnabled = behaviour.path("enableSolutionsButton").asBoolean(true);
        boolean requiresInput = behaviour.path("showSolutionsRequiresInput").asBoolean(true);

        int score = 0;
        boolean allFilledOut = true;
        boolean[] correct = new boolean[blanks.size()];
        for (int i = 0; i < blanks.size(); i++) {
            correct[i] = isCorrect(blanks.get(i).solutions(), given.get(i), caseSensitive, acceptSpellingErrors);
            if (correct[i]) score++;
            // Cloze.filledOut: üres válasz is „kitöltött”, ha helyes
            if (given.get(i).isEmpty() && !correct[i]) allFilledOut = false;
        }
        int maxScore = blanks.size();
        boolean passed = score == maxScore;
        // blanks.js allowSolution: showSolutionsRequiresInput mellett csak teljes kitöltésnél van megoldás.
        boolean showSolutions = solutionsEnabled && (revealSolutions || passed) && !(requiresInput && !allFilledOut);

        ObjectNode feedback = objectMapper.createObjectNode();
        ArrayNode perBlank = feedback.putArray("blanks");
        for (int i = 0; i < blanks.size(); i++) {
            ObjectNode item = perBlank.addObject().put("index", i).put("correct", correct[i]);
            if (showSolutions && !correct[i]) {
                // Cloze.showSolution: csak a hibásaknál, az alternatívák „/”-rel
                item.put("solution", String.join("/", blanks.get(i).solutions()));
            }
        }
        feedback.put("showSolutions", showSolutions);

        ObjectNode normalized = objectMapper.createObjectNode();
        ArrayNode normalizedAnswers = normalized.putArray("answers");
        given.forEach(normalizedAnswers::add);
        return new ScoreResult(score, maxScore, passed, feedback, normalized);
    }

    @Override
    public int maxScore(JsonNode content) {
        return blanks(content).size();
    }

    @Override
    public void validateContent(JsonNode content) {
        List<BlanksSolution> blanks = blanks(content);
        if (blanks.isEmpty()) {
            throw new InvalidRequestException("A hézagkitöltésben legalább egy hézag kell (*megoldás*).");
        }
        for (BlanksSolution blank : blanks) {
            if (blank.solutions().stream().allMatch(String::isBlank)) {
                throw new InvalidRequestException("Minden hézagnak legalább egy nem üres megoldás kell.");
            }
        }
    }

    /** cloze.js correct(). */
    static boolean isCorrect(List<String> solutions, String answered, boolean caseSensitive, boolean acceptSpellingErrors) {
        String answer = caseSensitive ? answered : StarMarkupParser.lower(answered);
        for (String raw : solutions) {
            String solution = caseSensitive ? raw : StarMarkupParser.lower(raw);
            String trimmed = StarMarkupParser.jsTrim(solution);
            if (acceptSpellingErrors) {
                int distance = StarMarkupParser.damerauLevenshtein(answer, trimmed);
                if (solution.length() > 9 && distance <= 2) return true;
                if (solution.length() > 3 && distance <= 1) return true;
            }
            if (answer.equals(trimmed)) return true;
        }
        return false;
    }

    /** blanks.js: az üres kérdések kimaradnak. */
    private static List<String> questions(JsonNode content) {
        List<String> questions = new ArrayList<>();
        for (JsonNode question : content.path("questions")) {
            if (question.isTextual() && !question.asText().isEmpty()) {
                questions.add(question.asText());
            }
        }
        return questions;
    }

    private static List<BlanksSolution> blanks(JsonNode content) {
        List<BlanksSolution> blanks = new ArrayList<>();
        for (String question : questions(content)) {
            for (Part part : StarMarkupParser.splitBlanks(question)) {
                if (part.blank()) {
                    blanks.add(StarMarkupParser.parseBlanks(part.text()));
                }
            }
        }
        return blanks;
    }

    private static List<String> parseAnswers(JsonNode answers, int count) {
        JsonNode node = answers.path("answers");
        if (!node.isArray() || node.size() != count) {
            throw new InvalidRequestException("Érvénytelen válasz.");
        }
        List<String> result = new ArrayList<>(count);
        for (JsonNode item : node) {
            if (!item.isTextual() || item.asText().length() > MAX_ANSWER_LENGTH) {
                throw new InvalidRequestException("Érvénytelen válasz.");
            }
            // Cloze.getUserAnswer: H5P.trim(val.replace(/&nbsp;/g, ' '))
            result.add(StarMarkupParser.jsTrim(item.asText().replace("&nbsp;", " ")));
        }
        return result;
    }
}
