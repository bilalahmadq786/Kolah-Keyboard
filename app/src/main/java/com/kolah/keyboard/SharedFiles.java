package com.kolah.keyboard;

import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Locale;

/**
 * Lends a picture or a font to the one program that somebody gives it to. Android lets no other
 * program open it, and nothing but the files in this folder can be opened at all.
 */
public final class SharedFiles extends ContentProvider {
    private static final long KEEP = 60 * 60 * 1000;

    /** Puts a file into the folder and answers with its address. */
    static Uri put(Context context, String name, byte[] data) throws IOException {
        File folder = folder(context);
        if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("no folder");
        clean(folder);
        try (FileOutputStream out = new FileOutputStream(new File(folder, name))) {
            out.write(data);
        }
        return new Uri.Builder()
                .scheme(ContentResolver.SCHEME_CONTENT)
                .authority(context.getPackageName() + ".shared")
                .appendPath(name)
                .build();
    }

    private static File folder(Context context) {
        return new File(context.getCacheDir(), "shared");
    }

    /** Whoever has received a file has read it long before an hour is over. */
    private static void clean(File folder) {
        File[] old = folder.listFiles();
        if (old == null) return;
        for (File file : old) {
            if (System.currentTimeMillis() - file.lastModified() > KEEP && !file.delete()) file.deleteOnExit();
        }
    }

    private File file(Uri uri) throws FileNotFoundException {
        String name = uri.getLastPathSegment();
        if (name == null || uri.getPathSegments().size() != 1 || name.contains("/") || name.contains("..")) {
            throw new FileNotFoundException();
        }
        File file = new File(folder(getContext()), name);
        if (!file.isFile()) throw new FileNotFoundException();
        return file;
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) throw new SecurityException("These files can only be read");
        return ParcelFileDescriptor.open(file(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public String getType(Uri uri) {
        String name = String.valueOf(uri.getLastPathSegment()).toLowerCase(Locale.ROOT);
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".jpg")) return "image/jpeg";
        if (name.endsWith(".webp")) return "image/webp";
        return name.endsWith(".ttf") ? "font/ttf" : "application/octet-stream";
    }

    /** Programs ask for the name and the size before they take a file. */
    @Override
    public Cursor query(Uri uri, String[] columns, String where, String[] values, String order) {
        String[] asked = columns != null ? columns : new String[] {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor answer = new MatrixCursor(asked, 1);
        try {
            File file = file(uri);
            Object[] row = new Object[asked.length];
            for (int i = 0; i < asked.length; i++) {
                if (OpenableColumns.DISPLAY_NAME.equals(asked[i])) row[i] = file.getName();
                else if (OpenableColumns.SIZE.equals(asked[i])) row[i] = file.length();
            }
            answer.addRow(row);
        } catch (FileNotFoundException gone) {
            // An empty answer says that there is no such file.
        }
        return answer;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int delete(Uri uri, String where, String[] values) {
        throw new UnsupportedOperationException();
    }

    @Override
    public int update(Uri uri, ContentValues values, String where, String[] whereValues) {
        throw new UnsupportedOperationException();
    }
}
