package com.pijar.cinema;

import static com.pijar.cinema.MainActivity.Page.*;

import android.graphics.Color;
import android.text.InputType;
import android.util.Patterns;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;

import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.NoCredentialException;

import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.*;

final class AccountViews extends Screen {
    private TextView feedback, submit;
    private EditText email, password, name;

    AccountViews(MainActivity a) {
        super(a);
    }

    void form(boolean register) {
        FrameLayout header =
                add(content, new FrameLayout(ctx), MATCH, width() < 360 ? 130 : 153, 0);
        ImageView art =
                layer(
                        header,
                        crop(register ? R.drawable.header_signup : R.drawable.header_signin, 0),
                        MATCH,
                        MATCH,
                        Gravity.CENTER,
                        0,
                        0);
        art.setContentDescription("Pijar");
        layer(header, back(a::back), 44, 44, Gravity.START | Gravity.TOP, 20, 16);
        LinearLayout col = section(content, 0);
        label(col, register ? "Buat akun" : "Selamat datang", 30, 740, FG, 0);
        label(
                col,
                register
                        ? "Simpan tiketmu dalam satu akun."
                        : "Masuk untuk mengakses pesanan dan tiketmu.",
                16,
                440,
                MUTED,
                10);
        LinearLayout google = add(col, row(), MATCH, 52, 24);
        google.setGravity(Gravity.CENTER);
        google.setBackground(box(Color.WHITE, 27));
        add(google, image(R.drawable.google), 22, 22, 0);
        gap(google, 12);
        add(google, text("Lanjutkan dengan Google", 14, 550, 0xff1f1f1f), WRAP, WRAP, 0);
        action(
                google,
                "Lanjutkan dengan Google",
                () -> {
                    if (!a.busy) authenticate(a.account.google(a), true);
                });
        LinearLayout breakLine = block(col, row(), 20);
        add(breakLine, new View(ctx), 0, 1, 0).setBackgroundColor(LINE);
        gap(breakLine, 14);
        add(breakLine, text("atau pakai email", 14, 450, MUTED), WRAP, WRAP, 0);
        gap(breakLine, 14);
        add(breakLine, new View(ctx), 0, 1, 0).setBackgroundColor(LINE);
        if (register)
            name =
                    field(
                            col,
                            "Nama lengkap",
                            "Nama kamu",
                            R.drawable.ic_person,
                            InputType.TYPE_CLASS_TEXT
                                    | InputType.TYPE_TEXT_VARIATION_PERSON_NAME
                                    | InputType.TYPE_TEXT_FLAG_CAP_WORDS,
                            View.AUTOFILL_HINT_NAME);
        email =
                field(
                        col,
                        "Email",
                        "nama@email.com",
                        R.drawable.ic_email,
                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                        View.AUTOFILL_HINT_EMAIL_ADDRESS);
        password =
                field(
                        col,
                        "Kata sandi",
                        register ? "Minimal 6 karakter" : "Kata sandi",
                        R.drawable.ic_lock,
                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD,
                        register ? "newPassword" : View.AUTOFILL_HINT_PASSWORD);
        feedback = center(col, "", 14, 500, ERROR, 10);
        feedback.setMinHeight(dp(22));
        submit =
                block(
                        col,
                        button(register ? "Daftar" : "Masuk", GOLD, INK, () -> send(register)),
                        10);
        password.setImeOptions(EditorInfo.IME_ACTION_DONE);
        password.setOnEditorActionListener(
                (v, action, ev) -> {
                    if (action != EditorInfo.IME_ACTION_DONE) return false;
                    send(register);
                    return true;
                });
        LinearLayout switcher = block(col, row(), 15);
        switcher.setGravity(Gravity.CENTER);
        add(
                switcher,
                text(register ? "Sudah punya akun?" : "Belum punya akun?", 14, 450, MUTED),
                WRAP,
                WRAP,
                0);
        gap(switcher, 8);
        add(
                switcher,
                link(
                        register ? "Masuk" : "Daftar",
                        GOLD,
                        () -> {
                            if (a.busy) return;
                            String value = email.getText().toString();
                            a.page = register ? LOGIN : REGISTER;
                            a.render();
                            email.setText(value);
                        }),
                WRAP,
                48,
                0);
        space(content, 16);
    }

    private EditText field(
            LinearLayout parent, String title, String hint, int icon, int type, String autofill) {
        TextView label = label(parent, title, 14, 620, FG, 19);
        LinearLayout line =
                (LinearLayout) LayoutInflater.from(ctx).inflate(R.layout.field, parent, false);
        block(parent, line, 8);
        line.setBackground(stroke(PANEL, 16, LINE));
        ((ImageView) line.findViewById(R.id.symbol)).setImageResource(icon);
        EditText edit = line.findViewById(R.id.input);
        edit.setId(View.generateViewId());
        label.setLabelFor(edit.getId());
        edit.setHint(hint);
        edit.setInputType(type);
        edit.setTypeface(font);
        edit.setAutofillHints(autofill);
        edit.setOnFocusChangeListener(
                (v, focus) -> line.setBackground(stroke(PANEL, 16, focus ? GOLD : LINE)));
        if (icon == R.drawable.ic_lock) {
            ImageButton eye = line.findViewById(R.id.toggle);
            eye.setVisibility(View.VISIBLE);
            eye.setImageResource(R.drawable.ic_eye);
            eye.setContentDescription("Tampilkan kata sandi");
            eye.setOnClickListener(
                    v -> {
                        boolean visible = !eye.isSelected();
                        eye.setSelected(visible);
                        edit.setInputType(
                                visible
                                        ? InputType.TYPE_CLASS_TEXT
                                                | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                                        : type);
                        edit.setTypeface(font);
                        edit.setSelection(edit.getText().length());
                        eye.setContentDescription(
                                visible ? "Sembunyikan kata sandi" : "Tampilkan kata sandi");
                        eye.setAlpha(visible ? .55f : 1f);
                    });
        }
        return edit;
    }

    private void send(boolean register) {
        if (a.busy) return;
        String display = register ? name.getText().toString().trim() : "";
        String address = email.getText().toString().trim(), pass = password.getText().toString();
        if (register && (display.isEmpty() || display.length() > 80)) {
            name.requestFocus();
            feedback.setText("Isi nama lengkap hingga 80 karakter.");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(address).matches()) {
            email.requestFocus();
            feedback.setText("Masukkan email yang valid.");
            return;
        }
        if (pass.length() < 6) {
            password.requestFocus();
            feedback.setText("Kata sandi minimal 6 karakter.");
            return;
        }
        authenticate(
                register
                        ? a.account.register(display, address, pass)
                        : a.account.signIn(address, pass),
                false);
    }

    private void authenticate(Task<AuthResult> task, boolean google) {
        a.busy = true;
        enable(submit, false);
        feedback.setTextColor(MUTED);
        feedback.setText("Menghubungkan akun…");
        int version = a.generation;
        task.addOnCompleteListener(
                result -> {
                    if (a.isDestroyed() || a.generation != version) return;
                    a.busy = false;
                    if (result.isSuccessful()) {
                        password.setText("");
                        a.signedIn();
                        return;
                    }
                    enable(submit, true);
                    feedback.setTextColor(ERROR);
                    Exception e = result.getException();
                    if (e instanceof GetCredentialCancellationException) feedback.setText("");
                    else if (e instanceof NoCredentialException)
                        feedback.setText("Tambahkan akun Google di perangkat ini dulu.");
                    else if (e instanceof FirebaseNetworkException)
                        feedback.setText("Periksa internet dan coba lagi.");
                    else if (e instanceof FirebaseTooManyRequestsException)
                        feedback.setText("Terlalu banyak percobaan. Coba lagi nanti.");
                    else if (e instanceof FirebaseAuthUserCollisionException)
                        feedback.setText("Email ini sudah terdaftar. Silakan masuk.");
                    else if (e instanceof FirebaseAuthWeakPasswordException)
                        feedback.setText("Pilih kata sandi yang lebih kuat.");
                    else
                        feedback.setText(
                                google
                                        ? "Google belum bisa terhubung. Coba lagi atau gunakan"
                                              + " email."
                                        : "Email atau kata sandi tidak sesuai.");
                });
    }

    void profile() {
        top("Akunku");
        LinearLayout col = section(content, 24);
        LinearLayout card = block(col, column(), 0);
        card.setBackground(box(GOLD, 22));
        LinearLayout head = block(section(card, 20), row(), 0);
        ImageView logo = add(head, image(R.drawable.brand), 96, 36, 0);
        logo.setBackground(box(BG, 12));
        pad(logo, 6, 5);
        gap(head, 0);
        add(head, text("ANGGOTA", 13, 650, INK), WRAP, WRAP, 0).setLetterSpacing(.10f);
        LinearLayout info = block(section(card, 28), row(), 0);
        TextView av = avatar();
        av.setTextColor(GOLD);
        av.setBackground(box(BG, 32));
        av.setOnClickListener(null);
        av.setClickable(false);
        add(info, av, 58, 58, 0);
        gap(info, 16);
        LinearLayout who = add(info, column(), 0, WRAP, 0);
        single(label(who, a.account.name(), 20, 650, INK, 0));
        label(who, a.account.user().getEmail(), 14, 480, INK, 8);
        perforation(card, 0x89101114, 16);
        LinearLayout method = block(section(card, 8), row(), 0);
        add(method, text("Masuk dengan", 14, 480, INK), 0, WRAP, 0);
        add(method, text(a.account.googleUser() ? "Google" : "Email", 14, 680, INK), WRAP, WRAP, 0);
        space(card, 21);
        label(col, "Aktivitas", 20, 650, FG, 36);
        LinearLayout list = block(col, column(), 18);
        list.setBackground(box(PANEL, 18));
        entry(
                list,
                R.drawable.ic_ticket,
                "Tiketku",
                "Tiket aktif dan riwayat",
                () -> a.root(TICKETS));
        divider(list, 0);
        entry(
                list,
                R.drawable.ic_movie,
                "Cari film",
                "Lihat film yang sedang tayang",
                () -> a.root(MOVIES));
        space(col, 62);
        block(
                col,
                button(
                        "Keluar akun",
                        SOFT,
                        FG,
                        () -> {
                            a.account.signOut(ctx);
                            a.order = null;
                            a.afterLogin = HOME;
                            a.root(HOME);
                        }),
                0);
        space(col, 20);
    }

    private void entry(LinearLayout list, int icon, String title, String detail, Runnable task) {
        LinearLayout row = block(list, row(), 0);
        pad(row, 16, 18);
        add(row, icon(icon, FG), 24, 24, 0);
        gap(row, 16);
        LinearLayout body = add(row, column(), 0, WRAP, 0);
        label(body, title, 16, 630, FG, 0);
        label(body, detail, 14, 450, MUTED, 7);
        add(row, text("›", 24, 500, MUTED), WRAP, WRAP, 0);
        action(row, title, task);
    }
}
