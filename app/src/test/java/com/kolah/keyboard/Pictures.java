package com.kolah.keyboard;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import org.robolectric.RuntimeEnvironment;

/** Keeps pictures of what a test has drawn, in app/build/pictures. */
final class Pictures {
    private Pictures() {}

    static void measure(View view, int width) {
        view.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        view.layout(0, 0, width, view.getMeasuredHeight());
    }

    static void keep(String name, View view) {
        measure(view, 1233);
        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(view.getContext().getColor(R.color.page));
        view.draw(canvas);
        save(name, bitmap);
    }

    static void save(String name, Bitmap bitmap) {
        String folder = System.getProperty("kolah.pictures", "");
        if (folder.isEmpty()) return;
        File file = new File(folder, name + "-" + RuntimeEnvironment.getApiLevel() + ".png");
        if (!file.getParentFile().isDirectory() && !file.getParentFile().mkdirs()) throw new AssertionError(folder);
        try (FileOutputStream out = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (IOException error) {
            throw new AssertionError(error);
        }
    }
}
