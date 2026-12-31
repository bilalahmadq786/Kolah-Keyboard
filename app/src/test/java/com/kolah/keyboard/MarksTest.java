package com.kolah.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** What the cap does with a text, character by character. */
public class MarksTest {
    private static String put(String before, String mark) {
        Marks.Edit edit = Marks.put(before, mark);
        return edit == null ? null : edit.applyTo(before);
    }

    private static String takeOff(String before) {
        Marks.Edit edit = Marks.takeOff(before);
        return edit == null ? null : edit.applyTo(before);
    }

    @Test
    public void putsTheCapOnEveryEnglishLetter() {
        for (char letter = 'A'; letter <= 'z'; letter++) {
            if (letter > 'Z' && letter < 'a') continue;
            assertEquals(letter + "\u034F", put(String.valueOf(letter), Marks.CAP));
            assertEquals("MO" + letter + "\u034F", put("MO" + letter, Marks.CAP));
        }
    }

    /** The letter itself is never touched, so that its dot stays and no caret can appear. */
    @Test
    public void addsOneCharacterAndRemovesNone() {
        Marks.Edit edit = Marks.put("MOJi", Marks.CAP);
        assertEquals(0, edit.remove);
        assertEquals("\u034F", edit.insert);
        assertFalse(edit.applyTo("MOJi").contains("\u0302"));
    }

    @Test
    public void putsNoCapWhereNoneBelongs() {
        assertEquals("nothing to sit on", null, put("", Marks.CAP));
        assertEquals("a space", null, put("MOJi ", Marks.CAP));
        assertEquals("a digit", null, put("7", Marks.CAP));
        assertEquals("a letter with another mark", null, put("\u00E9", Marks.CAP));
        assertEquals("an ordinary circumflex", null, put("\u00EE", Marks.CAP));
        assertEquals("a letter of another script", null, put("\u0645", Marks.CAP));
        assertEquals("a second cap", null, put("i\u034F", Marks.CAP));
    }

    @Test
    public void takesTheCapOff() {
        assertEquals("MOJi", takeOff("MOJi\u034F"));
        assertEquals("M", takeOff("M\u034F"));
        assertEquals("there is none", null, takeOff("MOJi"));
        assertEquals("an ordinary circumflex stays", null, takeOff("\u00EE"));
        assertEquals("nothing", null, takeOff(""));
        assertTrue(Marks.hasCap("MOJi\u034F"));
        assertFalse(Marks.hasCap("MOJi\u034FL"));
    }

    /** The first version of the cap had a circumflex inside, together with its letter or apart. */
    @Test
    public void stillReadsTheFirstVersion() {
        assertEquals("MOJi", takeOff("MOJ\u00EE\u034F"));
        assertEquals("i", takeOff("i\u0302\u034F"));
        assertEquals("M", takeOff("M\u0302\u034F"));
    }

    @Test
    public void putsTheOrdinaryMarksOn() {
        assertEquals("caf\u00E9", put("cafe", "\u0301"));
        assertEquals("a second mark", "\u1EA5", put("\u00E2", "\u0301"));
        assertEquals("the same mark twice", null, put("\u00E9", "\u0301"));
        assertEquals("a letter with a cap", null, put("i\u034F", "\u0301"));
    }

    @Test
    public void countsCaps() {
        assertEquals(1, Marks.caps("MOJi\u034FLM"));
        assertEquals(3, Marks.caps("i\u034FI\u034F j \u00EE\u034F"));
        assertEquals(0, Marks.caps("MOJiLM"));
        assertEquals("the character alone is no cap", 0, Marks.caps("\u034F 7\u034F"));
    }
}
