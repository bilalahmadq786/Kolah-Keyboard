package com.kolah.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.UiAutomation;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.KeyEvent;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.BySelector;
import androidx.test.uiautomator.Direction;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.regex.Pattern;
import org.junit.FixMethodOrder;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.MethodSorters;

/**
 * Uses the keyboard on a phone as somebody with fingers does: only through what stands on the
 * screen. tests/android/run.sh starts it, and gives the address of the test page.
 */
@RunWith(AndroidJUnit4.class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
public class PhoneTest {
    private static final String APP = "com.kolah.keyboard", KEYBOARD = "Kolah Keyboard", CAP = "Graduation cap";
    private static final String NAME = "MOJi\u034FLM";
    private static final long WAIT = 15_000;

    private final UiDevice phone = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    private final Bundle given = InstrumentationRegistry.getArguments();

    @Test
    public void a_isTurnedOnInTheSettings() throws IOException {
        open();
        picture("1-app");
        find(By.res(APP, "turn_on")).click();
        findDown(By.text(KEYBOARD));
        picture("2-settings");
        BySelector ok = By.text(Pattern.compile("(?i)ok"));
        for (int go = 0; go < 4 && !phone.wait(Until.hasObject(ok), go == 0 ? 1 : 4_000); go++) {
            // The screen may still be sliding in, and then a touch goes beside the switch.
            settle();
            switchBeside(find(By.text(KEYBOARD))).click();
        }
        for (int warning = 1; warning < 4 && phone.wait(Until.hasObject(ok), 4_000); warning++) {
            settle();
            picture("3-warning-" + warning);
            UiObject2 agree = phone.findObject(ok);
            if (agree != null) agree.click();
            settle();
        }
        phone.waitForIdle();
        picture("4-settings-on");
        for (int back = 0; back < 3 && !phone.hasObject(By.res(APP, "choose")); back++) {
            phone.pressBack();
            phone.wait(Until.hasObject(By.res(APP, "choose")), 3_000);
        }
        assertNotNull(phone.wait(Until.findObject(By.text(context.getString(R.string.step_on_done))), WAIT));
        find(By.res(APP, "choose")).click();
        settle();
        // Newer versions of Android list the language below the keyboard, and only that can be chosen.
        String language = context.getString(R.string.language);
        find(By.text(Pattern.compile(Pattern.quote(KEYBOARD) + "|" + Pattern.quote(language))));
        picture("4-choose");
        UiObject2 ours = phone.findObject(By.text(language));
        (ours != null ? ours : find(By.text(KEYBOARD))).click();
        assertNotNull(phone.wait(Until.findObject(By.text(context.getString(R.string.step_choose_done))), WAIT));
        picture("5-chosen");
    }

    @Test
    public void b_typesInItsOwnField() throws IOException {
        open();
        touchField();
        type(NAME);
        picture("6-typed");
        assertEquals(NAME, field().getText());
        press("Delete");
        press("Delete");
        assertEquals("MOJi\u034F", field().getText());
        press("Delete");
        assertEquals("the cap goes first", "MOJi", field().getText());
        press(CAP);
        type("LM");
        assertEquals(NAME, field().getText());
    }

    @Test
    public void c_showsItsPages() throws IOException {
        open();
        touchField();
        type("i\u034F");
        press("Marks for letters");
        picture("7-marks");
        press("Letters");
        press("Choose the font");
        press("Blue");
        press("Kolah Office");
        picture("8-fonts");
        press("Letters");
        type(" I\u034F j\u034F J\u034F");
        picture("9-blue");
        assertEquals("i\u034F I\u034F j\u034F J\u034F", field().getText());
        press("Choose the font");
        press("Black");
        press("Kolah Sans");
        press("Letters");
    }

    /** Copies in one program and pastes in another, through the clipboard of Android. */
    @Test
    public void d_copiesIntoABrowser() throws IOException {
        open();
        touchField();
        type(NAME);
        phone.pressKeyCode(KeyEvent.KEYCODE_A, KeyEvent.META_CTRL_ON);
        phone.pressKeyCode(KeyEvent.KEYCODE_C, KeyEvent.META_CTRL_ON);
        phone.waitForIdle();
        String[] copied = new String[1];
        InstrumentationRegistry.getInstrumentation()
                .runOnMainSync(
                        () ->
                                copied[0] =
                                        String.valueOf(
                                                context.getSystemService(ClipboardManager.class).getPrimaryClip().getItemAt(0).getText()));
        assertEquals("the clipboard keeps every character", NAME, copied[0]);

        String page = given.getString("page");
        if (page == null) return;
        phone.executeShellCommand("am start -p com.android.chrome -a android.intent.action.VIEW -d " + page);
        assertNotNull("the page has not opened", webField());
        settle();
        webField().click();
        settle();
        phone.pressKeyCode(KeyEvent.KEYCODE_A, KeyEvent.META_CTRL_ON);
        phone.pressKeyCode(KeyEvent.KEYCODE_V, KeyEvent.META_CTRL_ON);
        settle();
        picture("10-browser-pasted");

        // The keyboard still belongs to that field. Closed, it cannot be taken for the keyboard of the next one.
        if (phone.hasObject(By.desc(CAP))) phone.pressBack();
        phone.wait(Until.gone(By.desc(CAP)), WAIT);

        // Further down the page has an empty field with the font of the phone, and counts the caps in it.
        phone.executeShellCommand("am start -p com.android.chrome -a android.intent.action.VIEW -d " + page + "#check");
        // An old browser may still be moving the page, and then a touch goes beside the field.
        for (int go = 0; go < 4 && !phone.hasObject(By.desc(CAP)); go++) {
            settle();
            UiObject2 empty = webField();
            if (empty != null) empty.click();
            phone.wait(Until.hasObject(By.desc(CAP)), 6_000);
        }
        settle();
        phone.pressKeyCode(KeyEvent.KEYCODE_V, KeyEvent.META_CTRL_ON);
        assertTrue("the pasted cap has not arrived", pageSays("Caps in this text: 1"));
        type(NAME);
        assertTrue("the typed cap has not arrived", pageSays("Caps in this text: 2"));
        settle();
        picture("11-browser-typed");
    }

    /** The messages of the phone, which draw with the font of the phone, as WhatsApp does. */
    @Test
    public void e_typesAMessage() throws IOException {
        phone.executeShellCommand("am start -a android.intent.action.SENDTO -d sms:5550123");
        settle();
        sendComplaintsAway();
        UiObject2 message = phone.wait(Until.findObject(By.clazz("android.widget.EditText").pkg(Pattern.compile(".*(messag|mms).*"))), WAIT);
        picture("13-messages-open");
        if (message == null) {
            Log.i("kolah", "no messages on this phone");
            return;
        }
        settle();
        phone.findObject(By.clazz("android.widget.EditText").pkg(message.getApplicationPackage())).click();
        assertNotNull("no keyboard in the messages", phone.wait(Until.findObject(By.desc(CAP)), WAIT));
        settle();
        type(NAME);
        picture("14-message-typed");
        assertEquals(NAME, phone.findObject(By.clazz("android.widget.EditText").pkg(message.getApplicationPackage())).getText());
        press("Send as a picture");
        phone.wait(Until.gone(By.desc(CAP)), 4_000);
        picture("15-message-picture");
        phone.pressBack();
        phone.pressHome();
    }

    @Test
    public void f_drawsTheSheet() throws IOException {
        Sheet sheet = new Sheet(context);
        Bitmap drawn = sheet.draw();
        try (FileOutputStream picture = new FileOutputStream(new File(context.getFilesDir(), "sheet.png"));
                FileOutputStream rows = new FileOutputStream(new File(context.getFilesDir(), "rows.txt"))) {
            assertTrue(drawn.compress(Bitmap.CompressFormat.PNG, 100, picture));
            rows.write(sheet.rows().getBytes(StandardCharsets.UTF_8));
        }
    }

    private void open() {
        Intent start =
                new Intent(context, MainActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(start);
        find(By.res(APP, "turn_on"));
    }

    private UiObject2 field() {
        return find(By.res(APP, "field"));
    }

    private void touchField() {
        findDown(By.res(APP, "field")).click();
        assertNotNull("the keyboard has not opened", phone.wait(Until.findObject(By.desc(CAP)), WAIT));
        phone.waitForIdle();
    }

    /** The first text field of the page that is in sight. An old browser names the others as well. */
    private UiObject2 webField() {
        BySelector fields = By.clazz("android.widget.EditText").hasAncestor(By.clazz("android.webkit.WebView"));
        phone.wait(Until.hasObject(fields), 30_000);
        return phone.findObjects(fields).stream()
                .filter(field -> field.getVisibleBounds().height() > 60)
                .findFirst()
                .orElse(null);
    }

    /** Whether these words appear on the page. Older browsers tell them to a screen reader in another way. */
    private boolean pageSays(String words) {
        for (long end = SystemClock.uptimeMillis() + WAIT; SystemClock.uptimeMillis() < end; SystemClock.sleep(500)) {
            lookAgain();
            if (phone.hasObject(By.textContains(words)) || phone.hasObject(By.descContains(words))) return true;
        }
        return false;
    }

    private UiObject2 find(BySelector what) {
        UiObject2 found = null;
        for (long end = SystemClock.uptimeMillis() + WAIT; found == null && SystemClock.uptimeMillis() < end; ) {
            found = phone.wait(Until.findObject(what), 2_000);
            if (found == null) sendComplaintsAway();
        }
        if (found == null) {
            try {
                picture("missing");
            } catch (IOException ignored) {
                // The message below says what is missing.
            }
        }
        assertNotNull("not on the screen: " + what, found);
        return found;
    }

    /** On a slow emulator Android says that one of its own programs does not answer. */
    private void sendComplaintsAway() {
        UiObject2 goOn = phone.findObject(By.res("android", "aerr_wait"));
        if (goOn != null) goOn.click();
    }

    /** The same, further down in a list. */
    private UiObject2 findDown(BySelector what) {
        for (int step = 0; step < 8; step++) {
            UiObject2 found = phone.wait(Until.findObject(what), 2_500);
            if (found != null) return found;
            UiObject2 list = phone.findObject(By.scrollable(true));
            if (list != null) list.scroll(Direction.DOWN, 0.6f);
        }
        return find(what);
    }

    /** The switch that stands in the same line as a name. */
    private UiObject2 switchBeside(UiObject2 name) {
        int line = name.getVisibleCenter().y;
        return phone.findObjects(By.checkable(true)).stream()
                .min(Comparator.comparingInt(button -> Math.abs(button.getVisibleCenter().y - line)))
                .orElse(name);
    }

    private void type(String text) {
        for (char one : text.toCharArray()) {
            if (one == '\u034F') press(CAP);
            else if (one == ' ') press("Space");
            else {
                lookAgain();
                if (!phone.hasObject(By.desc(String.valueOf(one)))) press("Capital letter");
                press(String.valueOf(one));
            }
        }
    }

    private void press(String key) {
        lookAgain();
        find(By.desc(key)).click();
        phone.waitForIdle(300);
    }

    /** Until nothing on the screen moves any more. */
    private void settle() {
        phone.waitForIdle();
        SystemClock.sleep(1_200);
        lookAgain();
    }

    /** Android remembers for a test what stood on the screen before. This makes it forget. */
    private static void lookAgain() {
        UiAutomation eyes = InstrumentationRegistry.getInstrumentation().getUiAutomation();
        eyes.setServiceInfo(eyes.getServiceInfo());
    }

    /** The whole screen, as somebody sees it. */
    private void picture(String name) throws IOException {
        phone.waitForIdle();
        phone.executeShellCommand("mkdir -p /data/local/tmp/kolah");
        phone.executeShellCommand("screencap -p /data/local/tmp/kolah/" + Build.VERSION.SDK_INT + "-" + name + ".png");
    }
}
