package com.example.android.notepad;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/** Minimal read-only provider used to share exported backup JSON files. */
public class NoteFileProvider extends ContentProvider {

    private static final int BACKUP_FILE = 1;
    private static final UriMatcher MATCHER = new UriMatcher(UriMatcher.NO_MATCH);

    static {
        MATCHER.addURI("com.example.android.notepad.fileprovider", "files/*", BACKUP_FILE);
    }

    public static Uri uriFor(Context context, File file) {
        return Uri.parse("content://com.example.android.notepad.fileprovider/files/"
                + Uri.encode(file.getName()));
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs,
                        String sortOrder) {
        MatrixCursor cursor = new MatrixCursor(new String[] { "_display_name", "_size" });
        try {
            File file = resolveFile(uri);
            cursor.addRow(new Object[] { file.getName(), file.length() });
        } catch (FileNotFoundException e) {
            // ContentProvider.query cannot throw; return an empty cursor for invalid URIs.
        }
        return cursor;
    }

    @Override
    public String getType(Uri uri) {
        return "application/json";
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("Read-only provider");
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Read-only provider");
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Read-only provider");
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File file = resolveFile(uri);
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    private File resolveFile(Uri uri) throws FileNotFoundException {
        if (MATCHER.match(uri) != BACKUP_FILE) {
            throw new FileNotFoundException("Unknown URI " + uri);
        }
        String name = Uri.decode(uri.getLastPathSegment());
        if (name == null || name.contains("/") || name.contains("..")) {
            throw new FileNotFoundException("Invalid file name");
        }
        File dir = new File(getContext().getExternalFilesDir(null), "backup");
        File file = new File(dir, name);
        if (!file.exists()) {
            throw new FileNotFoundException("Backup file missing: " + name);
        }
        return file;
    }
}
