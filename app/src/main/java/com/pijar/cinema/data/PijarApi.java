package com.pijar.cinema.data;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import com.google.firebase.auth.FirebaseUser;
import com.pijar.cinema.BuildConfig;
import com.pijar.cinema.domain.Cinema.*;

import io.socket.client.IO;
import io.socket.client.Socket;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public final class PijarApi {
    public record Failure(int status, String message) {}

    private interface Decoder<T> {
        T decode(JSONObject body) throws JSONException;
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private final OkHttpClient http =
            new OkHttpClient.Builder().callTimeout(22, TimeUnit.SECONDS).build();
    private final Account account;
    private volatile long serverTime;
    private Socket socket;
    private volatile boolean closed;

    public PijarApi(Account account) {
        this.account = account;
    }

    public Instant now() {
        long offset = serverTime;
        return offset == 0
                ? Instant.now()
                : Instant.ofEpochMilli(offset + SystemClock.elapsedRealtime());
    }

    private static Show show(JSONObject item, String id) throws JSONException {
        return new Show(
                item.getString(id),
                item.getString("film"),
                item.getString("cinema"),
                item.getInt("studio"),
                Instant.parse(item.getString("startsAt")));
    }

    private static Order order(JSONObject item) throws JSONException {
        return new Order(
                item.getString("id"),
                show(item, "show"),
                item.getString("sofa"),
                item.getInt("price"),
                item.getInt("fee"),
                item.getString("status"),
                item.isNull("expiresAt") ? null : Instant.parse(item.getString("expiresAt")),
                item.optString("method", ""),
                item.isNull("code") ? "" : item.getString("code"));
    }

    public void catalog(Consumer<Catalog> ok, Consumer<Failure> fail) {
        request(
                "GET",
                "/catalog",
                null,
                false,
                data -> {
                    List<Movie> movies = new ArrayList<>();
                    List<Venue> venues = new ArrayList<>();
                    List<Show> shows = new ArrayList<>();
                    JSONArray films = data.getJSONArray("movies"),
                            cinemas = data.getJSONArray("cinemas"),
                            slots = data.getJSONArray("shows");
                    for (int i = 0; i < films.length(); i++) {
                        JSONObject f = films.getJSONObject(i);
                        movies.add(
                                new Movie(
                                        f.getString("id"),
                                        f.getString("movie"),
                                        f.getString("genre"),
                                        f.getString("duration"),
                                        f.getString("age"),
                                        f.getString("rating"),
                                        f.getString("story"),
                                        f.getString("director"),
                                        f.getString("cast")));
                    }
                    for (int i = 0; i < cinemas.length(); i++) {
                        JSONObject v = cinemas.getJSONObject(i);
                        venues.add(
                                new Venue(
                                        v.getString("id"),
                                        v.getString("name"),
                                        v.getString("area"),
                                        v.getDouble("lat"),
                                        v.getDouble("lng")));
                    }
                    for (int i = 0; i < slots.length(); i++)
                        shows.add(show(slots.getJSONObject(i), "id"));
                    if (movies.isEmpty() || venues.isEmpty())
                        throw new JSONException("Empty catalog");
                    return new Catalog(
                            movies, venues, shows, data.getInt("price"), data.getInt("fee"));
                },
                ok,
                fail);
    }

    public void seats(String show, Consumer<Set<String>> ok, Consumer<Failure> fail) {
        request(
                "GET",
                "/shows/" + show + "/seats",
                null,
                false,
                data -> {
                    Set<String> occupied = new HashSet<>();
                    JSONArray seats = data.getJSONArray("occupied");
                    for (int i = 0; i < seats.length(); i++) occupied.add(seats.getString(i));
                    return occupied;
                },
                ok,
                fail);
    }

    public void tickets(Consumer<List<Order>> ok, Consumer<Failure> fail) {
        request(
                "GET",
                "/tickets",
                null,
                true,
                data -> {
                    List<Order> result = new ArrayList<>();
                    JSONArray list = data.getJSONArray("tickets");
                    for (int i = 0; i < list.length(); i++)
                        result.add(order(list.getJSONObject(i)));
                    return result;
                },
                ok,
                fail);
    }

    public void reserve(
            String show, String sofa, String key, Consumer<Order> ok, Consumer<Failure> fail) {
        request(
                "POST",
                "/bookings",
                new JSONObject(Map.of("show", show, "sofa", sofa, "key", key)),
                true,
                PijarApi::order,
                ok,
                fail);
    }

    public void cancel(String id, Runnable ok, Consumer<Failure> fail) {
        request("DELETE", "/bookings/" + id, null, true, data -> true, ignored -> ok.run(), fail);
    }

    public void pay(String id, String method, Consumer<Order> ok, Consumer<Failure> fail) {
        request(
                "POST",
                "/bookings/" + id + "/simulate",
                new JSONObject(Map.of("method", method)),
                true,
                PijarApi::order,
                ok,
                fail);
    }

    public void listen(String show, Runnable refresh) {
        disconnect();
        IO.Options options =
                IO.Options.builder()
                        .setTransports(new String[] {"websocket"})
                        .setForceNew(true)
                        .setQuery("show=" + show)
                        .build();
        Socket current = IO.socket(java.net.URI.create(BuildConfig.API), options);
        socket = current;
        current.on(
                "seats:changed",
                args ->
                        main.post(
                                () -> {
                                    if (current == socket && !closed) refresh.run();
                                }));
        current.connect();
    }

    public void disconnect() {
        if (socket != null) {
            socket.off();
            socket.disconnect();
            socket = null;
        }
    }

    public void close() {
        closed = true;
        disconnect();
        http.dispatcher().cancelAll();
        main.removeCallbacksAndMessages(null);
    }

    private <T> void request(
            String method,
            String path,
            JSONObject payload,
            boolean authenticated,
            Decoder<T> decode,
            Consumer<T> ok,
            Consumer<Failure> fail) {
        Request.Builder builder =
                new Request.Builder()
                        .url(BuildConfig.API + "/api/v1" + path)
                        .method(
                                method,
                                payload == null
                                        ? null
                                        : RequestBody.create(
                                                payload.toString(),
                                                MediaType.get("application/json")));
        FirebaseUser user = authenticated ? account.user() : null;
        Consumer<String> run =
                token -> {
                    if (closed) return;
                    if (token != null) builder.header("Authorization", "Bearer " + token);
                    http.newCall(builder.build())
                            .enqueue(
                                    new Callback() {
                                        private void failure(int code, String message) {
                                            main.post(
                                                    () -> {
                                                        if (!closed)
                                                            fail.accept(new Failure(code, message));
                                                    });
                                        }

                                        @Override
                                        public void onFailure(Call call, IOException e) {
                                            failure(
                                                    0,
                                                    "Tidak terhubung. Periksa internet dan coba"
                                                            + " lagi.");
                                        }

                                        @Override
                                        public void onResponse(Call call, Response response) {
                                            try (response) {
                                                JSONObject data =
                                                        new JSONObject(response.body().string());
                                                if (!response.isSuccessful()) {
                                                    failure(
                                                            response.code(),
                                                            data.optString(
                                                                    "error", "Permintaan gagal."));
                                                    return;
                                                }
                                                if (data.has("now"))
                                                    serverTime =
                                                            Instant.parse(data.getString("now"))
                                                                            .toEpochMilli()
                                                                    - SystemClock.elapsedRealtime();
                                                T result = decode.decode(data);
                                                main.post(
                                                        () -> {
                                                            if (!closed
                                                                    && (!authenticated
                                                                            || account.user()
                                                                                    == user))
                                                                ok.accept(result);
                                                        });
                                            } catch (Exception error) {
                                                failure(0, "Data belum bisa dimuat. Coba lagi.");
                                            }
                                        }
                                    });
                };
        if (!authenticated) run.accept(null);
        else if (user == null) fail.accept(new Failure(401, "Masuk untuk melanjutkan."));
        else
            user.getIdToken(false)
                    .addOnCompleteListener(
                            task -> {
                                if (closed || account.user() != user) return;
                                if (task.isSuccessful()) run.accept(task.getResult().getToken());
                                else fail.accept(new Failure(401, "Sesi berakhir. Masuk lagi."));
                            });
    }
}
