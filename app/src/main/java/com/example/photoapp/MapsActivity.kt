package com.example.photoapp

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

class MapsActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var dbHelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_maps)

        dbHelper = DatabaseHelper(this)

        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment

        mapFragment.getMapAsync(this)
    }

    override fun onMapReady(googleMap: GoogleMap) {

        val memories = dbHelper.getMemoryLocations()

        for (memory in memories) {

            val parts = memory.split(",")

            val title = parts[0]
            val latitude = parts[1].toDouble()
            val longitude = parts[2].toDouble()

            val location = LatLng(latitude, longitude)

            googleMap.addMarker(
                MarkerOptions()
                    .position(location)
                    .title(title)
            )

            googleMap.moveCamera(
                CameraUpdateFactory.newLatLngZoom(location, 12f)
            )
        }
    }
}