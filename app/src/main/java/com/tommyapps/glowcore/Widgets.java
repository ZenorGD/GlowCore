package com.tommyapps.glowcore;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Liquid-glass surface drawable. */
class GlassDrawable extends Drawable {
    final float r;
    final Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG), bp = new Paint(Paint.ANTI_ALIAS_FLAG),
            hp = new Paint(Paint.ANTI_ALIAS_FLAG), tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF rf = new RectF();
    int tint;

    GlassDrawable(float radiusPx) {
        r = radiusPx;
        bp.setStyle(Paint.Style.STROKE);
        bp.setStrokeWidth(Ui.dp(1.1f));
    }
    void tint(int c) { tint = c; invalidateSelf(); }

    @Override protected void onBoundsChange(Rect b) {
        float h = b.height();
        fp.setShader(new LinearGradient(0, b.top, 0, b.bottom, new int[]{0x2EFFFFFF, 0x14FFFFFF, 0x0DFFFFFF}, new float[]{0, .5f, 1}, Shader.TileMode.CLAMP));
        bp.setShader(new LinearGradient(b.left, b.top, b.right, b.bottom, new int[]{0x8CFFFFFF, 0x1AFFFFFF, 0x10FFFFFF, 0x4CFFFFFF}, new float[]{0, .35f, .7f, 1}, Shader.TileMode.CLAMP));
        hp.setShader(new LinearGradient(0, b.top, 0, b.top + Math.max(1, h * 0.5f), 0x26FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
    }
    @Override public void draw(Canvas c) {
        Rect b = getBounds();
        float in = Ui.dp(0.6f);
        rf.set(b.left + in, b.top + in, b.right - in, b.bottom - in);
        float rr = Math.min(r, Math.min(rf.width(), rf.height()) / 2f);
        c.drawRoundRect(rf, rr, rr, fp);
        if (tint != 0) { tp.setColor((tint & 0xFFFFFF) | 0x52000000); c.drawRoundRect(rf, rr, rr, tp); }
        c.drawRoundRect(rf, rr, rr, hp);
        c.drawRoundRect(rf, rr, rr, bp);
    }
    @Override public void setAlpha(int a) {}
    @Override public void setColorFilter(android.graphics.ColorFilter cf) {}
    @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
}

class GlassLayout extends LinearLayout {
    final GlassDrawable gd;
    GlassLayout(Context c, float radiusDp) {
        super(c);
        setOrientation(VERTICAL);
        gd = new GlassDrawable(Ui.dp(radiusDp));
        setBackground(gd);
        int p = Ui.dp(16);
        setPadding(p, p, p, p);
    }
    void setTint(int c) { gd.tint(c); }
}

class GlassButton extends TextView {
    final GlassDrawable gd;
    GlassButton(Context c, String t) {
        super(c);
        setText(t);
        setGravity(Gravity.CENTER);
        setTextColor(Ui.TEXT);
        setTextSize(14);
        setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        setIncludeFontPadding(false);
        setPadding(Ui.dp(18), Ui.dp(12), Ui.dp(18), Ui.dp(12));
        gd = new GlassDrawable(Ui.dp(40));
        setBackground(gd);
        setClickable(true);
    }
    GlassButton active(boolean a, int color) {
        gd.tint(a ? color : 0);
        setTextColor(a ? 0xFFFFFFFF : Ui.TEXT);
        return this;
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) { Hap.click(); animate().scaleX(.94f).scaleY(.94f).setDuration(90).start(); }
        else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) animate().scaleX(1f).scaleY(1f).setDuration(160).start();
        return super.onTouchEvent(e);
    }
}

class GlassSlider extends View {
    interface Cb { void on(float v, boolean user); }
    float v;
    int lastStep = -1;
    int[] cols;
    int accent = Ui.ACCENT;
    Cb cb;
    final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG), bp = new Paint(Paint.ANTI_ALIAS_FLAG), th = new Paint(Paint.ANTI_ALIAS_FLAG), halo = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF rf = new RectF();

    GlassSlider(Context c) {
        super(c);
        bp.setStyle(Paint.Style.STROKE);
        bp.setStrokeWidth(Ui.dp(1f));
        bp.setColor(0x38FFFFFF);
    }
    GlassSlider colors(int[] c) { cols = c; invalidate(); return this; }
    GlassSlider accent(int a) { accent = a; invalidate(); return this; }
    void setValue(float x) { v = Math.max(0, Math.min(1, x)); invalidate(); }

    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(resolveSize(Ui.dp(200), w), Ui.dp(44)); }
    @Override protected void onDraw(Canvas c) {
        float pad = Ui.dp(16), l = pad, r = getWidth() - pad, cy = getHeight() / 2f, t = Ui.dp(10);
        float x = l + (r - l) * v;
        rf.set(l, cy - t / 2, r, cy + t / 2);
        if (cols != null) {
            tp.setShader(new LinearGradient(l, 0, r, 0, cols, null, Shader.TileMode.CLAMP));
            c.drawRoundRect(rf, t / 2, t / 2, tp);
        } else {
            tp.setShader(null);
            tp.setColor(0x26FFFFFF);
            c.drawRoundRect(rf, t / 2, t / 2, tp);
            rf.set(l, cy - t / 2, Math.max(x, l + t), cy + t / 2);
            tp.setShader(new LinearGradient(l, 0, Math.max(x, l + 2), 0, Ui.scale(accent, .45f), accent, Shader.TileMode.CLAMP));
            c.drawRoundRect(rf, t / 2, t / 2, tp);
        }
        rf.set(l, cy - t / 2, r, cy + t / 2);
        c.drawRoundRect(rf, t / 2, t / 2, bp);
        halo.setShader(new RadialGradient(x, cy, Ui.dp(24), Ui.alpha(accent, 0x70), Ui.alpha(accent, 0), Shader.TileMode.CLAMP));
        c.drawCircle(x, cy, Ui.dp(24), halo);
        th.setColor(0xFFFFFFFF);
        c.drawCircle(x, cy, Ui.dp(11), th);
        th.setColor(cols != null ? Color.TRANSPARENT : Ui.alpha(accent, 0xFF));
        if (cols == null) c.drawCircle(x, cy, Ui.dp(5), th);
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) getParent().requestDisallowInterceptTouchEvent(true);
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
            float pad = Ui.dp(16);
            v = Math.max(0, Math.min(1, (e.getX() - pad) / Math.max(1, getWidth() - 2 * pad)));
            int st = Math.round(v * 20);
            if (a == MotionEvent.ACTION_DOWN) { Hap.click(); lastStep = st; }
            else if (st != lastStep) { lastStep = st; if (st == 0 || st == 20) Hap.click(); else Hap.tick(); }
            invalidate();
            if (cb != null) cb.on(v, true);
        }
        return true;
    }
}

class ColorWheel extends View {
    interface Cb { void on(float hue, float sat); }
    float hue, sat = 1f, lastTick = -999;
    Cb cb;
    final Paint wp = new Paint(Paint.ANTI_ALIAS_FLAG), rp = new Paint(Paint.ANTI_ALIAS_FLAG), tp = new Paint(Paint.ANTI_ALIAS_FLAG), gp = new Paint(Paint.ANTI_ALIAS_FLAG);
    float cx, cy, rad;
    int shown = 0xFFFFFFFF;

    ColorWheel(Context c) { super(c); }
    void set(float h, float s, int color) { hue = h; sat = s; shown = color; invalidate(); }

    @Override protected void onMeasure(int w, int h) {
        int s = Math.min(resolveSize(Ui.dp(280), w), Ui.dp(320));
        setMeasuredDimension(s, s);
    }
    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        cx = w / 2f; cy = h / 2f; rad = Math.min(w, h) / 2f - Ui.dp(14);
        int[] cs = new int[13];
        for (int i = 0; i < 13; i++) cs[i] = Ui.hsv(i * 30f, 1f, 1f);
        wp.setShader(new SweepGradient(cx, cy, cs, null));
        rp.setShader(new RadialGradient(cx, cy, rad, 0xFFFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        gp.setShader(new RadialGradient(cx, cy, rad + Ui.dp(14), new int[]{0x00000000, 0x30FFFFFF, 0x00FFFFFF}, new float[]{.86f, .94f, 1f}, Shader.TileMode.CLAMP));
    }
    @Override protected void onDraw(Canvas c) {
        c.drawCircle(cx, cy, rad + Ui.dp(14), gp);
        c.drawCircle(cx, cy, rad, wp);
        c.drawCircle(cx, cy, rad, rp);
        tp.setStyle(Paint.Style.STROKE);
        tp.setStrokeWidth(Ui.dp(1.2f));
        tp.setColor(0x66FFFFFF);
        c.drawCircle(cx, cy, rad, tp);
        double a = Math.toRadians(hue);
        float x = (float) (cx + Math.cos(a) * sat * rad), y = (float) (cy + Math.sin(a) * sat * rad);
        tp.setStyle(Paint.Style.FILL);
        tp.setColor(0x55000000);
        c.drawCircle(x, y + Ui.dp(2), Ui.dp(15), tp);
        tp.setColor(0xFFFFFFFF);
        c.drawCircle(x, y, Ui.dp(15), tp);
        tp.setColor(shown | 0xFF000000);
        c.drawCircle(x, y, Ui.dp(11), tp);
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) getParent().requestDisallowInterceptTouchEvent(true);
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
            float dx = e.getX() - cx, dy = e.getY() - cy;
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            hue = (float) ((Math.toDegrees(Math.atan2(dy, dx)) + 360) % 360);
            sat = Math.min(1f, d / rad);
            if (a == MotionEvent.ACTION_DOWN) { Hap.click(); lastTick = hue; }
            else { float df = Math.abs(hue - lastTick); if (df > 180) df = 360 - df; if (df >= 10) { lastTick = hue; Hap.tick(); } }
            invalidate();
            if (cb != null) cb.on(hue, sat);
        }
        return true;
    }
}

class AmbientView extends View {
    int cur = 0xFF1B2060, target = 0xFF1B2060;
    boolean immersive = true;
    float phase;
    final Paint p = new Paint();
    ValueAnimator va;

    AmbientView(Context c) { super(c); }
    void setTarget(int rgb) { target = rgb == 0 ? 0xFF1A2060 : rgb; }
    void setImmersive(boolean on) {
        immersive = on;
        if (isAttachedToWindow()) { if (on) startAnim(); else if (va != null) va.cancel(); }
        invalidate();
    }
    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (immersive) startAnim();
    }
    void startAnim() {
        if (va != null) va.cancel();
        va = ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(36000);
        va.setRepeatCount(ValueAnimator.INFINITE);
        va.setInterpolator(new LinearInterpolator());
        va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) {
                phase = (Float) a.getAnimatedValue();
                cur = Ui.lerp(cur, target, 0.08f);
                invalidate();
            }
        });
        va.start();
    }
    @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); if (va != null) va.cancel(); }
    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        c.drawColor(Ui.BG);
        if (!immersive) return;
        float[] hsv = Ui.toHsv(cur);
        for (int i = 0; i < 4; i++) {
            double ang = phase * Math.PI * 2 * (i % 2 == 0 ? 1 : -1) + i * 1.9;
            float x = (float) (w * (0.5 + 0.42 * Math.cos(ang)));
            float y = (float) (h * (0.18 + 0.22 * i) + h * 0.06 * Math.sin(ang * 2));
            int col = Ui.hsv(hsv[0] + (i == 0 ? 0 : i * 28f), Math.min(1f, hsv[1] + .1f), Math.max(.55f, hsv[2]));
            float rad = w * (0.78f + 0.12f * i);
            p.setShader(new RadialGradient(x, y, rad, Ui.alpha(col, i == 0 ? 0x70 : 0x46), Ui.alpha(col, 0), Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
        }
        p.setShader(new LinearGradient(0, 0, 0, h, new int[]{0x66000000, 0x00000000, 0x00000000, 0xAA000000}, new float[]{0, .25f, .6f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
    }
}

class PowerButton extends View {
    boolean on = true;
    int glow = Ui.ACCENT;
    final GlassDrawable gd = new GlassDrawable(Ui.dp(200));
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF rf = new RectF();

    PowerButton(Context c) { super(c); setClickable(true); }
    void set(boolean o, int g) { on = o; glow = g; invalidate(); }
    @Override protected void onMeasure(int w, int h) { int s = Ui.dp(168); setMeasuredDimension(s, s); }
    @Override protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Ui.dp(62);
        if (on) {
            p.setShader(new RadialGradient(cx, cy, Ui.dp(84), new int[]{Ui.alpha(glow, 0x90), Ui.alpha(glow, 0x30), Ui.alpha(glow, 0)}, new float[]{.55f, .8f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, Ui.dp(84), p);
            p.setShader(null);
        }
        gd.setBounds((int) (cx - r), (int) (cy - r), (int) (cx + r), (int) (cy + r));
        gd.tint(on ? glow : 0);
        gd.draw(c);
        int ic = on ? 0xFFFFFFFF : 0xFF8890AA;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Ui.dp(4.5f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(ic);
        float ir = Ui.dp(22);
        rf.set(cx - ir, cy - ir, cx + ir, cy + ir);
        c.drawArc(rf, -60, 300, false, p);
        c.drawLine(cx, cy - ir - Ui.dp(4), cx, cy - Ui.dp(2), p);
        p.setStyle(Paint.Style.FILL);
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) { Hap.click(); animate().scaleX(.93f).scaleY(.93f).setDuration(90).start(); }
        else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) animate().scaleX(1f).scaleY(1f).setDuration(180).start();
        return super.onTouchEvent(e);
    }
}

class Swatch extends View {
    int color;
    boolean sel;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    Swatch(Context c, int col) { super(c); color = col; setClickable(true); }
    @Override protected void onMeasure(int w, int h) { int s = Ui.dp(44); setMeasuredDimension(s, s); }
    @Override protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, cy, Ui.dp(24), new int[]{Ui.alpha(color, 0x60), Ui.alpha(color, 0)}, null, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, Ui.dp(24), p);
        p.setShader(new LinearGradient(0, 0, getWidth(), getHeight(), Ui.lerp(color, 0xFFFFFFFF, .25f), color, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, Ui.dp(15), p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Ui.dp(sel ? 2.2f : 1f));
        p.setColor(sel ? 0xFFFFFFFF : 0x55FFFFFF);
        c.drawCircle(cx, cy, Ui.dp(sel ? 19 : 15), p);
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) { Hap.click(); animate().scaleX(.88f).scaleY(.88f).setDuration(80).start(); }
        else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) animate().scaleX(1f).scaleY(1f).setDuration(150).start();
        return super.onTouchEvent(e);
    }
}

class GlassSwitch extends View {
    boolean on;
    float pos;
    int accent = Ui.ACCENT;
    Runnable change;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF rf = new RectF();
    GlassSwitch(Context c, boolean o) {
        super(c);
        on = o; pos = o ? 1 : 0;
        setClickable(true);
        setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { set(!on, true); }
        });
    }
    void set(boolean o, boolean fire) {
        on = o;
        ValueAnimator a = ValueAnimator.ofFloat(pos, o ? 1 : 0);
        a.setDuration(180);
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator va) { pos = (Float) va.getAnimatedValue(); invalidate(); }
        });
        a.start();
        if (fire) Hap.click();
        if (fire && change != null) change.run();
    }
    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(Ui.dp(54), Ui.dp(32)); }
    @Override protected void onDraw(Canvas c) {
        rf.set(Ui.dp(1), Ui.dp(2), getWidth() - Ui.dp(1), getHeight() - Ui.dp(2));
        p.setStyle(Paint.Style.FILL);
        p.setColor(Ui.lerp(0xFF2A2F45, accent, pos));
        p.setAlpha(Math.round(110 + 80 * pos));
        c.drawRoundRect(rf, rf.height() / 2, rf.height() / 2, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Ui.dp(1));
        p.setColor(0x55FFFFFF);
        c.drawRoundRect(rf, rf.height() / 2, rf.height() / 2, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        float r = Ui.dp(10.5f);
        float x = rf.left + Ui.dp(4) + r + (rf.width() - 2 * r - Ui.dp(8)) * pos;
        c.drawCircle(x, getHeight() / 2f, r, p);
    }
}

class EqView extends View {
    float[] lv = new float[7];
    int color = Ui.ACCENT;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    EqView(Context c) { super(c); }
    void set(float bass, float level, float high, int col) {
        color = col;
        float[] t = {bass, bass * .75f + level * .25f, level, level * .7f + high * .3f, level * .5f + high * .5f, high, high * .8f};
        for (int i = 0; i < 7; i++) lv[i] = lv[i] * .45f + t[i] * .55f;
        invalidate();
    }
    @Override protected void onDraw(Canvas c) {
        int n = lv.length;
        float gap = Ui.dp(8), bw = (getWidth() - gap * (n - 1)) / n, h = getHeight();
        for (int i = 0; i < n; i++) {
            float bh = Math.max(Ui.dp(8), h * Math.min(1f, lv[i]));
            float x = i * (bw + gap);
            p.setShader(new LinearGradient(0, h - bh, 0, h, color, Ui.alpha(color, 0x40), Shader.TileMode.CLAMP));
            c.drawRoundRect(x, h - bh, x + bw, h, bw / 2, bw / 2, p);
        }
        p.setShader(null);
    }
}

class NavBar extends LinearLayout {
    interface Cb { void on(int i); }
    final TextView[] icons, labels;
    final View[] items;
    final GlassDrawable pill = new GlassDrawable(Ui.dp(26));
    final int n;
    int sel = 0;
    float pillX = -1, pillScale = 1f, downX, downY, grab;
    boolean dragging, maybe;
    ValueAnimator anim;
    final int slop;
    Cb cb;

    NavBar(Context c, String[] emojis, String[] names) {
        super(c);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER);
        setBackground(new GlassDrawable(Ui.dp(34)));
        setPadding(Ui.dp(8), Ui.dp(8), Ui.dp(8), Ui.dp(8));
        slop = android.view.ViewConfiguration.get(c).getScaledTouchSlop();
        pill.tint(Ui.ACCENT);
        n = names.length;
        icons = new TextView[n]; labels = new TextView[n]; items = new View[n];
        for (int i = 0; i < n; i++) {
            final int idx = i;
            LinearLayout it = new LinearLayout(c);
            it.setOrientation(VERTICAL);
            it.setGravity(Gravity.CENTER);
            it.setPadding(0, Ui.dp(7), 0, Ui.dp(7));
            icons[i] = Ui.text(c, emojis[i], 20, Ui.TEXT, false);
            labels[i] = Ui.text(c, names[i], 10.5f, Ui.SUB, true);
            it.addView(icons[i], Ui.lp(-2, -2));
            it.addView(labels[i], Ui.lp(-2, -2, 0, 3, 0, 0));
            it.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) {
                    if (idx != sel) { select(idx); if (cb != null) cb.on(idx); }
                }
            });
            items[i] = it;
            addView(it, new LayoutParams(0, -2, 1f));
        }
        select(0);
    }

    float itemW() { return (getWidth() - getPaddingLeft() - getPaddingRight()) / (float) n; }
    float centerOf(int i) { return getPaddingLeft() + itemW() * (i + .5f); }
    int indexAt(float x) { return Math.max(0, Math.min(n - 1, (int) ((x - getPaddingLeft()) / Math.max(1f, itemW())))); }

    void labels(int i) {
        for (int k = 0; k < n; k++) {
            boolean s = k == i;
            labels[k].setTextColor(s ? 0xFFFFFFFF : Ui.SUB);
            icons[k].setAlpha(s ? 1f : .65f);
        }
    }

    void select(int i) {
        boolean changed = i != sel;
        sel = i;
        labels(i);
        if (changed) Hap.tick();
        if (!dragging && getWidth() > 0) animateTo(i);
    }

    void animateTo(int i) {
        if (anim != null) anim.cancel();
        if (pillX < 0) pillX = centerOf(i);
        anim = ValueAnimator.ofFloat(pillX, centerOf(i));
        anim.setDuration(300);
        anim.setInterpolator(new android.view.animation.OvershootInterpolator(1.0f));
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) { pillX = (Float) a.getAnimatedValue(); invalidate(); }
        });
        anim.start();
    }

    void setPillScale(float s) { pillScale = s; invalidate(); }
    float getPillScale() { return pillScale; }
    void scalePill(float to) {
        android.animation.ObjectAnimator o = android.animation.ObjectAnimator.ofFloat(this, "pillScale", pillScale, to);
        o.setDuration(180);
        o.start();
    }

    @Override protected void dispatchDraw(Canvas c) {
        if (getWidth() > 0 && pillX < 0) pillX = centerOf(sel);
        if (pillX >= 0) {
            float w = itemW() - Ui.dp(4), h = getHeight() - getPaddingTop() - getPaddingBottom();
            int l = Math.round(pillX - w / 2);
            c.save();
            c.scale(pillScale, pillScale, pillX, getHeight() / 2f);
            pill.setBounds(l, getPaddingTop(), Math.round(l + w), Math.round(getPaddingTop() + h));
            pill.draw(c);
            c.restore();
        }
        super.dispatchDraw(c);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        if (!dragging) pillX = centerOf(sel);
    }

    boolean pillHit(float x, float y) { return pillX >= 0 && Math.abs(x - pillX) <= itemW() / 2f && y >= 0 && y <= getHeight(); }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) { downX = e.getX(); downY = e.getY(); maybe = pillHit(downX, downY); }
        else if (a == MotionEvent.ACTION_MOVE && maybe && !dragging && Math.abs(e.getX() - downX) > slop) {
            dragging = true;
            grab = downX - pillX;
            if (anim != null) anim.cancel();
            getParent().requestDisallowInterceptTouchEvent(true);
            scalePill(1.1f);
            Hap.click();
            return true;
        }
        return dragging;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (!dragging) return super.onTouchEvent(e);
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_MOVE) {
            pillX = Math.max(centerOf(0), Math.min(centerOf(n - 1), e.getX() - grab));
            int idx = indexAt(pillX);
            if (idx != sel) { sel = idx; labels(idx); Hap.tick(); if (cb != null) cb.on(idx); }
            invalidate();
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            dragging = false; maybe = false;
            scalePill(1f);
            animateTo(sel);
            Hap.click();
        }
        return true;
    }
}


/** A TextView whose height always covers every line of its text (prevents clipped last lines). */
class FullText extends TextView {
    FullText(Context c) { super(c); }
    @Override protected void onMeasure(int w, int h) {
        super.onMeasure(w, h);
        android.text.Layout l = getLayout();
        if (l != null && getMeasuredWidth() > 0 && View.MeasureSpec.getMode(h) != View.MeasureSpec.EXACTLY) {
            int need = l.getHeight() + getCompoundPaddingTop() + getCompoundPaddingBottom();
            if (getMeasuredHeight() < need) setMeasuredDimension(getMeasuredWidth(), need);
        }
    }
}


/** Rounded checkbox with a tick. */
class GlassCheck extends View {
    boolean on;
    Runnable change;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF rf = new RectF();
    GlassCheck(Context c, boolean o) {
        super(c);
        on = o;
        setClickable(true);
        setOnClickListener(new OnClickListener() { @Override public void onClick(View v) { toggle(); } });
    }
    void toggle() {
        on = !on;
        Hap.click();
        invalidate();
        if (change != null) change.run();
    }
    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(Ui.dp(28), Ui.dp(28)); }
    @Override protected void onDraw(Canvas c) {
        float s = Ui.dp(24), l = (getWidth() - s) / 2f, t = (getHeight() - s) / 2f;
        rf.set(l, t, l + s, t + s);
        float r = Ui.dp(8);
        p.setStyle(on ? Paint.Style.FILL : Paint.Style.STROKE);
        p.setStrokeWidth(Ui.dp(2));
        p.setColor(on ? Ui.ACCENT : 0xCCFFFFFF);
        c.drawRoundRect(rf, r, r, p);
        if (on) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Ui.dp(2.6f));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setColor(0xFFFFFFFF);
            android.graphics.Path tick = new android.graphics.Path();
            tick.moveTo(l + s * .26f, t + s * .52f);
            tick.lineTo(l + s * .43f, t + s * .69f);
            tick.lineTo(l + s * .76f, t + s * .33f);
            c.drawPath(tick, p);
        }
    }
}
