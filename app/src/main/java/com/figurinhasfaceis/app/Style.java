package com.figurinhasfaceis.app;

import android.graphics.Color;
import android.graphics.Matrix;

/** Tudo o que a pessoa escolheu no editor. */
class Style {
    static final int SHAPE_NORMAL = 0, SHAPE_CIRCLE = 1, SHAPE_ROUNDED = 2, SHAPE_HEART = 3, SHAPE_STAR = 4;

    final Matrix m = new Matrix();   // posição/zoom/giro da foto dentro da figurinha (512x512)
    int shape = SHAPE_NORMAL;
    boolean outline = true;
    int outlineSize = 10;            // em pixels da figurinha
    int outlineColor = Color.WHITE;
    int bg = 0;                      // 0 = transparente
    String text = "";
    int textColor = Color.WHITE;
    boolean textTop = false;
    int textSize = 70;
    int effect = Effects.NONE;
    float speed = 1f;
}
