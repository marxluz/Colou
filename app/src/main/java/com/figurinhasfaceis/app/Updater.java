package com.figurinhasfaceis.app;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Procura versão nova no GitHub, baixa e instala por cima. */
class Updater {
    static final String REPO = "marxluz/Colou";

    static class Release {
        int code;
        String name, url, notes;
    }

    interface Progress { void at(int percent); }

    static int currentCode(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28 ? (int) pi.getLongVersionCode() : pi.versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    static String currentName(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; }
        catch (Exception e) { return "?"; }
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(15000);
        h.setReadTimeout(30000);
        h.setRequestProperty("User-Agent", "FigurinhasFaceis-App");
        h.setRequestProperty("Accept", "application/vnd.github+json");
        h.setInstanceFollowRedirects(true);
        return h;
    }

    /** Devolve a versão nova, ou null se já está na mais recente. */
    static Release check(Context c) throws Exception {
        HttpURLConnection h = open("https://api.github.com/repos/" + REPO + "/releases/latest");
        if (h.getResponseCode() == 404) return null;
        if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode());
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try (InputStream in = h.getInputStream()) {
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) bo.write(b, 0, n);
        }
        JSONObject j = new JSONObject(bo.toString("UTF-8"));
        Release r = new Release();
        String tag = j.optString("tag_name", "v0").replaceAll("[^0-9]", "");
        r.code = tag.isEmpty() ? 0 : Integer.parseInt(tag);
        r.name = j.optString("name", "Versão " + r.code);
        r.notes = j.optString("body", "");
        JSONArray assets = j.optJSONArray("assets");
        if (assets != null) for (int i = 0; i < assets.length(); i++) {
            JSONObject a = assets.getJSONObject(i);
            if (a.optString("name").endsWith(".apk")) r.url = a.optString("browser_download_url");
        }
        if (r.url == null || r.code <= currentCode(c)) return null;
        return r;
    }

    /** Baixa o app novo. Segue os redirecionamentos do GitHub. */
    static File download(Context c, Release r, Progress pr) throws Exception {
        String url = r.url;
        HttpURLConnection h = null;
        for (int i = 0; i < 6; i++) {
            h = open(url);
            h.setInstanceFollowRedirects(false);
            int code = h.getResponseCode();
            if (code >= 300 && code < 400) { url = h.getHeaderField("Location"); h.disconnect(); continue; }
            if (code != 200) throw new IOException("HTTP " + code);
            break;
        }
        long total = h.getContentLengthLong();
        File f = new File(c.getCacheDir(), "atualizacao.apk");
        try (InputStream in = h.getInputStream(); OutputStream o = new FileOutputStream(f)) {
            byte[] b = new byte[16384];
            long done = 0;
            int n, lastPc = -1;
            while ((n = in.read(b)) > 0) {
                o.write(b, 0, n);
                done += n;
                if (total > 0) {
                    int pc = (int) (done * 100 / total);
                    if (pc != lastPc) { pr.at(pc); lastPc = pc; }
                }
            }
        }
        return f;
    }

    /** Pode instalar? (No Android 8+ a pessoa precisa permitir uma vez.) */
    static boolean canInstall(Context c) {
        return Build.VERSION.SDK_INT < 26 || c.getPackageManager().canRequestPackageInstalls();
    }

    static void openInstallPermission(Activity a) {
        if (Build.VERSION.SDK_INT >= 26)
            a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.getPackageName())));
    }

    static void install(Context c, File apk) throws IOException {
        PackageInstaller pi = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(c.getPackageName());
        if (Build.VERSION.SDK_INT >= 31) params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
        int id = pi.createSession(params);
        try (PackageInstaller.Session s = pi.openSession(id)) {
            try (OutputStream o = s.openWrite("app", 0, apk.length()); InputStream in = new FileInputStream(apk)) {
                byte[] b = new byte[65536];
                int n;
                while ((n = in.read(b)) > 0) o.write(b, 0, n);
                s.fsync(o);
            }
            int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            Intent i = new Intent(c, InstallReceiver.class);
            s.commit(PendingIntent.getBroadcast(c, 0, i, flags).getIntentSender());
        }
    }
}
