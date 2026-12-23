package com.tommyapps.glowcore;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** What's new data, shown after an update and from Settings. Newest first. */
final class Changelog {
    static final class Entry {
        final String name, title;
        final int code;
        final String[] items;
        Entry(String n, int c, String t, String[] i) { name = n; code = c; title = t; items = i; }
    }

    static final Entry[] ENTRIES = {
            new Entry("1.1", 11, "Timers you can trust", new String[]{
                    "⏰ Timer fix: daily timers and the sleep timer now set up the next run first, retry connecting to your light and clear old connections, so lights switch off at the right time.",
                    "📋 Each schedule now shows how its last run went (done, or couldn't reach the light).",
                    "⚠️ The Timers tab warns you when Android settings could make timers run late, with one-tap fixes.",
                    "🆕 This What's new screen, with a Don't show again option. Find it any time in Settings.",
                    "🐙 View GlowCore on GitHub from Settings, and an updated feedback form."}),
            new Entry("1.0", 10, "First release", new String[]{
                    "💡 Control Bluetooth LED lights with a liquid-glass dark design, or try demo mode.",
                    "🎨 Colour wheel, warm/cool white, favourites and colour from a photo.",
                    "✨ Scenes, Jump/Fade/Flash patterns and smooth app animations.",
                    "🎵 Music sync, sleep timer and schedules.",
                    "🧩 Home-screen widget, app shortcuts, haptics and shake to toggle."}),
    };

    static View checkRow(final MainActivity a) {
        LinearLayout r = Ui.row(a);
        r.setClickable(true);
        final GlassCheck cb = new GlassCheck(a, a.L.sp.getBoolean("hideLog", false));
        cb.change = new Runnable() { @Override public void run() { a.L.sp.edit().putBoolean("hideLog", cb.on).apply(); } };
        cb.setClickable(true);
        r.addView(cb, Ui.lp(-2, -2, 0, 0, 12, 0));
        TextView t = Ui.text(a, "Don't show again", 15, Ui.TEXT, true);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { cb.toggle(); } });
        return r;
    }

    static View items(MainActivity a, Entry e) {
        LinearLayout c = Ui.col(a);
        for (String s : e.items) {
            TextView t = Ui.text(a, s, 14.5f, 0xFFD5D9EE, false);
            t.setPadding(0, 0, 0, Ui.dp(4));
            c.addView(t, Ui.wm(0, 8));
        }
        return c;
    }
}

final class ChangelogPage extends Page {
    ChangelogPage(MainActivity a) { super(a); }

    @Override View build() {
        LinearLayout c = content();
        GlassLayout top = card();
        top.addView(Changelog.checkRow(a), Ui.wm(0, 6));
        top.addView(sub("Turn this on to stop the What's new pop-up appearing after updates. You can always read it here."), Ui.wm(0, 0));
        c.addView(top, full(4, 14));
        for (Changelog.Entry e : Changelog.ENTRIES) {
            GlassLayout g = card();
            LinearLayout h = Ui.row(a);
            h.addView(Ui.text(a, "Version " + e.name, 18, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
            if (e.code == a.versionCode()) {
                TextView cur = Ui.text(a, "CURRENT", 9.5f, 0xFFFFFFFF, true);
                cur.setPadding(Ui.dp(8), Ui.dp(4), Ui.dp(8), Ui.dp(4));
                android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
                bg.setCornerRadius(Ui.dp(10));
                bg.setColor(0xFF2DB36B);
                cur.setBackground(bg);
                h.addView(cur, Ui.lp(-2, -2));
            }
            g.addView(h, Ui.wm(0, 2));
            g.addView(Ui.text(a, e.title, 13, Ui.SUB, false), Ui.wm(0, 12));
            g.addView(Changelog.items(a, e), Ui.wm(0, 0));
            c.addView(g, full(0, 12));
        }
        return Ui.scroll(a, c);
    }
}
