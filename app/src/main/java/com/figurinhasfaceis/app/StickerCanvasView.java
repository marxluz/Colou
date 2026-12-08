package com.figurinhasfaceis.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayDeque;

/** A área da figurinha: mostra o resultado e deixa mexer com os dedos. */
class StickerCanvasView extends View {
    interface Listener { void changed(); }

    Bitmap src;               // foto (editável pela borracha)
    Style st;
    boolean eraser = false;
    int brush = 28;           // raio da borracha, em pixels da figurinha
    Listener listener;
    boolean grid = false;     // true: papel quadriculado; false: xadrez (transparência)
    private final Paint gridPaint = new Paint();
    // vídeo: quadros que ficam tocando em loop
    java.util.List<Bitmap> frames;
    int frameMs = 100;
    boolean bounce = false;
    java.util.function.Consumer<Float> onPlay;
    private int shown = -1;

    private final Bitmap out = Bitmap.createBitmap(StickerMaker.SIZE, StickerMaker.SIZE, Bitmap.Config.ARGB_8888);
    private boolean dirty = true;
    private final Paint checker = new Paint();
    private final Paint frame = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bmp = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint cursor = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix fx = new Matrix();
    private final ArrayDeque<Bitmap> undo = new ArrayDeque<>();

    private float lastX, lastY, lastDist, lastAng, lastCx, lastCy;
    private boolean multi, ignoreSingle;
    private float curX = -1, curY = -1;

    StickerCanvasView(Context c) {
        super(c);
        int cell = Ui.dp(c, 10);
        Bitmap ch = Bitmap.createBitmap(cell * 2, cell * 2, Bitmap.Config.ARGB_8888);
        Canvas cc = new Canvas(ch);
        cc.drawColor(0xFFFFFFFF);
        Paint g = new Paint();
        g.setColor(0xFFE4E7EB);
        cc.drawRect(0, 0, cell, cell, g);
        cc.drawRect(cell, cell, cell * 2, cell * 2, g);
        checker.setShader(new BitmapShader(ch, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
        frame.setStyle(Paint.Style.STROKE);
        frame.setColor(0x33141414);
        gridPaint.setColor(0xFFEDE8DE);
        gridPaint.setStrokeWidth(Math.max(1, Ui.dp(c, 1)));
        frame.setStrokeWidth(Ui.dp(c, 1.5f));
        frame.setPathEffect(new DashPathEffect(new float[]{Ui.dp(c, 6), Ui.dp(c, 5)}, 0));
        cursor.setStyle(Paint.Style.STROKE);
        cursor.setStrokeWidth(Ui.dp(c, 2));
        cursor.setColor(0xFF141414);
    }

    void refresh() {
        dirty = true;
        invalidate();
    }

    @Override protected void onMeasure(int w, int h) {
        int s = Math.min(MeasureSpec.getSize(w), MeasureSpec.getSize(h));
        setMeasuredDimension(s, s);
    }

    @Override protected void onDraw(Canvas c) {
        float vs = getWidth();
        float r = Ui.dp(getContext(), 14);
        if (grid) {
            c.drawColor(Color.WHITE);
            float step = vs / 16f;
            for (int i = 1; i < 16; i++) {
                c.drawLine(i * step, 0, i * step, vs, gridPaint);
                c.drawLine(0, i * step, vs, i * step, gridPaint);
            }
        } else {
            c.drawRoundRect(new RectF(0, 0, vs, vs), r, r, checker);
        }
        if (src == null || st == null) return;
        if (frames != null && frames.size() > 1) {
            int n = frames.size(), seq = bounce && n > 2 ? 2 * n - 2 : n;
            int i = (int) ((SystemClock.uptimeMillis() / Math.max(10, frameMs)) % seq);
            if (i >= n) i = seq - i;
            if (i != shown || frames.get(i) != src) {
                shown = i;
                src = frames.get(i);
                dirty = true;
                if (onPlay != null) onPlay.accept(i / (float) (n - 1));
            }
            postInvalidateOnAnimation();
        }
        if (dirty) {
            StickerMaker.compose(src, st, out);
            dirty = false;
        }
        float k = vs / StickerMaker.SIZE;
        c.save();
        c.scale(k, k);
        bmp.setAlpha(255);
        c.drawBitmap(out, 0, 0, bmp);
        c.restore();
        float m = StickerMaker.MARGIN * k;
        c.drawRoundRect(new RectF(m, m, vs - m, vs - m), r * 0.6f, r * 0.6f, frame);
        if (eraser && curX >= 0) c.drawCircle(curX, curY, brush * k, cursor);
    }

    // ---------- toque ----------

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (src == null) return false;
        float k = StickerMaker.SIZE / (float) getWidth();
        int n = e.getPointerCount();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                lastX = e.getX(); lastY = e.getY();
                multi = false; ignoreSingle = false;
                if (eraser) { pushUndo(); eraseLine(lastX, lastY, lastX, lastY); }
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                if (n >= 2) { multi = true; startMulti(e); }
                break;
            case MotionEvent.ACTION_MOVE:
                if (n >= 2 && multi) {
                    float cx = (e.getX(0) + e.getX(1)) / 2, cy = (e.getY(0) + e.getY(1)) / 2;
                    float dx = e.getX(1) - e.getX(0), dy = e.getY(1) - e.getY(0);
                    float dist = (float) Math.hypot(dx, dy);
                    float ang = (float) Math.toDegrees(Math.atan2(dy, dx));
                    st.m.postTranslate((cx - lastCx) * k, (cy - lastCy) * k);
                    if (lastDist > 10) {
                        float s = dist / lastDist;
                        st.m.postScale(s, s, cx * k, cy * k);
                    }
                    st.m.postRotate(ang - lastAng, cx * k, cy * k);
                    lastCx = cx; lastCy = cy; lastDist = dist; lastAng = ang;
                    changed();
                } else if (!ignoreSingle) {
                    float x = e.getX(), y = e.getY();
                    if (eraser) eraseLine(lastX, lastY, x, y);
                    else { st.m.postTranslate((x - lastX) * k, (y - lastY) * k); changed(); }
                    lastX = x; lastY = y;
                }
                break;
            case MotionEvent.ACTION_POINTER_UP:
                if (n - 1 >= 2) {
                    startMulti(e);
                } else {
                    ignoreSingle = true;
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                multi = false;
                curX = curY = -1;
                invalidate();
                break;
        }
        return true;
    }

    private void startMulti(MotionEvent e) {
        lastCx = (e.getX(0) + e.getX(1)) / 2;
        lastCy = (e.getY(0) + e.getY(1)) / 2;
        float dx = e.getX(1) - e.getX(0), dy = e.getY(1) - e.getY(0);
        lastDist = (float) Math.hypot(dx, dy);
        lastAng = (float) Math.toDegrees(Math.atan2(dy, dx));
    }

    private void changed() {
        refresh();
        if (listener != null) listener.changed();
    }

    // ---------- borracha ----------

    private void eraseLine(float x0, float y0, float x1, float y1) {
        float k = StickerMaker.SIZE / (float) getWidth();
        Matrix inv = new Matrix();
        if (!st.m.invert(inv)) return;
        float[] p = {x0 * k, y0 * k, x1 * k, y1 * k};
        inv.mapPoints(p);
        float rad = inv.mapRadius(brush);
        Paint clear = new Paint(Paint.ANTI_ALIAS_FLAG);
        clear.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        clear.setStyle(Paint.Style.STROKE);
        clear.setStrokeCap(Paint.Cap.ROUND);
        clear.setStrokeWidth(rad * 2);
        new Canvas(src).drawLine(p[0], p[1], p[2] + 0.01f, p[3], clear);
        curX = x1; curY = y1;
        changed();
    }

    private void pushUndo() {
        undo.push(src.copy(Bitmap.Config.ARGB_8888, true));
        while (undo.size() > 8) undo.removeLast().recycle();
    }

    boolean undo() {
        if (undo.isEmpty()) return false;
        src = undo.pop();
        changed();
        return true;
    }

    void clearUndo() { undo.clear(); }

    Bitmap preview() {
        if (dirty) { StickerMaker.compose(src, st, out); dirty = false; }
        return out;
    }

}
