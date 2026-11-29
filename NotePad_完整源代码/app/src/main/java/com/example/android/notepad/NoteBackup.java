package com.example.android.notepad;

import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Exports and restores notes as a portable JSON backup. */
public final class NoteBackup {

    private static final String[] PROJECTION = {
            NotePad.Notes._ID,
            NotePad.Notes.COLUMN_NAME_TITLE,
            NotePad.Notes.COLUMN_NAME_NOTE,
            NotePad.Notes.COLUMN_NAME_CREATE_DATE,
            NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE,
            NotePad.Notes.COLUMN_NAME_CATEGORY
    };

    private NoteBackup() {
    }

    public static File exportToFile(Context context) throws IOException, JSONException {
        File dir = backupDir(context);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Cannot create backup directory");
        }

        SimpleDateFormat nameFormat = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.CHINA);
        nameFormat.setTimeZone(TimeZone.getDefault());
        File file = new File(dir, "notepad-backup-" + nameFormat.format(new Date()) + ".json");

        JSONArray array = new JSONArray();
        Cursor cursor = context.getContentResolver().query(
                NotePad.Notes.CONTENT_URI, PROJECTION, null, null,
                NotePad.Notes.DEFAULT_SORT_ORDER);
        if (cursor != null) {
            try {
                while (cursor.moveToNext()) {
                    JSONObject item = new JSONObject();
                    item.put(NotePad.Notes._ID, cursor.getLong(0));
                    item.put(NotePad.Notes.COLUMN_NAME_TITLE, cursor.getString(1));
                    item.put(NotePad.Notes.COLUMN_NAME_NOTE, cursor.getString(2));
                    item.put(NotePad.Notes.COLUMN_NAME_CREATE_DATE, cursor.getLong(3));
                    item.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, cursor.getLong(4));
                    item.put(NotePad.Notes.COLUMN_NAME_CATEGORY,
                            NoteUiUtils.displayCategory(cursor.getString(5)));
                    array.put(item);
                }
            } finally {
                cursor.close();
            }
        }

        BufferedWriter writer = new BufferedWriter(new FileWriter(file, false));
        try {
            writer.write(array.toString(2));
            writer.flush();
        } finally {
            writer.close();
        }
        return file;
    }

    public static int importFromFile(Context context, Uri uri)
            throws IOException, JSONException {
        String json = readAll(context.getContentResolver().openInputStream(uri));
        JSONArray array = new JSONArray(json);
        int count = 0;
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.getJSONObject(i);
            ContentValues values = new ContentValues();
            values.put(NotePad.Notes.COLUMN_NAME_TITLE,
                    item.optString(NotePad.Notes.COLUMN_NAME_TITLE, "无标题"));
            values.put(NotePad.Notes.COLUMN_NAME_NOTE,
                    item.optString(NotePad.Notes.COLUMN_NAME_NOTE, ""));
            long created = item.optLong(NotePad.Notes.COLUMN_NAME_CREATE_DATE, 0);
            long modified = item.optLong(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, 0);
            long now = System.currentTimeMillis();
            values.put(NotePad.Notes.COLUMN_NAME_CREATE_DATE, created > 0 ? created : now);
            values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, modified > 0 ? modified : now);
            values.put(NotePad.Notes.COLUMN_NAME_CATEGORY,
                    item.optString(NotePad.Notes.COLUMN_NAME_CATEGORY, "未分类"));

            long id = item.optLong(NotePad.Notes._ID, 0);
            if (id > 0 && exists(context, id)) {
                context.getContentResolver().update(
                        ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, id),
                        values, null, null);
            } else {
                context.getContentResolver().insert(NotePad.Notes.CONTENT_URI, values);
            }
            count++;
        }
        return count;
    }

    private static boolean exists(Context context, long id) {
        Cursor cursor = context.getContentResolver().query(
                ContentUris.withAppendedId(NotePad.Notes.CONTENT_URI, id),
                new String[] { NotePad.Notes._ID }, null, null, null);
        if (cursor == null) {
            return false;
        }
        try {
            return cursor.moveToFirst();
        } finally {
            cursor.close();
        }
    }

    private static File backupDir(Context context) {
        File base = context.getExternalFilesDir(null);
        if (base == null) {
            base = context.getFilesDir();
        }
        return new File(base, "backup");
    }

    private static String readAll(InputStream input) throws IOException {
        if (input == null) {
            throw new IOException("Cannot open backup file");
        }
        StringBuilder builder = new StringBuilder();
        BufferedReader reader = new BufferedReader(new InputStreamReader(input, "UTF-8"));
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
        } finally {
            reader.close();
        }
        return builder.toString();
    }
}
