package com.kolah.keyboard;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** All fonts side by side, each with the word MOJiLM in its own letters. A touch chooses one. */
@SuppressLint("ViewConstructor") // Made by the keyboard and by the app, never from a layout.
final class FontList extends LinearLayout {
    interface Listener {
        void onFont(Fonts.Family family);
    }

    private final Choice choice;
    private final Listener listener;
    private final List<Card> cards = new ArrayList<>();

    FontList(Context context, Choice choice, Listener listener) {
        super(context);
        this.choice = choice;
        this.listener = listener;
        setOrientation(VERTICAL);
        int columns = getResources().getInteger(R.integer.font_columns);
        int gap = getResources().getDimensionPixelSize(R.dimen.font_gap);
        int height = getResources().getDimensionPixelSize(R.dimen.font_card);
        List<Fonts.Family> families = Fonts.all(context);
        LinearLayout row = null;
        for (int i = 0; i < families.size() || i % columns != 0; i++) {
            if (i % columns == 0) {
                row = new LinearLayout(context);
                row.setWeightSum(columns);
                addView(row, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height));
            }
            LayoutParams place = new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
            place.setMargins(gap, gap, gap, gap);
            if (i >= families.size()) {
                // An empty place keeps the last card as wide as the others.
                row.addView(new View(context), place);
                continue;
            }
            Card card = new Card(context, families.get(i));
            row.addView(card, place);
            cards.add(card);
        }
        refresh();
    }

    /** After another choice of font, colour or weight. */
    void refresh() {
        for (Card card : cards) card.refresh();
    }

    private final class Card extends LinearLayout {
        private final Fonts.Family family;
        private final WordView word;

        Card(Context context, Fonts.Family family) {
            super(context);
            this.family = family;
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER);
            word = new WordView(context);
            word.setText(context.getString(R.string.sample), "");
            word.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            addView(word, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
            TextView name = new TextView(context);
            name.setText(family.name);
            name.setGravity(Gravity.CENTER);
            name.setTextColor(context.getColor(R.color.text_quiet));
            name.setTextSize(TypedValue.COMPLEX_UNIT_PX, getResources().getDimension(R.dimen.text_font_name));
            name.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            addView(name, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            int room = getResources().getDimensionPixelSize(R.dimen.font_room);
            setPadding(room, room, room, room);
            setContentDescription(family.name);
            setOnClickListener(card -> listener.onFont(family));
        }

        void refresh() {
            boolean chosen = choice.family().name.equals(family.name);
            word.setFont(family.load(getContext(), choice.blue(), choice.bold()));
            GradientDrawable ground = new GradientDrawable();
            ground.setCornerRadius(getResources().getDimension(R.dimen.key_round));
            ground.setColor(getContext().getColor(chosen ? R.color.cap_key : R.color.key));
            ground.setStroke(
                    getResources().getDimensionPixelSize(R.dimen.font_edge),
                    getContext().getColor(chosen ? R.color.action : R.color.key_lip));
            setBackground(ground);
            setSelected(chosen);
        }
    }
}
