package com.kolah.keyboard;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * The Kolah fonts inside the app. Their list is read from fonts/families.json, so that a new font
 * appears in the app and in the keyboard without new code.
 */
final class Fonts {
    /** The letters on the keys. */
    private static final String KEYS = "ttf/KolahSans-Regular.ttf";

    private static final Map<String, Typeface> LOADED = new HashMap<>();
    private static Boolean coloured;
    private static List<Family> families;

    static final class Family {
        final String name;
        /** Some handwriting has only one weight. */
        final boolean hasBold;

        Family(String name, boolean hasBold) {
            this.name = name;
            this.hasBold = hasBold;
        }

        /** The file of one style, as fonts/tools/build.py names it. */
        String file(boolean blue, boolean bold) {
            return name.replace(" ", "") + (blue ? "Blue" : "") + (bold && hasBold ? "-Bold" : "-Regular") + ".ttf";
        }

        Typeface load(Context context, boolean blue, boolean bold) {
            return Fonts.load(context, "ttf/" + file(blue, bold));
        }
    }

    private Fonts() {}

    static synchronized List<Family> all(Context context) {
        if (families == null) {
            try {
                families = Collections.unmodifiableList(parse(text(context, "families.json")));
            } catch (IOException | JSONException error) {
                // The build puts the list into the app, and a test reads it.
                throw new IllegalStateException(error);
            }
        }
        return families;
    }

    private static List<Family> parse(String json) throws JSONException {
        List<Family> found = new ArrayList<>();
        JSONArray list = new JSONObject(json).getJSONArray("families");
        for (int i = 0; i < list.length(); i++) {
            JSONObject one = list.getJSONObject(i);
            found.add(new Family(one.getString("name"), one.getJSONObject("styles").has("Bold")));
        }
        return found;
    }

    static String text(Context context, String asset) throws IOException {
        try (InputStream in = context.getAssets().open(asset);
                Scanner all = new Scanner(in, "UTF-8").useDelimiter("\\A")) {
            return all.hasNext() ? all.next() : "";
        }
    }

    static Typeface forKeys(Context context) {
        return load(context, KEYS);
    }

    /**
     * Whether this phone draws letters with colours of their own. Android 8 does not: there the cap has
     * the colour of the text in every font. The phone itself is asked, because no list of versions is
     * as sure as a drawing.
     */
    static synchronized boolean canColour(Context context) {
        if (coloured == null) {
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setTypeface(load(context, "ttf/KolahSansBlue-Bold.ttf"));
            paint.setTextSize(48);
            Bitmap small = Bitmap.createBitmap(48, 64, Bitmap.Config.ARGB_8888);
            new Canvas(small).drawText("i" + Marks.CAP, 16, 60, paint);
            coloured = false;
            for (int at = 0; at < 48 * 64 && !coloured; at++) {
                int point = small.getPixel(at % 48, at / 48);
                coloured = Color.blue(point) > Color.red(point) + 60;
            }
        }
        return coloured;
    }

    private static synchronized Typeface load(Context context, String asset) {
        Typeface font = LOADED.get(asset);
        if (font == null) {
            font = Typeface.createFromAsset(context.getAssets(), asset);
            LOADED.put(asset, font);
        }
        return font;
    }
}
