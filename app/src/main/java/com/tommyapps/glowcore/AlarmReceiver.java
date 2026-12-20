package com.tommyapps.glowcore;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.List;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(final Context c, Intent i) {
        final int id = i.getIntExtra("id", -1);
        final BroadcastReceiver.PendingResult pr = goAsync();
        final Lights L = Lights.get(c);
        Runnable done = new Runnable() {
            @Override public void run() {
                Sched.scheduleAll(c);
                try { pr.finish(); } catch (Exception e) { }
            }
        };
        if (id == Sched.SLEEP_ID) {
            L.sp.edit().putLong("sleepAt", 0).apply();
            L.sleepAt = 0;
            L.headless(c, false, L.color, L.bright, done);
            return;
        }
        List<Sched.Item> list = Sched.list(c);
        Sched.Item hit = null;
        for (Sched.Item it : list) if (it.id == id) hit = it;
        if (hit == null) { done.run(); return; }
        if (hit.days == 0) { hit.en = false; Sched.save(c, list); }
        L.headless(c, hit.on, hit.color, hit.bright, done);
    }
}
