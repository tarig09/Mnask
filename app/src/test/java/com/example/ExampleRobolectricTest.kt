package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LastKnownLocationEntity
import com.example.data.local.ManasikDatabase
import com.example.data.local.SeedData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Manasik localization`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("مناسك Manasik", appName)
    }

    @Test
    fun `offline Room database persists last known GPS and seeded content`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ManasikDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        db.guideDao().insertAll(SeedData.defaultGuideItems())
        db.placeDao().insertAll(SeedData.defaultPlaces())
        db.locationDao().saveLocation(
            LastKnownLocationEntity(
                id = 1,
                latitude = 21.422487,
                longitude = 39.826206,
                accuracyMeters = 4.5f,
                bearing = 90f,
                speedMps = 0f,
                altitude = 300.0,
                provider = "gps",
                updatedAtMillis = 1_700_000_000_000L
            )
        )

        val savedLoc = db.locationDao().getLastKnownLocation()
        assertNotNull(savedLoc)
        assertEquals(21.422487, savedLoc!!.latitude, 0.00001)
        assertEquals(9, db.guideDao().observeAllGuides().first().size)
        assertEquals(SeedData.defaultPlaces().size, db.placeDao().observeAllPlaces().first().size)
        db.close()
    }
}
