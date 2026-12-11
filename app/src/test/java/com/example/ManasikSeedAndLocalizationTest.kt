package com.example

import com.example.data.local.SeedData
import com.example.i18n.AppLanguage
import com.example.i18n.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ManasikSeedAndLocalizationTest {

    @Test
    fun `all four requested languages are supported with correct RTL flags`() {
        assertTrue(AppLanguage.AR.isRtl)
        assertTrue(AppLanguage.UR.isRtl)
        assertFalse(AppLanguage.EN.isRtl)
        assertFalse(AppLanguage.FR.isRtl)

        AppLanguage.entries.forEach { lang ->
            val s = stringsFor(lang)
            assertTrue(s.appTitle.isNotBlank())
            assertTrue(s.navHome.isNotBlank())
            assertTrue(s.navMap.isNotBlank())
            assertTrue(s.navGuide.isNotBlank())
            assertTrue(s.navGroups.isNotBlank())
            assertTrue(s.navMore.isNotBlank())
        }
    }

    @Test
    fun `seed guide items cover all nine Hajj and Umrah sections in four languages`() {
        val guides = SeedData.defaultGuideItems()
        val categories = guides.map { it.category }.toSet()
        val expected = setOf(
            "IHRAM", "UMRAH", "TAWAF", "SAI",
            "ARAFAH", "MUZDALIFAH", "JAMARAT", "HADY", "TASHREEQ"
        )
        assertEquals(expected, categories)
        guides.forEach { item ->
            AppLanguage.entries.forEach { lang ->
                assertTrue(item.title(lang).isNotBlank())
                assertTrue(item.summary(lang).isNotBlank())
                assertTrue(item.details(lang).isNotBlank())
            }
        }
    }

    @Test
    fun `seed places contain Haramain, Miqats, Mashaer, Medical, and Mazarats with valid coordinates`() {
        val places = SeedData.defaultPlaces()
        assertTrue(places.any { it.category == "HARAM" })
        assertTrue(places.any { it.category == "NABAWI" })
        assertTrue(places.any { it.category == "MIQAT" })
        assertTrue(places.any { it.category == "MASHAER" })
        assertTrue(places.any { it.category == "MEDICAL" })
        assertTrue(places.count { it.isMazar } >= 5)
        places.forEach { place ->
            assertTrue(place.latitude in 19.0..26.0)
            assertTrue(place.longitude in 38.0..42.0)
        }
    }
}
