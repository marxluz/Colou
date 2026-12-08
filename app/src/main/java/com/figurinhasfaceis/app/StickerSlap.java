package com.figurinhasfaceis.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.View;

/**
 * A figurinha cai na tela, "bate", a ponta dobrada é alisada como se um dedo
 * passasse por cima, um brilho atravessa e aparece o carimbo "Colou!".
 */
class StickerSlap extends View {
    private static final float DROP = 0.42f, SQUASH = 0.30f, SMOOTH_START = 0.62f, SMOOTH = 0.55f,
            SHINE_START = 1.10f, SHINE = 0.45f, STAMP = 1.20f, END = 2.35f;

    private final Bitmap sticker;
    private final Runnable onDone;
    private final Paint bmp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint back = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float cornerMax;  // maior x+y com conteúdo (em pixels do bitmap)
    private long start = -1;
    private boolean bumped, done;

    StickerSlap(Context c, Bitmap sticker, Runnable onDone) {
        super(c);
        this.sticker = sticker;
        this.onDone = onDone;
        shadow.setColorFilter(new PorterDuffColorFilter(Ui.INK, PorterDuff.Mode.SRC_IN));
        back.setColorFilter(new PorterDuffColorFilter(0xFFF1ECE2, PorterDuff.Mode.SRC_IN));
        cornerMax = findCorner(sticker);
        setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        // garantia: termina mesmo se a tela não for redesenhada
        postDelayed(this::finishNow, (long) (END * 1000) + 400);
    }

    private void finishNow() {
        if (!done) { done = true; if (onDone != null) onDone.run(); }
    }

    /** Procura o ponto da figurinha mais perto do canto de baixo à direita. */
    private static float findCorner(Bitmap b) {
        int w = b.getWidth(), h = b.getHeight();
        float best = 0;
        int step = Math.max(1, w / 128);
        for (int y = 0; y < h; y += step)
            for (int x = 0; x < w; x += step)
                if (Color.alpha(b.getPixel(x, y)) > 60 && x + y > best) best = x + y;
        return best <= 0 ? w + h : best;
    }

    private static float clamp(float v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }
    private static float easeOut(float k) { return 1 - (1 - k) * (1 - k) * (1 - k); }
    private static float easeInOut(float k) { return k < 0.5f ? 4 * k * k * k : 1 - (float) Math.pow(-2 * k + 2, 3) / 2; }

    @Override protected void onDraw(Canvas c) {
        if (start < 0) start = SystemClock.uptimeMillis();
        float t = (SystemClock.uptimeMillis() - start) / 1000f;
        float d = getResources().getDisplayMetrics().density;
        float W = getWidth(), H = getHeight();

        // fundo escurecendo
        c.drawColor(Color.argb((int) (150 * clamp(t / 0.3f) * (t > END - 0.3f ? clamp((END - t) / 0.3f) : 1)), 20, 20, 20));

        float S = Math.min(W, H) * 0.66f;
        float cx = W / 2f, cy = H * 0.43f;

        // queda
        float kd = clamp(t / DROP), ed = kd * kd;
        float dy = (1 - ed) * -H * 0.45f;
        float scale = 1.45f - 0.45f * ed;
        float rot = -20f + 15f * ed;
        float lift = (1 - ed) * 34 * d + 5 * d;
        // amassadinha na batida
        float sx = 1, sy = 1;
        if (t > DROP) {
            float k = clamp((t - DROP) / SQUASH);
            float wob = (float) (Math.exp(-5 * k) * Math.cos(16 * k));
            sx = 1 + 0.09f * wob;
            sy = 1 - 0.09f * wob;
            lift = 5 * d * (1 - k * 0.4f);
            if (!bumped) { bumped = true; performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); }
        }
        // ponta dobrada que é alisada
        float ks = easeInOut(clamp((t - SMOOTH_START) / SMOOTH));
        float fold = 0.30f * (1 - ks);

        float bw = sticker.getWidth();
        float k2 = S / bw;
        c.save();
        c.translate(cx, cy + dy);
        c.rotate(rot);
        c.scale(scale * sx, scale * sy);
        c.translate(-S / 2, -S / 2);
        c.scale(k2, k2);
        // agora estamos em coordenadas do bitmap (0..bw)
        float cLine = cornerMax - fold * bw * 1.1f; // linha da dobra: x + y = cLine
        Path visible = halfPlane(cLine, bw, true);

        bmp.setAlpha((int) (255 * clamp(t / 0.12f)));
        // sombra dura
        c.save();
        c.translate(lift / k2 / scale, lift / k2 / scale);
        c.clipPath(visible);
        shadow.setAlpha((int) (210 * clamp(t / 0.15f)));
        c.drawBitmap(sticker, 0, 0, shadow);
        c.restore();

        // a figurinha (sem a ponta dobrada)
        c.save();
        c.clipPath(visible);
        if (t > SHINE_START && t < SHINE_START + SHINE) {
            int layer = c.saveLayer(0, 0, bw, bw, null);
            c.drawBitmap(sticker, 0, 0, bmp);
            float ksh = (t - SHINE_START) / SHINE;
            float pos = -bw * 0.6f + ksh * bw * 2.6f;
            Paint shine = new Paint(Paint.ANTI_ALIAS_FLAG);
            shine.setShader(new LinearGradient(pos - bw * 0.25f, 0, pos, bw * 0.25f,
                    new int[]{0x00FFFFFF, 0xAAFFFFFF, 0x00FFFFFF}, new float[]{0, 0.5f, 1}, Shader.TileMode.CLAMP));
            shine.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
            c.drawRect(0, 0, bw, bw, shine);
            c.restoreToCount(layer);
        } else {
            c.drawBitmap(sticker, 0, 0, bmp);
        }
        c.restore();

        // a aba dobrada: o pedaço cortado, espelhado na linha da dobra, mostrando o verso
        if (fold > 0.002f) {
            Matrix refl = new Matrix();
            refl.setValues(new float[]{0, -1, cLine, -1, 0, cLine, 0, 0, 1});
            c.save();
            c.clipPath(visible);
            // sombrinha da aba
            c.save();
            c.translate(6, 6);
            c.concat(refl);
            Paint fs = new Paint(shadow);
            fs.setAlpha(70);
            c.drawBitmap(sticker, 0, 0, fs);
            c.restore();
            c.concat(refl);
            c.drawBitmap(sticker, 0, 0, back);
            c.restore();
            // vinco
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0x33000000);
            p.setStrokeWidth(3);
        }
        c.restore();

        // ondinhas de impacto
        if (t > DROP && t < DROP + 0.5f) {
            float k = (t - DROP) / 0.5f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(Color.argb((int) (255 * (1 - k)), 255, 255, 255));
            p.setStrokeWidth(5 * d * (1 - k) + 1);
            for (int i = 0; i < 10; i++) {
                double a = Math.toRadians(i * 36 + 18);
                float r1 = S * (0.58f + 0.25f * easeOut(k)), r2 = r1 + S * 0.10f * (1 - k);
                c.drawLine(cx + (float) Math.cos(a) * r1, cy + (float) Math.sin(a) * r1,
                        cx + (float) Math.cos(a) * r2, cy + (float) Math.sin(a) * r2, p);
            }
        }

        // carimbo "Colou!"
        if (t > STAMP) {
            float k = clamp((t - STAMP) / 0.35f);
            float over = (float) (1 + 0.35 * Math.exp(-4 * k) * Math.sin(10 * k)) * easeOut(Math.min(1, k * 2));
            String txt = "Colou! ✨";
            p.setStyle(Paint.Style.FILL);
            p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            p.setTextSize(30 * d);
            float tw = p.measureText(txt);
            float bx = cx, by = cy + S * 0.5f + 52 * d;
            c.save();
            c.translate(bx, by);
            c.rotate(-6);
            c.scale(over, over);
            RectF pill = new RectF(-tw / 2 - 20 * d, -26 * d, tw / 2 + 20 * d, 22 * d);
            float sh = 5 * d;
            p.setColor(Ui.INK);
            c.drawRoundRect(new RectF(pill.left + sh, pill.top + sh, pill.right + sh, pill.bottom + sh), 16 * d, 16 * d, p);
            p.setColor(Ui.YELLOW);
            c.drawRoundRect(pill, 16 * d, 16 * d, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f * d);
            p.setColor(Ui.INK);
            c.drawRoundRect(pill, 16 * d, 16 * d, p);
            p.setStyle(Paint.Style.FILL);
            c.drawText(txt, -tw / 2, 10 * d, p);
            c.restore();
        }

        if (t < END) postInvalidateOnAnimation();
        else if (!done) post(this::finishNow);
    }

    /** Região de um lado da linha x + y = c (dentro de um quadrado bem maior que o bitmap). */
    private static Path halfPlane(float cLine, float size, boolean below) {
        float big = size * 4;
        Path path = new Path();
        if (below) {
            path.moveTo(-big, -big);
            path.lineTo(cLine + big, -big);
            path.lineTo(-big, cLine + big);
        } else {
            path.moveTo(cLine + big, -big);
            path.lineTo(big * 2, big * 2);
            path.lineTo(-big, cLine + big);
        }
        path.close();
        return path;
    }
}
