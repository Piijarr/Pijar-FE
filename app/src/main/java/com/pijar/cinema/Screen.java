package com.pijar.cinema;

import static com.pijar.cinema.MainActivity.Page.*;

import android.view.Gravity;
import android.widget.*;

import com.pijar.cinema.MainActivity.Page;

abstract class Screen extends Ui {
    final MainActivity a;
    final LinearLayout content, footer;

    Screen(MainActivity activity) {
        super(activity);
        a = activity;
        content = a.content;
        footer = a.footer;
    }

    int width() {
        return a.getResources().getConfiguration().screenWidthDp;
    }

    void top(String title) {
        top(content, title, a::back);
    }

    LinearLayout bottom() {
        LinearLayout b = section(footer, 0);
        b.setPadding(dp(20), dp(10), dp(20), dp(14));
        return b;
    }

    void tabs() {
        divider(footer, 0);
        LinearLayout nav = add(footer, row(), MATCH, 68, 0);
        side(nav, 8);
        String[] labels = {"Beranda", "Film", "Bioskop", "Tiketku"};
        int[] icons = {
            R.drawable.ic_home, R.drawable.ic_movie, R.drawable.ic_cinema, R.drawable.ic_ticket
        };
        Page[] pages = {HOME, MOVIES, CINEMAS, TICKETS};
        for (int i = 0; i < 4; i++) {
            Page p = pages[i];
            boolean active = p == a.page;
            int color = active ? GOLD : MUTED;
            LinearLayout tab = add(nav, column(), 0, MATCH, 0);
            tab.setGravity(Gravity.CENTER_HORIZONTAL);
            add(tab, new android.view.View(ctx), 30, 3, 0)
                    .setBackground(box(active ? GOLD : BG, 2));
            add(tab, icon(icons[i], color), 23, 23, 11);
            center(tab, labels[i], 12, active ? 700 : 500, color, 5);
            tab.setSelected(active);
            action(
                    tab,
                    labels[i],
                    () -> {
                        if (p == TICKETS) a.authenticate(TICKETS);
                        else a.root(p);
                    });
        }
    }

    TextView avatar() {
        String name = a.account.name().isEmpty() ? "P" : a.account.name();
        TextView v =
                text(
                        name.substring(0, name.offsetByCodePoints(0, 1))
                                .toUpperCase(java.util.Locale.ROOT),
                        18,
                        750,
                        INK);
        v.setGravity(Gravity.CENTER);
        v.setBackground(box(GOLD, 26));
        action(v, "Akunku", () -> a.go(PROFILE));
        return v;
    }

    LinearLayout head(String title) {
        LinearLayout line = block(section(content, 16), row(), 0);
        add(line, text(title, 30, 750, FG), 0, 50, 0);
        return line;
    }

    LinearLayout city() {
        LinearLayout city = row();
        pad(city, 12, 0);
        city.setBackground(stroke(0xdb1c1e23, 26, 0xff40424a));
        add(city, icon(R.drawable.ic_pin, GOLD), 18, 18, 0);
        gap(city, 6);
        add(city, text("Jakarta", 14, 550, FG), WRAP, 44, 0);
        action(city, "Bioskop Jakarta", () -> a.root(CINEMAS));
        return city;
    }

    void info(LinearLayout parent, String title, String detail, int top) {
        LinearLayout line = block(parent, row(), top);
        line.setGravity(Gravity.TOP);
        add(line, text(title, 14, 450, MUTED), 100, WRAP, 0);
        add(line, text(detail, 14, 600, FG), 0, WRAP, 0);
    }
}
