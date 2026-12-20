package com.tommyapps.glowcore;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

final class ColorPage extends Page {
    ColorWheel wheel;
    GlassSlider bright, kelvin, sr, sg, sb;
    TextView hex;
    LinearLayout favBox;
    String favSig = "";
    boolean busy;
    GlassButton saveBtn;
    StarDrawable star;

    ColorPage(MainActivity a) { super(a); }

    @Override View build() {
        LinearLayout c = content();
        GlassLayout wc = new GlassLayout(a, 36);
        wc.setGravity(Gravity.CENTER_HORIZONTAL);
        wheel = new ColorWheel(a);
        wheel.cb = new ColorWheel.Cb() {
            @Override public void on(float h, float s) { L.setColor(Ui.hsv(h, s, 1f)); }
        };
        wc.addView(wheel, Ui.lp(-2, -2));
        LinearLayout hr = Ui.row(a);
        hex = Ui.text(a, "#FFFFFF", 18, Ui.TEXT, true);
        hr.addView(hex, new LinearLayout.LayoutParams(0, -2, 1f));
        star = new StarDrawable(Ui.dp(20), Ui.ACCENT, false);
        saveBtn = chip("Save", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                Integer m = favMatch(L.color);
                if (m != null) { removeFav(m); a.toast("Removed from favourites"); }
                else { addFav(L.color); a.toast("Saved to favourites"); }
                Hap.click();
                favSig = "";
                refresh();
            }
        });
        saveBtn.setCompoundDrawablesRelativeWithIntrinsicBounds(star, null, null, null);
        saveBtn.setCompoundDrawablePadding(Ui.dp(8));
        hr.addView(saveBtn, Ui.lp(-2, -2));
        wc.addView(hr, Ui.wm(6, 4));
        c.addView(wc, full(4, 14));

        GlassLayout sl = card();
        sl.addView(Ui.text(a, "Brightness", 13, Ui.SUB, true), Ui.lp(-2, -2, 4, 0, 0, 0));
        bright = slider(L.bright, new GlassSlider.Cb() {
            @Override public void on(float v, boolean u) { if (u) L.setBright(Math.max(.02f, v)); }
        });
        sl.addView(bright, Ui.wm(0, 6));
        sl.addView(Ui.text(a, "Warm  ↔  Cool white", 13, Ui.SUB, true), Ui.lp(-2, -2, 4, 6, 0, 0));
        kelvin = slider(.2f, new GlassSlider.Cb() {
            @Override public void on(float v, boolean u) { if (u) L.setColor(Ui.kelvin(2000 + v * 7000)); }
        });
        int[] kc = new int[8];
        for (int i = 0; i < 8; i++) kc[i] = Ui.kelvin(2000 + i * 1000);
        kelvin.colors(kc);
        sl.addView(kelvin, Ui.wm(0, 6));
        sl.addView(Ui.text(a, "Fine tune", 13, Ui.SUB, true), Ui.lp(-2, -2, 4, 6, 0, 0));
        sr = rgbSlider(0xFFFF2D2D, 0);
        sg = rgbSlider(0xFF2DFF5A, 1);
        sb = rgbSlider(0xFF2D5AFF, 2);
        sl.addView(sr, Ui.wm(0, 0));
        sl.addView(sg, Ui.wm(0, 0));
        sl.addView(sb, Ui.wm(0, 0));
        c.addView(sl, full(0, 14));

        c.addView(h2("Favourites"), full(4, 8));
        favBox = Ui.col(a);
        c.addView(favBox, full(0, 12));

        GlassLayout pc = card();
        pc.setOrientation(LinearLayout.HORIZONTAL);
        pc.setGravity(Gravity.CENTER_VERTICAL);
        final boolean eye = android.os.Build.VERSION.SDK_INT >= 37;
        pc.addView(Ui.text(a, eye ? "💧" : "🖼️", 26, Ui.TEXT, false), Ui.lp(-2, -2, 0, 0, 14, 0));
        LinearLayout tx = Ui.col(a);
        tx.addView(Ui.text(a, eye ? "Eyedropper" : "Colour from a photo", 15, Ui.TEXT, true), Ui.lp(-2, -2));
        tx.addView(sub(eye ? "Pick a colour from anywhere on your screen, or from an image." : "Tap anywhere on a picture to copy its colour."), Ui.lp(-2, -2, 0, 2, 0, 0));
        pc.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        pc.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (eye) a.eyedropperChooser(); else a.pickPhoto(); } });
        c.addView(pc, full(0, 0));
        return Ui.scroll(a, c);
    }

    GlassSlider rgbSlider(final int col, final int ch) {
        GlassSlider s = new GlassSlider(a);
        s.colors(new int[]{0xFF000000, col});
        s.cb = new GlassSlider.Cb() {
            @Override public void on(float v, boolean u) {
                if (!u) return;
                int r = Color.red(L.color), g = Color.green(L.color), b = Color.blue(L.color);
                int val = Math.round(v * 255);
                if (ch == 0) r = val; else if (ch == 1) g = val; else b = val;
                L.setColor(Color.rgb(r, g, b));
            }
        };
        return s;
    }

    @Override void onShow() { refresh(); }

    @Override void refresh() {
        if (wheel == null) return;
        int c = L.color;
        float[] hv = Ui.toHsv(c);
        wheel.set(hv[0], hv[1], c);
        hex.setText(Ui.hex(c));
        int acc = a.accent();
        bright.accent(acc); bright.setValue(L.bright);
        sr.setValue(Color.red(c) / 255f); sg.setValue(Color.green(c) / 255f); sb.setValue(Color.blue(c) / 255f);
        List<Integer> favs = favs();
        boolean isFav = favMatch(c) != null;
        star.filled = isFav;
        star.color = isFav ? 0xFFFFD84D : acc;
        star.invalidateSelf();
        saveBtn.setText(isFav ? "Saved" : "Save");
        saveBtn.active(isFav, 0xFF8A6D00);
        String sig = favs.toString() + (c & 0xFFFFFF);
        if (!sig.equals(favSig)) {
            favSig = sig;
            favBox.removeAllViews();
            if (favs.isEmpty()) favBox.addView(sub("Save colours you love with the star button and they'll show up here. Long-press to remove."), full(0, 0));
            LinearLayout row = null;
            for (int i = 0; i < favs.size(); i++) {
                if (i % 6 == 0) { row = Ui.row(a); favBox.addView(row, full(0, 2)); }
                final int col = favs.get(i);
                Swatch s = new Swatch(a, col);
                s.sel = (col & 0xFFFFFF) == (c & 0xFFFFFF);
                s.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { L.setColor(col); } });
                s.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override public boolean onLongClick(View v) { removeFav(col); a.toast("Removed"); refresh(); return true; }
                });
                row.addView(s, Ui.lp(-2, -2, 0, 0, 6, 0));
            }
        }
    }

    Integer favMatch(int c) {
        for (int x : favs()) if ((x & 0xFFFFFF) == (c & 0xFFFFFF)) return x;
        return null;
    }

    List<Integer> favs() {
        List<Integer> l = new ArrayList<Integer>();
        try { JSONArray j = new JSONArray(L.sp.getString("favs", "[]")); for (int i = 0; i < j.length(); i++) l.add(j.getInt(i)); } catch (Exception e) { }
        return l;
    }
    void saveFavs(List<Integer> l) {
        JSONArray j = new JSONArray();
        for (int x : l) j.put(x);
        L.sp.edit().putString("favs", j.toString()).apply();
    }
    void addFav(int c) {
        List<Integer> l = favs();
        for (int x : l) if ((x & 0xFFFFFF) == (c & 0xFFFFFF)) return;
        l.add(0, c);
        saveFavs(l);
    }
    void removeFav(int c) {
        List<Integer> l = favs();
        l.remove(Integer.valueOf(c));
        saveFavs(l);
    }
}
