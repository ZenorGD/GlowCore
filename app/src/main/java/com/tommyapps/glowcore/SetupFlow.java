package com.tommyapps.glowcore;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class SetupFlow {
    final MainActivity a;
    final Lights L;
    final Runnable done;
    FrameLayout root, stage;
    LinearLayout controls, dots;
    GlassButton next, back;
    int step = -1;
    View curView;
    EditText nameEt;
    ObjectAnimator wave;
    ScanPanel panel;
    static final String[] NEXT = {"Get started", "Continue", "Continue", "Finish"};
    final GlassButton[] grant = new GlassButton[4];

    SetupFlow(MainActivity act, Runnable d) { a = act; L = act.L; done = d; }

    View view() {
        root = new FrameLayout(a);
        stage = new FrameLayout(a);
        root.addView(stage, new FrameLayout.LayoutParams(-1, -1));

        controls = Ui.row(a);
        controls.setPadding(Ui.dp(20), Ui.dp(10), Ui.dp(20), Ui.dp(22));
        back = new GlassButton(a, "Back");
        back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (step > 0) go(step - 1); } });
        controls.addView(back, Ui.lp(-2, -2));
        dots = Ui.row(a);
        dots.setGravity(Gravity.CENTER);
        controls.addView(dots, new LinearLayout.LayoutParams(0, -2, 1f));
        for (int i = 0; i < 4; i++) dots.addView(new View(a), Ui.lp(Ui.dp(8), Ui.dp(8), 4, 0, 4, 0));
        next = new GlassButton(a, "Get started");
        next.active(true, Ui.ACCENT);
        next.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { onNext(); } });
        controls.addView(next, Ui.lp(-2, -2));
        FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        root.addView(controls, cl);
        go(0);
        return root;
    }

    void applyInsets() {
        if (root == null) return;
        root.setPadding(0, a.top, 0, a.bot);
    }

    void onNext() {
        if (step == 0) go(1);
        else if (step == 1) { saveName(); go(2); }
        else if (step == 2) {
            if (!a.hasBt()) { a.toast("Bluetooth is required to find and control your lights"); Hap.error(); return; }
            go(3);
        } else finish();
    }

    void saveName() {
        if (nameEt != null) {
            L.userName = nameEt.getText().toString().trim();
            L.save();
            try { ((InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(nameEt.getWindowToken(), 0); } catch (Exception e) { }
        }
    }

    void finish() {
        if (wave != null) wave.cancel();
        L.stopScanNow(false);
        L.sp.edit().putBoolean("setup", true).apply();
        done.run();
    }

    void go(int i) {
        final View old = curView;
        boolean fwd = i >= step;
        step = i;
        View v = i == 0 ? p0() : i == 1 ? p1() : i == 2 ? p2() : p3();
        curView = v;
        stage.addView(v, new FrameLayout.LayoutParams(-1, -1));
        v.setAlpha(0f);
        v.setTranslationX(Ui.dp(fwd ? 48 : -48));
        v.animate().alpha(1f).translationX(0).setDuration(260).start();
        if (old != null) {
            old.animate().alpha(0f).translationX(Ui.dp(fwd ? -48 : 48)).setDuration(200).withEndAction(new Runnable() {
                @Override public void run() { stage.removeView(old); }
            }).start();
        }
        next.setText(NEXT[i]);
        back.setVisibility(i == 0 ? View.INVISIBLE : View.VISIBLE);
        for (int k = 0; k < 4; k++) {
            View d = dots.getChildAt(k);
            boolean on = k == i;
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setCornerRadius(Ui.dp(8));
            g.setColor(on ? 0xFFFFFFFF : 0x44FFFFFF);
            d.setBackground(g);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) d.getLayoutParams();
            lp.width = Ui.dp(on ? 22 : 8);
            d.setLayoutParams(lp);
        }
        if (i != 0 && wave != null) { wave.cancel(); wave = null; }
    }

    LinearLayout page() {
        LinearLayout c = Ui.col(a);
        c.setGravity(Gravity.CENTER);
        c.setPadding(Ui.dp(28), Ui.dp(24), Ui.dp(28), Ui.dp(96));
        return c;
    }

    View p0() {
        LinearLayout c = page();
        final TextView hand = Ui.text(a, "👋", 104, Ui.TEXT, false);
        hand.post(new Runnable() {
            @Override public void run() { hand.setPivotX(hand.getWidth() * .72f); hand.setPivotY(hand.getHeight() * .88f); }
        });
        wave = ObjectAnimator.ofFloat(hand, "rotation", 0f, 26f, -8f, 22f, -6f, 16f, 0f, 0f, 0f);
        wave.setDuration(2600);
        wave.setRepeatCount(ValueAnimator.INFINITE);
        wave.start();
        c.addView(hand, Ui.lp(-2, -2, 0, 0, 0, 8));
        TextView hello = Ui.text(a, "Hello", 56, Ui.TEXT, true);
        hello.getPaint().setShader(new LinearGradient(0, 0, Ui.dp(190), 0, new int[]{0xFFFF5E8A, 0xFFFFC24C, 0xFF4CE0B0, 0xFF6C8CFF}, null, Shader.TileMode.CLAMP));
        c.addView(hello, Ui.lp(-2, -2));
        TextView w = Ui.text(a, "Welcome to GlowCore", 20, Ui.TEXT, true);
        c.addView(w, Ui.lp(-2, -2, 0, 6, 0, 22));
        GlassLayout g = new GlassLayout(a, 28);
        TextView t = Ui.text(a, "Control every colour, scene and beat of your LED lights — all in one beautiful place. Let's get you set up in under a minute.", 15, Ui.SUB, false);
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(0, 1.15f);
        g.addView(t, Ui.lp(-2, -2));
        c.addView(g, Ui.lp(-1, -2));
        return c;
    }

    View p1() {
        LinearLayout c = page();
        c.addView(Ui.text(a, "✨", 56, Ui.TEXT, false), Ui.lp(-2, -2, 0, 0, 0, 10));
        c.addView(Ui.text(a, "Nice to meet you!", 28, Ui.TEXT, true), Ui.lp(-2, -2));
        TextView s = Ui.text(a, "What should we call you? (optional)", 15, Ui.SUB, false);
        c.addView(s, Ui.lp(-2, -2, 0, 8, 0, 20));
        nameEt = new EditText(a);
        nameEt.setText(L.userName);
        nameEt.setHint("Your name");
        nameEt.setHintTextColor(Ui.SUB);
        nameEt.setTextColor(Ui.TEXT);
        nameEt.setTextSize(18);
        nameEt.setGravity(Gravity.CENTER);
        nameEt.setSingleLine(true);
        nameEt.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        nameEt.setBackground(new GlassDrawable(Ui.dp(26)));
        nameEt.setPadding(Ui.dp(18), Ui.dp(14), Ui.dp(18), Ui.dp(14));
        c.addView(nameEt, Ui.lp(-1, -2));
        return c;
    }

    View p2() {
        LinearLayout c = Ui.col(a);
        c.setPadding(Ui.dp(24), Ui.dp(28), Ui.dp(24), Ui.dp(104));
        c.addView(Ui.text(a, "Permissions", 28, Ui.TEXT, true), Ui.lp(-2, -2, 0, 0, 0, 6));
        c.addView(Ui.text(a, "GlowCore only asks for what it needs. Grant each one separately.", 15, Ui.SUB, false), Ui.lp(-2, -2, 0, 0, 0, 18));
        GlassLayout g = new GlassLayout(a, 28);
        g.addView(permRow(0, "📡", "Bluetooth", "Find and control your lights.", true), Ui.wm(0, 16));
        g.addView(permRow(1, "🎙️", "Microphone", "Music sync listens through the mic. Nothing is recorded.", false), Ui.wm(0, 16));
        g.addView(permRow(2, "⏰", "Alarms", "Lets schedules and sleep timers fire on time.", false), Ui.wm(0, 16));
        g.addView(permRow(3, "🔋", "Run in the background", "Keeps timers and the widget reliable when the app is closed.", false), Ui.wm(0, 0));
        c.addView(g, Ui.lp(-1, -2));
        refreshPerms();
        return Ui.scroll(a, c);
    }

    View permRow(final int idx, String emoji, String title, String desc, boolean required) {
        LinearLayout r = Ui.row(a);
        r.setGravity(Gravity.TOP);
        r.addView(Ui.text(a, emoji, 26, Ui.TEXT, false), Ui.lp(Ui.dp(40), -2, 0, 2, 0, 0));
        LinearLayout tx = Ui.col(a);
        LinearLayout t1 = Ui.row(a);
        t1.addView(Ui.text(a, title, 16, Ui.TEXT, true), Ui.lp(-2, -2));
        TextView badge = Ui.text(a, required ? "REQUIRED" : "OPTIONAL", 9.5f, required ? 0xFFFFFFFF : Ui.SUB, true);
        badge.setPadding(Ui.dp(8), Ui.dp(4), Ui.dp(8), Ui.dp(4));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setCornerRadius(Ui.dp(10));
        bg.setColor(required ? 0xFFE5484D : 0x33FFFFFF);
        badge.setBackground(bg);
        tx.addView(t1, Ui.lp(-2, -2));
        badge.setSingleLine(true);
        badge.setGravity(Gravity.CENTER);
        badge.setLetterSpacing(0.08f);
        tx.addView(badge, Ui.lp(-2, -2, 0, 6, 0, 0));
        TextView d = Ui.text(a, desc, 13, Ui.SUB, false);
        tx.addView(d, Ui.lp(-2, -2, 0, 4, 0, 0));
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        GlassButton b = new GlassButton(a, "Grant");
        b.setTextSize(13);
        b.setPadding(Ui.dp(14), Ui.dp(9), Ui.dp(14), Ui.dp(9));
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { grant(idx); }
        });
        grant[idx] = b;
        r.addView(b, Ui.lp(-2, -2, 10, 0, 0, 0));
        return r;
    }

    void grant(int idx) {
        Runnable ref = new Runnable() { @Override public void run() { refreshPerms(); } };
        if (idx == 0) a.ensureBt(ref);
        else if (idx == 1) a.ask(new String[]{android.Manifest.permission.RECORD_AUDIO}, ref);
        else if (idx == 2) a.requestAlarm();
        else a.requestBg();
    }

    void refreshPerms() {
        boolean[] ok = {a.hasBt(), a.has(android.Manifest.permission.RECORD_AUDIO), a.hasAlarm(), a.hasBg()};
        for (int i = 0; i < 4; i++) {
            if (grant[i] == null) continue;
            grant[i].setText(ok[i] ? "Granted ✓" : "Grant");
            grant[i].active(ok[i], 0xFF2DB36B);
            grant[i].setEnabled(!ok[i]);
            grant[i].setClickable(!ok[i]);
        }
    }

    View p3() {
        LinearLayout c = Ui.col(a);
        c.setPadding(Ui.dp(24), Ui.dp(24), Ui.dp(24), Ui.dp(96));
        c.addView(Ui.text(a, "Find your lights", 28, Ui.TEXT, true), Ui.lp(-2, -2, 0, 0, 0, 6));
        c.addView(Ui.text(a, "Or skip this and explore with the demo light — you can add lights any time.", 14, Ui.SUB, false), Ui.lp(-2, -2, 0, 0, 0, 14));
        GlassLayout g = new GlassLayout(a, 28);
        panel = new ScanPanel(a, null);
        g.addView(panel.view(), Ui.wm(0, 0));
        c.addView(g, Ui.lp(-1, -2));
        ScrollView sv = Ui.scroll(a, c);
        return sv;
    }
}
