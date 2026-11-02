package com.example.photoapp

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Initializes the SQLite Database helper
        dbHelper = DatabaseHelper(this)

        // Login screen views
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val btnSignup = findViewById<Button>(R.id.btnSignup)

        // Login button
        btnLogin.setOnClickListener {
            val email = etEmail.text.toString()
            val password = etPassword.text.toString()

            if (email.isNotEmpty() && password.isNotEmpty()) {
                // Verify's user credentials against the local SQLite database
                val isValidUser = dbHelper.checkUser(email, password)

                if (isValidUser) {
                    // Open the Photo Journal Activity
                    val intent = Intent(this, PhotoJournal::class.java)
                    startActivity(intent)
                    // Closes the login screen so the user can't hit 'back' to return to it
                    finish()
                } else {
                    // Displays an error if local SQLite check fails
                    Toast.makeText(this, "Invalid email or password", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(
                    this,
                    "Please enter email and password",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        // Signup button functionality
        btnSignup.setOnClickListener {
            val email = etEmail.text.toString()
            val password = etPassword.text.toString()

            if (email.isNotEmpty() && password.isNotEmpty()) {
                // Inserts new users into the local SQLite database
                val isInserted = dbHelper.addUser(email, password)

                if (isInserted) {
                    Toast.makeText(this, "Account created locally!", Toast.LENGTH_SHORT).show()
                    // Open the Photo Journal Activity
                    val intent = Intent(this, PhotoJournal::class.java)
                    startActivity(intent)
                    finish()
                } else {
                    // SQLite will return false if the email already exists due to the UNIQUE constraint
                    Toast.makeText(this, "Signup failed. Email might already exist.", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(
                    this,
                    "Please enter email and password",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}