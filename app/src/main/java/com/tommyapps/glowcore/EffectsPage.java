package com.tommyapps.glowcore;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

final class EffectsPage extends Page {
    int tab = 0;
    LinearLayout body, tabs;
    GlassSlider speed;
    String sceneName = "";
    String sig = "";

    EffectsPage(MainActivity a) { super(a); }

    @Override View build() {
        LinearLayout c = content();
        tabs = Ui.row(a);
        c.addView(tabs, full(4, 12));
        body = Ui.col(a);
        c.addView(body, full(0, 0));
        rebuild();
        return Ui.scroll(a, c);
    }

    void rebuild() {
        tabs.removeAllViews();
        String[] n = {"✨ Scenes", "🎛️ Hardware", "🌈 Dynamic"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            GlassButton b = chip(n[i], tab == i, new View.OnClickListener() {
                @Override public void onClick(View v) { tab = idx; rebuild(); }
            });
            tabs.addView(b, Ui.lp(-2, -2, 0, 0, 8, 0));
        }
        body.removeAllViews();
        if (tab == 0) buildScenes(); else if (tab == 1) buildHw(); else buildSoft();
        refresh();
    }

    LinearLayout gridRow() {
        LinearLayout r = Ui.row(a);
        return r;
    }

    void buildScenes() {
        body.addView(sub("One tap moods. Dynamic scenes are animated by the app, so they work on every controller."), full(0, 10));
        LinearLayout row = null;
        for (int i = 0; i < Effects.SCENES.length; i++) {
            if (i % 2 == 0) { row = gridRow(); body.addView(row, full(0, 10)); }
            final Effects.Scene s = Effects.SCENES[i];
            GlassLayout t = new GlassLayout(a, 26);
            t.setTag(s.name);
            t.setPadding(Ui.dp(14), Ui.dp(14), Ui.dp(14), Ui.dp(14));
            LinearLayout top = Ui.row(a);
            top.addView(Ui.text(a, s.emoji, 26, Ui.TEXT, false), Ui.lp(-2, -2, 0, 0, 10, 0));
            LinearLayout tx = Ui.col(a);
            tx.addView(Ui.text(a, s.name, 15, Ui.TEXT, true), Ui.lp(-2, -2));
            tx.addView(Ui.text(a, s.soft != null ? "Animated" : Math.round(s.bright * 100) + "% brightness", 11.5f, Ui.SUB, false), Ui.lp(-2, -2, 0, 2, 0, 0));
            top.addView(tx, Ui.lp(-2, -2));
            t.addView(top, Ui.wm(0, 0));
            View bar = new View(a);
            bar.setBackground(new GradBar(s));
            t.addView(bar, Ui.lp(-1, Ui.dp(6), 0, 12, 0, 0));
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { sceneName = s.name; a.applyScene(s); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.setMargins(0, 0, i % 2 == 0 ? Ui.dp(5) : 0, 0);
            if (i % 2 == 1) lp.setMargins(Ui.dp(5), 0, 0, 0);
            row.addView(t, lp);
        }
    }

    static final class GradBar extends android.graphics.drawable.Drawable {
        final Effects.Scene s;
        final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        GradBar(Effects.Scene sc) { s = sc; }
        @Override public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            int[] cols;
            if (s.soft != null) cols = new int[]{Effects.soft(s.soft, 0, s.color, 50), Effects.soft(s.soft, 700, s.color, 50), Effects.soft(s.soft, 1500, s.color, 50), Effects.soft(s.soft, 2600, s.color, 50)};
            else cols = new int[]{Ui.scale(s.color, .5f), s.color, Ui.lerp(s.color, 0xFFFFFFFF, .35f)};
            p.setShader(new android.graphics.LinearGradient(b.left, 0, b.right, 0, cols, null, android.graphics.Shader.TileMode.CLAMP));
            c.drawRoundRect(b.left, b.top, b.right, b.bottom, b.height() / 2f, b.height() / 2f, p);
        }
        @Override public void setAlpha(int x) { }
        @Override public void setColorFilter(android.graphics.ColorFilter cf) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    void buildHw() {
        body.addView(sub("The same built-in patterns as Lotus Lantern. They run on the controller itself, so they keep going even if the app is closed."), full(0, 10));
        body.addView(speedCard(), full(0, 12));
        LinearLayout row = null;
        int col = 0;
        for (int i = 0; i < Effects.HW.length; i++) {
            if (i == 0 || i == 2 || i == 14) {
                body.addView(h2(i == 0 ? "Jump" : i == 2 ? "Fade" : "Flash"), full(8, 8));
                col = 0;
            }
            if (col % 2 == 0) { row = gridRow(); body.addView(row, full(0, 8)); }
            final int id = Effects.HW_BASE + i;
            GlassButton b = new GlassButton(a, Effects.HW[i]);
            b.setTag("hw" + id);
            b.setTextSize(13);
            b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { L.setHw(id); a.buzz(); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.setMargins(col % 2 == 0 ? 0 : Ui.dp(4), 0, col % 2 == 0 ? Ui.dp(4) : 0, 0);
            row.addView(b, lp);
            col++;
        }
    }

    void buildSoft() {
        body.addView(sub("Smooth animations generated by GlowCore. Colour-based ones use your chosen colour."), full(0, 10));
        body.addView(speedCard(), full(0, 12));
        LinearLayout sr = Ui.row(a);
        for (int i = 0; i < Effects.QUICK.length; i++) {
            final int col = Effects.QUICK[i];
            Swatch s = new Swatch(a, col);
            s.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { L.color = col; L.save(); if (L.soft != null) L.changed(); else a.toast("Effect colour set"); }
            });
            sr.addView(s, Ui.lp(-2, -2, 0, 0, 4, 0));
        }
        body.addView(sub("Effect colour"), full(0, 4));
        body.addView(Ui.hscroll(a, sr), full(0, 10));
        LinearLayout row = null;
        for (int i = 0; i < Effects.SOFT.length; i++) {
            if (i % 2 == 0) { row = gridRow(); body.addView(row, full(0, 8)); }
            final String name = Effects.SOFT[i];
            GlassButton b = new GlassButton(a, Effects.SOFT_EMOJI[i] + "  " + name);
            b.setTag("sf" + name);
            b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { L.setSoft(name); a.buzz(); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.setMargins(i % 2 == 0 ? 0 : Ui.dp(4), 0, i % 2 == 0 ? Ui.dp(4) : 0, 0);
            row.addView(b, lp);
        }
    }

    View speedCard() {
        GlassLayout sc = card();
        LinearLayout r = Ui.row(a);
        r.addView(Ui.text(a, "Speed", 14, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView v = Ui.text(a, L.speed + "%", 14, Ui.SUB, true);
        v.setTag("speedval");
        r.addView(v, Ui.lp(-2, -2));
        sc.addView(r, Ui.wm(0, 0));
        speed = slider(L.speed / 100f, new GlassSlider.Cb() {
            @Override public void on(float val, boolean u) {
                if (!u) return;
                L.setSpeed(Math.round(val * 100));
                TextView t = (TextView) body.findViewWithTag("speedval");
                if (t != null) t.setText(L.speed + "%");
            }
        });
        sc.addView(speed, Ui.wm(0, 0));
        return sc;
    }

    @Override void onShow() { refresh(); }

    @Override void refresh() {
        if (body == null) return;
        int acc = a.accent();
        if (tab == 0) {
            for (int i = 0; i < Effects.SCENES.length; i++) {
                View t = body.findViewWithTag(Effects.SCENES[i].name);
                if (t instanceof GlassLayout) ((GlassLayout) t).setTint(Effects.SCENES[i].name.equals(sceneName) && L.power ? acc : 0);
            }
        } else if (tab == 1) {
            for (int i = 0; i < Effects.HW.length; i++) {
                View t = body.findViewWithTag("hw" + (Effects.HW_BASE + i));
                if (t instanceof GlassButton) ((GlassButton) t).active(L.power && L.hw == Effects.HW_BASE + i, acc);
            }
        } else {
            for (String n : Effects.SOFT) {
                View t = body.findViewWithTag("sf" + n);
                if (t instanceof GlassButton) ((GlassButton) t).active(L.power && n.equals(L.soft), acc);
            }
        }
        if (speed != null) { speed.accent(acc); }
    }
}
