package com.val.carlauncher.vehicle;

import static com.val.carlauncher.core.AppIdentity.*;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.widget.Toast;

import com.val.carlauncher.R;
import com.val.carlauncher.images.Images;
import com.val.carlauncher.localization.Strings;

import java.io.File;

public final class VehicleImageManager {

    private final Activity activity;
    private final Handler ticker;
    private final java.util.concurrent.ExecutorService worker;
    private final Runnable changed;
    private Bitmap customCarBitmap, fiestaBitmap;
    private int carVersion;

    public VehicleImageManager(
            Activity activity,
            Handler ticker,
            java.util.concurrent.ExecutorService worker,
            Runnable changed) {
        this.activity = activity;
        this.ticker = ticker;
        this.worker = worker;
        this.changed = changed;
        loadCarBitmaps();
    }

    public boolean custom() {
        return customCarBitmap != null;
    }

    public void reset() {
        carVersion++;
        worker.execute(
                () -> {
                    if (carFile().exists() && !carFile().delete())
                        android.util.Log.w("Car", "Delete failed");
                });
        customCarBitmap = null;
        changed.run();
    }

    File carFile() {
        return new File(activity.getFilesDir(), "custom_car.png");
    }

    void loadCarBitmaps() {
        final int id = ++carVersion;
        worker.execute(
                () -> {
                    Bitmap stock =
                            BitmapFactory.decodeResource(
                                    activity.getResources(), R.drawable.fiesta);
                    Bitmap b = null;
                    if (carFile().exists())
                        try {
                            b = Images.load(() -> new java.io.FileInputStream(carFile()), 1024);
                        } catch (Exception e) {
                            android.util.Log.w("Car", "Saved photo", e);
                        }
                    Bitmap custom = b;
                    ticker.post(
                            () -> {
                                if (activity.isDestroyed()) return;
                                fiestaBitmap = stock;
                                if (id == carVersion) customCarBitmap = custom;
                                changed.run();
                            });
                });
    }

    public Bitmap carBitmap() {
        return customCarBitmap != null ? customCarBitmap : fiestaBitmap;
    }

    public void onActivityResult(int requestCode, int resultCode, Intent data) {

        if (requestCode == REQ_PICK_CAR
                && resultCode == Activity.RESULT_OK
                && data != null
                && data.getData() != null) {
            final int id = ++carVersion;
            Uri uri = data.getData();
            worker.execute(
                    () -> {
                        try {
                            Bitmap b = Images.car(activity, uri, carFile());
                            ticker.post(
                                    () -> {
                                        if (activity.isDestroyed() || id != carVersion) return;
                                        customCarBitmap = b;
                                        changed.run();
                                        Toast.makeText(
                                                        activity,
                                                        Strings.t("車圖已更新"),
                                                        Toast.LENGTH_SHORT)
                                                .show();
                                    });
                        } catch (Exception e) {
                            android.util.Log.w("Car", "Import", e);
                            ticker.post(
                                    () -> {
                                        if (!activity.isDestroyed())
                                            Toast.makeText(
                                                            activity,
                                                            Strings.t("讀取圖片失敗"),
                                                            Toast.LENGTH_SHORT)
                                                    .show();
                                    });
                        }
                    });
        }
    }
}
