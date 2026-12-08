package com.figurinhasfaceis.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;

class Ui {
    static final int DARK = 0xFF0B5D4E;
    static final int TEAL = 0xFF128C7E;
    static final int TEAL_LIGHT = 0xFF1FA88C;
    static final int SAVE = 0xFF1DB880;
    static final int WA = 0xFF25D366;
    static final int PINK = 0xFFFF4F7B;
    static final int ORANGE = 0xFFFF8A3D;
    static final int BG = 0xFFF5F7F6;
    static final int BORDER = 0xFFE2E8E5;
    static final int SEG_BG = 0xFFE8EDEB;
    static final int TEXT = 0xFF1B2421;
    static final int MUTED = 0xFF6B7672;

    // Estilo "Colou": creme, contorno preto grosso e sombra dura
    static final int INK = 0xFF141414;
    static final int CREAM = 0xFFFAF6EE;
    static final int CYAN = 0xFF7FE3F2;
    static final int GREEN_POP = 0xFF3DDC78;
    static final int BEIGE = 0xFFF3EAD9;
    static final int LAVENDER = 0xFFDCD6F7;
    static final int YELLOW = 0xFFFFE066;

    static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    static final Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD);

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable round(int color, float radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusPx);
        return g;
    }

    static GradientDrawable stroked(Context c, int color, int stroke, float radiusDp) {
        GradientDrawable g = round(color, dp(c, radiusDp));
        g.setStroke(dp(c, 1), stroke);
        return g;
    }

    static GradientDrawable gradient(int c1, int c2, float radiusPx) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        g.setCornerRadius(radiusPx);
        return g;
    }

    static final int SHADOW_DP = 4;

    /** Fundo "adesivo": cor + contorno preto + sombra preta deslocada. */
    static android.graphics.drawable.LayerDrawable brutalBg(Context c, Drawable face, float radiusDp, int shadowDp) {
        GradientDrawable sh = round(INK, dp(c, radiusDp));
        if (face instanceof GradientDrawable) {
            ((GradientDrawable) face).setCornerRadius(dp(c, radiusDp));
            ((GradientDrawable) face).setStroke(dp(c, 2.5f), INK);
        }
        android.graphics.drawable.LayerDrawable ld = new android.graphics.drawable.LayerDrawable(new Drawable[]{sh, face});
        int s = dp(c, shadowDp);
        ld.setLayerInset(0, s, s, 0, 0);
        ld.setLayerInset(1, 0, 0, s, s);
        return ld;
    }

    static void brutal(View v, int color, float radiusDp, int shadowDp) {
        brutal(v, round(color, 0), radiusDp, shadowDp);
    }

    static void brutal(View v, Drawable face, float radiusDp, int shadowDp) {
        Context c = v.getContext();
        Object old = v.getTag(R.id.brutal_shadow);
        int prev = old instanceof Integer ? (Integer) old : 0;
        int s = dp(c, shadowDp);
        v.setBackground(brutalBg(c, face, radiusDp, shadowDp));
        v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight() - prev + s, v.getPaddingBottom() - prev + s);
        v.setTag(R.id.brutal_shadow, s);
    }

    static LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    static LinearLayout.LayoutParams margins(LinearLayout.LayoutParams p, Context c, int l, int t, int r, int b) {
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }

    static Drawable icon(Context c, int res, int color, int sizeDp) {
        Drawable d = c.getDrawable(res).mutate();
        d.setTint(color);
        int s = dp(c, sizeDp);
        d.setBounds(0, 0, s, s);
        return d;
    }

    static ImageView iconView(Context c, int res, int color, int sizeDp) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        if (color != 0) iv.setImageTintList(ColorStateList.valueOf(color));
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return iv;
    }

    /** Ícone clicável redondo (barra de cima). */
    static ImageView iconButton(Context c, int res, int color) {
        ImageView iv = iconView(c, res, color, 44);
        int p = dp(c, 10);
        iv.setPadding(p, p, p, p);
        iv.setClickable(true);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(Color.TRANSPARENT);
        iv.setBackground(g);
        Anim.press(iv);
        return iv;
    }

    static TextView text(Context c, String s, float size, int weight, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(weight == 2 ? BOLD : weight == 1 ? MEDIUM : Typeface.DEFAULT);
        return t;
    }

    /** Botão grande colorido com ícone e, se quiser, uma linha pequena embaixo. */
    static LinearLayout button(Context c, int iconRes, String title, String sub, int color) {
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setPadding(dp(c, 16), dp(c, sub == null ? 14 : 10), dp(c, 16), dp(c, sub == null ? 14 : 9));
        brutal(col, color, 16, SHADOW_DP);
        col.setClickable(true);
        LinearLayout row = row(c);
        row.setGravity(Gravity.CENTER);
        if (iconRes != 0) {
            ImageView iv = iconView(c, iconRes, INK, 22);
            LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) iv.getLayoutParams();
            p.rightMargin = dp(c, 10);
            row.addView(iv, p);
        }
        TextView t = text(c, title, 17, 2, INK);
        t.setTag("title");
        row.addView(t);
        col.addView(row);
        if (sub != null) {
            TextView s = text(c, sub, 12, 1, 0xCC141414);
            s.setTag("sub");
            s.setGravity(Gravity.CENTER);
            col.addView(s);
        }
        Anim.press(col);
        return col;
    }

    /** Chip com ícone que pode ficar marcado. */
    static TextView chip(Context c, int iconRes, String text) {
        TextView t = text(c, text, 14, 1, TEXT);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 14), dp(c, 9), dp(c, 14), dp(c, 9));
        t.setCompoundDrawablePadding(dp(c, 6));
        t.setTag(iconRes);
        t.setClickable(true);
        setChipSelected(t, false);
        Anim.press(t);
        return t;
    }

    static void setChipSelected(TextView t, boolean sel) {
        Context c = t.getContext();
        brutal(t, sel ? BEIGE : Color.WHITE, 14, sel ? 1 : 3);
        t.setTextColor(INK);
        t.setTypeface(sel ? BOLD : MEDIUM);
        Object tag = t.getTag();
        if (tag instanceof Integer && (Integer) tag != 0)
            t.setCompoundDrawables(icon(c, (Integer) tag, INK, 17), null, null, null);
    }

    /** Opção de grade (efeitos, formatos): retângulo com borda. */
    static TextView option(Context c, String text) {
        TextView t = text(c, text, 15, 1, TEXT);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 10), dp(c, 13), dp(c, 10), dp(c, 13));
        t.setClickable(true);
        setOptionSelected(t, false);
        Anim.press(t);
        return t;
    }

    static void setOptionSelected(TextView t, boolean sel) {
        Context c = t.getContext();
        brutal(t, sel ? CYAN : Color.WHITE, 12, sel ? 1 : 3);
        t.setTextColor(INK);
        t.setTypeface(sel ? BOLD : MEDIUM);
    }

    static void tintSeek(SeekBar sb) {
        sb.setProgressTintList(ColorStateList.valueOf(INK));
        sb.setThumbTintList(ColorStateList.valueOf(INK));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(0xFFBDB6A8));
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static void addWeighted(LinearLayout row, View v, int marginDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        p.rightMargin = dp(row.getContext(), marginDp);
        row.addView(v, p);
    }

    static void addH(LinearLayout row, View v, int marginDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.rightMargin = dp(row.getContext(), marginDp);
        row.addView(v, p);
    }

    static View spacer(Context c) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1));
        return v;
    }

    /** Janela de espera com texto que pode mudar. */
    static class Waiting {
        final AlertDialog dialog;
        final TextView msg;

        Waiting(Activity a, String text) {
            LinearLayout l = row(a);
            int p = dp(a, 22);
            l.setPadding(p, p, p, p);
            ProgressBar pb = new ProgressBar(a);
            pb.setIndeterminateTintList(ColorStateList.valueOf(INK));
            l.addView(pb);
            msg = text(a, text, 16, 0, TEXT);
            msg.setPadding(dp(a, 16), 0, 0, 0);
            l.addView(msg);
            dialog = new AlertDialog.Builder(a).setView(l).setCancelable(false).create();
            if (dialog.getWindow() != null)
                dialog.getWindow().setBackgroundDrawable(dialogBg(a));
            dialog.show();
        }

        void set(String s) { msg.setText(s); }
        void dismiss() { try { dialog.dismiss(); } catch (Exception ignored) { } }
    }

    static Drawable dialogBg(Context c) {
        android.graphics.drawable.InsetDrawable in = new android.graphics.drawable.InsetDrawable(
                brutalBg(c, round(CREAM, 0), 22, 5), dp(c, 18));
        return in;
    }

    static void alert(Activity a, String title, String msg) {
        AlertDialog d = new AlertDialog.Builder(a).setTitle(title).setMessage(msg).setPositiveButton("OK", null).create();
        if (d.getWindow() != null) d.getWindow().setBackgroundDrawable(dialogBg(a));
        d.show();
    }

    static AlertDialog.Builder dialog(Activity a) {
        return new AlertDialog.Builder(a);
    }

    static AlertDialog show(AlertDialog.Builder b) {
        AlertDialog d = b.create();
        if (d.getWindow() != null) d.getWindow().setBackgroundDrawable(dialogBg(b.getContext()));
        d.show();
        return d;
    }
}
