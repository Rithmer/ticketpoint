package ru.ticketpoint.android.util;

import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import okhttp3.ResponseBody;

public final class CsvFiles {
    public static final long MAX_IMPORT_BYTES = 2L * 1024 * 1024;
    private static final int BUFFER_SIZE = 16 * 1024;

    private CsvFiles() {
    }

    public static File copyToCache(Context context, Uri uri) throws IOException {
        File target = new File(context.getCacheDir(), "bookings-import-" + System.nanoTime() + ".csv");

        try (InputStream in = context.getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(target)) {
            if (in == null) throw new IOException("Не удалось открыть выбранный файл");

            copy(in, out, MAX_IMPORT_BYTES);
        } catch (IOException ex) {
            target.delete();
            throw ex;
        }

        return target;
    }

    public static void save(Context context, Uri uri, ResponseBody body) throws IOException {
        try (InputStream in = body.byteStream();
             OutputStream out = context.getContentResolver().openOutputStream(uri, "wt")) {
            if (out == null) throw new IOException("Не удалось открыть файл для записи");

            copy(in, out, Long.MAX_VALUE);
        }
    }

    private static void copy(InputStream in, OutputStream out, long limit) throws IOException {
        byte[] buffer = new byte[BUFFER_SIZE];
        long total = 0;
        int read;

        while ((read = in.read(buffer)) != -1) {
            total += read;
            if (total > limit) throw new IOException("Файл больше 2 МБ: такой CSV сервер не примет");

            out.write(buffer, 0, read);
        }
    }
}
