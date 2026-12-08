package com.figurinhasfaceis.app;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

/** Animações pequenas que deixam o app gostoso de usar. */
class Anim {
    /** Encolhe um pouquinho quando aperta e volta com "mola". */
    @SuppressLint("ClickableViewAccessibility")
    static void press(View v) {
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(0.94f).scaleY(0.94f).setDuration(90)
                            .setInterpolator(new DecelerateInterpolator()).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().scaleX(1f).scaleY(1f).setDuration(320)
                            .setInterpolator(new OvershootInterpolator(3f)).start();
                    break;
            }
            return false;
        });
    }

    /** Aparece crescendo, com atraso (para fazer "cascata"). */
    static void popIn(View v, long delay) {
        v.setAlpha(0f);
        v.setScaleX(0.7f);
        v.setScaleY(0.7f);
        v.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(delay).setDuration(420)
                .setInterpolator(new OvershootInterpolator(1.6f)).start();
    }

    /** Sobe suavemente enquanto aparece. */
    static void rise(View v, long delay, float dyDp) {
        float dy = dyDp * v.getResources().getDisplayMetrics().density;
        v.setAlpha(0f);
        v.setTranslationY(dy);
        v.animate().alpha(1f).translationY(0f).setStartDelay(delay).setDuration(480)
                .setInterpolator(new DecelerateInterpolator(2f)).start();
    }

    /** Entra deslizando de lado (troca de aba). */
    static void slideIn(View v, int dir) {
        float dx = 28 * v.getResources().getDisplayMetrics().density * dir;
        v.setAlpha(0f);
        v.setTranslationX(dx);
        v.animate().alpha(1f).translationX(0f).setStartDelay(0).setDuration(260)
                .setInterpolator(new DecelerateInterpolator(2f)).start();
    }

    /** "Respira" sem parar (chama atenção para o botão). */
    static ObjectAnimator breathe(View v) {
        ObjectAnimator a = ObjectAnimator.ofPropertyValuesHolder(v,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.035f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.035f));
        a.setDuration(900);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.setRepeatMode(ValueAnimator.REVERSE);
        a.start();
        return a;
    }

    /** Balança rapidinho (ex.: botão bloqueado). */
    static void shake(View v) {
        float d = 8 * v.getResources().getDisplayMetrics().density;
        ObjectAnimator.ofFloat(v, View.TRANSLATION_X, 0, d, -d, d * 0.6f, -d * 0.6f, d * 0.3f, 0)
                .setDuration(420).start();
    }
}
