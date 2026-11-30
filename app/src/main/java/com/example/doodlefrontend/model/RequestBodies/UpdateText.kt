package com.example.doodlefrontend.model.RequestBodies

data class UpdateText(
    val payload: String,
    val font: String,
    val color: String,
    val size: String,
    val roomCode: Long? = null
)
