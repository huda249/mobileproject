package com.example.photoapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.widget.Toast
import android.view.View
import android.widget.TextView
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PhotoJournal : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var ivMemoryPhoto: ImageView
    private lateinit var rvMemories: RecyclerView
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private lateinit var tvEmptyState: TextView
    private var selectedImageUri: String? = null
    private var tempCameraPhotoUri: Uri? = null
    // Attached video and voice note for the memory being created
    private var selectedVideoUri: String? = null
    private var audioPath: String? = null

    // 1. FULL-RESOLUTION CAMERA LAUNCHER
    private val takePhotoLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success && tempCameraPhotoUri != null) {
            ivMemoryPhoto.setImageURI(tempCameraPhotoUri)
            selectedImageUri = tempCameraPhotoUri.toString()
        } else {
            Toast.makeText(this, "Photo capture canceled", Toast.LENGTH_SHORT).show()
        }
    }

    // 2. RUNTIME CAMERA PERMISSION LAUNCHER
    private val requestCameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            launchCamera()
        } else {
            Toast.makeText(this, "Camera permission is required to take photos", Toast.LENGTH_SHORT).show()
        }
    }

    // 3. GALLERY PICKER LAUNCHER (With permanent internal copy)
    private val uploadPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedLocalUri = copyUriToInternalStorage(uri)
            if (savedLocalUri != null) {
                ivMemoryPhoto.setImageURI(savedLocalUri)
                selectedImageUri = savedLocalUri.toString()
            } else {
                Toast.makeText(this, "Failed to load selected image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // 4. RUNTIME LOCATION PERMISSION LAUNCHER
    private val requestLocationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Toast.makeText(this, "Location granted! Tap Save Entry again.", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Location permission denied. Saving with default coordinates (0.0, 0.0).", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_photo_journal)

        dbHelper = DatabaseHelper(this)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val etTitle = findViewById<EditText>(R.id.etTitle)
        val etDesc = findViewById<EditText>(R.id.etDesc)
        val btnSave = findViewById<Button>(R.id.btnSave)
        rvMemories = findViewById(R.id.rvMemories)
        rvMemories.layoutManager = LinearLayoutManager(this)
        tvEmptyState = findViewById(R.id.tvEmptyState)
        ivMemoryPhoto = findViewById(R.id.ivMemoryPhoto)
        val btnTakePhoto = findViewById<Button>(R.id.btnTakePhoto)
        val btnUploadPhoto = findViewById<Button>(R.id.btnUploadPhoto)
        val btnMap = findViewById<Button>(R.id.btnMap)

        loadMemories()

        // TAKE PHOTO (Checks Runtime Permission First)
        btnTakePhoto.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchCamera()
            } else {
                requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        // UPLOAD PHOTO (System Photo Picker requires no storage permission on Android 13+)
        btnUploadPhoto.setOnClickListener {
            uploadPhotoLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        // OPEN MAP
        btnMap.setOnClickListener {
            startActivity(Intent(this, MapsActivity::class.java))
        }

        // SAVE MEMORY (With Full Input Validation)
        btnSave.setOnClickListener {
            val title = etTitle.text.toString().trim()
            val desc = etDesc.text.toString().trim()

            // 1. Validate Title
            if (title.isEmpty()) {
                etTitle.error = "Memory title is required"
                etTitle.requestFocus()
                return@setOnClickListener
            }
            if (title.length < 2) {
                etTitle.error = "Title must be at least 2 characters"
                etTitle.requestFocus()
                return@setOnClickListener
            }

            // 2. Validate Description
            if (desc.isEmpty()) {
                etDesc.error = "Description is required"
                etDesc.requestFocus()
                return@setOnClickListener
            }

            // 3. Validate Location Permission
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                requestLocationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                return@setOnClickListener
            }

            try {
                fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                    val latitude = location?.latitude ?: 0.0
                    val longitude = location?.longitude ?: 0.0

                    val inserted = dbHelper.addMemory(
                        title,
                        desc,
                        selectedImageUri,
                        selectedVideoUri,
                        audioPath,
                        latitude,
                        longitude
                    )

                    if (inserted) {
                        Toast.makeText(this, "Memory Saved!", Toast.LENGTH_SHORT).show()
                        etTitle.text.clear()
                        etDesc.text.clear()
                        etTitle.error = null
                        etDesc.error = null
                        ivMemoryPhoto.setImageResource(android.R.drawable.ic_menu_camera)
                        selectedImageUri = null
                        // Clear the attached video and voice note for the next memory
                        selectedVideoUri = null
                        audioPath = null
                        loadMemories()
                    } else {
                        Toast.makeText(this, "Failed to save memory", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: SecurityException) {
                e.printStackTrace()
            }
        }
    }

    private fun launchCamera() {
        val photoFile = createImageFile()
        if (photoFile != null) {
            val uri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                photoFile
            )
            tempCameraPhotoUri = uri
            takePhotoLauncher.launch(uri)
        } else {
            Toast.makeText(this, "Error creating image file", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createImageFile(): File? {
        return try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
            File.createTempFile("JPEG_${timeStamp}_", ".jpg", storageDir)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun copyUriToInternalStorage(uri: Uri): Uri? {
        return try {
            val inputStream = contentResolver.openInputStream(uri)
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val file = File(filesDir, "uploaded_${timeStamp}.jpg")
            val outputStream = FileOutputStream(file)

            inputStream?.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(file)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun loadMemories() {
        val memoryList = dbHelper.getAllMemories()
        if (memoryList.isEmpty()) {
            rvMemories.visibility = View.GONE
            tvEmptyState.visibility = View.VISIBLE
        } else {
            rvMemories.visibility = View.VISIBLE
            tvEmptyState.visibility = View.GONE
            val adapter = MemoryAdapter(memoryList)
            rvMemories.adapter = adapter
        }
    }

    // SCREEN ROTATION - Burhan

    // 1. Right before the screen flips and restarts, save our photo links so we don't lose them.
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        // Save the link for the photo we picked from the gallery
        outState.putString("SELECTED_IMAGE_URI", selectedImageUri)

        // Save the link for the photo we just took with the camera
        outState.putString("TEMP_CAMERA_URI", tempCameraPhotoUri?.toString())
    }

    // 2. When the screen wakes back up after flipping, get our saved links back.
    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)

        // Grab the saved text links from the bundle
        selectedImageUri = savedInstanceState.getString("SELECTED_IMAGE_URI")
        val tempCameraStr = savedInstanceState.getString("TEMP_CAMERA_URI")

        // If we saved a camera photo, turn the text back into a real Android link (URI)
        if (tempCameraStr != null) {
            tempCameraPhotoUri = Uri.parse(tempCameraStr)
        }

        // If we have a photo link, put the picture back into the image box on the screen!
        selectedImageUri?.let {
            ivMemoryPhoto.setImageURI(Uri.parse(it))
        }
    }
}