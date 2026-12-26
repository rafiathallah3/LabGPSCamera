package com.annonymous.gambartulis.util

import com.annonymous.gambartulis.model.GeocodedAddress
import com.annonymous.gambartulis.model.LocationData
import com.annonymous.gambartulis.model.ThemeMode
import com.annonymous.gambartulis.model.TimeFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class FormattersTest {

    @Test
    fun formatDateTime_24h_matchesReactNativeOutput() {
        val tz = TimeZone.getTimeZone("GMT+07:00")
        val cal = Calendar.getInstance(tz, Locale.US).apply {
            set(2026, Calendar.DECEMBER, 26, 21, 5, 9)
            set(Calendar.MILLISECOND, 0)
        }

        val formatted = Formatters.formatDateTime(cal.timeInMillis, TimeFormat.H24, tz)
        assertEquals("Saturday, 26/12/2026 21:05 GMT +07:00", formatted)
    }

    @Test
    fun formatDateTime_12h_formatsAmPmAndMidnightCorrectly() {
        val tz = TimeZone.getTimeZone("GMT-05:00")
        val midnight = Calendar.getInstance(tz, Locale.US).apply {
            set(2026, Calendar.JANUARY, 5, 0, 7, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val evening = Calendar.getInstance(tz, Locale.US).apply {
            set(2026, Calendar.JANUARY, 5, 19, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }

        assertEquals(
            "Monday, 05/01/2026 12:07 AM GMT -05:00",
            Formatters.formatDateTime(midnight.timeInMillis, TimeFormat.H12, tz)
        )
        assertEquals(
            "Monday, 05/01/2026 7:30 PM GMT -05:00",
            Formatters.formatDateTime(evening.timeInMillis, TimeFormat.H12, tz)
        )
    }

    @Test
    fun formatPhotoFilename_includesHoursMinutesSecondsMillisAndDate() {
        val tz = TimeZone.getTimeZone("GMT+07:00")
        val cal = Calendar.getInstance(tz, Locale.US).apply {
            set(2026, Calendar.DECEMBER, 26, 9, 4, 8)
            set(Calendar.MILLISECOND, 57)
        }
        val nextMs = Calendar.getInstance(tz, Locale.US).apply {
            set(2026, Calendar.DECEMBER, 26, 9, 4, 8)
            set(Calendar.MILLISECOND, 58)
        }

        assertEquals(
            "09_04_08_057_26_12_2026",
            Formatters.formatPhotoFilename(cal.timeInMillis, tz)
        )
        assertNotEquals(
            Formatters.formatPhotoFilename(cal.timeInMillis, tz),
            Formatters.formatPhotoFilename(nextMs.timeInMillis, tz)
        )
    }

    @Test
    fun formatGalleryDateHeader_handlesTodayYesterdayAndOlderDates() {
        val tz = TimeZone.getTimeZone("GMT+07:00")
        val now = Calendar.getInstance(tz, Locale.US).apply {
            set(2026, Calendar.DECEMBER, 27, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val earlierToday = Calendar.getInstance(tz, Locale.US).apply {
            set(2026, Calendar.DECEMBER, 27, 2, 15, 0)
        }.timeInMillis

        val yesterday = Calendar.getInstance(tz, Locale.US).apply {
            set(2026, Calendar.DECEMBER, 26, 23, 59, 0)
        }.timeInMillis

        val older = Calendar.getInstance(tz, Locale.US).apply {
            set(2026, Calendar.NOVEMBER, 9, 8, 30, 0)
        }.timeInMillis

        assertEquals("Today", Formatters.formatGalleryDateHeader(earlierToday, now, tz))
        assertEquals("Yesterday", Formatters.formatGalleryDateHeader(yesterday, now, tz))
        assertEquals("9 Nov 2026", Formatters.formatGalleryDateHeader(older, now, tz))
    }

    @Test
    fun formatFileSizeAccuracyAltitudeAndThemeMode() {
        assertEquals("---", Formatters.formatFileSize(null))
        assertEquals("512 B", Formatters.formatFileSize(512L))
        assertEquals("2.5 KB", Formatters.formatFileSize(2560L))
        assertEquals("2.50 MB", Formatters.formatFileSize((2.5 * 1024 * 1024).toLong()))

        assertEquals("---", Formatters.formatAccuracy(null))
        assertEquals("±4.5 m", Formatters.formatAccuracy(4.5f))
        assertEquals("±18 m", Formatters.formatAccuracy(18.4f))

        assertEquals("---", Formatters.formatAltitude(null))
        assertEquals("712 m", Formatters.formatAltitude(712.3))

        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("unknown"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromKey("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromKey("dark"))
    }

    @Test
    fun formatAddressAndCoordinates_matchExpectedFormat() {
        val address = GeocodedAddress(
            name = "IFLab",
            street = "Jl. Telekomunikasi",
            district = "Dayeuhkolot",
            region = "West Java",
            postalCode = "40257",
            country = "Indonesia"
        )
        assertEquals("Dayeuhkolot, West Java, Indonesia", Formatters.formatAddressTitle(address))
        assertEquals(
            "IFLab, Jl. Telekomunikasi, Dayeuhkolot, West Java, 40257, Indonesia",
            Formatters.formatAddressDetail(address)
        )
        assertNull(Formatters.formatAddressDetail(address.copy(street = null)))
        assertEquals("---", Formatters.formatAddressTitle(null))

        val loc = LocationData(latitude = -6.973316, longitude = 107.630348)
        assertEquals("Lat -6.973316° Long 107.630348°", Formatters.formatCoordinates(loc))
        assertEquals("Lat ---° Long ---°", Formatters.formatCoordinates(null))
    }
}
