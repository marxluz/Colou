package com.figurinhasfaceis.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

class StickerStore {
    static final String AUTHORITY = "com.figurinhasfaceis.app.stickercontentprovider";
    static final int PER_PACK = 30;
    static final int MIN_PACK = 3;

    /** Normais e animadas ficam em pacotes separados (regra do WhatsApp). */
    enum Kind {
        STATIC("stickers", "pack", "Minhas Figurinhas"),
        ANIMATED("animated", "anim", "Minhas Animadas");
        final String dir, prefix, name;
        Kind(String d, String p, String n) { dir = d; prefix = p; name = n; }
    }

    static File dir(Context c, Kind k) {
        File d = new File(c.getFilesDir(), k.dir);
        d.mkdirs();
        return d;
    }

    static synchronized List<File> all(Context c, Kind k) {
        File[] fs = dir(c, k).listFiles((d, n) -> n.endsWith(".webp"));
        if (fs == null) return new ArrayList<>();
        List<File> l = new ArrayList<>(Arrays.asList(fs));
        Collections.sort(l, (a, b) -> a.getName().compareTo(b.getName()));
        return l;
    }

    static synchronized File save(Context c, Kind k, byte[] data) throws IOException {
        File f = new File(dir(c, k), "s_" + System.currentTimeMillis() + ".webp");
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(data); }
        bump(c);
        return f;
    }

    static synchronized void delete(Context c, File f) {
        f.delete();
        bump(c);
    }

    static int version(Context c) {
        return c.getSharedPreferences("store", 0).getInt("ver", 1);
    }

    private static void bump(Context c) {
        c.getSharedPreferences("store", 0).edit().putInt("ver", version(c) + 1).commit();
    }

    static int packCount(Context c, Kind k) {
        return (all(c, k).size() + PER_PACK - 1) / PER_PACK;
    }

    static List<Integer> readyPacks(Context c, Kind k) {
        List<Integer> r = new ArrayList<>();
        int n = packCount(c, k);
        for (int i = 0; i < n; i++) if (packStickers(c, k, i).size() >= MIN_PACK) r.add(i);
        return r;
    }

    static List<File> packStickers(Context c, Kind k, int idx) {
        List<File> l = all(c, k);
        int from = idx * PER_PACK;
        if (idx < 0 || from >= l.size()) return new ArrayList<>();
        return new ArrayList<>(l.subList(from, Math.min(l.size(), from + PER_PACK)));
    }

    static String packId(Kind k, int idx) { return k.prefix + (idx + 1); }

    static Kind kindOf(String id) {
        return id != null && id.startsWith(Kind.ANIMATED.prefix) ? Kind.ANIMATED : Kind.STATIC;
    }

    static int packIndex(String id) {
        try { return Integer.parseInt(id.substring(kindOf(id).prefix.length())) - 1; } catch (Exception e) { return -1; }
    }

    static String packName(Kind k, int idx) {
        return idx == 0 ? k.name : k.name + " " + (idx + 1);
    }

    static String trayName(Context c, Kind k, int idx) {
        return "tray_" + k.prefix + idx + "_v" + version(c) + ".png";
    }

    static synchronized File tray(Context c, Kind k, int idx) throws IOException {
        File d = new File(c.getFilesDir(), "trays");
        d.mkdirs();
        File f = new File(d, trayName(c, k, idx));
        if (f.exists()) return f;
        String pre = "tray_" + k.prefix + idx + "_";
        File[] old = d.listFiles((dd, n) -> n.startsWith(pre));
        if (old != null) for (File o : old) o.delete();
        List<File> st = packStickers(c, k, idx);
        if (st.isEmpty()) throw new IOException("pacote vazio");
        Bitmap b = BitmapFactory.decodeFile(st.get(0).getAbsolutePath());
        if (b == null) throw new IOException("ícone");
        Bitmap s = Bitmap.createScaledBitmap(b, 96, 96, true);
        try (FileOutputStream o = new FileOutputStream(f)) { s.compress(Bitmap.CompressFormat.PNG, 100, o); }
        return f;
    }
}
