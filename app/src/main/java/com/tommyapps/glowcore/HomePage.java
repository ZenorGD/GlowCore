package com.tommyapps.glowcore;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;

final class HomePage extends Page {
    PowerButton power;
    TextView status, pct, greet;
    GlassSlider bright;
    Swatch[] sw = new Swatch[Effects.QUICK.length];
    LinearLayout devBox;
    String devSig = "";

    HomePage(MainActivity a) { super(a); }

    @Override View build() {
        LinearLayout c = content();

        greet = Ui.text(a, "", 15, Ui.SUB, false);
        c.addView(greet, full(4, 12));

        GlassLayout hero = new GlassLayout(a, 36);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout note = Ui.row(a);
        note.setGravity(Gravity.CENTER_VERTICAL);
        TextView ic = Ui.text(a, "i", 13, 0xFFFFFFFF, true);
        ic.setGravity(Gravity.CENTER);
        android.graphics.drawable.GradientDrawable oval = new android.graphics.drawable.GradientDrawable();
        oval.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        oval.setColor(0x33FFFFFF);
        oval.setStroke(Ui.dp(1.5f), 0xAAFFFFFF);
        ic.setBackground(oval);
        note.addView(ic, Ui.lp(Ui.dp(24), Ui.dp(24), 0, 0, 10, 0));
        TextView nt = Ui.text(a, "Some LED lights may not show their live state, so changes made with a remote might not appear here.", 12.5f, 0xFFC4C9E0, false);
        note.addView(nt, new LinearLayout.LayoutParams(0, -2, 1f));
        hero.addView(note, Ui.wm(0, 6));
        power = new PowerButton(a);
        power.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { L.toggleFromApp(); Hap.heavy(); }
        });
        hero.addView(power, Ui.lp(-2, -2));
        status = Ui.text(a, "", 20, Ui.TEXT, true);
        status.setGravity(Gravity.CENTER);
        hero.addView(status, Ui.lp(-2, -2, 0, 4, 0, 2));
        TextView st2 = sub("");
        st2.setGravity(Gravity.CENTER);
        st2.setTag("st2");
        hero.addView(st2, Ui.lp(-2, -2, 0, 0, 0, 14));
        LinearLayout br = Ui.row(a);
        br.addView(Ui.text(a, "🔆", 16, Ui.TEXT, false), Ui.lp(-2, -2));
        bright = slider(L.bright, new GlassSlider.Cb() {
            @Override public void on(float v, boolean user) { if (user) L.setBright(Math.max(.02f, v)); }
        });
        br.addView(bright, new LinearLayout.LayoutParams(0, -2, 1f));
        pct = Ui.text(a, "", 14, Ui.TEXT, true);
        pct.setMinWidth(Ui.dp(42));
        pct.setGravity(Gravity.END);
        br.addView(pct, Ui.lp(-2, -2));
        hero.addView(br, Ui.wm(0, 0));
        c.addView(hero, full(0, 16));

        c.addView(h2("Quick colours"), full(4, 8));
        LinearLayout sr = Ui.row(a);
        for (int i = 0; i < Effects.QUICK.length; i++) {
            final int col = Effects.QUICK[i];
            Swatch s = new Swatch(a, col);
            s.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { L.setColor(col); a.buzz(); }
            });
            sw[i] = s;
            sr.addView(s, Ui.lp(-2, -2, 0, 0, 4, 0));
        }
        c.addView(Ui.hscroll(a, sr), full(0, 14));

        c.addView(h2("Scenes"), full(4, 8));
        LinearLayout scr = Ui.row(a);
        for (int i = 0; i < 8; i++) {
            final Effects.Scene s = Effects.SCENES[i];
            scr.addView(sceneTile(s), Ui.lp(Ui.dp(84), Ui.dp(92), 0, 0, 10, 0));
        }
        c.addView(Ui.hscroll(a, scr), full(0, 14));

        LinearLayout hdr = Ui.row(a);
        hdr.addView(h2("Your lights"), new LinearLayout.LayoutParams(0, -2, 1f));
        hdr.addView(chip("＋ Add", false, new View.OnClickListener() {
            @Override public void onClick(View v) { a.openDevices(false); }
        }), Ui.lp(-2, -2));
        c.addView(hdr, full(4, 8));
        devBox = Ui.col(a);
        c.addView(devBox, full(0, 0));

        return Ui.scroll(a, c);
    }

    View sceneTile(final Effects.Scene s) {
        GlassLayout t = new GlassLayout(a, 24);
        t.setPadding(Ui.dp(6), Ui.dp(10), Ui.dp(6), Ui.dp(10));
        t.setGravity(Gravity.CENTER);
        t.addView(Ui.text(a, s.emoji, 26, Ui.TEXT, false), Ui.lp(-2, -2));
        TextView n = Ui.text(a, s.name, 12.5f, Ui.TEXT, true);
        t.addView(n, Ui.lp(-2, -2, 0, 8, 0, 0));
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { a.applyScene(s); }
        });
        return t;
    }

    @Override void onShow() { refresh(); }

    @Override void refresh() {
        if (power == null) return;
        Calendar cal = Calendar.getInstance();
        int hr = cal.get(Calendar.HOUR_OF_DAY);
        String g = hr < 5 ? "Good night" : hr < 12 ? "Good morning" : hr < 18 ? "Good afternoon" : "Good evening";
        greet.setText(g + (L.userName.length() > 0 ? ", " + L.userName : "") + " 👋");
        int acc = a.accent();
        power.set(L.power, acc);
        status.setText(L.power ? (L.music ? "Music sync" : L.soft != null ? L.soft : L.hw >= 0 ? Effects.HW[L.hw - Effects.HW_BASE] : "On") : "Off");
        TextView st2 = (TextView) ((View) status.getParent()).findViewWithTag("st2");
        int n = L.readyCount();
        st2.setText(n > 0 ? n + (n == 1 ? " light connected" : " lights connected") : "Demo mode · connect a light to control it");
        bright.accent(acc);
        bright.setValue(L.bright);
        pct.setText(Math.round(L.bright * 100) + "%");
        for (Swatch s : sw) { boolean sel = L.power && L.soft == null && L.hw < 0 && !L.music && (s.color & 0xFFFFFF) == (L.color & 0xFFFFFF); if (sel != s.sel) { s.sel = sel; s.invalidate(); } }

        StringBuilder sig = new StringBuilder();
        for (Dev d : L.devs) sig.append(d.addr).append(L.state(d)).append(d.name);
        if (!sig.toString().equals(devSig)) {
            devSig = sig.toString();
            devBox.removeAllViews();
            if (L.devs.isEmpty()) {
                GlassLayout e = card();
                e.setGravity(Gravity.CENTER);
                e.addView(Ui.text(a, "💡", 30, Ui.TEXT, false), Ui.lp(-2, -2));
                TextView t = sub("No lights yet. Tap Add to find your LED strip — or play with the demo light above.");
                t.setGravity(Gravity.CENTER);
                e.addView(t, Ui.lp(-2, -2, 0, 8, 0, 0));
                devBox.addView(e, full(0, 0));
            }
            for (final Dev d : L.devs) {
                GlassLayout r = new GlassLayout(a, 24);
                r.setOrientation(LinearLayout.HORIZONTAL);
                r.setGravity(Gravity.CENTER_VERTICAL);
                int st = L.state(d);
                TextView dot = Ui.text(a, "●", 14, st == BleLink.READY ? 0xFF4CE08A : st == BleLink.CONNECTING ? 0xFFFFC24C : 0xFF666C86, false);
                r.addView(dot, Ui.lp(-2, -2, 0, 0, 12, 0));
                LinearLayout tx = Ui.col(a);
                tx.addView(Ui.text(a, d.name, 15, Ui.TEXT, true), Ui.lp(-2, -2));
                tx.addView(Ui.text(a, st == BleLink.READY ? "Connected" : st == BleLink.CONNECTING ? "Connecting…" : "Tap to connect", 12, Ui.SUB, false), Ui.lp(-2, -2, 0, 2, 0, 0));
                r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
                r.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (L.state(d) == BleLink.OFF) a.connectWithPerms(d); else L.disconnect(d);
                    }
                });
                r.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override public boolean onLongClick(View v) { Hap.heavy(); a.renameSheet(d, new Runnable() { @Override public void run() { devSig = ""; refresh(); } }); return true; }
                });
                devBox.addView(r, full(0, 8));
            }
        }
    }
}
