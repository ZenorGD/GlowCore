package com.tommyapps.glowcore;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.HashSet;
import java.util.Set;

/** Shown every time the app opens: pick which light(s) to control, or use the demo light. */
final class ChooserPage extends Page {
    final Set<String> chosen = new HashSet<String>();
    LinearLayout list;
    GlassLayout scanBox;
    GlassButton go;
    ScanPanel panel;

    ChooserPage(MainActivity a) {
        super(a);
        for (Dev d : L.devs) if (d.sel) chosen.add(d.addr);
    }

    @Override View build() {
        LinearLayout c = content();
        TextView t = sub("Pick the light you want to control. You can change this any time from the 🔗 button.");
        c.addView(t, full(2, 14));
        list = Ui.col(a);
        c.addView(list, full(0, 0));

        GlassLayout find = new GlassLayout(a, 26);
        find.setOrientation(LinearLayout.HORIZONTAL);
        find.setGravity(Gravity.CENTER_VERTICAL);
        find.addView(Ui.text(a, "🔍", 24, Ui.TEXT, false), Ui.lp(-2, -2, 0, 0, 14, 0));
        LinearLayout tx = Ui.col(a);
        tx.addView(Ui.text(a, "Find new lights", 16, Ui.TEXT, true), Ui.lp(-2, -2));
        tx.addView(Ui.text(a, "Scan for a light that isn't saved yet", 12, Ui.SUB, false), Ui.lp(-2, -2, 0, 2, 0, 0));
        find.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        find.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean show = scanBox.getVisibility() != View.VISIBLE;
                scanBox.setVisibility(show ? View.VISIBLE : View.GONE);
                if (show) panel.start();
            }
        });
        c.addView(find, full(0, 10));
        scanBox = card();
        panel = new ScanPanel(a, new Runnable() {
            @Override public void run() {
                if (!L.devs.isEmpty()) chosen.add(L.devs.get(L.devs.size() - 1).addr);
                rebuild();
            }
        });
        scanBox.addView(panel.view(), Ui.wm(0, 0));
        scanBox.setVisibility(View.GONE);
        c.addView(scanBox, full(0, 10));

        GlassLayout demo = new GlassLayout(a, 26);
        demo.setOrientation(LinearLayout.HORIZONTAL);
        demo.setGravity(Gravity.CENTER_VERTICAL);
        demo.addView(Ui.text(a, "🎮", 24, Ui.TEXT, false), Ui.lp(-2, -2, 0, 0, 14, 0));
        LinearLayout dx = Ui.col(a);
        dx.addView(Ui.text(a, "Demo mode", 16, Ui.TEXT, true), Ui.lp(-2, -2));
        dx.addView(Ui.text(a, "Try GlowCore with a virtual light", 12, Ui.SUB, false), Ui.lp(-2, -2, 0, 2, 0, 0));
        demo.addView(dx, new LinearLayout.LayoutParams(0, -2, 1f));
        demo.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Hap.click(); L.useDemo(); a.popOverlay(); }
        });
        c.addView(demo, full(0, 16));

        go = new GlassButton(a, "Continue");
        go.setTextSize(16);
        go.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                L.stopScanNow(false);
                a.popOverlay();
                a.useLights(new HashSet<String>(chosen));
            }
        });
        c.addView(go, full(0, 0));
        rebuild();
        return Ui.scroll(a, c);
    }

    void rebuild() {
        list.removeAllViews();
        for (final Dev d : L.devs) {
            final boolean on = chosen.contains(d.addr);
            GlassLayout r = new GlassLayout(a, 26);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            if (on) r.setTint(a.accent());
            r.addView(Ui.text(a, on ? "✓" : "○", 22, on ? 0xFFFFFFFF : Ui.SUB, true), Ui.lp(Ui.dp(32), -2));
            LinearLayout tx = Ui.col(a);
            tx.addView(Ui.text(a, d.name, 16, Ui.TEXT, true), Ui.lp(-2, -2));
            tx.addView(Ui.text(a, d.addr, 12, Ui.SUB, false), Ui.lp(-2, -2, 0, 2, 0, 0));
            r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
            r.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Hap.click();
                    if (!chosen.remove(d.addr)) chosen.add(d.addr);
                    rebuild();
                }
            });
            r.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) { Hap.heavy(); a.renameSheet(d, new Runnable() { @Override public void run() { rebuild(); } }); return true; }
            });
            list.addView(r, full(0, 10));
        }
        if (L.devs.isEmpty()) list.addView(sub("No saved lights yet."), full(0, 10));
        int n = chosen.size();
        go.setText(n == 0 ? "Continue in demo mode" : n == 1 ? "Continue with 1 light" : "Continue with " + n + " lights");
        go.active(true, a.accent());
    }
}
