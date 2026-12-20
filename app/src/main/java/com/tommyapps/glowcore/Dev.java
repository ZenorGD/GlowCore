package com.tommyapps.glowcore;

import org.json.JSONObject;

final class Dev {
    String name, addr;
    int proto = 2;   // 0 = ELK-BLEDOM/BLEDDM, 1 = Lotus alt, 2 = both
    int order = 0;   // colour order index into Proto.ORDERS
    boolean auto = true;   // use in schedules / widget
    boolean sel = false;   // chosen to control right now

    Dev(String n, String a) { name = n; addr = a; }

    JSONObject json() {
        JSONObject o = new JSONObject();
        try { o.put("n", name); o.put("a", addr); o.put("p", proto); o.put("o", order); o.put("u", auto); o.put("s", sel); } catch (Exception e) { }
        return o;
    }
    static Dev from(JSONObject o) {
        Dev d = new Dev(o.optString("n", "LED"), o.optString("a", ""));
        d.proto = o.optInt("p", 2); d.order = o.optInt("o", 0); d.auto = o.optBoolean("u", true); d.sel = o.optBoolean("s", false);
        return d;
    }
}
