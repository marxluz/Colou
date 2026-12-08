package com.figurinhasfaceis.app;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

/** Junta vários quadros WebP num WebP animado (formato aceito pelo WhatsApp). */
class AnimWebp {
    static byte[] build(List<byte[]> frames, int frameMs, int w, int h) throws IOException {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(new byte[]{'W', 'E', 'B', 'P'});
        byte[] vp8x = new byte[10];
        vp8x[0] = 0x10 | 0x02; // alpha + animação
        put24(vp8x, 4, w - 1);
        put24(vp8x, 7, h - 1);
        chunk(body, "VP8X", vp8x);
        chunk(body, "ANIM", new byte[]{0, 0, 0, 0, 0, 0}); // fundo transparente, repete sempre
        for (byte[] f : frames) {
            ByteArrayOutputStream fd = new ByteArrayOutputStream();
            byte[] hdr = new byte[16];
            put24(hdr, 6, w - 1);
            put24(hdr, 9, h - 1);
            put24(hdr, 12, frameMs);
            hdr[15] = 0x02; // não misturar com o quadro anterior
            fd.write(hdr);
            fd.write(imageChunks(f));
            chunk(body, "ANMF", fd.toByteArray());
        }
        byte[] b = body.toByteArray();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(new byte[]{'R', 'I', 'F', 'F'});
        out.write(le32(b.length));
        out.write(b);
        return out.toByteArray();
    }

    /** Pega só os pedaços de imagem (ALPH, VP8, VP8L) de um WebP comum. */
    static byte[] imageChunks(byte[] webp) throws IOException {
        if (webp.length < 20 || webp[0] != 'R' || webp[8] != 'W') throw new IOException("webp inválido");
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        int p = 12;
        while (p + 8 <= webp.length) {
            String id = new String(webp, p, 4, "US-ASCII");
            int size = (webp[p + 4] & 0xff) | (webp[p + 5] & 0xff) << 8 | (webp[p + 6] & 0xff) << 16 | (webp[p + 7] & 0xff) << 24;
            int total = 8 + size + (size & 1);
            if (p + 8 + size > webp.length) throw new IOException("webp cortado");
            if (id.equals("ALPH") || id.equals("VP8 ") || id.equals("VP8L")) {
                o.write(webp, p, Math.min(total, webp.length - p));
                if ((size & 1) == 1 && p + total > webp.length) o.write(0);
            }
            p += total;
        }
        return o.toByteArray();
    }

    private static void chunk(ByteArrayOutputStream o, String id, byte[] data) throws IOException {
        o.write(id.getBytes("US-ASCII"));
        o.write(le32(data.length));
        o.write(data);
        if ((data.length & 1) == 1) o.write(0);
    }

    private static byte[] le32(int v) {
        return new byte[]{(byte) v, (byte) (v >> 8), (byte) (v >> 16), (byte) (v >> 24)};
    }

    private static void put24(byte[] b, int off, int v) {
        b[off] = (byte) v;
        b[off + 1] = (byte) (v >> 8);
        b[off + 2] = (byte) (v >> 16);
    }
}
