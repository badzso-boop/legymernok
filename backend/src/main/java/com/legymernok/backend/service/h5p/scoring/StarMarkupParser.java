package com.legymernok.backend.service.h5p.scoring;

import org.springframework.web.util.HtmlUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A {@code H5P.Blanks} és a {@code H5P.DragText} csillagos jelölésének elemzője ({@code *válasz*}).
 * <p>
 * A két típus jelölése hasonló, de nem azonos:
 * <ul>
 *   <li>Blanks ({@code blanks.js handleBlanks/parseSolution}): a hézagból a HTML-tagek kiszedve, az első
 *       {@code :} utáni rész a tipp, a megoldás {@code /} mentén alternatívákra bomlik, trimmelve, entitások
 *       dekódolva;</li>
 *   <li>DragText ({@code parse-text.js lex}): {@code :tipp}, {@code \+helyes visszajelzés},
 *       {@code \-hibás visszajelzés}, a szó a maradék, a végéről a whitespace levágva.</li>
 * </ul>
 * Az üres {@code **} pár nem hézag, szövegként marad (mint a {@code handleBlanks}-ben).
 * Ugyanezek a tesztesetek futnak a frontend {@code starMarkup.ts}-ére is.
 */
public final class StarMarkupParser {

    private StarMarkupParser() {
    }

    /** A szöveg egy darabja: sima szöveg, vagy egy hézag nyers belseje (csillagok nélkül). */
    public record Part(boolean blank, String text) {
    }

    public record BlanksSolution(List<String> solutions, String tip) {
    }

    public record DragTextSolution(String text, String tip, String correctFeedback, String incorrectFeedback) {
    }

    // blanks.js 277: .replaceAll(/<\/?[a-z]*\d?>/ig, '')
    private static final Pattern BLANKS_TAG = Pattern.compile("</?[a-z]*\\d?>", Pattern.CASE_INSENSITIVE);
    // H5P.trim: /^\s+|\s+$/g — a JS \s a nem törő szóközt (U+00A0) és a BOM-ot is tartalmazza
    private static final Pattern JS_TRIM = Pattern.compile("^[\\s\\u00A0\\uFEFF\\u2028\\u2029]+|[\\s\\u00A0\\uFEFF\\u2028\\u2029]+$");
    // parse-text.js lex
    private static final Pattern DT_TIP = Pattern.compile(":([^\\\\*]+)");
    private static final Pattern DT_CORRECT = Pattern.compile("\\\\\\+([^\\\\*:]+)");
    private static final Pattern DT_INCORRECT = Pattern.compile("\\\\-([^\\\\*:]+)");
    private static final Pattern TRAILING_WS = Pattern.compile("[\\s\\u00A0\\uFEFF]+$");
    // Bármilyen tag (attribútumossal együtt) — ld. parseBlanks
    private static final Pattern ANY_TAG = Pattern.compile("<[^>]*>");

    /**
     * Csillagpárok mentén darabol. Egy pár belseje hézag, ha nem üres (Blanksnél a HTML-tagek nélkül);
     * különben a pár szöveg marad, és a keresés utána folytatódik.
     */
    public static List<Part> split(String text, boolean stripTagsForEmptyCheck) {
        List<Part> parts = new ArrayList<>();
        StringBuilder plain = new StringBuilder();
        int pos = 0;
        while (true) {
            int start = text.indexOf('*', pos);
            int end = start == -1 ? -1 : text.indexOf('*', start + 1);
            if (start == -1 || end == -1) {
                plain.append(text, pos, text.length());
                break;
            }
            String inner = text.substring(start + 1, end);
            String check = stripTagsForEmptyCheck ? BLANKS_TAG.matcher(inner).replaceAll("") : inner;
            if (check.isEmpty()) {
                // üres pár: mindkét csillag szöveg marad, a keresés utánuk folytatódik (handleBlanks)
                plain.append(text, pos, end + 1);
                pos = end + 1;
                continue;
            }
            plain.append(text, pos, start);
            if (!plain.isEmpty()) {
                parts.add(new Part(false, plain.toString()));
                plain.setLength(0);
            }
            parts.add(new Part(true, inner));
            pos = end + 1;
        }
        if (!plain.isEmpty()) {
            parts.add(new Part(false, plain.toString()));
        }
        return parts;
    }

    public static List<Part> splitBlanks(String html) {
        return split(html, true);
    }

    public static List<Part> splitDragText(String text) {
        return split(text, false);
    }

    /**
     * blanks.js parseSolution (a tagek kiszedésével együtt). Eltérés a hivatalostól: MINDEN tag kimarad, az
     * attribútumos is (a hivatalos csak az attribútum nélkülieket szedi ki) — különben pl. egy
     * {@code <span style="color:red">} kettőspontja után a megoldás a tippbe, és így a lejátszóhoz kerülne.
     */
    public static BlanksSolution parseBlanks(String raw) {
        String content = ANY_TAG.matcher(BLANKS_TAG.matcher(raw).replaceAll("")).replaceAll("");
        String tip = null;
        String solution = content;
        int tipStart = content.indexOf(':');
        if (tipStart != -1) {
            tip = jsTrim(decodeEntities(content.substring(tipStart + 1)));
            solution = content.substring(0, tipStart);
        }
        List<String> solutions = new ArrayList<>();
        for (String alternative : solution.split("/", -1)) {
            solutions.add(decodeEntities(jsTrim(alternative)));
        }
        return new BlanksSolution(solutions, tip == null || tip.isEmpty() ? null : tip);
    }

    /**
     * parse-text.js lex, a mezők entitásai dekódolva: a H5P a {@code textField}-et htmlspecialchars-szal
     * szűrve tárolja/exportálja, a hivatalos lejátszó pedig HTML-ként szúrja be (tehát dekódolva jelenik meg).
     */
    public static DragTextSolution parseDragText(String raw) {
        String text = raw;
        String tip = null;
        String correct = null;
        String incorrect = null;
        Matcher m = DT_TIP.matcher(raw);
        if (m.find()) {
            text = text.replaceFirst(Pattern.quote(m.group()), "");
            tip = rtrim(m.group(1));
        }
        m = DT_CORRECT.matcher(raw);
        if (m.find()) {
            text = text.replaceFirst(Pattern.quote(m.group()), "");
            correct = rtrim(m.group(1));
        }
        m = DT_INCORRECT.matcher(raw);
        if (m.find()) {
            text = text.replaceFirst(Pattern.quote(m.group()), "");
            incorrect = rtrim(m.group(1));
        }
        return new DragTextSolution(decodeEntities(rtrim(text)), decodeNullable(emptyToNull(tip)),
                decodeNullable(emptyToNull(correct)), decodeNullable(emptyToNull(incorrect)));
    }

    /** HTML-entitások dekódolása (a HTML 4 készleten túl az {@code &apos;}-t is, mint a böngésző). */
    public static String decodeEntities(String s) {
        return HtmlUtils.htmlUnescape(s.replace("&apos;", "'"));
    }

    private static String decodeNullable(String s) {
        return s == null ? null : decodeEntities(s);
    }

    /** H5P.trim. */
    public static String jsTrim(String s) {
        return JS_TRIM.matcher(s).replaceAll("");
    }

    /**
     * {@code H5P.TextUtilities.computeLevenshteinDistance(a, b, true)}: Damerau–Levenshtein (szomszédos csere
     * egy lépés, „optimal string alignment” változat).
     */
    public static int damerauLevenshtein(String a, String b) {
        int n = a.length();
        int m = b.length();
        int[][] d = new int[n + 1][m + 1];
        for (int i = 0; i <= n; i++) d[i][0] = i;
        for (int j = 0; j <= m; j++) d[0][j] = j;
        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                d[i][j] = Math.min(Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + cost);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) {
                    d[i][j] = Math.min(d[i][j], d[i - 2][j - 2] + cost);
                }
            }
        }
        return d[n][m];
    }

    static String lower(String s) {
        return s.toLowerCase(Locale.ROOT);
    }

    private static String rtrim(String s) {
        return TRAILING_WS.matcher(s).replaceAll("");
    }

    private static String emptyToNull(String s) {
        return s == null || s.isEmpty() ? null : s;
    }
}
