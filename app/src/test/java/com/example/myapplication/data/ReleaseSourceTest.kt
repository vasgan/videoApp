package com.example.myapplication.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ReleaseSourceTest {
    @Test
    fun posterUrlsResolveAfterAnilibertyIsAccessedFirst() {
        val sourceValue = ReleaseSource.Aniliberty.value

        assertEquals(
            "https://aniliberty.top/posters/cover.jpg",
            ReleaseSource.posterUrl(sourceValue, "posters/cover.jpg")
        )
        assertEquals(
            "https://example.com/cover.jpg",
            ReleaseSource.posterUrl(ReleaseSource.DreamCast.value, "//example.com/cover.jpg")
        )
        assertEquals("posters/cover.jpg", ReleaseSource.posterUrl("unknown", "posters/cover.jpg"))
    }
}
