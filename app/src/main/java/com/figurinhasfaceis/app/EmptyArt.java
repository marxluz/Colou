package com.figurinhasfaceis.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

/** Desenho da figurinha sorridente flutuando, com confetes piscando. */
class EmptyArt extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final int[] CONF = {0xFFFF4F7B, 0xFF25D366, 0xFFFFC107, 0xFF2979FF, 0xFF7C4DFF, 0xFFFF8A3D};
    private static final float[][] SPOTS = {{-1.05f, -0.75f}, {1.0f, -0.85f}, {-1.25f, 0.15f}, {1.25f, 0.05f},
            {-0.85f, 0.85f}, {0.95f, 0.8f}, {0.1f, -1.2f}, {-0.45f, -1.1f}, {0.55f, -1.15f}};

    EmptyArt(Context c) { super(c); }

    @Override protected void onDraw(Canvas c) {
        float t = (SystemClock.uptimeMillis() % 3000) / 3000f;
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = Math.min(getWidth(), getHeight()) * 0.28f;
        float bob = (float) Math.sin(t * 2 * Math.PI) * r * 0.07f;
        float tilt = (float) Math.sin(t * 2 * Math.PI + 1) * 5f;

        for (int i = 0; i < SPOTS.length; i++) {
            float x = cx + SPOTS[i][0] * r * 1.5f, y = cy + SPOTS[i][1] * r * 1.3f;
            double ph = t * 2 * Math.PI + i * 0.9;
            p.setColor(CONF[i % CONF.length]);
            p.setAlpha((int) (140 + 115 * Math.sin(ph)));
            c.save();
            c.rotate((float) (Math.toDegrees(ph) * 0.3), x, y);
            float s = r * 0.07f * (float) (0.8 + 0.3 * Math.sin(ph));
            if (i % 3 == 0) c.drawCircle(x, y, s * 0.8f, p);
            else if (i % 3 == 1) c.drawRoundRect(new RectF(x - s, y - s * 0.4f, x + s, y + s * 0.4f), s, s, p);
            else drawStar(c, x, y, s * 1.2f);
            c.restore();
        }

        c.save();
        c.translate(0, bob);
        c.rotate(tilt, cx, cy);
        // sombra
        p.setColor(0x22000000);
        c.drawOval(new RectF(cx - r * 0.8f, cy + r * 1.15f - bob, cx + r * 0.8f, cy + r * 1.3f - bob), p);
        // corpo com canto descolando
        Path body = new Path();
        body.addCircle(cx, cy, r, Path.Direction.CW);
        Path corner = new Path();
        corner.moveTo(cx + r * 0.35f, cy + r * 1.1f);
        corner.lineTo(cx + r * 1.1f, cy + r * 1.1f);
        corner.lineTo(cx + r * 1.1f, cy + r * 0.35f);
        corner.close();
        body.op(cutCorner(cx, cy, r), Path.Op.DIFFERENCE);
        p.setColor(Color.WHITE);
        c.drawPath(body, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(r * 0.06f);
        p.setColor(0xFF9AA8A3);
        p.setStrokeJoin(Paint.Join.ROUND);
        c.drawPath(body, p);
        // aba dobrada
        Path flap = new Path();
        float a = 0.70710677f * r;
        flap.moveTo(cx + r * 0.98f, cy + r * 0.2f);
        flap.quadTo(cx + a * 0.75f, cy + a * 0.75f, cx + r * 0.2f, cy + r * 0.98f);
        flap.lineTo(cx + a * 1.02f, cy + a * 1.02f);
        flap.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFE6ECEA);
        c.drawPath(flap, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(0xFF9AA8A3);
        c.drawPath(flap, p);
        // rosto
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF6E7C78);
        float blink = (t > 0.92f && t < 0.97f) ? 0.15f : 1f;
        c.drawOval(new RectF(cx - r * 0.42f, cy - r * 0.3f - r * 0.1f * blink, cx - r * 0.22f, cy - r * 0.3f + r * 0.1f * blink), p);
        c.drawOval(new RectF(cx + r * 0.22f, cy - r * 0.3f - r * 0.1f * blink, cx + r * 0.42f, cy - r * 0.3f + r * 0.1f * blink), p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(r * 0.08f);
        c.drawArc(new RectF(cx - r * 0.45f, cy - r * 0.25f, cx + r * 0.45f, cy + r * 0.45f), 25, 130, false, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x55FF4F7B);
        c.drawCircle(cx - r * 0.55f, cy + r * 0.05f, r * 0.1f, p);
        c.drawCircle(cx + r * 0.55f, cy + r * 0.05f, r * 0.1f, p);
        c.restore();
        p.setStrokeCap(Paint.Cap.BUTT);
        if (isShown()) postInvalidateOnAnimation();
    }

    private Path cutCorner(float cx, float cy, float r) {
        float a = 0.70710677f * r;
        Path cut = new Path();
        cut.moveTo(cx + r * 0.98f, cy + r * 0.2f);
        cut.quadTo(cx + a * 0.75f, cy + a * 0.75f, cx + r * 0.2f, cy + r * 0.98f);
        cut.lineTo(cx + r * 1.4f, cy + r * 1.4f);
        cut.close();
        return cut;
    }

    private void drawStar(Canvas c, float x, float y, float s) {
        Path st = new Path();
        for (int i = 0; i < 8; i++) {
            double ang = -Math.PI / 2 + i * Math.PI / 4;
            float rr = i % 2 == 0 ? s : s * 0.35f;
            float px = x + (float) (rr * Math.cos(ang)), py = y + (float) (rr * Math.sin(ang));
            if (i == 0) st.moveTo(px, py); else st.lineTo(px, py);
        }
        st.close();
        c.drawPath(st, p);
    }
}
