package com.yonababy.app.feature.dhikr

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator

fun dhikrTick(context: Context) {
    try {
        val vibrator = context.getSystemService(Vibrator::class.java) ?: return
        if (!vibrator.hasVibrator()) {
            return
        }
        vibrator.vibrate(VibrationEffect.createOneShot(18, 40))
    } catch (_: RuntimeException) {
        Unit
    }
}
