package com.tommyapps.glowcore;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.LinkedHashMap;
import java.util.Map;

/** One BLE connection to an LED controller with a coalescing write queue. */
final class BleLink extends BluetoothGattCallback {
    interface L { void changed(BleLink l); }
    interface Err { void on(BleLink l, int kind); }
    static Err errCb;
    static final int E_WRITE = 1, E_LOST = 2, E_UNSUPPORTED = 3, E_CONNECT = 4;
    boolean unsupported;
    int connectMs = 14000;
    interface Rx { void on(BleLink l, byte[] d); }
    static Rx rxCb;
    static final UUID CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    final List<BluetoothGattCharacteristic> notifyChars = new ArrayList<BluetoothGattCharacteristic>();
    int ni;
    boolean became, pollable;
    volatile boolean reports;
    volatile String lastHex = "";
    static final int OFF = 0, CONNECTING = 1, READY = 2;

    final Context ctx;
    final Dev dev;
    BluetoothGatt gatt;
    BluetoothGattCharacteristic wc;
    volatile int state = OFF;
    L listener;
    boolean want;
    boolean noResp = true;
    final Handler h = new Handler(Looper.getMainLooper());
    final LinkedHashMap<String, byte[]> q = new LinkedHashMap<String, byte[]>();
    boolean draining;
    long hold;
    int fails;

    BleLink(Context c, Dev d) { ctx = c; dev = d; }

    void fire() {
        h.post(new Runnable() { @Override public void run() { if (listener != null) listener.changed(BleLink.this); } });
    }

    void report(final int kind) {
        h.post(new Runnable() { @Override public void run() { if (errCb != null) errCb.on(BleLink.this, kind); } });
    }

    final Runnable connTimeout = new Runnable() {
        @Override public void run() {
            if (state == CONNECTING) {
                closeGatt();
                state = OFF;
                fire();
                want = false;
                report(E_CONNECT);
            }
        }
    };

    final Runnable reconnect = new Runnable() {
        @Override public void run() { if (want && state == OFF) connect(); }
    };

    void connect() {
        want = true;
        if (state != OFF) return;
        state = CONNECTING;
        fire();
        h.removeCallbacks(connTimeout);
        h.postDelayed(connTimeout, connectMs);
        reports = false;
        lastHex = "";
        try {
            BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
            BluetoothDevice d = ad.getRemoteDevice(dev.addr);
            gatt = d.connectGatt(ctx, false, this, BluetoothDevice.TRANSPORT_LE);
        } catch (Exception e) {
            state = OFF;
            fire();
        }
    }

    void disconnect() {
        want = false;
        h.removeCallbacks(reconnect);
        h.removeCallbacks(connTimeout);
        closeGatt();
        state = OFF;
        fire();
    }

    void closeGatt() {
        try { if (gatt != null) { gatt.disconnect(); gatt.close(); } } catch (Exception e) { }
        gatt = null;
        wc = null;
        became = false;
        h.removeCallbacks(poll);
        h.removeCallbacks(readyFallback);
        synchronized (q) { q.clear(); }
    }

    // ----- notifications (state reported by the light itself) -----
    void enableNext(BluetoothGatt g) {
        while (ni < notifyChars.size()) {
            BluetoothGattCharacteristic c = notifyChars.get(ni++);
            try {
                g.setCharacteristicNotification(c, true);
                BluetoothGattDescriptor d = c.getDescriptor(CCCD);
                if (d != null) {
                    boolean notify = (c.getProperties() & BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0;
                    d.setValue(notify ? BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE : BluetoothGattDescriptor.ENABLE_INDICATION_VALUE);
                    if (g.writeDescriptor(d)) return;
                }
            } catch (Exception e) { }
        }
        becomeReady();
    }

    void becomeReady() {
        if (became) return;
        became = true;
        h.removeCallbacks(readyFallback);
        state = READY;
        fire();
        if (pollable) h.postDelayed(poll, 800);
    }

    final Runnable readyFallback = new Runnable() {
        @Override public void run() { if (!became && state == CONNECTING && gatt != null) becomeReady(); }
    };

    /** Some controllers (Magic Home / LEDnet style) only report state when asked. */
    final Runnable poll = new Runnable() {
        @Override public void run() {
            if (state != READY || !pollable) return;
            send("q", b(0xEF, 0x01, 0x77));
            h.postDelayed(this, 3000);
        }
    };
    static byte[] b(int... v) { return Proto.b(v); }

    @Override public void onDescriptorWrite(BluetoothGatt g, BluetoothGattDescriptor d, int status) { enableNext(g); }

    @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c) {
        byte[] v = c.getValue();
        if (v == null || v.length == 0) return;
        final byte[] copy = v.clone();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < copy.length && i < 20; i++) sb.append(String.format("%02X ", copy[i] & 0xFF));
        lastHex = sb.toString().trim();
        reports = true;
        h.post(new Runnable() { @Override public void run() { if (rxCb != null) rxCb.on(BleLink.this, copy); } });
    }

    @Override public void onConnectionStateChange(BluetoothGatt g, int status, int ns) {
        if (ns == BluetoothProfile.STATE_CONNECTED) {
            try { g.discoverServices(); } catch (Exception e) { }
        } else {
            try { g.close(); } catch (Exception e) { }
            if (gatt == g) gatt = null;
            wc = null;
            h.removeCallbacks(connTimeout);
            if (state != OFF) {
                boolean wasConnecting = state == CONNECTING;
                state = OFF;
                fire();
                if (wasConnecting && want) { want = false; report(E_CONNECT); }
                else if (want) { report(E_LOST); h.postDelayed(reconnect, 3000); }
            }
        }
    }

    static final String[] SERVICES = {"0000fff0", "0000ffe0", "0000ffe5", "0000ffd5", "0000ffd0", "0000ffb0"};

    @Override public void onServicesDiscovered(BluetoothGatt g, int status) {
        h.removeCallbacks(connTimeout);
        BluetoothGattCharacteristic best = null;
        int bestScore = -1;
        for (BluetoothGattService s : g.getServices()) {
            String su = s.getUuid().toString().toLowerCase();
            boolean known = false;
            for (String k : SERVICES) if (su.startsWith(k)) known = true;
            if (!known) continue;
            for (BluetoothGattCharacteristic c : s.getCharacteristics()) {
                int pr = c.getProperties();
                boolean w = (pr & BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0 || (pr & BluetoothGattCharacteristic.PROPERTY_WRITE) != 0;
                if (!w) continue;
                String cu = c.getUuid().toString().toLowerCase();
                int score = cu.startsWith("0000fff3") ? 5 : cu.startsWith("0000ffe1") ? 4 : cu.startsWith("0000fff1") ? 3 : cu.startsWith("0000ffd9") ? 3 : 1;
                if (score > bestScore) { best = c; bestScore = score; }
            }
        }
        if (best == null) {
            unsupported = true;
            disconnect();
            report(E_UNSUPPORTED);
            return;
        }
        wc = best;
        noResp = (best.getProperties() & BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0;
        String sv = best.getService().getUuid().toString().toLowerCase();
        pollable = sv.startsWith("0000ffd5") || sv.startsWith("0000ffd0");
        notifyChars.clear();
        ni = 0;
        became = false;
        for (BluetoothGattCharacteristic c : best.getService().getCharacteristics()) {
            int pr = c.getProperties();
            if ((pr & BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0 || (pr & BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0) notifyChars.add(c);
        }
        h.postDelayed(readyFallback, 2500);
        enableNext(g);
    }

    void send(String key, byte[] d) {
        if (state != READY) return;
        synchronized (q) { q.remove(key); q.put(key, d); }
        if (!draining) { draining = true; h.post(pump); }
    }

    void clear() { synchronized (q) { q.clear(); } }

    final Runnable pump = new Runnable() {
        @Override public void run() {
            long now = SystemClock.uptimeMillis();
            if (now < hold) { h.postDelayed(this, hold - now); return; }
            byte[] d = null;
            String k = null;
            synchronized (q) {
                Iterator<Map.Entry<String, byte[]>> it = q.entrySet().iterator();
                if (it.hasNext()) { Map.Entry<String, byte[]> e = it.next(); k = e.getKey(); d = e.getValue(); it.remove(); }
            }
            if (d == null) { draining = false; return; }
            boolean ok = raw(d);
            if (!ok && fails >= 10) { fails = 0; synchronized (q) { q.clear(); } report(E_WRITE); draining = false; return; }
            if (!ok && fails < 10) {
                fails++;
                synchronized (q) {
                    if (!q.containsKey(k)) {
                        LinkedHashMap<String, byte[]> n = new LinkedHashMap<String, byte[]>();
                        n.put(k, d);
                        n.putAll(q);
                        q.clear();
                        q.putAll(n);
                    }
                }
                h.postDelayed(this, 40);
                return;
            }
            fails = 0;
            if (k.startsWith("p")) hold = SystemClock.uptimeMillis() + 220;
            h.postDelayed(this, noResp ? 18 : 45);
        }
    };

    @SuppressWarnings("deprecation")
    boolean raw(byte[] d) {
        try {
            if (state == READY && wc != null && gatt != null) {
                wc.setValue(d);
                wc.setWriteType(noResp ? BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE : BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
                return gatt.writeCharacteristic(wc);
            }
        } catch (Exception e) { }
        return true;
    }
}
