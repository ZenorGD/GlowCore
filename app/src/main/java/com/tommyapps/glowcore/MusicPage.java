package com.tommyapps.glowcore;

import android.Manifest;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

final class MusicPage extends Page {
    EqView eq;
    TextView state;
    GlassButton toggle;
    GlassButton[] modes = new GlassButton[4];
    GlassSlider sens;

    MusicPage(MainActivity a) { super(a); }

    @Override View build() {
        LinearLayout c = content();
        GlassLayout hero = new GlassLayout(a, 36);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        eq = new EqView(a);
        hero.addView(eq, Ui.lp(-1, Ui.dp(130), 8, 8, 8, 8));
        state = Ui.text(a, "", 18, Ui.TEXT, true);
        hero.addView(state, Ui.lp(-2, -2, 0, 6, 0, 2));
        TextView s2 = sub("Uses the microphone to make your lights dance to the music around you. Audio never leaves your phone.");
        s2.setGravity(Gravity.CENTER);
        hero.addView(s2, Ui.lp(-1, -2, 0, 0, 0, 14));
        toggle = new GlassButton(a, "Start listening");
        toggle.setTextSize(16);
        toggle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (L.music) { L.stopMusic(); return; }
                if (a.has(Manifest.permission.RECORD_AUDIO)) startNow();
                else a.ask(new String[]{Manifest.permission.RECORD_AUDIO}, new Runnable() {
                    @Override public void run() { if (a.has(Manifest.permission.RECORD_AUDIO)) startNow(); else a.toast("Microphone permission is needed for music sync"); }
                });
            }
        });
        hero.addView(toggle, Ui.lp(-1, -2));
        c.addView(hero, full(4, 14));

        c.addView(h2("Style"), full(4, 8));
        String[] n = {"💥 Pulse", "🌈 Rainbow beat", "🎚️ Spectrum", "⚡ Strobe"};
        LinearLayout r1 = Ui.row(a), r2 = Ui.row(a);
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            modes[i] = chip(n[i], false, new View.OnClickListener() {
                @Override public void onClick(View v) { L.musicMode = idx; L.changed(); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.setMargins(i % 2 == 0 ? 0 : Ui.dp(4), 0, i % 2 == 0 ? Ui.dp(4) : 0, 0);
            (i < 2 ? r1 : r2).addView(modes[i], lp);
        }
        c.addView(r1, full(0, 8));
        c.addView(r2, full(0, 14));

        GlassLayout sc = card();
        sc.addView(Ui.text(a, "Sensitivity", 14, Ui.TEXT, true), Ui.lp(-2, -2, 4, 0, 0, 0));
        sens = slider(L.sens, new GlassSlider.Cb() { @Override public void on(float v, boolean u) { if (u) L.setSens(v); } });
        sc.addView(sens, Ui.wm(0, 4));
        sc.addView(Ui.text(a, "Base colour (Pulse & Strobe)", 14, Ui.TEXT, true), Ui.lp(-2, -2, 4, 6, 0, 4));
        LinearLayout sr = Ui.row(a);
        for (int i = 0; i < Effects.QUICK.length; i++) {
            final int col = Effects.QUICK[i];
            Swatch s = new Swatch(a, col);
            s.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { L.color = col; L.save(); L.changed(); } });
            sr.addView(s, Ui.lp(-2, -2, 0, 0, 4, 0));
        }
        sc.addView(Ui.hscroll(a, sr), Ui.wm(0, 0));
        c.addView(sc, full(0, 0));
        return Ui.scroll(a, c);
    }

    void startNow() {
        if (!L.startMusic()) a.toast("Couldn't open the microphone");
    }

    @Override void onShow() { refresh(); }
    @Override void onHide() { }

    @Override void refresh() {
        if (eq == null) return;
        int acc = a.accent();
        state.setText(L.music ? "Listening…" : "Music sync is off");
        toggle.setText(L.music ? "Stop" : "Start listening");
        toggle.active(L.music, acc);
        for (int i = 0; i < 4; i++) modes[i].active(L.musicMode == i, acc);
        sens.accent(acc);
        if (L.music && L.eng != null) eq.set(L.eng.bass, L.eng.level, L.eng.high, acc);
        else eq.set(0.05f, 0.05f, 0.05f, acc);
    }
}
