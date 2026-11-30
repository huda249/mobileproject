package com.example.photoapp

data class Memory (
    val id: Int,
    val title: String,
    val description: String,
    val imageUri: String?,
    val videoUri: String?,
    val audioPath: String?,
    val latitude: Double,
    val longitude: Double
)
