/*
 * Copyright (C) 2007 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.android.notepad;

import android.app.ListActivity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.ContextMenu;
import android.view.ContextMenu.ContextMenuInfo;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Displays notes with timestamps, search, category filters, sorting and backup.
 */
public class NotesList extends ListActivity {

    private static final String TAG = "NotesList";
    private static final int REQUEST_IMPORT = 1001;

    private static final String[] PROJECTION = new String[] {
            NotePad.Notes._ID,                          // 0
            NotePad.Notes.COLUMN_NAME_TITLE,            // 1
            NotePad.Notes.COLUMN_NAME_NOTE,             // 2
            NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE,// 3
            NotePad.Notes.COLUMN_NAME_CATEGORY          // 4
    };

    private static final int COLUMN_INDEX_TITLE = 1;

    private Uri mNotesUri;
    private SimpleCursorAdapter mAdapter;
    private EditText mSearch;
    private Spinner mCategory;
    private Spinner mSort;
    private Button mTheme;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);
        super.onCreate(savedInstanceState);

        setDefaultKeyMode(DEFAULT_KEYS_SHORTCUT);
        setContentView(R.layout.notes_list);

        Intent intent = getIntent();
        if (intent.getData() == null) {
            intent.setData(NotePad.Notes.CONTENT_URI);
        }
        mNotesUri = intent.getData();

        mSearch = (EditText) findViewById(R.id.search_text);
        mCategory = (Spinner) findViewById(R.id.category_spinner);
        mSort = (Spinner) findViewById(R.id.sort_spinner);
        mTheme = (Button) findViewById(R.id.theme_button);

        mCategory.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, NoteUiUtils.CATEGORY_LABELS));
        mSort.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, NoteUiUtils.SORT_LABELS));
        mTheme.setText(ThemeHelper.isDark(this) ? R.string.theme_day : R.string.theme_night);

        mAdapter = new SimpleCursorAdapter(
                this,
                R.layout.noteslist_item,
                null,
                new String[] {
                        NotePad.Notes.COLUMN_NAME_TITLE,
                        NotePad.Notes.COLUMN_NAME_NOTE,
                        NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE,
                        NotePad.Notes.COLUMN_NAME_CATEGORY
                },
                new int[] {
                        R.id.note_title,
                        R.id.note_preview,
                        R.id.note_time,
                        R.id.note_category
                },
                0);
        mAdapter.setViewBinder(new SimpleCursorAdapter.ViewBinder() {
            @Override
            public boolean setViewValue(View view, Cursor cursor, int columnIndex) {
                int id = view.getId();
                if (id == R.id.note_title) {
                    String title = cursor.getString(columnIndex);
                    ((TextView) view).setText(title == null || title.isEmpty()
                            ? getString(R.string.untitled) : title);
                    return true;
                }
                if (id == R.id.note_preview) {
                    String note = cursor.getString(columnIndex);
                    if (note == null) {
                        note = "";
                    }
                    String preview = note.replaceAll("\\s+", " ").trim();
                    ((TextView) view).setText(preview.isEmpty()
                            ? getString(R.string.no_content) : preview);
                    return true;
                }
                if (id == R.id.note_time) {
                    long time = cursor.getLong(columnIndex);
                    ((TextView) view).setText(NoteUiUtils.formatTimestamp(
                            time, Locale.getDefault(), TimeZone.getDefault()));
                    return true;
                }
                if (id == R.id.note_category) {
                    ((TextView) view).setText(NoteUiUtils.displayCategory(
                            cursor.getString(columnIndex)));
                    return true;
                }
                return false;
            }
        });
        setListAdapter(mAdapter);

        ListView listView = getListView();
        listView.setEmptyView(findViewById(R.id.empty_view));
        listView.setOnCreateContextMenuListener(this);

        mSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                reloadNotes();
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        AdapterView.OnItemSelectedListener reloadListener =
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                        reloadNotes();
                    }
                    @Override
                    public void onNothingSelected(AdapterView<?> parent) { }
                };
        mCategory.setOnItemSelectedListener(reloadListener);
        mSort.setOnItemSelectedListener(reloadListener);

        findViewById(R.id.add_button).setOnClickListener(v ->
                startActivity(new Intent(Intent.ACTION_INSERT, NotePad.Notes.CONTENT_URI)));
        mTheme.setOnClickListener(v -> {
            ThemeHelper.toggle(this);
            recreate();
        });
        findViewById(R.id.export_button).setOnClickListener(v -> exportNotes());
        findViewById(R.id.import_button).setOnClickListener(v -> importNotes());

        reloadNotes();
    }

    @Override
    protected void onDestroy() {
        if (mAdapter != null) {
            mAdapter.changeCursor(null);
        }
        super.onDestroy();
    }

    private void reloadNotes() {
        String category = (String) mCategory.getSelectedItem();
        String query = mSearch.getText().toString();
        String selection = NoteUiUtils.buildCombinedSelection(query, category);
        String[] args = NoteUiUtils.buildCombinedArgs(query, category);
        String sort = NoteUiUtils.sortOrder(mSort.getSelectedItemPosition());

        Cursor cursor = getContentResolver().query(mNotesUri, PROJECTION, selection, args, sort);
        mAdapter.changeCursor(cursor);
        int count = cursor == null ? 0 : cursor.getCount();
        setTitle(getString(R.string.title_notes_list) + " (" + count + ")");
    }

    private void exportNotes() {
        try {
            File file = NoteBackup.exportToFile(this);
            Uri uri = NoteFileProvider.uriFor(this, file);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("application/json");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send, getString(R.string.export_choose)));
        } catch (Exception e) {
            Log.e(TAG, "Export failed", e);
            Toast.makeText(this, R.string.export_failed, Toast.LENGTH_LONG).show();
        }
    }

    private void importNotes() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("application/json");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, REQUEST_IMPORT);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_IMPORT || resultCode != RESULT_OK || data == null) {
            return;
        }
        try {
            int count = NoteBackup.importFromFile(this, data.getData());
            reloadNotes();
            Toast.makeText(this, getString(R.string.import_done, count), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Log.e(TAG, "Import failed", e);
            Toast.makeText(this, R.string.import_failed, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.list_options_menu, menu);

        Intent intent = new Intent(null, getIntent().getData());
        intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
        menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                new ComponentName(this, NotesList.class), null, intent, 0, null);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        super.onPrepareOptionsMenu(menu);

        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        MenuItem pasteItem = menu.findItem(R.id.menu_paste);
        if (pasteItem != null) {
            pasteItem.setEnabled(clipboard != null && clipboard.hasPrimaryClip());
        }

        boolean haveItems = getListAdapter() != null && getListAdapter().getCount() > 0;
        if (haveItems) {
            Uri uri = ContentUris.withAppendedId(mNotesUri, getSelectedItemId());
            Intent[] specifics = new Intent[] { new Intent(Intent.ACTION_EDIT, uri) };
            MenuItem[] items = new MenuItem[1];
            Intent intent = new Intent(null, uri);
            intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
            menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, Menu.NONE, Menu.NONE,
                    null, specifics, intent, Menu.NONE, items);
            if (items[0] != null) {
                items[0].setShortcut('1', 'e');
            }
        } else {
            menu.removeGroup(Menu.CATEGORY_ALTERNATIVE);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_add) {
            startActivity(new Intent(Intent.ACTION_INSERT, NotePad.Notes.CONTENT_URI));
            return true;
        } else if (item.getItemId() == R.id.menu_paste) {
            startActivity(new Intent(Intent.ACTION_PASTE, NotePad.Notes.CONTENT_URI));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View view, ContextMenuInfo menuInfo) {
        AdapterView.AdapterContextMenuInfo info;
        try {
            info = (AdapterView.AdapterContextMenuInfo) menuInfo;
        } catch (ClassCastException e) {
            Log.e(TAG, "bad menuInfo", e);
            return;
        }

        Cursor cursor = (Cursor) getListAdapter().getItem(info.position);
        if (cursor == null) {
            return;
        }

        getMenuInflater().inflate(R.menu.list_context_menu, menu);
        menu.setHeaderTitle(cursor.getString(COLUMN_INDEX_TITLE));

        Intent intent = new Intent(null, Uri.withAppendedPath(mNotesUri,
                Long.toString(info.id)));
        intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                new ComponentName(this, NotesList.class), null, intent, 0, null);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        AdapterView.AdapterContextMenuInfo info;
        try {
            info = (AdapterView.AdapterContextMenuInfo) item.getMenuInfo();
        } catch (ClassCastException e) {
            Log.e(TAG, "bad menuInfo", e);
            return false;
        }
        Uri noteUri = ContentUris.withAppendedId(mNotesUri, info.id);
        int id = item.getItemId();
        if (id == R.id.context_open) {
            startActivity(new Intent(Intent.ACTION_EDIT, noteUri));
            return true;
        } else if (id == R.id.context_copy) {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newUri(getContentResolver(), "Note", noteUri));
            }
            return true;
        } else if (id == R.id.context_delete) {
            getContentResolver().delete(noteUri, null, null);
            reloadNotes();
            return true;
        }
        return super.onContextItemSelected(item);
    }

    @Override
    protected void onListItemClick(ListView l, View v, int position, long id) {
        Uri uri = ContentUris.withAppendedId(mNotesUri, id);
        String action = getIntent().getAction();
        if (Intent.ACTION_PICK.equals(action) || Intent.ACTION_GET_CONTENT.equals(action)) {
            setResult(RESULT_OK, new Intent().setData(uri));
        } else {
            startActivity(new Intent(Intent.ACTION_EDIT, uri));
        }
    }
}
