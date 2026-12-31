package com.kolah.keyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.view.View;

/**
 * One line of text in a Kolah font, as large as its room allows. Above the keys it shows the word at
 * the cursor with its cap, also when the program itself draws it with a font that has no cap.
 */
public final class WordView extends View {
    /** From the top of a cap to the foot of a g, and from there to the line, as parts of the size. */
    private static final float TALL = 1.4f, FOOT = 0.28f;

    private final TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private String text = "", quiet = "";
    private float largest;

    public WordView(Context context) {
        this(context, null);
    }

    public WordView(Context context, AttributeSet attributes) {
        super(context, attributes);
        paint.setTextAlign(Paint.Align.CENTER);
        largest = getResources().getDimension(R.dimen.text_word);
    }

    void setFont(Typeface font) {
        paint.setTypeface(font);
        invalidate();
    }

    void setLargest(float size) {
        largest = size;
        invalidate();
    }

    /** `whenEmpty` stands there in a quiet colour as long as there is no word. */
    void setText(String word, String whenEmpty) {
        if (word.equals(text) && whenEmpty.equals(quiet)) return;
        text = word;
        quiet = whenEmpty;
        setContentDescription(word.isEmpty() ? whenEmpty : word);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        String shown = text.isEmpty() ? quiet : text;
        if (shown.isEmpty()) return;
        float room = getWidth() - getPaddingLeft() - getPaddingRight();
        float high = getHeight() - getPaddingTop() - getPaddingBottom();
        // A hint must not look like something that somebody has typed.
        float size = Math.min(largest, high / TALL) * (text.isEmpty() ? 0.55f : 1);
        paint.setTextSize(size);
        float wide = paint.measureText(shown);
        if (wide > room) paint.setTextSize(size * room / wide);
        paint.setColor(getContext().getColor(text.isEmpty() ? R.color.text_quiet : R.color.ink));
        float middle = getPaddingTop() + (high + paint.getTextSize() * TALL) / 2;
        canvas.drawText(shown, getPaddingLeft() + room / 2, middle - paint.getTextSize() * FOOT, paint);
    }
}
