package com.tommyapps.glowcore;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.widget.RemoteViews;
import android.widget.Toast;

/** Home-screen widget: toggles one chosen light, with an Open app button underneath. */
public class GlowWidget extends AppWidgetProvider {
    static final String ACT = "com.tommyapps.glowcore.WIDGET_TOGGLE";

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) update(c, m, id);
    }

    @Override public void onDeleted(Context c, int[] ids) {
        SharedPreferences.Editor e = Lights.get(c).sp.edit();
        for (int id : ids) e.remove("w" + id).remove("wn" + id);
        e.apply();
    }

    @Override public void onReceive(final Context c, Intent i) {
        if (ACT.equals(i.getAction())) { toggle(c, i.getIntExtra("id", 0)); return; }
        super.onReceive(c, i);
    }

    static void toggle(final Context c, final int id) {
        Hap.init(c);
        final Lights L = Lights.get(c);
        final String addr = L.sp.getString("w" + id, "*");
        final String name = L.sp.getString("wn" + id, "your lights");
        final boolean target = !L.power;
        Hap.heavy();
        L.headless(c, target, L.color, L.bright, addr, new Runnable() {
            @Override public void run() {
                updateAll(c);
                if (!L.lastOk) {
                    Hap.error();
                    Toast.makeText(c, "Can't reach " + name + ". Move closer to the lights and try again.", Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    static void updateAll(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            int[] ids = m.getAppWidgetIds(new ComponentName(c, GlowWidget.class));
            for (int id : ids) update(c, m, id);
        } catch (Exception e) { }
    }

    static void update(Context c, AppWidgetManager m, int id) {
        Lights L = Lights.get(c);
        String name = L.sp.getString("wn" + id, L.devs.isEmpty() ? "Demo light" : "All lights");
        Dev wd = L.find(L.sp.getString("w" + id, "*"));
        if (wd != null) name = wd.name;
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_glow);
        v.setTextViewText(R.id.w_name, name);
        v.setTextViewText(R.id.w_state, L.power ? "On · " + Math.round(L.bright * 100) + "%" : "Off");
        int col = L.color;
        if (L.live != 0) { float[] h = Ui.toHsv(L.live); col = Ui.hsv(h[0], Math.max(h[1], .3f), 1f); }
        v.setImageViewBitmap(R.id.w_power, powerBitmap(L.power, col));
        int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        Intent t = new Intent(c, GlowWidget.class).setAction(ACT).putExtra("id", id);
        v.setOnClickPendingIntent(R.id.w_power, PendingIntent.getBroadcast(c, id, t, fl));
        Intent o = new Intent(c, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        v.setOnClickPendingIntent(R.id.w_open, PendingIntent.getActivity(c, 100000 + id, o, fl));
        m.updateAppWidget(id, v);
    }

    static Bitmap powerBitmap(boolean on, int color) {
        int s = 200;
        Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float c = s / 2f, r = s * .36f;
        if (on) {
            p.setShader(new RadialGradient(c, c, s / 2f, new int[]{Ui.alpha(color, 0xB0), Ui.alpha(color, 0x40), Ui.alpha(color, 0)}, new float[]{.6f, .82f, 1f}, Shader.TileMode.CLAMP));
            cv.drawCircle(c, c, s / 2f, p);
            p.setShader(null);
            p.setColor(Ui.alpha(color, 0xE0));
        } else p.setColor(0xFF2A2F45);
        cv.drawCircle(c, c, r, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3f);
        p.setColor(on ? 0x99FFFFFF : 0x55FFFFFF);
        cv.drawCircle(c, c, r, p);
        p.setStrokeWidth(s * .065f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(on ? 0xFFFFFFFF : 0xFF8890AA);
        float ir = s * .15f;
        cv.drawArc(new RectF(c - ir, c - ir, c + ir, c + ir), -60, 300, false, p);
        cv.drawLine(c, c - ir - s * .03f, c, c - s * .01f, p);
        return b;
    }
}
