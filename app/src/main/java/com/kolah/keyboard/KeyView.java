package com.kolah.keyboard;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

/** One key. It answers when the finger comes down, so that quick typing keeps its order. */
@SuppressLint("ViewConstructor") // Keys are made from Keys.java and never from a layout.
final class KeyView extends View {
    interface Listener {
        void onKey(Keys.Key key);
    }

    private static final int FIRST_REPEAT = 400, NEXT_REPEAT = 55;

    final Keys.Key key;
    private final Listener listener;
    private final Paint ground = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint letters = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF face = new RectF();
    private final float gap, round, lip;
    private final int faceColour, pressedColour, lipColour, inkColour;
    private String label;
    private Drawable icon;
    private boolean lit;

    private final Runnable repeat =
            new Runnable() {
                @Override
                public void run() {
                    press();
                    postDelayed(this, NEXT_REPEAT);
                }
            };

    KeyView(Context context, Keys.Key key, Typeface typeface, Listener listener) {
        super(context);
        this.key = key;
        this.listener = listener;
        gap = getResources().getDimension(R.dimen.key_gap);
        round = getResources().getDimension(R.dimen.key_round);
        lip = getResources().getDimension(R.dimen.key_lip);
        boolean action = key.kind == Keys.Kind.ENTER;
        boolean writes = key.kind == Keys.Kind.TEXT || key.kind == Keys.Kind.SPACE || key.kind == Keys.Kind.MARK;
        faceColour =
                context.getColor(
                        action ? R.color.action : key.isCap() ? R.color.cap_key : writes ? R.color.key : R.color.key_quiet);
        pressedColour = context.getColor(action ? R.color.action_pressed : R.color.key_pressed);
        lipColour = context.getColor(R.color.key_lip);
        inkColour = context.getColor(action ? R.color.on_action : R.color.ink);
        letters.setTypeface(typeface);
        letters.setColor(inkColour);
        letters.setTextAlign(Paint.Align.CENTER);
        letters.setTextSize(getResources().getDimension(sizeOf(key)));
        label = key.label;
        setClickable(true);
        setContentDescription(key.name == 0 ? key.label : context.getString(key.name));
    }

    private static int sizeOf(Keys.Key key) {
        if (key.isCap() || key.page == Keys.Page.MARKS) return R.dimen.text_cap;
        switch (key.kind) {
            case MARK:
                return R.dimen.text_mark;
            case PAGE:
            case BLACK:
            case BLUE:
            case BOLD:
                return R.dimen.text_small;
            default:
                return R.dimen.text_key;
        }
    }

    void setLabel(String text) {
        if (text.equals(label)) return;
        label = text;
        if (key.name == 0) setContentDescription(text);
        invalidate();
    }

    void setLetters(Typeface typeface) {
        letters.setTypeface(typeface);
        invalidate();
    }

    void setIcon(int drawable, int description) {
        Drawable chosen = getContext().getDrawable(drawable).mutate();
        chosen.setTint(inkColour);
        show(chosen);
        setContentDescription(getContext().getString(description));
    }

    /** The cap in blue keeps its own colours, and in black it takes the colour of the letters. */
    void setCap(boolean blue) {
        Drawable chosen = getContext().getDrawable(blue ? R.drawable.ic_cap_blue : R.drawable.ic_cap).mutate();
        if (!blue) chosen.setTint(inkColour);
        show(chosen);
    }

    private void show(Drawable chosen) {
        icon = chosen;
        invalidate();
    }

    /** For the key that is on, such as the one for capitals. */
    void setLit(boolean on) {
        if (lit == on) return;
        lit = on;
        setSelected(on);
        invalidate();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        float unit = width / (key.before + key.width + key.after);
        face.set(key.before * unit + gap, gap, width - key.after * unit - gap, height - gap - lip);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        ground.setColor(lipColour);
        canvas.drawRoundRect(face.left, face.top + lip, face.right, face.bottom + lip, round, round, ground);
        ground.setColor(isPressed() || lit ? pressedColour : faceColour);
        canvas.drawRoundRect(face, round, round, ground);
        if (icon != null) {
            int width = icon.getIntrinsicWidth() / 2, height = icon.getIntrinsicHeight() / 2;
            int x = Math.round(face.centerX()), y = Math.round(face.centerY());
            icon.setBounds(x - width, y - height, x + width, y + height);
            icon.draw(canvas);
        } else if (label != null) {
            // The middle of the capitals stands in the middle of the key, or that of the circle and its mark.
            boolean mark = key.kind == Keys.Kind.MARK || key.page == Keys.Page.MARKS;
            float down = letters.getTextSize() * (mark ? 0.4f : 0.36f);
            canvas.drawText(label, face.centerX(), face.centerY() + down, letters);
        }
    }

    /** A key answers to the first touch and not to a click, which `performClick` is for. */
    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                setPressed(true);
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                if (key.kind == Keys.Kind.BACK) postDelayed(repeat, FIRST_REPEAT);
                press();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                release();
                return true;
            default:
                return true;
        }
    }

    /** A screen reader presses a key without a touch. */
    @Override
    public boolean performClick() {
        super.performClick();
        press();
        return true;
    }

    private void press() {
        listener.onKey(key);
    }

    private void release() {
        setPressed(false);
        removeCallbacks(repeat);
    }

    @Override
    protected void onDetachedFromWindow() {
        release();
        super.onDetachedFromWindow();
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }
}
