package com.kolah.keyboard;

/** The word at the cursor. The strip above the keys shows it, and it can be sent as a picture. */
final class Word {
    final String text;
    /** How many characters of it stand on each side of the cursor. */
    final int before, after;

    private Word(String text, int before, int after) {
        this.text = text;
        this.before = before;
        this.after = after;
    }

    /** The word that touches the cursor, or else the last one before it on the same line. */
    static Word at(CharSequence before, CharSequence after) {
        int end = 0;
        while (end < after.length() && !Character.isWhitespace(after.charAt(end))) end++;
        int stop = before.length();
        if (end == 0) {
            while (stop > 0 && before.charAt(stop - 1) == ' ') stop--;
        }
        int start = stop;
        while (start > 0 && !Character.isWhitespace(before.charAt(start - 1))) start--;
        String text = before.subSequence(start, stop).toString() + after.subSequence(0, end);
        return text.isEmpty() ? new Word("", 0, 0) : new Word(text, before.length() - start, end);
    }
}
