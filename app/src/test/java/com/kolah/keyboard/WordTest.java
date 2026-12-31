package com.kolah.keyboard;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class WordTest {
    private static void check(String before, String after, String text, int left, int right) {
        Word word = Word.at(before, after);
        assertEquals(text, word.text);
        assertEquals(left, word.before);
        assertEquals(right, word.after);
    }

    @Test
    public void findsTheWordAtTheCursor() {
        check("Welcome to MOJi\u034FLM", "", "MOJi\u034FLM", 7, 0);
        check("Welcome to MO", "Ji\u034FLM today", "MOJi\u034FLM", 2, 5);
        check("Welcome to ", "MOJi\u034FLM", "MOJi\u034FLM", 0, 7);
    }

    @Test
    public void takesTheLastWordAfterASpace() {
        check("MOJi\u034FLM  ", "", "MOJi\u034FLM", 9, 0);
        check("MOJi\u034FLM ", " today", "MOJi\u034FLM", 8, 0);
    }

    @Test
    public void staysOnTheLine() {
        check("MOJi\u034FLM\n", "", "", 0, 0);
        check("", "", "", 0, 0);
        check("   ", "", "", 0, 0);
    }
}
