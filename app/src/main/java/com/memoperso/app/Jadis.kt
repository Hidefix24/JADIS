package com.memoperso.app

import android.os.Build

object Jadis {
    val disponible = Build.VERSION.SDK_INT >= 28 && Build.SUPPORTED_ABIS.contains("arm64-v8a") && charger()

    private fun charger(): Boolean = try {
        System.loadLibrary("jadis")
        true
    } catch (_: UnsatisfiedLinkError) {
        // Un émulateur compatible ARM64 peut lancer le processus en x86.
        false
    }

    external fun age(year: Int, now: Int, before: Int): Int
    external fun firstStory(month: Int, day: Int, size: Int): Int
    external fun streak(days: Int, previous: Int): Int
    external fun widget(requested: Int, count: Int, minutes: Int, details: Int): Int
    external fun turn(current: Int, step: Int, count: Int): Int
    external fun reminder(hour: Int, now: Int): Int
}
