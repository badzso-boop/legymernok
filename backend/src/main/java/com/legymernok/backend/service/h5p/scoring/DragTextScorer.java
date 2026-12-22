package com.legymernok.backend.service.h5p.scoring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.legymernok.backend.exception.InvalidRequestException;
import com.legymernok.backend.service.h5p.scoring.StarMarkupParser.DragTextSolution;
import com.legymernok.backend.service.h5p.scoring.StarMarkupParser.Part;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * {@code H5P.DragText} 1.x (szóbehúzás) — a hivatalos {@code src/scripts/drag-text.js} pontozása:
 * <ul>
 *   <li>a {@code textField} minden {@code *szó*} része egy hely (droppable) és egy húzható szó; a
 *       {@code distractors} {@code *szó*} részei csak húzható szavak;</li>
 *   <li>egy hely akkor helyes, ha a benne lévő szó szövege egyezik a hely szövegével
 *       ({@code Droppable.isCorrect}) — azonos szavak tehát felcserélhetők;</li>
 *   <li>max = a helyek száma ({@code getMaxScore}), pont = a helyes helyek száma ({@code calculateScore}),
 *       siker: pont == max.</li>
 * </ul>
 * A lejátszó a szöveget {@code segments}-ként (szöveg + üres hely, tippel) és a szavakat szerver által kevert
 * {@code words} listaként kapja: azt nem tudja meg, melyik szó hova való.
 */
@Component
@RequiredArgsConstructor
public class DragTextScorer implements H5PScorer {

    private final ObjectMapper objectMapper;

    @Override
    public String machineName() {
        return "H5P.DragText";
    }

    @Override
    public JsonNode sanitizeForPlayer(JsonNode content) {
        ObjectNode copy = content.deepCopy();
        copy.remove("textField");
        copy.remove("distractors");
        ArrayNode segments = copy.putArray("segments");
        int index = 0;
        for (Part part : StarMarkupParser.splitDragText(content.path("textField").asText(""))) {
            if (part.blank()) {
                ObjectNode blank = segments.addObject().put("type", "blank").put("index", index++);
                String tip = StarMarkupParser.parseDragText(part.text()).tip();
                if (tip != null) {
                    blank.put("tip", tip);
                }
            } else {
                // drag-text.js HTML-ként szúrja be a szöveget → a lejátszó dekódolva kapja (sima szövegként jeleníti meg)
                segments.addObject().put("type", "text").put("text", StarMarkupParser.decodeEntities(part.text()));
            }
        }
        List<String> words = pool(content);
        Collections.shuffle(words);
        ArrayNode wordsNode = copy.putArray("words");
        words.forEach(wordsNode::add);
        return copy;
    }

    @Override
    public ObjectNode playerMeta(JsonNode content) {
        return objectMapper.createObjectNode().put("blankCount", dropZones(content).size());
    }

    @Override
    public ScoreResult score(JsonNode content, JsonNode answers, boolean revealSolutions) {
        List<DragTextSolution> zones = dropZones(content);
        List<String> placements = parsePlacements(answers, zones.size(), pool(content));
        boolean solutionsEnabled = content.path("behaviour").path("enableSolutionsButton").asBoolean(true);

        int score = 0;
        boolean[] correct = new boolean[zones.size()];
        for (int i = 0; i < zones.size(); i++) {
            correct[i] = zones.get(i).text().equals(placements.get(i));
            if (correct[i]) score++;
        }
        int maxScore = zones.size();
        boolean passed = score == maxScore;
        boolean showSolutions = solutionsEnabled && (revealSolutions || passed);

        ObjectNode feedback = objectMapper.createObjectNode();
        ArrayNode perZone = feedback.putArray("blanks");
        for (int i = 0; i < zones.size(); i++) {
            DragTextSolution zone = zones.get(i);
            ObjectNode item = perZone.addObject().put("index", i).put("correct", correct[i]);
            // drag-text.js: a \+ / \- visszajelzés csak a szót tartalmazó helyeknél jelenik meg
            String text = correct[i] ? zone.correctFeedback() : placements.get(i) != null ? zone.incorrectFeedback() : null;
            if (text != null) {
                item.put("feedback", text);
            }
            if (showSolutions && !correct[i]) {
                item.put("solution", zone.text());
            }
        }
        feedback.put("showSolutions", showSolutions);

        ObjectNode normalized = objectMapper.createObjectNode();
        ArrayNode normalizedPlacements = normalized.putArray("placements");
        placements.forEach(normalizedPlacements::add);
        return new ScoreResult(score, maxScore, passed, feedback, normalized);
    }

    @Override
    public int maxScore(JsonNode content) {
        return dropZones(content).size();
    }

    @Override
    public void validateContent(JsonNode content) {
        List<DragTextSolution> zones = dropZones(content);
        if (zones.isEmpty()) {
            throw new InvalidRequestException("A szóbehúzásban legalább egy behúzandó szó kell (*szó*).");
        }
        if (zones.stream().anyMatch(zone -> zone.text().isBlank())) {
            throw new InvalidRequestException("Minden behúzandó szónak nem üresnek kell lennie.");
        }
    }

    private static List<DragTextSolution> dropZones(JsonNode content) {
        List<DragTextSolution> zones = new ArrayList<>();
        for (Part part : StarMarkupParser.splitDragText(content.path("textField").asText(""))) {
            if (part.blank()) {
                zones.add(StarMarkupParser.parseDragText(part.text()));
            }
        }
        return zones;
    }

    /** Az összes húzható szó: a helyek szavai és a distractorok (drag-text.js: createDraggable). */
    private static List<String> pool(JsonNode content) {
        List<String> words = new ArrayList<>();
        dropZones(content).forEach(zone -> words.add(zone.text()));
        for (Part part : StarMarkupParser.splitDragText(content.path("distractors").asText(""))) {
            if (part.blank() && !part.text().isBlank()) {
                words.add(StarMarkupParser.parseDragText(part.text()).text());
            }
        }
        return words;
    }

    private static List<String> parsePlacements(JsonNode answers, int count, List<String> pool) {
        JsonNode node = answers.path("placements");
        if (!node.isArray() || node.size() != count) {
            throw new InvalidRequestException("Érvénytelen válasz.");
        }
        Map<String, Integer> available = new HashMap<>();
        pool.forEach(word -> available.merge(word, 1, Integer::sum));
        List<String> placements = new ArrayList<>(count);
        for (JsonNode item : node) {
            if (item.isNull()) {
                placements.add(null);
                continue;
            }
            // Minden szó legfeljebb annyiszor tehető le, ahányszor a pool-ban van (multiset).
            if (!item.isTextual() || available.getOrDefault(item.asText(), 0) <= 0) {
                throw new InvalidRequestException("Érvénytelen válasz.");
            }
            available.merge(item.asText(), -1, Integer::sum);
            placements.add(item.asText());
        }
        return placements;
    }
}
