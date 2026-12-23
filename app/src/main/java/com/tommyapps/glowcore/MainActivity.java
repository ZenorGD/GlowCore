package com.tommyapps.glowcore;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    static final String FEEDBACK_URL = "https://docs.google.com/forms/d/e/1FAIpQLSek2T4D1NSp7q77EzwV6RAs8bDVqryGvDw9LV4-wlYMYL09pQ/viewform?usp=publish-editor";
    static final String GITHUB_URL = "https://github.com/ZenorGD/GlowCore";
    static final String ACT_FEEDBACK = "com.tommyapps.glowcore.FEEDBACK", ACT_PAIR = "com.tommyapps.glowcore.PAIR";

    Lights L;
    FrameLayout root, overlayHost, main, toastHost;
    AmbientView amb;
    LinearLayout header;
    FrameLayout host;
    NavBar nav;
    TextView status;
    SetupFlow setup;
    int top, bot, cur = -1;
    Page[] pages;
    View[] pv;
    Runnable permCb, alarmCb;
    boolean awaitingAlarm;
    View banner;
    final ArrayList<View> overlays = new ArrayList<View>();
    final ArrayList<Page> opages = new ArrayList<Page>();

    final Runnable obs = new Runnable() {
        @Override public void run() {
            amb.setTarget(L.display());
            if (pages != null && cur >= 0) pages[cur].refresh();
            if (!opages.isEmpty() && opages.get(opages.size() - 1) != null) opages.get(opages.size() - 1).refresh();
            updateStatus();
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (ACT_FEEDBACK.equals(getIntent().getAction())) { openUrl(FEEDBACK_URL); finish(); return; }
        Ui.init(this);
        L = Lights.get(this);
        Hap.init(this);
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(0);
        w.setNavigationBarColor(0);
        if (Build.VERSION.SDK_INT >= 29) { w.setNavigationBarContrastEnforced(false); w.setStatusBarContrastEnforced(false); }
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);

        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);
        amb = new AmbientView(this);
        amb.immersive = L.bgMode == 0;
        amb.setTarget(L.display());
        root.addView(amb, new FrameLayout.LayoutParams(-1, -1));
        main = new FrameLayout(this);
        root.addView(main, new FrameLayout.LayoutParams(-1, -1));
        overlayHost = new FrameLayout(this);
        root.addView(overlayHost, new FrameLayout.LayoutParams(-1, -1));
        toastHost = new FrameLayout(this);
        root.addView(toastHost, new FrameLayout.LayoutParams(-1, -1));
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                top = in.getSystemWindowInsetTop();
                bot = in.getSystemWindowInsetBottom();
                applyInsets();
                return in;
            }
        });
        setContentView(root);
        root.requestApplyInsets();
        L.addObs(obs);
        L.errUi = new Lights.ErrUi() { @Override public void show(String m, boolean retry) { showError(m, retry); } };
        L.onConnectFail = new Runnable() { @Override public void run() { kickToChooser(); } };

        if (!L.sp.getBoolean("setup", false)) showSetup();
        else { showMain(); afterMain(ACT_PAIR.equals(getIntent().getAction())); maybeShowChangelog(); }
        Sched.scheduleAll(this);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        if (ACT_FEEDBACK.equals(i.getAction())) openUrl(FEEDBACK_URL);
        else if (ACT_PAIR.equals(i.getAction()) && setup == null && pages != null) openDevices(true);
    }

    @Override protected void onResume() {
        super.onResume();
        if (L == null) return;
        if (setup != null) setup.refreshPerms();
        if (awaitingAlarm) {
            awaitingAlarm = false;
            Runnable c = alarmCb;
            alarmCb = null;
            if (!hasAlarm()) toast("Without alarm access, timers may run a few minutes late");
            if (c != null) c.run();
        }
        applyShake();
        if (pages != null && cur >= 0) pages[cur].refresh();
    }

    @Override protected void onPause() {
        super.onPause();
        if (sm != null) { sm.unregisterListener(shakeL); }
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (L == null) return;
        L.removeObs(obs);
        L.errUi = null;
        L.onConnectFail = null;
        L.stopScanNow(false);
    }

    void applyInsets() {
        if (header != null) header.setPadding(Ui.dp(22), top + Ui.dp(10), Ui.dp(16), Ui.dp(8));
        if (nav != null) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) nav.getLayoutParams();
            lp.bottomMargin = bot + Ui.dp(12);
            nav.setLayoutParams(lp);
        }
        if (setup != null) setup.applyInsets();
        for (int i = 0; i < overlays.size(); i++) {
            View v = overlays.get(i);
            if ("page".equals(v.getTag())) v.setPadding(0, top, 0, 0);
        }
    }

    // ---------------- setup / main ----------------
    void showSetup() {
        main.removeAllViews();
        header = null; nav = null; pages = null; cur = -1;
        setup = new SetupFlow(this, new Runnable() {
            @Override public void run() {
                setup = null;
                L.sp.edit().putInt("lastVer", versionCode()).apply();
                showMain();
                afterMain(false);
            }
        });
        main.addView(setup.view(), new FrameLayout.LayoutParams(-1, -1));
        applyInsets();
    }
    void replaySetup() {
        L.sp.edit().putBoolean("setup", false).apply();
        while (!overlays.isEmpty()) popOverlay();
        showSetup();
    }

    /** After the main UI is ready: ask which light to control (or jump straight to pairing). */
    void afterMain(boolean pair) {
        if (pair) openDevices(true);
        else if (L.askOnLaunch) showChooser();
        else if (hasBt()) L.connectSelected();
    }
    /** After an update: show what's new once (unless the user ticked Don't show again). */
    void maybeShowChangelog() {
        int cur = versionCode();
        if (L.sp.getInt("lastVer", 0) == cur) return;
        L.sp.edit().putInt("lastVer", cur).apply();
        if (L.sp.getBoolean("hideLog", false)) return;
        root.postDelayed(new Runnable() { @Override public void run() { showChangelog(); } }, 900);
    }

    void showChangelog() {
        Changelog.Entry e = Changelog.ENTRIES[0];
        GlassLayout s = new GlassLayout(this, 34);
        s.setPadding(Ui.dp(22), Ui.dp(22), Ui.dp(22), Ui.dp(20));
        s.addView(Ui.text(this, "🎉", 34, Ui.TEXT, false), Ui.lp(-2, -2, 0, 0, 0, 6));
        s.addView(Ui.text(this, "What's new in " + e.name, 22, Ui.TEXT, true), Ui.lp(-2, -2, 0, 0, 0, 2));
        s.addView(Ui.text(this, e.title, 14, Ui.SUB, false), Ui.lp(-2, -2, 0, 0, 0, 16));
        s.addView(Changelog.items(this, e), Ui.wm(0, 4));
        s.addView(Changelog.checkRow(this), Ui.wm(4, 16));
        LinearLayout r = Ui.row(this);
        GlassButton full = new GlassButton(this, "Full changelog");
        full.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { popOverlay(); openPage("What's new", new ChangelogPage(MainActivity.this)); }
        });
        r.addView(full, Ui.lp(-2, -2, 0, 0, 8, 0));
        r.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        GlassButton ok = new GlassButton(this, "Got it");
        ok.active(true, Ui.ACCENT);
        ok.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { popOverlay(); } });
        r.addView(ok, Ui.lp(-2, -2));
        s.addView(r, Ui.wm(0, 0));
        pushSheet(s);
    }

    void showChooser() { openPage("Choose a light", new ChooserPage(this)); }

    void showMain() {
        main.removeAllViews();
        LinearLayout col = Ui.col(this);
        header = Ui.row(this);
        LinearLayout tx = Ui.col(this);
        TextView title = Ui.text(this, "GlowCore", 28, Ui.TEXT, true);
        title.getPaint().setShader(new LinearGradient(0, 0, Ui.dp(150), 0, new int[]{0xFFFF5E8A, 0xFFFFC24C, 0xFF4CE0B0, 0xFF6C8CFF}, null, Shader.TileMode.CLAMP));
        tx.addView(title, Ui.lp(-2, -2));
        status = Ui.text(this, "", 12.5f, Ui.SUB, false);
        tx.addView(status, Ui.lp(-2, -2, 0, 3, 0, 0));
        header.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        GlassButton dev = new GlassButton(this, "🔗");
        dev.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(14), Ui.dp(10));
        dev.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openDevices(false); } });
        header.addView(dev, Ui.lp(-2, -2, 0, 0, 8, 0));
        GlassButton set = new GlassButton(this, "⚙️");
        set.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(14), Ui.dp(10));
        set.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openPage("Settings", new SettingsPage(MainActivity.this)); } });
        header.addView(set, Ui.lp(-2, -2));
        col.addView(header, Ui.lp(-1, -2));
        host = new FrameLayout(this);
        col.addView(host, new LinearLayout.LayoutParams(-1, 0, 1f));
        main.addView(col, new FrameLayout.LayoutParams(-1, -1));

        pages = new Page[]{new HomePage(this), new ColorPage(this), new EffectsPage(this), new MusicPage(this), new TimersPage(this)};
        pv = new View[pages.length];
        nav = new NavBar(this, new String[]{"💡", "🎨", "✨", "🎵", "⏰"}, new String[]{"Lights", "Colour", "Effects", "Music", "Timers"});
        nav.cb = new NavBar.Cb() { @Override public void on(int i) { show(i); } };
        FrameLayout.LayoutParams nl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        nl.setMargins(Ui.dp(16), 0, Ui.dp(16), Ui.dp(12));
        main.addView(nav, nl);
        cur = -1;
        show(0);
        applyInsets();
        updateStatus();
        L.changed();
    }

    void show(int i) {
        if (i == cur) return;
        if (cur >= 0) pages[cur].onHide();
        cur = i;
        nav.select(i);
        if (pv[i] == null) pv[i] = pages[i].build();
        host.removeAllViews();
        host.addView(pv[i], new FrameLayout.LayoutParams(-1, -1));
        pv[i].setAlpha(0f);
        pv[i].setTranslationY(Ui.dp(14));
        pv[i].animate().alpha(1f).translationY(0).setDuration(220).start();
        pages[i].onShow();
    }

    void updateStatus() {
        if (status == null) return;
        int n = L.readyCount();
        boolean connecting = false;
        for (Dev d : L.devs) if (L.state(d) == BleLink.CONNECTING) connecting = true;
        if (n > 0) status.setText("● " + n + (n == 1 ? " light connected" : " lights connected"));
        else if (connecting) status.setText("Connecting…");
        else status.setText("Demo mode · no light connected");
        status.setTextColor(n > 0 ? 0xFF4CE08A : Ui.SUB);
    }

    int accent() {
        int c = L.display();
        if (c == 0) return Ui.ACCENT;
        float[] h = Ui.toHsv(c);
        if (h[2] < .04f) return Ui.ACCENT;
        return Ui.hsv(h[0], Math.max(h[1], .3f), 1f);
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
    void buzz() { Hap.click(); }
    String versionName() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception e) { return "1.0"; }
    }
    int versionCode() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode; } catch (Exception e) { return 1; }
    }
    void openUrl(String u) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); } catch (Exception e) { toast("Couldn't open the link"); }
    }

    // ---------------- error banner ----------------
    void showError(String msg, final boolean retry) {
        Hap.error();
        if (banner != null) { toastHost.removeView(banner); banner = null; }
        String title = (msg.startsWith("Can't reach") || msg.startsWith("Still connecting") || msg.startsWith("Couldn't connect")) ? "Connection problem"
                : msg.contains("not supported") ? "Unsupported device" : "Something went wrong";
        LinearLayout b = Ui.col(this);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFFEF4444, 0xFFB91C1C});
        bg.setCornerRadius(Ui.dp(24));
        bg.setStroke(Ui.dp(2), 0xCCFFFFFF);
        b.setBackground(bg);
        b.setElevation(Ui.dp(16));
        b.setClipChildren(false);
        b.setClipToPadding(false);
        b.setPadding(Ui.dp(20), Ui.dp(16), Ui.dp(16), Ui.dp(22));
        final View me = b;
        LinearLayout head = Ui.row(this);
        head.addView(Ui.text(this, "⚠️", 22, 0xFFFFFFFF, false), Ui.lp(-2, -2, 0, 0, 10, 0));
        head.addView(Ui.text(this, title, 18, 0xFFFFFFFF, true), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView x = Ui.text(this, "✕", 18, 0xFFFFFFFF, true);
        x.setPadding(Ui.dp(14), Ui.dp(4), Ui.dp(4), Ui.dp(4));
        x.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dismiss(me); } });
        head.addView(x, Ui.lp(-2, -2));
        b.addView(head, Ui.wm(0, 8));
        TextView t = Ui.text(this, msg, 16, 0xFFFFFFFF, false);
        t.setSingleLine(false);
        t.setMaxLines(30);
        t.setEllipsize(null);
        t.setPadding(0, 0, 0, Ui.dp(6));
        b.addView(t, Ui.wm(0, 0));
        if (retry) {
            TextView r = Ui.text(this, "Retry", 16, 0xFFB91C1C, true);
            r.setGravity(Gravity.CENTER);
            GradientDrawable rb = new GradientDrawable();
            rb.setCornerRadius(Ui.dp(30));
            rb.setColor(0xFFFFFFFF);
            r.setBackground(rb);
            r.setPadding(Ui.dp(20), Ui.dp(12), Ui.dp(20), Ui.dp(12));
            r.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { Hap.heavy(); dismiss(me); doRetry(); }
            });
            b.addView(r, Ui.lp(-1, -2, 0, 14, 0, 0));
        }
        toastHost.setClipChildren(false);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
        lp.setMargins(Ui.dp(12), top + Ui.dp(10), Ui.dp(12), 0);
        toastHost.addView(b, lp);
        banner = b;
        b.setTranslationY(-Ui.dp(200));
        b.setAlpha(0f);
        b.animate().translationY(0).alpha(1f).setDuration(260).start();
        b.post(new Runnable() { @Override public void run() { me.requestLayout(); } });
        b.postDelayed(new Runnable() { @Override public void run() { dismiss(me); } }, retry ? 14000 : 9000);
    }
    void dismiss(final View v) {
        if (v.getParent() == null) return;
        v.animate().translationY(-Ui.dp(220)).alpha(0f).setDuration(220).withEndAction(new Runnable() {
            @Override public void run() { toastHost.removeView(v); if (banner == v) banner = null; }
        }).start();
    }

    boolean chooserOpen() {
        return !opages.isEmpty() && opages.get(opages.size() - 1) instanceof ChooserPage;
    }
    void doRetry() {
        if (chooserOpen()) popOverlay();
        ensureBt(new Runnable() { @Override public void run() { toast("Retrying…"); L.retry(); } });
    }
    /** A light couldn't connect: send the user back to the chooser. */
    void kickToChooser() {
        if (setup != null || pages == null || chooserOpen()) return;
        while (!overlays.isEmpty()) popOverlay();
        showChooser();
    }

    void applyScene(Effects.Scene s) {
        L.bright = s.bright;
        if (s.soft != null) { L.color = s.color; L.setSoft(s.soft); } else L.setColor(s.color);
        if (pages != null && pages[2] instanceof EffectsPage) ((EffectsPage) pages[2]).sceneName = s.name;
        buzz();
        L.changed();
    }

    // ---------------- shake to toggle ----------------
    SensorManager sm;
    long lastJolt, lastShake;
    final SensorEventListener shakeL = new SensorEventListener() {
        @Override public void onSensorChanged(SensorEvent e) {
            float g = (float) Math.sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2]) / 9.81f;
            long now = SystemClock.elapsedRealtime();
            if (g > 2.5f && now - lastShake > 1500) {
                if (now - lastJolt > 140 && now - lastJolt < 900) {
                    lastShake = now; lastJolt = 0;
                    Hap.heavy();
                    L.toggleFromApp();
                    toast(L.power ? "Lights on" : "Lights off");
                } else if (now - lastJolt > 140) lastJolt = now;
            }
        }
        @Override public void onAccuracyChanged(Sensor s, int a) { }
    };
    void applyShake() {
        if (sm == null) sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        sm.unregisterListener(shakeL);
        if (L.shake && setup == null) {
            Sensor s = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (s != null) sm.registerListener(shakeL, s, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    // ---------------- permissions ----------------
    boolean has(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }
    String[] btPerms() {
        if (Build.VERSION.SDK_INT >= 31) return new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT};
        return new String[]{Manifest.permission.ACCESS_FINE_LOCATION};
    }
    boolean hasBt() { for (String p : btPerms()) if (!has(p)) return false; return true; }
    boolean hasAlarm() {
        if (Build.VERSION.SDK_INT < 31) return true;
        return ((AlarmManager) getSystemService(ALARM_SERVICE)).canScheduleExactAlarms();
    }
    void requestAlarm() {
        try {
            if (Build.VERSION.SDK_INT >= 31) startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName())));
        } catch (Exception e) { toast("Couldn't open alarm settings"); }
    }
    boolean hasBg() {
        try { return ((PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName()); } catch (Exception e) { return false; }
    }
    void requestBg() {
        try { startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))); }
        catch (Exception e) {
            try { startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); } catch (Exception e2) { toast("Couldn't open battery settings"); }
        }
    }
    void ensureAlarms(final Runnable ok) {
        if (hasAlarm()) { ok.run(); return; }
        askSheet("⏰", "Allow alarms & reminders", "GlowCore needs this to switch your lights on and off at the exact time you choose, even when the app is closed.",
                "Allow", new Runnable() { @Override public void run() { alarmCb = ok; awaitingAlarm = true; requestAlarm(); } },
                "Not now", new Runnable() { @Override public void run() { toast("Without alarm access, timers may run a few minutes late"); ok.run(); } });
    }
    void ask(String[] perms, Runnable cb) {
        List<String> miss = new ArrayList<String>();
        for (String p : perms) if (!has(p)) miss.add(p);
        if (miss.isEmpty()) { cb.run(); return; }
        permCb = cb;
        requestPermissions(miss.toArray(new String[0]), 77);
    }
    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        Runnable c = permCb;
        permCb = null;
        String blocked = null;
        for (int i = 0; i < perms.length && i < res.length; i++) {
            if (res[i] != PackageManager.PERMISSION_GRANTED) {
                if (!shouldShowRequestPermissionRationale(perms[i])) blocked = permName(perms[i]);
                else toast(permName(perms[i]) + " permission was denied");
            }
        }
        if (blocked != null) {
            Hap.error();
            askSheet("🔒", blocked + " is blocked",
                    "Android won't show the permission prompt again. Open GlowCore's settings, tap Permissions, then " + blocked + ", and choose Allow.",
                    "Open settings", new Runnable() { @Override public void run() { openAppInfo(); } },
                    "Not now", null);
        }
        if (c != null) c.run();
    }
    String permName(String p) {
        if (p.contains("RECORD_AUDIO")) return "Microphone";
        if (p.contains("BLUETOOTH") || p.contains("LOCATION")) return "Bluetooth";
        return "Permission";
    }
    void openAppInfo() {
        try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); }
        catch (Exception e) { toast("Couldn't open app info"); }
    }
    void ensureBt(final Runnable ok) {
        ask(btPerms(), new Runnable() {
            @Override public void run() {
                if (!hasBt()) { toast("Bluetooth permission is needed to find lights"); Hap.error(); return; }
                BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
                if (ad == null) { toast("This device has no Bluetooth"); return; }
                if (!ad.isEnabled()) {
                    try { startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), 78); } catch (Exception e) { toast("Please turn Bluetooth on"); }
                    return;
                }
                ok.run();
            }
        });
    }
    void connectWithPerms(final Dev d) {
        ensureBt(new Runnable() { @Override public void run() { L.connect(d); } });
    }
    void useLights(final Set<String> addrs) {
        if (addrs.isEmpty()) { L.useDemo(); return; }
        ensureBt(new Runnable() { @Override public void run() { L.useLights(addrs); } });
    }

    // ---------------- overlays ----------------
    void openDevices(boolean scan) {
        DevicesPage p = new DevicesPage(this);
        p.autoScan = scan;
        openPage("Lights", p);
    }

    void openPage(String title, Page p) {
        LinearLayout col = Ui.col(this);
        LinearLayout bar = Ui.row(this);
        bar.setPadding(Ui.dp(16), Ui.dp(10), Ui.dp(16), Ui.dp(8));
        GlassButton back = new GlassButton(this, "‹");
        back.setTextSize(24);
        back.setPadding(Ui.dp(18), Ui.dp(6), Ui.dp(18), Ui.dp(8));
        back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { popOverlay(); } });
        bar.addView(back, Ui.lp(-2, -2, 0, 0, 14, 0));
        bar.addView(Ui.text(this, title, 24, Ui.TEXT, true), Ui.lp(-2, -2));
        col.addView(bar, Ui.lp(-1, -2));
        col.addView(p.build(), new LinearLayout.LayoutParams(-1, 0, 1f));
        FrameLayout wrap = new FrameLayout(this);
        wrap.setBackgroundColor(0xEE05060B);
        wrap.setClickable(true);
        wrap.setTag("page");
        wrap.setPadding(0, top, 0, 0);
        wrap.addView(col, new FrameLayout.LayoutParams(-1, -1));
        addOverlay(wrap, p);
        p.onShow();
        p.refresh();
    }

    void pushSheet(View sheet) { pushSheet(sheet, Gravity.BOTTOM); }

    void pushSheet(View sheet, int gravity) {
        FrameLayout scrim = new FrameLayout(this);
        scrim.setBackgroundColor(0xD8000000);
        scrim.setClickable(true);
        scrim.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { popOverlay(); } });
        sheet.setClickable(true);
        if (sheet instanceof GlassLayout) sheet.setBackground(panel());
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(sheet, new FrameLayout.LayoutParams(-1, -2));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, gravity);
        lp.setMargins(Ui.dp(10), (gravity == Gravity.TOP ? Ui.dp(90) : Ui.dp(40)) + top, Ui.dp(10), bot + Ui.dp(10));
        scrim.addView(sv, lp);
        addOverlay(scrim, null);
    }

    /** Solid, high-contrast panel for popups so they stand out from the page behind. */
    GradientDrawable panel() {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF2A3166, 0xFF121528});
        g.setCornerRadius(Ui.dp(34));
        g.setStroke(Ui.dp(2), 0x99FFFFFF);
        return g;
    }

    void askSheet(String emoji, String title, String msg, String yes, final Runnable onYes, String no, final Runnable onNo) {
        GlassLayout s = new GlassLayout(this, 34);
        s.setPadding(Ui.dp(22), Ui.dp(22), Ui.dp(22), Ui.dp(22));
        s.addView(Ui.text(this, emoji, 34, Ui.TEXT, false), Ui.lp(-2, -2, 0, 0, 0, 8));
        s.addView(Ui.text(this, title, 21, Ui.TEXT, true), Ui.lp(-2, -2, 0, 0, 0, 8));
        TextView m = Ui.text(this, msg, 15, 0xFFD5D9EE, false);
        m.setPadding(0, 0, 0, Ui.dp(2));
        s.addView(m, Ui.lp(-1, -2, 0, 0, 0, 18));
        LinearLayout r = Ui.row(this);
        r.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        GlassButton n = new GlassButton(this, no);
        n.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { popOverlay(); if (onNo != null) onNo.run(); } });
        r.addView(n, Ui.lp(-2, -2, 0, 0, 8, 0));
        GlassButton y = new GlassButton(this, yes);
        y.active(true, Ui.ACCENT);
        y.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { popOverlay(); onYes.run(); } });
        r.addView(y, Ui.lp(-2, -2));
        s.addView(r, Ui.wm(0, 0));
        pushSheet(s);
    }

    void renameSheet(final Dev d, final Runnable after) {
        GlassLayout s = new GlassLayout(this, 34);
        s.setPadding(Ui.dp(22), Ui.dp(22), Ui.dp(22), Ui.dp(22));
        s.addView(Ui.text(this, "Rename light", 21, Ui.TEXT, true), Ui.lp(-2, -2, 0, 0, 0, 4));
        s.addView(Ui.text(this, d.addr, 12, Ui.SUB, false), Ui.lp(-2, -2, 0, 0, 0, 14));
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setText(d.name);
        et.setSelectAllOnFocus(true);
        et.setTextColor(Ui.TEXT);
        et.setHintTextColor(Ui.SUB);
        et.setHint("Name");
        et.setTextSize(17);
        et.setSingleLine(true);
        et.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        et.setBackground(new GlassDrawable(Ui.dp(22)));
        et.setPadding(Ui.dp(16), Ui.dp(13), Ui.dp(16), Ui.dp(13));
        s.addView(et, Ui.lp(-1, -2, 0, 0, 0, 16));
        LinearLayout r = Ui.row(this);
        r.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        GlassButton n = new GlassButton(this, "Cancel");
        n.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { popOverlay(); } });
        r.addView(n, Ui.lp(-2, -2, 0, 0, 8, 0));
        GlassButton y = new GlassButton(this, "Save");
        y.active(true, Ui.ACCENT);
        y.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String nm = et.getText().toString().trim();
                if (nm.length() == 0) { toast("Please enter a name"); Hap.error(); return; }
                d.name = nm;
                L.save();
                L.changed();
                GlowWidget.updateAll(MainActivity.this);
                popOverlay();
                if (after != null) after.run();
                toast("Renamed to " + nm);
            }
        });
        r.addView(y, Ui.lp(-2, -2));
        s.addView(r, Ui.wm(0, 0));
        pushSheet(s, Gravity.TOP);
        et.requestFocus();
        et.postDelayed(new Runnable() {
            @Override public void run() {
                try { ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(et, 0); } catch (Exception e) { }
            }
        }, 350);
    }

    void addOverlay(View v, Page p) {
        overlayHost.addView(v, new FrameLayout.LayoutParams(-1, -1));
        overlays.add(v);
        opages.add(p);
        v.setAlpha(0f);
        v.animate().alpha(1f).setDuration(200).start();
    }

    void popOverlay() {
        if (overlays.isEmpty()) return;
        final View v = overlays.remove(overlays.size() - 1);
        Page p = opages.remove(opages.size() - 1);
        if (p != null) p.onHide();
        v.animate().alpha(0f).setDuration(160).withEndAction(new Runnable() {
            @Override public void run() { overlayHost.removeView(v); }
        }).start();
        try { ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(), 0); } catch (Exception e) { }
        if (pages != null && cur >= 0) pages[cur].refresh();
    }

    @Override public void onBackPressed() {
        if (!overlays.isEmpty()) popOverlay();
        else if (setup != null && setup.step > 0) setup.go(setup.step - 1);
        else super.onBackPressed();
    }

    // ---------------- about ----------------
    void openAbout() {
        FrameLayout wrap = new FrameLayout(this);
        wrap.setBackgroundColor(0xFF05060B);
        wrap.setClickable(true);
        Bitmap logo = BitmapFactory.decodeResource(getResources(), R.drawable.about_logo);
        ImageView bg = new ImageView(this);
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bg.setImageBitmap(logo);
        bg.setAlpha(0.45f);
        wrap.addView(bg, new FrameLayout.LayoutParams(-1, -1));
        View shade = new View(this);
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x55000000, 0xAA05060B, 0xFF05060B});
        shade.setBackground(gd);
        wrap.addView(shade, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout col = Ui.col(this);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(Ui.dp(22), top + Ui.dp(84), Ui.dp(22), bot + Ui.dp(32));
        ImageView icon = new ImageView(this);
        icon.setImageBitmap(logo);
        icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
        icon.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), Ui.dp(32)); }
        });
        icon.setClipToOutline(true);
        col.addView(icon, Ui.lp(Ui.dp(128), Ui.dp(128)));
        TextView name = Ui.text(this, "GlowCore", 32, Ui.TEXT, true);
        name.getPaint().setShader(new LinearGradient(0, 0, Ui.dp(170), 0, new int[]{0xFFFF5E8A, 0xFFFFC24C, 0xFF4CE0B0, 0xFF6C8CFF}, null, Shader.TileMode.CLAMP));
        col.addView(name, Ui.lp(-2, -2, 0, 18, 0, 0));
        col.addView(Ui.text(this, "Version " + versionName(), 15, Ui.SUB, false), Ui.lp(-2, -2, 0, 6, 0, 22));

        GlassLayout card = new GlassLayout(this, 28);
        card.setPadding(Ui.dp(6), Ui.dp(6), Ui.dp(6), Ui.dp(6));
        card.addView(aboutRow("Developer", "Tommy Apps", null));
        card.addView(aboutRow("Package", "com.tommyapps.glowcore", null));
        card.addView(aboutRow("Version", versionName() + " (" + versionCode() + ")", null));
        card.addView(aboutRow("App info", "Open Android settings  ›", new Runnable() { @Override public void run() { openAppInfo(); } }));
        card.addView(aboutRow("Send feedback", "Tell us what to improve  ›", new Runnable() { @Override public void run() { openUrl(FEEDBACK_URL); } }));
        col.addView(card, Ui.lp(-1, -2));
        TextView f = Ui.text(this, "Made with 💡 by Tommy Apps", 13, Ui.SUB, false);
        col.addView(f, Ui.lp(-2, -2, 0, 24, 0, 0));
        wrap.addView(Ui.scroll(this, col), new FrameLayout.LayoutParams(-1, -1));

        GlassButton back = new GlassButton(this, "‹");
        back.setTextSize(24);
        back.setPadding(Ui.dp(18), Ui.dp(6), Ui.dp(18), Ui.dp(8));
        back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { popOverlay(); } });
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
        bl.setMargins(Ui.dp(16), top + Ui.dp(12), 0, 0);
        wrap.addView(back, bl);
        addOverlay(wrap, null);
    }

    View aboutRow(String k, String v, final Runnable click) {
        LinearLayout r = Ui.row(this);
        r.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(16), Ui.dp(14));
        r.addView(Ui.text(this, k, 15, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(Ui.text(this, v, 14, click != null ? accent() : Ui.SUB, click != null), Ui.lp(-2, -2));
        if (click != null) {
            r.setClickable(true);
            r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { Hap.click(); click.run(); } });
        }
        return r;
    }

    // ---------------- photo colour picker ----------------
    void eyedropperChooser() {
        GlassLayout s = new GlassLayout(this, 34);
        s.setPadding(Ui.dp(18), Ui.dp(20), Ui.dp(18), Ui.dp(18));
        s.addView(Ui.text(this, "Pick a colour", 21, Ui.TEXT, true), Ui.lp(-2, -2, 4, 0, 0, 14));
        s.addView(optionRow("💧", "Eyedropper", "Pick any colour on your screen", new Runnable() {
            @Override public void run() { popOverlay(); startEyedropper(); }
        }), Ui.wm(0, 10));
        s.addView(optionRow("🖼️", "Choose from image", "Tap a colour in one of your photos", new Runnable() {
            @Override public void run() { popOverlay(); pickPhoto(); }
        }), Ui.wm(0, 12));
        GlassButton cancel = new GlassButton(this, "Cancel");
        cancel.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { popOverlay(); } });
        s.addView(cancel, Ui.lp(-1, -2));
        pushSheet(s);
    }

    View optionRow(String emoji, String title, String desc, final Runnable click) {
        GlassLayout r = new GlassLayout(this, 26);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(Ui.text(this, emoji, 26, Ui.TEXT, false), Ui.lp(-2, -2, 0, 0, 14, 0));
        LinearLayout tx = Ui.col(this);
        tx.addView(Ui.text(this, title, 16, Ui.TEXT, true), Ui.lp(-2, -2));
        tx.addView(Ui.text(this, desc, 12.5f, Ui.SUB, false), Ui.lp(-2, -2, 0, 2, 0, 0));
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { Hap.click(); click.run(); } });
        return r;
    }

    void startEyedropper() {
        try { startActivityForResult(new Intent("android.intent.action.OPEN_EYE_DROPPER"), 80); }
        catch (Exception e) { toast("The system eyedropper isn't available on this device"); Hap.error(); }
    }

    void pickPhoto() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        try { startActivityForResult(i, 79); } catch (Exception e) { toast("No photo picker available"); }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 78) {
            if (res == RESULT_OK) toast("Bluetooth is on — tap Scan again");
        } else if (req == 80 && res == RESULT_OK && data != null) {
            L.setColor(data.getIntExtra("android.intent.extra.COLOR", 0xFFFFFFFF) | 0xFF000000);
        } else if (req == 79 && res == RESULT_OK && data != null && data.getData() != null) {
            showPhoto(data.getData());
        }
    }

    void showPhoto(Uri uri) {
        Bitmap bmp = null;
        try {
            InputStream in = getContentResolver().openInputStream(uri);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(in, null, o);
            in.close();
            int ss = 1;
            while (o.outWidth / ss > 1600 || o.outHeight / ss > 1600) ss *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = ss;
            in = getContentResolver().openInputStream(uri);
            bmp = BitmapFactory.decodeStream(in, null, o);
            in.close();
        } catch (Exception e) { }
        if (bmp == null) { toast("Couldn't open that picture"); return; }
        final Bitmap b = bmp;
        final int[] picked = {0xFFFFFFFF};
        LinearLayout col = Ui.col(this);
        col.setPadding(0, top, 0, 0);
        final ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setImageBitmap(b);
        col.addView(iv, new LinearLayout.LayoutParams(-1, 0, 1f));
        GlassLayout bar = new GlassLayout(this, 30);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        final Swatch sw = new Swatch(this, 0xFFFFFFFF);
        bar.addView(sw, Ui.lp(-2, -2, 0, 0, 8, 0));
        final TextView hex = Ui.text(this, "Tap the picture", 16, Ui.TEXT, true);
        bar.addView(hex, new LinearLayout.LayoutParams(0, -2, 1f));
        GlassButton use = new GlassButton(this, "Use colour");
        use.active(true, Ui.ACCENT);
        use.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { L.setColor(picked[0]); popOverlay(); }
        });
        GlassButton close = new GlassButton(this, "✕");
        close.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { popOverlay(); } });
        bar.addView(close, Ui.lp(-2, -2, 0, 0, 8, 0));
        bar.addView(use, Ui.lp(-2, -2));
        LinearLayout.LayoutParams bl = Ui.lp(-1, -2, 12, 8, 12, 0);
        bl.bottomMargin = bot + Ui.dp(12);
        col.addView(bar, bl);
        iv.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) return true;
                Matrix inv = new Matrix();
                iv.getImageMatrix().invert(inv);
                float[] pt = {e.getX(), e.getY()};
                inv.mapPoints(pt);
                int x = (int) pt[0], y = (int) pt[1];
                if (x >= 0 && y >= 0 && x < b.getWidth() && y < b.getHeight()) {
                    int c = b.getPixel(x, y) | 0xFF000000;
                    if (c != picked[0]) Hap.tick();
                    picked[0] = c;
                    sw.color = c;
                    sw.invalidate();
                    hex.setText(Ui.hex(c));
                }
                return true;
            }
        });
        FrameLayout wrap = new FrameLayout(this);
        wrap.setBackgroundColor(0xFF05060B);
        wrap.setClickable(true);
        wrap.addView(col, new FrameLayout.LayoutParams(-1, -1));
        addOverlay(wrap, null);
    }
}
