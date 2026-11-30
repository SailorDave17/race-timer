package com.racetimer.wear.ui

import android.content.ContentResolver
import android.provider.Settings
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.wear.compose.foundation.ExperimentalWearFoundationApi
import androidx.wear.compose.foundation.ReduceMotion

/**
 * The system's reduce-motion setting, read so that a refusal is an answer rather than a crash (#318).
 *
 * Wear Compose 1.3.0's default [androidx.wear.compose.foundation.LocalReduceMotion] reads
 * `Settings.Global` `reduce_motion` with no guard. That key is annotated readable only up to
 * targetSdk 34, and this module targets 35, so a platform that enforces the annotation throws
 * `SecurityException` the first time a `ScalingLazyColumn` composes. *Measured* on the stock Wear OS
 * 5 emulator: tapping the sequence name crashed the app. The SM-R925U's settings provider does not
 * enforce it, which is why the watch never showed the crash. Both pickers are `ScalingLazyColumn`s.
 *
 * This is Wear Compose 1.4.1's own fix, read from its source: the same `getInt`, with
 * `SecurityException` caught and answered `false`. 1.3.0's `LocalReduceMotion` is providable, so
 * [RaceTimerTheme] provides this instead of bumping the library (owner decision on #318: a bump to
 * 1.4 moves the watch onto Compose 1.7 and changes list screens visibly). **Delete it when Wear
 * Compose reaches 1.4.1 or later**, where the default does the same thing.
 *
 * One difference from both library versions, on purpose: no `ContentObserver`. The value is read
 * when a screen that asks for it enters composition, so a change to the setting reaches the next
 * picker opened rather than one already on screen. The setting changes in the system menu, not
 * mid-race, and an observer is a registration the app would have to own.
 */
@OptIn(ExperimentalWearFoundationApi::class)
internal val GuardedReduceMotion = ReduceMotion {
    val resolver = LocalContext.current.applicationContext.contentResolver
    remember(resolver) { readReduceMotion(resolver) }
}

/** `true` when the system asks for reduced motion; `false` when it does not, or refuses to say. */
internal fun readReduceMotion(resolver: ContentResolver): Boolean = try {
    Settings.Global.getInt(resolver, REDUCE_MOTION, REDUCE_MOTION_DEFAULT) == 1
} catch (e: SecurityException) {
    false
}

/** The framework's `Settings.Global.Wearable.REDUCE_MOTION`, which is hidden API. */
internal const val REDUCE_MOTION = "reduce_motion"
private const val REDUCE_MOTION_DEFAULT = 0
