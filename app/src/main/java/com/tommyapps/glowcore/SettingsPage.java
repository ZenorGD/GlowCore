package com.tommyapps.glowcore;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

final class SettingsPage extends Page {
    SettingsPage(MainActivity a) { super(a); }

    @Override View build() {
        LinearLayout c = content();

        GlassLayout p = card();
        p.addView(h2("Your name"), Ui.wm(0, 8));
        final EditText et = new EditText(a);
        et.setText(L.userName);
        et.setHint("What should we call you?");
        et.setHintTextColor(Ui.SUB);
        et.setTextColor(Ui.TEXT);
        et.setTextSize(16);
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        et.setBackground(new GlassDrawable(Ui.dp(20)));
        et.setPadding(Ui.dp(16), Ui.dp(12), Ui.dp(16), Ui.dp(12));
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int x, int y, int z) { }
            @Override public void onTextChanged(CharSequence s, int x, int y, int z) { }
            @Override public void afterTextChanged(Editable e) { L.userName = e.toString().trim(); L.save(); }
        });
        p.addView(et, Ui.wm(0, 0));
        c.addView(p, full(4, 14));

        GlassLayout ap = card();
        ap.addView(h2("Background"), Ui.wm(0, 4));
        ap.addView(sub("Immersive glows with your light's colour. Solid keeps things plain and saves battery."), Ui.wm(0, 12));
        final LinearLayout bg = Ui.row(a);
        ap.addView(bg, Ui.wm(0, 0));
        fillBg(bg);
        c.addView(ap, full(0, 14));

        GlassLayout fl = card();
        fl.addView(h2("Feel & control"), Ui.wm(0, 12));
        fl.addView(switchRow("Turn on as bright white", "When you switch lights on in the app they start at full white instead of the last colour.", L.whiteOn, new SwitchCb() {
            @Override public void on(boolean v) { L.whiteOn = v; L.save(); }
        }), Ui.wm(0, 14));
        fl.addView(switchRow("Haptic feedback", "Subtle vibrations as you tap, drag and switch.", L.haptic, new SwitchCb() {
            @Override public void on(boolean v) { L.haptic = v; Hap.on = v; L.save(); if (v) Hap.heavy(); }
        }), Ui.wm(0, 14));
        fl.addView(switchRow("Shake to toggle", "Shake your phone while GlowCore is open to turn the lights on or off.", L.shake, new SwitchCb() {
            @Override public void on(boolean v) { L.shake = v; L.save(); a.applyShake(); }
        }), Ui.wm(0, 14));
        fl.addView(switchRow("Ask which light on launch", "Choose a light (or demo mode) every time GlowCore opens.", L.askOnLaunch, new SwitchCb() {
            @Override public void on(boolean v) { L.askOnLaunch = v; L.save(); }
        }), Ui.wm(0, 0));
        c.addView(fl, full(0, 14));

        GlassLayout cn = card();
        cn.addView(h2("Protocol for new lights"), Ui.wm(0, 4));
        cn.addView(sub("Auto works for most controllers. Change it per light on the 🔗 page if needed."), Ui.wm(0, 10));
        final LinearLayout pr = Ui.col(a);
        cn.addView(pr, Ui.wm(0, 0));
        fillProto(pr);
        c.addView(cn, full(0, 14));

        GlassLayout al = card();
        al.addView(h2("Schedules & alarms"), Ui.wm(0, 6));
        al.addView(sub("Android 12+ may need “Alarms & reminders” allowed for GlowCore so schedules fire on the exact minute."), Ui.wm(0, 10));
        al.addView(chip("Open alarm settings", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    Intent i;
                    if (Build.VERSION.SDK_INT >= 31) i = new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + a.getPackageName()));
                    else i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName()));
                    a.startActivity(i);
                } catch (Exception e) { a.toast("Couldn't open settings"); }
            }
        }), Ui.lp(-2, -2));
        c.addView(al, full(0, 14));

        GlassLayout help = card();
        help.setPadding(Ui.dp(6), Ui.dp(6), Ui.dp(6), Ui.dp(6));
        help.addView(linkRowIcon(R.drawable.ic_github, "View on GitHub", "github.com/ZenorGD/GlowCore", new Runnable() {
            @Override public void run() { a.openUrl(MainActivity.GITHUB_URL); }
        }));
        help.addView(linkRow("🆕", "What's new", "Read the changelog", new Runnable() {
            @Override public void run() { a.openPage("What's new", new ChangelogPage(a)); }
        }));
        help.addView(linkRow("💬", "Send feedback", "Tell Tommy Apps what to improve", new Runnable() {
            @Override public void run() { a.openUrl(MainActivity.FEEDBACK_URL); }
        }));
        help.addView(linkRow("ℹ️", "About GlowCore", "Version " + a.versionName(), new Runnable() {
            @Override public void run() { a.openAbout(); }
        }));
        help.addView(linkRow("👋", "Replay welcome", "Run the setup screens again", new Runnable() {
            @Override public void run() { a.replaySetup(); }
        }));
        c.addView(help, full(0, 0));
        return Ui.scroll(a, c);
    }

    interface SwitchCb { void on(boolean v); }

    View switchRow(String title, String desc, boolean on, final SwitchCb cb) {
        LinearLayout r = Ui.row(a);
        LinearLayout tx = Ui.col(a);
        tx.addView(Ui.text(a, title, 15, Ui.TEXT, true), Ui.lp(-2, -2));
        tx.addView(Ui.text(a, desc, 12.5f, Ui.SUB, false), Ui.lp(-2, -2, 0, 2, 0, 0));
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        final GlassSwitch sw = new GlassSwitch(a, on);
        sw.accent = a.accent();
        sw.change = new Runnable() { @Override public void run() { cb.on(sw.on); } };
        r.addView(sw, Ui.lp(-2, -2, 12, 0, 0, 0));
        return r;
    }

    View linkRow(String emoji, String title, String desc, final Runnable click) {
        LinearLayout r = Ui.row(a);
        r.setPadding(Ui.dp(14), Ui.dp(14), Ui.dp(14), Ui.dp(14));
        r.addView(Ui.text(a, emoji, 22, Ui.TEXT, false), Ui.lp(Ui.dp(38), -2));
        LinearLayout tx = Ui.col(a);
        tx.addView(Ui.text(a, title, 15, Ui.TEXT, true), Ui.lp(-2, -2));
        tx.addView(Ui.text(a, desc, 12.5f, Ui.SUB, false), Ui.lp(-2, -2, 0, 2, 0, 0));
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(Ui.text(a, "›", 22, Ui.SUB, false), Ui.lp(-2, -2));
        r.setClickable(true);
        r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { Hap.click(); click.run(); } });
        return r;
    }

    View linkRowIcon(int res, String title, String desc, final Runnable click) {
        LinearLayout r = Ui.row(a);
        r.setPadding(Ui.dp(14), Ui.dp(14), Ui.dp(14), Ui.dp(14));
        android.widget.ImageView iv = new android.widget.ImageView(a);
        iv.setImageResource(res);
        r.addView(iv, Ui.lp(Ui.dp(24), Ui.dp(24), 0, 0, 14, 0));
        LinearLayout tx = Ui.col(a);
        tx.addView(Ui.text(a, title, 15, Ui.TEXT, true), Ui.lp(-2, -2));
        tx.addView(Ui.text(a, desc, 12.5f, Ui.SUB, false), Ui.lp(-2, -2, 0, 2, 0, 0));
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(Ui.text(a, "›", 22, Ui.SUB, false), Ui.lp(-2, -2));
        r.setClickable(true);
        r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { Hap.click(); click.run(); } });
        return r;
    }

    void fillBg(final LinearLayout box) {
        box.removeAllViews();
        String[] n = {"🌌 Immersive", "⬛ Solid"};
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.setMargins(i == 0 ? 0 : Ui.dp(4), 0, i == 0 ? Ui.dp(4) : 0, 0);
            box.addView(chip(n[i], L.bgMode == i, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    L.bgMode = idx; L.save();
                    a.amb.setImmersive(idx == 0);
                    fillBg(box);
                }
            }), lp);
        }
    }

    void fillProto(final LinearLayout pr) {
        pr.removeAllViews();
        LinearLayout row = Ui.row(a);
        for (int i = 0; i < Proto.NAMES.length; i++) {
            final int idx = i;
            row.addView(chip(Proto.NAMES[i], L.defProto == i, new View.OnClickListener() {
                @Override public void onClick(View v) { L.defProto = idx; L.save(); fillProto(pr); }
            }), Ui.lp(-2, -2, 0, 0, 6, 0));
        }
        pr.addView(Ui.hscroll(a, row), Ui.wm(0, 0));
    }
}
