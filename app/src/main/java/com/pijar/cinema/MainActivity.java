package com.pijar.cinema;

import static com.pijar.cinema.MainActivity.Page.*;
import static com.pijar.cinema.Ui.*;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.pijar.cinema.data.Account;
import com.pijar.cinema.data.PijarApi;
import com.pijar.cinema.domain.Cinema.*;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.List;
import java.util.UUID;

public final class MainActivity extends AppCompatActivity {
    enum Page {
        HOME,
        MOVIES,
        CINEMAS,
        DETAILS,
        TIMES,
        SEATS,
        CHECKOUT,
        SUCCESS,
        TICKET,
        TICKETS,
        LOGIN,
        REGISTER,
        PROFILE
    }

    private final ArrayDeque<Page> stack = new ArrayDeque<>();
    final Handler handler = new Handler(Looper.getMainLooper());
    final Account account = new Account();
    final PijarApi api = new PijarApi(account);
    LinearLayout content, footer;
    ScrollView scroll;
    Ui ui;
    private Browse browse;
    private BookingViews booking;
    private AccountViews accounts;
    Catalog catalog;
    Movie film;
    Show show;
    String sofa = "", preferred = "", method = "SALDO", key = "";
    LocalDate day;
    Order order;
    Location location;
    Page page = HOME, afterLogin = HOME;
    boolean busy;
    int generation;
    private CancellationTokenSource locationToken;
    private final ActivityResultLauncher<String> permission =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    allowed -> {
                        if (allowed) locate();
                        else ui.toast("Tanpa izin lokasi, semua bioskop tetap bisa dipilih.");
                    });

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_main);
        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(
                root,
                (v, insets) -> {
                    Insets i =
                            insets.getInsets(
                                    WindowInsetsCompat.Type.systemBars()
                                            | WindowInsetsCompat.Type.displayCutout()
                                            | WindowInsetsCompat.Type.ime());
                    v.setPadding(i.left, i.top, i.right, i.bottom);
                    return insets;
                });
        content = findViewById(R.id.content);
        footer = findViewById(R.id.footer);
        scroll = findViewById(R.id.scroll);
        ui = new Ui(this);
        browse = new Browse(this);
        booking = new BookingViews(this);
        accounts = new AccountViews(this);
        getOnBackPressedDispatcher()
                .addCallback(
                        this,
                        new OnBackPressedCallback(true) {
                            @Override
                            public void handleOnBackPressed() {
                                back();
                            }
                        });
        load(state);
    }

    private void load(Bundle state) {
        reset();
        ui.space(content, 0);
        ui.resource(content, R.drawable.brand, MATCH, 52, 0);
        ui.center(content, "Memuat jadwal…", 14, 500, MUTED, 18);
        ui.space(content, 0);
        api.catalog(
                data -> {
                    catalog = data;
                    film = data.movie(state == null ? "f1" : state.getString("film"));
                    if (state != null) {
                        show = data.find(state.getString("show"));
                        sofa = state.getString("sofa", "");
                        key = state.getString("key", "");
                        preferred = state.getString("venue", "");
                        if (state.containsKey("day")) day = LocalDate.parse(state.getString("day"));
                        Page previous = Page.valueOf(state.getString("page", "HOME"));
                        afterLogin = Page.valueOf(state.getString("after", "HOME"));
                        if (List.of(CHECKOUT, TICKET, SUCCESS, TICKETS).contains(previous))
                            previous = account.user() == null ? HOME : TICKETS;
                        if (previous == SEATS && show == null) previous = TIMES;
                        if (previous == PROFILE && account.user() == null) previous = HOME;
                        if ((previous == LOGIN || previous == REGISTER) && account.user() != null)
                            previous = afterLogin == CHECKOUT ? TICKETS : afterLogin;
                        if (previous == SEATS) stack.push(TIMES);
                        if ((previous == LOGIN || previous == REGISTER)
                                && afterLogin == CHECKOUT
                                && show != null) stack.push(SEATS);
                        page = previous;
                    }
                    render();
                },
                e -> {
                    reset();
                    error(e.message(), () -> load(state));
                });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("page", page.name());
        out.putString("after", afterLogin.name());
        if (film != null) out.putString("film", film.id());
        if (show != null) out.putString("show", show.id());
        if (day != null) out.putString("day", day.toString());
        out.putString("venue", preferred);
        out.putString("sofa", sofa);
        out.putString("key", key);
    }

    void error(String message, Runnable retry) {
        ui.center(content, message, 16, 550, FG, 60);
        ui.block(ui.section(content, 20), ui.button("Coba lagi", GOLD, INK, retry), 0);
    }

    void reset() {
        generation++;
        api.disconnect();
        handler.removeCallbacksAndMessages(null);
        busy = false;
        content.removeAllViews();
        footer.removeAllViews();
        content.setGravity(android.view.Gravity.START | android.view.Gravity.TOP);
        scroll.scrollTo(0, 0);
    }

    void render() {
        reset();
        getSystemService(InputMethodManager.class)
                .hideSoftInputFromWindow(content.getWindowToken(), 0);
        switch (page) {
            case HOME -> browse.home();
            case MOVIES -> browse.movies();
            case CINEMAS -> browse.cinemas();
            case DETAILS -> browse.details();
            case TIMES -> browse.times();
            case SEATS -> booking.seats();
            case CHECKOUT -> booking.checkout();
            case SUCCESS -> booking.success();
            case TICKET -> booking.ticket();
            case TICKETS -> booking.tickets();
            case LOGIN, REGISTER -> accounts.form(page == REGISTER);
            case PROFILE -> accounts.profile();
        }
        scroll.post(() -> scroll.scrollTo(0, 0));
    }

    void go(Page next) {
        if (busy) return;
        if (next != page) stack.push(page);
        page = next;
        render();
    }

    void root(Page next) {
        if (busy) return;
        stack.clear();
        if (next != TICKET && next != SUCCESS) order = null;
        show = null;
        sofa = "";
        key = "";
        preferred = "";
        day = null;
        page = next;
        render();
    }

    void back() {
        if (busy) return;
        if (catalog == null) {
            finish();
            return;
        }
        if (page == CHECKOUT) {
            cancel();
            return;
        }
        if (page == SUCCESS) {
            root(HOME);
            return;
        }
        if (page == TICKET) {
            root(TICKETS);
            return;
        }
        if (!stack.isEmpty()) {
            page = stack.pop();
            render();
        } else if (page != HOME) root(HOME);
        else finish();
    }

    void authenticate(Page target) {
        if (account.user() != null) {
            if (target == CHECKOUT) reserve();
            else if (target == TICKETS) root(TICKETS);
            else go(target);
        } else {
            afterLogin = target;
            go(LOGIN);
        }
    }

    void signedIn() {
        busy = false;
        if (afterLogin == CHECKOUT && show != null && !sofa.isEmpty()) {
            if (!stack.isEmpty() && stack.peek() == SEATS) stack.pop();
            page = SEATS;
            render();
            reserve();
        } else root(afterLogin == CHECKOUT ? TICKETS : afterLogin);
    }

    void reserve() {
        if (busy || sofa.isEmpty() || show == null) return;
        busy = true;
        if (key.isEmpty()) key = UUID.randomUUID().toString();
        booking.waiting();
        api.reserve(
                show.id(),
                sofa,
                key,
                held -> {
                    busy = false;
                    order = held;
                    method = "SALDO";
                    key = "";
                    go(held.paid() ? SUCCESS : CHECKOUT);
                },
                e -> {
                    busy = false;
                    if (e.status() == 401) {
                        account.signOut(this);
                        authenticate(CHECKOUT);
                        return;
                    }
                    if (e.status() == 409 || e.status() == 410) {
                        key = "";
                        sofa = "";
                    }
                    if (e.status() == 409) {
                        // Recover a pending hold, including after a lost reservation response.
                        busy = true;
                        api.tickets(
                                list -> {
                                    busy = false;
                                    for (Order item : list)
                                        if (!item.paid() && item.active(api.now())) {
                                            root(TICKETS);
                                            ui.toast("Ada pesanan yang belum selesai.");
                                            return;
                                        }
                                    render();
                                    ui.toast(e.message());
                                },
                                failure -> {
                                    busy = false;
                                    render();
                                    ui.toast(e.message());
                                });
                        return;
                    }
                    if (e.status() == 410) {
                        page = TIMES;
                        stack.clear();
                    }
                    render();
                    ui.toast(e.message());
                });
    }

    void cancel() {
        busy = true;
        api.cancel(
                order.id(),
                () -> {
                    busy = false;
                    order = null;
                    key = "";
                    if (!stack.isEmpty() && stack.peek() == SEATS) {
                        page = stack.pop();
                        render();
                    } else root(TICKETS);
                },
                e -> {
                    busy = false;
                    ui.toast(e.message());
                    root(TICKETS);
                });
    }

    void chooseFilm(Movie movie, boolean direct) {
        film = movie;
        show = null;
        day = null;
        sofa = "";
        key = "";
        go(direct ? TIMES : DETAILS);
    }

    void locate() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION);
            return;
        }
        if (locationToken != null) locationToken.cancel();
        locationToken = new CancellationTokenSource();
        ui.toast("Mencari lokasi sekitar…");
        LocationServices.getFusedLocationProviderClient(this)
                .getCurrentLocation(
                        Priority.PRIORITY_BALANCED_POWER_ACCURACY, locationToken.getToken())
                .addOnCompleteListener(
                        this,
                        result -> {
                            if (result.isSuccessful() && result.getResult() != null) {
                                location = result.getResult();
                                if (page == CINEMAS) render();
                                else root(CINEMAS);
                            } else ui.toast("Lokasi belum tersedia. Pilih bioskop dari daftar.");
                        });
    }

    void directions(Venue venue) {
        Uri uri =
                Uri.parse("https://www.google.com/maps/dir/")
                        .buildUpon()
                        .appendQueryParameter("api", "1")
                        .appendQueryParameter("destination", venue.lat() + "," + venue.lng())
                        .build();
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (android.content.ActivityNotFoundException e) {
            ui.toast("Google Maps atau browser belum tersedia.");
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        api.disconnect();
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        if (!busy && catalog != null && (page == SEATS || page == TICKETS || page == TIMES))
            render();
    }

    @Override
    protected void onDestroy() {
        api.close();
        handler.removeCallbacksAndMessages(null);
        if (locationToken != null) locationToken.cancel();
        super.onDestroy();
    }
}
