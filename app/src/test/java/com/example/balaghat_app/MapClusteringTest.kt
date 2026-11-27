package com.example.balaghat_app

import com.example.balaghat_app.domain.model.Report
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.model.ReportType
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.ui.map.MapClusterer
import com.example.balaghat_app.ui.map.MapPinItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapClusteringTest {

    private fun makePin(id: Long, lat: Double, lon: Double): MapPinItem {
        val loc = ReportLocation(id = id, reportId = id, latitude = lat, longitude = lon)
        val details = ReportWithDetails(
            report = Report(id = id, typeId = 1L, title = "R$id", description = "", reportDate = 1000L),
            type = ReportType(id = 1L, name = "عام"),
            locations = listOf(loc),
            attachments = emptyList()
        )
        return MapPinItem(reportDetails = details, location = loc)
    }

    @Test
    fun clusterPins_mergesNearbyPinsAtLowZoomAndSeparatesDistantPins() {
        val nearA = makePin(1L, 24.7136, 46.6753)
        val nearB = makePin(2L, 24.7138, 46.6755)
        val farC = makePin(3L, 21.4858, 39.1925)

        val clusters = MapClusterer.clusterPins(listOf(nearA, nearB, farC), zoomLevel = 10.0)
        assertEquals(2, clusters.size)
        val merged = clusters.first { it.isCluster }
        assertEquals(2, merged.items.size)
        assertTrue(MapClusterer.hasDistinctCoordinates(merged))

        val single = clusters.first { !it.isCluster }
        assertFalse(single.isCluster)
        assertEquals(1, single.items.size)
    }
}
