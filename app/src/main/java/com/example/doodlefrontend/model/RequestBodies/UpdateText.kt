package com.example.doodlefrontend.model.RequestBodies

data class UpdateText(
    val backgroundColor: String,
    val elementsJson: String,
    val roomCode: Long? = null
)
