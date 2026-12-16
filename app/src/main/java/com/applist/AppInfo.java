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
    public boolean isCompatible;

    public AppInfo() {
    }

    public String getDetailsLine(Context context) {
        String unknown = context.getString(R.string.unknown);
        BidiFormatter bidi = BidiFormatter.getInstance();
        String version = (versionName != null ? versionName : unknown) + " (" + versionCode + ")";
        String min = minSdkVersion > 0 ? String.valueOf(minSdkVersion) : unknown;
        String android = minSdkVersion > 0 ? ApiLevelHelper.getAndroidVersionName(minSdkVersion) : unknown;
        String target = targetSdkVersion > 0 ? String.valueOf(targetSdkVersion) : unknown;
        String size = apkSize > 0 ? Formatter.formatFileSize(context, apkSize)
                : context.getString(R.string.unknown_size);
        return context.getString(R.string.app_details, bidi.unicodeWrap(version),
                bidi.unicodeWrap(min), bidi.unicodeWrap(android), bidi.unicodeWrap(target),
                bidi.unicodeWrap(size));
    }
}
