package com.kolah.keyboard;

import java.text.Normalizer;

/**
 * What a mark does with the text before the cursor. Nothing of Android is used here, so it can be
 * tested on any computer. docs/encoding.md tells why the cap is written in this way.
 */
final class Marks {
    /**
     * The graduation cap: U+034F, an invisible character of Unicode that belongs to the letter before
     * it. The Kolah fonts draw the letter and this character as the letter with its cap. Every other
     * font draws the plain letter: never a caret, and never an empty box.
     */
    static final String CAP = "\u034F";

    /** An ordinary circumflex. The first version of the cap had it between letter and U+034F. */
    static final String CIRCUMFLEX = "\u0302";

    private static final String FIRST_VERSION = CIRCUMFLEX + CAP;

    /** The last `remove` characters before the cursor give way to `insert`. */
    static final class Edit {
        final int remove;
        final String insert;

        Edit(int remove, String insert) {
            this.remove = remove;
            this.insert = insert;
        }

        /** The text as it is afterwards. */
        String applyTo(CharSequence before) {
            return before.subSequence(0, before.length() - remove) + insert;
        }
    }

    private Marks() {}

    /** Puts a mark on the letter before the cursor, or answers null when there is none for it. */
    static Edit put(CharSequence before, String mark) {
        int start = lastLetter(before);
        if (start < 0) return null;
        String now = apart(before.subSequence(start, before.length()));
        if (now.contains(CAP) || now.contains(mark)) return null;
        if (mark.equals(CAP)) {
            // The fonts have the cap for the letters of English, and not for letters with other marks.
            boolean plain = now.length() == 1 && isEnglish(now.charAt(0));
            return plain ? new Edit(0, CAP) : null;
        }
        return new Edit(before.length() - start, together(now + mark));
    }

    /** Takes the cap off and leaves the letter, or answers null when there is no cap. */
    static Edit takeOff(CharSequence before) {
        int start = lastLetter(before);
        if (start < 0) return null;
        String now = apart(before.subSequence(start, before.length()));
        if (!now.endsWith(CAP)) return null;
        int cap = now.endsWith(FIRST_VERSION) ? FIRST_VERSION.length() : CAP.length();
        return new Edit(before.length() - start, together(now.substring(0, now.length() - cap)));
    }

    static boolean hasCap(CharSequence before) {
        return takeOff(before) != null;
    }

    /** How many letters of a text wear a cap. */
    static int caps(CharSequence text) {
        int count = 0;
        for (int at = 1; at < text.length(); at++) {
            if (text.charAt(at) == CAP.charAt(0) && isEnglish(apart(text.subSequence(lastLetterAt(text, at), at)).charAt(0))) count++;
        }
        return count;
    }

    private static int lastLetterAt(CharSequence text, int end) {
        int start = lastLetter(text.subSequence(0, end));
        return start < 0 ? end - 1 : start;
    }

    /** Where the last letter begins, together with the marks on it, or -1 without a letter. */
    private static int lastLetter(CharSequence text) {
        int at = text.length() - 1;
        while (at >= 0 && isMark(text.charAt(at))) at--;
        return at >= 0 && Character.isLetter(text.charAt(at)) ? at : -1;
    }

    private static boolean isMark(char character) {
        int type = Character.getType(character);
        return type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK;
    }

    private static boolean isEnglish(char letter) {
        return (letter >= 'A' && letter <= 'Z') || (letter >= 'a' && letter <= 'z');
    }

    private static String apart(CharSequence text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD);
    }

    /** One character where Unicode has one: most fonts draw it better than a letter and a mark. */
    private static String together(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFC);
    }
}
