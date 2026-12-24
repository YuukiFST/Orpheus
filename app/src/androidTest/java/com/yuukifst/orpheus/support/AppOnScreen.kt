package com.yuukifst.orpheus.support

import android.app.Activity
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.rules.ExternalResource

/**
 * Keeps an empty screen of the app in front: Android 15 gives audio focus only to an app that is on screen or
 * already playing. ActivityScenario does the same but needs 45 s to close on a real phone.
 */
class AppOnScreen : ExternalResource() {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private lateinit var activity: Activity

    override fun before() {
        activity = instrumentation.startActivitySync(
            Intent(instrumentation.targetContext, ComponentActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    override fun after() {
        instrumentation.runOnMainSync { activity.finish() }
    }
}
