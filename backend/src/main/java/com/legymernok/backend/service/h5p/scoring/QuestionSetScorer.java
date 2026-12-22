package com.legymernok.backend.service.h5p.scoring;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.legymernok.backend.exception.InvalidRequestException;
import com.legymernok.backend.service.h5p.H5PNativeTypeRegistry;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * {@code H5P.QuestionSet} 1.x (kérdéssor) — a hivatalos {@code js/questionset.js} szerint:
 * <ul>
 *   <li>pont = Σ gyermek pontja, max = Σ gyermek maximuma ({@code getScore/getMaxScore}) — a meg nem
 *       válaszolt gyermek maximuma is beszámít;</li>
 *   <li>siker: 100·pont/max ≥ {@code passPercentage} (alap: 50);</li>
 *   <li>{@code poolSize} &gt; 0: véletlen {@code poolSize} darab kérdés; különben {@code randomQuestions}: kevert
 *       sorrend (a kiválasztás a szerveren, a munkamenetben dől el);</li>
 *   <li>{@code override.retryButton} / {@code override.showSolutionButton} ({@code on}/{@code off}) a gyermekek
 *       {@code enableRetry}/{@code enableSolutionsButton}-ját írja felül.</li>
 * </ul>
 * Lépésenként (munkamenetben) pontoz: minden gyermek ellenőrzése egy lépés, amit a gyermek saját pontozója értékel
 * ki; újrapróbálás nélküli gyermeknél az eredmény zárolva. A gyermek-típusok: a natív, pontozóval rendelkező
 * kérdés-típusok (a többi — pl. DragQuestion, Essay — a hivatalos lejátszóval jön, ld. a terv 6. lépését).
 * {@code override.checkButton = false} (csak a végén ellenőrzés): a lépés válasza és a munkamenet-nézet nem árul el
 * pontot/visszajelzést (a lejátszó a gyermek gombjait el is rejti), az eredmény csak a befejezéskor látszik.
 */
@Component
public class QuestionSetScorer implements H5PScorer {

    private final ObjectMapper objectMapper;
    private final Map<String, H5PScorer> children;
    private final H5PNativeTypeRegistry nativeTypeRegistry;

    public QuestionSetScorer(ObjectMapper objectMapper, H5PNativeTypeRegistry nativeTypeRegistry, MultiChoiceScorer multiChoice,
                             TrueFalseScorer trueFalse, BlanksScorer blanks, DragTextScorer dragText) {
        this.objectMapper = objectMapper;
        this.nativeTypeRegistry = nativeTypeRegistry;
        this.children = List.of(multiChoice, trueFalse, blanks, dragText).stream()
                .collect(Collectors.toUnmodifiableMap(H5PScorer::machineName, Function.identity()));
    }

    @Override
    public String machineName() {
        return "H5P.QuestionSet";
    }

    @Override
    public boolean usesSession() {
        return true;
    }

    @Override
    public boolean retryEnabled(JsonNode content) {
        return content.path("endGame").path("showRetryButton").asBoolean(true);
    }

    @Override
    public ObjectNode newSessionState(JsonNode content) {
        int count = content.path("questions").size();
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < count; i++) order.add(i);
        int poolSize = content.path("poolSize").asInt(0);
        if (poolSize > 0) {
            Collections.shuffle(order, ThreadLocalRandom.current());
            order = new ArrayList<>(order.subList(0, Math.min(poolSize, count)));
        } else if (content.path("randomQuestions").asBoolean(false)) {
            Collections.shuffle(order, ThreadLocalRandom.current());
        }
        ObjectNode state = objectMapper.createObjectNode();
        ArrayNode orderNode = state.putArray("order");
        order.forEach(orderNode::add);
        state.putObject("results");
        return state;
    }

    @Override
    public JsonNode sanitizeForPlayer(JsonNode content) {
        return sanitizeForPlayer(content, newSessionState(content));
    }

    @Override
    public JsonNode sanitizeForPlayer(JsonNode content, ObjectNode sessionState) {
        ObjectNode copy = content.deepCopy();
        ArrayNode questions = copy.putArray("questions");
        for (int index : order(sessionState)) {
            JsonNode question = content.path("questions").get(index);
            H5PScorer scorer = childScorer(question);
            JsonNode params = childParams(content, question);
            ObjectNode out = questions.addObject()
                    .put("library", question.path("library").asText())
                    .put("subContentId", question.path("subContentId").asText(""));
            out.set("params", scorer.sanitizeForPlayer(params));
            out.set("meta", scorer.playerMeta(params));
        }
        return copy;
    }

    @Override
    public ObjectNode playerMeta(JsonNode content) {
        int count = content.path("questions").size();
        int poolSize = content.path("poolSize").asInt(0);
        return objectMapper.createObjectNode().put("questionCount", poolSize > 0 ? Math.min(poolSize, count) : count);
    }

    /**
     * Lépés: {@code {"question": <pozíció a munkamenet sorrendjében>, "answers": <a gyermek válasza>}}, vagy
     * {@code {"question": n, "clear": true}} — a gyermek újrapróbálás után üresen maradt, így 0 pontot ér (mint a
     * hivatalos lejátszóban); csak újrapróbálható gyermeknél.
     */
    @Override
    public ObjectNode checkStep(JsonNode content, ObjectNode sessionState, JsonNode step) {
        List<Integer> order = order(sessionState);
        JsonNode position = step.path("question");
        boolean clear = step.path("clear").asBoolean(false);
        if (!position.isInt() || position.asInt() < 0 || position.asInt() >= order.size()
                || (!clear && !step.path("answers").isObject())) {
            throw new InvalidRequestException("Érvénytelen válasz.");
        }
        int pos = position.asInt();
        JsonNode question = content.path("questions").get(order.get(pos));
        H5PScorer scorer = childScorer(question);
        JsonNode params = childParams(content, question);
        boolean childRetry = scorer.retryEnabled(params);
        ObjectNode results = (ObjectNode) sessionState.path("results");
        if (results.has(String.valueOf(pos)) && !childRetry) {
            throw new InvalidRequestException("Ezt a kérdést már ellenőrizted.");
        }
        if (clear) {
            results.remove(String.valueOf(pos));
            return objectMapper.createObjectNode().put("question", pos).put("cleared", true);
        }
        // A megoldás csak végleges kitöltésnél látszhat: ha a gyermek nem próbálható újra, de a kérdéssor igen,
        // a teljes sor újrakezdésével a felfedett megoldás ingyen 100%-ot adna.
        boolean reveal = !childRetry && !retryEnabled(content);
        ScoreResult result = scorer.score(params, step.path("answers"), reveal);
        ObjectNode stored = results.putObject(String.valueOf(pos))
                .put("score", result.score())
                .put("maxScore", result.maxScore())
                .put("passed", result.passed())
                .put("locked", !childRetry);
        stored.set("answers", result.normalizedAnswers());
        stored.set("feedback", result.feedback());
        ObjectNode response = clientView(content, stored);
        response.put("question", pos);
        return response;
    }

    @Override
    public JsonNode sessionView(JsonNode content, ObjectNode sessionState) {
        ObjectNode view = objectMapper.createObjectNode();
        ArrayNode results = view.putArray("results");
        JsonNode stored = sessionState.path("results");
        for (int pos = 0; pos < order(sessionState).size(); pos++) {
            JsonNode result = stored.get(String.valueOf(pos));
            if (result == null) {
                results.addNull();
            } else {
                results.add(clientView(content, result));
            }
        }
        return view;
    }

    @Override
    public ScoreResult scoreSession(JsonNode content, ObjectNode sessionState) {
        List<Integer> order = order(sessionState);
        JsonNode stored = sessionState.path("results");
        int score = 0;
        int maxScore = 0;
        ObjectNode feedback = objectMapper.createObjectNode();
        ArrayNode perQuestion = feedback.putArray("questions");
        for (int pos = 0; pos < order.size(); pos++) {
            JsonNode question = content.path("questions").get(order.get(pos));
            int childMax = childScorer(question).maxScore(childParams(content, question));
            JsonNode result = stored.get(String.valueOf(pos));
            int childScore = result == null ? 0 : result.path("score").asInt();
            score += childScore;
            maxScore += childMax;
            perQuestion.addObject()
                    .put("question", pos)
                    .put("library", machine(question))
                    .put("score", childScore)
                    .put("maxScore", childMax)
                    .put("answered", result != null);
        }
        int passPercentage = content.path("passPercentage").asInt(50);
        boolean passed = maxScore == 0 || 100.0 * score / maxScore >= passPercentage;
        return new ScoreResult(score, maxScore, passed, feedback, sessionState);
    }

    @Override
    public ScoreResult score(JsonNode content, JsonNode answers, boolean revealSolutions) {
        throw new InvalidRequestException("A kérdéssor kérdésenként, munkamenetben pontoz.");
    }

    @Override
    public void validateContent(JsonNode content) {
        JsonNode questions = content.path("questions");
        if (!questions.isArray() || questions.isEmpty()) {
            throw new InvalidRequestException("A kérdéssorban legalább egy kérdés kell.");
        }
        for (JsonNode question : questions) {
            H5PScorer scorer = children.get(machine(question));
            if (scorer == null || !nativeTypeRegistry.isSupported(machine(question), major(question))) {
                throw new InvalidRequestException("A kérdéssorban nem támogatott feladattípus: "
                        + truncate(question.path("library").asText("")));
            }
            scorer.validateContent(question.path("params"));
        }
        if (content.path("poolSize").asInt(0) < 0) {
            throw new InvalidRequestException("A kérdésbank mérete nem lehet negatív.");
        }
    }

    /** Egy tárolt gyermek-eredmény a kliensnek: a válasz nélkül; csak-a-végén-ellenőrzésnél pont és visszajelzés nélkül. */
    private static ObjectNode clientView(JsonNode content, JsonNode stored) {
        ObjectNode view = stored.deepCopy();
        view.remove("answers");
        if (!content.path("override").path("checkButton").asBoolean(true)) {
            view.remove("score");
            view.remove("maxScore");
            view.remove("passed");
            view.remove("feedback");
            view.put("hidden", true);
        }
        return view;
    }

    /** {@code "H5P.MultiChoice 1.16"} → {@code H5P.MultiChoice}. */
    private static String machine(JsonNode question) {
        String library = question.path("library").asText("");
        int space = library.indexOf(' ');
        return space == -1 ? library : library.substring(0, space);
    }

    /** {@code "H5P.MultiChoice 1.16"} → 1; hiányzó/hibás verziónál -1. */
    private static int major(JsonNode question) {
        String library = question.path("library").asText("");
        int space = library.indexOf(' ');
        int dot = library.indexOf('.', space + 1);
        try {
            return space == -1 ? -1 : Integer.parseInt(dot == -1 ? library.substring(space + 1) : library.substring(space + 1, dot));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String truncate(String s) {
        return s.length() > 80 ? s.substring(0, 80) + "…" : s;
    }

    private H5PScorer childScorer(JsonNode question) {
        H5PScorer scorer = children.get(machine(question));
        if (scorer == null) {
            throw new InvalidRequestException("A kérdéssorban nem támogatott feladattípus: " + machine(question));
        }
        return scorer;
    }

    /** A gyermek paraméterei a kérdéssor {@code override} beállításaival (questionset.js 182–199). */
    private static JsonNode childParams(JsonNode content, JsonNode question) {
        JsonNode params = question.path("params");
        JsonNode override = content.path("override");
        String retry = override.path("retryButton").asText("");
        String solution = override.path("showSolutionButton").asText("");
        if (!(params instanceof ObjectNode) || (retry.isEmpty() && solution.isEmpty())) {
            return params;
        }
        ObjectNode copy = params.deepCopy();
        JsonNode existing = copy.get("behaviour");
        ObjectNode behaviour = existing instanceof ObjectNode b ? b : copy.putObject("behaviour");
        if (!retry.isEmpty()) behaviour.put("enableRetry", "on".equals(retry));
        if (!solution.isEmpty()) behaviour.put("enableSolutionsButton", "on".equals(solution));
        return copy;
    }

    private static List<Integer> order(JsonNode sessionState) {
        List<Integer> order = new ArrayList<>();
        sessionState.path("order").forEach(n -> order.add(n.asInt()));
        return order;
    }
}
