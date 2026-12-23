package com.tommyapps.glowcore;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;
import java.util.List;

final class TimersPage extends Page {
    LinearLayout sleepBox, listBox;
    GlassLayout warn;
    View warnAlarm, warnBg;
    TextView sleepState;
    long lastSleep = -1;
    String sig = "";

    TimersPage(MainActivity a) { super(a); }

    @Override View build() {
        LinearLayout c = content();
        warn = new GlassLayout(a, 28);
        warn.setTint(0xFFFFA23A);
        warn.addView(Ui.text(a, "⚠️ Timers might run late", 16, Ui.TEXT, true), Ui.wm(0, 4));
        warn.addView(Ui.text(a, "For timers to switch your lights at the exact time, Android needs these allowed:", 13, 0xFFE6E8F5, false), Ui.wm(0, 10));
        LinearLayout wr = Ui.row(a);
        warnAlarm = chip("⏰ Allow alarms", false, new View.OnClickListener() { @Override public void onClick(View v) { a.requestAlarm(); } });
        warnBg = chip("🔋 Allow background", false, new View.OnClickListener() { @Override public void onClick(View v) { a.requestBg(); } });
        wr.addView(warnAlarm, Ui.lp(-2, -2, 0, 0, 8, 0));
        wr.addView(warnBg, Ui.lp(-2, -2));
        warn.addView(Ui.hscroll(a, wr), Ui.wm(0, 0));
        c.addView(warn, full(4, 12));
        GlassLayout sc = new GlassLayout(a, 32);
        LinearLayout hr = Ui.row(a);
        hr.addView(Ui.text(a, "🌙", 24, Ui.TEXT, false), Ui.lp(-2, -2, 0, 0, 12, 0));
        LinearLayout tx = Ui.col(a);
        tx.addView(Ui.text(a, "Sleep timer", 17, Ui.TEXT, true), Ui.lp(-2, -2));
        sleepState = Ui.text(a, "", 13, Ui.SUB, false);
        tx.addView(sleepState, Ui.lp(-2, -2, 0, 2, 0, 0));
        hr.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        sc.addView(hr, Ui.wm(0, 12));
        sleepBox = Ui.row(a);
        int[] mins = {15, 30, 45, 60, 90};
        for (final int m : mins) {
            GlassButton b = chip(m + "m", false, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    a.ensureAlarms(new Runnable() { @Override public void run() { L.setSleep(m); a.toast("Lights will fade out in " + m + " minutes"); } });
                }
            });
            b.setPadding(Ui.dp(12), Ui.dp(10), Ui.dp(12), Ui.dp(10));
            sleepBox.addView(b, Ui.lp(-2, -2, 0, 0, 6, 0));
        }
        sc.addView(Ui.hscroll(a, sleepBox), Ui.wm(0, 0));
        GlassButton cancel = chip("Cancel timer", false, new View.OnClickListener() {
            @Override public void onClick(View v) { L.cancelSleep(); }
        });
        cancel.setTag("cancel");
        sc.addView(cancel, Ui.lp(-2, -2, 0, 10, 0, 0));
        c.addView(sc, full(4, 16));

        LinearLayout hdr = Ui.row(a);
        hdr.addView(h2("Schedules"), new LinearLayout.LayoutParams(0, -2, 1f));
        hdr.addView(chip("＋ New", false, new View.OnClickListener() {
            @Override public void onClick(View v) {
                a.ensureAlarms(new Runnable() { @Override public void run() { Sched.Item it = new Sched.Item(); it.id = -1; it.color = L.color; it.bright = L.bright; edit(it); } });
            }
        }), Ui.lp(-2, -2));
        c.addView(hdr, full(0, 8));
        listBox = Ui.col(a);
        c.addView(listBox, full(0, 8));
        TextView note = sub("Schedules run in the background using your saved lights — even when GlowCore is closed. For exact timing, allow alarms & reminders for GlowCore in system settings.");
        c.addView(note, full(8, 0));
        return Ui.scroll(a, c);
    }

    @Override void onShow() { sig = ""; refresh(); }

    @Override void refresh() {
        if (listBox == null) return;
        boolean needAlarm = !a.hasAlarm(), needBg = !a.hasBg();
        warn.setVisibility(needAlarm || needBg ? View.VISIBLE : View.GONE);
        warnAlarm.setVisibility(needAlarm ? View.VISIBLE : View.GONE);
        warnBg.setVisibility(needBg ? View.VISIBLE : View.GONE);
        boolean active = L.sleepAt > System.currentTimeMillis();
        if (active) {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(L.sleepAt);
            sleepState.setText("Lights turn off at " + Sched.time(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)));
        } else sleepState.setText("Fade the lights out and switch off");
        View cancel = ((View) sleepBox.getParent().getParent()).findViewWithTag("cancel");
        if (cancel != null) cancel.setVisibility(active ? View.VISIBLE : View.GONE);

        List<Sched.Item> items = Sched.list(a);
        StringBuilder sb = new StringBuilder();
        for (Sched.Item i : items) sb.append(i.json().toString()).append(L.sp.getString("lr" + i.id, ""));
        if (sb.toString().equals(sig)) return;
        sig = sb.toString();
        listBox.removeAllViews();
        if (items.isEmpty()) {
            GlassLayout e = card();
            e.setGravity(Gravity.CENTER);
            e.addView(Ui.text(a, "⏰", 30, Ui.TEXT, false), Ui.lp(-2, -2));
            TextView t = sub("Wake up to a warm glow or switch everything off at bedtime. Tap New to add a schedule.");
            t.setGravity(Gravity.CENTER);
            e.addView(t, Ui.lp(-2, -2, 0, 8, 0, 0));
            listBox.addView(e, full(0, 0));
        }
        for (final Sched.Item it : items) {
            GlassLayout r = new GlassLayout(a, 26);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout tx = Ui.col(a);
            tx.addView(Ui.text(a, Sched.time(it.h, it.m), 30, it.en ? Ui.TEXT : Ui.SUB, true), Ui.lp(-2, -2));
            tx.addView(Ui.text(a, Sched.days(it.days) + "  ·  " + (it.on ? "Turn on " + Math.round(it.bright * 100) + "%" : "Turn off"), 12.5f, Ui.SUB, false), Ui.lp(-2, -2, 0, 4, 0, 0));
            String lr = L.sp.getString("lr" + it.id, "");
            if (lr.length() > 0) tx.addView(Ui.text(a, lr, 11.5f, lr.endsWith("✓") ? 0xFF7BE3A5 : 0xFFFF9A9A, false), Ui.lp(-2, -2, 0, 3, 0, 0));
            r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
            if (it.on) {
                View dot = new Swatch(a, it.color);
                r.addView(dot, Ui.lp(-2, -2, 0, 0, 8, 0));
            }
            final GlassSwitch sw = new GlassSwitch(a, it.en);
            sw.accent = a.accent();
            sw.change = new Runnable() {
                @Override public void run() {
                    List<Sched.Item> all = Sched.list(a);
                    for (Sched.Item x : all) if (x.id == it.id) x.en = sw.on;
                    Sched.save(a, all);
                    sig = "";
                }
            };
            r.addView(sw, Ui.lp(-2, -2));
            r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { edit(it); } });
            listBox.addView(r, full(0, 8));
        }
    }

    // ---- editor ----
    void edit(final Sched.Item src) {
        final Sched.Item it = new Sched.Item();
        it.id = src.id; it.h = src.h; it.m = src.m; it.days = src.days; it.on = src.on; it.en = true; it.color = src.color; it.bright = src.bright;
        final LinearLayout body = Ui.col(a);
        body.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), Ui.dp(24));
        final GlassLayout sheet = new GlassLayout(a, 36);
        sheet.setPadding(Ui.dp(20), Ui.dp(20), Ui.dp(20), Ui.dp(20));
        sheet.addView(Ui.text(a, src.id < 0 ? "New schedule" : "Edit schedule", 20, Ui.TEXT, true), Ui.wm(0, 12));

        LinearLayout tr = Ui.row(a);
        tr.setGravity(Gravity.CENTER);
        final TextView hh = Ui.text(a, "", 46, Ui.TEXT, true), mm = Ui.text(a, "", 46, Ui.TEXT, true);
        tr.addView(stepper(hh, 24, it, true), Ui.lp(-2, -2));
        tr.addView(Ui.text(a, ":", 46, Ui.SUB, true), Ui.lp(-2, -2, 10, 0, 10, 0));
        tr.addView(stepper(mm, 60, it, false), Ui.lp(-2, -2));
        sheet.addView(tr, Ui.wm(0, 12));
        upd(hh, mm, it);

        LinearLayout dr = Ui.row(a);
        String[] dn = {"S", "M", "T", "W", "T", "F", "S"};
        final GlassButton[] db = new GlassButton[7];
        for (int i = 0; i < 7; i++) {
            final int d = i;
            db[i] = new GlassButton(a, dn[i]);
            db[i].setPadding(0, Ui.dp(12), 0, Ui.dp(12));
            db[i].active(((it.days >> i) & 1) != 0, a.accent());
            db[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { it.days ^= (1 << d); db[d].active(((it.days >> d) & 1) != 0, a.accent()); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.setMargins(Ui.dp(2), 0, Ui.dp(2), 0);
            dr.addView(db[i], lp);
        }
        sheet.addView(dr, Ui.wm(0, 4));
        sheet.addView(Ui.text(a, "No days selected = once", 11.5f, Ui.SUB, false), Ui.lp(-2, -2, 4, 2, 0, 12));

        final LinearLayout opts = Ui.col(a);
        LinearLayout ar = Ui.row(a);
        final GlassButton on = new GlassButton(a, "💡 Turn on"), off = new GlassButton(a, "🌑 Turn off");
        final Runnable setOpts = new Runnable() {
            @Override public void run() {
                on.active(it.on, a.accent()); off.active(!it.on, a.accent());
                opts.setVisibility(it.on ? View.VISIBLE : View.GONE);
            }
        };
        on.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { it.on = true; setOpts.run(); } });
        off.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { it.on = false; setOpts.run(); } });
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, -2, 1f), l2 = new LinearLayout.LayoutParams(0, -2, 1f);
        l1.setMargins(0, 0, Ui.dp(4), 0); l2.setMargins(Ui.dp(4), 0, 0, 0);
        ar.addView(on, l1); ar.addView(off, l2);
        sheet.addView(ar, Ui.wm(0, 10));

        LinearLayout sr = Ui.row(a);
        final Swatch[] sws = new Swatch[Effects.QUICK.length];
        for (int i = 0; i < Effects.QUICK.length; i++) {
            final int col = Effects.QUICK[i];
            sws[i] = new Swatch(a, col);
            sws[i].sel = (col & 0xFFFFFF) == (it.color & 0xFFFFFF);
            final int idx = i;
            sws[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { it.color = col; for (Swatch s : sws) { s.sel = s == sws[idx]; s.invalidate(); } }
            });
            sr.addView(sws[i], Ui.lp(-2, -2, 0, 0, 4, 0));
        }
        opts.addView(Ui.hscroll(a, sr), Ui.wm(0, 4));
        opts.addView(Ui.text(a, "Brightness", 13, Ui.SUB, true), Ui.lp(-2, -2, 4, 4, 0, 0));
        GlassSlider bs = slider(it.bright, new GlassSlider.Cb() { @Override public void on(float v, boolean u) { it.bright = Math.max(.02f, v); } });
        opts.addView(bs, Ui.wm(0, 0));
        sheet.addView(opts, Ui.wm(0, 8));
        setOpts.run();

        LinearLayout br = Ui.row(a);
        if (src.id >= 0) {
            GlassButton del = new GlassButton(a, "Delete");
            del.setTextColor(0xFFFF7A7A);
            del.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    List<Sched.Item> all = Sched.list(a);
                    for (int i = all.size() - 1; i >= 0; i--) if (all.get(i).id == src.id) { Sched.cancel(a, src.id); all.remove(i); }
                    Sched.save(a, all); sig = ""; a.popOverlay(); refresh();
                }
            });
            br.addView(del, Ui.lp(-2, -2, 0, 0, 8, 0));
        }
        br.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));
        GlassButton cancel = new GlassButton(a, "Cancel");
        cancel.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { a.popOverlay(); } });
        br.addView(cancel, Ui.lp(-2, -2, 0, 0, 8, 0));
        GlassButton save = new GlassButton(a, "Save");
        save.active(true, a.accent());
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                List<Sched.Item> all = Sched.list(a);
                if (it.id < 0) { it.id = Sched.newId(all); all.add(it); }
                else for (int i = 0; i < all.size(); i++) if (all.get(i).id == it.id) all.set(i, it);
                Sched.save(a, all);
                sig = "";
                a.popOverlay();
                refresh();
            }
        });
        br.addView(save, Ui.lp(-2, -2));
        sheet.addView(br, Ui.wm(4, 0));

        a.pushSheet(sheet);
    }


    void upd(TextView hh, TextView mm, Sched.Item it) { hh.setText(String.format("%02d", it.h)); mm.setText(String.format("%02d", it.m)); }

    View stepper(final TextView val, final int mod, final Sched.Item it, final boolean hour) {
        final LinearLayout c = Ui.col(a);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        GlassButton up = new GlassButton(a, "▲"), dn = new GlassButton(a, "▼");
        final int step = hour ? 1 : 5;
        View.OnClickListener u = new View.OnClickListener() {
            @Override public void onClick(View v) { if (hour) it.h = (it.h + 1) % 24; else it.m = (it.m + 5) % 60; val.setText(String.format("%02d", hour ? it.h : it.m)); }
        };
        View.OnClickListener d = new View.OnClickListener() {
            @Override public void onClick(View v) { if (hour) it.h = (it.h + 23) % 24; else it.m = (it.m + 55) % 60; val.setText(String.format("%02d", hour ? it.h : it.m)); }
        };
        up.setOnClickListener(u); dn.setOnClickListener(d);
        val.setText(String.format("%02d", hour ? it.h : it.m));
        c.addView(up, Ui.lp(-2, -2));
        c.addView(val, Ui.lp(-2, -2, 0, 8, 0, 8));
        c.addView(dn, Ui.lp(-2, -2));
        return c;
    }
}
