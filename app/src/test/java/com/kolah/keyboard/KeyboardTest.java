package com.kolah.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.ContentResolver;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.view.inputmethod.InputContentInfo;
import android.widget.EditText;
import android.widget.TextView;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.time.Duration;
import java.util.Arrays;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowSystemClock;
import org.robolectric.shadows.ShadowToast;

/** Types with the real keys into a real text field, on the oldest Android and on a new one. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = {26, 36}, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class KeyboardTest {
    private static final String NAME = "MOJi\u034FLM";

    /** The keyboard, connected to a field as Android connects it. */
    public static class Connected extends KolahKeyboard {
        final EditorInfo info = new EditorInfo();
        EditText field;
        InputConnection line;
        KeyboardView view;
        InputContentInfo received;
        boolean takesPictures = true;
        String refused = "none/none";

        void connect(EditText to) {
            field = to;
            line =
                    new InputConnectionWrapper(field.onCreateInputConnection(info), true) {
                        @Override
                        public boolean commitContent(InputContentInfo content, int flags, Bundle options) {
                            boolean takes = takesPictures && !content.getDescription().hasMimeType(refused);
                            received = takes ? content : null;
                            return takes;
                        }
                    };
            view = (KeyboardView) onCreateInputView();
            Pictures.measure(view, 1233);
            onStartInputView(info, false);
        }

        @Override
        public InputConnection getCurrentInputConnection() {
            return line;
        }

        @Override
        public EditorInfo getCurrentInputEditorInfo() {
            return info;
        }

        @Override
        public void sendDownUpKeyEvents(int code) {
            field.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
            field.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        }

        @Override
        public void requestHideSelf(int flags) {}

        /** Touches a key by the words that a screen reader says for it. */
        void press(String... names) {
            for (String name : names) {
                View key = find(view, name);
                assertNotNull("no key " + name, key);
                if (key instanceof KeyView) {
                    key.dispatchTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 5, 5, 0));
                    key.dispatchTouchEvent(MotionEvent.obtain(0, 10, MotionEvent.ACTION_UP, 5, 5, 0));
                } else {
                    key.performClick();
                }
                ShadowSystemClock.advanceBy(Duration.ofMillis(120));
                tell();
            }
        }

        /** Android tells the keyboard after every change where the cursor stands. */
        void tell() {
            int start = field.getSelectionStart(), end = field.getSelectionEnd();
            onUpdateSelection(0, 0, start, end, -1, -1);
        }

        static View find(View in, String name) {
            if (in.getVisibility() != View.VISIBLE) return null;
            if (in.isClickable() && in.getContentDescription() != null && name.contentEquals(in.getContentDescription())) return in;
            if (!(in instanceof ViewGroup)) return null;
            for (int i = 0; i < ((ViewGroup) in).getChildCount(); i++) {
                View found = find(((ViewGroup) in).getChildAt(i), name);
                if (found != null) return found;
            }
            return null;
        }
    }

    private MainActivity app;
    private Connected keyboard;
    private EditText field;

    @Before
    public void connect() {
        app = Robolectric.buildActivity(MainActivity.class).setup().get();
        field = app.findViewById(R.id.field);
        field.requestFocus();
        keyboard = Robolectric.buildService(Connected.class).get();
        keyboard.connect(field);
    }

    private String written() {
        return field.getText().toString();
    }

    private void write(String text) {
        field.setText(text);
        field.setSelection(text.length());
        keyboard.tell();
    }

    private static void pause() {
        ShadowSystemClock.advanceBy(Duration.ofSeconds(1));
    }

    private boolean lit(String key) {
        return Connected.find(keyboard.view, key).isSelected();
    }

    @Test
    public void writesTheNameWithTheKeyAboveTheLetters() {
        keyboard.press("Capital letter", "Capital letter", "M", "O", "J");
        pause();
        keyboard.press("Capital letters are on", "i", "Graduation cap");
        pause();
        keyboard.press("Capital letter", "Capital letter", "L", "M");
        assertEquals(NAME, written());
        assertEquals("the strip shows it", NAME, String.valueOf(word().getContentDescription()));
        assertTrue(((TextView) app.findViewById(R.id.characters)).getText().toString().contains("i+U+034F"));
        Pictures.keep("app", app.findViewById(android.R.id.content));
        Pictures.keep("letters", keyboard.view);
    }

    private View word() {
        return Connected.find(keyboard.view, written().isEmpty() ? "Kolah Sans" : written());
    }

    @Test
    public void writesItFromThePageOfMarksToo() {
        keyboard.press("j", "Marks for letters");
        Pictures.keep("marks", keyboard.view);
        View page = ((ViewGroup) keyboard.view.getChildAt(1));
        Connected.find(page, "Graduation cap").performClick();
        keyboard.tell();
        assertEquals("j\u034F", written());
        assertNotNull("the letters are back by themselves", Connected.find(keyboard.view, "q"));
    }

    @Test
    public void sitsOnCapitalsAndSmallLetters() {
        for (String letter : new String[] {"i", "j", "a", "m"}) {
            write("");
            keyboard.press(letter, "Graduation cap");
            assertEquals(letter + "\u034F", written());
        }
        for (String letter : new String[] {"I", "J"}) {
            write("");
            pause();
            keyboard.press("Capital letter", letter, "Graduation cap");
            assertEquals(letter + "\u034F", written());
        }
    }

    @Test
    public void theSameKeyTakesTheCapOffAgain() {
        keyboard.press("j", "i");
        assertFalse(lit("Graduation cap"));
        keyboard.press("Graduation cap");
        assertTrue("the key shows that the letter has a cap", lit("Graduation cap"));
        keyboard.press("Graduation cap");
        assertEquals("ji", written());
        assertFalse(lit("Graduation cap"));
    }

    @Test
    public void deletesTheCapBeforeTheLetter() {
        keyboard.press("j", "i", "Graduation cap", "Delete");
        assertEquals("ji", written());
        keyboard.press("Delete");
        assertEquals("j", written());
        write("MOJ\u00EE\u034F");
        keyboard.press("Delete");
        assertEquals("the first version of the cap", "MOJi", written());
    }

    @Test
    public void asksForALetterFirst() {
        keyboard.press("Graduation cap");
        assertEquals("", written());
        assertEquals(app.getString(R.string.need_letter), ShadowToast.getTextOfLatestToast());
    }

    @Test
    public void putsTheCapOnWhatIsSelected() {
        write("MOJi");
        field.setSelection(3, 4);
        keyboard.press("Graduation cap");
        assertEquals("MOJi\u034F", written());
    }

    /** A program may tell of the last letter only after the next key has been pressed. */
    @Test
    public void keepsTheCapitalThatWasAskedFor() {
        keyboard.press("a", "Capital letter");
        keyboard.onUpdateSelection(0, 0, 1, 1, -1, -1);
        keyboard.press("B");
        keyboard.onUpdateSelection(1, 1, 2, 2, -1, -1);
        keyboard.press("c");
        assertEquals("aBc", written());
    }

    @Test
    public void writesTheOrdinaryMarksToo() {
        keyboard.press("e", "Marks for letters", "Acute", "n", "Marks for letters", "Tilde");
        assertEquals("\u00E9\u00F1", written());
    }

    /** An invisible character in a password would lock somebody out, and nobody would see why. */
    @Test
    public void staysAwayFromPasswordsAndAddresses() {
        for (int kind :
                new int[] {
                    InputType.TYPE_TEXT_VARIATION_PASSWORD,
                    InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
                    InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
                    InputType.TYPE_TEXT_VARIATION_URI,
                    InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                    InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
                }) {
            write("mojilm");
            keyboard.info.inputType = InputType.TYPE_CLASS_TEXT | kind;
            keyboard.onStartInputView(keyboard.info, false);
            assertNull("the strip shows nothing of it", Connected.find(keyboard.view, "mojilm"));
            keyboard.press("Graduation cap", "Send as a picture");
            assertEquals("mojilm", written());
            assertNull(keyboard.received);
            assertEquals(app.getString(R.string.no_cap_here), ShadowToast.getTextOfLatestToast());
        }
    }

    @Test
    public void beginsWithSignsInAFieldForNumbers() {
        keyboard.info.inputType = InputType.TYPE_CLASS_NUMBER;
        keyboard.onStartInputView(keyboard.info, false);
        assertNotNull(Connected.find(keyboard.view, "7"));
        Pictures.keep("signs", keyboard.view);
        keyboard.press("More signs");
        Pictures.keep("more-signs", keyboard.view);
        keyboard.press("Letters");
        assertNotNull(Connected.find(keyboard.view, "q"));
    }

    @Test
    public void choosesFontColourAndWeight() {
        write(NAME);
        keyboard.press("Choose the font");
        Pictures.keep("fonts", keyboard.view);
        keyboard.press("Kolah Round", "Blue");
        Choice choice = new Choice(app);
        assertEquals("Kolah Round", choice.family().name);
        assertTrue(choice.blue());
        assertTrue(lit("Blue"));
        assertFalse(lit("Black"));
        boolean bold = choice.bold();
        keyboard.press("Bold");
        assertEquals(!bold, choice.bold());
        assertEquals("the text stays as it was", NAME, written());
        assertSame("the app behind the keyboard follows", choice.font(), field.getTypeface());
        assertTrue(app.findViewById(R.id.blue).isSelected());
        Pictures.keep("fonts-blue", keyboard.view);
        keyboard.press("Letters");
        Pictures.keep("letters-blue", keyboard.view);
    }

    @Test
    public void sendsAStickerWhereTheFieldTakesOne() throws Exception {
        write("Welcome to " + NAME);
        keyboard.info.contentMimeTypes = new String[] {"image/gif", "image/png", "image/webp.wasticker"};
        keyboard.press("Send as a picture");
        assertEquals("image/webp.wasticker", keyboard.received.getDescription().getMimeType(0));
        Bitmap sticker = open(keyboard.received.getContentUri(), Picture.STICKER_BYTES);
        assertEquals(Picture.STICKER, sticker.getWidth());
        assertEquals(Picture.STICKER, sticker.getHeight());
        assertEquals("nothing around the letters", 0, Color.alpha(sticker.getPixel(2, 2)));
        assertEquals("only the word that was sent is gone", "Welcome to ", written());
        Pictures.save("sticker", sticker);
        new Choice(app).setBlue(true);
        write(NAME);
        keyboard.press("Send as a picture");
        Pictures.save("sticker-blue", open(keyboard.received.getContentUri(), Picture.STICKER_BYTES));
    }

    @Test
    public void sendsAPictureOnWhiteWhereTheFieldTakesAnyPicture() throws Exception {
        write("We learn at " + NAME);
        field.setSelection(0, field.length());
        keyboard.info.contentMimeTypes = new String[] {"image/*"};
        keyboard.press("Send as a picture");
        assertEquals("image/png", keyboard.received.getDescription().getMimeType(0));
        Bitmap card = open(keyboard.received.getContentUri(), 1 << 20);
        assertEquals(Color.WHITE, card.getPixel(2, 2));
        assertEquals("what was selected is gone", "", written());
        Pictures.save("card", card);
    }

    private Bitmap open(Uri picture, int heaviest) throws Exception {
        assertEquals(ContentResolver.SCHEME_CONTENT, picture.getScheme());
        try (InputStream in = app.getContentResolver().openInputStream(picture)) {
            byte[] data = new byte[heaviest + 1];
            int length = 0;
            for (int read; length < data.length && (read = in.read(data, length, data.length - length)) > 0; ) length += read;
            assertTrue("it weighs " + length, length > 500 && length <= heaviest);
            return BitmapFactory.decodeByteArray(data, 0, length);
        }
    }

    @Test
    public void asksAndroidWhereTheFieldTakesNoPicture() {
        write(NAME);
        keyboard.press("Send as a picture");
        Intent asked = Shadows.shadowOf(keyboard).getNextStartedActivity();
        assertEquals(Intent.ACTION_CHOOSER, asked.getAction());
        assertEquals("the text stays, for nothing has been sent yet", NAME, written());
        keyboard.info.contentMimeTypes = new String[] {"image/png"};
        keyboard.takesPictures = false;
        keyboard.press("Send as a picture");
        assertEquals("the same when a program refuses", NAME, written());
    }

    @Test
    public void knowsTheBestKindOfPicture() {
        assertTrue(KolahKeyboard.picturesFor(null).isEmpty());
        assertTrue(KolahKeyboard.picturesFor(new String[] {"video/mp4"}).isEmpty());
        assertEquals(
                "WhatsApp",
                Arrays.asList("image/webp.wasticker", "image/png", "image/jpeg"),
                KolahKeyboard.picturesFor(new String[] {"image/gif", "image/jpeg", "image/png", "image/webp.wasticker"}));
        assertEquals(
                "Telegram",
                Arrays.asList("image/webp", "image/png", "image/jpeg"),
                KolahKeyboard.picturesFor(new String[] {"image/gif", "image/*", "image/jpg", "image/png", "image/webp"}));
        assertEquals(Arrays.asList("image/jpeg"), KolahKeyboard.picturesFor(new String[] {"image/jpeg"}));
    }

    /** A program may name a kind of picture and refuse it all the same. */
    @Test
    public void triesTheNextKindBeforeItAsks() {
        write(NAME);
        keyboard.info.contentMimeTypes = new String[] {"image/webp.wasticker", "image/png"};
        keyboard.refused = "image/webp.wasticker";
        keyboard.press("Send as a picture");
        assertEquals("image/png", keyboard.received.getDescription().getMimeType(0));
        assertNull(Shadows.shadowOf(keyboard).getNextStartedActivity());
        assertEquals("", written());
    }

    @Test
    public void lendsOnlyItsOwnPictures() throws Exception {
        Uri lent = SharedFiles.put(app, "one.png", new byte[] {1, 2, 3});
        ContentResolver files = app.getContentResolver();
        assertEquals("image/png", files.getType(lent));
        assertThrows(SecurityException.class, () -> files.openOutputStream(lent));
        for (String other : new String[] {"two.png", "..", "../shared_prefs/choice.xml", "a/b"}) {
            Uri wrong = lent.buildUpon().path(null).appendPath(other).build();
            assertThrows(other, FileNotFoundException.class, () -> files.openInputStream(wrong));
        }
    }

    /** What is typed can never leave the phone: there is no way out. */
    @Test
    public void asksForNoPermission() throws Exception {
        assertNull(app.getPackageManager().getPackageInfo(app.getPackageName(), PackageManager.GET_PERMISSIONS).requestedPermissions);
    }

    @Test
    @Config(qualifiers = "fa-w411dp-h891dp-night-xxhdpi")
    public void isWrittenFromLeftToRightInPersianToo() {
        assertEquals(View.LAYOUT_DIRECTION_LTR, keyboard.view.getLayoutDirection());
        write(NAME);
        Pictures.keep("letters-fa-night", keyboard.view);
        keyboard.press(app.getString(R.string.key_fonts));
        Pictures.keep("fonts-fa-night", keyboard.view);
        Pictures.keep("app-fa-night", app.findViewById(android.R.id.content));
    }

    @Test
    @Config(qualifiers = "ar-w411dp-h891dp-xxhdpi")
    public void speaksArabic() {
        write(NAME);
        assertTrue(((TextView) app.findViewById(R.id.characters)).getText().toString().contains("i+U+034F"));
        Pictures.keep("app-ar", app.findViewById(android.R.id.content));
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land-xxhdpi")
    public void leavesRoomForTheProgramInLandscape() {
        Pictures.measure(keyboard.view, 2673);
        assertTrue(keyboard.view.getMeasuredHeight() < 411 * 3 * 0.6);
    }
}
