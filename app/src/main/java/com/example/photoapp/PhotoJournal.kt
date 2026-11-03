package com.example.photoapp

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.ListView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.LocationServices

class PhotoJournal : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var ivMemoryPhoto: ImageView
    private lateinit var lvMemories: ListView
    private lateinit var fusedLocationClient: com.google.android.gms.location.FusedLocationProviderClient

    private var selectedImageUri: String? = null


    // CAMERA
    // Opens camera and receives the photo that was taken
    private val takePhotoLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->

        if (result.resultCode == RESULT_OK) {

            val imageBitmap =
                result.data?.extras?.get("data") as? Bitmap

            if (imageBitmap != null) {

                ivMemoryPhoto.setImageBitmap(imageBitmap)

                selectedImageUri = "camera_captured_temp"
            }
        }
    }


    // GALLERY
    // Allows user to select an image from their device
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

        // IMPORTANT:
        // This is now the Photo Journal XML
        setContentView(R.layout.activity_photo_journal)


        // Connect to SQLite database
        dbHelper = DatabaseHelper(this)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)


        // -------------------------
        // FIND VIEWS
        // -------------------------

        val etTitle =
            findViewById<EditText>(R.id.etTitle)

        val etDesc =
            findViewById<EditText>(R.id.etDesc)

        val btnSave =
            findViewById<Button>(R.id.btnSave)

        lvMemories =
            findViewById(R.id.lvMemories)

        ivMemoryPhoto =
            findViewById(R.id.ivMemoryPhoto)

        val btnTakePhoto =
            findViewById<Button>(R.id.btnTakePhoto)

        val btnUploadPhoto =
            findViewById<Button>(R.id.btnUploadPhoto)

        val btnMap =
            findViewById<Button>(R.id.btnMap)


        // -------------------------
        // LOAD EXISTING MEMORIES
        // -------------------------

        loadMemories()


        // -------------------------
        // TAKE PHOTO
        // -------------------------

        btnTakePhoto.setOnClickListener {

            val cameraIntent =
                Intent(MediaStore.ACTION_IMAGE_CAPTURE)

            takePhotoLauncher.launch(cameraIntent)
        }


        // -------------------------
        // UPLOAD PHOTO
        // -------------------------

        btnUploadPhoto.setOnClickListener {

            uploadPhotoLauncher.launch(

                PickVisualMediaRequest(
                    ActivityResultContracts
                        .PickVisualMedia
                        .ImageOnly
                )
            )
        }

        // -------------------------
        // OPEN MAP
        // -------------------------

        btnMap.setOnClickListener {
            val intent = Intent(this, MapsActivity::class.java)
            startActivity(intent)
        }

        // -------------------------
        // SAVE MEMORY
        // -------------------------

        btnSave.setOnClickListener {

            val title = etTitle.text.toString()
            val desc = etDesc.text.toString()

            if (title.isNotEmpty() && desc.isNotEmpty()) {

                if (ActivityCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_FINE_LOCATION
                    ) != PackageManager.PERMISSION_GRANTED
                ) {

                    ActivityCompat.requestPermissions(
                        this,
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                        100
                    )

                    return@setOnClickListener
                }

                fusedLocationClient.lastLocation.addOnSuccessListener { location ->

                    if (location != null) {

                        val latitude = location.latitude
                        val longitude = location.longitude

                        val inserted = dbHelper.addMemory(
                            title,
                            desc,
                            selectedImageUri,
                            latitude,
                            longitude
                        )

                        if (inserted) {

                            Toast.makeText(
                                this,
                                "Memory Saved!",
                                Toast.LENGTH_SHORT
                            ).show()

                            etTitle.text.clear()
                            etDesc.text.clear()

                            ivMemoryPhoto.setImageResource(
                                android.R.drawable.ic_menu_camera
                            )

                            selectedImageUri = null

                            loadMemories()

                        } else {

                            Toast.makeText(
                                this,
                                "Failed to save memory",
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                    } else {

                        Toast.makeText(
                            this,
                            "Location not available",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

            } else {

                Toast.makeText(
                    this,
                    "Please fill out all fields",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }


    // -------------------------
    // LOAD MEMORIES FROM DATABASE
    // -------------------------

    private fun loadMemories() {

        val memoryList =
            dbHelper.getAllMemories()

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            memoryList
        )

        lvMemories.adapter = adapter
    }
}