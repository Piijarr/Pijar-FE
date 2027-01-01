package com.pijar.cinema.domain;

import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public final class Cinema {
    private Cinema() {}

    public static final Locale ID = Locale.forLanguageTag("id-ID");
    public static final ZoneId WIB = ZoneId.of("Asia/Jakarta");

    public static String money(int amount) {
        return "Rp" + NumberFormat.getIntegerInstance(ID).format(amount);
    }

    public static String date(Instant at, String format) {
        return DateTimeFormatter.ofPattern(format, ID).withZone(WIB).format(at);
    }

    public static String seats(String sofa) {
        if (!sofa.matches("[A-F][1357]"))
            throw new IllegalArgumentException("Nomor sofa tidak valid");
        return sofa + ", " + sofa.charAt(0) + (sofa.charAt(1) - '0' + 1);
    }

    public record Movie(
            String id,
            String title,
            String genre,
            String duration,
            String age,
            String rating,
            String story,
            String director,
            String cast) {}

    public record Venue(String id, String name, String area, double lat, double lng) {}

    public record Show(String id, String film, String cinema, int studio, Instant start) {
        public LocalDate day() {
            return start.atZone(WIB).toLocalDate();
        }

        public String time() {
            return date(start, "HH.mm");
        }
    }

    public record Order(
            String id,
            Show show,
            String sofa,
            int price,
            int fee,
            String status,
            Instant expires,
            String method,
            String code) {
        public boolean paid() {
            return status.equals("PAID");
        }

        public boolean active(Instant now) {
            return show.start.isAfter(now) && (paid() || (expires != null && expires.isAfter(now)));
        }

        public int total() {
            return price + fee;
        }

        public String qr() {
            if (!paid() || code.isEmpty())
                throw new IllegalStateException("Tiket belum diterbitkan");
            return "PIJAR:DEMO:" + code;
        }
    }

    public record Catalog(
            List<Movie> movies, List<Venue> venues, List<Show> shows, int price, int fee) {
        public Movie movie(String id) {
            for (Movie movie : movies) if (movie.id.equals(id)) return movie;
            return movies.get(0);
        }

        public Venue venue(String id) {
            for (Venue venue : venues) if (venue.id.equals(id)) return venue;
            return venues.get(0);
        }

        public Show find(String id) {
            for (Show show : shows) if (show.id.equals(id)) return show;
            return null;
        }

        public boolean available(Show show, String film, LocalDate day, Instant now) {
            return show != null
                    && show.film.equals(film)
                    && show.day().equals(day)
                    && show.start.isAfter(now.plusSeconds(300));
        }
    }
}
