package com.tommyapps.glowcore;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.LinkedHashMap;
import java.util.Map;

/** Scan UI shared by the setup flow and the Devices page. */
final class ScanPanel {
    final MainActivity a;
    final Lights L;
    final Runnable onAdded;
    LinearLayout root, results;
    TextView info;
    GlassButton scanBtn;
    GlassSwitch only;
    boolean scanning;
    final LinkedHashMap<String, String[]> found = new LinkedHashMap<String, String[]>();

    ScanPanel(MainActivity act, Runnable added) { a = act; L = act.L; onAdded = added; }

    View view() {
        root = Ui.col(a);
        LinearLayout r = Ui.row(a);
        scanBtn = new GlassButton(a, "🔍  Scan for lights");
        scanBtn.active(true, a.accent());
        scanBtn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (scanning) stop(); else start(); } });
        r.addView(scanBtn, Ui.lp(-2, -2));
        r.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        r.addView(Ui.text(a, "LED only", 12.5f, Ui.SUB, true), Ui.lp(-2, -2, 0, 0, 8, 0));
        only = new GlassSwitch(a, true);
        only.accent = a.accent();
        only.change = new Runnable() { @Override public void run() { render(); } };
        r.addView(only, Ui.lp(-2, -2));
        root.addView(r, Ui.wm(0, 8));
        info = Ui.text(a, "Switch your light on, keep it close, then scan.", 13, Ui.SUB, false);
        root.addView(info, Ui.wm(0, 8));
        results = Ui.col(a);
        root.addView(results, Ui.wm(0, 0));
        return root;
    }

    void start() {
        a.ensureBt(new Runnable() {
            @Override public void run() {
                found.clear();
                scanning = true;
                scanBtn.setText("■  Stop scanning");
                info.setText("Scanning… this takes about 12 seconds.");
                render();
                L.scan(new Lights.ScanCb() {
                    @Override public void found(String name, String addr, int rssi) {
                        String[] old = found.get(addr);
                        if (old == null || (old[0] == null && name != null)) found.put(addr, new String[]{name, String.valueOf(rssi)});
                        else old[1] = String.valueOf(rssi);
                        render();
                    }
                    @Override public void done() {
                        scanning = false;
                        scanBtn.setText("🔍  Scan again");
                        info.setText(found.isEmpty() ? "No lights found. Check that the light is on and not connected to another app. On Android 11 and older, location must be switched on for Bluetooth scanning." : "Tap a light to add it.");
                        render();
                    }
                });
            }
        });
    }
    void stop() { L.stopScanNow(true); }

    void render() {
        if (results == null) return;
        results.removeAllViews();
        for (Map.Entry<String, String[]> e : found.entrySet()) {
            final String addr = e.getKey();
            final String name = e.getValue()[0];
            if (L.find(addr) != null) continue;
            if (only.on && !Lights.looksLikeLed(name)) continue;
            GlassLayout r = new GlassLayout(a, 24);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            if (Lights.looksLikeLed(name)) r.addView(Ui.text(a, "💡", 22, Ui.TEXT, false), Ui.lp(-2, -2, 0, 0, 12, 0));
            else {
                android.widget.ImageView bt = new android.widget.ImageView(a);
                bt.setImageDrawable(new BtDrawable(Ui.dp(32)));
                r.addView(bt, Ui.lp(Ui.dp(32), Ui.dp(32), 0, 0, 12, 0));
            }
            LinearLayout tx = Ui.col(a);
            tx.addView(Ui.text(a, name == null ? "Unnamed device" : name, 15, Ui.TEXT, true), Ui.lp(-2, -2));
            tx.addView(Ui.text(a, addr + "  ·  " + e.getValue()[1] + " dBm", 11.5f, Ui.SUB, false), Ui.lp(-2, -2, 0, 2, 0, 0));
            r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
            r.addView(Ui.text(a, "Add", 14, a.accent(), true), Ui.lp(-2, -2));
            r.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    L.addDevice(name, addr);
                    a.toast("Adding " + (name == null ? "light" : name) + "…");
                    render();
                    if (onAdded != null) onAdded.run();
                }
            });
            results.addView(r, Ui.wm(0, 8));
        }
    }
}

final class DevicesPage extends Page {
    ScanPanel panel;
    boolean autoScan;
    LinearLayout mine;
    String sig = "";

    DevicesPage(MainActivity a) { super(a); }

    @Override View build() {
        LinearLayout c = content();
        GlassLayout sc = card();
        sc.addView(h2("Find lights"), Ui.wm(0, 8));
        panel = new ScanPanel(a, new Runnable() { @Override public void run() { sig = ""; refresh(); } });
        sc.addView(panel.view(), Ui.wm(0, 0));
        c.addView(sc, full(4, 16));
        c.addView(h2("My lights"), full(0, 8));
        mine = Ui.col(a);
        c.addView(mine, full(0, 0));
        return Ui.scroll(a, c);
    }

    @Override void onHide() { L.stopScanNow(false); }
    @Override void onShow() {
        sig = ""; refresh();
        if (autoScan) { autoScan = false; panel.root.postDelayed(new Runnable() { @Override public void run() { panel.start(); } }, 450); }
    }

    @Override void refresh() {
        if (mine == null) return;
        StringBuilder sb = new StringBuilder();
        for (Dev d : L.devs) sb.append(d.addr).append(d.name).append(L.state(d)).append(L.links.get(d.addr) == null ? "" : L.links.get(d.addr).lastHex).append(d.proto).append(d.order).append(d.auto);
        if (sb.toString().equals(sig)) return;
        sig = sb.toString();
        mine.removeAllViews();
        if (L.devs.isEmpty()) {
            TextView t = sub("Nothing saved yet. Scan above and tap a light to add it.");
            mine.addView(t, full(0, 0));
        }
        for (final Dev d : L.devs) mine.addView(devCard(d), full(0, 12));
    }

    View devCard(final Dev d) {
        GlassLayout g = new GlassLayout(a, 28);
        int st = L.state(d);
        LinearLayout top = Ui.row(a);
        top.addView(Ui.text(a, "●", 14, st == BleLink.READY ? 0xFF4CE08A : st == BleLink.CONNECTING ? 0xFFFFC24C : 0xFF666C86, false), Ui.lp(-2, -2, 0, 0, 10, 0));
        LinearLayout tx = Ui.col(a);
        tx.addView(Ui.text(a, d.name, 16, Ui.TEXT, true), Ui.lp(-2, -2));
        tx.addView(Ui.text(a, d.addr + "  ·  " + (st == BleLink.READY ? "Connected" : st == BleLink.CONNECTING ? "Connecting…" : "Not connected"), 11.5f, Ui.SUB, false), Ui.lp(-2, -2, 0, 2, 0, 0));
        top.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        g.addView(top, Ui.wm(0, st == BleLink.READY ? 8 : 12));
        BleLink lk = L.links.get(d.addr);
        if (lk != null && st == BleLink.READY) {
            String s = lk.reports
                    ? "✓ Live sync: this light reports changes (e.g. from its remote), so GlowCore stays up to date.\nLast data: " + lk.lastHex
                    : "Live sync: no updates received yet. Change something with the remote. If nothing shows up here, this controller can't report its state.";
            TextView ls = Ui.text(a, s, 12, lk.reports ? 0xFF7BE3A5 : Ui.SUB, false);
            g.addView(ls, Ui.wm(0, 12));
        }

        LinearLayout br = Ui.row(a);
        br.addView(chip(st == BleLink.OFF ? "Connect" : "Disconnect", st == BleLink.OFF, new View.OnClickListener() {
            @Override public void onClick(View v) { if (L.state(d) == BleLink.OFF) a.connectWithPerms(d); else L.disconnect(d); }
        }), Ui.lp(-2, -2, 0, 0, 8, 0));
        br.addView(chip("🧪 Test", false, new View.OnClickListener() {
            @Override public void onClick(View v) { if (L.state(d) == BleLink.READY) { L.test(d); a.toast("Look for red, green, then blue"); } else a.toast("Connect first"); }
        }), Ui.lp(-2, -2, 0, 0, 8, 0));
        br.addView(chip("✏️ Rename", false, new View.OnClickListener() {
            @Override public void onClick(View v) { a.renameSheet(d, new Runnable() { @Override public void run() { sig = ""; refresh(); } }); }
        }), Ui.lp(-2, -2, 0, 0, 8, 0));
        GlassButton forget = chip("Forget", false, new View.OnClickListener() {
            @Override public void onClick(View v) { L.removeDevice(d); sig = ""; refresh(); }
        });
        forget.setTextColor(0xFFFF8A8A);
        br.addView(forget, Ui.lp(-2, -2));
        g.addView(Ui.hscroll(a, br), Ui.wm(0, 12));

        g.addView(Ui.text(a, "Protocol", 12.5f, Ui.SUB, true), Ui.lp(-2, -2, 2, 0, 0, 6));
        LinearLayout pr = Ui.row(a);
        for (int i = 0; i < Proto.NAMES.length; i++) {
            final int idx = i;
            pr.addView(chip(Proto.NAMES[i], d.proto == i, new View.OnClickListener() {
                @Override public void onClick(View v) { d.proto = idx; L.save(); sig = ""; refresh(); }
            }), Ui.lp(-2, -2, 0, 0, 6, 0));
        }
        g.addView(Ui.hscroll(a, pr), Ui.wm(0, 12));

        g.addView(Ui.text(a, "Colour order (try another if colours look wrong)", 12.5f, Ui.SUB, true), Ui.lp(-2, -2, 2, 0, 0, 6));
        LinearLayout or = Ui.row(a);
        for (int i = 0; i < Proto.ORDERS.length; i++) {
            final int idx = i;
            GlassButton b = chip(Proto.ORDERS[i], d.order == i, new View.OnClickListener() {
                @Override public void onClick(View v) { d.order = idx; L.save(); sig = ""; refresh(); if (L.power && L.soft == null && L.hw < 0) L.applyStatic(); }
            });
            b.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(14), Ui.dp(10));
            or.addView(b, Ui.lp(-2, -2, 0, 0, 6, 0));
        }
        g.addView(Ui.hscroll(a, or), Ui.wm(0, 12));

        LinearLayout ar = Ui.row(a);
        ar.addView(Ui.text(a, "Connect automatically", 14, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        final GlassSwitch sw = new GlassSwitch(a, d.auto);
        sw.accent = a.accent();
        sw.change = new Runnable() { @Override public void run() { d.auto = sw.on; L.save(); } };
        ar.addView(sw, Ui.lp(-2, -2));
        g.addView(ar, Ui.wm(0, 0));
        return g;
    }
}
