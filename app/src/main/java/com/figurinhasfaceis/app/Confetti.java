package com.figurinhasfaceis.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Chuva de confete para comemorar. Fica por cima de tudo e não atrapalha os toques. */
class Confetti extends View {
    private static final int[] COLORS = {0xFFFF4F7B, 0xFF25D366, 0xFFFFC107, 0xFF2979FF, 0xFF7C4DFF, 0xFFFF8A3D, 0xFF00BCD4};
    private static class P { float x, y, vx, vy, rot, vr, w, h; int color; boolean round; }

    private final List<P> parts = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random();
    private long last;

    Confetti(Context c) {
        super(c);
        setClickable(false);
        setFocusable(false);
    }

    void burst(float x, float y, int n) {
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < n; i++) {
            P p = new P();
            p.x = x; p.y = y;
            double ang = rnd.nextDouble() * Math.PI * 2;
            float sp = (250 + rnd.nextFloat() * 650) * d;
            p.vx = (float) Math.cos(ang) * sp;
            p.vy = (float) Math.sin(ang) * sp - 350 * d;
            p.rot = rnd.nextFloat() * 360;
            p.vr = (rnd.nextFloat() - 0.5f) * 720;
            p.w = (5 + rnd.nextFloat() * 6) * d;
            p.h = p.w * (0.4f + rnd.nextFloat() * 0.5f);
            p.color = COLORS[rnd.nextInt(COLORS.length)];
            p.round = rnd.nextInt(4) == 0;
            parts.add(p);
        }
        last = SystemClock.uptimeMillis();
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        if (parts.isEmpty()) return;
        long now = SystemClock.uptimeMillis();
        float dt = Math.min(0.05f, (now - last) / 1000f);
        last = now;
        float g = 1400 * getResources().getDisplayMetrics().density;
        for (int i = parts.size() - 1; i >= 0; i--) {
            P p = parts.get(i);
            p.vy += g * dt;
            p.vx *= 0.985f;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.rot += p.vr * dt;
            if (p.y > getHeight() + 50) { parts.remove(i); continue; }
            paint.setColor(p.color);
            c.save();
            c.rotate(p.rot, p.x, p.y);
            float sx = (float) Math.abs(Math.cos(Math.toRadians(p.rot * 2)));
            if (p.round) c.drawCircle(p.x, p.y, p.h * 0.7f, paint);
            else c.drawRect(new RectF(p.x - p.w / 2 * sx, p.y - p.h / 2, p.x + p.w / 2 * sx, p.y + p.h / 2), paint);
            c.restore();
        }
        postInvalidateOnAnimation();
    }
}
