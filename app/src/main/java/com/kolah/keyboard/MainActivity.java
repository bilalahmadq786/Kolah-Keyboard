package com.kolah.keyboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;

/** The steps that Android asks of every new keyboard, a place to try it, and the choice of the font. */
public class MainActivity extends Activity {
    private InputMethodManager keyboards;
    private Choice choice;
    private FontList fonts;
    private EditText field;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        Bars.dress(getWindow(), getColor(R.color.page));
        keyboards = getSystemService(InputMethodManager.class);
        choice = new Choice(this);

        this.<Button>findViewById(R.id.turn_on)
                .setOnClickListener(view -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        this.<Button>findViewById(R.id.choose).setOnClickListener(view -> keyboards.showInputMethodPicker());
        findViewById(R.id.paste).setOnClickListener(view -> paste());
        findViewById(R.id.share_font).setOnClickListener(view -> shareFont());
        findViewById(R.id.licences).setOnClickListener(view -> showLicences());

        field = findViewById(R.id.field);
        // A cap is wider than an i. On the first letter it reaches over the edge of the text, where a
        // field cuts everything off, unless its letters have a shadow. This one cannot be seen.
        field.setShadowLayer(field.getTextSize(), 0, 0, Color.TRANSPARENT);
        field.addTextChangedListener(
                new TextWatcher() {
                    @Override
                    public void beforeTextChanged(CharSequence text, int start, int count, int after) {}

                    @Override
                    public void onTextChanged(CharSequence text, int start, int before, int count) {}

                    @Override
                    public void afterTextChanged(Editable text) {
                        explain(text);
                    }
                });

        fonts = new FontList(this, choice, choice::setFamily);
        this.<ViewGroup>findViewById(R.id.fonts).addView(fonts);
        findViewById(R.id.black).setOnClickListener(view -> choice.setBlue(false));
        findViewById(R.id.blue)
                .setOnClickListener(
                        view -> {
                            if (!Fonts.canColour(this)) Toast.makeText(this, R.string.no_colours, Toast.LENGTH_LONG).show();
                            choice.setBlue(true);
                        });
        findViewById(R.id.bold).setOnClickListener(view -> choice.setBold(!choice.bold()));
        // The keyboard changes the same choice while the app is open.
        choice.watch(this::refresh);
        refresh();
        explain(field.getText());
    }

    @Override
    protected void onDestroy() {
        choice.watch(null);
        super.onDestroy();
    }

    private void refresh() {
        WordView name = findViewById(R.id.name);
        name.setLargest(getResources().getDimension(R.dimen.text_name));
        name.setFont(choice.font());
        name.setText(getString(R.string.sample), "");
        field.setTypeface(choice.font());
        findViewById(R.id.black).setSelected(!choice.blue());
        findViewById(R.id.blue).setSelected(choice.blue());
        findViewById(R.id.blue).setAlpha(Fonts.canColour(this) ? 1 : 0.4f);
        findViewById(R.id.bold).setSelected(choice.bold());
        fonts.refresh();
    }

    /** Shows what the text really consists of, and how a program without our font draws it. */
    private void explain(CharSequence text) {
        String shown = text.length() == 0 ? getString(R.string.sample) : text.toString();
        this.<TextView>findViewById(R.id.elsewhere).setText(shown);
        findViewById(R.id.characters).setVisibility(text.length() == 0 ? View.INVISIBLE : View.VISIBLE);
        int caps = Marks.caps(shown);
        String count = caps == 0 ? getString(R.string.no_caps) : getResources().getQuantityString(R.plurals.caps, caps, caps);
        this.<TextView>findViewById(R.id.characters).setText(getString(R.string.characters, count, spell(shown)));
    }

    /** "MOJi" with a cap on the i becomes "M O J i+U+034F". The marks around it keep it left to right. */
    static String spell(String text) {
        StringBuilder out = new StringBuilder("\u2066");
        int length = Math.min(text.length(), 40);
        for (int at = 0; at < length; at++) {
            char one = text.charAt(at);
            boolean hidden = Character.getType(one) == Character.NON_SPACING_MARK || Character.isISOControl(one);
            if (at > 0) out.append(hidden ? "+" : " ");
            out.append(hidden ? String.format("U+%04X", (int) one) : String.valueOf(one));
        }
        return out.append(length < text.length() ? " \u2026" : "").append("\u2069").toString();
    }

    /** For a message that came back from another program: has the cap survived the journey? */
    private void paste() {
        ClipData copied = getSystemService(ClipboardManager.class).getPrimaryClip();
        CharSequence text = copied == null || copied.getItemCount() == 0 ? null : copied.getItemAt(0).coerceToText(this);
        if (text == null || text.length() == 0) {
            Toast.makeText(this, R.string.nothing_copied, Toast.LENGTH_SHORT).show();
            return;
        }
        // Only the characters: the look of the other program does not matter here.
        field.setText(text.toString());
        field.setSelection(field.length());
    }

    /** Gives away the chosen font, for a computer, a website or an application. */
    private void shareFont() {
        Fonts.Family family = choice.family();
        ArrayList<Uri> files = new ArrayList<>();
        try {
            files.add(lend(family.file(choice.blue(), false)));
            if (family.hasBold) files.add(lend(family.file(choice.blue(), true)));
        } catch (IOException error) {
            Toast.makeText(this, R.string.no_picture, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent send =
                new Intent(Intent.ACTION_SEND_MULTIPLE)
                        .setType("font/ttf")
                        .putParcelableArrayListExtra(Intent.EXTRA_STREAM, files)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        ClipData all = ClipData.newUri(getContentResolver(), family.name, files.get(0));
        for (Uri file : files.subList(1, files.size())) all.addItem(new ClipData.Item(file));
        send.setClipData(all);
        startActivity(Intent.createChooser(send, null));
    }

    private Uri lend(String font) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (InputStream in = getAssets().open("ttf/" + font)) {
            byte[] part = new byte[16384];
            for (int read = in.read(part); read > 0; read = in.read(part)) out.write(part, 0, read);
        }
        return SharedFiles.put(this, font, out.toByteArray());
    }

    private void showLicences() {
        StringBuilder all = new StringBuilder();
        try {
            for (String file : getAssets().list("licences")) {
                all.append(Fonts.text(this, "licences/" + file).trim()).append("\n\n\n");
            }
        } catch (IOException error) {
            throw new IllegalStateException(error);
        }
        AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setTitle(R.string.licences)
                        .setMessage(all)
                        .setPositiveButton(android.R.string.ok, null)
                        .show();
        TextView text = dialog.findViewById(android.R.id.message);
        if (text != null) {
            text.setTextSize(12);
            text.setTextDirection(View.TEXT_DIRECTION_LTR);
        }
    }

    /** Coming back from the settings, or from the small window with the keyboards. */
    @Override
    public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused) showProgress();
    }

    private void showProgress() {
        boolean on = false;
        for (InputMethodInfo one : keyboards.getEnabledInputMethodList()) {
            on |= one.getPackageName().equals(getPackageName());
        }
        String chosen = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
        ComponentName current = chosen == null ? null : ComponentName.unflattenFromString(chosen);
        boolean ours = on && current != null && current.getPackageName().equals(getPackageName());
        Button turnOn = findViewById(R.id.turn_on), choose = findViewById(R.id.choose);
        turnOn.setText(on ? R.string.step_on_done : R.string.step_on);
        choose.setText(ours ? R.string.step_choose_done : R.string.step_choose);
        choose.setEnabled(on);
    }
}
