package org.example.model

// A simple class to hold the secret location
data class Treasure(
    val id: String = "",
    val name: String = "",
    val riddle: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    var found: Boolean = false
)