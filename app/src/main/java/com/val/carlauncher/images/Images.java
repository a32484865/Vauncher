package com.val.carlauncher.images;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.AtomicFile;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public final class Images {
    public interface Source {
        InputStream open() throws IOException;
    }

    public static Bitmap load(Source src, int limit) throws IOException {
        BitmapFactory.Options opt = new BitmapFactory.Options();
        opt.inJustDecodeBounds = true;
        try (InputStream in = src.open()) {
            BitmapFactory.decodeStream(in, null, opt);
        }
        int size = Math.max(opt.outWidth, opt.outHeight);
        if (size <= 0 || size > 100000) throw new IOException("Invalid dimensions");
        opt.inSampleSize = 1;
        while (size / opt.inSampleSize > limit) opt.inSampleSize *= 2;
        opt.inJustDecodeBounds = false;
        try (InputStream in = src.open()) {
            Bitmap b = BitmapFactory.decodeStream(in, null, opt);
            if (b == null) throw new IOException("Invalid bitmap");
            return b;
        }
    }

    public static Bitmap car(Context ctx, Uri uri, File dest) throws IOException {
        Source src = () -> ctx.getContentResolver().openInputStream(uri);
        Bitmap b = load(src, 1024);
        int exif = 1;
        try (InputStream in = src.open()) {
            exif = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
        } catch (IOException e) {
            android.util.Log.d("Images", "No EXIF");
        }
        Matrix m = new Matrix();
        switch (exif) {
            case 2:
                m.setScale(-1, 1);
                break;
            case 3:
                m.setRotate(180);
                break;
            case 4:
                m.setScale(1, -1);
                break;
            case 5:
                m.setRotate(90);
                m.postScale(-1, 1);
                break;
            case 6:
                m.setRotate(90);
                break;
            case 7:
                m.setRotate(-90);
                m.postScale(-1, 1);
                break;
            case 8:
                m.setRotate(-90);
                break;
        }
        if (!m.isIdentity()) b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
        AtomicFile file = new AtomicFile(dest);
        FileOutputStream out = file.startWrite();
        try {
            if (!b.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException("PNG");
            file.finishWrite(out);
        } catch (IOException | RuntimeException e) {
            file.failWrite(out);
            throw e;
        }
        return b;
    }
}
