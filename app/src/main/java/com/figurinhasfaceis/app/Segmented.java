package com.figurinhasfaceis.app;

import android.content.Context;
import android.view.Gravity;
import android.view.animation.OvershootInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Duas (ou mais) pílulas lado a lado; a escolhida fica colorida e dá um pulinho. */
class Segmented extends LinearLayout {
    interface OnPick { void pick(int i); }

    private final TextView[] opts;
    private final int[] icons;
    private final String[] labels;
    private final int selColor;
    private int selected;
    private OnPick listener;

    Segmented(Context c, String[] labels, int[] icons, int selected) {
        this(c, labels, icons, selected, Ui.GREEN_POP);
    }

    Segmented(Context c, String[] labels, int[] icons, int selected, int selColor) {
        super(c);
        setOrientation(HORIZONTAL);
        this.icons = icons;
        this.labels = labels.clone();
        this.selected = selected;
        this.selColor = selColor;
        opts = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            TextView t = Ui.text(c, labels[i], 14, 2, Ui.INK);
            t.setGravity(Gravity.CENTER);
            t.setPadding(Ui.dp(c, 8), Ui.dp(c, 10), Ui.dp(c, 8), Ui.dp(c, 10));
            t.setCompoundDrawablePadding(Ui.dp(c, 6));
            int idx = i;
            t.setOnClickListener(v -> setSelected(idx, true));
            Anim.press(t);
            Ui.addWeighted(this, t, i < labels.length - 1 ? 10 : 0);
            opts[i] = t;
        }
        paint();
    }

    void setOnPick(OnPick l) { listener = l; }

    void setLabel(int i, String s) { labels[i] = s; paint(); }

    void setSelected(int i, boolean user) {
        boolean changed = i != selected;
        selected = i;
        paint();
        if (changed) {
            TextView t = opts[i];
            t.setScaleX(0.9f);
            t.setScaleY(0.9f);
            t.animate().scaleX(1f).scaleY(1f).setDuration(380).setInterpolator(new OvershootInterpolator(3f)).start();
        }
        if (user && changed && listener != null) listener.pick(i);
    }

    private void paint() {
        for (int i = 0; i < opts.length; i++) {
            boolean s = i == selected;
            Ui.brutal(opts[i], s ? selColor : 0xFFFFFFFF, 14, s ? 2 : 3);
            if (icons != null && icons[i] != 0) {
                android.text.SpannableString sp = new android.text.SpannableString("  " + labels[i]);
                android.graphics.drawable.Drawable d = Ui.icon(getContext(), icons[i], Ui.INK, 17);
                int align = android.os.Build.VERSION.SDK_INT >= 29 ? android.text.style.DynamicDrawableSpan.ALIGN_CENTER
                        : android.text.style.DynamicDrawableSpan.ALIGN_BASELINE;
                sp.setSpan(new android.text.style.ImageSpan(d, align), 0, 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                opts[i].setText(sp);
            } else opts[i].setText(labels[i]);
        }
    }
}
