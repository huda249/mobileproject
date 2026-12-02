package com.example.photoapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Bundle
import android.os.Build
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
import android.widget.VideoView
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
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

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
    // Label that shows whether a video or voice note is attached
    private lateinit var tvAttachments: TextView
    // Where the camera app saves a video while recording
    private var tempVideoUri: Uri? = null
    // Camera action (photo or video) to run once camera permission is granted
    private var afterCameraPermission: (() -> Unit)? = null
    // Player that previews the attached video before saving
    private lateinit var vvVideoPreview: VideoView
    // Voice note button and the recorder (null when not recording)
    private lateinit var btnRecordAudio: Button
    private var recorder: MediaRecorder? = null
    // Stores the save action while waiting for location permission.
    private var pendingSave: (() -> Unit)? = null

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
            // Run whichever camera action (photo or video) asked for permission
            afterCameraPermission?.invoke()
        } else {
            Toast.makeText(this, "Camera permission is required to take photos", Toast.LENGTH_SHORT).show()
        }
        afterCameraPermission = null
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
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        // Continue saving even if location permission is denied.
        pendingSave?.invoke()
        pendingSave = null
    }

    // 5. VIDEO CAMERA LAUNCHER (records a video with the camera app)
    private val recordVideoLauncher = registerForActivityResult(
        ActivityResultContracts.CaptureVideo()
    ) { success: Boolean ->
        if (success && tempVideoUri != null) {
            selectedVideoUri = tempVideoUri.toString()
            updateAttachmentStatus()
            showVideoPreview()
        } else {
            Toast.makeText(this, "Video recording canceled", Toast.LENGTH_SHORT).show()
        }
    }

    // 6. VIDEO PICKER LAUNCHER (copies the chosen video into app storage)
    private val pickVideoLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedLocalUri = copyUriToInternalStorage(uri, "mp4")
            if (savedLocalUri != null) {
                selectedVideoUri = savedLocalUri.toString()
                updateAttachmentStatus()
                showVideoPreview()
            } else {
                Toast.makeText(this, "Failed to load selected video", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // 7. RUNTIME MICROPHONE PERMISSION LAUNCHER (starts recording once granted)
    private val requestMicPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            toggleRecording()
        } else {
            Toast.makeText(this, "Microphone permission is required to record voice notes", Toast.LENGTH_SHORT).show()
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
        // Video buttons and attachment label
        tvAttachments = findViewById(R.id.tvAttachments)
        val btnRecordVideo = findViewById<Button>(R.id.btnRecordVideo)
        val btnPickVideo = findViewById<Button>(R.id.btnPickVideo)
        vvVideoPreview = findViewById(R.id.vvVideoPreview)
        // Voice note button
        btnRecordAudio = findViewById(R.id.btnRecordAudio)

        loadMemories()

        // TAKE PHOTO (Checks Runtime Permission First)
        btnTakePhoto.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchCamera()
            } else {
                // Take the photo once permission is granted
                afterCameraPermission = { launchCamera() }
                requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        // UPLOAD PHOTO (System Photo Picker requires no storage permission on Android 13+)
        btnUploadPhoto.setOnClickListener {
            uploadPhotoLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        // RECORD VIDEO (Checks Runtime Camera Permission First)
        btnRecordVideo.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchVideoCamera()
            } else {
                // Record the video once permission is granted
                afterCameraPermission = { launchVideoCamera() }
                requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        // PICK VIDEO (System Photo Picker, videos only)
        btnPickVideo.setOnClickListener {
            pickVideoLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
            )
        }

        // VIDEO PREVIEW (tap to play or pause)
        vvVideoPreview.setOnClickListener {
            if (vvVideoPreview.isPlaying) vvVideoPreview.pause() else vvVideoPreview.start()
        }

        // RECORD VOICE NOTE (Checks Runtime Microphone Permission First, tap again to stop)
        btnRecordAudio.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                toggleRecording()
            } else {
                requestMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }

        // OPEN MAP
        btnMap.setOnClickListener {
            startActivity(Intent(this, MapsActivity::class.java))
        }

        // SAVE MEMORY (With Full Input Validation)
        btnSave.setOnClickListener {
            // Stop a voice note that is still recording so it gets saved with this memory
            if (recorder != null) stopRecording()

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
// 3. Save the memory with or without a location.
            btnSave.isEnabled = false

            fun saveMemory(latitude: Double, longitude: Double) {

                // Save all memory information, including media attachments.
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

                    ivMemoryPhoto.setImageResource(
                        android.R.drawable.ic_menu_camera
                    )

                    selectedImageUri = null

                    // Clear the attached video and voice note.
                    selectedVideoUri = null
                    audioPath = null
                    updateAttachmentStatus()

                    // Hide the video preview.
                    vvVideoPreview.stopPlayback()
                    vvVideoPreview.visibility = View.GONE

                    // Refresh the saved memories list.
                    loadMemories()

                } else {
                    Toast.makeText(
                        this,
                        "Failed to save memory",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                btnSave.isEnabled = true
            }

            // Retrieve the device location if permission is available.
            fun saveWithLocation() {

                val fineGranted = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

                val coarseGranted = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

                // Allow memories to be saved without location permission.
                if (!fineGranted && !coarseGranted) {
                    saveMemory(0.0, 0.0)
                    return
                }

                val priority = if (fineGranted) {
                    Priority.PRIORITY_HIGH_ACCURACY
                } else {
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY
                }

                try {
                    val cancellationToken = CancellationTokenSource()

                    // Request the device's current location.
                    fusedLocationClient.getCurrentLocation(
                        priority,
                        cancellationToken.token
                    ).addOnSuccessListener { location ->

                        val latitude = location?.latitude ?: 0.0
                        val longitude = location?.longitude ?: 0.0

                        saveMemory(latitude, longitude)

                    }.addOnFailureListener {

                        // Save without a location if retrieval fails.
                        saveMemory(0.0, 0.0)
                    }

                } catch (e: SecurityException) {
                    saveMemory(0.0, 0.0)
                }
            }

// Check whether location permission has already been granted.
            val hasFineLocation = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            val hasCoarseLocation = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            if (hasFineLocation || hasCoarseLocation) {
                saveWithLocation()
            } else {

                // Continue saving after the user responds to the permission request.
                pendingSave = { saveWithLocation() }

                requestLocationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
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

    // Opens the camera app in video mode and saves the recording to the app's Movies folder
    private fun launchVideoCamera() {
        try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val storageDir = getExternalFilesDir(Environment.DIRECTORY_MOVIES)
            val videoFile = File.createTempFile("VID_${timeStamp}_", ".mp4", storageDir)
            val uri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                videoFile
            )
            tempVideoUri = uri
            recordVideoLauncher.launch(uri)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error creating video file", Toast.LENGTH_SHORT).show()
        }
    }

    // Shows the attached video in the preview player (paused on the first frame)
    private fun showVideoPreview() {
        val videoUri = selectedVideoUri ?: return
        vvVideoPreview.visibility = View.VISIBLE
        vvVideoPreview.setVideoURI(Uri.parse(videoUri))
        vvVideoPreview.setOnPreparedListener { vvVideoPreview.seekTo(1) }
    }

    // Starts recording if idle, stops if already recording
    private fun toggleRecording() {
        if (recorder == null) startRecording() else stopRecording()
    }

    // Records the microphone to an .m4a file in the app's private storage
    private fun startRecording() {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val audioFile = File(filesDir, "voice_${timeStamp}.m4a")
        try {
            recorder = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(this)
            else @Suppress("DEPRECATION") MediaRecorder()).apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(audioFile.absolutePath)
                prepare()
                start()
            }
            audioPath = audioFile.absolutePath
            btnRecordAudio.text = "Stop Recording"
            Toast.makeText(this, "Recording...", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            recorder?.release()
            recorder = null
            Toast.makeText(this, "Could not start recording", Toast.LENGTH_SHORT).show()
        }
    }

    // Stops recording and keeps the file (throws away clips that were too short to save)
    private fun stopRecording() {
        try {
            recorder?.stop()
        } catch (e: RuntimeException) {
            audioPath = null
        }
        recorder?.release()
        recorder = null
        btnRecordAudio.text = "Record Voice Note"
        updateAttachmentStatus()
    }

    // Stop recording if the user leaves the screen or rotates the phone mid-recording
    override fun onStop() {
        super.onStop()
        if (recorder != null) stopRecording()
    }

    // extension lets this copy videos ("mp4") as well as photos ("jpg")
    private fun copyUriToInternalStorage(uri: Uri, extension: String = "jpg"): Uri? {
        return try {
            val inputStream = contentResolver.openInputStream(uri)
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val file = File(filesDir, "uploaded_${timeStamp}.$extension")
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
            // Tapping a memory opens the detail screen to play its video and voice note
            val adapter = MemoryAdapter(memoryList) { memory ->
                startActivity(Intent(this, MemoryDetailActivity::class.java).putExtra("MEMORY_ID", memory.id))
            }
            rvMemories.adapter = adapter
        }
    }

    // Updates the label under the media buttons to show what is attached
    private fun updateAttachmentStatus() {
        val parts = mutableListOf<String>()
        if (selectedVideoUri != null) parts.add("Video attached")
        if (audioPath != null) parts.add("Voice note attached")
        tvAttachments.text = if (parts.isEmpty()) "No video or voice note attached" else parts.joinToString(" | ")
    }

    // SCREEN ROTATION - Burhan

    // 1. Right before the screen flips and restarts, save our photo links so we don't lose them.
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        // Save the link for the photo we picked from the gallery
        outState.putString("SELECTED_IMAGE_URI", selectedImageUri)

        // Save the link for the photo we just took with the camera
        outState.putString("TEMP_CAMERA_URI", tempCameraPhotoUri?.toString())

        // Save the attached video, the video being recorded, and the voice note
        outState.putString("SELECTED_VIDEO_URI", selectedVideoUri)
        outState.putString("TEMP_VIDEO_URI", tempVideoUri?.toString())
        outState.putString("AUDIO_PATH", audioPath)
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

        // Restore the attached video and voice note, then refresh the label and video preview
        selectedVideoUri = savedInstanceState.getString("SELECTED_VIDEO_URI")
        savedInstanceState.getString("TEMP_VIDEO_URI")?.let { tempVideoUri = Uri.parse(it) }
        audioPath = savedInstanceState.getString("AUDIO_PATH")
        updateAttachmentStatus()
        showVideoPreview()
    }
}