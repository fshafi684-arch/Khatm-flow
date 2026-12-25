package com.example.data

import com.example.domain.HijriCalendarHelper
import com.example.domain.PrayerTimesHelper
import com.example.model.PrayerSlot
import com.example.model.PrayerTimesCache
import com.example.model.QuranAyahItem
import com.example.model.QuranPageContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface AladhanApiService {
    @GET("v1/timings")
    suspend fun getTimingsByCoordinates(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int = 2
    ): ResponseBody

    @GET("v1/timingsByCity")
    suspend fun getTimingsByCity(
        @Query("city") city: String,
        @Query("country") country: String,
        @Query("method") method: Int = 2
    ): ResponseBody

    @GET("v1/gToH/{date}")
    suspend fun getGregorianToHijri(
        @Path("date") dateDdMmYyyy: String,
        @Query("calendarMethod") calendarMethod: String = "UAQ"
    ): ResponseBody
}

interface AlQuranCloudApiService {
    @GET("v1/page/{pageNumber}/{edition}")
    suspend fun getPage(
        @Path("pageNumber") pageNumber: Int,
        @Path("edition") edition: String
    ): ResponseBody
}

class KhatmFlowNetworkClient {

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val aladhanService: AladhanApiService = Retrofit.Builder()
        .baseUrl("https://api.aladhan.com/")
        .client(okHttpClient)
        .build()
        .create(AladhanApiService::class.java)

    private val alQuranService: AlQuranCloudApiService = Retrofit.Builder()
        .baseUrl("https://api.alquran.cloud/")
        .client(okHttpClient)
        .build()
        .create(AlQuranCloudApiService::class.java)

    suspend fun fetchPrayerTimesByCoordinates(
        latitude: Double,
        longitude: Double,
        locationLabel: String,
        dateIso: String
    ): Result<PrayerTimesCache> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = aladhanService.getTimingsByCoordinates(latitude, longitude).string()
            parseAladhanTimings(raw, locationLabel, dateIso)
        }
    }

    suspend fun fetchPrayerTimesByCity(
        city: String,
        country: String,
        locationLabel: String,
        dateIso: String
    ): Result<PrayerTimesCache> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = aladhanService.getTimingsByCity(city.trim(), country.trim()).string()
            parseAladhanTimings(raw, locationLabel, dateIso)
        }
    }

    suspend fun fetchUmmAlQuraHijriDate(
        gregorianIso: String
    ): Result<HijriCalendarHelper.SyncedHijriCache> = withContext(Dispatchers.IO) {
        runCatching {
            val param = HijriCalendarHelper.toAladhanDateParam(gregorianIso)
            val raw = aladhanService.getGregorianToHijri(param, "UAQ").string()
            parseAladhanHijri(raw, gregorianIso)
        }
    }

    suspend fun fetchQuranPage(pageNumber: Int): Result<QuranPageContent> = withContext(Dispatchers.IO) {
        runCatching {
            val clampedPage = pageNumber.coerceIn(1, 604)
            coroutineScope {
                val arabicDeferred = async {
                    alQuranService.getPage(clampedPage, "quran-uthmani").string()
                }
                val englishDeferred = async {
                    runCatching {
                        alQuranService.getPage(clampedPage, "en.sahih").string()
                    }.getOrNull()
                }
                val arabicJson = arabicDeferred.await()
                val englishJson = englishDeferred.await()
                parseAlQuranPage(
                    uthmaniJson = arabicJson,
                    englishJson = englishJson,
                    pageNumber = clampedPage
                )
            }
        }
    }

    companion object {
        fun parseAladhanTimings(
            rawJson: String,
            locationLabel: String,
            dateIso: String
        ): PrayerTimesCache {
            val root = JSONObject(rawJson)
            val data = root.getJSONObject("data")
            val timings = data.getJSONObject("timings")

            val parsed = mapOf(
                PrayerSlot.FAJR to PrayerTimesHelper.cleanRawTiming(timings.getString("Fajr")),
                PrayerSlot.DHUHR to PrayerTimesHelper.cleanRawTiming(timings.getString("Dhuhr")),
                PrayerSlot.ASR to PrayerTimesHelper.cleanRawTiming(timings.getString("Asr")),
                PrayerSlot.MAGHRIB to PrayerTimesHelper.cleanRawTiming(timings.getString("Maghrib")),
                PrayerSlot.ISHA to PrayerTimesHelper.cleanRawTiming(timings.getString("Isha"))
            )
            return PrayerTimesCache(
                locationLabel = locationLabel,
                dateIso = dateIso,
                timings24h = parsed,
                isFromNetwork = true
            )
        }

        fun parseAladhanHijri(
            rawJson: String,
            gregorianIso: String,
            nowMillis: Long = System.currentTimeMillis()
        ): HijriCalendarHelper.SyncedHijriCache {
            val root = JSONObject(rawJson)
            val hijri = root.getJSONObject("data").getJSONObject("hijri")
            val day = hijri.optString("day").trim().toIntOrNull()
                ?: hijri.getInt("day")
            val month = hijri.getJSONObject("month").getInt("number")
            val year = hijri.optString("year").trim().toIntOrNull()
                ?: hijri.getInt("year")
            require(year in 1300..1600 && month in 1..12 && day in 1..30) {
                "Invalid Hijri date payload from Aladhan"
            }
            return HijriCalendarHelper.SyncedHijriCache(
                gregorianIso = gregorianIso,
                hijriDate = HijriCalendarHelper.HijriDate(
                    year = year,
                    month = month,
                    day = day
                ),
                source = "Umm al-Qura (Synced)",
                syncedAtMillis = nowMillis
            )
        }

        fun parseAlQuranPage(
            uthmaniJson: String,
            englishJson: String?,
            pageNumber: Int
        ): QuranPageContent {
            val arabicData = JSONObject(uthmaniJson).getJSONObject("data")
            val arabicAyahs = arabicData.getJSONArray("ayahs")

            val englishMap = mutableMapOf<Int, String>()
            if (!englishJson.isNullOrBlank()) {
                runCatching {
                    val enAyahs = JSONObject(englishJson)
                        .getJSONObject("data")
                        .getJSONArray("ayahs")
                    for (i in 0 until enAyahs.length()) {
                        val obj = enAyahs.getJSONObject(i)
                        val globalNum = obj.optInt("number", i)
                        englishMap[globalNum] = obj.optString("text", "")
                    }
                }
            }

            val items = buildList {
                for (i in 0 until arabicAyahs.length()) {
                    val obj = arabicAyahs.getJSONObject(i)
                    val surah = obj.getJSONObject("surah")
                    val globalNum = obj.optInt("number", i)
                    add(
                        QuranAyahItem(
                            surahNumber = surah.optInt("number", 1),
                            surahEnglishName = surah.optString("englishName", ""),
                            surahArabicName = surah.optString("name", ""),
                            numberInSurah = obj.optInt("numberInSurah", 1),
                            arabicText = obj.optString("text", ""),
                            englishText = englishMap[globalNum]
                        )
                    )
                }
            }
            return QuranPageContent(pageNumber = pageNumber, ayahs = items)
        }
    }
}
