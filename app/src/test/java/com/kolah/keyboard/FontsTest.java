package com.kolah.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** The letters as Android measures and draws them. What the drawings show is judged by tests/look.py. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = {26, 36})
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FontsTest {
    private static final String PLAIN = "MOJiLM", NAME = "MOJi\u034FLM";

    private final Context context = RuntimeEnvironment.getApplication();

    private static Paint paint(Typeface font) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(font);
        paint.setTextSize(200);
        return paint;
    }

    @Test
    public void theCapTakesNoRoomInAnyFont() {
        assertTrue(Fonts.all(context).size() >= 11);
        for (Fonts.Family family : Fonts.all(context)) {
            for (int look = 0; look < 4; look++) {
                Paint paint = paint(family.load(context, look % 2 == 1, look > 1));
                assertEquals(family.name, paint.measureText(PLAIN), paint.measureText(NAME), 0.5f);
            }
        }
    }

    /** Nothing cuts the cap off: every line of text is high enough for it. */
    @Test
    public void everyLineHasRoomForTheCap() {
        android.graphics.Rect box = new android.graphics.Rect();
        for (Fonts.Family family : Fonts.all(context)) {
            Paint paint = paint(family.load(context, false, true));
            paint.getTextBounds(NAME, 0, NAME.length(), box);
            assertTrue(family.name, box.top >= paint.getFontMetrics().ascent - 1);
        }
    }

    /** One step of the cursor passes the letter together with its cap. Older versions hide this. */
    @Test
    @Config(sdk = 36)
    public void theCursorPassesLetterAndCapInOneStep() {
        for (Typeface font : new Typeface[] {Typeface.DEFAULT, Fonts.forKeys(context)}) {
            assertEquals(5, paint(font).getTextRunCursor(NAME.toCharArray(), 0, NAME.length(), false, 3, 0));
        }
    }

    /** The colour of the cap is read from a drawing, so the drawing must hold the right place. */
    @Test
    public void seesThatThisPhoneCanColour() {
        assertTrue(Fonts.canColour(context));
    }

    @Test
    public void drawsTheSheet() throws Exception {
        Sheet sheet = new Sheet(context);
        Pictures.save("sheet", sheet.draw());
        File rows = new File(System.getProperty("kolah.pictures"), "rows.txt");
        Files.write(rows.toPath(), sheet.rows().getBytes(StandardCharsets.UTF_8));
    }
}
