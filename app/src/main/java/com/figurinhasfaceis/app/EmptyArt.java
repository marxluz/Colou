package com.figurinhasfaceis.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

/** Desenho de figurinha sorridente (estilo rabisco) flutuando, com brilhos. */
class EmptyArt extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    EmptyArt(Context c) { super(c); }

    @Override protected void onDraw(Canvas c) {
        float t = (SystemClock.uptimeMillis() % 3200) / 3200f;
        double w = t * 2 * Math.PI;
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = Math.min(getWidth(), getHeight()) * 0.30f;
        float sw = Math.max(3f, r * 0.07f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);

        // risquinhos e brilhos em volta
        p.setStyle(Paint.Style.STROKE);
        p.setColor(Ui.INK);
        p.setStrokeWidth(sw * 0.8f);
        float pulse = (float) (0.85 + 0.15 * Math.sin(w * 2));
        for (int i = 0; i < 3; i++) {
            double a = Math.toRadians(-150 + i * 22);
            float r1 = r * 1.25f, r2 = r * (1.45f + 0.08f * pulse);
            c.drawLine(cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1,
                    cx + (float) Math.cos(a) * r2, cy + (float) Math.sin(a) * r2, p);
        }
        drawSparkle(c, cx + r * 1.15f, cy - r * 1.0f, r * 0.18f * pulse);
        drawSparkle(c, cx - r * 1.45f, cy + r * 0.55f, r * 0.10f * (1.7f - pulse));
        Path sq = new Path();
        float sx = cx + r * 1.05f, sy = cy + r * 0.75f;
        sq.moveTo(sx, sy);
        sq.cubicTo(sx + r * 0.25f, sy - r * 0.2f, sx + r * 0.1f, sy + r * 0.35f, sx + r * 0.35f, sy + r * 0.3f);
        c.drawPath(sq, p);
        c.drawCircle(cx + r * 1.4f, cy - r * 0.35f, sw * 0.9f, p);

        // figurinha flutuando
        float bob = (float) Math.sin(w) * r * 0.08f;
        float tilt = (float) Math.sin(w + 1) * 6f - 8f;
        c.save();
        c.translate(0, bob);
        c.rotate(tilt, cx, cy);
        float a = 0.70710677f * r;
        Path cut = new Path();
        cut.moveTo(cx + r * 0.98f, cy + r * 0.2f);
        cut.quadTo(cx + a * 0.78f, cy + a * 0.78f, cx + r * 0.2f, cy + r * 0.98f);
        cut.lineTo(cx + r * 1.5f, cy + r * 1.5f);
        cut.close();
        Path body = new Path();
        body.addCircle(cx, cy, r, Path.Direction.CW);
        body.op(cut, Path.Op.DIFFERENCE);
        // sombra dura
        p.setStyle(Paint.Style.FILL);
        p.setColor(Ui.INK);
        c.save();
        c.translate(sw * 1.4f, sw * 1.4f);
        c.drawPath(body, p);
        c.restore();
        p.setColor(Color.WHITE);
        c.drawPath(body, p);
        // anel interno (borda branca de adesivo)
        p.setStyle(Paint.Style.STROKE);
        p.setColor(Ui.INK);
        p.setStrokeWidth(sw);
        c.drawPath(body, p);
        Path inner = new Path();
        inner.addCircle(cx, cy, r * 0.8f, Path.Direction.CW);
        inner.op(cut, Path.Op.DIFFERENCE);
        p.setStrokeWidth(sw * 0.6f);
        c.drawPath(inner, p);
        // aba dobrada
        Path flap = new Path();
        flap.moveTo(cx + r * 0.98f, cy + r * 0.2f);
        flap.quadTo(cx + a * 0.78f, cy + a * 0.78f, cx + r * 0.2f, cy + r * 0.98f);
        flap.quadTo(cx + a * 0.55f, cy + a * 0.55f, cx + r * 0.98f, cy + r * 0.2f);
        flap.close();
        Path flap2 = new Path();
        flap2.moveTo(cx + r * 0.98f, cy + r * 0.2f);
        flap2.lineTo(cx + r * 0.2f, cy + r * 0.98f);
        flap2.lineTo(cx + a * 0.62f, cy + a * 0.62f);
        flap2.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(Ui.BEIGE);
        c.drawPath(flap2, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(sw);
        p.setColor(Ui.INK);
        c.drawPath(flap2, p);
        // rosto
        float blink = (t > 0.90f && t < 0.95f) ? 0.15f : 1f;
        float ex = r * 0.28f, ey = -r * 0.18f;
        for (int side = -1; side <= 1; side += 2) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            RectF eye = new RectF(cx + side * ex - r * 0.17f, cy + ey - r * 0.22f * blink, cx + side * ex + r * 0.17f, cy + ey + r * 0.22f * blink);
            c.drawOval(eye, p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(Ui.INK);
            p.setStrokeWidth(sw * 0.8f);
            c.drawOval(eye, p);
            p.setStyle(Paint.Style.FILL);
            c.drawOval(new RectF(cx + side * ex - r * 0.07f + r * 0.03f, cy + ey - r * 0.1f * blink,
                    cx + side * ex + r * 0.07f + r * 0.03f, cy + ey + r * 0.1f * blink), p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFF8FB1);
        c.drawCircle(cx - r * 0.5f, cy + r * 0.2f, r * 0.1f, p);
        c.drawCircle(cx + r * 0.42f, cy + r * 0.2f, r * 0.1f, p);
        Path smile = new Path();
        smile.moveTo(cx - r * 0.25f, cy + r * 0.22f);
        smile.quadTo(cx, cy + r * 0.55f, cx + r * 0.22f, cy + r * 0.22f);
        smile.close();
        p.setColor(Ui.INK);
        c.drawPath(smile, p);
        c.restore();
        if (isShown()) postInvalidateOnAnimation();
    }

    private void drawSparkle(Canvas c, float x, float y, float s) {
        Path st = new Path();
        st.moveTo(x, y - s);
        st.quadTo(x, y, x + s, y);
        st.quadTo(x, y, x, y + s);
        st.quadTo(x, y, x - s, y);
        st.quadTo(x, y, x, y - s);
        st.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(Ui.INK);
        c.drawPath(st, p);
    }
}
