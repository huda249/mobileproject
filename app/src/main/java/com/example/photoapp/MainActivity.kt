package com.example.photoapp

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.ListView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var ivMemoryPhoto: ImageView
    private var selectedImageUri: String? = null

    // 1. Camera Launcher (Take Photo)
    private val takePhotoLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val imageBitmap = result.data?.extras?.get("data") as? Bitmap
            if (imageBitmap != null) {
                ivMemoryPhoto.setImageBitmap(imageBitmap)
                selectedImageUri = "camera_captured_temp"
            }
        }
    }

    // 2. Gallery Launcher (Upload Photo from Device)
    private val uploadPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            ivMemoryPhoto.setImageURI(uri)
            selectedImageUri = uri.toString()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = DatabaseHelper(this)

        // View References
        val authLayout = findViewById<View>(R.id.authLayout)
        val journalLayout = findViewById<View>(R.id.journalLayout)

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        val etTitle = findViewById<EditText>(R.id.etTitle)
        val etDesc = findViewById<EditText>(R.id.etDesc)
        val btnSave = findViewById<Button>(R.id.btnSave)
        val lvMemories = findViewById<ListView>(R.id.lvMemories)

        ivMemoryPhoto = findViewById(R.id.ivMemoryPhoto)
        val btnTakePhoto = findViewById<Button>(R.id.btnTakePhoto)
        val btnUploadPhoto = findViewById<Button>(R.id.btnUploadPhoto)

        // Take photo with Camera
        btnTakePhoto.setOnClickListener {
            val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            takePhotoLauncher.launch(cameraIntent)
        }

        // Upload photo from Gallery
        btnUploadPhoto.setOnClickListener {
            uploadPhotoLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        // Login Authentication check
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

        // Save Entry to SQLite Database
        btnSave.setOnClickListener {
            val title = etTitle.text.toString()
            val desc = etDesc.text.toString()

            if (title.isNotEmpty() && desc.isNotEmpty()) {
                val inserted = dbHelper.addMemory(title, desc, selectedImageUri)
                if (inserted) {
                    Toast.makeText(this, "Memory Saved!", Toast.LENGTH_SHORT).show()
                    etTitle.text.clear()
                    etDesc.text.clear()
                    ivMemoryPhoto.setImageResource(android.R.drawable.ic_menu_camera)
                    selectedImageUri = null
                    loadMemories(lvMemories)
                }
            } else {
                Toast.makeText(this, "Please fill out all fields", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadMemories(listView: ListView) {
        val memoryList = dbHelper.getAllMemories()
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, memoryList)
        listView.adapter = adapter
    }
}