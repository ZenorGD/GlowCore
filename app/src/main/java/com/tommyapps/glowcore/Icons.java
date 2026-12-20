package com.tommyapps.glowcore;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.CornerPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Five-pointed star with softly rounded corners (filled = saved favourite). */
class StarDrawable extends Drawable {
    final int size;
    int color;
    boolean filled;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path = new Path();

    StarDrawable(int sizePx, int c, boolean f) { size = sizePx; color = c; filled = f; }

    @Override public int getIntrinsicWidth() { return size; }
    @Override public int getIntrinsicHeight() { return size; }

    @Override public void draw(Canvas c) {
        Rect b = getBounds();
        float cx = b.exactCenterX(), cy = b.exactCenterY() + b.height() * 0.03f;
        float R = Math.min(b.width(), b.height()) / 2f - b.width() * 0.08f, r = R * 0.5f;
        path.reset();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float rad = (i % 2 == 0) ? R : r;
            float x = (float) (cx + Math.cos(a) * rad), y = (float) (cy + Math.sin(a) * rad);
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        path.close();
        p.setPathEffect(new CornerPathEffect(R * 0.26f));
        p.setColor(color);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(Math.max(2f, size * 0.1f));
        p.setStyle(filled ? Paint.Style.FILL_AND_STROKE : Paint.Style.STROKE);
        c.drawPath(path, p);
    }
    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(ColorFilter cf) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}

/** Bluetooth rune on a blue rounded badge, used for devices that aren't LED lights. */
class BtDrawable extends Drawable {
    final int size;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path = new Path();
    final RectF rf = new RectF();

    BtDrawable(int sizePx) { size = sizePx; }

    @Override public int getIntrinsicWidth() { return size; }
    @Override public int getIntrinsicHeight() { return size; }

    @Override public void draw(Canvas c) {
        Rect b = getBounds();
        rf.set(b);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF2563EB);
        c.drawRoundRect(rf, b.width() * 0.3f, b.width() * 0.3f, p);
        float w = b.width(), h = b.height(), x0 = b.left, y0 = b.top;
        // rune: spine with two arrow heads, drawn on a 0..1 grid
        float[][] pt = {{.34f, .33f}, {.66f, .67f}, {.5f, .82f}, {.5f, .18f}, {.66f, .33f}, {.34f, .67f}};
        path.reset();
        for (int i = 0; i < pt.length; i++) {
            float x = x0 + pt[i][0] * w, y = y0 + pt[i][1] * h;
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(2f, w * 0.085f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(0xFFFFFFFF);
        c.drawPath(path, p);
    }
    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(ColorFilter cf) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
