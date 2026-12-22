package com.legymernok.backend.service.h5p.scoring;

import com.legymernok.backend.service.h5p.scoring.StarMarkupParser.BlanksSolution;
import com.legymernok.backend.service.h5p.scoring.StarMarkupParser.DragTextSolution;
import com.legymernok.backend.service.h5p.scoring.StarMarkupParser.Part;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * blanks.js handleBlanks/parseSolution és parse-text.js parseText/lex. Ugyanezek az esetek futnak a frontend
 * {@code starMarkup.test.ts}-ében is.
 */
class StarMarkupParserTest {

    @Test
    void split_separatesTextAndBlanks() {
        assertThat(StarMarkupParser.splitBlanks("<p>The *sky* is *blue*.</p>")).containsExactly(
                new Part(false, "<p>The "), new Part(true, "sky"), new Part(false, " is "),
                new Part(true, "blue"), new Part(false, ".</p>"));
    }

    @Test
    void split_emptyPairStaysText_andScanContinuesAfterIt() {
        // handleBlanks: üres hézagnál a keresés a második csillag UTÁN folytatódik
        assertThat(StarMarkupParser.splitBlanks("a ** *x*")).containsExactly(
                new Part(false, "a ** "), new Part(true, "x"));
        assertThat(StarMarkupParser.splitBlanks("a *<b></b>* b")).containsExactly(new Part(false, "a *<b></b>* b"));
    }

    @Test
    void split_unpairedStarIsText() {
        assertThat(StarMarkupParser.splitDragText("2 * 3 = *6*. And *")).containsExactly(
                new Part(false, "2 "), new Part(true, " 3 = "), new Part(false, "6"), new Part(true, ". And "));
        assertThat(StarMarkupParser.splitDragText("only *one")).containsExactly(new Part(false, "only *one"));
    }

    @Test
    void parseBlanks_alternativesTipTagsAndEntities() {
        assertThat(StarMarkupParser.parseBlanks("dog / hound :an animal"))
                .isEqualTo(new BlanksSolution(List.of("dog", "hound"), "an animal"));
        assertThat(StarMarkupParser.parseBlanks("<strong>Tom</strong> &amp; Jerry"))
                .isEqualTo(new BlanksSolution(List.of("Tom & Jerry"), null));
        assertThat(StarMarkupParser.parseBlanks("x:")).isEqualTo(new BlanksSolution(List.of("x"), null));
    }

    @Test
    void parseDragText_tipAndFeedbacks() {
        assertThat(StarMarkupParser.parseDragText("word:hint\\+Yes!\\-No...")).isEqualTo(
                new DragTextSolution("word", "hint", "Yes!", "No..."));
        assertThat(StarMarkupParser.parseDragText("word ")).isEqualTo(new DragTextSolution("word", null, null, null));
        assertThat(StarMarkupParser.parseDragText("two words\\-wrong")).isEqualTo(
                new DragTextSolution("two words", null, null, "wrong"));
    }

    @Test
    void parseBlanks_attributeTagsAreStripped_soNoSolutionLeaksIntoTip() {
        assertThat(StarMarkupParser.parseBlanks("<span style=\"color:red\">Paris</span>"))
                .isEqualTo(new BlanksSolution(List.of("Paris"), null));
    }

    @Test
    void parseDragText_decodesEntities_likeTheOfficialHtmlInsertion() {
        assertThat(StarMarkupParser.parseDragText("don&#039;t:it&apos;s\\+a &amp; b")).isEqualTo(
                new DragTextSolution("don't", "it's", "a & b", null));
    }

    @Test
    void jsTrim_removesNbspToo() {
        assertThat(StarMarkupParser.jsTrim("\u00A0 x \t")).isEqualTo("x");
    }

    @Test
    void damerauLevenshtein_countsTranspositionAsOne() {
        assertThat(StarMarkupParser.damerauLevenshtein("abcd", "abdc")).isEqualTo(1);
        assertThat(StarMarkupParser.damerauLevenshtein("kitten", "sitting")).isEqualTo(3);
        assertThat(StarMarkupParser.damerauLevenshtein("", "abc")).isEqualTo(3);
    }
}
