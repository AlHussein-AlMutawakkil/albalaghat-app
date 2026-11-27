package com.example.balaghat_app.ui.map

import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.model.ReportWithDetails
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sqrt

data class MapPinItem(
    val reportDetails: ReportWithDetails,
    val location: ReportLocation
)

data class MapCluster(
    val centerLat: Double,
    val centerLon: Double,
    val items: List<MapPinItem>
) {
    val isCluster: Boolean get() = items.size > 1
}

/**
 * Deterministic zoom-aware grid/proximity clustering for map markers without requiring external
 * third-party repositories.
 */
object MapClusterer {

    fun clusterPins(
        pins: List<MapPinItem>,
        zoomLevel: Double,
        pixelRadiusDp: Double = 46.0
    ): List<MapCluster> {
        if (pins.isEmpty()) return emptyList()

        // Approximate degrees per pixel at the given OSM zoom level (256px tiles)
        val worldPixels = 256.0 * 2.0.pow(zoomLevel.coerceIn(1.0, 21.0))
        val degLonThreshold = (pixelRadiusDp / worldPixels) * 360.0

        val remaining = pins.toMutableList()
        val clusters = mutableListOf<MapCluster>()

        while (remaining.isNotEmpty()) {
            val seed = remaining.removeAt(0)
            val grouped = mutableListOf(seed)
            val cosLat = cos(Math.toRadians(seed.location.latitude)).coerceAtLeast(0.2)

            val iterator = remaining.iterator()
            while (iterator.hasNext()) {
                val candidate = iterator.next()
                val dLat = (candidate.location.latitude - seed.location.latitude)
                val dLon = (candidate.location.longitude - seed.location.longitude) * cosLat
                val dist = sqrt(dLat * dLat + dLon * dLon)
                if (dist <= degLonThreshold) {
                    grouped.add(candidate)
                    iterator.remove()
                }
            }

            val avgLat = grouped.map { it.location.latitude }.average()
            val avgLon = grouped.map { it.location.longitude }.average()
            clusters.add(
                MapCluster(
                    centerLat = avgLat,
                    centerLon = avgLon,
                    items = grouped
                )
            )
        }

        return clusters
    }

    fun hasDistinctCoordinates(cluster: MapCluster): Boolean {
        if (cluster.items.size <= 1) return false
        val first = cluster.items.first().location
        return cluster.items.any { item ->
            kotlin.math.abs(item.location.latitude - first.latitude) > 0.00015 ||
                kotlin.math.abs(item.location.longitude - first.longitude) > 0.00015
        }
    }
}
