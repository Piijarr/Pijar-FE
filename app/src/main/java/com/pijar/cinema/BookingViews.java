package com.pijar.cinema;

import static com.pijar.cinema.MainActivity.Page.*;
import static com.pijar.cinema.domain.Cinema.*;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.*;
import android.widget.*;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.pijar.cinema.domain.Cinema.*;

import java.time.Duration;
import java.util.*;

final class BookingViews extends Screen {
    private static final int FREE = 0xff555964, TAKEN = 0xff2c2e35;
    private TextView selection, priceLabel, continueButton, notice;
    private final Map<String, FrameLayout> cells = new LinkedHashMap<>();
    private Set<String> occupied = Set.of();
    private boolean ready;
    private int requestNo;

    BookingViews(MainActivity a) {
        super(a);
    }

    void seats() {
        top("Pilih kursi");
        ready = false;
        cells.clear();
        occupied = Set.of();
        int version = a.generation;
        center(content, a.film.title(), 28, 720, FG, 10);
        center(
                content,
                a.catalog.venue(a.show.cinema()).name()
                        + "   •   "
                        + date(a.show.start(), "EEE, d MMM   •   HH.mm"),
                14,
                450,
                0xffd6d7df,
                10);
        int projection = Math.min(94, Math.round(width() * .23f));
        add(content, image(R.drawable.projection), MATCH, projection, 16);
        LinearLayout grid = section(content, 0);
        side(grid, 12);
        for (char r = 'A'; r <= 'F'; r++) {
            LinearLayout line = add(grid, row(), MATCH, 52, 0);
            rowLabel(line, r);
            for (int n = 1; n <= 7; n += 2) {
                String key = "" + r + n;
                FrameLayout cell = add(line, new FrameLayout(ctx), 0, 52, 0);
                cells.put(key, cell);
                action(
                        cell,
                        com.pijar.cinema.domain.Cinema.seats(key),
                        () -> {
                            if (a.busy || !ready) return;
                            if (occupied.contains(key)) {
                                notice.setTextColor(ERROR);
                                notice.setText("Sofa sudah terisi. Pilih sofa lain.");
                                return;
                            }
                            a.sofa = a.sofa.equals(key) ? "" : key;
                            a.key = "";
                            paintSeats();
                        });
            }
            rowLabel(line, r);
        }
        LinearLayout legend = block(section(content, 16), row(), 0);
        legend.setGravity(Gravity.CENTER);
        legend(legend, FREE, "Tersedia");
        gap(legend, width() < 360 ? 14 : 26);
        legend(legend, GOLD, "Dipilih");
        gap(legend, width() < 360 ? 14 : 26);
        legend(legend, TAKEN, "Terisi");
        notice = center(content, "Memuat kursi…", 14, 450, MUTED, 16);
        pad(notice, 16, 4);
        space(content, 12);
        LinearLayout b = bottom();
        divider(b, 0);
        LinearLayout line = add(b, row(), MATCH, 60, 0);
        add(line, icon(R.drawable.ic_sofa, FG), 24, 24, 0);
        gap(line, 10);
        selection = add(line, text("", 16, 650, FG), 0, WRAP, 0);
        priceLabel = add(line, text("", 18, 700, FG), WRAP, WRAP, 0);
        continueButton = primary(b, "Periksa pesanan", () -> a.authenticate(CHECKOUT));
        paintSeats();
        refresh(version);
        a.api.listen(a.show.id(), () -> refresh(version));
        a.handler.postDelayed(
                new Runnable() {
                    @Override
                    public void run() {
                        if (a.generation != version) return;
                        refresh(version);
                        a.handler.postDelayed(this, 20000);
                    }
                },
                20000);
    }

    private void rowLabel(LinearLayout line, char r) {
        TextView v = add(line, text(String.valueOf(r), 14, 600, MUTED), 21, 44, 0);
        v.setGravity(Gravity.CENTER);
    }

    private void legend(LinearLayout line, int color, String description) {
        add(line, new View(ctx), 15, 15, 0).setBackground(box(color, 4));
        gap(line, 7);
        add(line, text(description, 13, 480, 0xffd6d7df), WRAP, 24, 0);
    }

    private void refresh(int version) {
        if (a.busy) return;
        int n = ++requestNo;
        a.api.seats(
                a.show.id(),
                taken -> {
                    if (version != a.generation || n != requestNo || a.busy) return;
                    if (ready && occupied.equals(taken)) return;
                    boolean lost = !a.sofa.isEmpty() && taken.contains(a.sofa);
                    if (lost) {
                        a.sofa = "";
                        a.key = "";
                    }
                    ready = true;
                    occupied = taken;
                    paintSeats();
                    if (lost) {
                        notice.setText("Sofa sudah terisi. Pilih sofa lain.");
                        notice.setTextColor(ERROR);
                    }
                },
                err -> {
                    if (version != a.generation || n != requestNo || a.busy) return;
                    ready = false;
                    paintSeats();
                    notice.setTextColor(ERROR);
                    notice.setText(
                            err.status() == 410
                                    ? "Jadwal ditutup. Kembali untuk memilih jam lain."
                                    : "Gagal memuat. Ketuk untuk mencoba lagi.");
                    notice.setOnClickListener(
                            v -> {
                                if (err.status() == 410) a.back();
                                else refresh(version);
                            });
                });
    }

    private void paintSeats() {
        if (ready) {
            notice.setText("Satu sofa untuk dua orang.");
            notice.setTextColor(MUTED);
            notice.setOnClickListener(null);
        }
        for (Map.Entry<String, FrameLayout> e : cells.entrySet()) {
            String key = e.getKey();
            FrameLayout cell = e.getValue();
            cell.removeAllViews();
            boolean taken = occupied.contains(key);
            boolean selected = key.equals(a.sofa) && !taken;
            int color = selected ? GOLD : taken ? TAKEN : FREE;
            int fg = selected ? INK : taken ? 0xff8a8e97 : FG;
            int w = Math.min(72, (width() - 66) / 4 - 9);
            layer(cell, new View(ctx), w - 10, 8, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0, 6)
                    .setBackground(box(color, 3));
            layer(cell, new View(ctx), w, 28, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0, 10)
                    .setBackground(box(color, 5));
            LinearLayout sofa =
                    layer(cell, row(), w - 8, 35, Gravity.CENTER_HORIZONTAL | Gravity.TOP, 0, 5);
            sofa.setBackground(stroke(color, 10, BG));
            for (int i = 0; i < 2; i++) {
                if (i == 1) add(sofa, new View(ctx), 1, 27, 0).setBackgroundColor(0x4f101114);
                TextView num =
                        add(
                                sofa,
                                text(
                                        taken ? "×" : String.valueOf(key.charAt(1) - '0' + i),
                                        14,
                                        650,
                                        fg),
                                0,
                                MATCH,
                                0);
                num.setGravity(Gravity.CENTER);
            }
            cell.setSelected(selected);
            cell.setAlpha(ready ? 1f : .4f);
            cell.setContentDescription(
                    com.pijar.cinema.domain.Cinema.seats(key)
                            + (taken ? ", terisi" : selected ? ", dipilih" : ", tersedia"));
        }
        selection.setText(
                a.sofa.isEmpty() ? "Pilih sofa" : com.pijar.cinema.domain.Cinema.seats(a.sofa));
        priceLabel.setText(money(a.catalog.price()));
        enable(continueButton, ready && !a.sofa.isEmpty() && !a.busy);
    }

    void waiting() {
        enable(continueButton, false);
        continueButton.setText("Memesan sofa…");
    }

    private void summary(LinearLayout card, Order order, boolean change) {
        Movie movie = a.catalog.movie(order.show().film());
        LinearLayout line = block(card, row(), 0);
        add(line, crop(poster(movie.id()), 9), 64, 92, 0);
        gap(line, 14);
        LinearLayout text = add(line, column(), 0, WRAP, 0);
        label(text, movie.title(), 19, 680, FG, 0);
        label(text, a.catalog.venue(order.show().cinema()).name(), 16, 550, FG, 9);
        label(text, "Studio " + order.show().studio() + "   •   Sofa Duo", 13, 450, MUTED, 6);
        if (change) add(line, link("Ubah", GOLD, a::cancel), 50, 48, 0);
    }

    private void amount(LinearLayout col, String title, String value, boolean total, int top) {
        LinearLayout line = block(col, row(), top);
        add(line, text(title, 16, total ? 680 : 450, total ? FG : 0xffd3d5db), 0, WRAP, 0);
        add(line, text(value, total ? 20 : 16, 650, total ? GOLD : FG), WRAP, WRAP, 0);
    }

    void checkout() {
        Order o = a.order;
        top("Periksa pesanan");
        LinearLayout col = section(content, 8);
        LinearLayout card = block(col, column(), 0);
        card.setBackground(box(PANEL, 20));
        pad(card, 16, 16);
        summary(card, o, true);
        divider(card, 14);
        LinearLayout when = block(card, row(), 13);
        add(when, text(date(o.show().start(), "EEE, d MMM    HH.mm"), 14, 600, FG), 0, WRAP, 0);
        add(when, icon(R.drawable.ic_sofa, FG), 20, 20, 0);
        gap(when, 7);
        add(when, text(com.pijar.cinema.domain.Cinema.seats(o.sofa()), 14, 650, FG), WRAP, WRAP, 0);
        label(col, "Rincian harga", 20, 650, FG, 25);
        amount(col, "Sofa Duo  ×  1", money(o.price()), false, 19);
        amount(col, "Biaya layanan", money(o.fee()), false, 14);
        divider(col, 16);
        amount(col, "Total bayar", money(o.total()), true, 17);
        label(col, "Metode pembayaran", 20, 650, FG, 26);
        method(col, "SALDO", R.drawable.ic_wallet, "Saldo Pijar", "Saldo contoh Rp250.000");
        method(col, "DEBIT", R.drawable.ic_card, "Kartu debit", "Kartu contoh  ••••  4242");
        space(content, 14);
        LinearLayout b = bottom();
        TextView timer = center(b, "", 13, 550, MUTED, 0);
        space(b, 12);
        TextView pay = primary(b, "Bayar simulasi   ·   " + money(o.total()), () -> pay(o));
        int version = a.generation;
        a.handler.post(
                new Runnable() {
                    @Override
                    public void run() {
                        if (version != a.generation) return;
                        long sec =
                                Math.max(
                                        0, Duration.between(a.api.now(), o.expires()).getSeconds());
                        timer.setText(
                                String.format(
                                        ID,
                                        "Tanpa uang asli   •   Sisa waktu %02d:%02d",
                                        sec / 60,
                                        sec % 60));
                        if (sec == 0 && !a.busy) {
                            enable(pay, false);
                            toast("Waktu habis. Pilih sofa lagi.");
                            a.root(TICKETS);
                            return;
                        }
                        a.handler.postDelayed(this, 1000);
                    }
                });
    }

    private void method(LinearLayout col, String value, int icon, String title, String detail) {
        boolean selected = value.equals(a.method);
        LinearLayout line = block(col, row(), 12);
        line.setBackground(box(PANEL, 16));
        pad(line, 16, 13);
        add(line, icon(icon, FG), 23, 23, 0);
        gap(line, 14);
        LinearLayout body = add(line, column(), 0, WRAP, 0);
        label(body, title, 16, 650, FG, 0);
        label(body, detail, 13, 450, MUTED, 5);
        FrameLayout radio = add(line, new FrameLayout(ctx), 22, 22, 0);
        radio.setBackground(stroke(PANEL, 15, selected ? GOLD : MUTED));
        if (selected)
            layer(radio, new View(ctx), 12, 12, Gravity.CENTER, 0, 0).setBackground(box(GOLD, 10));
        line.setSelected(selected);
        action(
                line,
                title,
                () -> {
                    if (!a.busy) {
                        int y = a.scroll.getScrollY();
                        a.method = value;
                        a.render();
                        a.scroll.post(() -> a.scroll.scrollTo(0, y));
                    }
                });
    }

    private void pay(Order o) {
        if (a.busy) return;
        a.busy = true;
        a.api.pay(
                o.id(),
                a.method,
                order -> {
                    a.busy = false;
                    a.order = order;
                    a.go(SUCCESS);
                },
                err -> {
                    a.busy = false;
                    toast(err.message());
                    if (err.status() == 410 || err.status() == 401) a.root(TICKETS);
                });
    }

    void success() {
        Order o = a.order;
        resource(content, R.drawable.brand, MATCH, 38, 22);
        space(content, 0);
        add(content, image(R.drawable.confirmation), MATCH, 196, 0);
        center(content, "Pembayaran berhasil", 27, 720, FG, 15);
        center(content, "Tiket simulasi untuk dua orang sudah siap.", 15, 450, MUTED, 14);
        space(content, 0);
        LinearLayout card = block(section(content, 24), column(), 0);
        card.setBackground(box(PANEL, 20));
        LinearLayout amount = block(section(card, 20), row(), 0);
        LinearLayout copy = add(amount, column(), 0, WRAP, 0);
        label(copy, "Total simulasi", 14, 450, MUTED, 0);
        label(copy, money(o.total()), 30, 740, FG, 8);
        add(amount, image(R.drawable.ic_pijar), 36, 36, 0);
        perforation(card, 0xff7b7e87, 9);
        LinearLayout line = block(section(card, 15), row(), 0);
        add(line, text("Metode", 14, 450, MUTED), 0, WRAP, 0);
        add(
                line,
                text("SALDO".equals(o.method()) ? "Saldo Pijar" : "Kartu debit", 16, 650, FG),
                WRAP,
                WRAP,
                0);
        space(card, 24);
        space(content, 0);
        space(content, 12);
        LinearLayout b = bottom();
        primary(b, "Buka e-tiket", () -> a.go(TICKET));
        block(b, link("Kembali ke beranda", FG, () -> a.root(HOME)), 10);
    }

    private void field(LinearLayout row, String label, String value) {
        LinearLayout col = add(row, column(), 0, WRAP, 0);
        label(col, label, 14, 450, 0xff626671, 0);
        label(col, value, 16, 700, INK, 6);
    }

    void ticket() {
        Order o = a.order;
        Movie f = a.catalog.movie(o.show().film());
        top("E-tiket");
        LinearLayout card = block(section(content, 12), column(), 0);
        card.setBackground(box(Color.WHITE, 22));
        card.setClipToOutline(true);
        FrameLayout banner = add(card, new FrameLayout(ctx), MATCH, 166, 0);
        layer(
                banner,
                f.id().equals("f1") ? crop(R.drawable.hero, 0) : artwork(f.id()),
                MATCH,
                MATCH,
                Gravity.CENTER,
                0,
                0);
        fade(banner, true, 140);
        layer(banner, image(R.drawable.ic_pijar), 30, 30, Gravity.START | Gravity.TOP, 18, 18);
        LinearLayout copy = layer(banner, column(), MATCH, WRAP, Gravity.BOTTOM, 0, 16);
        side(copy, 20);
        label(copy, f.title(), 26, 740, FG, 0);
        LinearLayout line = block(copy, row(), 7);
        add(line, text(a.catalog.venue(o.show().cinema()).name(), 15, 550, FG), 0, WRAP, 0);
        add(line, text("2 orang", 14, 600, FG), WRAP, WRAP, 0);
        LinearLayout fields = section(card, 24);
        LinearLayout date = block(fields, row(), 0);
        field(date, "Tanggal", date(o.show().start(), "EEE, d MMM yyyy"));
        field(date, "Jam tayang", o.show().time() + " WIB");
        LinearLayout seat = block(fields, row(), 20);
        field(seat, "Studio", "Studio " + o.show().studio());
        field(seat, "Kursi", com.pijar.cinema.domain.Cinema.seats(o.sofa()));
        perforation(card, 0xff9fa2ac, 18);
        ImageView qr = add(card, new ImageView(ctx), MATCH, 177, 10);
        qr.setScaleType(ImageView.ScaleType.FIT_CENTER);
        qr.setContentDescription("Kode QR tiket simulasi");
        try {
            BitMatrix m =
                    new QRCodeWriter()
                            .encode(
                                    o.qr(),
                                    BarcodeFormat.QR_CODE,
                                    512,
                                    512,
                                    Map.of(EncodeHintType.MARGIN, 4));
            Bitmap bitmap = Bitmap.createBitmap(m.getWidth(), m.getHeight(), Bitmap.Config.RGB_565);
            int[] pixels = new int[m.getWidth() * m.getHeight()];
            for (int y = 0; y < m.getHeight(); y++)
                for (int x = 0; x < m.getWidth(); x++)
                    pixels[y * m.getWidth() + x] = m.get(x, y) ? INK : Color.WHITE;
            bitmap.setPixels(pixels, 0, m.getWidth(), 0, 0, m.getWidth(), m.getHeight());
            qr.setImageBitmap(bitmap);
        } catch (Exception error) {
            qr.setVisibility(View.GONE);
            toast("Kode tiket tersedia dalam bentuk teks.");
        }
        center(card, o.code(), 16, 750, INK, 4).setLetterSpacing(.06f);
        center(card, "Tiket simulasi • Tidak berlaku di bioskop", 13, 500, 0xff595d67, 10);
        space(card, 22);
        space(content, 14);
        primary(bottom(), "Lihat tiketku", () -> a.root(TICKETS));
    }

    void tickets() {
        add(head("Tiketku"), avatar(), 44, 44, 0);
        tabs();
        int version = a.generation;
        TextView busy = center(content, "Memuat tiket…", 15, 450, MUTED, 50);
        a.api.tickets(
                list -> {
                    if (version != a.generation) return;
                    content.removeView(busy);
                    LinearLayout col = section(content, 22);
                    java.util.List<Order> upcoming = new ArrayList<>(), past = new ArrayList<>();
                    for (Order o : list)
                        if (o.active(a.api.now())) upcoming.add(o);
                        else if (o.paid()) past.add(o);
                    Collections.reverse(upcoming);
                    if (upcoming.isEmpty()) {
                        resource(col, R.drawable.ic_pijar, MATCH, 56, 50);
                        center(
                                col,
                                past.isEmpty() ? "Belum ada tiket" : "Belum ada jadwal baru",
                                23,
                                720,
                                FG,
                                20);
                        center(
                                col,
                                "Pilih film dan jadwal untuk mulai memesan.",
                                15,
                                450,
                                MUTED,
                                12);
                        space(col, 22);
                        primary(col, "Cari film", () -> a.root(MOVIES));
                    } else label(col, "Akan datang", 20, 650, FG, 0);
                    for (Order o : upcoming) ticketCard(col, o);
                    if (!past.isEmpty()) label(col, "Riwayat", 20, 650, FG, 30);
                    for (Order o : past) {
                        LinearLayout line = block(col, row(), 18);
                        Movie m = a.catalog.movie(o.show().film());
                        add(line, crop(poster(m.id()), 8), 54, 78, 0);
                        gap(line, 14);
                        LinearLayout info = add(line, column(), 0, WRAP, 0);
                        label(info, m.title(), 16, 650, FG, 0);
                        label(
                                info,
                                a.catalog.venue(o.show().cinema()).name()
                                        + "   •   "
                                        + date(o.show().start(), "d MMM yyyy"),
                                13,
                                450,
                                MUTED,
                                8);
                        action(
                                line,
                                m.title() + ", lihat tiket",
                                () -> {
                                    a.order = o;
                                    a.go(TICKET);
                                });
                    }
                    space(col, 20);
                },
                err -> {
                    if (version != a.generation) return;
                    content.removeView(busy);
                    if (err.status() == 401) {
                        a.account.signOut(a);
                        a.root(HOME);
                        a.authenticate(TICKETS);
                    } else a.error(err.message(), a::render);
                });
    }

    private void ticketCard(LinearLayout col, Order o) {
        LinearLayout card = block(col, column(), 16);
        card.setBackground(box(PANEL, 20));
        summary(section(card, 18), o, false);
        perforation(card, 0xff81848c, 9);
        LinearLayout body = section(card, 8);
        LinearLayout row = block(body, row(), 0);
        String[] labels = {"Tanggal", "Jam", "Kursi"};
        String[] values = {
            date(o.show().start(), "EEE, d MMM"),
            o.show().time(),
            com.pijar.cinema.domain.Cinema.seats(o.sofa())
        };
        for (int i = 0; i < 3; i++) {
            LinearLayout part = add(row, column(), 0, WRAP, 0);
            label(part, labels[i], 13, 450, MUTED, 0);
            fit(add(part, text(values[i], 15, 650, FG), MATCH, 23, 5), 12, 15);
        }
        space(body, 18);
        primary(
                body,
                o.paid() ? "Buka e-tiket" : "Lanjutkan pesanan",
                () -> {
                    a.order = o;
                    if (o.paid()) a.go(TICKET);
                    else if (o.active(a.api.now())) {
                        a.show = o.show();
                        a.sofa = o.sofa();
                        a.film = a.catalog.movie(a.show.film());
                        a.go(CHECKOUT);
                    } else {
                        toast("Waktu pemesanan habis.");
                        a.render();
                    }
                });
        space(body, 16);
    }
}
