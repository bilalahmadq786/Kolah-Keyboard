package com.kolah.keyboard;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityManager;
import android.view.inputmethod.EditorInfo;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The strip with the cap and the word at the cursor, and below it one of the pages of keys. */
@SuppressLint("ViewConstructor") // Made by the keyboard service, never from a layout.
final class KeyboardView extends LinearLayout {
    interface Listener extends KeyView.Listener, FontList.Listener {}

    /** Capitals: none, for the next letter, or until the key is pressed again. */
    enum Capitals {
        OFF,
        ONCE,
        ON
    }

    private final Typeface typeface = Fonts.forKeys(getContext());
    private final Choice choice;
    private final Listener listener;
    private final int room;
    private final WordView word;
    private final FrameLayout paper;
    private final Map<Keys.Page, View> pages = new EnumMap<>(Keys.Page.class);
    private final List<KeyView> keys = new ArrayList<>();
    private FontList fonts;
    private Capitals capitals = Capitals.OFF;
    private int action = EditorInfo.IME_ACTION_NONE;
    private String written = "";
    private boolean capped, takesCap = true;

    KeyboardView(Context context, Choice choice, Listener listener) {
        super(context);
        this.choice = choice;
        this.listener = listener;
        setOrientation(VERTICAL);
        // An English keyboard is written from left to right, also on a phone in Persian or Arabic.
        setLayoutDirection(LAYOUT_DIRECTION_LTR);
        setBackgroundColor(context.getColor(R.color.ground));
        room = getResources().getDimensionPixelSize(R.dimen.keyboard_room);
        setPadding(room, room, room, room);
        word = new WordView(context);
        addView(strip(), new LayoutParams(LayoutParams.MATCH_PARENT, getResources().getDimensionPixelSize(R.dimen.strip)));
        paper = new FrameLayout(context);
        addView(paper, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        refresh();
        show(Keys.Page.LETTERS);
    }

    /** Since Android 15 a keyboard reaches to the edge of the screen. No key may lie under the bar there. */
    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Insets bars = insets.getInsets(WindowInsets.Type.navigationBars() | WindowInsets.Type.displayCutout());
            setPadding(room + bars.left, room, room + bars.right, room + bars.bottom);
        }
        return insets;
    }

    private View strip() {
        LinearLayout strip = new LinearLayout(getContext());
        strip.addView(view(Keys.cap()), new LayoutParams(size(R.dimen.strip_cap), LayoutParams.MATCH_PARENT));
        LayoutParams middle = new LayoutParams(0, LayoutParams.MATCH_PARENT, 1);
        middle.setMargins(size(R.dimen.font_room), 0, size(R.dimen.font_room), 0);
        word.setOnClickListener(view -> listener.onKey(Keys.fonts()));
        strip.addView(word, middle);
        strip.addView(view(Keys.fonts()), new LayoutParams(size(R.dimen.strip_key), LayoutParams.MATCH_PARENT));
        strip.addView(view(Keys.picture()), new LayoutParams(size(R.dimen.strip_key), LayoutParams.MATCH_PARENT));
        return strip;
    }

    private int size(int dimension) {
        return getResources().getDimensionPixelSize(dimension);
    }

    void show(Keys.Page page) {
        if (!pages.containsKey(page)) {
            View made = page == Keys.Page.FONTS ? buildFonts() : build(page);
            pages.put(page, made);
            paper.addView(made, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        }
        for (Map.Entry<Keys.Page, View> entry : pages.entrySet()) {
            entry.getValue().setVisibility(entry.getKey() == page ? VISIBLE : GONE);
        }
    }

    private View build(Keys.Page page) {
        LinearLayout rows = new LinearLayout(getContext());
        rows.setOrientation(VERTICAL);
        int height = size(R.dimen.key_row);
        for (List<Keys.Key> row : Keys.rows(page)) {
            LinearLayout line = new LinearLayout(getContext());
            for (Keys.Key key : row) {
                line.addView(view(key), new LayoutParams(0, height, key.before + key.width + key.after));
            }
            rows.addView(line, new LayoutParams(LayoutParams.MATCH_PARENT, height));
        }
        return rows;
    }

    /** The fonts take the room of the three rows above the last one. */
    private View buildFonts() {
        ViewGroup page = (ViewGroup) build(Keys.Page.FONTS);
        fonts = new FontList(getContext(), choice, listener);
        ScrollView scroll = new ScrollView(getContext());
        scroll.addView(fonts);
        page.addView(scroll, 0, new LayoutParams(LayoutParams.MATCH_PARENT, 3 * size(R.dimen.key_row)));
        return page;
    }

    private KeyView view(Keys.Key key) {
        KeyView view = new KeyView(getContext(), key, typeface, listener);
        keys.add(view);
        dress(view);
        return view;
    }

    Capitals capitals() {
        return capitals;
    }

    void setCapitals(Capitals state) {
        if (capitals == state) return;
        capitals = state;
        dress();
    }

    /** The key for a new line says what it does in this field: search, send, go on or finish. */
    void setAction(int imeOptions) {
        boolean line = (imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0;
        action = line ? EditorInfo.IME_ACTION_NONE : imeOptions & EditorInfo.IME_MASK_ACTION;
        dress();
    }

    /** Passwords and addresses take no cap. */
    void setTakesCap(boolean takes) {
        takesCap = takes;
        dress();
    }

    /** What stands at the cursor, and whether the letter before the cursor wears a cap. */
    void setWord(String text, boolean hasCap) {
        written = text;
        word.setText(text, takesCap ? choice.family().name : "");
        if (capped == hasCap) return;
        capped = hasCap;
        dress();
    }

    /** After another choice of font, colour or weight. */
    void refresh() {
        word.setFont(choice.font());
        word.setText(written, takesCap ? choice.family().name : "");
        if (fonts != null) fonts.refresh();
        dress();
    }

    private void dress() {
        for (KeyView view : keys) dress(view);
        // Many keys have changed at once. A screen reader has to look at all of them again.
        if (getContext().getSystemService(AccessibilityManager.class).isEnabled()) {
            notifySubtreeAccessibilityStateChanged(paper, paper, AccessibilityEvent.CONTENT_CHANGE_TYPE_SUBTREE);
        }
    }

    private void dress(KeyView view) {
        switch (view.key.kind) {
            case TEXT:
                view.setLabel(written(view.key));
                break;
            case MARK:
                if (!view.key.isCap()) break;
                if (view.key.width == 1) view.setCap(choice.blue());
                else view.setLetters(choice.blue() ? choice.font() : typeface);
                view.setLit(capped);
                view.setAlpha(takesCap ? 1 : 0.4f);
                break;
            case SHIFT:
                view.setIcon(
                        capitals == Capitals.ON ? R.drawable.ic_capitals_on : R.drawable.ic_capitals,
                        capitals == Capitals.ON ? R.string.key_shift_on : R.string.key_shift);
                view.setLit(capitals != Capitals.OFF);
                break;
            case BACK:
                view.setIcon(R.drawable.ic_back, R.string.key_back);
                break;
            case NEXT_KEYBOARD:
                view.setIcon(R.drawable.ic_next, R.string.key_next);
                break;
            case PICTURE:
                view.setIcon(R.drawable.ic_picture, R.string.key_picture);
                view.setAlpha(takesCap ? 1 : 0.4f);
                break;
            case BLACK:
                view.setLabel(getContext().getString(R.string.cap_black));
                view.setLit(!choice.blue());
                break;
            case BLUE:
                view.setLabel(getContext().getString(R.string.cap_blue));
                view.setLit(choice.blue());
                view.setAlpha(Fonts.canColour(getContext()) ? 1 : 0.4f);
                break;
            case BOLD:
                view.setLabel(getContext().getString(R.string.letters_bold));
                view.setLit(choice.bold());
                break;
            case PAGE:
                if (view.key.page == Keys.Page.FONTS) view.setLetters(choice.font());
                break;
            case ENTER:
                dressEnter(view);
                break;
            default:
                break;
        }
    }

    private void dressEnter(KeyView view) {
        switch (action) {
            case EditorInfo.IME_ACTION_SEARCH:
                view.setIcon(R.drawable.ic_search, R.string.key_search);
                break;
            case EditorInfo.IME_ACTION_SEND:
                view.setIcon(R.drawable.ic_send, R.string.key_send);
                break;
            case EditorInfo.IME_ACTION_DONE:
                view.setIcon(R.drawable.ic_done, R.string.key_done);
                break;
            case EditorInfo.IME_ACTION_GO:
            case EditorInfo.IME_ACTION_NEXT:
                view.setIcon(R.drawable.ic_go, R.string.key_go);
                break;
            default:
                view.setIcon(R.drawable.ic_enter, R.string.key_enter);
        }
    }

    /** What a key writes now, with or without a capital. */
    String written(Keys.Key key) {
        // The locale is fixed: in a Turkish one the capital of i would be another letter.
        return capitals == Capitals.OFF || key.output.equals("\u00DF")
                ? key.output
                : key.output.toUpperCase(Locale.ROOT);
    }
}
