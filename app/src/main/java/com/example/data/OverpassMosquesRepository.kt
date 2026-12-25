package com.example.data

import com.example.model.CityPreset
import com.example.model.NearbyMosque
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Fetches nearby mosques and musallas globally using the free OpenStreetMap Overpass API
 * with an automatic fallback mirror and short in-memory area cache.
 */
class OverpassMosquesRepository {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val memoryCache = object : LinkedHashMap<String, List<NearbyMosque>>(12, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<NearbyMosque>>?): Boolean {
            return size > 12
        }
    }

    suspend fun fetchNearbyMosques(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int,
        forceRefresh: Boolean = false
    ): Result<List<NearbyMosque>> = withContext(Dispatchers.IO) {
        val safeRadius = radiusMeters.coerceIn(500, 20000)
        val cacheKey = buildCacheKey(latitude, longitude, safeRadius)
        if (!forceRefresh) {
            synchronized(memoryCache) {
                memoryCache[cacheKey]?.let { cached ->
                    return@withContext Result.success(cached)
                }
            }
        }

        val query = buildOverpassQuery(latitude, longitude, safeRadius)
        var lastError: Throwable? = null

        for (endpoint in OVERPASS_ENDPOINTS) {
            val attempt = runCatching {
                val formBody = FormBody.Builder()
                    .add("data", query)
                    .build()
                val request = Request.Builder()
                    .url(endpoint)
                    .header("User-Agent", "KhatmFlow-Android/1.0")
                    .post(formBody)
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("Overpass HTTP ${response.code}")
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) error("Empty Overpass response")
                    parseOverpassResponse(body, latitude, longitude)
                }
            }
            if (attempt.isSuccess) {
                val list = attempt.getOrThrow()
                synchronized(memoryCache) {
                    memoryCache[cacheKey] = list
                }
                return@withContext Result.success(list)
            } else {
                lastError = attempt.exceptionOrNull()
            }
        }

        Result.failure(lastError ?: IllegalStateException("Unable to load nearby mosques"))
    }

    companion object {
        private val OVERPASS_ENDPOINTS = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter"
        )

        fun buildCacheKey(lat: Double, lon: Double, radiusMeters: Int): String {
            val rLat = (lat * 200.0).roundToInt() // ~550m bucket
            val rLon = (lon * 200.0).roundToInt()
            return "$rLat:$rLon:$radiusMeters"
        }

        fun buildOverpassQuery(latitude: Double, longitude: Double, radiusMeters: Int): String {
            val latStr = String.format(Locale.US, "%.6f", latitude)
            val lonStr = String.format(Locale.US, "%.6f", longitude)
            return "[out:json][timeout:18];" +
                "(nwr[\"amenity\"=\"place_of_worship\"][\"religion\"=\"muslim\"](around:$radiusMeters,$latStr,$lonStr););" +
                "out center tags 100;"
        }

        fun parseOverpassResponse(
            rawJson: String,
            originLat: Double,
            originLon: Double
        ): List<NearbyMosque> {
            val root = JSONObject(rawJson)
            val elements = root.optJSONArray("elements") ?: return emptyList()
            val results = mutableListOf<NearbyMosque>()
            val seenIds = mutableSetOf<String>()

            for (i in 0 until elements.length()) {
                val el = elements.optJSONObject(i) ?: continue
                val type = el.optString("type", "node")
                val rawId = el.optLong("id", i.toLong())
                val uniqueId = "$type/$rawId"
                if (!seenIds.add(uniqueId)) continue

                val lat: Double
                val lon: Double
                if (el.has("lat") && el.has("lon")) {
                    lat = el.optDouble("lat", Double.NaN)
                    lon = el.optDouble("lon", Double.NaN)
                } else {
                    val center = el.optJSONObject("center") ?: continue
                    lat = center.optDouble("lat", Double.NaN)
                    lon = center.optDouble("lon", Double.NaN)
                }
                if (lat.isNaN() || lon.isNaN()) continue

                val tags = el.optJSONObject("tags")
                val displayName = listOfNotNull(
                    tags?.optString("name")?.takeIf { it.isNotBlank() },
                    tags?.optString("name:en")?.takeIf { it.isNotBlank() },
                    tags?.optString("official_name")?.takeIf { it.isNotBlank() },
                    tags?.optString("alt_name")?.takeIf { it.isNotBlank() }
                ).firstOrNull() ?: "Mosque / Musalla"

                val arabicName = tags?.optString("name:ar")
                    ?.takeIf { it.isNotBlank() && it != displayName }

                val streetParts = listOfNotNull(
                    tags?.optString("addr:housenumber")?.takeIf { it.isNotBlank() },
                    tags?.optString("addr:street")?.takeIf { it.isNotBlank() }
                ).joinToString(" ")
                val cityPart = listOfNotNull(
                    tags?.optString("addr:suburb")?.takeIf { it.isNotBlank() },
                    tags?.optString("addr:city")?.takeIf { it.isNotBlank() }
                ).joinToString(", ")
                val address = listOfNotNull(
                    streetParts.takeIf { it.isNotBlank() },
                    cityPart.takeIf { it.isNotBlank() }
                ).joinToString(", ").ifBlank {
                    tags?.optString("addr:full")?.takeIf { it.isNotBlank() }
                }

                val hasWudu = tags?.let {
                    it.optString("ablution").equals("yes", true) ||
                        it.optString("wudu").equals("yes", true) ||
                        it.optString("washing").equals("yes", true) ||
                        it.optString("amenity:ablution").equals("yes", true)
                } ?: false

                val hasWomenSection = tags?.let {
                    it.optString("female").equals("yes", true) ||
                        it.optString("women").equals("yes", true) ||
                        it.optString("prayer_room:female").equals("yes", true) ||
                        it.optString("gender_segregation").equals("yes", true)
                } ?: false

                val wheelchair = tags?.optString("wheelchair").equals("yes", true) ||
                    tags?.optString("wheelchair").equals("limited", true)

                val distanceMeters = computeDistanceMeters(originLat, originLon, lat, lon)
                results.add(
                    NearbyMosque(
                        id = uniqueId,
                        name = displayName,
                        arabicName = arabicName,
                        latitude = lat,
                        longitude = lon,
                        distanceMeters = distanceMeters,
                        address = address,
                        openingHours = tags?.optString("opening_hours")?.takeIf { it.isNotBlank() },
                        hasWudu = hasWudu,
                        hasWomenSection = hasWomenSection,
                        wheelchairAccessible = wheelchair,
                        denomination = tags?.optString("denomination")?.takeIf { it.isNotBlank() },
                        website = tags?.optString("website")?.takeIf { it.isNotBlank() }
                            ?: tags?.optString("contact:website")?.takeIf { it.isNotBlank() },
                        phone = tags?.optString("phone")?.takeIf { it.isNotBlank() }
                            ?: tags?.optString("contact:phone")?.takeIf { it.isNotBlank() }
                    )
                )
            }

            return results.sortedBy { it.distanceMeters }
        }

        fun computeDistanceMeters(
            lat1: Double,
            lon1: Double,
            lat2: Double,
            lon2: Double
        ): Double {
            val earthRadius = 6_371_000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val rLat1 = Math.toRadians(lat1)
            val rLat2 = Math.toRadians(lat2)
            val a = sin(dLat / 2).pow(2) + cos(rLat1) * cos(rLat2) * sin(dLon / 2).pow(2)
            val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
            return earthRadius * c
        }

        fun defaultCoordsForCityPreset(preset: CityPreset): Pair<Double, Double> {
            return when (preset) {
                CityPreset.ADDIS_ABABA -> 9.0192 to 38.7525
                CityPreset.MAKKAH -> 21.4225 to 39.8262
                CityPreset.MADINAH -> 24.4672 to 39.6111
                CityPreset.LONDON -> 51.5072 to -0.1276
                CityPreset.NEW_YORK -> 40.7128 to -74.0060
                CityPreset.MANUAL, CityPreset.GPS -> 9.0192 to 38.7525
            }
        }
    }
}
