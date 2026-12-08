package com.figurinhasfaceis.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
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
import android.widget.ProgressBar;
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

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.DARK);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);
        LinearLayout page = Ui.column(this);
        root.addView(page);

        // Cabeçalho verde
        LinearLayout header = Ui.column(this);
        header.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Ui.DARK, 0xFF16907A}));
        header.setPadding(Ui.dp(this, 20), Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 40));
        LinearLayout top = Ui.row(this);
        top.addView(Ui.spacer(this));
        ImageView gear = Ui.iconButton(this, R.drawable.ic_settings, Color.WHITE);
        gear.setOnClickListener(v -> settings());
        top.addView(gear);
        header.addView(top);
        TextView title = Ui.text(this, "Figurinhas Fáceis", 26, 2, Color.WHITE);
        header.addView(title);
        TextView sub = Ui.text(this, "Crie figurinhas para WhatsApp em segundos ✨", 14, 0, 0xE6FFFFFF);
        sub.setPadding(0, Ui.dp(this, 4), 0, 0);
        header.addView(sub);
        page.addView(header, Ui.matchWrap());

        // "Folha" clara que sobe por cima do cabeçalho
        LinearLayout sheet = Ui.column(this);
        GradientDrawable sbg = new GradientDrawable();
        sbg.setColor(Ui.BG);
        float r = Ui.dp(this, 26);
        sbg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        sheet.setBackground(sbg);
        LinearLayout.LayoutParams shp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1);
        shp.topMargin = -Ui.dp(this, 24);
        page.addView(sheet, shp);

        // Aviso de atualização (escondido até ter uma)
        updateBanner = Ui.row(this);
        updateBanner.setVisibility(View.GONE);
        sheet.addView(updateBanner, Ui.margins(Ui.matchWrap(), this, 16, 16, 16, 0));

        // Cartões de criar
        LinearLayout cards = Ui.row(this);
        View c1 = card(R.drawable.ic_image, "Criar Figurinha", "A partir de foto ou galeria", 0xFF0F7A66, 0xFF22A98A);
        c1.setOnClickListener(v -> pick("image/*", REQ_PHOTO));
        View c2 = card(R.drawable.ic_sparkle, "Animada", "Foto, vídeo ou GIF", Ui.PINK, Ui.ORANGE);
        c2.setOnClickListener(v -> chooseAnimated());
        Ui.addWeighted(cards, c1, 12);
        Ui.addWeighted(cards, c2, 0);
        sheet.addView(cards, Ui.margins(Ui.matchWrap(), this, 16, 18, 16, 0));

        // Abas Normais / Animadas
        seg = new Segmented(this, new String[]{"Normais (0)", "Animadas (0)"},
                new int[]{R.drawable.ic_check, R.drawable.ic_sparkle}, 0);
        seg.setOnPick(i -> {
            tab = i == 0 ? StickerStore.Kind.STATIC : StickerStore.Kind.ANIMATED;
            animateGrid = true;
            refresh();
        });
        sheet.addView(seg, Ui.margins(Ui.matchWrap(), this, 16, 16, 16, 4));

        // Grade de figurinhas + estado vazio
        FrameLayout gridBox = new FrameLayout(this);
        grid = new GridView(this);
        grid.setNumColumns(3);
        grid.setVerticalSpacing(Ui.dp(this, 10));
        grid.setHorizontalSpacing(Ui.dp(this, 10));
        grid.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10));
        grid.setClipToPadding(false);
        grid.setSelector(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        adapter = new GridAdapter();
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((p, v, pos, id) -> preview(items.get(pos)));
        grid.setOnItemLongClickListener((p, v, pos, id) -> { confirmDelete(items.get(pos), v); return true; });
        gridBox.addView(grid);
        empty = emptyState();
        gridBox.addView(empty, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        sheet.addView(gridBox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        // Rodapé (progresso ou botão do WhatsApp)
        bottom = new FrameLayout(this);
        sheet.addView(bottom, Ui.margins(Ui.matchWrap(), this, 16, 6, 16, 16));

        confetti = new Confetti(this);
        root.addView(confetti, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        Anim.rise(title, 60, 16);
        Anim.rise(sub, 140, 16);
        Anim.popIn(c1, 200);
        Anim.popIn(c2, 290);
        Anim.rise(seg, 380, 20);
    }

    private View card(int icon, String title, String subtitle, int c1, int c2) {
        LinearLayout c = Ui.column(this);
        GradientDrawable g = Ui.gradient(c1, c2, Ui.dp(this, 20));
        g.setStroke(Ui.dp(this, 2), 0x33FFFFFF);
        c.setBackground(g);
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 16));
        c.setElevation(Ui.dp(this, 6));
        c.setClickable(true);
        FrameLayout box = new FrameLayout(this);
        box.setBackground(Ui.round(0x33FFFFFF, Ui.dp(this, 12)));
        ImageView iv = Ui.iconView(this, icon, Color.WHITE, 24);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24));
        ip.gravity = Gravity.CENTER;
        box.addView(iv, ip);
        c.addView(box, new LinearLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42)));
        TextView t = Ui.text(this, title, 16, 2, Color.WHITE);
        t.setCompoundDrawables(Ui.icon(this, R.drawable.ic_add, Color.WHITE, 18), null, null, null);
        t.setCompoundDrawablePadding(Ui.dp(this, 4));
        t.setPadding(0, Ui.dp(this, 14), 0, 0);
        t.setSingleLine(true);
        c.addView(t);
        TextView s = Ui.text(this, subtitle, 12, 0, 0xE6FFFFFF);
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
        l.addView(art, new LinearLayout.LayoutParams(Ui.dp(this, 170), Ui.dp(this, 140)));
        TextView t = Ui.text(this, "Sua coleção está vazia", 19, 2, Ui.TEXT);
        t.setGravity(Gravity.CENTER);
        t.setTag("emptyTitle");
        l.addView(t, Ui.margins(Ui.matchWrap(), this, 0, 8, 0, 6));
        TextView s = Ui.text(this, "Toque em um dos botões acima para criar sua primeira figurinha!", 14, 0, Ui.MUTED);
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
                    tab == StickerStore.Kind.STATIC ? "Sua coleção está vazia" : "Nenhuma animada ainda");
            if (wasHidden) Anim.rise(empty, 0, 24);
        }
        buildBottom(n);
    }

    private void buildBottom(int n) {
        bottom.removeAllViews();
        String what = tab == StickerStore.Kind.STATIC ? "normais" : "animadas";
        if (n < StickerStore.MIN_PACK) {
            LinearLayout card = Ui.row(this);
            card.setBackground(Ui.stroked(this, Color.WHITE, Ui.BORDER, 16));
            card.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
            card.setElevation(Ui.dp(this, 2));
            FrameLayout ic = new FrameLayout(this);
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(Ui.WA);
            ic.setBackground(circle);
            ImageView wa = Ui.iconView(this, R.drawable.ic_whatsapp, Color.WHITE, 22);
            FrameLayout.LayoutParams wp = new FrameLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22));
            wp.gravity = Gravity.CENTER;
            ic.addView(wa, wp);
            card.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 38)));
            LinearLayout col = Ui.column(this);
            col.setPadding(Ui.dp(this, 12), 0, 0, 0);
            int falta = StickerStore.MIN_PACK - n;
            col.addView(Ui.text(this, "Faça mais " + falta + (falta == 1 ? " figurinha " : " figurinhas ")
                    + "para enviar ao WhatsApp", 14, 1, Ui.TEXT));
            ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            pb.setMax(StickerStore.MIN_PACK * 100);
            pb.setProgressTintList(ColorStateList.valueOf(Ui.TEAL));
            pb.setProgressBackgroundTintList(ColorStateList.valueOf(Ui.SEG_BG));
            col.addView(pb, Ui.margins(Ui.matchWrap(), this, 0, 6, 0, 0));
            card.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            card.setOnClickListener(v -> Anim.shake(card));
            bottom.addView(card);
            android.animation.ObjectAnimator.ofInt(pb, "progress", 0, Math.max(8, n * 100)).setDuration(900).start();
        } else {
            LinearLayout btn = Ui.button(this, R.drawable.ic_whatsapp, "Adicionar ao WhatsApp",
                    "(" + n + " figurinhas " + what + ")", Ui.WA);
            btn.setOnClickListener(v -> addToWhatsApp());
            bottom.addView(btn);
            Anim.rise(btn, 0, 20);
        }
    }

    private class GridAdapter extends BaseAdapter {
        public int getCount() { return items.size(); }
        public Object getItem(int i) { return items.get(i); }
        public long getItemId(int i) { return i; }

        public View getView(int i, View cv, ViewGroup parent) {
            ImageView iv = cv instanceof ImageView ? (ImageView) cv : new ImageView(MainActivity.this);
            int w = parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight();
            int s = w > 0 ? (w - Ui.dp(MainActivity.this, 20)) / 3 : Ui.dp(MainActivity.this, 100);
            iv.setLayoutParams(new AbsListView.LayoutParams(s, s));
            iv.setBackground(Ui.stroked(MainActivity.this, Color.WHITE, Ui.BORDER, 16));
            int p = Ui.dp(MainActivity.this, 8);
            iv.setPadding(p, p, p, p);
            iv.setImageDrawable(drawable(items.get(i)));
            if (animateGrid && cv == null) Anim.popIn(iv, 40L * i);
            if (i == items.size() - 1) animateGrid = false;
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
        LinearLayout share = Ui.button(this, R.drawable.ic_share, "Enviar", null, Ui.TEAL);
        LinearLayout del = Ui.button(this, R.drawable.ic_delete, "Apagar", null, 0xFFE5484D);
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
        l.addView(Ui.text(this, "Figurinha animada de...", 19, 2, Ui.TEXT));
        LinearLayout a = Ui.button(this, R.drawable.ic_image, "Foto com efeito", "pulsar, balançar, girar, dançar...", Ui.PINK);
        LinearLayout b = Ui.button(this, R.drawable.ic_movie, "Vídeo ou GIF", "escolha um trecho de até 6 segundos", Ui.ORANGE);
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
        l.addView(Ui.text(this, "Figurinhas Fáceis", 20, 2, Ui.TEXT));
        l.addView(Ui.text(this, "Você está na versão " + Updater.currentName(this), 15, 0, Ui.MUTED),
                Ui.margins(Ui.matchWrap(), this, 0, 4, 0, 18));
        LinearLayout b = Ui.button(this, R.drawable.ic_download, "Procurar atualização", null, Ui.TEAL);
        l.addView(b, Ui.matchWrap());
        AlertDialog d = Ui.show(Ui.dialog(this).setView(l));
        b.setOnClickListener(v -> { d.dismiss(); checkUpdate(true); });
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
        updateBanner.setBackground(Ui.gradient(0xFFFFF4E5, 0xFFFFE8F0, Ui.dp(this, 16)));
        updateBanner.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        TextView t = Ui.text(this, "🎉 Versão nova chegou!", 15, 2, Ui.TEXT);
        updateBanner.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView go = Ui.text(this, "Atualizar", 14, 2, Color.WHITE);
        go.setBackground(Ui.round(Ui.PINK, Ui.dp(this, 20)));
        go.setPadding(Ui.dp(this, 16), Ui.dp(this, 9), Ui.dp(this, 16), Ui.dp(this, 9));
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
