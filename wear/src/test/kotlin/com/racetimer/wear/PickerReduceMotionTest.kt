package com.racetimer.wear

import android.content.ContentResolver
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import com.racetimer.shared.BOX_ALERT_PRESET_SECONDS
import com.racetimer.wear.ui.LeadInPickerScreen
import com.racetimer.wear.ui.REDUCE_MOTION
import com.racetimer.wear.ui.RaceTimerTheme
import com.racetimer.wear.ui.SequencePickerScreen
import com.racetimer.wear.ui.readReduceMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/**
 * The pickers open on a platform that refuses the `reduce_motion` read (#318).
 *
 * Stock Wear OS 5 enforces `reduce_motion`'s readable-up-to-targetSdk-34 annotation; this module
 * targets 35, and Wear Compose 1.3.0's `ScalingLazyColumn` reads the key unguarded, so the sequence
 * picker crashed with `SecurityException`. Robolectric's settings never refuse anything, so
 * [ReduceMotionSettings] puts the refusal back, worded as the emulator worded it. It names the key
 * itself rather than reading [REDUCE_MOTION], which is asserted equal here: a test that took the
 * key from the code under test would follow a typo in it.
 *
 * Each picker test also asserts the setting **was asked for**. Without that, a picker that stopped
 * reaching the setting at all — a library change, a screen no longer built on `ScalingLazyColumn` —
 * would pass here while proving nothing about the guard.
 */
@RunWith(RobolectricTestRunner::class)
@Config(shadows = [ReduceMotionSettings::class])
class PickerReduceMotionTest {

    @Before
    fun reset() {
        ReduceMotionSettings.refuse = true
        ReduceMotionSettings.value = 0
        ReduceMotionSettings.reads = 0
    }

    /** Composes [content] in a real activity and lets it measure, which is where the read happens. */
    private fun show(content: @Composable () -> Unit) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent { RaceTimerTheme { content() } }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
    }

    @Test
    fun `the sequence picker opens when the reduce-motion read is refused`() {
        show { SequencePickerScreen(onSequenceSelected = {}) }
        assertTrue("the picker never asked for reduce_motion", ReduceMotionSettings.reads > 0)
    }

    @Test
    fun `the lead-in picker opens when the reduce-motion read is refused`() {
        show { LeadInPickerScreen(lastUsedSeconds = BOX_ALERT_PRESET_SECONDS.first(), onAlertSelected = {}) }
        assertTrue("the picker never asked for reduce_motion", ReduceMotionSettings.reads > 0)
    }

    @Test
    fun `the guard reads the key the platform names`() {
        assertEquals(ReduceMotionSettings.REDUCE_MOTION, REDUCE_MOTION)
    }

    @Test
    fun `a refused read is answered as no reduced motion`() {
        assertFalse(readReduceMotion(resolver()))
        assertEquals(1, ReduceMotionSettings.reads)
    }

    /** The guard must not cost the setting where it can be read, as on the SM-R925U. */
    @Test
    fun `a readable setting is still honoured`() {
        ReduceMotionSettings.refuse = false
        ReduceMotionSettings.value = 1
        assertTrue(readReduceMotion(resolver()))
        ReduceMotionSettings.value = 0
        assertFalse(readReduceMotion(resolver()))
    }

    private fun resolver(): ContentResolver = RuntimeEnvironment.getApplication().contentResolver
}
