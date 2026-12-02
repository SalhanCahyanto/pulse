package com.example.pulse.util

import android.content.Context
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.MapTileIndex
import java.io.File

object OsmConfigHelper {

    const val USER_AGENT = "SoraPulseFitness/1.0 (Android; github.com/SalhanCahyanto/pulse)"

    val EsriWorldStreetMapTileSource = object : XYTileSource(
        "EsriWorldStreetMap",
        0, 18, 256, "",
        arrayOf(
            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/"
        )
    ) {
        override fun getTileURLString(pMapTileIndex: Long): String {
            return baseUrl +
                    MapTileIndex.getZoom(pMapTileIndex) + "/" +
                    MapTileIndex.getY(pMapTileIndex) + "/" +
                    MapTileIndex.getX(pMapTileIndex)
        }
    }

    fun initOsmdroid(context: Context) {
        try {
            val prefs = context.getSharedPreferences("osmdroid_prefs", Context.MODE_PRIVATE)
            Configuration.getInstance().load(context, prefs)
            Configuration.getInstance().userAgentValue = USER_AGENT

            val osmDir = File(context.cacheDir, "osmdroid")
            if (!osmDir.exists()) {
                osmDir.mkdirs()
            }
            val tilesDir = File(osmDir, "tiles")
            if (!tilesDir.exists()) {
                tilesDir.mkdirs()
            }

            Configuration.getInstance().osmdroidBasePath = osmDir
            Configuration.getInstance().osmdroidTileCache = tilesDir
        } catch (_: Exception) {
            // Fallback safety
        }
    }
}
