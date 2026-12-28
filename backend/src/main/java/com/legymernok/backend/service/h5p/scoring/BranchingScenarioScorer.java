package com.legymernok.backend.service.h5p.scoring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.legymernok.backend.exception.InvalidRequestException;
import com.legymernok.backend.service.h5p.H5PPackageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * {@code H5P.BranchingScenario} 1.x (elágazó történet) — plans/story_learning.md.
 *
 * <p>A történetet a szerver vezeti: a kliens mindig csak az aktuális jelenetet (vagy az elért befejezést) kapja
 * meg, a folytatást és a pontokat nem. A jelenet azonosítója a {@code content[]} index, a negatív
 * {@code nextContentId} befejezés. A munkamenet állapota: {@code path} (megtett lépések), {@code current},
 * {@code ended}, és keverésnél {@code order} (kérdésenként a megjelenített alternatívák eredeti indexe).
 *
 * <p>A pontozás a hivatalos {@code src/scripts/scoring.js} szerinti. Tudatos eltérés: {@code static-end-score}
 * mellett csak az elérhető befejezések számítanak a maximumba, különben a misszió teljesíthetetlen lehetne.
 */
@Component
@RequiredArgsConstructor
public class BranchingScenarioScorer implements H5PScorer {

    static final int MAX_NODES = 200;
    /** A hurkok miatt kell: enélkül a munkamenet korlátlanul nőhetne. */
    static final int MAX_PATH = 500;
    static final int MAX_NODE_SCORE = 1_000;

    private static final String TEXT = "H5P.AdvancedText";
    private static final String IMAGE = "H5P.Image";
    private static final String QUESTION = "H5P.BranchingQuestion";

    private static final String STATIC_SCORE = "static-end-score";
    private static final String DYNAMIC_SCORE = "dynamic-score";

    private final ObjectMapper objectMapper;

    @Override
    public String machineName() {
        return "H5P.BranchingScenario";
    }

    @Override
    public boolean usesSession() {
        return true;
    }

    // ── Validáció ──

    @Override
    public void validateContent(JsonNode content) {
        JsonNode nodes = nodes(content);
        if (!nodes.isArray() || nodes.isEmpty()) {
            throw new InvalidRequestException("A történetben legalább egy jelenet kell.");
        }
        if (nodes.size() > MAX_NODES) {
            throw new InvalidRequestException("A történetben legfeljebb " + MAX_NODES + " jelenet lehet.");
        }
        for (int i = 0; i < nodes.size(); i++) {
            validateNode(nodes.get(i), i, nodes.size());
        }
        for (JsonNode endScreen : scenario(content).path("endScreens")) {
            requireValidScore(endScreen.path("endScreenScore"), "Az egyik befejezés");
        }

        BranchingGraph graph = graph(nodes, false);
        Set<Integer> reachable = graph.reachable();
        Set<Integer> canFinish = graph.canFinish();
        for (int node : reachable) {
            if (!canFinish.contains(node)) {
                throw new InvalidRequestException(sceneName(node) + " után nem lehet befejezéshez jutni.");
            }
            for (JsonNode exit : exits(nodes.get(node))) {
                if (target(exit) < 0 && !hasText(exit.path("feedback")) && defaultEndScreen(content, target(exit)).isMissingNode()) {
                    throw new InvalidRequestException(sceneName(node) + " befejezéséhez nincs szöveg.");
                }
            }
        }
        if (isScoring(content, STATIC_SCORE) && staticMaxScore(content) == 0) {
            throw new InvalidRequestException("A pontozott történetben legalább egy elérhető befejezéshez pont kell.");
        }
        if (isScoring(content, DYNAMIC_SCORE) && !hasWinningPath(nodes)) {
            throw new InvalidRequestException("A legtöbb pontot érő döntésekkel nem lehet pontot szerezve befejezni a történetet.");
        }
    }

    /** Van-e olyan út, amely végig a legtöbb pontot érő döntésekkel, pontot szerezve befejezéshez vezet. */
    private static boolean hasWinningPath(JsonNode nodes) {
        BranchingGraph best = graph(nodes, true);
        Set<Integer> canFinish = best.canFinish();
        return best.reachable().stream()
                .anyMatch(node -> canFinish.contains(node) && bestPathScore(nodes.get(node)) > 0);
    }

    private void validateNode(JsonNode node, int index, int nodeCount) {
        String name = sceneName(index);
        JsonNode params = node.path("type").path("params");
        switch (library(node)) {
            case TEXT -> {
                if (!params.path("text").isTextual() || params.path("text").asText().isBlank()) {
                    throw new InvalidRequestException(name + " szövege hiányzik.");
                }
            }
            case IMAGE -> {
                if (!params.path("file").path("path").isTextual()) {
                    throw new InvalidRequestException(name + " képe hiányzik.");
                }
                H5PPackageService.validateMediaPath(params.path("file").path("path").asText());
            }
            case QUESTION -> {
                JsonNode alternatives = alternatives(node);
                if (!alternatives.isArray() || alternatives.size() < 2) {
                    throw new InvalidRequestException(name + " kérdéséhez legalább két választás kell.");
                }
                for (JsonNode alternative : alternatives) {
                    if (!alternative.path("text").isTextual() || alternative.path("text").asText().isBlank()) {
                        throw new InvalidRequestException(name + " egyik választása üres.");
                    }
                }
            }
            default -> throw new InvalidRequestException(name + " típusa nem támogatott (szöveg, kép vagy kérdés lehet).");
        }
        for (JsonNode exit : exits(node)) {
            JsonNode next = exit.path("nextContentId");
            if (!isAbsent(next) && (!next.isIntegralNumber() || !next.canConvertToInt() || next.asInt() >= nodeCount)) {
                throw new InvalidRequestException(name + " nem létező jelenetre mutat.");
            }
            requireValidScore(exit.path("feedback").path("endScreenScore"), name);
        }
    }

    private static void requireValidScore(JsonNode score, String name) {
        if (!isAbsent(score) && (!score.isIntegralNumber() || !score.canConvertToInt()
                || score.asInt() < 0 || score.asInt() > MAX_NODE_SCORE)) {
            throw new InvalidRequestException(name + " pontszáma 0 és " + MAX_NODE_SCORE + " közötti egész szám lehet.");
        }
    }

    // ── Munkamenet ──

    @Override
    public ObjectNode newSessionState(JsonNode content) {
        ObjectNode state = objectMapper.createObjectNode();
        resetPath(state);
        if (scenario(content).path("behaviour").path("randomizeBranchingQuestions").asBoolean(false)) {
            ObjectNode order = state.putObject("order");
            JsonNode nodes = nodes(content);
            for (int i = 0; i < nodes.size(); i++) {
                if (!isQuestion(nodes.get(i))) continue;
                List<Integer> permutation = new ArrayList<>();
                for (int a = 0; a < alternatives(nodes.get(i)).size(); a++) permutation.add(a);
                Collections.shuffle(permutation, ThreadLocalRandom.current());
                ArrayNode permutationNode = order.putArray(String.valueOf(i));
                permutation.forEach(permutationNode::add);
            }
        }
        return state;
    }

    @Override
    public ObjectNode checkStep(JsonNode content, ObjectNode state, JsonNode step) {
        ObjectNode feedback = null;
        switch (step.path("action").asText()) {
            case "proceed" -> feedback = advance(content, state, requireCurrentNode(content, state, step), -1);
            case "choose" -> {
                JsonNode node = requireCurrentNode(content, state, step);
                feedback = advance(content, state, node, originalAlternative(state, node, step.path("alternative")));
            }
            case "back" -> {
                requireCurrentNode(content, state, step);
                if (!canGoBack(content, state)) {
                    throw new InvalidRequestException("Innen nem lehet visszalépni.");
                }
                returnTo(state, state.path("path").size() - 1);
            }
            case "lastDecision" -> {
                int decision = state.path("ended").asBoolean() ? lastDecision(state) : -1;
                if (decision < 0) {
                    throw new InvalidRequestException("Most nincs döntés, amihez vissza lehetne térni.");
                }
                returnTo(state, decision);
            }
            case "restart" -> resetPath(state);
            default -> throw new InvalidRequestException("Érvénytelen lépés.");
        }
        ObjectNode view = view(content, state);
        if (feedback != null) view.set("feedback", feedback);
        return view;
    }

    /** @param alternative az eredeti alternatíva-index, tartalom-jelenetnél -1 @return köztes visszajelzés, vagy null */
    private ObjectNode advance(JsonNode content, ObjectNode state, JsonNode node, int alternative) {
        if (isQuestion(node) != (alternative >= 0)) {
            throw new InvalidRequestException("Érvénytelen lépés.");
        }
        ArrayNode path = (ArrayNode) state.get("path");
        if (path.size() >= MAX_PATH) {
            throw new InvalidRequestException("Túl hosszú út — kezdd újra a történetet.");
        }
        ObjectNode entry = path.addObject().put("node", state.path("current").asInt());
        JsonNode exit = node;
        if (alternative >= 0) {
            entry.put("alternative", alternative);
            exit = alternatives(node).get(alternative);
        }
        int target = target(exit);
        if (target < 0) {
            state.put("ended", true);
            return null;
        }
        state.put("current", target);
        return hasText(exit.path("feedback")) ? screen(exit.path("feedback")) : null;
    }

    private JsonNode requireCurrentNode(JsonNode content, ObjectNode state, JsonNode step) {
        JsonNode node = step.path("node");
        // Dupla kattintás vagy két fülön futó játék: az elavult lépés nem vihet tovább.
        if (state.path("ended").asBoolean() || !node.isInt() || node.asInt() != state.path("current").asInt()) {
            throw new InvalidRequestException("A történet már máshol tart.");
        }
        return nodes(content).get(node.asInt());
    }

    private int originalAlternative(ObjectNode state, JsonNode node, JsonNode displayed) {
        if (!isQuestion(node) || !displayed.isInt()
                || displayed.asInt() < 0 || displayed.asInt() >= alternatives(node).size()) {
            throw new InvalidRequestException("Érvénytelen választás.");
        }
        JsonNode order = currentOrder(state);
        return order.isMissingNode() ? displayed.asInt() : order.get(displayed.asInt()).asInt();
    }

    /** Visszaállás az út {@code index}. lépése elé. */
    private static void returnTo(ObjectNode state, int index) {
        ArrayNode path = (ArrayNode) state.get("path");
        state.put("current", path.get(index).path("node").asInt());
        state.put("ended", false);
        while (path.size() > index) path.remove(path.size() - 1);
    }

    private static void resetPath(ObjectNode state) {
        state.putArray("path");
        state.put("current", 0);
        state.put("ended", false);
    }

    /** Az utolsó döntés helye az úton, vagy -1. */
    private static int lastDecision(ObjectNode state) {
        JsonNode path = state.path("path");
        for (int i = path.size() - 1; i >= 0; i--) {
            if (path.get(i).has("alternative")) return i;
        }
        return -1;
    }

    private static boolean canGoBack(JsonNode content, ObjectNode state) {
        if (state.path("path").isEmpty()) return false;
        return switch (nodes(content).get(state.path("current").asInt()).path("contentBehaviour").asText("useBehavioural")) {
            case "useBehavioural" -> scenario(content).path("behaviour").path("enableBackwardsNavigation").asBoolean(false);
            case "enabled" -> true;
            default -> false;
        };
    }

    // ── A kliensnek küldött nézet: engedélylistával, új objektumként épül, hogy semmi ne szivárogjon ──

    @Override
    public JsonNode sanitizeForPlayer(JsonNode content) {
        throw new InvalidRequestException("Az elágazó történet csak munkamenettel játszható.");
    }

    @Override
    public JsonNode sanitizeForPlayer(JsonNode content, ObjectNode state) {
        JsonNode scenario = scenario(content);
        ObjectNode out = view(content, state);
        copyText(scenario, "title", out, "title");
        JsonNode start = scenario.path("startScreen");
        ObjectNode startScreen = out.putObject("startScreen");
        copyText(start, "startScreenTitle", startScreen, "title");
        copyText(start, "startScreenSubtitle", startScreen, "subtitle");
        copyText(start, "startScreenAltText", startScreen, "imageAlt");
        copyImage(start.path("startScreenImage"), startScreen, "image");
        ObjectNode l10n = out.putObject("l10n");
        scenario.path("l10n").fields().forEachRemaining(label -> {
            if (label.getValue().isTextual()) l10n.set(label.getKey(), label.getValue());
        });
        return out;
    }

    @Override
    public ObjectNode playerMeta(JsonNode content) {
        return objectMapper.createObjectNode()
                .put("scored", isScoring(content, STATIC_SCORE) || isScoring(content, DYNAMIC_SCORE));
    }

    @Override
    public JsonNode sessionView(JsonNode content, ObjectNode state) {
        return objectMapper.createObjectNode().put("started", !state.path("path").isEmpty());
    }

    /** Hol tart a történet: {@code stepCount} és vagy {@code scene}, vagy {@code ending}. */
    private ObjectNode view(JsonNode content, ObjectNode state) {
        ObjectNode view = objectMapper.createObjectNode().put("stepCount", state.path("path").size());
        if (state.path("ended").asBoolean()) {
            view.set("ending", endingView(content, state));
        } else {
            view.set("scene", sceneView(content, state));
        }
        return view;
    }

    private ObjectNode sceneView(JsonNode content, ObjectNode state) {
        int index = state.path("current").asInt();
        JsonNode node = nodes(content).get(index);
        JsonNode type = node.path("type");
        JsonNode params = type.path("params");
        ObjectNode scene = objectMapper.createObjectNode()
                .put("node", index)
                .put("canGoBack", canGoBack(content, state));
        if (node.path("showContentTitle").asBoolean(false)) {
            copyText(type.path("metadata"), "title", scene, "title");
        }
        switch (library(node)) {
            case QUESTION -> {
                scene.put("type", "question");
                copyText(params.path("branchingQuestion"), "question", scene, "question");
                ArrayNode out = scene.putArray("alternatives");
                JsonNode alternatives = alternatives(node);
                JsonNode order = currentOrder(state);
                for (int i = 0; i < alternatives.size(); i++) {
                    int original = order.isMissingNode() ? i : order.get(i).asInt();
                    out.add(alternatives.get(original).path("text").asText());
                }
            }
            case IMAGE -> {
                scene.put("type", "image");
                copyImage(params.path("file"), scene, "image");
                copyText(params, "alt", scene, "imageAlt");
                copyText(node, "proceedButtonText", scene, "proceedButtonText");
            }
            default -> {
                scene.put("type", "text");
                copyText(params, "text", scene, "text");
                copyText(node, "proceedButtonText", scene, "proceedButtonText");
            }
        }
        return scene;
    }

    private ObjectNode endingView(JsonNode content, ObjectNode state) {
        JsonNode exit = lastExit(content, state);
        JsonNode own = exit.path("feedback");
        ObjectNode ending;
        if (hasText(own)) {
            ending = screen(own);
        } else {
            JsonNode end = defaultEndScreen(content, target(exit));
            ending = objectMapper.createObjectNode();
            copyText(end, "endScreenTitle", ending, "title");
            copyText(end, "endScreenSubtitle", ending, "subtitle");
            copyImage(end.path("endScreenImage"), ending, "image");
        }
        return ending
                .put("score", currentScore(content, state))
                .put("maxScore", currentMaxScore(content, state))
                .put("canReturnToDecision", lastDecision(state) >= 0);
    }

    private ObjectNode screen(JsonNode feedback) {
        ObjectNode out = objectMapper.createObjectNode();
        copyText(feedback, "title", out, "title");
        copyText(feedback, "subtitle", out, "subtitle");
        copyImage(feedback.path("image"), out, "image");
        return out;
    }

    private static void copyText(JsonNode from, String field, ObjectNode to, String as) {
        if (from.path(field).isTextual()) to.set(as, from.get(field));
    }

    private static void copyImage(JsonNode image, ObjectNode to, String as) {
        if (!image.path("path").isTextual()) return;
        ObjectNode out = to.putObject(as);
        for (String field : List.of("path", "mime", "width", "height")) {
            if (image.path(field).isValueNode()) out.set(field, image.get(field));
        }
    }

    // ── Pontozás ──

    @Override
    public ScoreResult score(JsonNode content, JsonNode answers, boolean revealSolutions) {
        throw new InvalidRequestException("Az elágazó történet lépésenként, munkamenetben pontozódik.");
    }

    @Override
    public ScoreResult scoreSession(JsonNode content, ObjectNode state) {
        if (!state.path("ended").asBoolean()) {
            throw new InvalidRequestException("Még nem értél a történet végére.");
        }
        int score = currentScore(content, state);
        int max = currentMaxScore(content, state);
        // Összeadott pontozásnál a pont nélküli út (pl. azonnali kilépés, 0/0) nem teljesítés.
        boolean passed = score == max && (max > 0 || !isScoring(content, DYNAMIC_SCORE));
        return new ScoreResult(score, max, passed, null, null);
    }

    private static int currentScore(JsonNode content, ObjectNode state) {
        if (isScoring(content, STATIC_SCORE)) return endScore(content, lastExit(content, state));
        if (!isScoring(content, DYNAMIC_SCORE)) return 0;
        int sum = 0;
        for (Map.Entry<Integer, Integer> visited : lastVisits(state).entrySet()) {
            JsonNode node = nodes(content).get(visited.getKey());
            sum += pathScore(isQuestion(node) ? alternatives(node).get(visited.getValue()) : node);
        }
        return sum;
    }

    /** Dinamikus pontozásnál a bejárt út maximuma (a hivatalos {@code calculateDynamicMaxScore}). */
    private static int currentMaxScore(JsonNode content, ObjectNode state) {
        if (isScoring(content, STATIC_SCORE)) return staticMaxScore(content);
        if (!isScoring(content, DYNAMIC_SCORE)) return 0;
        int sum = 0;
        for (int index : lastVisits(state).keySet()) sum += bestPathScore(nodes(content).get(index));
        return sum;
    }

    private static int staticMaxScore(JsonNode content) {
        JsonNode nodes = nodes(content);
        int max = 0;
        for (int index : graph(nodes, false).reachable()) {
            for (JsonNode exit : exits(nodes.get(index))) {
                if (target(exit) < 0) max = Math.max(max, endScore(content, exit));
            }
        }
        return max;
    }

    /** Hurokban egy jelenet egyszer számít, az utolsó választással. Jelenet → alternatíva (tartalomnál -1). */
    private static Map<Integer, Integer> lastVisits(ObjectNode state) {
        Map<Integer, Integer> visits = new LinkedHashMap<>();
        for (JsonNode entry : state.path("path")) {
            visits.put(entry.path("node").asInt(), entry.path("alternative").asInt(-1));
        }
        return visits;
    }

    /** A befejezés pontja: a sajátja, vagy ha nincs, az alapértelmezett befejezésé. */
    private static int endScore(JsonNode content, JsonNode exit) {
        JsonNode own = exit.path("feedback").path("endScreenScore");
        return isAbsent(own) ? defaultEndScreen(content, target(exit)).path("endScreenScore").asInt(0) : own.asInt();
    }

    /** Dinamikus pontozásnál csak a továbbvezető lépés ér pontot, a befejezéshez vezető nem (mint a hivatalosnál). */
    private static int pathScore(JsonNode exit) {
        return target(exit) < 0 ? 0 : exit.path("feedback").path("endScreenScore").asInt(0);
    }

    private static int bestPathScore(JsonNode node) {
        int best = 0;
        for (JsonNode exit : exits(node)) best = Math.max(best, pathScore(exit));
        return best;
    }

    // ── A content.json olvasása ──

    /** @param onlyBest csak a jelenet legtöbb pontot érő továbblépései (dinamikus pontozáshoz) */
    private static BranchingGraph graph(JsonNode nodes, boolean onlyBest) {
        List<List<Integer>> targets = new ArrayList<>();
        for (JsonNode node : nodes) {
            List<Integer> nodeTargets = new ArrayList<>();
            for (JsonNode exit : exits(node)) {
                if (!onlyBest || pathScore(exit) == bestPathScore(node)) nodeTargets.add(target(exit));
            }
            targets.add(nodeTargets);
        }
        return new BranchingGraph(targets);
    }

    private static JsonNode scenario(JsonNode content) {
        return content.path("branchingScenario");
    }

    private static JsonNode nodes(JsonNode content) {
        return scenario(content).path("content");
    }

    private static String library(JsonNode node) {
        String library = node.path("type").path("library").asText();
        int space = library.indexOf(' ');
        // Más fő verzió szerkezete eltérhet, azt nem támogatjuk.
        return space > 0 && library.startsWith("1.", space + 1) ? library.substring(0, space) : "";
    }

    private static boolean isQuestion(JsonNode node) {
        return QUESTION.equals(library(node));
    }

    private static JsonNode alternatives(JsonNode node) {
        return node.path("type").path("params").path("branchingQuestion").path("alternatives");
    }

    /** Ahonnan tovább lehet menni: kérdésnél az alternatívák, tartalomnál maga a jelenet. */
    private static Iterable<JsonNode> exits(JsonNode node) {
        return isQuestion(node) ? alternatives(node) : List.of(node);
    }

    private static JsonNode lastExit(JsonNode content, ObjectNode state) {
        JsonNode last = state.path("path").get(state.path("path").size() - 1);
        JsonNode node = nodes(content).get(last.path("node").asInt());
        return isQuestion(node) ? alternatives(node).get(last.path("alternative").asInt()) : node;
    }

    private static JsonNode currentOrder(ObjectNode state) {
        return state.path("order").path(state.path("current").asText());
    }

    /** Hiányzó {@code nextContentId} = befejezés, mint a hivatalos lejátszóban. */
    private static int target(JsonNode exit) {
        return exit.path("nextContentId").asInt(-1);
    }

    /** A célhoz tartozó befejezés; ha nincs ilyen azonosítójú, az első. Üres listánál {@code MissingNode}. */
    private static JsonNode defaultEndScreen(JsonNode content, int target) {
        JsonNode endScreens = scenario(content).path("endScreens");
        for (JsonNode endScreen : endScreens) {
            if (endScreen.path("contentId").isInt() && endScreen.path("contentId").asInt() == target) return endScreen;
        }
        return endScreens.path(0);
    }

    /** Van-e megjeleníthető visszajelzés (a pontszám önmagában nem az). */
    private static boolean hasText(JsonNode feedback) {
        return !feedback.path("title").asText("").isBlank() || !feedback.path("subtitle").asText("").isBlank()
                || feedback.path("image").path("path").isTextual();
    }

    private static boolean isScoring(JsonNode content, String option) {
        return option.equals(scenario(content).path("scoringOptionGroup").path("scoringOption").asText());
    }

    private static boolean isAbsent(JsonNode node) {
        return node.isMissingNode() || node.isNull();
    }

    private static String sceneName(int index) {
        return "A(z) " + (index + 1) + ". jelenet";
    }
}
