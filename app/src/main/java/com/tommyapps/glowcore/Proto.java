package com.tommyapps.glowcore;

import java.util.ArrayList;
import java.util.List;

/** 9-byte command frames used by ELK-BLEDOM / BLEDDM / Lotus Lantern style BLE LED controllers. */
final class Proto {
    static final String[] NAMES = {"ELK-BLEDOM / BLEDDM", "Lotus Lantern (alt)", "Auto (recommended)"};
    static final String[] ORDERS = {"RGB", "RBG", "GRB", "GBR", "BRG", "BGR"};

    static byte[] b(int... v) {
        byte[] o = new byte[v.length];
        for (int i = 0; i < v.length; i++) o[i] = (byte) v[i];
        return o;
    }
    static List<byte[]> pick(int p, byte[] f0, byte[] f1) {
        List<byte[]> l = new ArrayList<byte[]>();
        if (p == 0 || p == 2) l.add(f0);
        if (p == 1 || p == 2) l.add(f1);
        return l;
    }
    static List<byte[]> power(int p, boolean on) {
        List<byte[]> l = pick(p,
                on ? b(0x7E, 0, 4, 0xF0, 0, 1, 0xFF, 0, 0xEF) : b(0x7E, 0, 4, 0, 0, 0, 0xFF, 0, 0xEF),
                on ? b(0x7E, 4, 4, 0xF0, 0, 1, 0xFF, 0, 0xEF) : b(0x7E, 4, 4, 0, 0, 0, 0xFF, 0, 0xEF));
        if (p == 1 || p == 2) l.add(on ? b(0x7E, 7, 4, 0xFF, 0, 1, 2, 1, 0xEF) : b(0x7E, 7, 4, 0, 0, 0, 2, 1, 0xEF));
        return l;
    }
    static int[] reorder(int o, int r, int g, int bl) {
        switch (o) {
            case 1: return new int[]{r, bl, g};
            case 2: return new int[]{g, r, bl};
            case 3: return new int[]{g, bl, r};
            case 4: return new int[]{bl, r, g};
            case 5: return new int[]{bl, g, r};
            default: return new int[]{r, g, bl};
        }
    }
    /** Inverse of reorder(): given the three values as the light sends them, return {r, g, b}. */
    static int[] unorder(int o, int s0, int s1, int s2) {
        switch (o) {
            case 1: return new int[]{s0, s2, s1};
            case 2: return new int[]{s1, s0, s2};
            case 3: return new int[]{s2, s0, s1};
            case 4: return new int[]{s1, s2, s0};
            case 5: return new int[]{s2, s1, s0};
            default: return new int[]{s0, s1, s2};
        }
    }
    static List<byte[]> color(int p, int order, int r, int g, int bl) {
        int[] c = reorder(order, r, g, bl);
        return pick(p, b(0x7E, 0, 5, 3, c[0], c[1], c[2], 0, 0xEF), b(0x7E, 7, 5, 3, c[0], c[1], c[2], 0x10, 0xEF));
    }
    static List<byte[]> bright(int p, int pct) {
        pct = Math.max(0, Math.min(100, pct));
        return pick(p, b(0x7E, 0, 1, pct, 0, 0, 0, 0, 0xEF), b(0x7E, 4, 1, pct, 1, 0xFF, 0xFF, 0, 0xEF));
    }
    static List<byte[]> mode(int p, int id) {
        return pick(p, b(0x7E, 0, 3, id, 3, 0, 0, 0, 0xEF), b(0x7E, 5, 3, id, 6, 0xFF, 0xFF, 0, 0xEF));
    }
    static List<byte[]> speed(int p, int pct) {
        pct = Math.max(0, Math.min(100, pct));
        return pick(p, b(0x7E, 0, 2, pct, 0, 0, 0, 0, 0xEF), b(0x7E, 4, 2, pct, 0xFF, 0xFF, 0xFF, 0, 0xEF));
    }
}
