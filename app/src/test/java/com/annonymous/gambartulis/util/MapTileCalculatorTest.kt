package com.annonymous.gambartulis.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MapTileCalculatorTest {

    @Test
    fun getMapTile_bandungCoordinates_producesExpectedMercatorTileAndFractions() {
        val tile = MapTileCalculator.getMapTile(
            lat = -6.973316,
            lng = 107.630348,
            apiKey = "TEST_KEY"
        )

        // Exact Web Mercator tile at zoom 17 for (-6.973316, 107.630348): x=104723, y=68081
        assertEquals(
            "https://api.maptiler.com/tiles/satellite-v2/17/104723/68081.jpg?key=TEST_KEY",
            tile.url
        )
        assertEquals(0.0138f, tile.xFraction, 0.001f)
        assertEquals(0.1982f, tile.yFraction, 0.001f)
        assertTrue(tile.xFraction in 0f..1f)
        assertTrue(tile.yFraction in 0f..1f)
    }

    @Test
    fun getMapTile_nullIsland_centersAtMidGrid() {
        val tile = MapTileCalculator.getMapTile(lat = 0.0, lng = 0.0, apiKey = "KEY")
        assertEquals(
            "https://api.maptiler.com/tiles/satellite-v2/17/65536/65536.jpg?key=KEY",
            tile.url
        )
        assertEquals(0f, tile.xFraction, 0.001f)
        assertEquals(0f, tile.yFraction, 0.001f)
    }
}
