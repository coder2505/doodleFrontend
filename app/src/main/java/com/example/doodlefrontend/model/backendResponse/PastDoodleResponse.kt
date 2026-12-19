package com.example.doodlefrontend.model.backendResponse

data class PastDoodleResponse(
    val payloadId: Long,
    val backgroundColor: String?,
    val bitmapHash: String?,
    val updatedByUser: String?,
    val createdAt: Long?
)
