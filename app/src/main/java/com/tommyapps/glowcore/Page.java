package com.tommyapps.glowcore;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

abstract class Page {
    final MainActivity a;
    final Lights L;
    Page(MainActivity a) { this.a = a; this.L = a.L; }
    abstract View build();
    void refresh() { }
    void onShow() { }
    void onHide() { }

    GlassLayout card() { return new GlassLayout(a, 28); }
    TextView h2(String t) { return Ui.text(a, t, 17, Ui.TEXT, true); }
    TextView sub(String t) { return Ui.text(a, t, 13, Ui.SUB, false); }
    View gap(int dp) { return Ui.space(a, 1, dp); }

    GlassButton chip(String t, boolean act, View.OnClickListener l) {
        GlassButton b = new GlassButton(a, t);
        b.active(act, a.accent());
        b.setOnClickListener(l);
        return b;
    }
    GlassSlider slider(float v, GlassSlider.Cb cb) {
        GlassSlider s = new GlassSlider(a);
        s.setValue(v);
        s.cb = cb;
        s.accent(a.accent());
        return s;
    }
    LinearLayout content() {
        LinearLayout c = Ui.col(a);
        c.setPadding(Ui.dp(16), Ui.dp(6), Ui.dp(16), Ui.dp(150));
        return c;
    }
    LinearLayout.LayoutParams full(int top, int bottom) { return Ui.wm(top, bottom); }
}
