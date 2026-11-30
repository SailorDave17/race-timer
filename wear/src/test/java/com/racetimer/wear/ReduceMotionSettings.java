package com.racetimer.wear;

import android.content.ContentResolver;
import android.provider.Settings;

import org.robolectric.annotation.Implementation;
import org.robolectric.annotation.Implements;
import org.robolectric.shadows.ShadowSettings;

/**
 * {@code Settings.Global.getInt} answering {@code reduce_motion} the way a platform enforcing its
 * readable-up-to-targetSdk-34 annotation does when {@link #refuse} is set, and with {@link #value}
 * otherwise (#318). Opt-in per test class, like the shadows in {@code TestShadows.kt}.
 *
 * <p><b>Java, not Kotlin, and it extends Robolectric's own shadow.</b> A shadow class replaces the
 * stock one for its class, and the activity reads {@code Settings.Global} on start (through the
 * two-argument {@code getInt}, from {@code GraphicsEnvironment}), which without the stock shadow's
 * store reaches a null provider. Extending keeps that store. The stock shadow already declares this
 * static {@code getInt}, and only Java can hide a static with one of the same signature: Kotlin
 * reports it as an accidental override.
 *
 * <p>Every other key goes through to the stock store.
 */
@Implements(Settings.Global.class)
public class ReduceMotionSettings extends ShadowSettings.ShadowGlobal {

    /** The framework's hidden {@code Settings.Global.Wearable.REDUCE_MOTION}. */
    static final String REDUCE_MOTION = "reduce_motion";

    public static boolean refuse = true;
    public static int value = 0;
    public static int reads = 0;

    @Implementation
    protected static int getInt(ContentResolver resolver, String name, int def) {
        if (!REDUCE_MOTION.equals(name)) {
            String stored = Settings.Global.getString(resolver, name);
            if (stored == null) return def;
            try {
                return Integer.parseInt(stored);
            } catch (NumberFormatException e) {
                return def;
            }
        }
        reads++;
        if (refuse) {
            throw new SecurityException(
                "Settings key: <reduce_motion> is only readable to apps with targetSdkVersion "
                    + "lower than or equal to: 34");
        }
        return value;
    }
}
