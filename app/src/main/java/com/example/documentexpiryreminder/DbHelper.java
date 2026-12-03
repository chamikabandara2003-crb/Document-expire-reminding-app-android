package com.example.documentexpiryreminder;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DbHelper extends SQLiteOpenHelper {

    public DbHelper(Context context) {
        super(context, "documents.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE documents ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL, "
                + "category TEXT NOT NULL, "
                + "issue_date TEXT NOT NULL, "
                + "expiry_date TEXT NOT NULL)");
        db.execSQL("CREATE TABLE settings ("
                + "setting_key TEXT PRIMARY KEY, "
                + "setting_value TEXT NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS documents");
        db.execSQL("DROP TABLE IF EXISTS settings");
        onCreate(db);
    }

    private ContentValues toValues(Document doc) {
        ContentValues values = new ContentValues();
        values.put("name", doc.getName());
        values.put("category", doc.getCategory());
        values.put("issue_date", doc.getIssueDate());
        values.put("expiry_date", doc.getExpiryDate());
        return values;
    }

    private Document fromCursor(Cursor c) {
        return new Document(
                c.getLong(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("name")),
                c.getString(c.getColumnIndexOrThrow("category")),
                c.getString(c.getColumnIndexOrThrow("issue_date")),
                c.getString(c.getColumnIndexOrThrow("expiry_date")));
    }

    public long addDocument(Document doc) {
        return getWritableDatabase().insert("documents", null, toValues(doc));
    }

    public void updateDocument(Document doc) {
        getWritableDatabase().update("documents", toValues(doc), "id = ?",
                new String[]{String.valueOf(doc.getId())});
    }

    public void deleteDocument(long id) {
        getWritableDatabase().delete("documents", "id = ?", new String[]{String.valueOf(id)});
    }

    public List<Document> getAllDocuments() {
        List<Document> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query("documents", null, null, null, null, null,
                "expiry_date ASC")) {
            while (c.moveToNext()) {
                list.add(fromCursor(c));
            }
        }
        return list;
    }

    public Document getDocument(long id) {
        try (Cursor c = getReadableDatabase().query("documents", null, "id = ?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            if (c.moveToFirst()) {
                return fromCursor(c);
            }
        }
        return null;
    }

    public String getSetting(String key, String defaultValue) {
        try (Cursor c = getReadableDatabase().query("settings", new String[]{"setting_value"},
                "setting_key = ?", new String[]{key}, null, null, null)) {
            if (c.moveToFirst()) {
                return c.getString(0);
            }
        }
        return defaultValue;
    }

    public void setSetting(String key, String value) {
        ContentValues values = new ContentValues();
        values.put("setting_key", key);
        values.put("setting_value", value);
        getWritableDatabase().insertWithOnConflict("settings", null, values,
                SQLiteDatabase.CONFLICT_REPLACE);
    }
}