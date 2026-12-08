package com.figurinhasfaceis.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.graphics.drawable.AnimatedImageDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {
    private static final int REQ_PHOTO = 1, REQ_ANIM_PHOTO = 2, REQ_CLIP = 3, REQ_EDIT = 4, REQ_WA = 5;
    static boolean checkedUpdate = false;

    private StickerStore.Kind tab = StickerStore.Kind.STATIC;
    private final List<File> items = new ArrayList<>();
    private final Map<String, Drawable> cache = new HashMap<>();
    private BaseAdapter adapter;
    private Segmented seg;
    private GridView grid;
    private View empty;
    private FrameLayout bottom;
    private LinearLayout updateBanner;
    private Confetti confetti;
    private boolean animateGrid = true;
    private Updater.Release release;

    private ImageView bell;
    private View bellDot;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.CREAM);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.CREAM);
        LinearLayout page = Ui.column(this);
        root.addView(page);

        // Cabeçalho: nome + sininho de novidades
        LinearLayout header = Ui.row(this);
        header.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 4));
        LinearLayout titles = Ui.column(this);
        TextView title = Ui.text(this, "Colou", 32, 2, Ui.INK);
        titles.addView(title);
        TextView sub = Ui.text(this, "Suas figurinhas vivas ✨", 14, 1, 0xFF6B655B);
        titles.addView(sub);
        header.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        FrameLayout bellBox = new FrameLayout(this);
        bell = Ui.iconButton(this, R.drawable.ic_bell, Ui.INK);
        bell.setOnClickListener(v -> settings());
        bellBox.addView(bell);
        bellDot = new View(this);
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(0xFF2EC4D6);
        dot.setStroke(Ui.dp(this, 1.5f), Ui.INK);
        bellDot.setBackground(dot);
        bellDot.setVisibility(View.GONE);
        FrameLayout.LayoutParams dp = new FrameLayout.LayoutParams(Ui.dp(this, 11), Ui.dp(this, 11));
        dp.gravity = Gravity.TOP | Gravity.END;
        dp.setMargins(0, Ui.dp(this, 9), Ui.dp(this, 9), 0);
        bellBox.addView(bellDot, dp);
        header.addView(bellBox);
        page.addView(header, Ui.matchWrap());

        // Aviso de atualização (escondido até ter uma)
        updateBanner = Ui.row(this);
        updateBanner.setVisibility(View.GONE);
        page.addView(updateBanner, Ui.margins(Ui.matchWrap(), this, 16, 10, 16, 0));

        // Cartões de criar
        LinearLayout cards = Ui.row(this);
        View c1 = card(R.drawable.ic_image_outline, "Figurinha", "De uma foto ou galeria", 0xFF86E89F, 0xFFB9F3CB);
        c1.setOnClickListener(v -> pick("image/*", REQ_PHOTO));
        View c2 = card(R.drawable.ic_sparkle, "Animada", "Foto, vídeo ou GIF", 0xFFC7A4FF, 0xFFFF8FCB);
        c2.setOnClickListener(v -> chooseAnimated());
        Ui.addWeighted(cards, c1, 12);
        Ui.addWeighted(cards, c2, 0);
        page.addView(cards, Ui.margins(Ui.matchWrap(), this, 16, 14, 16, 0));

        // Abas Normais / Animadas
        seg = new Segmented(this, new String[]{"Normais (0)", "Animadas (0)"},
                new int[]{R.drawable.ic_check_circle, R.drawable.ic_sparkle}, 0, Ui.CYAN);
        seg.setOnPick(i -> {
            tab = i == 0 ? StickerStore.Kind.STATIC : StickerStore.Kind.ANIMATED;
            animateGrid = true;
            refresh();
        });
        page.addView(seg, Ui.margins(Ui.matchWrap(), this, 16, 14, 16, 2));

        // Grade de figurinhas + estado vazio
        FrameLayout gridBox = new FrameLayout(this);
        grid = new GridView(this);
        grid.setNumColumns(2);
        grid.setVerticalSpacing(Ui.dp(this, 12));
        grid.setHorizontalSpacing(Ui.dp(this, 12));
        grid.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        grid.setClipToPadding(false);
        grid.setVerticalScrollBarEnabled(false);
        grid.setSelector(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        adapter = new GridAdapter();
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((p, v, pos, id) -> {
            if (pos >= items.size()) createForTab(); else preview(items.get(pos));
        });
        grid.setOnItemLongClickListener((p, v, pos, id) -> {
            if (pos < items.size()) confirmDelete(items.get(pos), v);
            return true;
        });
        gridBox.addView(grid);
        empty = emptyState();
        gridBox.addView(empty, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        page.addView(gridBox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        // Rodapé
        bottom = new FrameLayout(this);
        bottom.setBackgroundColor(Ui.CREAM);
        bottom.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 16));
        page.addView(bottom, Ui.matchWrap());

        confetti = new Confetti(this);
        root.addView(confetti, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        Anim.rise(title, 40, 14);
        Anim.rise(sub, 110, 14);
        Anim.popIn(c1, 180);
        Anim.popIn(c2, 270);
        Anim.rise(seg, 360, 18);
    }

    private void createForTab() {
        if (tab == StickerStore.Kind.STATIC) pick("image/*", REQ_PHOTO); else chooseAnimated();
    }

    private View card(int icon, String title, String subtitle, int c1, int c2) {
        LinearLayout c = Ui.column(this);
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14));
        Ui.brutal(c, new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2}), 18, 5);
        c.setClickable(true);
        c.addView(Ui.iconView(this, icon, Ui.INK, 34));
        TextView t = Ui.text(this, title, 18, 2, Ui.INK);
        t.setCompoundDrawables(Ui.icon(this, R.drawable.ic_add, Ui.INK, 19), null, null, null);
        t.setCompoundDrawablePadding(Ui.dp(this, 3));
        t.setPadding(0, Ui.dp(this, 16), 0, 0);
        t.setSingleLine(true);
        c.addView(t);
        TextView s = Ui.text(this, subtitle, 12, 1, 0xCC141414);
        s.setPadding(Ui.dp(this, 2), Ui.dp(this, 2), 0, 0);
        c.addView(s);
        Anim.press(c);
        return c;
    }

    private View emptyState() {
        LinearLayout l = Ui.column(this);
        l.setGravity(Gravity.CENTER);
        l.setPadding(Ui.dp(this, 32), 0, Ui.dp(this, 32), Ui.dp(this, 20));
        EmptyArt art = new EmptyArt(this);
        l.addView(art, new LinearLayout.LayoutParams(Ui.dp(this, 190), Ui.dp(this, 150)));
        TextView t = Ui.text(this, "Nenhuma figurinha ainda", 19, 2, Ui.INK);
        t.setGravity(Gravity.CENTER);
        t.setTag("emptyTitle");
        l.addView(t, Ui.margins(Ui.matchWrap(), this, 0, 8, 0, 6));
        TextView s = Ui.text(this, "Toque em um cartão acima para criar a primeira! 👆", 14, 0, 0xFF6B655B);
        s.setGravity(Gravity.CENTER);
        l.addView(s, Ui.matchWrap());
        return l;
    }

    @Override protected void onResume() {
        super.onResume();
        refresh();
        if (!checkedUpdate) {
            checkedUpdate = true;
            checkUpdate(false);
        }
    }

    private void refresh() {
        int ns = StickerStore.all(this, StickerStore.Kind.STATIC).size();
        int na = StickerStore.all(this, StickerStore.Kind.ANIMATED).size();
        seg.setLabel(0, "Normais (" + ns + ")");
        seg.setLabel(1, "Animadas (" + na + ")");
        seg.setSelected(tab == StickerStore.Kind.STATIC ? 0 : 1, false);
        items.clear();
        items.addAll(StickerStore.all(this, tab));
        adapter.notifyDataSetChanged();
        int n = items.size();
        boolean wasHidden = empty.getVisibility() != View.VISIBLE;
        empty.setVisibility(n == 0 ? View.VISIBLE : View.GONE);
        if (n == 0) {
            ((TextView) empty.findViewWithTag("emptyTitle")).setText(
                    tab == StickerStore.Kind.STATIC ? "Nenhuma figurinha ainda" : "Nenhuma animada ainda");
            if (wasHidden) Anim.rise(empty, 0, 24);
        }
        buildBottom(n);
    }

    private void buildBottom(int n) {
        bottom.removeAllViews();
        LinearLayout btn;
        if (n < StickerStore.MIN_PACK) {
            int falta = StickerStore.MIN_PACK - n;
            btn = Ui.button(this, 0, "Faça mais " + falta + " para mandar pro WhatsApp", null, Ui.LAVENDER);
            btn.setOnClickListener(v -> Anim.shake(v));
        } else {
            btn = Ui.button(this, R.drawable.ic_whatsapp, "Adicionar ao WhatsApp (" + n + ")", null, Ui.GREEN_POP);
            btn.setOnClickListener(v -> addToWhatsApp());
        }
        bottom.addView(btn);
        Anim.rise(btn, 0, 16);
    }

    private class GridAdapter extends BaseAdapter {
        public int getCount() { return items.isEmpty() ? 0 : items.size() + 1; }
        public Object getItem(int i) { return i < items.size() ? items.get(i) : null; }
        public long getItemId(int i) { return i; }
        public int getViewTypeCount() { return 2; }
        public int getItemViewType(int i) { return i < items.size() ? 0 : 1; }

        public View getView(int i, View cv, ViewGroup parent) {
            int w = parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight();
            int s = w > 0 ? (w - Ui.dp(MainActivity.this, 12)) / 2 : Ui.dp(MainActivity.this, 150);
            if (i >= items.size()) {
                TextView t = cv instanceof TextView ? (TextView) cv : Ui.text(MainActivity.this, "Criar", 17, 2, Ui.INK);
                t.setGravity(Gravity.CENTER);
                android.text.SpannableString sp = new android.text.SpannableString("\u00A0 Criar");
                int align = Build.VERSION.SDK_INT >= 29 ? android.text.style.DynamicDrawableSpan.ALIGN_CENTER
                        : android.text.style.DynamicDrawableSpan.ALIGN_BASELINE;
                sp.setSpan(new android.text.style.ImageSpan(Ui.icon(MainActivity.this, R.drawable.ic_add, Ui.INK, 20), align),
                        0, 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                t.setText(sp);
                t.setLayoutParams(new AbsListView.LayoutParams(s, s));
                t.setPadding(0, 0, 0, 0);
                Ui.brutal(t, Ui.CREAM, 16, 4);
                if (animateGrid && cv == null) Anim.popIn(t, 45L * i);
                animateGrid = false;
                return t;
            }
            ImageView iv = cv instanceof ImageView ? (ImageView) cv : new ImageView(MainActivity.this);
            iv.setLayoutParams(new AbsListView.LayoutParams(s, s));
            int p = Ui.dp(MainActivity.this, 12);
            iv.setPadding(p, p, p, p);
            Ui.brutal(iv, Color.WHITE, 16, 4);
            iv.setImageDrawable(drawable(items.get(i)));
            if (animateGrid && cv == null) Anim.popIn(iv, 45L * i);
            return iv;
        }
    }

    private Drawable drawable(File f) {
        Drawable d = cache.get(f.getPath());
        if (d != null) return d;
        try {
            if (Build.VERSION.SDK_INT >= 28) {
                d = ImageDecoder.decodeDrawable(ImageDecoder.createSource(f), (dec, info, src) -> dec.setTargetSize(256, 256));
                if (d instanceof AnimatedImageDrawable) ((AnimatedImageDrawable) d).start();
            }
        } catch (Exception ignored) { }
        if (d == null) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = 2;
            d = new BitmapDrawable(getResources(), BitmapFactory.decodeFile(f.getPath(), o));
        }
        cache.put(f.getPath(), d);
        return d;
    }

    // ---------- ver uma figurinha ----------

    private void preview(File f) {
        LinearLayout l = Ui.column(this);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.setPadding(Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 16));
        ImageView big = new ImageView(this);
        Drawable d = null;
        try {
            if (Build.VERSION.SDK_INT >= 28) {
                d = ImageDecoder.decodeDrawable(ImageDecoder.createSource(f));
                if (d instanceof AnimatedImageDrawable) ((AnimatedImageDrawable) d).start();
            }
        } catch (Exception ignored) { }
        if (d == null) d = new BitmapDrawable(getResources(), BitmapFactory.decodeFile(f.getPath()));
        big.setImageDrawable(d);
        l.addView(big, new LinearLayout.LayoutParams(Ui.dp(this, 230), Ui.dp(this, 230)));
        Anim.popIn(big, 60);
        LinearLayout row = Ui.row(this);
        LinearLayout share = Ui.button(this, R.drawable.ic_share, "Enviar", null, Ui.CYAN);
        LinearLayout del = Ui.button(this, R.drawable.ic_delete, "Apagar", null, 0xFFFF8A8A);
        Ui.addWeighted(row, share, 10);
        Ui.addWeighted(row, del, 0);
        l.addView(row, Ui.margins(Ui.matchWrap(), this, 0, 18, 0, 0));
        AlertDialog dlg = Ui.show(Ui.dialog(this).setView(l));
        share.setOnClickListener(v -> { dlg.dismiss(); share(f); });
        del.setOnClickListener(v -> { dlg.dismiss(); confirmDelete(f, null); });
    }

    private void share(File f) {
        try {
            File out = new File(ShareProvider.dir(this), "figurinha_" + System.currentTimeMillis() + ".webp");
            java.nio.file.Files.copy(f.toPath(), out.toPath());
            Intent i = new Intent(Intent.ACTION_SEND).setType("image/webp")
                    .putExtra(Intent.EXTRA_STREAM, ShareProvider.uriFor(out))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "Enviar figurinha"));
        } catch (Exception e) {
            Ui.alert(this, "Ops", "Não consegui compartilhar.");
        }
    }

    private void confirmDelete(File f, View tile) {
        Ui.show(Ui.dialog(this).setTitle("Apagar essa figurinha?")
                .setPositiveButton("Apagar", (d, w) -> {
                    Runnable go = () -> {
                        StickerStore.delete(this, f);
                        cache.remove(f.getPath());
                        refresh();
                    };
                    if (tile != null) tile.animate().scaleX(0f).scaleY(0f).alpha(0f).setDuration(220).withEndAction(go).start();
                    else go.run();
                })
                .setNegativeButton("Não", null));
    }

    // ---------- criar ----------

    private void chooseAnimated() {
        LinearLayout l = Ui.column(this);
        l.setPadding(Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 12));
        l.addView(Ui.text(this, "Figurinha animada de...", 19, 2, Ui.INK));
        LinearLayout a = Ui.button(this, R.drawable.ic_image_outline, "Foto com efeito", "pulsar, balançar, girar, dançar...", 0xFFFFB3D9);
        LinearLayout b = Ui.button(this, R.drawable.ic_movie, "Vídeo ou GIF", "escolha um trecho de até 6 segundos", Ui.YELLOW);
        l.addView(a, Ui.margins(Ui.matchWrap(), this, 0, 16, 0, 10));
        l.addView(b, Ui.matchWrap());
        Anim.rise(a, 80, 16);
        Anim.rise(b, 160, 16);
        AlertDialog d = Ui.show(Ui.dialog(this).setView(l));
        a.setOnClickListener(v -> { d.dismiss(); pick("image/*", REQ_ANIM_PHOTO); });
        b.setOnClickListener(v -> { d.dismiss(); pick("video/*|image/gif", REQ_CLIP); });
    }

    private void pick(String types, int req) {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        String[] t = types.split("\\|");
        if (t.length > 1) {
            i.setType("*/*");
            i.putExtra(Intent.EXTRA_MIME_TYPES, t);
        } else i.setType(t[0]);
        try {
            startActivityForResult(Intent.createChooser(i, "Escolha o arquivo"), req);
        } catch (ActivityNotFoundException e) {
            Ui.alert(this, "Ops", "Não achei a galeria.");
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_PHOTO || req == REQ_ANIM_PHOTO || req == REQ_CLIP) {
            if (res != RESULT_OK || data == null || data.getData() == null) return;
            Uri uri = data.getData();
            int mode = req == REQ_PHOTO ? EditorActivity.MODE_STATIC
                    : req == REQ_ANIM_PHOTO ? EditorActivity.MODE_ANIM_PHOTO : EditorActivity.MODE_ANIM_CLIP;
            Intent e = new Intent(this, EditorActivity.class);
            e.setData(uri);
            e.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            e.putExtra(EditorActivity.EXTRA_MODE, mode);
            startActivityForResult(e, REQ_EDIT);
            overridePendingTransition(R.anim.slide_up_in, R.anim.fade_out_scale);
        } else if (req == REQ_EDIT && res == RESULT_OK && data != null) {
            tab = StickerStore.Kind.valueOf(data.getStringExtra(EditorActivity.RESULT_KIND));
            animateGrid = true;
            refresh();
            int n = items.size();
            if (n == StickerStore.MIN_PACK) {
                confetti.post(() -> confetti.burst(confetti.getWidth() / 2f, confetti.getHeight() * 0.75f, 120));
                Toast.makeText(this, "Agora já dá pra mandar pro WhatsApp! 🎉", Toast.LENGTH_LONG).show();
            }
        } else if (req == REQ_WA) {
            if (res == RESULT_OK) {
                confetti.burst(confetti.getWidth() / 2f, confetti.getHeight() * 0.8f, 150);
                Toast.makeText(this, "Pronto! Abra o WhatsApp e veja suas figurinhas 🎉", Toast.LENGTH_LONG).show();
            } else if (data != null && data.getStringExtra("validation_error") != null) {
                Ui.alert(this, "O WhatsApp recusou", data.getStringExtra("validation_error"));
            }
        }
    }

    // ---------- WhatsApp ----------

    private void addToWhatsApp() {
        List<Integer> ready = StickerStore.readyPacks(this, tab);
        if (ready.isEmpty()) return;
        if (ready.size() == 1) { sendPack(ready.get(0)); return; }
        String[] names = new String[ready.size()];
        for (int i = 0; i < names.length; i++) names[i] = StickerStore.packName(tab, ready.get(i));
        Ui.show(Ui.dialog(this).setTitle("Qual pacote? (cada um tem até 30)")
                .setItems(names, (d, w) -> sendPack(ready.get(w))));
    }

    private void sendPack(int idx) {
        Intent i = new Intent("com.whatsapp.intent.action.ENABLE_STICKER_PACK");
        i.putExtra("sticker_pack_id", StickerStore.packId(tab, idx));
        i.putExtra("sticker_pack_authority", StickerStore.AUTHORITY);
        i.putExtra("sticker_pack_name", StickerStore.packName(tab, idx));
        try {
            startActivityForResult(i, REQ_WA);
        } catch (ActivityNotFoundException e) {
            Ui.alert(this, "Ops", "Não achei o WhatsApp neste celular.");
        }
    }

    // ---------- atualização ----------

    private void settings() {
        LinearLayout l = Ui.column(this);
        l.setPadding(Ui.dp(this, 22), Ui.dp(this, 22), Ui.dp(this, 22), Ui.dp(this, 16));
        l.addView(Ui.text(this, "Colou", 22, 2, Ui.INK));
        l.addView(Ui.text(this, "Você está na versão " + Updater.currentName(this), 15, 0, Ui.MUTED),
                Ui.margins(Ui.matchWrap(), this, 0, 4, 0, 18));
        LinearLayout b = Ui.button(this, R.drawable.ic_download,
                release != null ? "Atualizar agora" : "Procurar atualização", null, release != null ? Ui.YELLOW : Ui.CYAN);
        l.addView(b, Ui.matchWrap());
        AlertDialog d = Ui.show(Ui.dialog(this).setView(l));
        b.setOnClickListener(v -> { d.dismiss(); if (release != null) doUpdate(); else checkUpdate(true); });
    }

    private void checkUpdate(boolean userAsked) {
        Ui.Waiting w = userAsked ? new Ui.Waiting(this, "Procurando versão nova...") : null;
        new Thread(() -> {
            Updater.Release r = null;
            Exception err = null;
            try { r = Updater.check(this); } catch (Exception e) { err = e; }
            Updater.Release fr = r;
            Exception fe = err;
            runOnUiThread(() -> {
                if (isFinishing()) return;
                if (w != null) w.dismiss();
                if (fr != null) showUpdateBanner(fr);
                else if (userAsked) Ui.alert(this, fe != null ? "Sem internet?" : "Tudo certo! ✅",
                        fe != null ? "Não consegui procurar agora. Confira a internet e tente de novo."
                                : "Você já está com a versão mais nova.");
            });
        }).start();
    }

    private void showUpdateBanner(Updater.Release r) {
        release = r;
        updateBanner.removeAllViews();
        updateBanner.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        Ui.brutal(updateBanner, Ui.YELLOW, 16, 4);
        bellDot.setVisibility(View.VISIBLE);
        Anim.popIn(bellDot, 200);
        TextView t = Ui.text(this, "🎉 Versão nova chegou!", 15, 2, Ui.INK);
        updateBanner.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView go = Ui.text(this, "Atualizar", 14, 2, Ui.INK);
        go.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
        Ui.brutal(go, Ui.GREEN_POP, 14, 3);
        go.setClickable(true);
        Anim.press(go);
        go.setOnClickListener(v -> doUpdate());
        updateBanner.addView(go);
        updateBanner.setVisibility(View.VISIBLE);
        Anim.rise(updateBanner, 0, -16);
        Anim.breathe(go);
    }

    private void doUpdate() {
        if (release == null) return;
        if (!Updater.canInstall(this)) {
            Ui.show(Ui.dialog(this).setTitle("Só uma vez: permitir")
                    .setMessage("Na próxima tela, ligue \"Permitir desta fonte\" e depois volte aqui e toque em Atualizar de novo.")
                    .setPositiveButton("Abrir", (d, w) -> Updater.openInstallPermission(this))
                    .setNegativeButton("Agora não", null));
            return;
        }
        Ui.Waiting w = new Ui.Waiting(this, "Baixando a versão nova...");
        new Thread(() -> {
            try {
                File apk = Updater.download(this, release, pc -> runOnUiThread(() -> w.set("Baixando... " + pc + "%")));
                runOnUiThread(() -> w.set("Instalando..."));
                Updater.install(this, apk);
                runOnUiThread(w::dismiss);
            } catch (Exception e) {
                runOnUiThread(() -> { w.dismiss(); Ui.alert(this, "Ops", "Não consegui baixar a atualização. Confira a internet e tente de novo."); });
            }
        }).start();
    }
}
