package com.example.model

enum class MosqueMapStyle(
    val code: String,
    val label: String,
    val shortLabel: String
) {
    NORMAL("NORMAL", "Normal", "Normal"),
    SATELLITE("SATELLITE", "Satellite", "Satellite"),
    DARK("DARK", "Dark", "Dark"),
    EMERALD("EMERALD", "Emerald", "Emerald"),
    TERRAIN("TERRAIN", "Terrain", "Terrain");

    companion object {
        fun fromCode(code: String?): MosqueMapStyle {
            return entries.firstOrNull { it.code == code || it.name == code } ?: NORMAL
        }
    }
}

data class NearbyMosque(
    val id: String,
    val name: String,
    val arabicName: String? = null,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Double,
    val address: String? = null,
    val openingHours: String? = null,
    val hasWudu: Boolean = false,
    val hasWomenSection: Boolean = false,
    val wheelchairAccessible: Boolean = false,
    val denomination: String? = null,
    val website: String? = null,
    val phone: String? = null
) {
    fun formattedDistance(): String {
        return if (distanceMeters < 1000.0) {
            "${distanceMeters.toInt().coerceAtLeast(1)} m"
        } else {
            String.format(java.util.Locale.US, "%.1f km", distanceMeters / 1000.0)
        }
    }
}

object MosqueSearchPresets {
    val RADIUS_OPTIONS_METERS: List<Int> = listOf(1000, 3000, 5000, 10000)

    fun formatRadiusLabel(radiusMeters: Int): String {
        return "${radiusMeters / 1000} km"
    }
}
