package com.figurinhasfaceis.app;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.List;

/** Conversa com o WhatsApp: lista os pacotes e entrega as imagens. */
public class StickerContentProvider extends ContentProvider {
    private static final int METADATA_ALL = 1, METADATA_ONE = 2, STICKERS = 3, ASSET = 4;
    private final UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);

    @Override public boolean onCreate() {
        String a = StickerStore.AUTHORITY;
        matcher.addURI(a, "metadata", METADATA_ALL);
        matcher.addURI(a, "metadata/*", METADATA_ONE);
        matcher.addURI(a, "stickers/*", STICKERS);
        matcher.addURI(a, "stickers_asset/*/*", ASSET);
        return true;
    }

    private MatrixCursor packCursor() {
        return new MatrixCursor(new String[]{
                "sticker_pack_identifier", "sticker_pack_name", "sticker_pack_publisher",
                "sticker_pack_icon", "android_play_store_link", "ios_app_download_link",
                "sticker_pack_publisher_email", "sticker_pack_publisher_website",
                "sticker_pack_privacy_policy_website", "sticker_pack_license_agreement_website",
                "image_data_version", "whatsapp_will_not_cache_stickers", "animated_sticker_pack"});
    }

    private void addPack(MatrixCursor c, StickerStore.Kind k, int i) {
        c.addRow(new Object[]{StickerStore.packId(k, i), StickerStore.packName(k, i), "Figurinhas Fáceis",
                StickerStore.trayName(getContext(), k, i), "", "", "", "", "", "",
                String.valueOf(StickerStore.version(getContext())), 0,
                k == StickerStore.Kind.ANIMATED ? 1 : 0});
    }

    @Override public Cursor query(Uri uri, String[] proj, String sel, String[] args, String sort) {
        switch (matcher.match(uri)) {
            case METADATA_ALL: {
                MatrixCursor c = packCursor();
                for (StickerStore.Kind k : StickerStore.Kind.values())
                    for (int i : StickerStore.readyPacks(getContext(), k)) addPack(c, k, i);
                return c;
            }
            case METADATA_ONE: {
                MatrixCursor c = packCursor();
                String id = uri.getLastPathSegment();
                StickerStore.Kind k = StickerStore.kindOf(id);
                int idx = StickerStore.packIndex(id);
                if (StickerStore.readyPacks(getContext(), k).contains(idx)) addPack(c, k, idx);
                return c;
            }
            case STICKERS: {
                MatrixCursor c = new MatrixCursor(new String[]{
                        "sticker_file_name", "sticker_emoji", "sticker_accessibility_text"});
                String id = uri.getLastPathSegment();
                for (File f : StickerStore.packStickers(getContext(), StickerStore.kindOf(id), StickerStore.packIndex(id)))
                    c.addRow(new Object[]{f.getName(), "😀", "Figurinha"});
                return c;
            }
            default: throw new IllegalArgumentException("URI desconhecida: " + uri);
        }
    }

    @Override public AssetFileDescriptor openAssetFile(Uri uri, String mode) throws FileNotFoundException {
        if (matcher.match(uri) != ASSET) throw new FileNotFoundException(uri.toString());
        List<String> seg = uri.getPathSegments();
        String id = seg.get(1), name = seg.get(2);
        StickerStore.Kind k = StickerStore.kindOf(id);
        int idx = StickerStore.packIndex(id);
        File f = null;
        try {
            if (name.startsWith("tray_")) f = StickerStore.tray(getContext(), k, idx);
            else for (File s : StickerStore.packStickers(getContext(), k, idx)) if (s.getName().equals(name)) f = s;
        } catch (Exception e) {
            throw new FileNotFoundException(e.getMessage());
        }
        if (f == null || !f.exists()) throw new FileNotFoundException(name);
        return new AssetFileDescriptor(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY),
                0, AssetFileDescriptor.UNKNOWN_LENGTH);
    }

    @Override public String getType(Uri uri) {
        String a = StickerStore.AUTHORITY;
        switch (matcher.match(uri)) {
            case METADATA_ALL: return "vnd.android.cursor.dir/vnd." + a + ".metadata";
            case METADATA_ONE: return "vnd.android.cursor.item/vnd." + a + ".metadata";
            case STICKERS: return "vnd.android.cursor.dir/vnd." + a + ".stickers";
            case ASSET: return uri.getLastPathSegment().endsWith(".png") ? "image/png" : "image/webp";
            default: return null;
        }
    }

    @Override public Uri insert(Uri uri, ContentValues v) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uri, String s, String[] a) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { throw new UnsupportedOperationException(); }
}
