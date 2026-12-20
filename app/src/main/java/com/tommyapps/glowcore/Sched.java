package com.tommyapps.glowcore;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Timers and schedules, executed by AlarmManager even when the app is closed. */
final class Sched {
    static final int SLEEP_ID = 9999;

    static final class Item {
        int id, h = 7, m = 0, days = 127, color = 0xFFFFB45A;
        boolean on = true, en = true;
        float bright = .8f;
        JSONObject json() {
            JSONObject o = new JSONObject();
            try { o.put("id", id); o.put("h", h); o.put("m", m); o.put("d", days); o.put("on", on); o.put("c", color); o.put("b", bright); o.put("e", en); } catch (Exception e) { }
            return o;
        }
        static Item from(JSONObject o) {
            Item i = new Item();
            i.id = o.optInt("id"); i.h = o.optInt("h", 7); i.m = o.optInt("m"); i.days = o.optInt("d", 127);
            i.on = o.optBoolean("on", true); i.color = o.optInt("c", 0xFFFFB45A); i.bright = (float) o.optDouble("b", .8); i.en = o.optBoolean("e", true);
            return i;
        }
    }

    static List<Item> list(Context c) {
        List<Item> l = new ArrayList<Item>();
        try {
            JSONArray a = new JSONArray(Lights.get(c).sp.getString("scheds", "[]"));
            for (int i = 0; i < a.length(); i++) l.add(Item.from(a.getJSONObject(i)));
        } catch (Exception e) { }
        return l;
    }
    static void save(Context c, List<Item> l) {
        JSONArray a = new JSONArray();
        for (Item i : l) a.put(i.json());
        Lights.get(c).sp.edit().putString("scheds", a.toString()).apply();
        scheduleAll(c);
    }
    static int newId(List<Item> l) {
        int m = 100;
        for (Item i : l) m = Math.max(m, i.id + 1);
        return m;
    }

    static long next(Item it) {
        Calendar now = Calendar.getInstance();
        for (int d = 0; d < 8; d++) {
            Calendar t = (Calendar) now.clone();
            t.add(Calendar.DAY_OF_YEAR, d);
            t.set(Calendar.HOUR_OF_DAY, it.h); t.set(Calendar.MINUTE, it.m); t.set(Calendar.SECOND, 0); t.set(Calendar.MILLISECOND, 0);
            if (t.after(now)) {
                int dow = t.get(Calendar.DAY_OF_WEEK) - 1;
                if (it.days == 0 || ((it.days >> dow) & 1) != 0) return t.getTimeInMillis();
            }
        }
        return -1;
    }

    static PendingIntent pi(Context c, int id) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.setAction("com.tommyapps.glowcore.ALARM");
        i.putExtra("id", id);
        int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getBroadcast(c, id, i, fl);
    }

    static void set(Context c, long t, int id) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent p = pi(c, id);
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p);
            else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p);
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p);
        }
    }
    static void cancel(Context c, int id) {
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(pi(c, id));
    }

    static void scheduleAll(Context c) {
        for (Item it : list(c)) {
            cancel(c, it.id);
            if (it.en) { long t = next(it); if (t > 0) set(c, t, it.id); }
        }
        long s = Lights.get(c).sp.getLong("sleepAt", 0);
        if (s > System.currentTimeMillis()) set(c, s, SLEEP_ID);
    }

    static String days(int mask) {
        if (mask == 127) return "Every day";
        if (mask == 0) return "Once";
        if (mask == 62) return "Weekdays";
        if (mask == 65) return "Weekends";
        String[] n = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 7; i++) if (((mask >> i) & 1) != 0) { if (sb.length() > 0) sb.append(" "); sb.append(n[i]); }
        return sb.toString();
    }
    static String time(int h, int m) { return String.format("%02d:%02d", h, m); }
}
