package com.kolah.keyboard;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Build;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextDirectionHeuristics;
import android.text.TextPaint;
import java.io.ByteArrayOutputStream;

/**
 * Draws words with their cap as a picture, for programs whose own font has no cap. This is an extra:
 * what the keyboard types is always text.
 */
final class Picture {
    /** WhatsApp takes a sticker of exactly this size that weighs no more than this. */
    static final int STICKER = 512, STICKER_BYTES = 100 * 1024;

    private static final int STICKER_MARGIN = 14, CARD = 1200, CARD_MARGIN = 72;
    private static final int SMALLEST = 20, LARGEST_ON_STICKER = 300, LARGEST_ON_CARD = 220;
    /** The white edge around the letters of a sticker, as a part of their size. */
    private static final float EDGE = 0.14f;

    private Picture() {}

    /** Without a ground, but with a white edge around the letters, so that it is readable everywhere. */
    static Bitmap sticker(String text, Typeface font, Typeface shape) {
        TextPaint paint = paint(font);
        StaticLayout words = fit(text, paint, STICKER - 2 * STICKER_MARGIN, LARGEST_ON_STICKER, EDGE);
        Bitmap picture = Bitmap.createBitmap(STICKER, STICKER, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(picture);
        canvas.translate((STICKER - words.getWidth()) / 2f, (STICKER - words.getHeight()) / 2f);
        paint.setTypeface(shape);
        paint.setColor(Color.WHITE);
        paint.setStyle(Paint.Style.FILL_AND_STROKE);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(paint.getTextSize() * EDGE);
        words.draw(canvas);
        paint.setTypeface(font);
        paint.setColor(Color.BLACK);
        paint.setStyle(Paint.Style.FILL);
        words.draw(canvas);
        return picture;
    }

    /** On white, for programs that take photographs. */
    static Bitmap card(String text, Typeface font) {
        StaticLayout words = fit(text, paint(font), CARD, LARGEST_ON_CARD, 0);
        float widest = 0;
        for (int line = 0; line < words.getLineCount(); line++) widest = Math.max(widest, words.getLineWidth(line));
        int width = (int) Math.ceil(widest) + 2 * CARD_MARGIN, height = words.getHeight() + 2 * CARD_MARGIN;
        Bitmap picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(picture);
        canvas.drawColor(Color.WHITE);
        canvas.translate((width - words.getWidth()) / 2f, CARD_MARGIN);
        words.draw(canvas);
        return picture;
    }

    private static TextPaint paint(Typeface font) {
        TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        paint.setTypeface(font);
        paint.setColor(Color.BLACK);
        return paint;
    }

    /** The largest letters with which the words fit into a square, without breaking a word. */
    private static StaticLayout fit(String text, TextPaint paint, int room, int largest, float edge) {
        int fits = SMALLEST, tooLarge = largest + 1;
        while (tooLarge - fits > 1) {
            int size = (fits + tooLarge) / 2;
            paint.setTextSize(size);
            float inside = room - size * edge;
            boolean good = widestWord(text, paint) <= inside && lay(text, paint, inside).getHeight() <= inside;
            if (good) fits = size;
            else tooLarge = size;
        }
        paint.setTextSize(fits);
        return lay(text, paint, room - fits * edge);
    }

    private static float widestWord(String text, TextPaint paint) {
        float widest = 0;
        for (String word : text.split("\\s+")) widest = Math.max(widest, paint.measureText(word));
        return widest;
    }

    private static StaticLayout lay(String text, TextPaint paint, float width) {
        return StaticLayout.Builder.obtain(text, 0, text.length(), paint, (int) width)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR)
                .setIncludePad(true)
                .build();
    }

    static byte[] png(Bitmap picture) {
        return pack(picture, Bitmap.CompressFormat.PNG, 100);
    }

    static byte[] jpeg(Bitmap picture) {
        return pack(picture, Bitmap.CompressFormat.JPEG, 94);
    }

    /** As good as possible within the weight that a sticker may have. */
    static byte[] webp(Bitmap picture) {
        byte[] data = new byte[0];
        for (int quality : new int[] {100, 90, 75, 50}) {
            data = pack(picture, webpFormat(quality == 100), quality);
            if (data.length <= STICKER_BYTES) break;
        }
        return data;
    }

    @SuppressWarnings("deprecation") // Before Android 11 there is only this one.
    private static Bitmap.CompressFormat webpFormat(boolean exact) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return Bitmap.CompressFormat.WEBP;
        return exact ? Bitmap.CompressFormat.WEBP_LOSSLESS : Bitmap.CompressFormat.WEBP_LOSSY;
    }

    private static byte[] pack(Bitmap picture, Bitmap.CompressFormat format, int quality) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        picture.compress(format, quality, out);
        return out.toByteArray();
    }
}
