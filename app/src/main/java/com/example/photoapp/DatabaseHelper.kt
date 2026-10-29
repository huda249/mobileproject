package com.example.photoapp

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "journal.db"
        private const val DATABASE_VERSION = 1
        private const val TABLE_MEMORIES = "memories"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = ("CREATE TABLE " + TABLE_MEMORIES + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "title TEXT, " +
                "description TEXT)")
        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_MEMORIES")
        onCreate(db)
    }

    // Insert new memory record
    fun addMemory(title: String, description: String): Boolean {
        val db = this.writableDatabase
        val cv = ContentValues().apply {
            put("title", title)
            put("description", description)
        }
        val result = db.insert(TABLE_MEMORIES, null, cv)
        return result != -1L
    }

    // Fetch all memory records
    fun getAllMemories(): ArrayList<String> {
        val list = ArrayList<String>()
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_MEMORIES", null)

        if (cursor.moveToFirst()) {
            do {
                val title = cursor.getString(1)
                val desc = cursor.getString(2)
                list.add("$title: $desc")
            } while (cursor.moveToNext())
        }
        cursor.close()
        return list
    }
}