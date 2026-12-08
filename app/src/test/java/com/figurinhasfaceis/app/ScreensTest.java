package com.figurinhasfaceis.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w400dp-h860dp-xhdpi")
public class ScreensTest {
    static final File OUT = new File("build/shots");

    static void shot(Activity a, String name) throws Exception {
        OUT.mkdirs();
        View v = a.getWindow().getDecorView();
        int w = 800, h = 1720;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        try (FileOutputStream o = new FileOutputStream(new File(OUT, name + ".png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
    }

    static File testPhoto(Activity a) throws Exception {
        Bitmap b = Bitmap.createBitmap(600, 900, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFF203040);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFFFFC080); c.drawCircle(300, 380, 180, p);
        p.setColor(0xFFCC1133); c.drawCircle(300, 700, 220, p);
        File f = new File(a.getCacheDir(), "foto.png");
        try (FileOutputStream o = new FileOutputStream(f)) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
        return f;
    }

    static void waitIdle() throws Exception {
        for (int i = 0; i < 60; i++) { Thread.sleep(100); ShadowLooper.idleMainLooper(); }
    }

    static List<TextView> texts(View v, List<TextView> acc) {
        if (v instanceof TextView) acc.add((TextView) v);
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) texts(((ViewGroup) v).getChildAt(i), acc);
        return acc;
    }

    static void click(Activity a, String text) {
        for (TextView t : texts(a.getWindow().getDecorView(), new ArrayList<>()))
            if (t.getText().toString().equals(text)) {
                View v = t;
                while (!v.isClickable() && v.getParent() instanceof View) v = (View) v.getParent();
                v.performClick(); ShadowLooper.idleMainLooper(); return;
            }
        fail("botão não achado: " + text);
    }

    @Test public void main() throws Exception {
        MainActivity.checkedUpdate = true;
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        waitIdle();
        shot(a, "1_inicio_vazio");
    }

    @Test public void editorAndSave() throws Exception {
        MainActivity.checkedUpdate = true;
        Activity main = Robolectric.buildActivity(MainActivity.class).setup().get();
        File photo = testPhoto(main);
        for (int mode : new int[]{EditorActivity.MODE_STATIC, EditorActivity.MODE_ANIM_PHOTO}) {
            Intent i = new Intent(main, EditorActivity.class).setData(Uri.fromFile(photo)).putExtra(EditorActivity.EXTRA_MODE, mode);
            ActivityController<EditorActivity> c = Robolectric.buildActivity(EditorActivity.class, i).setup();
            EditorActivity e = c.get();
            waitIdle();
            String pre = mode == 0 ? "2_editor_" : "3_animada_";
            shot(e, pre + "a");
            if (mode == 0) {
                click(e, "Formato"); click(e, "❤️ Coração"); click(e, "Ajustar"); click(e, "⬛ Preencher tudo");
                click(e, "Texto"); waitIdle();
                shot(e, pre + "b_texto");
                click(e, "Contorno"); waitIdle(); shot(e, pre + "c_contorno");
                click(e, "Fundo"); waitIdle(); shot(e, pre + "d_fundo");
                click(e, "Borracha"); waitIdle(); shot(e, pre + "e_borracha");
                click(e, "Ajustar"); waitIdle(); shot(e, pre + "f_ajustar");
                click(e, "Formato"); waitIdle(); shot(e, pre + "g_formato");
            }
            click(e, mode == 0 ? "Salvar Figurinha" : "Salvar Figurinha Animada");
            for (int k = 0; k < 40; k++) { Thread.sleep(50); ShadowLooper.idleMainLooper(); }
            if (mode == 0) shot(e, "2_editor_h_salvo");
            for (int k = 0; k < 300 && !e.isFinishing(); k++) { Thread.sleep(100); ShadowLooper.idleMainLooper(100, java.util.concurrent.TimeUnit.MILLISECONDS); }
            assertTrue("não terminou de salvar", e.isFinishing());
        }
        List<File> s = StickerStore.all(main, StickerStore.Kind.STATIC);
        List<File> an = StickerStore.all(main, StickerStore.Kind.ANIMATED);
        assertEquals(1, s.size());
        assertEquals(1, an.size());
        java.nio.file.Files.copy(s.get(0).toPath(), new File(OUT, "figurinha.webp").toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        java.nio.file.Files.copy(an.get(0).toPath(), new File(OUT, "animada.webp").toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        // mais duas de cada pra ver a tela cheia
        StickerStore.save(main, StickerStore.Kind.STATIC, java.nio.file.Files.readAllBytes(s.get(0).toPath()));
        Thread.sleep(5);
        StickerStore.save(main, StickerStore.Kind.STATIC, java.nio.file.Files.readAllBytes(s.get(0).toPath()));
        MainActivity m2 = Robolectric.buildActivity(MainActivity.class).setup().get();
        waitIdle();
        shot(m2, "4_inicio_com_figurinhas");
        Updater.Release r = new Updater.Release(); r.code = 9; r.url = "x";
        java.lang.reflect.Method mt = MainActivity.class.getDeclaredMethod("showUpdateBanner", Updater.Release.class);
        mt.setAccessible(true); mt.invoke(m2, r); waitIdle();
        shot(m2, "5_aviso_atualizacao");
    }
}
