package io.github.darthbob.kawanav;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Parcelable;

/** Stand-ins for calls that only exist from Android 13 (API 33) on. */
final class Compat {

    static boolean canNotify(Context c) {
        return Build.VERSION.SDK_INT < 33
                || c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressWarnings("deprecation")
    static <T extends Parcelable> T parcelable(Intent i, String key, Class<T> type) {
        if (Build.VERSION.SDK_INT >= 33) return i.getParcelableExtra(key, type);
        Parcelable p = i.getParcelableExtra(key);
        return type.isInstance(p) ? type.cast(p) : null;
    }
}
