package com.example.domain

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Computes accurate great-circle Qibla bearing (clockwise degrees from True North)
 * and distance in kilometres toward the Holy Kaaba in Makkah.
 */
object QiblaCalculator {
    const val KAABA_LAT = 21.4225
    const val KAABA_LON = 39.8262
    private const val EARTH_RADIUS_KM = 6371.0

    fun bearingDegreesFromNorth(latitude: Double, longitude: Double): Double {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LAT)
        val deltaLambda = Math.toRadians(KAABA_LON - longitude)

        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        val theta = atan2(y, x)
        return (Math.toDegrees(theta) + 360.0) % 360.0
    }

    fun distanceToKaabaKm(latitude: Double, longitude: Double): Double {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LAT)
        val dPhi = Math.toRadians(KAABA_LAT - latitude)
        val dLambda = Math.toRadians(KAABA_LON - longitude)

        val a = sin(dPhi / 2.0) * sin(dPhi / 2.0) +
            cos(phi1) * cos(phi2) * sin(dLambda / 2.0) * sin(dLambda / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return EARTH_RADIUS_KM * c
    }

    /**
     * Shortest signed angular delta (-180..180] from device heading to Qibla bearing.
     * Near 0 means the top of the phone points directly toward the Kaaba.
     */
    fun relativeQiblaAngle(deviceAzimuthDeg: Float, qiblaBearingDeg: Double): Float {
        var delta = (qiblaBearingDeg - deviceAzimuthDeg).toFloat() % 360f
        if (delta > 180f) delta -= 360f
        if (delta <= -180f) delta += 360f
        return delta
    }

    /**
     * Shortest signed angular delta in [-180, 180) from [fromDeg] to [toDeg],
     * safely handling arbitrary wrapped or unwrapped input angles.
     */
    fun shortestAngleDelta(fromDeg: Float, toDeg: Float): Float {
        return (((toDeg - fromDeg + 540f) % 360f) + 360f) % 360f - 180f
    }

    /**
     * Advances a continuous (unwrapped) angle toward [targetWrappedDeg] along
     * the shortest arc so crossing 359° <-> 0° never spins nearly a full circle.
     */
    fun unwrapAngle(currentContinuousDeg: Float, targetWrappedDeg: Float): Float {
        return currentContinuousDeg + shortestAngleDelta(currentContinuousDeg, targetWrappedDeg)
    }

    fun cardinalDirectionLabel(degrees: Double): String {
        val normalized = ((degrees % 360.0) + 360.0) % 360.0
        return when {
            normalized >= 337.5 || normalized < 22.5 -> "N"
            normalized < 67.5 -> "NE"
            normalized < 112.5 -> "E"
            normalized < 157.5 -> "SE"
            normalized < 202.5 -> "S"
            normalized < 247.5 -> "SW"
            normalized < 292.5 -> "W"
            else -> "NW"
        }
    }
}
