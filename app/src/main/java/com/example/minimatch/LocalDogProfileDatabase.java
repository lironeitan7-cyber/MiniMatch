package com.example.minimatch;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.HashMap;
import java.util.Map;

/** Local SQLite cache for the signed-in owner's dog profile. */
public final class LocalDogProfileDatabase extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "minimatch_local.db";
    private static final int DATABASE_VERSION = 1;
    private static final String TABLE = "dog_profiles";

    public LocalDogProfileDatabase(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase database) {
        database.execSQL("CREATE TABLE " + TABLE + " ("
                + "uid TEXT PRIMARY KEY NOT NULL,"
                + "dogName TEXT, dogAge TEXT, breed TEXT, city TEXT, size TEXT,"
                + "energy TEXT, personality TEXT, playStyle TEXT, dogGender TEXT,"
                + "socialWith TEXT, vaccinationStatus TEXT, sterilizationStatus TEXT,"
                + "onlyVaccinatedMatches INTEGER NOT NULL DEFAULT 0,"
                + "onlySterilizedMatches INTEGER NOT NULL DEFAULT 0,"
                + "seekingBreeding INTEGER NOT NULL DEFAULT 0, about TEXT, imageUrl TEXT,"
                + "pedigreeDocumentUrl TEXT, geneticDocumentUrl TEXT, veterinaryDocumentUrl TEXT,"
                + "updatedAt INTEGER NOT NULL) ");
    }

    @Override
    public void onUpgrade(SQLiteDatabase database, int oldVersion, int newVersion) {
        database.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(database);
    }

    public void saveProfile(String uid, Map<String, Object> profile) {
        if (uid == null || uid.trim().isEmpty() || profile == null) return;
        ContentValues values = new ContentValues();
        values.put("uid", uid);
        putText(values, profile, "dogName");
        putText(values, profile, "dogAge");
        putText(values, profile, "breed");
        putText(values, profile, "city");
        putText(values, profile, "size");
        putText(values, profile, "energy");
        putText(values, profile, "personality");
        putText(values, profile, "playStyle");
        putText(values, profile, "dogGender");
        putText(values, profile, "socialWith");
        putText(values, profile, "vaccinationStatus");
        putText(values, profile, "sterilizationStatus");
        putText(values, profile, "about");
        putText(values, profile, "imageUrl");
        putText(values, profile, "pedigreeDocumentUrl");
        putText(values, profile, "geneticDocumentUrl");
        putText(values, profile, "veterinaryDocumentUrl");
        values.put("onlyVaccinatedMatches", bool(profile, "onlyVaccinatedMatches") ? 1 : 0);
        values.put("onlySterilizedMatches", bool(profile, "onlySterilizedMatches") ? 1 : 0);
        values.put("seekingBreeding", bool(profile, "seekingBreeding")
                || bool(profile, "breedingMode") ? 1 : 0);
        values.put("updatedAt", System.currentTimeMillis());

        SQLiteDatabase database = getWritableDatabase();
        database.insertWithOnConflict(TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE);
        database.close();
    }

    public Map<String, Object> readProfile(String uid) {
        if (uid == null || uid.trim().isEmpty()) return null;
        SQLiteDatabase database = getReadableDatabase();
        try (Cursor cursor = database.query(TABLE, null, "uid = ?",
                new String[]{uid}, null, null, null, "1")) {
            if (!cursor.moveToFirst()) return null;
            Map<String, Object> profile = new HashMap<>();
            String[] textFields = {"dogName", "dogAge", "breed", "city", "size", "energy",
                    "personality", "playStyle", "dogGender", "socialWith", "vaccinationStatus",
                    "sterilizationStatus", "about", "imageUrl", "pedigreeDocumentUrl",
                    "geneticDocumentUrl", "veterinaryDocumentUrl"};
            for (String field : textFields) {
                String value = cursor.getString(cursor.getColumnIndexOrThrow(field));
                if (value != null) profile.put(field, value);
            }
            profile.put("onlyVaccinatedMatches", cursor.getInt(
                    cursor.getColumnIndexOrThrow("onlyVaccinatedMatches")) != 0);
            profile.put("onlySterilizedMatches", cursor.getInt(
                    cursor.getColumnIndexOrThrow("onlySterilizedMatches")) != 0);
            profile.put("seekingBreeding", cursor.getInt(
                    cursor.getColumnIndexOrThrow("seekingBreeding")) != 0);
            return profile;
        } finally {
            database.close();
        }
    }

    private static void putText(ContentValues values, Map<String, Object> source, String key) {
        Object value = source.get(key);
        if (value == null || value instanceof com.google.firebase.firestore.FieldValue) return;
        values.put(key, String.valueOf(value));
    }

    private static boolean bool(Map<String, Object> source, String key) {
        return Boolean.TRUE.equals(source.get(key));
    }
}
