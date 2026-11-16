package com.example.photoapp

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = DatabaseHelper(this)

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val btnSignup = findViewById<Button>(R.id.btnSignup)

        // LOGIN BUTTON
        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()

            if (!validateAuthInputs(etEmail, etPassword, email, password, isSignup = false)) {
                return@setOnClickListener
            }

            val isValidUser = dbHelper.checkUser(email, password)
            if (isValidUser) {
                startActivity(Intent(this, PhotoJournal::class.java))
                finish()
            } else {
                etPassword.error = "Invalid email or password"
                etPassword.requestFocus()
            }
        }

        // SIGNUP BUTTON
        btnSignup.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()

            if (!validateAuthInputs(etEmail, etPassword, email, password, isSignup = true)) {
                return@setOnClickListener
            }

            val isInserted = dbHelper.addUser(email, password)
            if (isInserted) {
                Toast.makeText(this, "Account created locally!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, PhotoJournal::class.java))
                finish()
            } else {
                etEmail.error = "An account with this email already exists"
                etEmail.requestFocus()
            }
        }
    }

    private fun validateAuthInputs(
        etEmail: EditText,
        etPassword: EditText,
        email: String,
        password: String,
        isSignup: Boolean
    ): Boolean {
        if (email.isEmpty()) {
            etEmail.error = "Email is required"
            etEmail.requestFocus()
            return false
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Enter a valid email address"
            etEmail.requestFocus()
            return false
        }

        if (password.isEmpty()) {
            etPassword.error = "Password is required"
            etPassword.requestFocus()
            return false
        }

        if (isSignup && password.length < 4) {
            etPassword.error = "Password must be at least 4 characters"
            etPassword.requestFocus()
            return false
        }

        return true
    }
}