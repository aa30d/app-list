package com.applist;

import android.graphics.drawable.Drawable;
import android.content.Context;
import android.text.BidiFormatter;
import android.text.format.Formatter;

public class AppInfo {
    public String label;
    public String packageName;
    public String versionName;
    public long versionCode;
    public int minSdkVersion;
    public int targetSdkVersion;
    public boolean isSystem;
    public boolean isEnabled;
    public Drawable icon;
    public String apkPath;
    public long apkSize;
    public long installTime;
    public long updateTime;

    public AppInfo() {
    }

    public String[] getDetailChips(Context context) {
        String unknown = context.getString(R.string.unknown);
        BidiFormatter bidi = BidiFormatter.getInstance();
        String version = (versionName != null ? versionName : unknown) + " (" + versionCode + ")";
        String min = minSdkVersion > 0 ? String.valueOf(minSdkVersion) : unknown;
        String android = minSdkVersion > 0 ? ApiLevelHelper.getAndroidVersionName(minSdkVersion) : unknown;
        String target = targetSdkVersion > 0 ? String.valueOf(targetSdkVersion) : unknown;
        String size = apkSize > 0 ? Formatter.formatFileSize(context, apkSize)
                : context.getString(R.string.unknown_size);
        return new String[]{
                context.getString(R.string.chip_version, bidi.unicodeWrap(version)),
                context.getString(R.string.chip_min_api, bidi.unicodeWrap(min)),
                context.getString(R.string.chip_android, bidi.unicodeWrap(android)),
                context.getString(R.string.chip_target_api, bidi.unicodeWrap(target)),
                context.getString(R.string.chip_size, bidi.unicodeWrap(size))
        };
    }
}
