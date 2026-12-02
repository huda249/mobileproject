package com.example.photoapp

import android.location.Geocoder
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.MediaController
import android.widget.TextView
import android.widget.Toast
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

/**
 * Shows one saved memory: photo, title, location, description,
 * and plays its attached video and voice note.
 */
class MemoryDetailActivity : AppCompatActivity() {

    // Plays the voice note (null when nothing is playing)
    private var player: MediaPlayer? = null
    private lateinit var btnPlayAudio: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_memory_detail)

        // Load the memory that was tapped
        val memoryId = intent.getIntExtra("MEMORY_ID", -1)
        val memory = DatabaseHelper(this).getMemoryById(memoryId)

        if (memory == null) {
            Toast.makeText(this, "Memory not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // TEXT
        findViewById<TextView>(R.id.tvDetailTitle).text = memory.title
        findViewById<TextView>(R.id.tvDetailDescription).text = memory.description

        // Display a readable location instead of raw GPS coordinates.
        val locationText = findViewById<TextView>(R.id.tvDetailLocation)

        displayLocation(
            memory.latitude,
            memory.longitude,
            locationText
        )

        // PHOTO (hide the box if there's no photo)
        val ivPhoto = findViewById<ImageView>(R.id.ivDetailPhoto)

        if (memory.imageUri.isNullOrEmpty()) {
            ivPhoto.visibility = View.GONE
        } else {
            ivPhoto.setImageURI(Uri.parse(memory.imageUri))
        }

        // VIDEO (show the player with play/pause/seek controls)
        if (!memory.videoUri.isNullOrEmpty()) {
            val videoView = findViewById<VideoView>(R.id.vvDetailVideo)
            findViewById<TextView>(R.id.tvVideoLabel).visibility = View.VISIBLE
            videoView.visibility = View.VISIBLE

            val controller = MediaController(this)
            controller.setAnchorView(videoView)
            videoView.setMediaController(controller)
            videoView.setVideoURI(Uri.parse(memory.videoUri))

            // Show the first frame instead of a black box
            videoView.setOnPreparedListener { videoView.seekTo(1) }
        }

        // VOICE NOTE (show the play button)
        btnPlayAudio = findViewById(R.id.btnPlayAudio)
        val audioPath = memory.audioPath

        if (!audioPath.isNullOrEmpty()) {
            btnPlayAudio.visibility = View.VISIBLE
            btnPlayAudio.setOnClickListener { toggleAudio(audioPath) }
        }
    }

    // Converts GPS coordinates into a readable location name.
    @Suppress("DEPRECATION")
    private fun displayLocation(
        latitude: Double,
        longitude: Double,
        locationText: TextView
    ) {

        // Check if the memory was saved without a valid location.
        if ((latitude == 0.0 && longitude == 0.0) ||
            latitude !in -90.0..90.0 ||
            longitude !in -180.0..180.0
        ) {
            locationText.text = "Location unavailable"
            return
        }

        // Use GPS coordinates if geocoding is unavailable.
        val fallbackLocation = String.format(
            Locale.getDefault(),
            "Saved at %.4f, %.4f",
            latitude,
            longitude
        )

        locationText.text = fallbackLocation

        // Check whether the device supports geocoding.
        if (!Geocoder.isPresent()) {
            return
        }

        // Run geocoding in the background so the app does not freeze.
        Thread {
            try {
                val geocoder = Geocoder(this, Locale.getDefault())

                // Find an address using the saved GPS coordinates.
                val addresses = geocoder.getFromLocation(
                    latitude,
                    longitude,
                    1
                )

                val address = addresses?.firstOrNull()

                // Combine the city, province and country.
                val locationName = listOfNotNull(
                    address?.locality,
                    address?.adminArea,
                    address?.countryName
                ).filter { it.isNotBlank() }
                    .distinct()
                    .joinToString(", ")

                // Update the location text on the main UI thread.
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        locationText.text = if (locationName.isNotEmpty()) {
                            "Saved at $locationName"
                        } else {
                            fallbackLocation
                        }
                    }
                }

            } catch (e: Exception) {
                // Keep the GPS coordinates if geocoding fails.
                e.printStackTrace()
            }
        }.start()
    }

    // Plays the voice note, or stops it if it's already playing
    private fun toggleAudio(path: String) {

        if (player != null) {
            stopAudio()
            return
        }

        try {
            player = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                start()

                // Reset the button when the voice note finishes
                setOnCompletionListener { stopAudio() }
            }

            btnPlayAudio.text = "Stop Voice Note"

        } catch (e: Exception) {
            e.printStackTrace()
            stopAudio()

            Toast.makeText(
                this,
                "Could not play voice note",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Releases the player and resets the button
    private fun stopAudio() {
        player?.release()
        player = null
        btnPlayAudio.text = "Play Voice Note"
    }

    // Stop the voice note if the user leaves this screen
    override fun onStop() {
        super.onStop()
        if (player != null) stopAudio()
    }
}