package com.kolah.keyboard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Which keys stand where, as plain data. Every row is ten units wide. */
final class Keys {
    enum Page {
        LETTERS,
        SIGNS,
        MORE_SIGNS,
        MARKS,
        FONTS
    }

    enum Kind {
        TEXT,
        MARK,
        SPACE,
        SHIFT,
        BACK,
        ENTER,
        NEXT_KEYBOARD,
        PAGE,
        BLACK,
        BLUE,
        BOLD,
        PICTURE
    }

    static final class Key {
        final Kind kind;
        /** What stands on the key. Null where an icon does, or its name. */
        final String label;
        /** What it writes: text, or a mark for the letter before the cursor. */
        final String output;
        /** The words that a screen reader says, or 0 where it can read the label. */
        final int name;
        final Page page;
        float width = 1;
        /** Room beside the key that belongs to it, so that no touch falls between two keys. */
        float before, after;

        private Key(Kind kind, String label, String output, int name, Page page) {
            this.kind = kind;
            this.label = label;
            this.output = output;
            this.name = name;
            this.page = page;
        }

        private Key wide(float units) {
            width = units;
            return this;
        }

        boolean isCap() {
            return kind == Kind.MARK && Marks.CAP.equals(output);
        }
    }

    /** Marks are shown on a dotted circle, as on every keyboard that has them. */
    private static final String CIRCLE = "\u25CC";

    private Keys() {}

    static List<List<Key>> rows(Page page) {
        List<List<Key>> rows = new ArrayList<>();
        switch (page) {
            case LETTERS: {
                rows.add(texts("qwertyuiop"));
                List<Key> middle = texts("asdfghjkl");
                middle.get(0).before = 0.5f;
                middle.get(middle.size() - 1).after = 0.5f;
                rows.add(middle);
                rows.add(between(key(Kind.SHIFT, R.string.key_shift), "zxcvbnm"));
                break;
            }
            case SIGNS:
                rows.add(texts("1234567890"));
                rows.add(texts("@#$_&-+()/"));
                rows.add(between(to(Page.MORE_SIGNS, "=\\<", R.string.key_more_signs), "*\"':;!?"));
                break;
            case MORE_SIGNS:
                rows.add(texts("~`|\u2022\u221A\u00F7\u00D7\u00B0^\u20AC"));
                rows.add(texts("\u00A3\u00A5\u00A2={}[]<>"));
                rows.add(between(to(Page.SIGNS, "?123", R.string.key_signs), "%\\\u00A9\u00AE\u2122\u00AB\u00BB"));
                break;
            case MARKS: {
                List<Key> first = new ArrayList<>();
                first.add(mark(Marks.CAP, R.string.mark_cap).wide(3));
                first.add(mark("\u0301", R.string.mark_acute).wide(1.4f));
                first.add(mark("\u0300", R.string.mark_grave).wide(1.4f));
                first.add(mark(Marks.CIRCUMFLEX, R.string.mark_circumflex).wide(1.4f));
                first.add(mark("\u0303", R.string.mark_tilde).wide(1.4f));
                first.add(mark("\u0308", R.string.mark_two_dots).wide(1.4f));
                rows.add(first);
                List<Key> second =
                        Arrays.asList(
                                mark("\u0304", R.string.mark_line),
                                mark("\u0306", R.string.mark_bow),
                                mark("\u030A", R.string.mark_ring),
                                mark("\u0307", R.string.mark_dot_above),
                                mark("\u0323", R.string.mark_dot_below));
                for (Key key : second) key.wide(2);
                rows.add(second);
                List<Key> third = texts("\u00E7\u00F1\u00DF\u00E6\u0153\u00F8\u00E5");
                for (Key key : third) key.wide(8.5f / 7);
                third.add(key(Kind.BACK, R.string.key_back).wide(1.5f));
                rows.add(third);
                break;
            }
            case FONTS:
                // The fonts themselves stand above this row. See FontList.
                rows.add(
                        Arrays.asList(
                                to(Page.LETTERS, "ABC", R.string.key_letters).wide(1.7f),
                                key(Kind.BLACK, R.string.cap_black).wide(2.2f),
                                key(Kind.BLUE, R.string.cap_blue).wide(2.2f),
                                key(Kind.BOLD, R.string.letters_bold).wide(2.2f),
                                key(Kind.PICTURE, R.string.key_picture).wide(1.7f)));
                return rows;
        }
        rows.add(lastRow(page));
        return rows;
    }

    /** The row under the thumb is the same on every page: only the first two keys change. */
    private static List<Key> lastRow(Page page) {
        List<Key> row = new ArrayList<>();
        row.add(
                (page == Page.LETTERS
                                ? to(Page.SIGNS, "?123", R.string.key_signs)
                                : to(Page.LETTERS, "ABC", R.string.key_letters))
                        .wide(1.4f));
        row.add(
                (page == Page.MARKS
                                ? to(Page.SIGNS, "?123", R.string.key_signs)
                                : to(Page.MARKS, CIRCLE + Marks.CAP, R.string.key_marks))
                        .wide(1.3f));
        row.add(key(Kind.NEXT_KEYBOARD, R.string.key_next));
        row.add(text(",").wide(0.8f));
        row.add(new Key(Kind.SPACE, null, " ", R.string.key_space, null).wide(3.3f));
        row.add(text(".").wide(0.8f));
        row.add(key(Kind.ENTER, R.string.key_enter).wide(1.4f));
        return row;
    }

    /** The strip above the keys: the cap, then the word at the cursor, then the fonts and the picture. */
    static Key cap() {
        return mark(Marks.CAP, R.string.mark_cap);
    }

    static Key fonts() {
        return to(Page.FONTS, "Aa", R.string.key_fonts);
    }

    static Key picture() {
        return key(Kind.PICTURE, R.string.key_picture);
    }

    private static List<Key> between(Key first, String texts) {
        List<Key> row = new ArrayList<>();
        row.add(first.wide(1.5f));
        row.addAll(texts(texts));
        row.add(key(Kind.BACK, R.string.key_back).wide(1.5f));
        return row;
    }

    private static List<Key> texts(String characters) {
        List<Key> row = new ArrayList<>();
        for (char character : characters.toCharArray()) row.add(text(String.valueOf(character)));
        return row;
    }

    private static Key text(String text) {
        return new Key(Kind.TEXT, text, text, 0, null);
    }

    private static Key mark(String mark, int name) {
        return new Key(Kind.MARK, CIRCLE + mark, mark, name, null);
    }

    private static Key to(Page page, String label, int name) {
        return new Key(Kind.PAGE, label, null, name, page);
    }

    private static Key key(Kind kind, int name) {
        return new Key(kind, null, null, name, null);
    }
}
