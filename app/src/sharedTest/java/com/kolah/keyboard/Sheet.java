package com.kolah.keyboard;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws the test sheet that every system draws, here with the text engine of Android. tests/look.py
 * tells what stands where, and judges it. The rows are those of `python tests/rows.py android`.
 */
final class Sheet {
    private static final int ROW = 120, COLUMN = 400, SIZE = 64, LEFT = 40, BASELINE = 88;
    private static final String[] OF_THE_PHONE = {"sans-serif", "serif", "monospace"};

    private final List<String> names = new ArrayList<>();
    private final List<Typeface> fonts = new ArrayList<>();

    Sheet(Context context) {
        for (String name : OF_THE_PHONE) add(name + "\tRegular\t\tink", Typeface.create(name, Typeface.NORMAL));
        for (Fonts.Family family : Fonts.all(context)) {
            for (boolean blue : new boolean[] {false, true}) {
                for (boolean bold : family.hasBold ? new boolean[] {false, true} : new boolean[] {false}) {
                    String name = family.name + (blue ? " Blue" : ""), style = bold ? "Bold" : "Regular";
                    add(
                            name + "\t" + style + "\t" + family.file(blue, bold) + "\t" + (blue ? "blue" : "ink"),
                            family.load(context, blue, bold));
                }
            }
        }
    }

    private void add(String name, Typeface font) {
        names.add(name);
        fonts.add(font);
    }

    String rows() {
        return String.join("\n", names) + "\n";
    }

    Bitmap draw() {
        Bitmap sheet = Bitmap.createBitmap(2 * COLUMN, names.size() * ROW, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(sheet);
        canvas.drawColor(Color.WHITE);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTextSize(SIZE);
        paint.setColor(Color.BLACK);
        for (int row = 0; row < names.size(); row++) {
            paint.setTypeface(fonts.get(row));
            canvas.drawText("MOJiLM", LEFT, row * ROW + BASELINE, paint);
            canvas.drawText("MOJi\u034FLM", COLUMN + LEFT, row * ROW + BASELINE, paint);
        }
        return sheet;
    }
}
