package com.applist;

import android.graphics.drawable.Drawable;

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

    public String getSizeFormatted() {
        if (apkSize <= 0) return "unknown size";
        if (apkSize < 1024) return apkSize + " B";
        if (apkSize < 1024 * 1024) return String.format("%.1f KB", apkSize / 1024.0);
        if (apkSize < 1024 * 1024 * 1024) return String.format("%.1f MB", apkSize / (1024.0 * 1024.0));
        return String.format("%.2f GB", apkSize / (1024.0 * 1024.0 * 1024.0));
    }

    public String getDetailsLine() {
        StringBuilder sb = new StringBuilder();
        sb.append("v").append(versionName != null ? versionName : "?");
        sb.append(" (").append(versionCode).append(")");
        sb.append(" • minSdk ").append(minSdkVersion > 0 ? String.valueOf(minSdkVersion) : "?");
        sb.append(" (").append(ApiLevelHelper.getAndroidVersionName(minSdkVersion)).append(")");
        sb.append(" • target ").append(targetSdkVersion > 0 ? String.valueOf(targetSdkVersion) : "?");
        sb.append(" • ").append(getSizeFormatted());
        return sb.toString();
    }
}
