package com.roadshield.app.engine

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Formats speed and distance using US Imperial (MPH, miles, feet) by default,
 * with user-selectable Metric (KM/H, km, meters) support.
 */
object UnitsFormatter {
    private const val MPS_TO_MPH = 2.23694
    private const val MPS_TO_KPH = 3.6
    private const val METERS_TO_FEET = 3.28084
    private const val METERS_TO_MILES = 0.000621371
    private const val MPH_TO_KPH = 1.60934

    fun speedValue(speedMps: Double, useMetric: Boolean): Int =
        if (useMetric) (speedMps * MPS_TO_KPH).roundToInt() else (speedMps * MPS_TO_MPH).roundToInt()

    fun speedUnitLabel(useMetric: Boolean): String = if (useMetric) "KM/H" else "MPH"

    fun speedLimitValue(limitMph: Int, useMetric: Boolean): Int =
        if (useMetric) (limitMph * MPH_TO_KPH).roundToInt() else limitMph

    fun formatDistance(meters: Double, useMetric: Boolean): String {
        if (useMetric) {
            return if (meters >= 1000.0) {
                String.format(Locale.US, "%.1f km", meters / 1000.0)
            } else {
                "${meters.roundToInt()} m"
            }
        }
        val feet = meters * METERS_TO_FEET
        return if (feet >= 1000.0) {
            String.format(Locale.US, "%.2f mi", meters * METERS_TO_MILES)
        } else {
            val rounded = ((feet / 50.0).roundToInt() * 50).coerceAtLeast(50)
            "$rounded ft"
        }
    }
}
