package com.example

import android.Manifest
import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.location.LocationAndParksService
import com.example.data.location.LocationPermissionLevel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FineLocationPermissionTest {

    @Test
    fun `getLocationPermissionLevel distinguishes NONE, APPROXIMATE, and PRECISE`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shadowApp = Shadows.shadowOf(context.applicationContext as Application)

        shadowApp.denyPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        assertEquals(LocationPermissionLevel.NONE, LocationAndParksService.getLocationPermissionLevel(context))
        assertFalse(LocationAndParksService.hasFineLocationPermission(context))
        assertFalse(LocationAndParksService.hasAnyLocationPermission(context))

        shadowApp.grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        assertEquals(LocationPermissionLevel.APPROXIMATE, LocationAndParksService.getLocationPermissionLevel(context))
        assertFalse(LocationAndParksService.hasFineLocationPermission(context))
        assertTrue(LocationAndParksService.hasAnyLocationPermission(context))

        shadowApp.grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        assertEquals(LocationPermissionLevel.PRECISE, LocationAndParksService.getLocationPermissionLevel(context))
        assertTrue(LocationAndParksService.hasFineLocationPermission(context))
        assertTrue(LocationAndParksService.hasAnyLocationPermission(context))
    }

    @Test
    fun `resolveCurrentLocation falls back cleanly when permission is denied`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val shadowApp = Shadows.shadowOf(context.applicationContext as Application)
        shadowApp.denyPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        val resolved = LocationAndParksService.resolveCurrentLocation(context)
        assertFalse(resolved.isLiveGps)
        assertFalse(resolved.hasPreciseLocation)
        assertEquals("Mission Dolores", resolved.neighborhoodLabel)
    }
}
