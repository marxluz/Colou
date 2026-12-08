package com.figurinhasfaceis.app;

import android.graphics.Matrix;
import android.graphics.Paint;

/** Efeitos que fazem uma foto parada virar figurinha animada. */
class Effects {
    static final int NONE = 0, PULSE = 1, SWING = 2, SHAKE = 3, JUMP = 4, SPIN = 5,
            BLINK = 6, HEART = 7, ZOOM_IN = 8, DANCE = 9, FLOAT = 10;
    static final String[] NAMES = {"Nenhum", "💓 Pulsar", "🔔 Balançar", "😵 Tremer", "🦘 Pular",
            "🌀 Girar", "✨ Piscar", "❤️ Batida", "🔍 Surgir", "💃 Dançar", "🎈 Flutuar"};
    static final int FRAMES = 24;

    static int loopMs(float speed) {
        return Math.round(1400 / Math.max(0.3f, speed));
    }

    /** Monta a transformação do quadro t (0..1) do efeito. */
    static void apply(int effect, float t, Matrix m, Paint p) {
        final float c = 256f;
        double w = 2 * Math.PI * t;
        m.reset();
        p.setAlpha(255);
        switch (effect) {
            case PULSE: {
                float s = (float) (0.86 + 0.14 * (0.5 + 0.5 * Math.sin(w)));
                m.setScale(s, s, c, c);
                break;
            }
            case SWING: {
                m.setScale(0.9f, 0.9f, c, c);
                m.postRotate((float) (14 * Math.sin(w)), c, 470);
                break;
            }
            case SHAKE: {
                m.setScale(0.92f, 0.92f, c, c);
                m.postTranslate((float) (10 * Math.sin(w * 4)), (float) (6 * Math.sin(w * 6 + 1)));
                m.postRotate((float) (3 * Math.sin(w * 5)), c, c);
                break;
            }
            case JUMP: {
                double up = Math.abs(Math.sin(Math.PI * t));
                float sy = (float) (0.84 + 0.06 * up), sx = (float) (0.88 - 0.04 * up);
                m.setScale(sx, sy, c, 500);
                m.postTranslate(0, (float) (-60 * up));
                break;
            }
            case SPIN: {
                m.setScale(0.78f, 0.78f, c, c);
                m.postRotate(360 * t, c, c);
                break;
            }
            case BLINK: {
                p.setAlpha((int) (255 * (0.2 + 0.8 * (0.5 + 0.5 * Math.cos(w)))));
                break;
            }
            case HEART: {
                double b1 = Math.max(0, Math.sin(w * 2)) * (t < 0.5 ? 1 : 0.55);
                float s = (float) (0.84 + 0.16 * b1);
                m.setScale(s, s, c, c);
                break;
            }
            case ZOOM_IN: {
                float k = Math.min(1f, t / 0.35f);
                float e = 1 - (1 - k) * (1 - k) * (1 - k);
                float s = Math.max(0.02f, e * (1 + 0.08f * (float) Math.sin(Math.PI * k)));
                m.setScale(s, s, c, c);
                break;
            }
            case DANCE: {
                m.setScale(0.86f, 0.86f, c, c);
                m.postRotate((float) (10 * Math.sin(w * 2)), c, 480);
                m.postTranslate((float) (24 * Math.sin(w)), (float) (-12 * Math.abs(Math.sin(w * 2))));
                break;
            }
            case FLOAT: {
                m.setScale(0.88f, 0.88f, c, c);
                m.postTranslate(0, (float) (18 * Math.sin(w)));
                m.postRotate((float) (4 * Math.sin(w + 1)), c, c);
                break;
            }
            default:
                break;
        }
    }
}
