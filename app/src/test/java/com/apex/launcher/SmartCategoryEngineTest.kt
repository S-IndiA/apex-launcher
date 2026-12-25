package com.apex.launcher

import com.apex.launcher.data.SmartCategoryEngine
import com.apex.launcher.model.AppInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartCategoryEngineTest {

    private fun app(pkg: String, label: String) = AppInfo(
        packageName = pkg,
        activityName = "$pkg.Main",
        label = label,
        userSerialNumber = 0L,
        isWorkProfile = false,
    )

    @Test
    fun travelMergesMapsAndVehicleOemApps() {
        val apps = listOf(
            app("com.google.android.apps.maps", "Maps"),
            app("com.hyundai.myhyundai", "MyHyundai"),
            app("com.ather.companion", "Ather"),
            app("com.tesla.mobile", "Tesla"),
            app("com.google.android.projection.gearhead", "Android Auto"),
        )
        val result = SmartCategoryEngine.categorizeAll(apps, emptyMap())
        assertTrue(result.all { it.category == "Travel" })
    }

    @Test
    fun entertainmentMergesVideoAndMusic() {
        val apps = listOf(
            app("com.google.android.youtube", "YouTube"),
            app("com.spotify.music", "Spotify"),
            app("com.netflix.mediaclient", "Netflix"),
        )
        val result = SmartCategoryEngine.categorizeAll(apps, emptyMap())
        assertTrue(result.all { it.category == "Entertainment" })
    }

    @Test
    fun oemSuiteCreatedOnlyWithMultipleApps() {
        val singleSamsung = listOf(app("com.samsung.android.notes", "Samsung Notes"))
        val resSingle = SmartCategoryEngine.categorizeAll(singleSamsung, emptyMap())
        assertEquals("Productivity", resSingle.first().category)

        val multiSamsung = listOf(
            app("com.samsung.android.notes", "Samsung Notes"),
            app("com.samsung.android.calendar", "Samsung Calendar"),
        )
        val resMulti = SmartCategoryEngine.categorizeAll(multiSamsung, emptyMap())
        assertTrue(resMulti.all { it.category == "Samsung" })
    }

    @Test
    fun workProfileFolderSeparatesWorkAppsFromPersonalCategories() {
        val personalApp = app("com.google.android.apps.maps", "Maps")
        val workApp = AppInfo(
            packageName = "com.slack",
            activityName = "com.slack.Main",
            label = "Slack",
            userSerialNumber = 10L,
            isWorkProfile = true,
        )
        val all = SmartCategoryEngine.categorizeAll(listOf(personalApp, workApp), emptyMap())
        val personalOnly = all.filter { !it.isWorkProfile }
        val workOnly = all.filter { it.isWorkProfile }
        assertEquals(1, personalOnly.size)
        assertEquals(1, workOnly.size)
        assertEquals("Travel", personalOnly.first().category)
        assertTrue(workOnly.none { it in personalOnly })
    }
}
