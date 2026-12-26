package com.example.data

import android.util.Log
import com.example.model.CityPreset
import com.example.model.NearbyMosque
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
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
 * with multiple fallback mirrors, a free Nominatim search fallback, and an in-memory cache.
 */
class OverpassMosquesRepository {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val memoryCache = object : LinkedHashMap<String, List<NearbyMosque>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<NearbyMosque>>?): Boolean {
            return size > 16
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
                memoryCache[cacheKey]?.takeIf { it.isNotEmpty() }?.let { cached ->
                    return@withContext Result.success(cached)
                }
            }
        }

        val query = buildOverpassQuery(latitude, longitude, safeRadius)
        var lastError: Throwable? = null
        var anyOverpassSucceeded = false

        for (endpoint in OVERPASS_ENDPOINTS) {
            val attempt = runCatching {
                val formBody = FormBody.Builder()
                    .add("data", query)
                    .build()
                val request = Request.Builder()
                    .url(endpoint)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .post(formBody)
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("Overpass HTTP ${response.code} from $endpoint")
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank() || body.trimStart().startsWith("<")) {
                        error("Invalid Overpass response from $endpoint")
                    }
                    parseOverpassResponse(body, latitude, longitude)
                }
            }
            if (attempt.isSuccess) {
                anyOverpassSucceeded = true
                val list = attempt.getOrThrow()
                if (list.isNotEmpty()) {
                    synchronized(memoryCache) {
                        memoryCache[cacheKey] = list
                    }
                    return@withContext Result.success(list)
                }
                Log.w(TAG, "Overpass returned 0 mosques from $endpoint, trying fallback")
            } else {
                lastError = attempt.exceptionOrNull()
                Log.w(TAG, "Overpass failed ($endpoint): ${lastError?.message}")
            }
        }

        // Free OpenStreetMap Nominatim fallback when Overpass mirrors fail or return empty
        val nominatimResults = mutableMapOf<String, NearbyMosque>()
        var anyNominatimSucceeded = false
        for (term in NOMINATIM_TERMS) {
            val url = buildNominatimSearchUrl(latitude, longitude, safeRadius, term)
            val attempt = runCatching {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .get()
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("Nominatim HTTP ${response.code}")
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank() || body.trimStart().startsWith("<")) {
                        error("Invalid Nominatim response")
                    }
                    parseNominatimResponse(
                        rawJson = body,
                        originLat = latitude,
                        originLon = longitude,
                        maxDistanceMeters = safeRadius * 1.25
                    )
                }
            }
            if (attempt.isSuccess) {
                anyNominatimSucceeded = true
                attempt.getOrThrow().forEach { mosque ->
                    nominatimResults.putIfAbsent(mosque.id, mosque)
                }
                if (nominatimResults.size >= 8) break
            } else {
                lastError = attempt.exceptionOrNull()
                Log.w(TAG, "Nominatim fallback failed ($term): ${lastError?.message}")
            }
        }

        if (nominatimResults.isNotEmpty()) {
            val sorted = nominatimResults.values.sortedBy { it.distanceMeters }
            synchronized(memoryCache) {
                memoryCache[cacheKey] = sorted
            }
            return@withContext Result.success(sorted)
        }

        if (anyOverpassSucceeded || anyNominatimSucceeded) {
            return@withContext Result.success(emptyList())
        }

        Result.failure(lastError ?: IllegalStateException("Unable to load nearby mosques"))
    }

    companion object {
        private const val TAG = "OverpassMosques"
        private const val USER_AGENT = "KhatmFlow/1.0 (https://khatmflow.app; android)"

        private val OVERPASS_ENDPOINTS = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.openstreetmap.fr/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter",
            "https://maps.mail.ru/osm/tools/overpass/api/interpreter"
        )

        private val NOMINATIM_TERMS = listOf("mosque", "masjid")

        fun buildCacheKey(lat: Double, lon: Double, radiusMeters: Int): String {
            val rLat = (lat * 200.0).roundToInt() // ~550m bucket
            val rLon = (lon * 200.0).roundToInt()
            return "$rLat:$rLon:$radiusMeters"
        }

        fun buildOverpassQuery(latitude: Double, longitude: Double, radiusMeters: Int): String {
            val latStr = String.format(Locale.US, "%.6f", latitude)
            val lonStr = String.format(Locale.US, "%.6f", longitude)
            return "[out:json][timeout:18];" +
                "(" +
                "nwr[\"amenity\"=\"place_of_worship\"][\"religion\"=\"muslim\"](around:$radiusMeters,$latStr,$lonStr);" +
                "nwr[\"building\"=\"mosque\"](around:$radiusMeters,$latStr,$lonStr);" +
                "nwr[\"amenity\"=\"mosque\"](around:$radiusMeters,$latStr,$lonStr);" +
                ");" +
                "out center tags 120;"
        }

        fun buildNominatimSearchUrl(
            latitude: Double,
            longitude: Double,
            radiusMeters: Int,
            query: String = "mosque"
        ): String {
            val dLat = (radiusMeters / 111_320.0).coerceIn(0.005, 0.3)
            val cosLat = cos(Math.toRadians(latitude)).coerceAtLeast(0.15)
            val dLon = (radiusMeters / (111_320.0 * cosLat)).coerceIn(0.005, 0.3)
            val minLon = String.format(Locale.US, "%.6f", longitude - dLon)
            val maxLon = String.format(Locale.US, "%.6f", longitude + dLon)
            val minLat = String.format(Locale.US, "%.6f", latitude - dLat)
            val maxLat = String.format(Locale.US, "%.6f", latitude + dLat)
            val encodedQ = URLEncoder.encode(query, "UTF-8")
            return "https://nominatim.openstreetmap.org/search" +
                "?format=jsonv2&q=$encodedQ&bounded=1&limit=40" +
                "&viewbox=$minLon,$maxLat,$maxLon,$minLat" +
                "&addressdetails=1&namedetails=1&extratags=1"
        }

        fun parseNominatimResponse(
            rawJson: String,
            originLat: Double,
            originLon: Double,
            maxDistanceMeters: Double = Double.MAX_VALUE
        ): List<NearbyMosque> {
            val array = JSONArray(rawJson)
            val results = mutableListOf<NearbyMosque>()
            val seenIds = mutableSetOf<String>()

            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val osmType = obj.optString("osm_type", "node")
                val osmId = obj.optLong("osm_id", i.toLong())
                val uniqueId = "$osmType/$osmId"
                if (!seenIds.add(uniqueId)) continue

                val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                val lon = obj.optString("lon").toDoubleOrNull() ?: continue
                val distanceMeters = computeDistanceMeters(originLat, originLon, lat, lon)
                if (distanceMeters > maxDistanceMeters) continue

                val nameDetails = obj.optJSONObject("namedetails")
                val extraTags = obj.optJSONObject("extratags")
                val addressObj = obj.optJSONObject("address")

                val displayName = listOfNotNull(
                    obj.optString("name").takeIf { it.isNotBlank() },
                    nameDetails?.optString("name")?.takeIf { it.isNotBlank() },
                    nameDetails?.optString("name:am")?.takeIf { it.isNotBlank() },
                    nameDetails?.optString("name:en")?.takeIf { it.isNotBlank() },
                    obj.optString("display_name").substringBefore(",").trim().takeIf { it.isNotBlank() }
                ).firstOrNull() ?: "Mosque / መስጂድ"

                val arabicName = nameDetails?.optString("name:ar")
                    ?.takeIf { it.isNotBlank() && it != displayName }

                val address = listOfNotNull(
                    addressObj?.optString("road")?.takeIf { it.isNotBlank() },
                    addressObj?.optString("suburb")?.takeIf { it.isNotBlank() },
                    addressObj?.optString("city")?.takeIf { it.isNotBlank() }
                        ?: addressObj?.optString("town")?.takeIf { it.isNotBlank() }
                ).joinToString(", ").ifBlank {
                    obj.optString("display_name").substringAfter(",", "").trim().takeIf { it.isNotBlank() }
                }

                val hasWudu = extraTags?.let {
                    it.optString("ablution").equals("yes", true) ||
                        it.optString("wudu").equals("yes", true) ||
                        it.optString("washing").equals("yes", true)
                } ?: false

                val hasWomenSection = extraTags?.let {
                    it.optString("female").equals("yes", true) ||
                        it.optString("women").equals("yes", true) ||
                        it.optString("prayer_room:female").equals("yes", true)
                } ?: false

                val wheelchair = extraTags?.optString("wheelchair").equals("yes", true) ||
                    extraTags?.optString("wheelchair").equals("limited", true)

                results.add(
                    NearbyMosque(
                        id = uniqueId,
                        name = displayName,
                        arabicName = arabicName,
                        latitude = lat,
                        longitude = lon,
                        distanceMeters = distanceMeters,
                        address = address,
                        openingHours = extraTags?.optString("opening_hours")?.takeIf { it.isNotBlank() },
                        hasWudu = hasWudu,
                        hasWomenSection = hasWomenSection,
                        wheelchairAccessible = wheelchair,
                        denomination = extraTags?.optString("denomination")?.takeIf { it.isNotBlank() },
                        website = extraTags?.optString("website")?.takeIf { it.isNotBlank() },
                        phone = extraTags?.optString("phone")?.takeIf { it.isNotBlank() }
                    )
                )
            }

            return results.sortedBy { it.distanceMeters }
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
                    tags?.optString("name:am")?.takeIf { it.isNotBlank() },
                    tags?.optString("name:en")?.takeIf { it.isNotBlank() },
                    tags?.optString("official_name")?.takeIf { it.isNotBlank() },
                    tags?.optString("alt_name")?.takeIf { it.isNotBlank() }
                ).firstOrNull() ?: "Mosque / መስጂድ"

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
