package com.tommyapps.glowcore;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class Ui {
    static float density = 3f;
    static final int TEXT = 0xFFF2F4FF, SUB = 0xFF9AA2BE, BG = 0xFF05060B, ACCENT = 0xFF8C9CFF;

    static void init(Context c) { density = c.getResources().getDisplayMetrics().density; }
    static int dp(float v) { return Math.round(v * density); }

    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new FullText(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        t.setIncludeFontPadding(true);
        return t;
    }

    static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    static LinearLayout.LayoutParams lp(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }
    static LinearLayout.LayoutParams wm(int top, int bottom) {
        return lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, top, 0, bottom);
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    static View space(Context c, int wdp, int hdp) {
        View v = new View(c);
        v.setLayoutParams(lp(dp(wdp), dp(hdp)));
        return v;
    }

    static ScrollView scroll(Context c, View content) {
        ScrollView s = new ScrollView(c);
        s.setVerticalScrollBarEnabled(false);
        s.setOverScrollMode(View.OVER_SCROLL_NEVER);
        s.setFillViewport(false);
        s.addView(content, new FrameLayout.LayoutParams(-1, -2));
        return s;
    }
    static HorizontalScrollView hscroll(Context c, View content) {
        HorizontalScrollView s = new HorizontalScrollView(c);
        s.setHorizontalScrollBarEnabled(false);
        s.setOverScrollMode(View.OVER_SCROLL_NEVER);
        s.addView(content, new FrameLayout.LayoutParams(-2, -2));
        return s;
    }

    static int scale(int rgb, float f) {
        f = Math.max(0f, Math.min(1f, f));
        return 0xFF000000 | (Math.round(Color.red(rgb) * f) << 16) | (Math.round(Color.green(rgb) * f) << 8) | Math.round(Color.blue(rgb) * f);
    }
    static int lerp(int a, int b, float t) {
        int r = Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * t);
        int g = Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * t);
        int bl = Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }
    static int hsv(float h, float s, float v) {
        float[] a = {((h % 360f) + 360f) % 360f, Math.max(0, Math.min(1, s)), Math.max(0, Math.min(1, v))};
        return Color.HSVToColor(a);
    }
    static float[] toHsv(int c) { float[] a = new float[3]; Color.colorToHSV(c, a); return a; }
    static int alpha(int c, int a) { return (c & 0xFFFFFF) | (a << 24); }
    static String hex(int c) { return String.format("#%06X", c & 0xFFFFFF); }

    /** Approximate colour temperature (Kelvin) to RGB. */
    static int kelvin(float k) {
        float t = k / 100f, r, g, b;
        if (t <= 66) { r = 255; g = (float) (99.4708025861 * Math.log(t) - 161.1195681661); }
        else { r = (float) (329.698727446 * Math.pow(t - 60, -0.1332047592)); g = (float) (288.1221695283 * Math.pow(t - 60, -0.0755148492)); }
        if (t >= 66) b = 255; else if (t <= 19) b = 0; else b = (float) (138.5177312231 * Math.log(t - 10) - 305.0447927307);
        return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }
    static int clamp(float v) { return Math.max(0, Math.min(255, Math.round(v))); }
}
