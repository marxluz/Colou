package com.figurinhasfaceis.app;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Botões lado a lado com um "marcador" que desliza até a opção escolhida. */
class Segmented extends FrameLayout {
    interface OnPick { void pick(int i); }

    private final View indicator;
    private final LinearLayout row;
    private final TextView[] opts;
    private final int[] icons;
    private int selected;
    private boolean animating;
    private OnPick listener;

    Segmented(Context c, String[] labels, int[] icons, int selected) {
        super(c);
        this.icons = icons;
        this.selected = selected;
        int pad = Ui.dp(c, 4);
        setPadding(pad, pad, pad, pad);
        setBackground(Ui.round(Ui.SEG_BG, Ui.dp(c, 14)));
        indicator = new View(c);
        indicator.setBackground(Ui.round(Ui.DARK, Ui.dp(c, 11)));
        addView(indicator, new LayoutParams(0, 0));
        row = Ui.row(c);
        addView(row, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        opts = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            TextView t = Ui.text(c, labels[i], 14, 1, Ui.TEXT);
            t.setGravity(Gravity.CENTER);
            t.setPadding(Ui.dp(c, 8), Ui.dp(c, 9), Ui.dp(c, 8), Ui.dp(c, 9));
            t.setCompoundDrawablePadding(Ui.dp(c, 6));
            int idx = i;
            t.setOnClickListener(v -> setSelected(idx, true));
            Ui.addWeighted(row, t, 0);
            opts[i] = t;
        }
        paint();
    }

    void setOnPick(OnPick l) { listener = l; }

    private final java.util.Map<Integer, String> labels = new java.util.HashMap<>();

    void setLabel(int i, String s) { labels.put(i, s); paint(); }

    void setSelected(int i, boolean user) {
        boolean changed = i != selected;
        selected = i;
        paint();
        moveIndicator(true);
        if (user && changed && listener != null) listener.pick(i);
    }

    private void paint() {
        for (int i = 0; i < opts.length; i++) {
            boolean s = i == selected;
            opts[i].setTextColor(s ? Color.WHITE : Ui.TEXT);
            String label = labels.containsKey(i) ? labels.get(i) : opts[i].getText().toString().trim();
            labels.put(i, label);
            if (icons != null && icons[i] != 0) {
                android.text.SpannableString sp = new android.text.SpannableString("\u00A0 " + label);
                android.graphics.drawable.Drawable d = Ui.icon(getContext(), icons[i], s ? Color.WHITE : Ui.TEAL, 17);
                int align = android.os.Build.VERSION.SDK_INT >= 29 ? android.text.style.DynamicDrawableSpan.ALIGN_CENTER
                        : android.text.style.DynamicDrawableSpan.ALIGN_BASELINE;
                sp.setSpan(new android.text.style.ImageSpan(d, align), 0, 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                opts[i].setText(sp);
            } else opts[i].setText(label);
        }
    }

    private void moveIndicator(boolean animate) {
        if (opts[0].getWidth() == 0) return;
        float x = opts[selected].getLeft();
        if (animate) {
            animating = true;
            indicator.animate().translationX(x).setDuration(380).setInterpolator(new OvershootInterpolator(1.2f))
                    .withEndAction(() -> animating = false).start();
        }
        else indicator.setTranslationX(x);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        int w = opts[0].getWidth(), h = row.getHeight();
        if (w > 0) {
            int pl = getPaddingLeft(), pt = getPaddingTop();
            indicator.layout(pl, pt, pl + w, pt + h);
        }
        if (!animating) moveIndicator(false);
    }
}
