package com.unsa.busunsa.data

enum class Occupancy(val label: String) {
    SEATS("Hay asientos"),
    ALMOST("Casi lleno"),
    FULL("Lleno")
}

enum class AlertType { BUS, UNIVERSITY }

data class AlertItem(
    val id: Int,
    val type: AlertType,
    val title: String,
    val body: String,
    val time: String,
    val vibration: String,
    val isDelay: Boolean = false
)
