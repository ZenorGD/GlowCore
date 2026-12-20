package com.tommyapps.glowcore;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

/** Lets the user pick which light a new widget controls. */
public class GlowWidgetConfig extends Activity {
    int wid;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.init(this);
        Hap.init(this);
        setResult(RESULT_CANCELED);
        wid = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (wid == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return; }
        Window w = getWindow();
        w.setStatusBarColor(0);
        w.setNavigationBarColor(0);
        Lights L = Lights.get(this);

        FrameLayout root = new FrameLayout(this);
        AmbientView amb = new AmbientView(this);
        amb.setTarget(0xFF3A4BFF);
        root.addView(amb, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout c = Ui.col(this);
        c.setPadding(Ui.dp(20), Ui.dp(64), Ui.dp(20), Ui.dp(40));
        c.addView(Ui.text(this, "Choose a light", 28, Ui.TEXT, true), Ui.lp(-2, -2));
        c.addView(Ui.text(this, "The widget's power button will turn this light on or off.", 14, Ui.SUB, false), Ui.lp(-2, -2, 0, 6, 0, 18));
        for (final Dev d : L.devs) c.addView(row("💡", d.name, d.addr, d.addr, d.name), Ui.wm(0, 10));
        c.addView(row("✨", "All saved lights", L.devs.isEmpty() ? "No lights saved yet — add one in GlowCore" : "Control every light you've added", "*", "All lights"), Ui.wm(0, 10));
        root.addView(Ui.scroll(this, c), new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
    }

    View row(String emoji, String title, String desc, final String addr, final String name) {
        GlassLayout r = new GlassLayout(this, 26);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(Ui.text(this, emoji, 24, Ui.TEXT, false), Ui.lp(-2, -2, 0, 0, 14, 0));
        LinearLayout tx = Ui.col(this);
        tx.addView(Ui.text(this, title, 16, Ui.TEXT, true), Ui.lp(-2, -2));
        tx.addView(Ui.text(this, desc, 12, Ui.SUB, false), Ui.lp(-2, -2, 0, 2, 0, 0));
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        r.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Hap.click();
                Lights.get(GlowWidgetConfig.this).sp.edit().putString("w" + wid, addr).putString("wn" + wid, name).apply();
                GlowWidget.update(GlowWidgetConfig.this, AppWidgetManager.getInstance(GlowWidgetConfig.this), wid);
                setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid));
                finish();
            }
        });
        return r;
    }
}
