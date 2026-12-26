package com.annonymous.gambartulis.util

import com.annonymous.gambartulis.model.GeocodedAddress
import com.annonymous.gambartulis.model.LocationData
import com.annonymous.gambartulis.model.TimeFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

object Formatters {
    private val DAY_NAMES = arrayOf(
        "Sunday",
        "Monday",
        "Tuesday",
        "Wednesday",
        "Thursday",
        "Friday",
        "Saturday"
    )

    fun formatDateTime(
        timestampMillis: Long,
        timeFormat: TimeFormat = TimeFormat.H24,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val cal = Calendar.getInstance(timeZone, Locale.US).apply {
            timeInMillis = timestampMillis
        }

        val dayName = DAY_NAMES[cal.get(Calendar.DAY_OF_WEEK) - 1]
        val dd = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        val mm = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val yyyy = cal.get(Calendar.YEAR)

        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val mins = cal.get(Calendar.MINUTE).toString().padStart(2, '0')

        val timeStr = when (timeFormat) {
            TimeFormat.H12 -> {
                val ampm = if (hour24 >= 12) "PM" else "AM"
                val hour12 = if (hour24 % 12 == 0) 12 else hour24 % 12
                "$hour12:$mins $ampm"
            }
            TimeFormat.H24 -> {
                val hh = hour24.toString().padStart(2, '0')
                "$hh:$mins"
            }
        }

        val offsetMinutes = timeZone.getOffset(timestampMillis) / 60_000
        val tzSign = if (offsetMinutes >= 0) "+" else "-"
        val absMinutes = abs(offsetMinutes)
        val tzHours = (absMinutes / 60).toString().padStart(2, '0')
        val tzMins = (absMinutes % 60).toString().padStart(2, '0')

        return "$dayName, $dd/$mm/$yyyy $timeStr GMT $tzSign$tzHours:$tzMins"
    }

    fun formatPhotoFilename(
        timestampMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val cal = Calendar.getInstance(timeZone, Locale.US).apply {
            timeInMillis = timestampMillis
        }
        val hh = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
        val min = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
        val sec = cal.get(Calendar.SECOND).toString().padStart(2, '0')
        val ms = cal.get(Calendar.MILLISECOND).toString().padStart(3, '0')
        val dd = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        val mm = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val yyyy = cal.get(Calendar.YEAR)
        return "${hh}_${min}_${sec}_${ms}_${dd}_${mm}_${yyyy}"
    }

    fun formatGalleryDateHeader(
        timestampMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val target = Calendar.getInstance(timeZone, Locale.US).apply {
            timeInMillis = timestampMillis
        }
        val today = Calendar.getInstance(timeZone, Locale.US).apply {
            timeInMillis = nowMillis
        }

        val isSameDay = target.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
            target.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
        if (isSameDay) return "Today"

        val yesterday = (today.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val isYesterday = target.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) &&
            target.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR)
        if (isYesterday) return "Yesterday"

        return SimpleDateFormat("d MMM yyyy", Locale.US).apply {
            this.timeZone = timeZone
        }.format(Date(timestampMillis))
    }

    fun formatFileSize(bytes: Long?): String {
        if (bytes == null || bytes < 0L) return "---"
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }

    fun formatAccuracy(accuracyMeters: Float?): String {
        if (accuracyMeters == null || accuracyMeters < 0f) return "---"
        return if (accuracyMeters < 10f) {
            String.format(Locale.US, "±%.1f m", accuracyMeters)
        } else {
            "±${accuracyMeters.roundToInt()} m"
        }
    }

    fun formatAltitude(altitudeMeters: Double?): String {
        if (altitudeMeters == null || altitudeMeters.isNaN()) return "---"
        return "${altitudeMeters.roundToInt()} m"
    }

    fun formatAddressTitle(address: GeocodedAddress?): String {
        if (address == null) return "---"
        val parts = listOfNotNull(address.district, address.region, address.country)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        return if (parts.isEmpty()) "---" else parts.joinToString(", ")
    }

    fun formatAddressDetail(address: GeocodedAddress?): String? {
        if (address == null || address.street.isNullOrBlank()) return null
        val parts = listOfNotNull(
            address.name,
            address.street,
            address.district,
            address.region,
            address.postalCode,
            address.country
        )
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        return parts.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    fun formatCoordinates(location: LocationData?): String {
        if (location == null) return "Lat ---° Long ---°"
        val lat = String.format(Locale.US, "%.6f", location.latitude)
        val lng = String.format(Locale.US, "%.6f", location.longitude)
        return "Lat $lat° Long $lng°"
    }
}
