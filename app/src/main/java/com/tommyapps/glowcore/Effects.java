package com.tommyapps.glowcore;

/** Built-in hardware modes, scenes and software (app-driven) effects. */
final class Effects {
    static final int HW_BASE = 0x87;
    static final String[] HW = {
            "Jump 3 Colors", "Jump 7 Colors", "Fade 3 Colors", "Fade 7 Colors",
            "Fade Red", "Fade Green", "Fade Blue", "Fade Yellow", "Fade Cyan", "Fade Purple", "Fade White",
            "Fade Red-Green", "Fade Red-Blue", "Fade Green-Blue",
            "Flash Red", "Flash Green", "Flash Blue", "Flash Yellow", "Flash Cyan", "Flash Purple", "Flash White",
            "Flash 7 Colors"};
    static final int[] BASIC = {0xFFFF2A2A, 0xFF2AFF5A, 0xFF2A4AFF, 0xFFFFE02A, 0xFF2AF0FF, 0xFFB02AFF, 0xFFFFFFFF};

    static int hwColor(int id) {
        int i = id - HW_BASE;
        if (i >= 4 && i <= 10) return BASIC[i - 4];
        if (i >= 14 && i <= 20) return BASIC[i - 14];
        if (i == 11) return 0xFFB0C020;
        if (i == 12) return 0xFFE02AA0;
        if (i == 13) return 0xFF2AB0B0;
        return 0xFFB060FF;
    }

    static final String[] SOFT = {"Rainbow", "Breathe", "Candle", "Fire", "Aurora", "Ocean", "Police", "Party", "Thunder", "Heartbeat", "Strobe", "Sunrise"};
    static final String[] SOFT_EMOJI = {"🌈", "🫧", "🕯️", "🔥", "🌌", "🌊", "🚨", "🎉", "⛈️", "💓", "⚡", "🌅"};

    static double hash(long n) {
        long x = n * 0x9E3779B97F4A7C15L;
        x ^= (x >>> 29); x *= 0xBF58476D1CE4E5B9L; x ^= (x >>> 32);
        return ((x >>> 11) & 0xFFFFFL) / (double) 0x100000L;
    }
    static double noise(double t) {
        long i = (long) Math.floor(t);
        double f = t - i; f = f * f * (3 - 2 * f);
        return hash(i) * (1 - f) + hash(i + 1) * f;
    }

    /** Colour (full brightness) of a software effect at time t (ms). */
    static int soft(String name, long t, int base, int speed) {
        float k = 0.35f + speed / 50f * 0.9f;
        double s = t / 1000.0 * k;
        float[] bh = Ui.toHsv(base);
        if ("Rainbow".equals(name)) return Ui.hsv((float) (s * 45), 1f, 1f);
        if ("Breathe".equals(name)) { double v = Math.pow(Math.sin(s * 2.2) * .5 + .5, 1.6); return Ui.scale(base, (float) (.06 + .94 * v)); }
        if ("Candle".equals(name)) { double n = noise(t / 85.0 * k) * .55 + noise(t / 230.0 * k + 40) * .45; return Ui.scale(0xFFFF9329, (float) (.35 + .65 * n)); }
        if ("Fire".equals(name)) { double n = noise(t / 70.0 * k); return Ui.hsv((float) (6 + 30 * noise(t / 140.0 * k + 9)), 1f, (float) (.45 + .55 * n)); }
        if ("Aurora".equals(name)) return Ui.hsv((float) (150 + 100 * Math.sin(s * .5) + 20 * Math.sin(s * 1.3)), .85f, (float) (.65 + .35 * Math.sin(s * .9 + 1)));
        if ("Ocean".equals(name)) return Ui.hsv((float) (200 + 28 * Math.sin(s * .6)), 1f, (float) (.65 + .35 * Math.sin(s * 1.1)));
        if ("Police".equals(name)) { long ph = (long) (t / (230.0 / k)); return (ph % 2 == 0) ? 0xFFFF0000 : 0xFF0000FF; }
        if ("Party".equals(name)) return Ui.hsv((float) (hash((long) (t / (520.0 / k))) * 360), 1f, 1f);
        if ("Thunder".equals(name)) { long slot = (long) (t / 120.0); double hh = hash(slot / 6); boolean flash = hh < .45 && hash(slot) < .5; return flash ? 0xFFEAF0FF : 0xFF14183C; }
        if ("Heartbeat".equals(name)) { double p = (s * .8) % 1.0; double v = Math.exp(-Math.pow((p - .08) / .045, 2)) + .75 * Math.exp(-Math.pow((p - .26) / .05, 2)); return Ui.scale(base, (float) (.05 + .95 * Math.min(1, v))); }
        if ("Strobe".equals(name)) { long ph = (long) (t / (90.0 / k)); return ph % 2 == 0 ? 0xFFFFFFFF : 0xFF000000; }
        if ("Sunrise".equals(name)) { double p = (s * .06) % 1.0; return Ui.lerp(Ui.lerp(0xFF300000, 0xFFFF5A1E, (float) Math.min(1, p * 2)), 0xFFFFE6B0, (float) Math.max(0, p * 2 - 1)); }
        return base;
    }

    // ---- Scenes ----
    static final class Scene {
        final String name, emoji; final int color; final String soft; final float bright;
        Scene(String n, String e, int c, String s, float b) { name = n; emoji = e; color = c; soft = s; bright = b; }
    }
    static final Scene[] SCENES = {
            new Scene("Relax", "🛋️", 0xFFFFA45A, null, .55f),
            new Scene("Sunset", "🌇", 0xFFFF5E3A, null, .8f),
            new Scene("Focus", "🎯", 0xFFC8E1FF, null, 1f),
            new Scene("Movie", "🍿", 0xFFFF7838, null, .25f),
            new Scene("Romance", "💖", 0xFFFF1E78, null, .6f),
            new Scene("Forest", "🌲", 0xFF28C85A, null, .7f),
            new Scene("Neon", "🌈", 0xFFFFFFFF, "Rainbow", 1f),
            new Scene("Party", "🎉", 0xFFFFFFFF, "Party", 1f),
            new Scene("Ocean", "🌊", 0xFF1E90FF, "Ocean", .85f),
            new Scene("Aurora", "🌌", 0xFF5AFFB4, "Aurora", .85f),
            new Scene("Candle", "🕯️", 0xFFFF9329, "Candle", .7f),
            new Scene("Fireplace", "🔥", 0xFFFF6A00, "Fire", .9f),
            new Scene("Storm", "⛈️", 0xFF3C4696, "Thunder", 1f),
            new Scene("Night", "🌙", 0xFF2B2BFF, null, .18f),
    };

    static final int[] QUICK = {0xFFFF2D2D, 0xFFFF7A1A, 0xFFFFC21A, 0xFFFFE9B0, 0xFF3DDC5A, 0xFF1AE6C8, 0xFF2D8CFF, 0xFF6A4DFF, 0xFFC03DFF, 0xFFFF3DA0, 0xFFFFFFFF};
}
