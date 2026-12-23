package com.tommyapps.glowcore;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;

import java.util.Calendar;
import java.util.List;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(final Context c, Intent i) {
        final int id = i.getIntExtra("id", -1);
        final BroadcastReceiver.PendingResult pr = goAsync();
        final Lights L = Lights.get(c);
        PowerManager.WakeLock w = null;
        try {
            w = ((PowerManager) c.getSystemService(Context.POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "glowcore:alarm");
            w.acquire(20000);
        } catch (Exception e) { }
        final PowerManager.WakeLock wl = w;
        Calendar now = Calendar.getInstance();
        final String when = Sched.time(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE));

        // Work out what to do and arm the NEXT run before touching Bluetooth, so a slow or failed
        // connection can never stop tomorrow's timer from existing.
        boolean on = false;
        int color = L.color;
        float bright = L.bright;
        if (id == Sched.SLEEP_ID) {
            L.sp.edit().putLong("sleepAt", 0).apply();
            L.sleepAt = 0;
            Sched.scheduleAll(c);
        } else {
            List<Sched.Item> list = Sched.list(c);
            Sched.Item hit = null;
            for (Sched.Item it : list) if (it.id == id) hit = it;
            if (hit == null) { release(wl); try { pr.finish(); } catch (Exception e) { } Sched.scheduleAll(c); return; }
            on = hit.on; color = hit.color; bright = hit.bright;
            if (hit.days == 0) { hit.en = false; Sched.save(c, list); } else Sched.scheduleAll(c);
        }
        final boolean fOn = on;
        final int fid = id;
        L.headless(c, on, color, bright, new Runnable() {
            @Override public void run() {
                String what = fid == Sched.SLEEP_ID ? "sleep timer" : (fOn ? "turned on" : "turned off");
                L.sp.edit().putString("lr" + fid, L.lastOk ? "Last run " + when + ": " + what + " ✓" : "Last run " + when + ": couldn't reach the light ✗").apply();
                Sched.scheduleAll(c);
                release(wl);
                try { pr.finish(); } catch (Exception e) { }
            }
        });
    }

    static void release(PowerManager.WakeLock w) {
        try { if (w != null && w.isHeld()) w.release(); } catch (Exception e) { }
    }
}
