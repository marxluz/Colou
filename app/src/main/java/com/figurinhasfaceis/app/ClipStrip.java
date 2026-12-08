package com.figurinhasfaceis.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

/** Tira de quadros do vídeo com uma janela amarela para escolher o trecho. */
class ClipStrip extends View {
    interface Listener { void changing(int start, int dur); void changed(int start, int dur); }

    static final int MIN = 500;
    int total = 1000, start = 0, dur = 1000, max = 6000;
    Bitmap[] thumbs;
    Listener listener;
    private float playhead = -1;

    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG), fill = new Paint(Paint.ANTI_ALIAS_FLAG),
            bmp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final RectF track = new RectF();
    private final Path clipPath = new Path();
    private int drag; // 0 nada, 1 borda esquerda, 2 borda direita, 3 janela inteira
    private float downX;
    private int downStart, downDur;

    ClipStrip(Context c) {
        super(c);
        ink.setStyle(Paint.Style.STROKE);
        ink.setColor(Ui.INK);
        ink.setStrokeJoin(Paint.Join.ROUND);
    }

    void setPlayhead(float f) {
        if (Math.abs(f - playhead) > 0.001f) { playhead = f; invalidate(); }
    }

    void set(int total, int start, int dur, int max) {
        this.total = Math.max(1, total);
        this.max = max;
        this.start = start;
        this.dur = dur;
        clamp();
        invalidate();
    }

    private void clamp() {
        int lo = Math.min(MIN, total), hi = Math.min(max, total);
        dur = Math.max(lo, Math.min(hi, dur));
        start = Math.max(0, Math.min(total - dur, start));
    }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), Ui.dp(getContext(), 74));
    }

    private float x(int ms) { return track.left + track.width() * ms / total; }

    @Override protected void onDraw(Canvas c) {
        float d = Ui.dp(getContext(), 1);
        track.set(d * 14, d * 10, getWidth() - d * 14, getHeight() - d * 12);
        float r = d * 10;

        // sombra dura + quadros
        fill.setColor(Ui.INK);
        c.drawRoundRect(track.left + d * 3, track.top + d * 3, track.right + d * 3, track.bottom + d * 3, r, r, fill);
        fill.setColor(Ui.BEIGE);
        c.drawRoundRect(track, r, r, fill);
        c.save();
        clipPath.reset();
        clipPath.addRoundRect(track, r, r, Path.Direction.CW);
        c.clipPath(clipPath);
        if (thumbs != null && thumbs.length > 0) {
            float cw = track.width() / thumbs.length;
            for (int i = 0; i < thumbs.length; i++) {
                Bitmap b = thumbs[i];
                if (b == null) continue;
                RectF dst = new RectF(track.left + i * cw, track.top, track.left + (i + 1) * cw + 1, track.bottom);
                float s = Math.max(dst.width() / b.getWidth(), dst.height() / b.getHeight());
                float sw = dst.width() / s, sh = dst.height() / s;
                Rect srcR = new Rect((int) ((b.getWidth() - sw) / 2), (int) ((b.getHeight() - sh) / 2),
                        (int) ((b.getWidth() + sw) / 2), (int) ((b.getHeight() + sh) / 2));
                c.drawBitmap(b, srcR, dst, bmp);
            }
        }
        float x0 = x(start), x1 = x(start + dur);
        fill.setColor(0xB3FAF6EE);
        c.drawRect(track.left, track.top, x0, track.bottom, fill);
        c.drawRect(x1, track.top, track.right, track.bottom, fill);
        c.restore();
        ink.setStrokeWidth(d * 2.5f);
        c.drawRoundRect(track, r, r, ink);

        // janela escolhida
        RectF win = new RectF(x0, track.top - d * 5, x1, track.bottom + d * 5);
        ink.setStrokeWidth(d * 9);
        c.drawRoundRect(win, r, r, ink);
        ink.setStrokeWidth(d * 5);
        ink.setColor(Ui.YELLOW);
        c.drawRoundRect(win, r, r, ink);
        ink.setColor(Ui.INK);

        // linha do que está tocando
        if (playhead >= 0) {
            float px = x0 + (x1 - x0) * playhead;
            fill.setColor(Ui.INK);
            c.drawRoundRect(px - d * 2.5f, track.top + d * 2, px + d * 2.5f, track.bottom - d * 2, d * 2, d * 2, fill);
            fill.setColor(0xFFFFFFFF);
            c.drawRoundRect(px - d * 1.2f, track.top + d * 3, px + d * 1.2f, track.bottom - d * 3, d, d, fill);
        }

        // alças
        handle(c, x0, d);
        handle(c, x1, d);
    }

    private void handle(Canvas c, float cx, float d) {
        RectF h = new RectF(cx - d * 8, track.top - d * 4, cx + d * 8, track.bottom + d * 4);
        fill.setColor(Ui.YELLOW);
        c.drawRoundRect(h, d * 6, d * 6, fill);
        ink.setStrokeWidth(d * 2.5f);
        c.drawRoundRect(h, d * 6, d * 6, ink);
        ink.setStrokeWidth(d * 2);
        float cy = h.centerY();
        c.drawLine(cx - d * 2, cy - d * 8, cx - d * 2, cy + d * 8, ink);
        c.drawLine(cx + d * 2, cy - d * 8, cx + d * 2, cy + d * 8, ink);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float msPerPx = total / Math.max(1f, track.width());
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                getParent().requestDisallowInterceptTouchEvent(true);
                float ex = e.getX(), x0 = x(start), x1 = x(start + dur), grab = Ui.dp(getContext(), 22);
                float d0 = Math.abs(ex - x0), d1 = Math.abs(ex - x1);
                if (d0 < grab && d0 <= d1) drag = 1;
                else if (d1 < grab) drag = 2;
                else {
                    drag = 3;
                    if (ex < x0 || ex > x1) { // toque fora: leva a janela até ali
                        start = Math.round((ex - track.left) * msPerPx - dur / 2f);
                        clamp();
                        notifyChanging();
                    }
                }
                downX = ex; downStart = start; downDur = dur;
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                int dms = Math.round((e.getX() - downX) * msPerPx / 100f) * 100;
                int lo = Math.min(MIN, total), hi = Math.min(max, total);
                if (drag == 1) {
                    int end = downStart + downDur;
                    int s = Math.max(Math.max(0, end - hi), Math.min(end - lo, downStart + dms));
                    start = s; dur = end - s;
                } else if (drag == 2) {
                    int end = Math.max(downStart + lo, Math.min(Math.min(total, downStart + hi), downStart + downDur + dms));
                    dur = end - downStart;
                } else if (drag == 3) {
                    start = Math.max(0, Math.min(total - dur, downStart + dms));
                }
                notifyChanging();
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (drag != 0 && listener != null) listener.changed(start, dur);
                drag = 0;
                return true;
        }
        return true;
    }

    private void notifyChanging() {
        invalidate();
        if (listener != null) listener.changing(start, dur);
    }
}
