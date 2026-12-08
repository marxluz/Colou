package com.figurinhasfaceis.app;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

class StickerMaker {
    static final int SIZE = 512;
    static final int MARGIN = 16;

    // ---------- abrir foto ----------

    static Bitmap load(Context c, Uri uri) throws IOException {
        ContentResolver cr = c.getContentResolver();
        Bitmap b;
        if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.Source s = ImageDecoder.createSource(cr, uri);
            b = ImageDecoder.decodeBitmap(s, (dec, info, src) -> {
                dec.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                int w = info.getSize().getWidth(), h = info.getSize().getHeight();
                int max = Math.max(w, h);
                if (max > 1280) {
                    float f = 1280f / max;
                    dec.setTargetSize(Math.max(1, Math.round(w * f)), Math.max(1, Math.round(h * f)));
                }
            });
        } else {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream in = cr.openInputStream(uri)) { BitmapFactory.decodeStream(in, null, o); }
            int sample = 1;
            while (Math.max(o.outWidth, o.outHeight) / sample > 2048) sample *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            try (InputStream in = cr.openInputStream(uri)) { b = BitmapFactory.decodeStream(in, null, o); }
            if (b == null) throw new IOException("foto inválida");
            int rot = 0;
            try (InputStream in = cr.openInputStream(uri)) {
                int ori = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
                if (ori == ExifInterface.ORIENTATION_ROTATE_90) rot = 90;
                else if (ori == ExifInterface.ORIENTATION_ROTATE_180) rot = 180;
                else if (ori == ExifInterface.ORIENTATION_ROTATE_270) rot = 270;
            } catch (Exception ignored) { }
            if (rot != 0) {
                Matrix m = new Matrix();
                m.postRotate(rot);
                b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
            }
        }
        return limit(b, 1280).copy(Bitmap.Config.ARGB_8888, true);
    }

    static Bitmap limit(Bitmap b, int max) {
        int m = Math.max(b.getWidth(), b.getHeight());
        if (m <= max) return b;
        float f = max / (float) m;
        return Bitmap.createScaledBitmap(b, Math.max(1, Math.round(b.getWidth() * f)), Math.max(1, Math.round(b.getHeight() * f)), true);
    }

    // ---------- posição ----------

    /** Foto inteira dentro da figurinha. */
    static void fit(Style st, int w, int h, float rotation) {
        st.m.reset();
        st.m.postRotate(rotation);
        RectF r = new RectF(0, 0, w, h);
        st.m.mapRect(r);
        float area = SIZE - 2 * MARGIN - 2 * 8;
        float s = Math.min(area / r.width(), area / r.height());
        st.m.postScale(s, s);
        r = new RectF(0, 0, w, h);
        st.m.mapRect(r);
        st.m.postTranslate(SIZE / 2f - r.centerX(), SIZE / 2f - r.centerY());
    }

    /** Foto cobrindo a figurinha toda (corta as sobras). */
    static void fill(Style st, int w, int h, float rotation) {
        st.m.reset();
        st.m.postRotate(rotation);
        RectF r = new RectF(0, 0, w, h);
        st.m.mapRect(r);
        float s = Math.max(SIZE / r.width(), SIZE / r.height());
        st.m.postScale(s, s);
        r = new RectF(0, 0, w, h);
        st.m.mapRect(r);
        st.m.postTranslate(SIZE / 2f - r.centerX(), SIZE / 2f - r.centerY());
    }

    // ---------- montar a figurinha ----------

    static Path shapePath(int shape) {
        float a = MARGIN + 6, b = SIZE - MARGIN - 6;
        Path p = new Path();
        switch (shape) {
            case Style.SHAPE_CIRCLE:
                p.addOval(new RectF(a, a, b, b), Path.Direction.CW);
                return p;
            case Style.SHAPE_ROUNDED:
                p.addRoundRect(new RectF(a, a, b, b), 90, 90, Path.Direction.CW);
                return p;
            case Style.SHAPE_HEART:
                p.moveTo(256, 470);
                p.cubicTo(100, 360, 22, 262, 22, 170);
                p.cubicTo(22, 92, 80, 40, 150, 40);
                p.cubicTo(198, 40, 236, 66, 256, 104);
                p.cubicTo(276, 66, 314, 40, 362, 40);
                p.cubicTo(432, 40, 490, 92, 490, 170);
                p.cubicTo(490, 262, 412, 360, 256, 470);
                p.close();
                return p;
            case Style.SHAPE_STAR: {
                double R = 238, r = 112;
                for (int i = 0; i < 10; i++) {
                    double ang = -Math.PI / 2 + i * Math.PI / 5;
                    double rad = (i % 2 == 0) ? R : r;
                    float x = (float) (256 + rad * Math.cos(ang)), y = (float) (272 + rad * Math.sin(ang));
                    if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
                }
                p.close();
                return p;
            }
            default:
                return null;
        }
    }

    /** Desenha a figurinha completa (512x512) dentro de 'out'. */
    static void compose(Bitmap src, Style st, Bitmap out) {
        Bitmap layer = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        Canvas lc = new Canvas(layer);
        if (st.bg != 0) lc.drawColor(st.bg);
        lc.drawBitmap(src, st.m, new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
        Path shape = shapePath(st.shape);
        if (shape != null) {
            Path inv = new Path(shape);
            inv.setFillType(Path.FillType.INVERSE_WINDING);
            Paint clear = new Paint(Paint.ANTI_ALIAS_FLAG);
            clear.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
            lc.drawPath(inv, clear);
        }
        out.eraseColor(Color.TRANSPARENT);
        Canvas oc = new Canvas(out);
        if (st.outline && st.outlineSize > 0) {
            Paint w = new Paint(Paint.FILTER_BITMAP_FLAG);
            w.setColorFilter(new PorterDuffColorFilter(st.outlineColor, PorterDuff.Mode.SRC_IN));
            int steps = 24;
            for (int i = 0; i < steps; i++) {
                double a = 2 * Math.PI * i / steps;
                oc.drawBitmap(layer, (float) (st.outlineSize * Math.cos(a)), (float) (st.outlineSize * Math.sin(a)), w);
            }
        }
        oc.drawBitmap(layer, 0, 0, null);
        layer.recycle();
        if (st.text != null && !st.text.trim().isEmpty()) drawText(oc, st);
    }

    static Bitmap compose(Bitmap src, Style st) {
        Bitmap out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        compose(src, st, out);
        return out;
    }

    private static void drawText(Canvas c, Style st) {
        String text = st.text.trim();
        int area = SIZE - 2 * MARGIN - 8;
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        fill.setColor(st.textColor);
        List<String> lines = null;
        float size;
        for (size = st.textSize; size >= 22; size -= 3) {
            fill.setTextSize(size);
            lines = wrap(text, fill, area);
            if (lines != null && lines.size() <= 3) break;
        }
        if (lines == null) {
            size = 22;
            fill.setTextSize(size);
            lines = new ArrayList<>();
            lines.add(text);
        }
        Paint stroke = new Paint(fill);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(4, size / 5.5f));
        stroke.setStrokeJoin(Paint.Join.ROUND);
        stroke.setColor(isDark(st.textColor) ? Color.WHITE : Color.BLACK);
        Paint.FontMetrics fm = fill.getFontMetrics();
        float lineH = fm.descent - fm.ascent;
        int n = lines.size();
        for (int i = 0; i < n; i++) {
            String ln = lines.get(i);
            float x = (SIZE - fill.measureText(ln)) / 2f;
            float y = st.textTop
                    ? MARGIN + 6 - fm.ascent + i * lineH
                    : SIZE - MARGIN - 6 - fm.descent - (n - 1 - i) * lineH;
            c.drawText(ln, x, y, stroke);
            c.drawText(ln, x, y, fill);
        }
    }

    static boolean isDark(int c) {
        return (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000 < 90;
    }

    private static List<String> wrap(String text, Paint p, int max) {
        List<String> lines = new ArrayList<>();
        String cur = "";
        for (String word : text.split("\\s+")) {
            if (p.measureText(word) > max) return null;
            String test = cur.isEmpty() ? word : cur + " " + word;
            if (p.measureText(test) <= max) cur = test;
            else { lines.add(cur); cur = word; }
        }
        if (!cur.isEmpty()) lines.add(cur);
        return lines;
    }

    // ---------- salvar ----------

    @SuppressWarnings("deprecation")
    static byte[] webp(Bitmap b, int q) {
        Bitmap.CompressFormat fmt = Build.VERSION.SDK_INT >= 30
                ? Bitmap.CompressFormat.WEBP_LOSSY : Bitmap.CompressFormat.WEBP;
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        b.compress(fmt, q, bos);
        return bos.toByteArray();
    }

    /** Figurinha normal: WebP com menos de 100 KB. */
    static byte[] staticWebp(Bitmap b) {
        byte[] last = null;
        for (int q = 92; q >= 10; q -= 8) {
            last = webp(b, q);
            if (last.length < 100 * 1024) break;
        }
        return last;
    }

    interface Progress { void at(int percent); }

    /** Figurinha animada: WebP animado com menos de 500 KB. */
    static byte[] animatedWebp(List<Bitmap> frames, int frameMs, Progress pr) throws IOException {
        List<Bitmap> fr = new ArrayList<>(frames);
        int dur = frameMs;
        int[] qs = {80, 65, 50, 38, 28, 18};
        while (true) {
            for (int qi = 0; qi < qs.length; qi++) {
                List<byte[]> enc = new ArrayList<>();
                for (int i = 0; i < fr.size(); i++) {
                    enc.add(webp(fr.get(i), qs[qi]));
                    if (pr != null) pr.at(Math.min(99, (qi * 100 + i * 100 / fr.size()) / qs.length));
                }
                byte[] out = AnimWebp.build(enc, Math.max(dur, 10), SIZE, SIZE);
                if (out.length < 495 * 1024) return out;
            }
            if (fr.size() <= 4) throw new IOException("Ficou pesada demais");
            List<Bitmap> half = new ArrayList<>();
            for (int i = 0; i < fr.size(); i += 2) half.add(fr.get(i));
            fr = half;
            dur *= 2;
        }
    }
}
