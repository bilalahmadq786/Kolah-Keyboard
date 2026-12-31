package com.kolah.keyboard;

import android.content.ClipData;
import android.content.ClipDescription;
import android.content.Intent;
import android.graphics.Bitmap;
import android.inputmethodservice.InputMethodService;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.text.InputType;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputContentInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * An English keyboard for every program of the phone, with a graduation cap for its letters. It
 * stores nothing of what is typed, and it has no permission, not even for the internet.
 */
public class KolahKeyboard extends InputMethodService implements KeyboardView.Listener {
    /** More than a letter with every mark somebody would put on it. */
    private static final int NEARBY = 8;

    /** As much of a word as the strip can show. */
    private static final int WORD = 48;

    /** More than fits on a picture that somebody would still read. */
    private static final int LONGEST_PICTURE = 300;

    private static final int DOUBLE_PRESS = 350;

    /**
     * A field that names one of these takes stickers. WhatsApp makes a sticker only of the first, which
     * is its own name for them. Telegram makes one of the second.
     */
    private static final String[] STICKERS = {"image/webp.wasticker", "image/webp"};

    private Choice choice;
    private KeyboardView keyboard;
    private long capitalsPressed = -DOUBLE_PRESS;
    /** Since the last letter somebody has said with the key whether the next one is a capital. */
    private boolean capitalsByHand;
    private boolean takesCap = true;

    @Override
    public View onCreateInputView() {
        choice = new Choice(this);
        keyboard = new KeyboardView(this, choice, this);
        // Without a window there is no bar below the keys. That happens only in tests.
        if (getWindow() != null) Bars.dress(getWindow().getWindow(), getColor(R.color.ground));
        return keyboard;
    }

    /** The keys also come when a real keyboard is connected: nothing else has the cap. */
    @Override
    public boolean onEvaluateInputViewShown() {
        super.onEvaluateInputViewShown();
        return true;
    }

    /** In landscape the program stays in sight. */
    @Override
    public boolean onEvaluateFullscreenMode() {
        return false;
    }

    @Override
    public void onStartInputView(EditorInfo field, boolean restarting) {
        super.onStartInputView(field, restarting);
        if (!restarting) {
            keyboard.show(isNumber(field) ? Keys.Page.SIGNS : Keys.Page.LETTERS);
            keyboard.setCapitals(KeyboardView.Capitals.OFF);
            capitalsByHand = false;
        }
        takesCap = takesCap(field);
        keyboard.setTakesCap(takesCap);
        keyboard.setAction(field.imeOptions);
        // Somebody may have chosen another font in the app since the last time.
        keyboard.refresh();
        followSentence();
        followWord();
    }

    private static boolean isNumber(EditorInfo field) {
        int kind = field.inputType & InputType.TYPE_MASK_CLASS;
        return kind == InputType.TYPE_CLASS_NUMBER
                || kind == InputType.TYPE_CLASS_PHONE
                || kind == InputType.TYPE_CLASS_DATETIME;
    }

    /**
     * An invisible character would spoil a password or an address, and nobody would see why. So there
     * the cap is switched off, and the strip does not show what is typed.
     */
    private static boolean takesCap(EditorInfo field) {
        if ((field.inputType & InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT) return false;
        switch (field.inputType & InputType.TYPE_MASK_VARIATION) {
            case InputType.TYPE_TEXT_VARIATION_PASSWORD:
            case InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD:
            case InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD:
            case InputType.TYPE_TEXT_VARIATION_URI:
            case InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS:
            case InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS:
                return false;
            default:
                return true;
        }
    }

    @Override
    public void onUpdateSelection(int oldStart, int oldEnd, int start, int end, int from, int to) {
        super.onUpdateSelection(oldStart, oldEnd, start, end, from, to);
        if (keyboard == null) return;
        followSentence();
        followWord();
    }

    /**
     * A sentence begins with a capital where the field asks for it. A program may tell of the last
     * letter late, so what somebody has pressed since then counts more.
     */
    private void followSentence() {
        if (capitalsByHand || keyboard.capitals() == KeyboardView.Capitals.ON) return;
        InputConnection text = getCurrentInputConnection();
        EditorInfo field = getCurrentInputEditorInfo();
        boolean begins =
                text != null
                        && field != null
                        && field.inputType != InputType.TYPE_NULL
                        && text.getCursorCapsMode(field.inputType) != 0;
        keyboard.setCapitals(begins ? KeyboardView.Capitals.ONCE : KeyboardView.Capitals.OFF);
    }

    /** Shows the word at the cursor above the keys, always with its cap. */
    private void followWord() {
        InputConnection text = getCurrentInputConnection();
        CharSequence before = text != null && takesCap ? text.getTextBeforeCursor(WORD, 0) : null;
        CharSequence after = before != null ? text.getTextAfterCursor(WORD, 0) : null;
        if (before == null) {
            keyboard.setWord("", false);
        } else {
            keyboard.setWord(Word.at(before, after == null ? "" : after).text, Marks.hasCap(before));
        }
    }

    @Override
    public void onKey(Keys.Key key) {
        InputConnection text = getCurrentInputConnection();
        switch (key.kind) {
            case SHIFT:
                changeCapitals();
                return;
            case PAGE:
                keyboard.show(key.page);
                return;
            case NEXT_KEYBOARD:
                nextKeyboard();
                return;
            case BLACK:
            case BLUE:
                if (key.kind == Keys.Kind.BLUE && !Fonts.canColour(this)) say(R.string.no_colours);
                choice.setBlue(key.kind == Keys.Kind.BLUE);
                keyboard.refresh();
                return;
            case BOLD:
                choice.setBold(!choice.bold());
                keyboard.refresh();
                return;
            default:
                if (text == null) return;
        }
        switch (key.kind) {
            case TEXT:
                text.commitText(keyboard.written(key), 1);
                if (keyboard.capitals() == KeyboardView.Capitals.ONCE) {
                    keyboard.setCapitals(KeyboardView.Capitals.OFF);
                }
                capitalsByHand = false;
                break;
            case SPACE:
                text.commitText(key.output, 1);
                break;
            case MARK:
                mark(text, key.output);
                break;
            case BACK:
                back(text);
                break;
            case ENTER:
                sendKeyChar('\n');
                break;
            case PICTURE:
                sendPicture(text);
                break;
            default:
                break;
        }
    }

    @Override
    public void onFont(Fonts.Family family) {
        choice.setFamily(family);
        keyboard.refresh();
    }

    private void changeCapitals() {
        long now = SystemClock.uptimeMillis();
        boolean twice = now - capitalsPressed < DOUBLE_PRESS;
        capitalsPressed = now;
        capitalsByHand = true;
        keyboard.setCapitals(
                twice
                        ? KeyboardView.Capitals.ON
                        : keyboard.capitals() == KeyboardView.Capitals.OFF
                                ? KeyboardView.Capitals.ONCE
                                : KeyboardView.Capitals.OFF);
    }

    /**
     * Puts a mark on the letter before the cursor, or on the last one that is selected. The key of the
     * cap takes it off again.
     */
    private void mark(InputConnection text, String mark) {
        boolean cap = mark.equals(Marks.CAP);
        if (cap && !takesCap) {
            say(R.string.no_cap_here);
            return;
        }
        CharSequence selected = text.getSelectedText(0);
        boolean selection = !TextUtils.isEmpty(selected);
        CharSequence before = selection ? selected : text.getTextBeforeCursor(NEARBY, 0);
        boolean off = cap && before != null && Marks.hasCap(before);
        Marks.Edit edit =
                before == null ? new Marks.Edit(0, mark) : off ? Marks.takeOff(before) : Marks.put(before, mark);
        if (edit == null) {
            say(R.string.need_letter);
            return;
        }
        if (selection) text.commitText(edit.applyTo(selected), 1);
        else replace(text, edit);
        // The word goes on with a letter.
        keyboard.show(Keys.Page.LETTERS);
        if (cap && !off && !isOurs(getCurrentInputEditorInfo()) && choice.stillNeedsHint()) say(R.string.cap_hidden);
    }

    private boolean isOurs(EditorInfo field) {
        return field != null && getPackageName().equals(field.packageName);
    }

    /** Takes off the cap first, and only then the letter, like the marks of Arabic. */
    private void back(InputConnection text) {
        if (TextUtils.isEmpty(text.getSelectedText(0))) {
            CharSequence before = text.getTextBeforeCursor(NEARBY, 0);
            Marks.Edit edit = before == null ? null : Marks.takeOff(before);
            if (edit != null) {
                replace(text, edit);
                return;
            }
        }
        // The program itself knows best what one press takes away, for example of an emoji.
        sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
    }

    private static void replace(InputConnection text, Marks.Edit edit) {
        text.beginBatchEdit();
        if (edit.remove > 0) text.deleteSurroundingText(edit.remove, 0);
        text.commitText(edit.insert, 1);
        text.endBatchEdit();
    }

    /**
     * Sends the word that the strip shows, or what is selected, as a picture. It is for programs that
     * cannot show the cap, and the only thing here that is not text.
     */
    private void sendPicture(InputConnection text) {
        if (!takesCap) {
            say(R.string.no_cap_here);
            return;
        }
        CharSequence selected = text.getSelectedText(0);
        CharSequence before = text.getTextBeforeCursor(WORD, 0), after = text.getTextAfterCursor(WORD, 0);
        Word word = Word.at(before == null ? "" : before, after == null ? "" : after);
        boolean selection = !TextUtils.isEmpty(selected);
        String words = (selection ? selected.toString() : word.text).trim();
        if (words.length() > LONGEST_PICTURE) words = words.substring(0, LONGEST_PICTURE);
        if (words.isEmpty()) {
            say(R.string.nothing_to_send);
            return;
        }
        EditorInfo field = getCurrentInputEditorInfo();
        try {
            boolean taken = false;
            for (String type : picturesFor(field == null ? null : field.contentMimeTypes)) {
                taken = give(text, draw(words, type), words, type);
                if (taken) break;
            }
            // Where the field takes no picture, Android asks which program shall have it.
            if (!taken) share(draw(words, "image/png"));
            // The word has been sent, so it does not stay behind to be sent once more.
            else if (selection) text.commitText("", 1);
            else text.deleteSurroundingText(word.before, word.after);
        } catch (IOException error) {
            say(R.string.no_picture);
        }
    }

    private static boolean give(InputConnection text, Uri picture, String words, String type) {
        ClipDescription about = new ClipDescription(words, new String[] {type});
        return text.commitContent(
                new InputContentInfo(picture, about, null),
                InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
                null);
    }

    /** The kinds of picture that a field takes, the best one first. */
    static List<String> picturesFor(String[] accepted) {
        List<String> kinds = new ArrayList<>();
        if (accepted == null) return kinds;
        for (String sticker : STICKERS) if (Arrays.asList(accepted).contains(sticker)) kinds.add(sticker);
        for (String kind : new String[] {"image/png", "image/jpeg"}) {
            for (String pattern : accepted) {
                if (ClipDescription.compareMimeTypes(kind, pattern) && !kinds.contains(kind)) kinds.add(kind);
            }
        }
        return kinds;
    }

    private Uri draw(String words, String type) throws IOException {
        boolean sticker = Arrays.asList(STICKERS).contains(type);
        Bitmap picture =
                sticker ? Picture.sticker(words, choice.font(), choice.shape()) : Picture.card(words, choice.font());
        boolean jpeg = type.equals("image/jpeg");
        byte[] data = sticker ? Picture.webp(picture) : jpeg ? Picture.jpeg(picture) : Picture.png(picture);
        String name = "kolah-" + System.currentTimeMillis() + (sticker ? ".webp" : jpeg ? ".jpg" : ".png");
        return SharedFiles.put(this, name, data);
    }

    private void share(Uri picture) {
        Intent send =
                new Intent(Intent.ACTION_SEND)
                        .setType("image/png")
                        .putExtra(Intent.EXTRA_STREAM, picture)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(ClipData.newUri(getContentResolver(), getString(R.string.sample), picture));
        requestHideSelf(0);
        startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private void say(int words) {
        Toast.makeText(this, words, Toast.LENGTH_LONG).show();
    }

    private void nextKeyboard() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && switchToNextInputMethod(false)) return;
        getSystemService(InputMethodManager.class).showInputMethodPicker();
    }
}
