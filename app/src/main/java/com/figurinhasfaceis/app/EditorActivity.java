package com.figurinhasfaceis.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class EditorActivity extends Activity {
    static final String EXTRA_MODE = "mode";
    static final int MODE_STATIC = 0, MODE_ANIM_PHOTO = 1, MODE_ANIM_CLIP = 2;
    static final String RESULT_KIND = "kind";

    private static final String T_EFFECT = "Animação", T_CLIP = "Trecho", T_ADJUST = "Ajustar",
            T_SHAPE = "Formato", T_OUTLINE = "Contorno", T_TEXT = "Texto",
            T_BG = "Fundo", T_ERASER = "Borracha";

    private static final int[] COLORS = {Color.WHITE, Color.BLACK, 0xFFFFD600, 0xFFFF1744, 0xFFFF4081,
            0xFFFF9100, 0xFF00E676, 0xFF2979FF, 0xFF7C4DFF, 0xFF00BCD4, 0xFF8D6E63};

    private int mode;
    private final Style st = new Style();
    private StickerCanvasView canvas;
    private Bitmap original;
    private Clip clip;
    private int clipStart = 0, clipDur = 3000;
    private float rot = 0;
    private LinearLayout tabs, panel;
    private HorizontalScrollView tabScroll;
    private final List<TextView> tabViews = new ArrayList<>();
    private String currentTab;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN);
        mode = getIntent().getIntExtra(EXTRA_MODE, MODE_STATIC);
        buildUi();
        load(getIntent().getData());
    }

    // ---------- tela ----------

    private FrameLayout rootFrame;
    private Confetti confetti;
    private int tabIndex = 0;

    private void buildUi() {
        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        rootFrame = new FrameLayout(this);
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.BG);
        rootFrame.addView(root);

        // Barra de cima branca
        LinearLayout bar = Ui.row(this);
        bar.setBackgroundColor(Color.WHITE);
        bar.setElevation(Ui.dp(this, 2));
        bar.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
        ImageView back = Ui.iconButton(this, R.drawable.ic_back, Ui.TEXT);
        back.setOnClickListener(v -> onBackPressed());
        bar.addView(back);
        bar.addView(Ui.text(this, mode == MODE_STATIC ? "Editar Figurinha" : "Figurinha Animada", 19, 2, Ui.TEXT));
        bar.addView(Ui.spacer(this));
        ImageView share = Ui.iconButton(this, R.drawable.ic_share, Ui.TEXT);
        share.setOnClickListener(v -> sharePreview());
        bar.addView(share);
        ImageView more = Ui.iconButton(this, R.drawable.ic_more, Ui.TEXT);
        more.setOnClickListener(this::moreMenu);
        bar.addView(more);
        root.addView(bar, Ui.matchWrap());

        // Cartão com a figurinha
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int size = Math.min(dm.widthPixels - Ui.dp(this, 56), (int) (dm.heightPixels * 0.40f));
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.stroked(this, Color.WHITE, Ui.BORDER, 18));
        card.setElevation(Ui.dp(this, 3));
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), 0);
        canvas = new StickerCanvasView(this);
        canvas.st = st;
        card.addView(canvas, new LinearLayout.LayoutParams(size, size));
        View line = new View(this);
        line.setBackgroundColor(Ui.BORDER);
        card.addView(line, Ui.margins(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1), this, -10, 10, -10, 0));
        TextView hint = Ui.text(this, "👆 Mover com 1 dedo  •  ✌️ Zoom e girar com 2 dedos", 12, 0, Ui.MUTED);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
        card.addView(hint, Ui.matchWrap());
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.gravity = Gravity.CENTER_HORIZONTAL;
        cp.setMargins(0, Ui.dp(this, 14), 0, Ui.dp(this, 4));
        root.addView(card, cp);
        Anim.popIn(card, 80);

        // Abas
        HorizontalScrollView hs = new HorizontalScrollView(this);
        tabScroll = hs;
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipToPadding(false);
        tabs = Ui.row(this);
        tabs.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 6));
        hs.addView(tabs);
        root.addView(hs, Ui.matchWrap());

        ScrollView sv = new ScrollView(this);
        panel = Ui.column(this);
        panel.setPadding(Ui.dp(this, 18), Ui.dp(this, 4), Ui.dp(this, 18), Ui.dp(this, 12));
        sv.addView(panel);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        // Botão salvar
        LinearLayout bottomBar = Ui.column(this);
        bottomBar.setBackgroundColor(Color.WHITE);
        bottomBar.setElevation(Ui.dp(this, 8));
        bottomBar.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 12));
        LinearLayout save = Ui.button(this, R.drawable.ic_check,
                mode == MODE_STATIC ? "Salvar Figurinha" : "Salvar Figurinha Animada", null, Ui.SAVE);
        save.setOnClickListener(v -> save());
        bottomBar.addView(save, Ui.matchWrap());
        root.addView(bottomBar, Ui.matchWrap());
        Anim.rise(save, 250, 24);

        List<String> names = new ArrayList<>();
        List<Integer> icons = new ArrayList<>();
        if (mode == MODE_ANIM_PHOTO) { names.add(T_EFFECT); icons.add(R.drawable.ic_sparkle); }
        if (mode == MODE_ANIM_CLIP) { names.add(T_CLIP); icons.add(R.drawable.ic_movie); }
        names.add(T_ADJUST); icons.add(R.drawable.ic_edit);
        names.add(T_SHAPE); icons.add(R.drawable.ic_crop);
        names.add(T_OUTLINE); icons.add(R.drawable.ic_circle);
        names.add(T_TEXT); icons.add(R.drawable.ic_text);
        names.add(T_BG); icons.add(R.drawable.ic_drop);
        if (mode != MODE_ANIM_CLIP) { names.add(T_ERASER); icons.add(R.drawable.ic_eraser); }
        for (int i = 0; i < names.size(); i++) {
            String n = names.get(i);
            TextView t = Ui.chip(this, icons.get(i), n);
            t.setOnClickListener(v -> showTab(n));
            Ui.addH(tabs, t, 8);
            tabViews.add(t);
            Anim.rise(t, 200 + 50L * i, 14);
        }

        confetti = new Confetti(this);
        rootFrame.addView(confetti, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(rootFrame);
    }

    @Override public void finish() {
        super.finish();
        overridePendingTransition(R.anim.fade_in_scale, R.anim.slide_down_out);
    }

    private void moreMenu(View anchor) {
        android.widget.PopupMenu m = new android.widget.PopupMenu(this, anchor);
        m.getMenu().add(0, 1, 0, "Centralizar a foto");
        m.getMenu().add(0, 2, 1, "Recomeçar do zero");
        m.setOnMenuItemClickListener(it -> {
            if (canvas.src == null) return true;
            if (it.getItemId() == 1) {
                StickerMaker.fit(st, canvas.src.getWidth(), canvas.src.getHeight(), 0);
                rot = 0;
            } else {
                Style fresh = new Style();
                st.shape = fresh.shape; st.outline = fresh.outline; st.outlineSize = fresh.outlineSize;
                st.outlineColor = fresh.outlineColor; st.bg = fresh.bg; st.text = ""; st.textColor = fresh.textColor;
                st.textTop = false; st.textSize = fresh.textSize; st.speed = 1f;
                if (mode == MODE_ANIM_PHOTO) st.effect = Effects.PULSE;
                if (original != null && mode != MODE_ANIM_CLIP) canvas.src = original.copy(Bitmap.Config.ARGB_8888, true);
                canvas.clearUndo();
                StickerMaker.fit(st, canvas.src.getWidth(), canvas.src.getHeight(), 0);
                rot = 0;
                showTab(currentTab);
            }
            canvas.refresh();
            return true;
        });
        m.show();
    }

    private void sharePreview() {
        if (canvas.src == null) return;
        try {
            java.io.File out = new java.io.File(ShareProvider.dir(this), "figurinha_" + System.currentTimeMillis() + ".png");
            try (java.io.FileOutputStream o = new java.io.FileOutputStream(out)) {
                canvas.preview().compress(Bitmap.CompressFormat.PNG, 100, o);
            }
            Intent i = new Intent(Intent.ACTION_SEND).setType("image/png")
                    .putExtra(Intent.EXTRA_STREAM, ShareProvider.uriFor(out))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "Compartilhar"));
        } catch (Exception e) {
            Ui.alert(this, "Ops", "Não consegui compartilhar.");
        }
    }

    private void load(Uri uri) {
        Ui.Waiting wait = new Ui.Waiting(this, "Abrindo...");
        new Thread(() -> {
            try {
                Bitmap src;
                if (mode == MODE_ANIM_CLIP) {
                    clip = Clip.open(this, uri);
                    clipDur = Math.min(clip.durationMs(), 3000);
                    src = clip.frameAt(0);
                } else {
                    src = StickerMaker.load(this, uri);
                }
                Bitmap s = src;
                runOnUiThread(() -> {
                    wait.dismiss();
                    original = s.copy(Bitmap.Config.ARGB_8888, true);
                    canvas.src = s;
                    StickerMaker.fit(st, s.getWidth(), s.getHeight(), 0);
                    if (mode == MODE_ANIM_PHOTO) st.effect = Effects.PULSE;
                    canvas.refresh();
                    showTab(tabViews.get(0).getText().toString());
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    wait.dismiss();
                    new AlertDialog.Builder(this).setTitle("Ops")
                            .setMessage("Não consegui abrir esse arquivo. Tente outro.")
                            .setPositiveButton("OK", (d, w) -> finish()).setCancelable(false).show();
                });
            }
        }).start();
    }

    private void showTab(String name) {
        int newIndex = 0;
        for (int i = 0; i < tabViews.size(); i++) {
            TextView t = tabViews.get(i);
            boolean sel = t.getText().toString().equals(name);
            Ui.setChipSelected(t, sel);
            if (sel) {
                newIndex = i;
                tabScroll.post(() -> tabScroll.smoothScrollTo(Math.max(0, t.getLeft() - Ui.dp(this, 60)), 0));
            }
        }
        int dir = newIndex >= tabIndex ? 1 : -1;
        tabIndex = newIndex;
        currentTab = name;
        canvas.eraser = false;
        canvas.invalidate();
        panel.removeAllViews();
        switch (name) {
            case T_EFFECT: effectPanel(); break;
            case T_CLIP: clipPanel(); break;
            case T_ADJUST: adjustPanel(); break;
            case T_SHAPE: shapePanel(); break;
            case T_OUTLINE: outlinePanel(); break;
            case T_TEXT: textPanel(); break;
            case T_BG: bgPanel(); break;
            case T_ERASER: eraserPanel(); break;
        }
        Anim.slideIn(panel, dir);
    }

    // ---------- peças dos painéis ----------

    private TextView label(String s) {
        TextView t = Ui.text(this, s, 15, 2, Ui.TEXT);
        t.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 8));
        panel.addView(t);
        return t;
    }

    private TextView labelWithValue(String s, String value) {
        LinearLayout r = Ui.row(this);
        r.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 4));
        r.addView(Ui.text(this, s, 15, 2, Ui.TEXT), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView v = Ui.text(this, value, 14, 1, Ui.TEAL);
        r.addView(v);
        panel.addView(r, Ui.matchWrap());
        return v;
    }

    private void note(String s) {
        TextView t = Ui.text(this, s, 13, 0, Ui.MUTED);
        t.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 4));
        panel.addView(t);
    }

    private void toolRow(String[] names, Runnable[] actions) {
        LinearLayout r = Ui.row(this);
        for (int i = 0; i < names.length; i++) {
            TextView t = Ui.option(this, names[i]);
            Runnable a = actions[i];
            t.setOnClickListener(v -> { a.run(); canvas.refresh(); });
            Ui.addWeighted(r, t, i < names.length - 1 ? 8 : 0);
        }
        panel.addView(r, Ui.margins(Ui.matchWrap(), this, 0, 0, 0, 8));
    }

    /** Grade de opções em que só uma fica marcada. */
    private void choiceGrid(String[] names, int selected, int perRow, java.util.function.IntConsumer pick) {
        List<TextView> all = new ArrayList<>();
        LinearLayout r = null;
        for (int i = 0; i < names.length; i++) {
            if (i % perRow == 0) {
                r = Ui.row(this);
                panel.addView(r, Ui.margins(Ui.matchWrap(), this, 0, 0, 0, 8));
            }
            TextView t = Ui.option(this, names[i]);
            Ui.setOptionSelected(t, i == selected);
            int idx = i;
            t.setOnClickListener(v -> {
                for (TextView o : all) Ui.setOptionSelected(o, o == t);
                pick.accept(idx);
                canvas.refresh();
            });
            all.add(t);
            Ui.addWeighted(r, t, (i % perRow) < perRow - 1 ? 8 : 0);
            Anim.popIn(t, 30L * i);
        }
        int rest = names.length % perRow;
        if (rest != 0 && r != null) for (int i = rest; i < perRow; i++) Ui.addWeighted(r, new View(this), i < perRow - 1 ? 8 : 0);
    }

    /** Duas ou três opções lado a lado, com marcador deslizante. */
    private void segmented(String[] names, int selected, java.util.function.IntConsumer pick) {
        Segmented sg = new Segmented(this, names, null, selected);
        sg.setOnPick(i -> { pick.accept(i); canvas.refresh(); });
        panel.addView(sg, Ui.matchWrap());
    }

    /** Bolinhas de cor (rolam de lado) + arco-íris para escolher qualquer cor. */
    private void swatches(int selected, boolean withNone, java.util.function.IntConsumer pick) {
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout r = Ui.row(this);
        r.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        hs.addView(r);
        List<TextView> all = new ArrayList<>();
        int s = Ui.dp(this, 40);
        List<Integer> cols = new ArrayList<>();
        if (withNone) cols.add(0);
        for (int c : COLORS) cols.add(c);
        cols.add(1); // 1 = arco-íris (escolher)
        int[] current = {selected};
        for (int i = 0; i < cols.size(); i++) {
            int color = cols.get(i);
            TextView v = new TextView(this);
            v.setGravity(Gravity.CENTER);
            v.setTextSize(15);
            if (color == 0) v.setText("🚫");
            v.setTag(color);
            boolean known = false;
            for (int c : cols) if (c == selected) known = true;
            styleSwatch(v, color, color == selected || (color == 1 && !known));
            v.setOnClickListener(x -> {
                if (color == 1) {
                    pickColor(current[0], c -> {
                        current[0] = c;
                        for (TextView o : all) styleSwatch(o, (Integer) o.getTag(), o == x);
                        pick.accept(c);
                        canvas.refresh();
                    });
                    return;
                }
                current[0] = color;
                for (TextView o : all) styleSwatch(o, (Integer) o.getTag(), o == x);
                x.animate().scaleX(1.2f).scaleY(1.2f).setDuration(110).withEndAction(() ->
                        x.animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(new android.view.animation.OvershootInterpolator(3)).start()).start();
                pick.accept(color);
                canvas.refresh();
            });
            all.add(v);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(s, s);
            p.rightMargin = Ui.dp(this, 10);
            r.addView(v, p);
            Anim.popIn(v, 25L * i);
        }
        panel.addView(hs, Ui.matchWrap());
    }

    private void styleSwatch(TextView v, int color, boolean sel) {
        GradientDrawable g;
        if (color == 1) {
            g = new GradientDrawable();
            g.setGradientType(GradientDrawable.SWEEP_GRADIENT);
            g.setColors(new int[]{0xFFFF1744, 0xFFFFEA00, 0xFF00E676, 0xFF00B0FF, 0xFFD500F9, 0xFFFF1744});
        } else {
            g = new GradientDrawable();
            g.setColor(color == 0 ? Color.WHITE : color);
        }
        g.setShape(GradientDrawable.OVAL);
        g.setStroke(Ui.dp(this, sel ? 3 : 1), sel ? Ui.DARK : 0xFFCBD5D1);
        v.setBackground(g);
        v.setScaleX(sel ? 1.08f : 1f);
        v.setScaleY(sel ? 1.08f : 1f);
    }

    /** Janelinha com arco-íris para escolher qualquer cor. */
    private void pickColor(int start, java.util.function.IntConsumer done) {
        LinearLayout l = Ui.column(this);
        l.setPadding(Ui.dp(this, 22), Ui.dp(this, 20), Ui.dp(this, 22), Ui.dp(this, 8));
        l.addView(Ui.text(this, "Escolha a cor", 18, 2, Ui.TEXT));
        View prev = new View(this);
        GradientDrawable pg = Ui.round(start == 0 || start == 1 ? Color.RED : start, Ui.dp(this, 14));
        prev.setBackground(pg);
        l.addView(prev, Ui.margins(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 56)), this, 0, 14, 0, 8));
        float[] hsv = new float[3];
        Color.colorToHSV(start == 0 || start == 1 ? Color.RED : start, hsv);
        float[] cur = {hsv[0], Math.max(0.15f, hsv[1]), Math.max(0.15f, hsv[2])};
        int[] out = {Color.HSVToColor(cur)};
        Runnable upd = () -> { out[0] = Color.HSVToColor(cur); pg.setColor(out[0]); };
        String[] labels = {"Cor", "Força da cor", "Claridade"};
        for (int k = 0; k < 3; k++) {
            l.addView(Ui.text(this, labels[k], 14, 1, Ui.MUTED), Ui.margins(Ui.matchWrap(), this, 0, 8, 0, 0));
            SeekBar sb = new SeekBar(this);
            Ui.tintSeek(sb);
            int kk = k;
            sb.setMax(k == 0 ? 360 : 100);
            sb.setProgress(k == 0 ? Math.round(cur[0]) : Math.round(cur[k] * 100));
            if (k == 0) {
                GradientDrawable rb = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                        new int[]{0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000});
                rb.setCornerRadius(Ui.dp(this, 6));
                sb.setProgressDrawable(rb);
            }
            sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                public void onProgressChanged(SeekBar s, int p, boolean u) { cur[kk] = kk == 0 ? p : p / 100f; upd.run(); }
                public void onStartTrackingTouch(SeekBar s) { }
                public void onStopTrackingTouch(SeekBar s) { }
            });
            l.addView(sb, Ui.margins(Ui.matchWrap(), this, 0, 4, 0, 4));
        }
        upd.run();
        Ui.show(Ui.dialog(this).setView(l).setPositiveButton("Usar essa cor", (d, w) -> done.accept(out[0]))
                .setNegativeButton("Cancelar", null));
    }

    private SeekBar slider(int max, int value, java.util.function.IntConsumer onChange) {
        SeekBar sb = new SeekBar(this);
        Ui.tintSeek(sb);
        sb.setMax(max);
        sb.setProgress(value);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean user) { if (user) { onChange.accept(p); canvas.refresh(); } }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { }
        });
        panel.addView(sb, Ui.matchWrap());
        return sb;
    }

    private static String pct(int p, int max) { return Math.round(p * 100f / max) + "%"; }

    // ---------- painéis ----------

    private void effectPanel() {
        label("Escolha a animação:");
        String[] names = new String[Effects.NAMES.length - 1];
        System.arraycopy(Effects.NAMES, 1, names, 0, names.length);
        choiceGrid(names, st.effect - 1, 2, i -> st.effect = i + 1);
        int v0 = Math.round((st.speed - 0.4f) / 2.1f * 100);
        TextView val = labelWithValue("Velocidade", pct(v0, 100));
        slider(100, v0, p -> { st.speed = 0.4f + 2.1f * p / 100f; val.setText(pct(p, 100)); });
    }

    private void clipPanel() {
        int total = clip.durationMs();
        TextView startV = labelWithValue("Começa em", "");
        SeekBar startSb = slider(Math.max(0, total - 500) / 100, clipStart / 100, p -> { });
        TextView durV = labelWithValue("Duração", "");
        SeekBar durSb = slider(50, (clipDur - 1000) / 100, p -> { });
        note("Dica: até 5 segundos fica com melhor qualidade.");
        Runnable upd = () -> {
            clipDur = Math.min(clipDur, Math.max(500, total - clipStart));
            startV.setText(fmt(clipStart));
            durV.setText(fmt(clipDur));
        };
        upd.run();
        startSb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) { clipStart = p * 100; upd.run(); }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { loadClipFrame(); }
        });
        durSb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) { clipDur = 1000 + p * 100; upd.run(); }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { }
        });
    }

    private static String fmt(int ms) {
        return String.format(java.util.Locale.US, "%.1f s", ms / 1000f).replace('.', ',');
    }

    private void loadClipFrame() {
        int at = clipStart;
        new Thread(() -> {
            Bitmap f = clip.frameAt(at);
            runOnUiThread(() -> { canvas.src = f; canvas.refresh(); });
        }).start();
    }

    private void adjustPanel() {
        label("Tamanho e posição");
        int w = canvas.src.getWidth(), h = canvas.src.getHeight();
        toolRow(new String[]{"🖼️ Foto inteira", "⬛ Preencher tudo"}, new Runnable[]{
                () -> StickerMaker.fit(st, w, h, rot),
                () -> StickerMaker.fill(st, w, h, rot)});
        toolRow(new String[]{"➖ Diminuir", "➕ Aumentar"}, new Runnable[]{
                () -> st.m.postScale(0.9f, 0.9f, 256, 256),
                () -> st.m.postScale(1.1f, 1.1f, 256, 256)});
        toolRow(new String[]{"↺ Girar", "↻ Girar", "⇋ Espelhar"}, new Runnable[]{
                () -> { st.m.postRotate(-90, 256, 256); rot -= 90; },
                () -> { st.m.postRotate(90, 256, 256); rot += 90; },
                () -> st.m.postScale(-1, 1, 256, 256)});
        label("Mover um pouquinho");
        toolRow(new String[]{"⬅️", "⬆️", "⬇️", "➡️"}, new Runnable[]{
                () -> st.m.postTranslate(-12, 0), () -> st.m.postTranslate(0, -12),
                () -> st.m.postTranslate(0, 12), () -> st.m.postTranslate(12, 0)});
    }

    private void shapePanel() {
        label("Formato da figurinha");
        choiceGrid(new String[]{"⬜ Normal", "⚪ Redonda", "▢ Cantos redondos", "❤️ Coração", "⭐ Estrela"},
                st.shape, 2, i -> st.shape = i);
        note("Dica: no Coração, Estrela ou Redonda, use \"Preencher tudo\" em Ajustar.");
    }

    private void outlinePanel() {
        label("Contorno em volta");
        segmented(new String[]{"Com contorno", "Sem contorno"}, st.outline ? 0 : 1, i -> st.outline = i == 0);
        TextView val = labelWithValue("Grossura", pct(st.outlineSize - 2, 18));
        slider(18, st.outlineSize - 2, p -> { st.outlineSize = p + 2; st.outline = true; val.setText(pct(p, 18)); });
        label("Cor do contorno");
        swatches(st.outlineColor, false, c -> { st.outlineColor = c; st.outline = true; });
    }

    private void textPanel() {
        label("Texto na figurinha");
        EditText et = new EditText(this);
        et.setText(st.text);
        et.setHint("Ex: Bom dia! 😍");
        et.setTextSize(16);
        et.setTextColor(Ui.TEXT);
        et.setMaxLines(3);
        et.setBackground(Ui.stroked(this, Color.WHITE, Ui.BORDER, 12));
        et.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        et.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence c, int i, int j, int k) { }
            public void onTextChanged(CharSequence c, int i, int j, int k) { }
            public void afterTextChanged(Editable e) { st.text = e.toString(); canvas.refresh(); }
        });
        panel.addView(et, Ui.matchWrap());
        label("Posição do texto");
        segmented(new String[]{"⬆️ Em cima", "⬇️ Embaixo"}, st.textTop ? 0 : 1, i -> st.textTop = i == 0);
        TextView val = labelWithValue("Tamanho da letra", pct(st.textSize - 30, 80));
        slider(80, st.textSize - 30, p -> { st.textSize = p + 30; val.setText(pct(p, 80)); });
        label("Cor do texto");
        swatches(st.textColor, false, c -> st.textColor = c);
    }

    private void bgPanel() {
        label("Cor de fundo");
        note("🚫 = sem fundo (transparente). O fundo aparece onde não tem foto.");
        swatches(st.bg, true, c -> st.bg = c);
    }

    private void eraserPanel() {
        canvas.eraser = true;
        note("Passe o dedo na figurinha pra apagar o que não quer (o fundo, por exemplo). Nesta aba o dedo apaga em vez de mover.");
        TextView val = labelWithValue("Tamanho da borracha", pct(canvas.brush - 6, 70));
        slider(70, canvas.brush - 6, p -> { canvas.brush = p + 6; val.setText(pct(p, 70)); });
        panel.addView(new View(this), new LinearLayout.LayoutParams(1, Ui.dp(this, 8)));
        toolRow(new String[]{"↶ Desfazer", "♻️ Foto original"}, new Runnable[]{
                () -> { if (!canvas.undo()) Toast.makeText(this, "Nada pra desfazer", Toast.LENGTH_SHORT).show(); },
                () -> { canvas.src = original.copy(Bitmap.Config.ARGB_8888, true); canvas.clearUndo(); }});
        note("Dica: dê zoom com 2 dedos em Ajustar pra apagar os detalhes com mais cuidado.");
    }

    // ---------- salvar ----------

    private void save() {
        if (canvas.src == null) return;
        canvas.eraser = false;
        Ui.Waiting wait = new Ui.Waiting(this, "Criando sua figurinha...");
        Bitmap src = canvas.src;
        new Thread(() -> {
            try {
                StickerStore.Kind kind;
                byte[] data;
                if (mode == MODE_STATIC) {
                    kind = StickerStore.Kind.STATIC;
                    data = StickerMaker.staticWebp(StickerMaker.compose(src, st));
                } else {
                    kind = StickerStore.Kind.ANIMATED;
                    List<Bitmap> frames = new ArrayList<>();
                    int frameMs;
                    if (mode == MODE_ANIM_PHOTO) {
                        Bitmap s = StickerMaker.compose(src, st);
                        Matrix fx = new Matrix();
                        Paint pt = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
                        for (int i = 0; i < Effects.FRAMES; i++) {
                            Bitmap f = Bitmap.createBitmap(StickerMaker.SIZE, StickerMaker.SIZE, Bitmap.Config.ARGB_8888);
                            Effects.apply(st.effect, i / (float) Effects.FRAMES, fx, pt);
                            new Canvas(f).drawBitmap(s, fx, pt);
                            frames.add(f);
                        }
                        frameMs = Effects.loopMs(st.speed) / Effects.FRAMES;
                    } else {
                        frameMs = 100;
                        int n = Math.max(2, clipDur / frameMs);
                        for (int i = 0; i < n; i++) {
                            frames.add(StickerMaker.compose(clip.frameAt(clipStart + i * frameMs), st));
                            int pc = i * 100 / n;
                            runOnUiThread(() -> wait.set("Lendo o vídeo... " + pc + "%"));
                        }
                    }
                    data = StickerMaker.animatedWebp(frames, frameMs,
                            pc -> runOnUiThread(() -> wait.set("Criando a animação... " + pc + "%")));
                }
                StickerStore.save(this, kind, data);
                runOnUiThread(() -> { wait.dismiss(); celebrate(kind); });
            } catch (Throwable e) {
                runOnUiThread(() -> {
                    wait.dismiss();
                    Ui.alert(this, "Ops", mode == MODE_ANIM_CLIP
                            ? "Não consegui criar. Tente um trecho mais curto."
                            : "Não consegui salvar a figurinha. Tente de novo.");
                });
            }
        }).start();
    }

    /** Confete + selo de "pronto" e volta para o início. */
    private void celebrate(StickerStore.Kind kind) {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(0x66000000);
        overlay.setClickable(true);
        LinearLayout box = Ui.column(this);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setBackground(Ui.round(Color.WHITE, Ui.dp(this, 26)));
        box.setPadding(Ui.dp(this, 30), Ui.dp(this, 26), Ui.dp(this, 30), Ui.dp(this, 24));
        FrameLayout circle = new FrameLayout(this);
        GradientDrawable cg = new GradientDrawable();
        cg.setShape(GradientDrawable.OVAL);
        cg.setColor(Ui.SAVE);
        circle.setBackground(cg);
        ImageView ok = Ui.iconView(this, R.drawable.ic_check, Color.WHITE, 44);
        FrameLayout.LayoutParams op = new FrameLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44));
        op.gravity = Gravity.CENTER;
        circle.addView(ok, op);
        box.addView(circle, new LinearLayout.LayoutParams(Ui.dp(this, 78), Ui.dp(this, 78)));
        TextView t = Ui.text(this, "Figurinha salva!", 20, 2, Ui.TEXT);
        box.addView(t, Ui.margins(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT), this, 0, 14, 0, 0));
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.gravity = Gravity.CENTER;
        overlay.addView(box, bp);
        rootFrame.addView(overlay, rootFrame.getChildCount() - 1,
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlay.setAlpha(0f);
        overlay.animate().alpha(1f).setDuration(200).start();
        Anim.popIn(box, 60);
        ok.setScaleX(0f);
        ok.setScaleY(0f);
        ok.animate().scaleX(1f).scaleY(1f).setStartDelay(300).setDuration(420)
                .setInterpolator(new android.view.animation.OvershootInterpolator(3f)).start();
        confetti.post(() -> confetti.burst(confetti.getWidth() / 2f, confetti.getHeight() / 2f, 140));
        rootFrame.postDelayed(() -> {
            setResult(RESULT_OK, new Intent().putExtra(RESULT_KIND, kind.name()));
            finish();
        }, 1500);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (clip != null) clip.release();
    }
}
