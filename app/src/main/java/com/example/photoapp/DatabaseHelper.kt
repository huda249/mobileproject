package com.example.photoapp

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "journal.db"
        private const val DATABASE_VERSION = 5

        private const val TABLE_MEMORIES = "memories"
        private const val KEY_ID = "id"
        private const val KEY_TITLE = "title"
        private const val KEY_DESC = "description"
        private const val KEY_IMAGE_URI = "image_uri"
        private const val KEY_LATITUDE = "latitude"
        private const val KEY_LONGITUDE = "longitude"
        // Columns for the attached video and voice note
        private const val KEY_VIDEO_URI = "video_uri"
        private const val KEY_AUDIO_PATH = "audio_path"

        // Constants for the new users table
        private const val TABLE_USERS = "users"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_EMAIL = "email"
        private const val KEY_PASSWORD = "password"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createMemoriesTable = ("CREATE TABLE " + TABLE_MEMORIES + " (" +
                "$KEY_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "$KEY_TITLE TEXT, " +
                "$KEY_DESC TEXT, " +
                "$KEY_IMAGE_URI TEXT, "+
                "$KEY_LATITUDE REAL, " +
                "$KEY_LONGITUDE REAL, " +
                // Video URI and voice note file path
                "$KEY_VIDEO_URI TEXT, " +
                "$KEY_AUDIO_PATH TEXT)")
        db.execSQL(createMemoriesTable)

        // Execute the SQL command to create the users table for authentication
        val createUsersTable = ("CREATE TABLE " + TABLE_USERS + " (" +
                "$KEY_USER_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                // The UNIQUE constraint ensures no two accounts can register with the same email
                "$KEY_EMAIL TEXT UNIQUE, " +
                "$KEY_PASSWORD TEXT)")
        db.execSQL(createUsersTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_MEMORIES")
        // Drop the users table if upgrading
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
        onCreate(db)
    }

    // Insert new memory record with optional image URI string
    fun addMemory(
        title: String,
        description: String,
        imageUri: String?,
        // Optional video URI and voice note path (null if not attached)
        videoUri: String?,
        audioPath: String?,
        latitude: Double,
        longitude: Double
    ): Boolean {        val db = this.writableDatabase
        val cv = ContentValues().apply {
            put(KEY_TITLE, title)
            put(KEY_DESC, description)
            put(KEY_IMAGE_URI, imageUri ?: "")
            // Save video and voice note (empty string if not attached)
            put(KEY_VIDEO_URI, videoUri ?: "")
            put(KEY_AUDIO_PATH, audioPath ?: "")
            put(KEY_LATITUDE, latitude)
            put(KEY_LONGITUDE, longitude)
        }
        val result = db.insert(TABLE_MEMORIES, null, cv)
        return result != -1L
    }

    // Fetch all memory records formatted for the list view
    fun getAllMemories(): ArrayList<Memory> {
        val list = ArrayList<Memory>()
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_MEMORIES ORDER BY $KEY_ID DESC", null)

        if (cursor.moveToFirst()) {
            do {
                val id = cursor.getInt(
                    cursor.getColumnIndexOrThrow(KEY_ID)
                )

                val title = cursor.getString(
                    cursor.getColumnIndexOrThrow(KEY_TITLE)
                )

                val description = cursor.getString(
                    cursor.getColumnIndexOrThrow(KEY_DESC)
                )

                val imageUri = cursor.getString(
                    cursor.getColumnIndexOrThrow(KEY_IMAGE_URI)
                )

                // Read the attached video and voice note
                val videoUri = cursor.getString(
                    cursor.getColumnIndexOrThrow(KEY_VIDEO_URI)
                )

                val audioPath = cursor.getString(
                    cursor.getColumnIndexOrThrow(KEY_AUDIO_PATH)
                )

                val latitude = cursor.getDouble(
                    cursor.getColumnIndexOrThrow(KEY_LATITUDE)
                )

                val longitude = cursor.getDouble(
                    cursor.getColumnIndexOrThrow(KEY_LONGITUDE)
                )

                val memory = Memory(
                    id = id,
                    title = title,
                    description = description,
                    imageUri = imageUri,
                    videoUri = videoUri,
                    audioPath = audioPath,
                    latitude = latitude,
                    longitude = longitude
                )

                list.add(memory)

            } while (cursor.moveToNext())
        }
        cursor.close()
        return list
    }
    fun getMemoryLocations(): ArrayList<String> {
        val locations = ArrayList<String>()
        val db = this.readableDatabase

        val cursor = db.rawQuery(
            "SELECT $KEY_TITLE, $KEY_LATITUDE, $KEY_LONGITUDE FROM $TABLE_MEMORIES",
            null
        )

        if (cursor.moveToFirst()) {
            do {
                val title = cursor.getString(
                    cursor.getColumnIndexOrThrow(KEY_TITLE)
                )

                val latitude = cursor.getDouble(
                    cursor.getColumnIndexOrThrow(KEY_LATITUDE)
                )

                val longitude = cursor.getDouble(
                    cursor.getColumnIndexOrThrow(KEY_LONGITUDE)
                )

                locations.add("$title,$latitude,$longitude")

            } while (cursor.moveToNext())
        }

        cursor.close()
        return locations
    }

    // Fetch a single memory by its ID (used by the memory detail screen to play video and audio)
    fun getMemoryById(id: Int): Memory? {
        val db = this.readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE_MEMORIES WHERE $KEY_ID = ?",
            arrayOf(id.toString())
        )

        var memory: Memory? = null

        if (cursor.moveToFirst()) {
            memory = Memory(
                id = cursor.getInt(cursor.getColumnIndexOrThrow(KEY_ID)),
                title = cursor.getString(cursor.getColumnIndexOrThrow(KEY_TITLE)),
                description = cursor.getString(cursor.getColumnIndexOrThrow(KEY_DESC)),
                imageUri = cursor.getString(cursor.getColumnIndexOrThrow(KEY_IMAGE_URI)),
                videoUri = cursor.getString(cursor.getColumnIndexOrThrow(KEY_VIDEO_URI)),
                audioPath = cursor.getString(cursor.getColumnIndexOrThrow(KEY_AUDIO_PATH)),
                latitude = cursor.getDouble(cursor.getColumnIndexOrThrow(KEY_LATITUDE)),
                longitude = cursor.getDouble(cursor.getColumnIndexOrThrow(KEY_LONGITUDE))
            )
        }

        cursor.close()
        return memory
    }

    // Insert a new user into the database (Signup functionality)
    fun addUser(email: String, password: String): Boolean {
        val db = this.writableDatabase
        val cv = ContentValues().apply {
            put(KEY_EMAIL, email)
            put(KEY_PASSWORD, password)
        }
        // Returns -1 if there is an error (e.g., trying to use an email that already exists)
        val result = db.insert(TABLE_USERS, null, cv)
        return result != -1L
    }

    // Check if a user's credentials match the database (Login functionality)
    fun checkUser(email: String, password: String): Boolean {
        val db = this.readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE_USERS WHERE $KEY_EMAIL = ? AND $KEY_PASSWORD = ?",
            arrayOf(email, password)
        )
        val count = cursor.count
        cursor.close()
        // If the query returns a count greater than 0, the credentials match
        return count > 0
    }
}

