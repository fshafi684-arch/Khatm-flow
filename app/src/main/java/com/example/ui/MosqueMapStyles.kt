package com.example.ui

import android.content.Context
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import com.example.model.MosqueMapStyle
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.MapTileIndex
import java.io.File

/**
 * Keyless OpenStreetMap (osmdroid) tile sources and visual filters for all five
 * selectable map styles (Normal, Satellite, Dark, Emerald, Terrain).
 */
object MosqueMapStyles {

    fun initializeOsmdroid(context: Context) {
        val config = Configuration.getInstance()
        config.userAgentValue = "${context.packageName}/1.0 (KhatmFlow; https://khatmflow.app)"
        val baseDir = File(context.cacheDir, "osmdroid")
        val tileDir = File(baseDir, "tiles")
        if (!baseDir.exists()) baseDir.mkdirs()
        if (!tileDir.exists()) tileDir.mkdirs()
        config.osmdroidBasePath = baseDir
        config.osmdroidTileCache = tileDir
        config.tileFileSystemCacheMaxBytes = 100L * 1024L * 1024L
        config.tileFileSystemCacheTrimBytes = 80L * 1024L * 1024L
    }

    fun tileSourceFor(style: MosqueMapStyle): ITileSource {
        return when (style) {
            MosqueMapStyle.NORMAL -> TileSourceFactory.MAPNIK
            MosqueMapStyle.SATELLITE -> EsriSatelliteTileSource
            MosqueMapStyle.DARK -> CartoDarkTileSource
            MosqueMapStyle.EMERALD -> CartoLightTileSource
            MosqueMapStyle.TERRAIN -> OpenTopoTileSource
        }
    }

    /**
     * Soft sage-emerald ColorMatrixColorFilter applied over CARTO Light tiles
     * for KhatmFlow's signature Islamic map palette.
     */
    fun colorFilterFor(style: MosqueMapStyle): ColorMatrixColorFilter? {
        if (style != MosqueMapStyle.EMERALD) return null
        val matrix = ColorMatrix(
            floatArrayOf(
                0.84f, 0.04f, 0.02f, 0f, -6f,
                0.04f, 0.96f, 0.04f, 0f, 8f,
                0.02f, 0.07f, 0.89f, 0f, 2f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        return ColorMatrixColorFilter(matrix)
    }

    fun attributionFor(style: MosqueMapStyle): String {
        return when (style) {
            MosqueMapStyle.NORMAL -> "© OpenStreetMap contributors"
            MosqueMapStyle.SATELLITE -> "© Esri, Maxar, Earthstar Geographics"
            MosqueMapStyle.DARK -> "© OpenStreetMap · © CARTO"
            MosqueMapStyle.EMERALD -> "© OpenStreetMap · © CARTO"
            MosqueMapStyle.TERRAIN -> "© OpenStreetMap · © OpenTopoMap (CC-BY-SA)"
        }
    }

    private val EsriSatelliteTileSource: ITileSource = object : OnlineTileSourceBase(
        "EsriWorldImagery",
        0,
        19,
        256,
        ".jpg",
        arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/")
    ) {
        override fun getTileURLString(pMapTileIndex: Long): String {
            val z = MapTileIndex.getZoom(pMapTileIndex)
            val y = MapTileIndex.getY(pMapTileIndex)
            val x = MapTileIndex.getX(pMapTileIndex)
            // ArcGIS World Imagery expects {z}/{y}/{x} order
            return "$baseUrl$z/$y/$x"
        }
    }

    private val CartoDarkTileSource: ITileSource = XYTileSource(
        "CartoDarkMatter",
        0,
        19,
        256,
        ".png",
        arrayOf(
            "https://a.basemaps.cartocdn.com/dark_all/",
            "https://b.basemaps.cartocdn.com/dark_all/",
            "https://c.basemaps.cartocdn.com/dark_all/"
        )
    )

    private val CartoLightTileSource: ITileSource = XYTileSource(
        "CartoPositronEmerald",
        0,
        19,
        256,
        ".png",
        arrayOf(
            "https://a.basemaps.cartocdn.com/light_all/",
            "https://b.basemaps.cartocdn.com/light_all/",
            "https://c.basemaps.cartocdn.com/light_all/"
        )
    )

    private val OpenTopoTileSource: ITileSource = XYTileSource(
        "OpenTopoMap",
        0,
        17,
        256,
        ".png",
        arrayOf(
            "https://a.tile.opentopomap.org/",
            "https://b.tile.opentopomap.org/",
            "https://c.tile.opentopomap.org/"
        )
    )
}
