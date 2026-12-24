package com.yuukifst.orpheus.baselineprofile

import android.view.KeyEvent
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

/**
 * Walks the app the way it is used and records which code to compile ahead of time. A screen or button that
 * is not there fails the run, so a journey left behind by a redesign cannot quietly record less code.
 * Needs music on the phone and a network connection.
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    private var libraryReady = false

    @Test
    fun generateStartupProfile() = collect(includeInStartupProfile = true) {}

    @Test
    fun generateBaselineProfile() = collect(includeInStartupProfile = false) {
        browseLibrary()
        useLocalPlayer()
        openSettings()
        searchYouTube()
        click("Downloads")
        scrollDownAndUp()
    }

    private fun collect(includeInStartupProfile: Boolean, journey: MacrobenchmarkScope.() -> Unit) {
        val packageName = benchmarkTargetPackageName()
        rule.collect(
            packageName = packageName,
            includeInStartupProfile = includeInStartupProfile,
            maxIterations = 5,
            stableIterations = 3,
        ) {
            setupBenchmarkPermissions(packageName)
            if (!libraryReady) {
                startApp(packageName, rebuildLibrary = true)
                Thread.sleep(LIBRARY_REBUILD_MS)
                libraryReady = true
            }
            startApp(packageName, rebuildLibrary = false)
            find("Offline")
            journey()
            pressHome()
        }
    }

    // The rebuild flag also marks the first-run setup as done.
    private fun MacrobenchmarkScope.startApp(packageName: String, rebuildLibrary: Boolean) {
        pressHome()
        killProcess()
        startActivityAndWait { intent ->
            intent.putExtra(BENCHMARK_EXTRA, true)
            intent.putExtra(BENCHMARK_REBUILD_DATABASE_EXTRA, rebuildLibrary)
        }
        waitForAppForeground("After starting the app", packageName)
        settle()
    }

    /** The library pages sit in the order Liked, Playlists, Offline, Albums, Artists. */
    private fun MacrobenchmarkScope.browseLibrary() {
        click("Offline")
        scrollDownAndUp()
        repeat(2) { // Albums, then Artists
            swipe(0.9f, 0.5f, 0.1f, 0.5f, steps = 12)
            scrollDownAndUp()
            openRow()
            scrollDownAndUp()
            back()
        }
        repeat(4) { swipe(0.1f, 0.5f, 0.9f, 0.5f, steps = 12) }
        click("Offline")
    }

    // After a scroll the same height may fall between two rows, so the next height is tried.
    private fun MacrobenchmarkScope.openRow() {
        for (y in listOf(0.54f, 0.5f, 0.58f)) {
            tap(0.4f, y)
            if (!device.hasObject(By.desc(pattern("Settings")))) return
        }
        throw IllegalStateException("No album or artist opened; the journey no longer matches the app")
    }

    private fun MacrobenchmarkScope.useLocalPlayer() {
        tap(0.4f, 0.54f)
        openPlayer()
        swipe(0.8f, 0.4f, 0.2f, 0.4f, steps = 20)
        swipe(0.2f, 0.4f, 0.8f, 0.4f, steps = 20)
        click("Queue")
        swipe(0.5f, 0.75f, 0.5f, 0.45f, steps = 30)
        back()
        closePlayer()
        openPlayer()
        swipe(0.5f, 0.15f, 0.5f, 0.9f, steps = 20)
    }

    private fun MacrobenchmarkScope.openPlayer() {
        click("Orpheus player sheet collapsed.*")
        find("Collapse player")
    }

    private fun MacrobenchmarkScope.closePlayer() = click("Collapse player")

    private fun MacrobenchmarkScope.openSettings() {
        click("Settings")
        SETTINGS_SCREENS.forEach { title ->
            scrollTo(title)
            click(title)
            scrollDownAndUp()
            back()
        }
        back()
    }

    private fun MacrobenchmarkScope.searchYouTube() {
        click("Search")
        click("Search YouTube")
        device.executeShellCommand("input text big%sbuck%sbunny")
        device.pressKeyCode(KeyEvent.KEYCODE_ENTER)
        Thread.sleep(SEARCH_MS)
        back() // closes the keyboard
        scrollDownAndUp()
        tap(0.5f, 0.215f)
        Thread.sleep(SEARCH_MS)
        device.executeShellCommand("input keyevent MEDIA_PAUSE")
    }

    private fun MacrobenchmarkScope.scrollTo(label: String) {
        repeat(4) {
            if (device.hasObject(By.text(pattern(label)))) return
            swipe(0.5f, 0.7f, 0.5f, 0.4f, steps = 40)
        }
    }

    private fun MacrobenchmarkScope.find(label: String): UiObject2 {
        val pattern = pattern(label)
        val deadline = System.currentTimeMillis() + FIND_MS
        while (System.currentTimeMillis() < deadline) {
            assertAppForeground("Looking for '$label'")
            (device.findObject(By.desc(pattern)) ?: device.findObject(By.text(pattern)))?.let { return it }
            device.wait(Until.hasObject(By.desc(pattern)), 200L)
        }
        throw IllegalStateException("'$label' is not on screen; the journey no longer matches the app")
    }

    private fun MacrobenchmarkScope.click(label: String) {
        val center = find(label).visibleCenter
        device.click(center.x, center.y)
        settle()
    }

    private fun MacrobenchmarkScope.tap(x: Float, y: Float) {
        assertAppForeground("Before a tap")
        device.click((device.displayWidth * x).toInt(), (device.displayHeight * y).toInt())
        settle()
    }

    private fun MacrobenchmarkScope.swipe(fromX: Float, fromY: Float, toX: Float, toY: Float, steps: Int) {
        assertAppForeground("Before a swipe")
        val (width, height) = device.displayWidth to device.displayHeight
        device.swipe(
            (width * fromX).toInt(),
            (height * fromY).toInt(),
            (width * toX).toInt(),
            (height * toY).toInt(),
            steps,
        )
        settle()
    }

    private fun MacrobenchmarkScope.scrollDownAndUp() {
        swipe(0.5f, 0.75f, 0.5f, 0.35f, steps = 12)
        swipe(0.5f, 0.35f, 0.5f, 0.75f, steps = 12)
    }

    private fun MacrobenchmarkScope.back() {
        device.pressBack()
        settle()
        assertAppForeground("After going back")
    }

    private fun settle() = Thread.sleep(SETTLE_MS)

    private companion object {
        const val LIBRARY_REBUILD_MS = 20_000L
        const val SEARCH_MS = 5_000L
        const val FIND_MS = 10_000L
        const val SETTLE_MS = 900L

        val SETTINGS_SCREENS = listOf(
            "Music Management",
            "Appearance",
            "Playback",
            "Behavior",
            "Equalizer",
            "About",
        )

        fun pattern(label: String): Pattern = Pattern.compile(label, Pattern.CASE_INSENSITIVE)
    }
}
