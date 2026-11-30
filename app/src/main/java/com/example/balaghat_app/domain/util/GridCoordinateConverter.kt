package com.example.balaghat_app.domain.util

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class UtmCoordinate(
    val zone: Int,
    val band: Char,
    val easting: Double,
    val northing: Double
) {
    fun format(): String = String.format(
        Locale.US,
        "%d %c %d %d",
        zone,
        band,
        easting.roundToLong(),
        northing.roundToLong()
    )
}

data class MgrsCoordinate(
    val zone: Int,
    val band: Char,
    val square100k: String,
    val easting: Int,
    val northing: Int,
    val precision: Int = 5
) {
    fun format(): String {
        val fmt = "%0${precision}d"
        return String.format(
            Locale.US,
            "%d%c %s $fmt $fmt",
            zone,
            band,
            square100k,
            easting,
            northing
        )
    }
}

/**
 * Pure Kotlin WGS84 <-> UTM <-> MGRS coordinate converter following NGA/DMA TM 8358.2
 * and MGRS grid conventions (using latitude bands C..X omitting I and O).
 */
object GridCoordinateConverter {

    private const val WGS84_A = 6378137.0
    private const val WGS84_F = 1.0 / 298.257223563
    private val WGS84_E2 = WGS84_F * (2.0 - WGS84_F)
    private val WGS84_EP2 = WGS84_E2 / (1.0 - WGS84_E2)
    private const val UTM_K0 = 0.9996

    const val BAND_LETTERS = "CDEFGHJKLMNPQRSTUVWX"

    private val MGRS_COL_SETS = arrayOf(
        "ABCDEFGH", // zone % 3 == 1
        "JKLMNPQR", // zone % 3 == 2
        "STUVWXYZ"  // zone % 3 == 0
    )

    private val MGRS_ROW_SETS = arrayOf(
        "ABCDEFGHJKLMNPQRSTUV", // odd zones
        "FGHJKLMNPQRSTUVABCDE"  // even zones
    )

    fun isValidBandLetter(band: Char): Boolean =
        band.uppercaseChar() in BAND_LETTERS

    fun isSouthernBand(band: Char): Boolean {
        val idx = BAND_LETTERS.indexOf(band.uppercaseChar())
        return idx in 0..9 // C..M
    }

    fun bandLatitudeBounds(band: Char): Pair<Double, Double>? {
        val idx = BAND_LETTERS.indexOf(band.uppercaseChar())
        if (idx < 0) return null
        val minLat = -80.0 + idx * 8.0
        val maxLat = if (idx == 19) 84.0 else minLat + 8.0
        return minLat to maxLat
    }

    fun latitudeBand(latDeg: Double): Char? {
        if (latDeg < -80.0 || latDeg > 84.0) return null
        if (latDeg >= 72.0) return 'X'
        val idx = floor((latDeg + 80.0) / 8.0).toInt().coerceIn(0, 19)
        return BAND_LETTERS[idx]
    }

    fun resolveUtmZone(latDeg: Double, lonDeg: Double): Int {
        val normLon = normalizeLongitude(lonDeg)
        var zone = ((floor((normLon + 180.0) / 6.0)).toInt() % 60) + 1
        if (latDeg >= 56.0 && latDeg < 64.0 && normLon >= 3.0 && normLon < 12.0) {
            zone = 32
        } else if (latDeg >= 72.0 && latDeg <= 84.0) {
            zone = when {
                normLon >= 0.0 && normLon < 9.0 -> 31
                normLon >= 9.0 && normLon < 21.0 -> 33
                normLon >= 21.0 && normLon < 33.0 -> 35
                normLon >= 33.0 && normLon < 42.0 -> 37
                else -> zone
            }
        }
        return zone.coerceIn(1, 60)
    }

    fun toUtm(latDeg: Double, lonDeg: Double): UtmCoordinate? {
        if (!latDeg.isFinite() || !lonDeg.isFinite()) return null
        val band = latitudeBand(latDeg) ?: return null
        val normLon = normalizeLongitude(lonDeg)
        val zone = resolveUtmZone(latDeg, normLon)

        val latRad = Math.toRadians(latDeg)
        val lonRad = Math.toRadians(normLon)
        val lonOriginDeg = (zone - 1) * 6.0 - 180.0 + 3.0
        val lonOriginRad = Math.toRadians(lonOriginDeg)

        val sinLat = sin(latRad)
        val cosLat = cos(latRad)
        val tanLat = tan(latRad)

        val n = WGS84_A / sqrt(1.0 - WGS84_E2 * sinLat * sinLat)
        val t = tanLat * tanLat
        val c = WGS84_EP2 * cosLat * cosLat
        val a = cosLat * (lonRad - lonOriginRad)

        val e2 = WGS84_E2
        val e4 = e2 * e2
        val e6 = e4 * e2

        val m = WGS84_A * (
            (1.0 - e2 / 4.0 - 3.0 * e4 / 64.0 - 5.0 * e6 / 256.0) * latRad -
                (3.0 * e2 / 8.0 + 3.0 * e4 / 32.0 + 45.0 * e6 / 1024.0) * sin(2.0 * latRad) +
                (15.0 * e4 / 256.0 + 45.0 * e6 / 1024.0) * sin(4.0 * latRad) -
                (35.0 * e6 / 3072.0) * sin(6.0 * latRad)
            )

        val easting = UTM_K0 * n * (
            a +
                (1.0 - t + c) * a.pow(3) / 6.0 +
                (5.0 - 18.0 * t + t * t + 72.0 * c - 58.0 * WGS84_EP2) * a.pow(5) / 120.0
            ) + 500000.0

        var northing = UTM_K0 * (
            m + n * tanLat * (
                a * a / 2.0 +
                    (5.0 - t + 9.0 * c + 4.0 * c * c) * a.pow(4) / 24.0 +
                    (61.0 - 58.0 * t + t * t + 600.0 * c - 330.0 * WGS84_EP2) * a.pow(6) / 720.0
                )
            )
        if (latDeg < 0.0) {
            northing += 10000000.0
        }

        return UtmCoordinate(
            zone = zone,
            band = band,
            easting = easting,
            northing = northing
        )
    }

    fun utmToLatLon(
        zone: Int,
        band: Char,
        easting: Double,
        northing: Double
    ): Pair<Double, Double>? {
        val upperBand = band.uppercaseChar()
        if (zone !in 1..60 || !isValidBandLetter(upperBand)) return null
        if (!easting.isFinite() || !northing.isFinite()) return null
        if (easting < 0.0 || easting > 1000000.0 || northing < 0.0 || northing > 10000000.0) return null

        val southern = isSouthernBand(upperBand)
        val x = easting - 500000.0
        val y = if (southern) northing - 10000000.0 else northing

        val lonOriginDeg = (zone - 1) * 6.0 - 180.0 + 3.0
        val e2 = WGS84_E2
        val e4 = e2 * e2
        val e6 = e4 * e2
        val e1 = (1.0 - sqrt(1.0 - e2)) / (1.0 + sqrt(1.0 - e2))

        val m = y / UTM_K0
        val mu = m / (WGS84_A * (1.0 - e2 / 4.0 - 3.0 * e4 / 64.0 - 5.0 * e6 / 256.0))

        val e1p2 = e1 * e1
        val e1p3 = e1p2 * e1
        val e1p4 = e1p3 * e1

        val phi1Rad = mu +
            (3.0 * e1 / 2.0 - 27.0 * e1p3 / 32.0) * sin(2.0 * mu) +
            (21.0 * e1p2 / 16.0 - 55.0 * e1p4 / 32.0) * sin(4.0 * mu) +
            (151.0 * e1p3 / 96.0) * sin(6.0 * mu) +
            (1097.0 * e1p4 / 512.0) * sin(8.0 * mu)

        val sinPhi1 = sin(phi1Rad)
        val cosPhi1 = cos(phi1Rad)
        val tanPhi1 = tan(phi1Rad)
        if (abs(cosPhi1) < 1e-12) return null

        val n1 = WGS84_A / sqrt(1.0 - e2 * sinPhi1 * sinPhi1)
        val t1 = tanPhi1 * tanPhi1
        val c1 = WGS84_EP2 * cosPhi1 * cosPhi1
        val r1 = WGS84_A * (1.0 - e2) / (1.0 - e2 * sinPhi1 * sinPhi1).pow(1.5)
        val d = x / (n1 * UTM_K0)

        val d2 = d * d
        val d3 = d2 * d
        val d4 = d3 * d
        val d5 = d4 * d
        val d6 = d5 * d

        val latRad = phi1Rad - (n1 * tanPhi1 / r1) * (
            d2 / 2.0 -
                (5.0 + 3.0 * t1 + 10.0 * c1 - 4.0 * c1 * c1 - 9.0 * WGS84_EP2) * d4 / 24.0 +
                (61.0 + 90.0 * t1 + 298.0 * c1 + 45.0 * t1 * t1 - 252.0 * WGS84_EP2 - 3.0 * c1 * c1) * d6 / 720.0
            )

        val lonRadOffset = (
            d -
                (1.0 + 2.0 * t1 + c1) * d3 / 6.0 +
                (5.0 - 2.0 * c1 + 28.0 * t1 - 3.0 * c1 * c1 + 8.0 * WGS84_EP2 + 24.0 * t1 * t1) * d5 / 120.0
            ) / cosPhi1

        val latDeg = latRad * 180.0 / PI
        val lonDeg = normalizeLongitude(lonOriginDeg + (lonRadOffset * 180.0 / PI))

        if (latDeg !in -85.0..85.0 || lonDeg !in -180.0..180.0) return null
        return latDeg to lonDeg
    }

    fun toMgrs(latDeg: Double, lonDeg: Double, precision: Int = 5): MgrsCoordinate? {
        val utm = toUtm(latDeg, lonDeg) ?: return null
        val p = precision.coerceIn(1, 5)
        val eastingRounded = utm.easting.roundToInt().coerceAtLeast(0)
        val northingRounded = utm.northing.roundToInt().coerceAtLeast(0)

        val colIndex1Based = (eastingRounded / 100000).coerceIn(1, 8)
        val colSetIdx = when (utm.zone % 3) {
            1 -> 0
            2 -> 1
            else -> 2
        }
        val colLetter = MGRS_COL_SETS[colSetIdx][colIndex1Based - 1]

        val rowSetIdx = if (utm.zone % 2 == 1) 0 else 1
        val rowIdx = (northingRounded / 100000) % 20
        val rowLetter = MGRS_ROW_SETS[rowSetIdx][rowIdx]

        val divisor = 10.0.pow(5 - p).toInt()
        val eRem = (eastingRounded % 100000) / divisor
        val nRem = (northingRounded % 100000) / divisor

        return MgrsCoordinate(
            zone = utm.zone,
            band = utm.band,
            square100k = "$colLetter$rowLetter",
            easting = eRem,
            northing = nRem,
            precision = p
        )
    }

    fun mgrsToLatLon(
        zone: Int,
        band: Char,
        square100k: String,
        eastingDigits: String,
        northingDigits: String
    ): Pair<Double, Double>? {
        val upperBand = band.uppercaseChar()
        val cleanSquare = square100k.trim().uppercase(Locale.US)
        if (zone !in 1..60 || !isValidBandLetter(upperBand) || cleanSquare.length != 2) return null

        val eDigits = eastingDigits.trim()
        val nDigits = northingDigits.trim()
        if (eDigits.isEmpty() || nDigits.isEmpty() || eDigits.length != nDigits.length || eDigits.length > 5) {
            return null
        }
        val eVal = eDigits.toIntOrNull() ?: return null
        val nVal = nDigits.toIntOrNull() ?: return null

        val colSetIdx = when (zone % 3) {
            1 -> 0
            2 -> 1
            else -> 2
        }
        val colIdx = MGRS_COL_SETS[colSetIdx].indexOf(cleanSquare[0])
        if (colIdx < 0) return null

        val rowSetIdx = if (zone % 2 == 1) 0 else 1
        val rowIdx = MGRS_ROW_SETS[rowSetIdx].indexOf(cleanSquare[1])
        if (rowIdx < 0) return null

        val multiplier = 10.0.pow(5 - eDigits.length)
        val easting = (colIdx + 1) * 100000.0 + eVal * multiplier
        val northingBase = rowIdx * 100000.0 + nVal * multiplier

        val bounds = bandLatitudeBounds(upperBand) ?: return null
        val (minLat, maxLat) = bounds
        val midLat = (minLat + maxLat) / 2.0

        var bestLatLon: Pair<Double, Double>? = null
        var bestDistance = Double.MAX_VALUE

        for (cycle in 0..5) {
            val candidateNorthing = cycle * 2000000.0 + northingBase
            val latLon = utmToLatLon(zone, upperBand, easting, candidateNorthing) ?: continue
            val lat = latLon.first
            if (lat in (minLat - 0.15)..(maxLat + 0.15)) {
                val dist = abs(lat - midLat)
                if (dist < bestDistance) {
                    bestDistance = dist
                    bestLatLon = latLon
                }
            }
        }
        return bestLatLon
    }

    private fun normalizeLongitude(lonDeg: Double): Double {
        var lon = lonDeg % 360.0
        if (lon >= 180.0) lon -= 360.0
        if (lon < -180.0) lon += 360.0
        return lon
    }
}
