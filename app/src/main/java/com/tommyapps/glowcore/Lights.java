package com.tommyapps.glowcore;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Central controller: state, devices, effects, music, sleep timer. */
final class Lights {
    static Lights I;
    static Lights get(Context c) { if (I == null) I = new Lights(c.getApplicationContext()); return I; }

    static final int K_ON = 1, K_OFF = 2, K_COLOR = 3, K_BRIGHT = 4, K_MODE = 5, K_SPEED = 6;

    final Context app;
    final SharedPreferences sp;
    final Handler h = new Handler(Looper.getMainLooper());
    final List<Dev> devs = new ArrayList<Dev>();
    final Map<String, BleLink> links = new HashMap<String, BleLink>();
    final Set<String> synced = new HashSet<String>();
    final List<Runnable> obs = new ArrayList<Runnable>();

    boolean power = true;
    int color = 0xFFFF6A3D;
    float bright = .8f, fade = 1f;
    int hw = -1, speed = 50, live;
    String soft = null;
    boolean music;
    int musicMode = 0;
    float sens = .6f;
    long sleepAt;
    String userName = "";
    boolean askOnLaunch = true, shake = false, haptic = true, lastOk = true, whiteOn = true;
    int bgMode = 0;
    interface ErrUi { void show(String msg, boolean retry); }
    ErrUi errUi;
    Runnable onConnectFail;
    final Set<String> failed = new HashSet<String>();
    final Map<String, Long> lastErr = new HashMap<String, Long>();
    int defProto = 2;

    MusicEngine eng;
    long t0, lastSend;
    float mHue, mAvg;
    long lastBeat, flashUntil;

    Lights(Context c) {
        app = c;
        sp = c.getSharedPreferences("glowcore", Context.MODE_PRIVATE);
        power = sp.getBoolean("power", true);
        color = sp.getInt("color", 0xFFFF6A3D);
        bright = sp.getFloat("bright", .8f);
        speed = sp.getInt("speed", 50);
        userName = sp.getString("name", "");
        askOnLaunch = sp.getBoolean("ask", true);
        whiteOn = sp.getBoolean("whiteOn", true);
        shake = sp.getBoolean("shake", false);
        haptic = sp.getBoolean("haptic", true);
        bgMode = sp.getInt("bg", 0);
        BleLink.rxCb = new BleLink.Rx() { @Override public void on(BleLink l, byte[] d) { onRx(l, d); } };
        BleLink.errCb = new BleLink.Err() { @Override public void on(BleLink l, int kind) { onLinkErr(l, kind); } };
        defProto = sp.getInt("defProto", 2);
        sleepAt = sp.getLong("sleepAt", 0);
        sens = sp.getFloat("sens", .6f);
        try {
            JSONArray a = new JSONArray(sp.getString("devs", "[]"));
            for (int i = 0; i < a.length(); i++) devs.add(Dev.from(a.getJSONObject(i)));
        } catch (Exception e) { }
        live = power ? Ui.scale(color, bright) : 0;
        if (sleepAt > 0 && sleepAt < System.currentTimeMillis()) { sleepAt = 0; sp.edit().putLong("sleepAt", 0).apply(); }
    }

    // ---------- persistence / observers ----------
    void save() {
        JSONArray a = new JSONArray();
        for (Dev d : devs) a.put(d.json());
        sp.edit().putBoolean("power", power).putInt("color", color).putFloat("bright", bright).putInt("speed", speed)
                .putString("name", userName).putBoolean("ask", askOnLaunch).putBoolean("whiteOn", whiteOn).putBoolean("shake", shake).putBoolean("haptic", haptic).putInt("bg", bgMode).putInt("defProto", defProto)
                .putFloat("sens", sens).putString("devs", a.toString()).apply();
    }
    void addObs(Runnable r) { if (!obs.contains(r)) obs.add(r); }
    void removeObs(Runnable r) { obs.remove(r); }
    void changed() { for (Runnable r : new ArrayList<Runnable>(obs)) r.run(); }
    float eff() { return bright * fade; }
    int display() { return power ? live : 0; }
    int readyCount() { int n = 0; for (BleLink l : links.values()) if (l.state == BleLink.READY) n++; return n; }

    // ---------- state reported by the light (remote, other apps) ----------
    void onRx(BleLink l, byte[] d) {
        if (links.get(l.dev.addr) != l) return;
        Boolean on = null;
        int rgb = -1;
        Float br = null;
        int n = d.length;
        if (n == 9 && (d[0] & 0xFF) == 0x7E && (d[8] & 0xFF) == 0xEF) {
            int k = d[2] & 0xFF, v = d[3] & 0xFF;
            if (k == 0x05 && v == 0x03) {
                int[] c = Proto.unorder(l.dev.order, d[4] & 0xFF, d[5] & 0xFF, d[6] & 0xFF);
                rgb = Color.rgb(c[0], c[1], c[2]);
            } else if (k == 0x04 && v == 0xF0) on = true;
            else if (k == 0x04 && v == 0x00) on = false;
            else if (k == 0x01 && v <= 100) br = v / 100f;
        } else if (n >= 9 && ((d[0] & 0xFF) == 0x81 || (d[0] & 0xFF) == 0x66)) {
            int pw = d[2] & 0xFF;
            if (pw == 0x23 || pw == 0x24) {
                on = pw == 0x23;
                if ((d[3] & 0xFF) == 0x61 || (d[3] & 0xFF) == 0x41) {
                    int[] c = Proto.unorder(l.dev.order, d[6] & 0xFF, d[7] & 0xFF, d[8] & 0xFF);
                    rgb = Color.rgb(c[0], c[1], c[2]);
                }
            }
        }
        if (SystemClock.uptimeMillis() - lastSend > 900) applyRemote(on, rgb, br);
        changed();
    }

    /** Update what the app shows to match the light, without sending anything back to it. */
    void applyRemote(Boolean on, int rgb, Float br) {
        boolean ch = false;
        if (on != null && on != power) {
            power = on;
            if (!on) { stopEffectsKeepSelection(); live = 0; }
            ch = true;
        }
        if (rgb != -1 && power && soft == null && !music) {
            int mx = Math.max(Color.red(rgb), Math.max(Color.green(rgb), Color.blue(rgb)));
            if (mx > 0) {
                int cur = live != 0 ? live : Ui.scale(color, eff());
                int diff = Math.abs(Color.red(cur) - Color.red(rgb)) + Math.abs(Color.green(cur) - Color.green(rgb)) + Math.abs(Color.blue(cur) - Color.blue(rgb));
                if (diff > 12 || hw >= 0) {
                    hw = -1;
                    float f = mx / 255f;
                    bright = f;
                    fade = 1f;
                    color = Ui.scale(rgb, 1f / f) | 0xFF000000;
                    live = rgb | 0xFF000000;
                    ch = true;
                }
            }
        }
        if (br != null && hw >= 0 && power && Math.abs(br - bright) > .03f) { bright = br; ch = true; }
        if (ch) {
            if (power && live == 0) live = Ui.scale(color, eff());
            save();
            changed();
            GlowWidget.updateAll(app);
        }
    }

    // ---------- sending ----------
    List<byte[]> build(Dev d, int kind, int a, int b, int c) {
        switch (kind) {
            case K_ON: return Proto.power(d.proto, true);
            case K_OFF: return Proto.power(d.proto, false);
            case K_COLOR: return Proto.color(d.proto, d.order, a, b, c);
            case K_BRIGHT: return Proto.bright(d.proto, a);
            case K_MODE: return Proto.mode(d.proto, a);
            default: return Proto.speed(d.proto, a);
        }
    }
    void to(BleLink l, String key, int kind, int a, int b, int c) {
        lastSend = SystemClock.uptimeMillis();
        List<byte[]> bs = build(l.dev, kind, a, b, c);
        for (int i = 0; i < bs.size(); i++) l.send(key + i, bs.get(i));
    }
    void toLinks(String key, int kind, int a, int b, int c) {
        for (BleLink l : links.values()) if (l.state == BleLink.READY) to(l, key, kind, a, b, c);
    }
    void pushColor(int rgb) {
        live = rgb;
        toLinks("c", K_COLOR, Color.red(rgb), Color.green(rgb), Color.blue(rgb));
        changed();
    }

    // ---------- errors ----------
    void err(String msg) { err(msg, true); }
    void err(String msg, boolean retry) {
        long now = SystemClock.uptimeMillis();
        Long last = lastErr.get(msg);
        if (last != null && now - last < 6000) return;
        lastErr.put(msg, now);
        if (errUi != null) errUi.show(msg, retry);
    }
    boolean hasTargets() { for (BleLink l : links.values()) if (l.want) return true; return false; }
    /** Called on user actions: warns when a chosen light can't be reached. */
    void checkReach() {
        if (!hasTargets() || readyCount() > 0) return;
        String n = null;
        boolean connecting = false;
        for (BleLink l : links.values()) if (l.want) { if (n == null) n = l.dev.name; if (l.state == BleLink.CONNECTING) connecting = true; }
        err(connecting ? "Still connecting to " + n + ". Move closer to the lights and try again."
                : "Can't reach " + n + ". Move closer to the lights and try again.");
    }
    void retry() {
        Set<String> a = new HashSet<String>(failed);
        for (Dev d : devs) if (d.sel) a.add(d.addr);
        failed.clear();
        useLights(a);
    }
    void onLinkErr(BleLink l, int kind) {
        if (links.get(l.dev.addr) != l) return;
        if (kind == BleLink.E_UNSUPPORTED) {
            String n = l.dev.name == null ? "That device" : l.dev.name;
            removeDevice(l.dev);
            err("\u201c" + n + "\u201d is not supported on GlowCore. It isn't an LED light controller.", false);
        } else if (kind == BleLink.E_CONNECT) {
            l.dev.sel = false;
            failed.add(l.dev.addr);
            save();
            err("Couldn't connect to " + l.dev.name + ". Move closer to the lights and try again.", true);
            if (onConnectFail != null) onConnectFail.run();
        } else {
            err("Can't reach " + l.dev.name + ". Move closer to the lights and try again.");
        }
    }

    // ---------- state control ----------
    void stopEffects() {
        h.removeCallbacks(tick);
        h.removeCallbacks(mtick);
        music = false;
        if (eng != null) { eng.stop(); eng = null; }
    }
    void ensureOn() { if (!power) { power = true; sendPower(true); } }

    /** Power commands clear pending writes first; OFF is repeated once for reliability. */
    void sendPower(final boolean on) {
        for (BleLink l : links.values()) if (l.state == BleLink.READY) { l.clear(); to(l, "p", on ? K_ON : K_OFF, 0, 0, 0); }
        if (!on) h.postDelayed(new Runnable() {
            @Override public void run() {
                if (power) return;
                for (BleLink l : links.values()) if (l.state == BleLink.READY) to(l, "p", K_OFF, 0, 0, 0);
            }
        }, 450);
    }

    void setPower(boolean on) {
        checkReach();
        power = on;
        if (!on) {
            stopEffectsKeepSelection();
            live = 0;
            sendPower(false);
        } else {
            sendPower(true);
            resume();
        }
        save();
        changed();
        GlowWidget.updateAll(app);
    }
    /** In-app power toggle: switching on starts at bright white (if enabled in Settings). */
    void toggleFromApp() {
        if (power) setPower(false);
        else if (whiteOn) turnOnWhite();
        else setPower(true);
    }
    void turnOnWhite() {
        checkReach();
        stopEffects();
        hw = -1; soft = null;
        color = 0xFFFFFFFF; bright = 1f; fade = 1f;
        power = true;
        sendPower(true);
        applyStatic();
        save();
        changed();
        GlowWidget.updateAll(app);
    }
    void stopEffectsKeepSelection() {
        h.removeCallbacks(tick);
        h.removeCallbacks(mtick);
        if (eng != null) { eng.stop(); eng = null; }
        music = false;
    }
    void resume() {
        if (hw >= 0) applyHw();
        else if (soft != null) startSoft();
        else applyStatic();
    }
    void applyStatic() { pushColor(Ui.scale(color, eff())); }

    void setColor(int rgb) {
        checkReach();
        stopEffects();
        hw = -1; soft = null;
        color = rgb | 0xFF000000;
        ensureOn();
        applyStatic();
        save();
    }
    void setBright(float b) {
        checkReach();
        bright = Math.max(0f, Math.min(1f, b));
        if (!power) return;
        refreshOut();
        save();
    }
    void refreshOut() {
        if (hw >= 0) { toLinks("b", K_BRIGHT, Math.round(eff() * 100), 0, 0); live = Ui.scale(Effects.hwColor(hw), eff()); changed(); }
        else if (soft == null && !music) applyStatic();
    }
    void setHw(int id) {
        checkReach();
        stopEffects();
        soft = null; hw = id;
        ensureOn();
        applyHw();
        save();
    }
    void applyHw() {
        toLinks("m", K_MODE, hw, 0, 0);
        toLinks("b", K_BRIGHT, Math.round(eff() * 100), 0, 0);
        toLinks("s", K_SPEED, speed, 0, 0);
        live = Ui.scale(Effects.hwColor(hw), eff());
        changed();
    }
    void setSpeed(int s) {
        speed = s;
        if (hw >= 0 && power) toLinks("s", K_SPEED, speed, 0, 0);
        save();
    }
    void setSoft(String name) {
        checkReach();
        stopEffects();
        hw = -1; soft = name;
        ensureOn();
        startSoft();
        save();
    }
    void startSoft() {
        h.removeCallbacks(tick);
        t0 = SystemClock.uptimeMillis();
        h.post(tick);
    }
    final Runnable tick = new Runnable() {
        @Override public void run() {
            if (soft == null || !power) return;
            long t = SystemClock.uptimeMillis() - t0;
            pushColor(Ui.scale(Effects.soft(soft, t, color, speed), eff()));
            h.postDelayed(this, 66);
        }
    };

    // ---------- music ----------
    boolean startMusic() {
        checkReach();
        stopEffects();
        hw = -1; soft = null;
        ensureOn();
        eng = new MusicEngine();
        eng.sens = sens;
        if (!eng.start()) { eng = null; applyStatic(); return false; }
        music = true;
        h.post(mtick);
        changed();
        return true;
    }
    void stopMusic() {
        stopEffects();
        if (power) applyStatic();
        changed();
    }
    void setSens(float s) { sens = s; if (eng != null) eng.sens = s; sp.edit().putFloat("sens", s).apply(); }
    final Runnable mtick = new Runnable() {
        @Override public void run() {
            if (!music || eng == null || !power) return;
            float lv = eng.level, bs = eng.bass, hi = eng.high;
            long now = SystemClock.uptimeMillis();
            mAvg += (lv - mAvg) * .08f;
            boolean beat = lv > mAvg * 1.35f + .06f && now - lastBeat > 190;
            if (beat) lastBeat = now;
            int col;
            if (musicMode == 0) col = Ui.scale(color, Math.max(.04f, lv));
            else if (musicMode == 1) { if (beat) mHue += 47 + (float) (Math.random() * 40); col = Ui.hsv(mHue, 1f, Math.max(.08f, lv)); }
            else if (musicMode == 2) { float ratio = hi / (bs + hi + .001f); col = Ui.hsv(ratio * 280f, 1f, Math.max(.1f, lv)); }
            else { if (beat) flashUntil = now + 80; col = now < flashUntil ? 0xFFFFFFFF : Ui.scale(color, .1f); }
            pushColor(Ui.scale(col, eff()));
            h.postDelayed(this, 45);
        }
    };

    // ---------- sleep timer ----------
    void setSleep(int minutes) {
        sleepAt = System.currentTimeMillis() + minutes * 60000L;
        sp.edit().putLong("sleepAt", sleepAt).apply();
        Sched.set(app, sleepAt, Sched.SLEEP_ID);
        h.removeCallbacks(sleepTick);
        h.post(sleepTick);
        changed();
    }
    void cancelSleep() {
        sleepAt = 0; fade = 1f;
        sp.edit().putLong("sleepAt", 0).apply();
        Sched.cancel(app, Sched.SLEEP_ID);
        h.removeCallbacks(sleepTick);
        refreshOut();
        changed();
    }
    final Runnable sleepTick = new Runnable() {
        @Override public void run() {
            if (sleepAt <= 0) return;
            long rem = sleepAt - System.currentTimeMillis();
            if (rem <= 0) {
                sleepAt = 0; fade = 1f;
                sp.edit().putLong("sleepAt", 0).apply();
                setPower(false);
                return;
            }
            if (rem < 45000) { fade = rem / 45000f; refreshOut(); }
            h.postDelayed(this, rem < 45000 ? 700 : 1000);
        }
    };

    // ---------- devices ----------
    final BleLink.L linkL = new BleLink.L() {
        @Override public void changed(BleLink l) {
            if (l.state == BleLink.READY) { if (synced.add(l.dev.addr)) syncTo(l); }
            else synced.remove(l.dev.addr);
            Lights.this.changed();
            GlowWidget.updateAll(app);
        }
    };
    void syncTo(BleLink l) {
        if (!power) { to(l, "p", K_OFF, 0, 0, 0); return; }
        to(l, "p", K_ON, 0, 0, 0);
        if (hw >= 0) { to(l, "m", K_MODE, hw, 0, 0); to(l, "b", K_BRIGHT, Math.round(eff() * 100), 0, 0); to(l, "s", K_SPEED, speed, 0, 0); }
        else { int c = live != 0 ? live : Ui.scale(color, eff()); to(l, "c", K_COLOR, Color.red(c), Color.green(c), Color.blue(c)); }
    }
    Dev find(String addr) { for (Dev d : devs) if (d.addr.equals(addr)) return d; return null; }
    Dev addDevice(String name, String addr) {
        Dev d = find(addr);
        if (d == null) { d = new Dev(name == null ? "LED Light" : name, addr); d.proto = defProto; devs.add(d); }
        connect(d);
        return d;
    }
    void removeDevice(Dev d) {
        BleLink l = links.remove(d.addr);
        if (l != null) l.disconnect();
        synced.remove(d.addr);
        devs.remove(d);
        save();
        changed();
        GlowWidget.updateAll(app);
    }
    BleLink link(Dev d) {
        BleLink l = links.get(d.addr);
        if (l == null) { l = new BleLink(app, d); l.listener = linkL; links.put(d.addr, l); }
        return l;
    }
    void connect(Dev d) { d.sel = true; save(); link(d).connect(); }
    void disconnect(Dev d) { d.sel = false; save(); BleLink l = links.get(d.addr); if (l != null) l.disconnect(); }
    void connectSelected() { for (Dev d : new ArrayList<Dev>(devs)) if (d.sel) link(d).connect(); }
    void useLights(java.util.Collection<String> addrs) {
        for (Dev d : new ArrayList<Dev>(devs)) {
            if (addrs.contains(d.addr)) { d.sel = true; link(d).connect(); }
            else { d.sel = false; BleLink l = links.get(d.addr); if (l != null) l.disconnect(); }
        }
        save();
        changed();
    }
    void useDemo() { useLights(new HashSet<String>()); }
    int state(Dev d) { BleLink l = links.get(d.addr); return l == null ? BleLink.OFF : l.state; }

    /** Flash R, G, B so the user can verify colour order and protocol. */
    void test(final Dev d) {
        final BleLink l = links.get(d.addr);
        if (l == null || l.state != BleLink.READY) return;
        final int[] cols = {0xFF0000, 0x00FF00, 0x0000FF};
        to(l, "p", K_ON, 0, 0, 0);
        for (int i = 0; i < 3; i++) {
            final int c = cols[i];
            h.postDelayed(new Runnable() { @Override public void run() { to(l, "c", K_COLOR, Color.red(c), Color.green(c), Color.blue(c)); } }, 200 + i * 800L);
        }
        h.postDelayed(new Runnable() { @Override public void run() { syncTo(l); } }, 200 + 3 * 800L);
    }

    // ---------- scanning ----------
    interface ScanCb { void found(String name, String addr, int rssi); void done(); }
    BluetoothLeScanner scanner;
    ScanCallback scb;
    ScanCb curCb;
    final Runnable stopScan = new Runnable() { @Override public void run() { stopScanNow(true); } };

    void scan(ScanCb cb) {
        stopScanNow(false);
        try {
            BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
            if (ad == null || !ad.isEnabled()) { cb.done(); return; }
            scanner = ad.getBluetoothLeScanner();
            if (scanner == null) { cb.done(); return; }
            curCb = cb;
            scb = new ScanCallback() {
                @Override public void onScanResult(int type, ScanResult r) {
                    BluetoothDevice d = r.getDevice();
                    String n = null;
                    try { if (r.getScanRecord() != null) n = r.getScanRecord().getDeviceName(); } catch (Exception e) { }
                    if (n == null) { try { n = d.getName(); } catch (Exception e) { } }
                    if (curCb != null) curCb.found(n, d.getAddress(), r.getRssi());
                }
            };
            scanner.startScan(scb);
            h.postDelayed(stopScan, 12000);
        } catch (Exception e) {
            curCb = null;
            cb.done();
        }
    }
    void stopScanNow(boolean notify) {
        h.removeCallbacks(stopScan);
        try { if (scanner != null && scb != null) scanner.stopScan(scb); } catch (Exception e) { }
        scanner = null; scb = null;
        ScanCb c = curCb;
        curCb = null;
        if (notify && c != null) c.done();
    }
    static boolean looksLikeLed(String n) {
        if (n == null) return false;
        String s = n.toLowerCase();
        String[] k = {"elk", "bled", "led", "melk", "trion", "lotus", "lantern", "strip", "neon", "happy", "dream", "magic", "rgb", "light", "sp10", "sp11", "sp6", "qhm", "ble-", "mohuan", "goveee", "ledble"};
        for (String x : k) if (s.contains(x)) return true;
        return false;
    }

    // ---------- background (alarm / widget) execution ----------
    void headless(Context c, boolean on, int col, float br, Runnable done) { headless(c, on, col, br, null, done); }

    /** only: null = lights used by schedules, "*" = all saved lights, otherwise one light's address. */
    void headless(final Context c, final boolean on, final int col, final float br, String only, final Runnable done) {
        final List<BleLink> temps = new ArrayList<BleLink>();
        final List<BleLink> restore = new ArrayList<BleLink>();
        final int[] pending = {0};
        final boolean[] fin = {false};
        final boolean[] sent = {false};
        final List<Dev> targets = new ArrayList<Dev>();
        for (Dev d : devs) {
            if (only == null ? d.auto : ("*".equals(only) || d.addr.equals(only))) targets.add(d);
        }
        final Runnable finish = new Runnable() {
            @Override public void run() {
                if (fin[0]) return;
                fin[0] = true;
                for (BleLink t : temps) t.disconnect();
                for (BleLink r : restore) r.connect();
                lastOk = targets.isEmpty() || sent[0];
                if (lastOk) {
                    power = on;
                    if (on) { color = col; bright = br; hw = -1; soft = null; live = Ui.scale(col, br); } else { stopEffectsKeepSelection(); live = 0; }
                    save();
                }
                changed();
                GlowWidget.updateAll(app);
                done.run();
            }
        };
        if (targets.isEmpty()) { finish.run(); return; }
        final Runnable dec = new Runnable() { @Override public void run() { if (--pending[0] <= 0) finish.run(); } };
        h.postDelayed(finish, 9500);
        for (Dev d : targets) {
            BleLink ex = links.get(d.addr);
            if (ex != null && ex.state == BleLink.READY) { writeState(ex, on, col, br); sent[0] = true; continue; }
            if (ex != null && ex.want) { restore.add(ex); ex.disconnect(); }   // free the radio for a clean attempt
            final BleLink tl = new BleLink(c, d);
            tl.connectMs = 4000;
            temps.add(tl);
            pending[0]++;
            tl.listener = new BleLink.L() {
                boolean once;
                int tries;
                @Override public void changed(final BleLink x) {
                    if (once || fin[0]) return;
                    if (x.state == BleLink.READY) {
                        once = true;
                        sent[0] = true;
                        writeState(x, on, col, br);
                        h.postDelayed(dec, 1200);
                    } else if (x.state == BleLink.OFF) {
                        if (tries < 1) {
                            tries++;
                            h.postDelayed(new Runnable() { @Override public void run() { if (!once && !fin[0]) x.connect(); } }, 500);
                        } else { once = true; h.post(dec); }
                    }
                }
            };
            tl.connect();
        }
        if (pending[0] == 0) h.postDelayed(finish, 1200);
    }
    void writeState(final BleLink l, boolean on, int col, float br) {
        if (!on) {
            l.clear();
            to(l, "p", K_OFF, 0, 0, 0);
            h.postDelayed(new Runnable() { @Override public void run() { to(l, "p", K_OFF, 0, 0, 0); } }, 450);
            return;
        }
        int c = Ui.scale(col, br);
        to(l, "p", K_ON, 0, 0, 0);
        to(l, "c", K_COLOR, Color.red(c), Color.green(c), Color.blue(c));
    }
}
