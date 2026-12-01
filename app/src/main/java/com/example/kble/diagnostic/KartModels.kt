package com.example.kble.diagnostic

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class KartDb(
    @SerialName("course_id") val courseId: String,
    @SerialName("numero_kart") val numeroKart: Int,
    @SerialName("aruco_id") val arucoId: Int
)