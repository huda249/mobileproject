package com.example.photoapp

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = DatabaseHelper(this)

        // UI View References
        val authLayout = findViewById<View>(R.id.authLayout)
        val journalLayout = findViewById<View>(R.id.journalLayout)

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        val etTitle = findViewById<EditText>(R.id.etTitle)
        val etDesc = findViewById<EditText>(R.id.etDesc)
        val btnSave = findViewById<Button>(R.id.btnSave)
        val lvMemories = findViewById<ListView>(R.id.lvMemories)

        // 1. Authentication Check
        btnLogin.setOnClickListener {
            val email = etEmail.text.toString()
            val password = etPassword.text.toString()

            if (email.isNotEmpty() && password.isNotEmpty()) {
                authLayout.visibility = View.GONE
                journalLayout.visibility = View.VISIBLE
                loadMemories(lvMemories)
            } else {
                Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show()
            }
        }

        // 2. Save Memory to SQLite
        btnSave.setOnClickListener {
            val title = etTitle.text.toString()
            val desc = etDesc.text.toString()

            if (title.isNotEmpty() && desc.isNotEmpty()) {
                val inserted = dbHelper.addMemory(title, desc)
                if (inserted) {
                    Toast.makeText(this, "Saved!", Toast.LENGTH_SHORT).show()
                    etTitle.text.clear()
                    etDesc.text.clear()
                    loadMemories(lvMemories)
                }
            } else {
                Toast.makeText(this, "Fill out all fields", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadMemories(listView: ListView) {
        val memoryList = dbHelper.getAllMemories()
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, memoryList)
        listView.adapter = adapter
    }
}