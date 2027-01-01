package com.pijar.cinema;

import static com.pijar.cinema.domain.Cinema.*;

import static org.junit.Assert.*;

import com.pijar.cinema.domain.Cinema.*;

import org.junit.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class CinemaTest {
    private final Show show =
            new Show("s", "elio", "kemang", 5, Instant.parse("2027-01-01T17:30:00Z"));

    @Test
    public void showsAlwaysUseJakartaTime() {
        assertEquals(LocalDate.of(2027, 1, 2), show.day());
        assertEquals("00.30", show.time());
        Catalog catalog = new Catalog(List.of(), List.of(), List.of(show), 140000, 6000);
        assertTrue(catalog.available(show, "elio", show.day(), show.start().minusSeconds(301)));
        assertFalse(catalog.available(show, "elio", show.day(), show.start().minusSeconds(300)));
        assertFalse(catalog.available(show, "f1", show.day(), show.start().minusSeconds(310)));
    }

    @Test
    public void onePricePerSofa() {
        assertEquals("C3, C4", seats("C3"));
        assertEquals("F7, F8", seats("F7"));
        assertThrows(IllegalArgumentException.class, () -> seats("C4"));
        Order order = new Order("id", show, "C3", 140000, 6000, "PAID", null, "DEBIT", "PJRTEST");
        assertEquals("Rp146.000", money(order.total()));
        assertTrue(order.qr().startsWith("PIJAR:DEMO:"));
        assertFalse(order.active(show.start()));
    }

    @Test
    public void pendingOrdersCannotProduceQr() {
        Instant until = show.start().minusSeconds(600);
        Order order = new Order("id", show, "C3", 140000, 6000, "HELD", until, "", "");
        assertTrue(order.active(until.minusSeconds(1)));
        assertFalse(order.active(until));
        assertThrows(IllegalStateException.class, order::qr);
    }
}
