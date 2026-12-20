package com.tommyapps.glowcore;

import android.content.Context;
import android.os.Build;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;

/** Haptic feedback helper (uses the vibrator directly so it works even if touch feedback is off). */
final class Hap {
    static boolean on = true;
    static Vibrator vib;
    static long last;

    static void init(Context c) {
        Context a = c.getApplicationContext();
        if (vib == null) vib = (Vibrator) a.getSystemService(Context.VIBRATOR_SERVICE);
        on = a.getSharedPreferences("glowcore", Context.MODE_PRIVATE).getBoolean("haptic", true);
    }

    static boolean ok() { return on && vib != null && vib.hasVibrator(); }

    static void effect(int predefined, int ms, int amp) {
        if (!ok()) return;
        try {
            if (Build.VERSION.SDK_INT >= 29) vib.vibrate(VibrationEffect.createPredefined(predefined));
            else if (Build.VERSION.SDK_INT >= 26) vib.vibrate(VibrationEffect.createOneShot(ms, amp));
            else vib.vibrate(ms);
        } catch (Exception e) { }
    }
    static void tick() {
        long n = SystemClock.uptimeMillis();
        if (n - last < 28) return;
        last = n;
        effect(VibrationEffect.EFFECT_TICK, 8, 70);
    }
    static void click() { last = SystemClock.uptimeMillis(); effect(VibrationEffect.EFFECT_CLICK, 14, 120); }
    static void heavy() { last = SystemClock.uptimeMillis(); effect(VibrationEffect.EFFECT_HEAVY_CLICK, 38, 230); }
    static void success() { effect(VibrationEffect.EFFECT_DOUBLE_CLICK, 40, 180); }
    static void error() {
        if (!ok()) return;
        try {
            long[] p = {0, 45, 70, 45, 70, 110};
            if (Build.VERSION.SDK_INT >= 26) vib.vibrate(VibrationEffect.createWaveform(p, -1));
            else vib.vibrate(p, -1);
        } catch (Exception e) { }
    }
}
