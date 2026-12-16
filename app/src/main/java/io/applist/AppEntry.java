package io.applist;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Build;

import java.io.File;

/** One installed application shown in the list. */
final class AppEntry {

    String pkg;
    String label;
    Drawable icon;
    String versionName;
    int versionCode;
    int minSdk;
    int targetSdk;
    long apkSize;
    boolean system;
    String sourceDir;

    private AppEntry() {
    }

    /** Builds an entry from a PackageInfo, or returns null if it cannot be read. */
    static AppEntry from(PackageManager pm, PackageInfo pi) {
        try {
            ApplicationInfo ai = pi.applicationInfo;
            if (ai == null || pi.packageName == null) {
                return null;
            }
            AppEntry e = new AppEntry();
            e.pkg = pi.packageName;

            CharSequence label = ai.loadLabel(pm);
            e.label = (label == null || label.length() == 0) ? pi.packageName : label.toString();

            Drawable icon = ai.loadIcon(pm);
            e.icon = icon != null ? icon : pm.getDefaultActivityIcon();

            e.versionName = pi.versionName;
            e.versionCode = pi.versionCode;
            e.system = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            e.sourceDir = ai.sourceDir;

            // ApplicationInfo.minSdkVersion only exists from API 24; on older
            // devices fall back to parsing the APK's binary manifest.
            int minSdk = -1;
            if (Build.VERSION.SDK_INT >= 24) {
                minSdk = ai.minSdkVersion;
            }
            int targetSdk = ai.targetSdkVersion;
            if (minSdk <= 0 || targetSdk <= 0) {
                int[] parsed = ManifestSdkReader.read(ai.sourceDir);
                if (parsed != null) {
                    if (minSdk <= 0 && parsed[0] > 0) {
                        minSdk = parsed[0];
                    }
                    if (targetSdk <= 0 && parsed[1] > 0) {
                        targetSdk = parsed[1];
                    }
                }
            }
            e.minSdk = minSdk > 0 ? minSdk : 1;
            e.targetSdk = targetSdk > 0 ? targetSdk : e.minSdk;

            if (ai.sourceDir != null) {
                File f = new File(ai.sourceDir);
                e.apkSize = f.length();
            }
            return e;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Human readable Android version name for an API level ("4.3", "14", ...). */
    static String versionName(int api) {
        switch (api) {
            case 1: return "1.0";
            case 2: return "1.1";
            case 3: return "1.5";
            case 4: return "1.6";
            case 5: return "2.0";
            case 6: return "2.0.1";
            case 7: return "2.1";
            case 8: return "2.2";
            case 9: return "2.3";
            case 10: return "2.3.3";
            case 11: return "3.0";
            case 12: return "3.1";
            case 13: return "3.2";
            case 14: return "4.0";
            case 15: return "4.0.3";
            case 16: return "4.1";
            case 17: return "4.2";
            case 18: return "4.3";
            case 19: return "4.4";
            case 20: return "4.4W";
            case 21: return "5.0";
            case 22: return "5.1";
            case 23: return "6.0";
            case 24: return "7.0";
            case 25: return "7.1";
            case 26: return "8.0";
            case 27: return "8.1";
            case 28: return "9";
            case 29: return "10";
            case 30: return "11";
            case 31: return "12";
            case 32: return "12L";
            case 33: return "13";
            case 34: return "14";
            case 35: return "15";
            case 36: return "16";
            default: return "API " + api;
        }
    }

    /** Phrase describing the minimum required Android version, e.g. "Requires Android 4.3 (API 18)". */
    String requirement(Context ctx) {
        if (minSdk <= 1) {
            return ctx.getString(R.string.req_any);
        }
        String v = versionName(minSdk);
        if (v.startsWith("API ")) {
            return ctx.getString(R.string.req_api_only, minSdk);
        }
        return ctx.getString(R.string.req_android, v, minSdk);
    }

    /** Third line of a list row. */
    String infoLine(Context ctx) {
        return ctx.getString(R.string.row_info, requirement(ctx), targetSdk);
    }
}
