package com.pijar.cinema;

import static android.view.ViewGroup.LayoutParams.*;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;

import androidx.core.widget.TextViewCompat;

class Ui {
    static final int BG = 0xff101114,
            PANEL = 0xff1c1e23,
            SOFT = 0xff272930,
            LINE = 0xff343740,
            INK = 0xff101114,
            MUTED = 0xffaeb2bd,
            FG = 0xfff9fafc,
            GOLD = 0xffffda35,
            ERROR = 0xffffa2a2;
    static final int MATCH = MATCH_PARENT, WRAP = WRAP_CONTENT;
    final Context ctx;
    final Typeface font;

    Ui(Context context) {
        ctx = context;
        font = ctx.getResources().getFont(R.font.inter);
    }

    int dp(float n) {
        return Math.round(n * ctx.getResources().getDisplayMetrics().density);
    }

    int size(int v) {
        return v < 0 ? v : dp(v);
    }

    void pad(View v, int x, int y) {
        v.setPadding(dp(x), dp(y), dp(x), dp(y));
    }

    void side(View v, int x) {
        v.setPadding(dp(x), v.getPaddingTop(), dp(x), v.getPaddingBottom());
    }

    GradientDrawable box(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    GradientDrawable stroke(int color, int radius, int line) {
        GradientDrawable d = box(color, radius);
        d.setStroke(dp(1), line);
        return d;
    }

    <V extends View> V add(LinearLayout parent, V child, int width, int height, int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size(width), size(height));
        lp.topMargin = dp(top);
        if (width == 0) lp.weight = 1;
        if (height == 0) lp.weight = 1;
        parent.addView(child, lp);
        return child;
    }

    <V extends View> V block(LinearLayout parent, V child, int top) {
        return add(parent, child, MATCH, WRAP, top);
    }

    <V extends View> V layer(FrameLayout parent, V child, int w, int h, int gravity, int x, int y) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(size(w), size(h), gravity);
        if ((gravity & Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK) == Gravity.END)
            lp.setMarginEnd(dp(x));
        else lp.setMarginStart(dp(x));
        if ((gravity & Gravity.VERTICAL_GRAVITY_MASK) == Gravity.BOTTOM) lp.bottomMargin = dp(y);
        else lp.topMargin = dp(y);
        parent.addView(child, lp);
        return child;
    }

    LinearLayout column() {
        LinearLayout v = new LinearLayout(ctx);
        v.setOrientation(LinearLayout.VERTICAL);
        return v;
    }

    LinearLayout row() {
        LinearLayout v = new LinearLayout(ctx);
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }

    LinearLayout section(LinearLayout parent, int top) {
        LinearLayout v = block(parent, column(), top);
        side(v, 20);
        return v;
    }

    void gap(LinearLayout row, int width) {
        add(row, new Space(ctx), width, 1, 0);
    }

    void space(LinearLayout col, int height) {
        add(col, new Space(ctx), 1, height, 0);
    }

    void divider(LinearLayout col, int top) {
        add(col, new View(ctx), MATCH, 1, top).setBackgroundColor(LINE);
    }

    TextView text(String value, float sp, int weight, int color) {
        TextView v = new TextView(ctx);
        v.setText(value);
        v.setTextSize(sp);
        v.setIncludeFontPadding(false);
        v.setTypeface(font);
        v.setFontVariationSettings("'wght' " + weight);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setLetterSpacing(sp >= 26 ? -.042f : sp >= 17 ? -.022f : -.008f);
        v.setLineSpacing(0, 1.16f);
        return v;
    }

    TextView label(LinearLayout col, String value, int sp, int weight, int color, int top) {
        return block(col, text(value, sp, weight, color), top);
    }

    TextView center(LinearLayout col, String value, int sp, int weight, int color, int top) {
        TextView v = label(col, value, sp, weight, color, top);
        v.setGravity(Gravity.CENTER);
        return v;
    }

    TextView single(TextView v) {
        v.setSingleLine(true);
        v.setEllipsize(TextUtils.TruncateAt.END);
        return v;
    }

    TextView fit(TextView v, int min, int max) {
        v.setMaxLines(1);
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                v, min, max, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        return v;
    }

    ImageView image(int res) {
        ImageView v = new ImageView(ctx);
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        v.setImageResource(res);
        return v;
    }

    ImageView crop(int res, int radius) {
        ImageView v = image(res);
        v.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (radius > 0) {
            v.setBackground(box(PANEL, radius));
            v.setClipToOutline(true);
        }
        return v;
    }

    ImageView artwork(String film) {
        ImageView v = crop(art(film), 0);
        if (film.equals("f1")) return v;
        v.setScaleType(ImageView.ScaleType.MATRIX);
        v.addOnLayoutChangeListener(
                (view, l, t, r, b, oldL, oldT, oldR, oldB) -> {
                    float width = v.getDrawable().getIntrinsicWidth(),
                            height = v.getDrawable().getIntrinsicHeight();
                    float scale = Math.max((r - l) / width, (b - t) / height);
                    Matrix matrix = new Matrix();
                    matrix.setScale(scale, scale);
                    float focus =
                            film.equals("superman") ? .13f : film.equals("badguys") ? .46f : .35f;
                    matrix.postTranslate(
                            (r - l - width * scale) / 2, (b - t - height * scale) * focus);
                    v.setImageMatrix(matrix);
                });
        return v;
    }

    ImageView icon(int res, int color) {
        ImageView v = image(res);
        v.setImageTintList(ColorStateList.valueOf(color));
        return v;
    }

    void action(View view, String desc, Runnable task) {
        if (desc != null) view.setContentDescription(desc);
        view.setFocusable(true);
        view.setForeground(
                new RippleDrawable(
                        ColorStateList.valueOf(0x33aaaaaa),
                        null,
                        view.getBackground() == null
                                ? box(Color.WHITE, 12)
                                : view.getBackground().getConstantState().newDrawable()));
        view.setOnClickListener(v -> task.run());
    }

    TextView button(String name, int bg, int fg, Runnable task) {
        TextView v = text(name, 16, 700, fg);
        v.setGravity(Gravity.CENTER);
        v.setMinHeight(dp(54));
        v.setBackground(box(bg, 16));
        pad(v, 10, 9);
        action(v, null, task);
        return v;
    }

    TextView primary(LinearLayout parent, String name, Runnable task) {
        return block(parent, button(name, GOLD, INK, task), 0);
    }

    TextView link(String name, int color, Runnable task) {
        TextView v = text(name, 14, 650, color);
        v.setGravity(Gravity.CENTER);
        v.setMinHeight(dp(44));
        action(v, null, task);
        return v;
    }

    void enable(View v, boolean enabled) {
        v.setEnabled(enabled);
        v.setAlpha(enabled ? 1f : .46f);
    }

    ImageView back(Runnable task) {
        ImageView v = icon(R.drawable.ic_back, FG);
        pad(v, 10, 10);
        v.setBackground(box(0xeb23252b, 24));
        action(v, "Kembali", task);
        return v;
    }

    void top(LinearLayout parent, String title, Runnable back) {
        FrameLayout bar = add(parent, new FrameLayout(ctx), MATCH, 68, 0);
        TextView name = layer(bar, text(title, 20, 650, FG), MATCH, 48, Gravity.CENTER, 0, 0);
        name.setGravity(Gravity.CENTER);
        pad(name, 66, 0);
        fit(name, 16, 20);
        layer(bar, back(back), 44, 44, Gravity.START | Gravity.CENTER_VERTICAL, 20, 0);
    }

    void fade(FrameLayout frame, boolean bottom, int height) {
        View v =
                layer(
                        frame,
                        new View(ctx),
                        MATCH,
                        height,
                        bottom ? Gravity.BOTTOM : Gravity.TOP,
                        0,
                        0);
        v.setBackground(
                new GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        bottom
                                ? new int[] {0x00101114, 0xc0101114, BG}
                                : new int[] {0xc0101114, 0x00101114}));
    }

    void resource(LinearLayout col, int res, int width, int height, int top) {
        add(col, image(res), width, height, top);
    }

    static int poster(String id) {
        return switch (id) {
            case "elio" -> R.drawable.elio;
            case "lilo" -> R.drawable.lilo;
            case "superman" -> R.drawable.superman;
            case "badguys" -> R.drawable.badguys;
            case "ballerina" -> R.drawable.ballerina;
            default -> R.drawable.f1;
        };
    }

    static int art(String id) {
        return switch (id) {
            case "elio" -> R.drawable.art_elio;
            case "lilo" -> R.drawable.art_lilo;
            case "superman" -> R.drawable.art_superman;
            case "badguys" -> R.drawable.art_badguys;
            case "ballerina" -> R.drawable.ballerina;
            default -> R.drawable.art_f1;
        };
    }

    void perforation(LinearLayout card, int color, int top) {
        View tear =
                new View(ctx) {
                    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

                    @Override
                    protected void onDraw(Canvas canvas) {
                        int mid = getHeight() / 2;
                        paint.setColor(BG);
                        paint.setStyle(Paint.Style.FILL);
                        canvas.drawCircle(0, mid, dp(10), paint);
                        canvas.drawCircle(getWidth(), mid, dp(10), paint);
                        paint.setColor(color);
                        paint.setStrokeWidth(dp(1));
                        for (int x = dp(18); x < getWidth() - dp(16); x += dp(10))
                            canvas.drawLine(x, mid, x + dp(6), mid, paint);
                    }
                };
        add(card, tear, MATCH, 22, top);
    }

    void toast(String message) {
        Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show();
    }
}
