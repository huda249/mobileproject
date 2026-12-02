package com.example.photoapp

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MarkerOptions

class MapsActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var dbHelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_maps)

        // Connect to the SQLite database.
        dbHelper = DatabaseHelper(this)

        // Find the Google Maps fragment in the layout.
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment

        // Wait until Google Maps is ready to use.
        mapFragment.getMapAsync(this)
    }

    override fun onMapReady(googleMap: GoogleMap) {

        // Retrieve saved memory locations from the database.
        val memories = dbHelper.getMemoryLocations()

        // Used to fit all saved markers on the screen.
        val boundsBuilder = LatLngBounds.Builder()

        var markerCount = 0
        var firstLocation: LatLng? = null

        // Go through each saved memory.
        for (memory in memories) {

            val parts = memory.split(",")

            // Skip memories that do not contain enough information.
            if (parts.size < 3) {
                continue
            }

            // Read the coordinates from the end of the string.
            // This allows memory titles to contain commas.
            val title = parts.dropLast(2).joinToString(",")
            val latitude = parts[parts.size - 2].toDoubleOrNull()
            val longitude = parts[parts.size - 1].toDoubleOrNull()

            // Skip memories with missing or invalid coordinates.
            if (latitude == null || longitude == null) {
                continue
            }

            if (latitude !in -90.0..90.0 ||
                longitude !in -180.0..180.0) {
                continue
            }

            // Skip memories that were saved without a location.
            if (latitude == 0.0 && longitude == 0.0) {
                continue
            }

            // Create a location using latitude and longitude.
            val location = LatLng(latitude, longitude)

            // Add a marker showing the memory title.
            googleMap.addMarker(
                MarkerOptions()
                    .position(location)
                    .title(title)
            )

            // Include this location when adjusting the map camera.
            boundsBuilder.include(location)

            if (firstLocation == null) {
                firstLocation = location
            }

            markerCount++
        }

        // If there is only one marker, zoom directly into it.
        if (markerCount == 1) {
            firstLocation?.let {
                googleMap.moveCamera(
                    CameraUpdateFactory.newLatLngZoom(it, 12f)
                )
            }
        }

        // If there are multiple markers, display all of them.
        else if (markerCount > 1) {
            googleMap.setOnMapLoadedCallback {
                googleMap.moveCamera(
                    CameraUpdateFactory.newLatLngBounds(
                        boundsBuilder.build(), 100
                    )
                )
            }
        }
    }
}