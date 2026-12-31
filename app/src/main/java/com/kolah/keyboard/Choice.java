package com.kolah.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import java.util.List;

/**
 * The font, the colour of the cap and the weight that somebody has chosen for the preview above the
 * keys and for pictures. The app and the keyboard share it. It never changes the text itself: that is
 * the same in every font.
 */
final class Choice {
    private static final String FAMILY = "family", BLUE = "blue", BOLD = "bold", HINTS = "hints";
    private static final int ENOUGH_HINTS = 3;

    private final Context context;
    private final SharedPreferences saved;
    /** Android itself does not hold on to it. */
    private SharedPreferences.OnSharedPreferenceChangeListener watcher;

    Choice(Context context) {
        this.context = context;
        saved = context.getSharedPreferences("choice", Context.MODE_PRIVATE);
    }

    Fonts.Family family() {
        List<Fonts.Family> all = Fonts.all(context);
        String name = saved.getString(FAMILY, "");
        for (Fonts.Family family : all) if (family.name.equals(name)) return family;
        return all.get(0);
    }

    boolean blue() {
        return saved.getBoolean(BLUE, false) && Fonts.canColour(context);
    }

    boolean bold() {
        return saved.getBoolean(BOLD, true);
    }

    void setFamily(Fonts.Family family) {
        saved.edit().putString(FAMILY, family.name).apply();
    }

    void setBlue(boolean blue) {
        saved.edit().putBoolean(BLUE, blue).apply();
    }

    void setBold(boolean bold) {
        saved.edit().putBoolean(BOLD, bold).apply();
    }

    Typeface font() {
        return family().load(context, blue(), bold());
    }

    /** The same letters with the cap in one colour, for the edge around a picture. */
    Typeface shape() {
        return family().load(context, false, bold());
    }

    /** Tells about every change, also of the keyboard while the app is open. Null ends it. */
    void watch(Runnable changed) {
        if (watcher != null) saved.unregisterOnSharedPreferenceChangeListener(watcher);
        watcher = changed == null ? null : (all, one) -> changed.run();
        if (watcher != null) saved.registerOnSharedPreferenceChangeListener(watcher);
    }

    /** True the first few times: nobody should have to read the same hint for ever. */
    boolean stillNeedsHint() {
        int seen = saved.getInt(HINTS, 0);
        if (seen >= ENOUGH_HINTS) return false;
        saved.edit().putInt(HINTS, seen + 1).apply();
        return true;
    }
}
