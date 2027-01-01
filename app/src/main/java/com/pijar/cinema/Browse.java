package com.pijar.cinema;

import static com.pijar.cinema.MainActivity.Page.*;
import static com.pijar.cinema.domain.Cinema.*;

import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.view.*;
import android.widget.*;

import com.pijar.cinema.domain.Cinema.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

final class Browse extends Screen {
    Browse(MainActivity a) {
        super(a);
    }

    void home() {
        Movie f = a.catalog.movies().get(0);
        FrameLayout hero = add(content, new FrameLayout(ctx), MATCH, 410, 0);
        layer(hero, crop(R.drawable.hero, 0), MATCH, MATCH, Gravity.CENTER, 0, 0);
        fade(hero, false, 140);
        fade(hero, true, 250);
        LinearLayout bar = layer(hero, row(), MATCH, 50, Gravity.TOP, 0, 16);
        side(bar, 20);
        ImageView logo = add(bar, image(R.drawable.brand), 0, 42, 0);
        logo.setScaleType(ImageView.ScaleType.FIT_START);
        logo.setContentDescription("Pijar");
        gap(bar, 8);
        add(bar, city(), WRAP, 44, 0);
        gap(bar, 10);
        if (a.account.user() == null) {
            TextView sign =
                    add(
                            bar,
                            button("Masuk", GOLD, INK, () -> a.authenticate(HOME)),
                            width() < 360 ? 70 : 84,
                            44,
                            0);
            sign.setBackground(box(GOLD, 22));
            sign.setTextSize(14);
        } else add(bar, avatar(), 44, 44, 0);
        LinearLayout bottom = layer(hero, column(), MATCH, WRAP, Gravity.BOTTOM, 0, 8);
        side(bottom, 20);
        fit(add(bottom, text(f.title(), 42, 800, FG), MATCH, 54, 0), 28, 42);
        LinearLayout meta = block(bottom, row(), 4);
        add(meta, image(R.drawable.ic_star), 19, 19, 0);
        gap(meta, 5);
        add(meta, text(f.rating(), 16, 700, FG), WRAP, 26, 0);
        gap(meta, 11);
        fit(
                add(
                        meta,
                        text("•    " + f.genre() + "    •    " + f.duration(), 14, 450, FG),
                        0,
                        26,
                        0),
                11,
                14);
        age(meta, f.age());
        LinearLayout actions = block(bottom, row(), 24);
        LinearLayout book = add(actions, row(), 0, 54, 0);
        book.setBackground(box(GOLD, 16));
        book.setGravity(Gravity.CENTER);
        add(book, icon(R.drawable.ic_ticket, INK), 21, 21, 0);
        gap(book, 8);
        add(book, text("Pesan tiket", 16, 700, INK), WRAP, WRAP, 0);
        action(book, "Pesan tiket", () -> a.chooseFilm(f, true));
        gap(actions, 12);
        TextView details =
                add(
                        actions,
                        button("Detail film", 0x402d2e31, FG, () -> a.chooseFilm(f, false)),
                        Math.min(155, (width() - 52) * 43 / 100),
                        54,
                        0);
        details.setBackground(stroke(0xd52a2b2e, 16, 0xff55565b));
        LinearLayout title = block(section(content, 22), row(), 0);
        add(title, text("Sedang tayang", 20, 650, FG), 0, WRAP, 0);
        add(title, link("Lihat semua", GOLD, () -> a.root(MOVIES)), WRAP, 44, 0);
        HorizontalScrollView rail = add(content, new HorizontalScrollView(ctx), MATCH, WRAP, 12);
        rail.setHorizontalScrollBarEnabled(false);
        LinearLayout list = row();
        side(list, 20);
        rail.addView(list);
        int w = Math.max(114, Math.min(148, (int) ((width() - 55) / 2.7)));
        for (int i = 1; i < a.catalog.movies().size(); i++) {
            if (i > 1) gap(list, 18);
            tile(list, a.catalog.movies().get(i), w, false);
        }
        space(content, 22);
        tabs();
    }

    private void age(LinearLayout line, String value) {
        TextView age = add(line, text(value, 14, 700, FG), 44, 26, 0);
        age.setGravity(Gravity.CENTER);
        age.setBackground(box(SOFT, 6));
    }

    private void tile(LinearLayout line, Movie movie, int w, boolean grid) {
        LinearLayout card = add(line, column(), grid ? 0 : w, WRAP, 0);
        add(card, crop(poster(movie.id()), 10), MATCH, Math.round(w * 1.48f), 0);
        fit(add(card, text(movie.title(), 14, 650, FG), MATCH, 21, 7), 10, 14);
        single(label(card, movie.genre().split(",")[0], 12, 450, MUTED, 1));
        action(card, movie.title(), () -> a.chooseFilm(movie, !a.preferred.isEmpty()));
    }

    void movies() {
        LinearLayout header = head("Film");
        add(header, city(), WRAP, 44, 0);
        LinearLayout col = section(content, 18);
        Movie f = a.catalog.movies().get(0);
        FrameLayout banner = add(col, new FrameLayout(ctx), MATCH, 132, 0);
        banner.setBackground(box(PANEL, 16));
        banner.setClipToOutline(true);
        layer(
                banner,
                crop(R.drawable.banner, 0),
                Math.min(244, Math.round((width() - 40) * .78f)),
                MATCH,
                Gravity.END,
                0,
                0);
        View fade = layer(banner, new View(ctx), MATCH, MATCH, Gravity.CENTER, 0, 0);
        fade.setBackground(
                new GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        new int[] {0xff1c1e23, 0xde1c1e23, 0x201c1e23, 0x001c1e23}));
        LinearLayout copy = layer(banner, column(), MATCH, WRAP, Gravity.CENTER_VERTICAL, 16, 0);
        label(copy, "PILIHAN PIJAR", 12, 750, GOLD, 0).setLetterSpacing(.1f);
        label(copy, f.title(), 20, 650, FG, 8);
        label(copy, "Lihat jadwal    →", 14, 600, FG, 16);
        action(banner, "Lihat jadwal " + f.title(), () -> a.chooseFilm(f, true));
        label(
                col,
                a.preferred.isEmpty() ? "Sedang tayang" : a.catalog.venue(a.preferred).name(),
                20,
                650,
                FG,
                24);
        List<Movie> list = a.catalog.movies();
        for (int r = 0; r < list.size(); r += 3) {
            LinearLayout line = block(col, row(), 16);
            for (int k = 0; k < 3 && r + k < list.size(); k++) {
                if (k > 0) gap(line, 12);
                tile(line, list.get(r + k), Math.min(158, (width() - 64) / 3), true);
            }
        }
        space(content, 20);
        tabs();
    }

    private double distance(Venue venue) {
        if (a.location == null) return 0;
        float[] result = new float[1];
        Location.distanceBetween(
                a.location.getLatitude(),
                a.location.getLongitude(),
                venue.lat(),
                venue.lng(),
                result);
        return result[0] / 1000;
    }

    String near(Venue venue) {
        return a.location == null ? "" : String.format(ID, "%.1f km", distance(venue));
    }

    void cinemas() {
        LinearLayout header = head("Bioskop");
        add(header, icon(R.drawable.ic_pin, FG), 20, 20, 0);
        gap(header, 8);
        add(header, text("Jakarta", 16, 600, FG), WRAP, 44, 0);
        LinearLayout col = section(content, 18);
        FrameLayout map = block(col, new FrameLayout(ctx), 0);
        ImageView illustration =
                layer(map, image(R.drawable.map_jakarta), MATCH, WRAP, Gravity.TOP, 0, 0);
        illustration.setAdjustViewBounds(true);
        illustration.setContentDescription(
                "Denah ilustrasi Senayan, Kemang, dan Cikini di Jakarta");
        // Marker bounds in the original 360 x 254 illustration.
        for (Venue v : a.catalog.venues()) {
            int x =
                    switch (v.id()) {
                        case "senayan" -> 68;
                        case "kemang" -> 160;
                        default -> 238;
                    };
            int y =
                    switch (v.id()) {
                        case "senayan" -> 64;
                        case "kemang" -> 176;
                        default -> 18;
                    };
            View marker = layer(map, new View(ctx), 1, 1, Gravity.TOP | Gravity.START, 0, 0);
            illustration.addOnLayoutChangeListener(
                    (view, l, t, r, b, ol, ot, or, ob) -> {
                        float scale = (r - l) / 360f;
                        FrameLayout.LayoutParams bounds =
                                (FrameLayout.LayoutParams) marker.getLayoutParams();
                        bounds.leftMargin = Math.round(x * scale);
                        bounds.topMargin = Math.round(y * scale);
                        bounds.width = Math.round(114 * scale);
                        bounds.height = Math.round(66 * scale);
                        marker.setLayoutParams(bounds);
                    });
            action(
                    marker,
                    "Pilih " + v.name(),
                    () -> {
                        a.preferred = v.id();
                        a.go(MOVIES);
                    });
        }
        LinearLayout title = block(col, row(), 17);
        add(
                title,
                text(a.location == null ? "Pilih bioskop" : "Di dekatmu", 20, 650, FG),
                0,
                WRAP,
                0);
        add(
                title,
                link(a.location == null ? "Pakai lokasi" : "Perbarui lokasi", GOLD, a::locate),
                WRAP,
                44,
                0);
        List<Venue> list = new ArrayList<>(a.catalog.venues());
        list.sort(Comparator.comparingDouble(this::distance));
        for (Venue v : list) {
            LinearLayout line = block(col, row(), 0);
            line.setMinimumHeight(dp(88));
            LinearLayout venue = add(line, row(), 0, WRAP, 0);
            ImageView symbol = add(venue, image(R.drawable.ic_pijar), 48, 48, 0);
            symbol.setBackground(box(PANEL, 14));
            pad(symbol, 9, 9);
            gap(venue, 12);
            LinearLayout body = add(venue, column(), 0, WRAP, 0);
            single(label(body, v.name(), 18, 650, FG, 0));
            label(body, v.area(), 13, 450, MUTED, 6);
            if (a.location != null) label(body, near(v), 12, 550, GOLD, 4);
            action(
                    venue,
                    v.name() + ", pilih film",
                    () -> {
                        a.preferred = v.id();
                        a.go(MOVIES);
                    });
            add(line, link("Rute ↗", GOLD, () -> a.directions(v)), 66, 48, 0)
                    .setContentDescription("Rute ke " + v.name());
            divider(col, 0);
        }
        label(col, "Lokasi bioskop hanya untuk simulasi.", 13, 450, MUTED, 14);
        space(content, 14);
        tabs();
    }

    void details() {
        Movie m = a.film;
        FrameLayout hero = add(content, new FrameLayout(ctx), MATCH, 365, 0);
        layer(hero, artwork(m.id()), MATCH, 320, Gravity.TOP, 0, 0);
        fade(hero, false, 126);
        fade(hero, true, 230);
        layer(hero, back(a::back), 44, 44, Gravity.TOP | Gravity.START, 20, 16);
        LinearLayout movie = layer(hero, row(), MATCH, 138, Gravity.BOTTOM, 0, 0);
        side(movie, 20);
        add(movie, crop(poster(m.id()), 10), 94, 136, 0);
        gap(movie, 16);
        LinearLayout body = add(movie, column(), 0, WRAP, 0);
        label(body, m.title(), 28, 720, FG, 0);
        label(body, m.genre(), 16, 450, FG, 8);
        LinearLayout col = section(content, 24);
        LinearLayout stats = block(col, row(), 0);
        add(stats, image(R.drawable.ic_star), 20, 20, 0);
        gap(stats, 8);
        add(stats, text(m.rating(), 16, 650, FG), 0, 30, 0);
        add(stats, icon(R.drawable.ic_clock, FG), 20, 20, 0);
        gap(stats, 8);
        add(stats, text(m.duration(), 16, 600, FG), 0, 30, 0);
        age(stats, m.age());
        divider(col, 20);
        label(col, "Sinopsis", 20, 650, FG, 22);
        label(col, m.story(), 16, 420, 0xffd8dae2, 12).setLineSpacing(dp(3), 1.12f);
        info(col, "Sutradara", m.director(), 26);
        info(col, "Pemeran", m.cast(), 18);
        space(content, 22);
        primary(bottom(), "Pilih jadwal", () -> a.chooseFilm(m, true));
    }

    void times() {
        top("Jadwal tayang");
        LinearLayout col = section(content, 6);
        LinearLayout card = block(col, row(), 0);
        add(card, crop(poster(a.film.id()), 8), 52, 76, 0);
        gap(card, 12);
        LinearLayout body = add(card, column(), 0, WRAP, 0);
        label(body, a.film.title(), 19, 650, FG, 0);
        label(body, a.film.duration() + "    •    " + a.film.age(), 14, 450, MUTED, 8);
        add(
                card,
                link(
                        "Ganti film",
                        GOLD,
                        () -> {
                            a.root(MOVIES);
                        }),
                WRAP,
                44,
                0);
        divider(col, 16);
        LocalDate today = a.api.now().atZone(WIB).toLocalDate();
        if (a.day == null || a.day.isBefore(today)) {
            a.day = today;
            for (Show s : a.catalog.shows())
                if (s.film().equals(a.film.id())
                        && s.start().isAfter(a.api.now().plusSeconds(300))) {
                    a.day = s.day();
                    break;
                }
        }
        LinearLayout month = block(col, row(), 19);
        add(
                month,
                text(a.day.format(DateTimeFormatter.ofPattern("MMMM yyyy", ID)), 19, 650, FG),
                0,
                WRAP,
                0);
        add(month, text("Jakarta  ·  WIB", 13, 500, MUTED), WRAP, WRAP, 0);
        LinearLayout dates = block(col, row(), 16);
        for (int i = 0; i < 6; i++) {
            LocalDate day = today.plusDays(i);
            boolean selected = a.day.equals(day);
            if (i > 0) gap(dates, 8);
            LinearLayout chip = add(dates, column(), 0, 72, 0);
            chip.setGravity(Gravity.CENTER);
            chip.setBackground(box(selected ? GOLD : PANEL, 15));
            String dow = day.format(DateTimeFormatter.ofPattern("EEE", ID));
            center(chip, dow, 12, 600, selected ? INK : MUTED, 0);
            center(chip, String.valueOf(day.getDayOfMonth()), 20, 700, selected ? INK : FG, 6);
            action(
                    chip,
                    day.format(DateTimeFormatter.ofPattern("EEEE d MMMM", ID)),
                    () -> {
                        a.day = day;
                        a.show = null;
                        a.render();
                    });
            chip.setSelected(selected);
            boolean any = false;
            for (Show s : a.catalog.shows())
                if (a.catalog.available(s, a.film.id(), day, a.api.now())) {
                    any = true;
                    break;
                }
            enable(chip, any);
        }
        List<Venue> venues = new ArrayList<>(a.catalog.venues());
        venues.sort(Comparator.comparing(v -> !v.id().equals(a.preferred)));
        for (Venue v : venues) {
            LinearLayout head = block(col, row(), 22);
            add(head, text(v.name(), 19, 650, FG), 0, WRAP, 0);
            add(head, text(near(v), 13, 450, MUTED), WRAP, WRAP, 0);
            LinearLayout meta = block(col, row(), 5);
            add(meta, text("Sofa Duo   ·   2D", 14, 450, MUTED), 0, WRAP, 0);
            add(meta, text(money(a.catalog.price()) + " / sofa", 13, 500, FG), WRAP, WRAP, 0);
            LinearLayout slots = block(col, row(), 12);
            int count = 0;
            for (Show slot : a.catalog.shows()) {
                if (!slot.cinema().equals(v.id())
                        || !a.catalog.available(slot, a.film.id(), a.day, a.api.now())) continue;
                if (count++ > 0) gap(slots, 10);
                boolean selected = slot.equals(a.show);
                TextView chip =
                        add(slots, text(slot.time(), 14, 680, selected ? INK : FG), 0, 46, 0);
                chip.setGravity(Gravity.CENTER);
                chip.setBackground(stroke(selected ? GOLD : PANEL, 12, selected ? GOLD : LINE));
                action(
                        chip,
                        v.name() + " " + slot.time(),
                        () -> {
                            a.show = slot;
                            a.sofa = "";
                            a.key = "";
                            a.render();
                        });
                chip.setSelected(selected);
            }
            if (count == 0) label(slots, "Tidak ada jadwal tersisa", 14, 450, MUTED, 0);
        }
        space(content, 12);
        TextView next = primary(bottom(), "Pilih kursi", () -> a.go(SEATS));
        enable(next, a.catalog.available(a.show, a.film.id(), a.day, a.api.now()));
    }
}
