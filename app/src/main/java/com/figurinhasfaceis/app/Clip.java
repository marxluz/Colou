package com.figurinhasfaceis.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Movie;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Vídeo ou GIF de onde tiramos os quadros da figurinha animada. */
abstract class Clip {
    int width, height;
    abstract int durationMs();
    abstract Bitmap frameAt(int ms);
    void release() { }

    static Clip testClip; // só para testes

    static Clip open(Context c, Uri uri) throws IOException {
        if (testClip != null) return testClip;
        String type = c.getContentResolver().getType(uri);
        if (type != null && type.contains("gif")) return new Gif(c, uri);
        try {
            return new Video(c, uri);
        } catch (Exception e) {
            return new Gif(c, uri);
        }
    }

    static class Video extends Clip {
        private final MediaMetadataRetriever r = new MediaMetadataRetriever();
        private final int dur;

        Video(Context c, Uri uri) throws IOException {
            r.setDataSource(c, uri);
            String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            dur = d == null ? 0 : Integer.parseInt(d);
            Bitmap first = r.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            if (first == null || dur <= 0) { r.release(); throw new IOException("vídeo inválido"); }
            float f = 512f / Math.max(first.getWidth(), first.getHeight());
            width = Math.max(1, Math.round(first.getWidth() * Math.min(1f, f)));
            height = Math.max(1, Math.round(first.getHeight() * Math.min(1f, f)));
        }

        int durationMs() { return dur; }

        Bitmap frameAt(int ms) {
            Bitmap b = null;
            try {
                if (Build.VERSION.SDK_INT >= 27)
                    b = r.getScaledFrameAtTime(ms * 1000L, MediaMetadataRetriever.OPTION_CLOSEST, width, height);
                else b = r.getFrameAtTime(ms * 1000L, MediaMetadataRetriever.OPTION_CLOSEST);
            } catch (Exception ignored) { }
            if (b == null) b = r.getFrameAtTime(ms * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            if (b == null) b = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            if (b.getWidth() != width || b.getHeight() != height) b = Bitmap.createScaledBitmap(b, width, height, true);
            return b;
        }

        void release() { try { r.release(); } catch (Exception ignored) { } }
    }

    @SuppressWarnings("deprecation")
    static class Gif extends Clip {
        private final Movie movie;
        private final float scale;

        Gif(Context c, Uri uri) throws IOException {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            try (InputStream in = c.getContentResolver().openInputStream(uri)) {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            }
            byte[] data = bo.toByteArray();
            movie = Movie.decodeByteArray(data, 0, data.length);
            if (movie == null || movie.width() <= 0) throw new IOException("Não consegui abrir esse arquivo");
            scale = Math.min(1f, 512f / Math.max(movie.width(), movie.height()));
            width = Math.max(1, Math.round(movie.width() * scale));
            height = Math.max(1, Math.round(movie.height() * scale));
        }

        int durationMs() { return movie.duration() > 0 ? movie.duration() : 1000; }

        Bitmap frameAt(int ms) {
            Bitmap b = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            c.scale(scale, scale);
            movie.setTime(ms % durationMs());
            movie.draw(c, 0, 0);
            return b;
        }
    }
}
