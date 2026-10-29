package com.example.photoapp

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "journal.db"
        private const val DATABASE_VERSION = 2
        private const val TABLE_MEMORIES = "memories"
        private const val KEY_ID = "id"
        private const val KEY_TITLE = "title"
        private const val KEY_DESC = "description"
        private const val KEY_IMAGE_URI = "image_uri"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = ("CREATE TABLE " + TABLE_MEMORIES + " (" +
                "$KEY_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "$KEY_TITLE TEXT, " +
                "$KEY_DESC TEXT, " +
                "$KEY_IMAGE_URI TEXT)")
        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_MEMORIES")
        onCreate(db)
    }

    // Insert new memory record with optional image URI string
    fun addMemory(title: String, description: String, imageUri: String?): Boolean {
        val db = this.writableDatabase
        val cv = ContentValues().apply {
            put(KEY_TITLE, title)
            put(KEY_DESC, description)
            put(KEY_IMAGE_URI, imageUri ?: "")
        }
        val result = db.insert(TABLE_MEMORIES, null, cv)
        return result != -1L
    }

    // Fetch all memory records formatted for the list view
    fun getAllMemories(): ArrayList<String> {
        val list = ArrayList<String>()
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_MEMORIES ORDER BY $KEY_ID DESC", null)

        if (cursor.moveToFirst()) {
            do {
                val title = cursor.getString(cursor.getColumnIndexOrThrow(KEY_TITLE))
                val desc = cursor.getString(cursor.getColumnIndexOrThrow(KEY_DESC))
                val hasPhoto = if (cursor.getString(cursor.getColumnIndexOrThrow(KEY_IMAGE_URI)).isNotEmpty()) " 📷" else ""
                list.add("$title$hasPhoto\n$desc")
            } while (cursor.moveToNext())
        }
        cursor.close()
        return list
    }
}