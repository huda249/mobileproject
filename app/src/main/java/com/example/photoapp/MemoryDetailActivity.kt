package com.example.photoapp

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
 * Open it with an Intent that has the "MEMORY_ID" extra
 * (from the memory list, or later from a map pin).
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
        findViewById<TextView>(R.id.tvDetailLocation).text =
            String.format(Locale.getDefault(), "Saved at %.4f, %.4f", memory.latitude, memory.longitude)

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
            Toast.makeText(this, "Could not play voice note", Toast.LENGTH_SHORT).show()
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