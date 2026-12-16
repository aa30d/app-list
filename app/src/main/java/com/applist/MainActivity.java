package com.applist;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.support.v4.content.FileProvider;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class MainActivity extends Activity implements AppAdapter.AppActionListener {

    private ListView listView;
    private EditText searchEdit;
    private Spinner apiFilterSpinner;
    private Spinner sortSpinner;
    private CheckBox hideSystemCheck;
    private CheckBox incompatibleCheck;
    private TextView countText;
    private TextView emptyText;
    private ProgressBar progressBar;
    private Button refreshButton;

    private AppAdapter adapter;
    private List<AppInfo> allApps = new ArrayList<AppInfo>();
    private List<AppInfo> filteredApps = new ArrayList<AppInfo>();

    // API filter modes
    private static final int FILTER_ALL = 0;
    private static final int FILTER_COMPATIBLE = 1;
    private static final int FILTER_INCOMPATIBLE = 2;
    private static final int FILTER_LE = 3;
    private static final int FILTER_GE = 4;

    private static class ApiFilter {
        int mode;
        int value;
        String label;
        ApiFilter(int mode, int value, String label) {
            this.mode = mode;
            this.value = value;
            this.label = label;
        }
        @Override
        public String toString() { return label; }
    }

    private List<ApiFilter> apiFilters = new ArrayList<ApiFilter>();

    private static final int SORT_NAME = 0;
    private static final int SORT_PACKAGE = 1;
    private static final int SORT_MIN_ASC = 2;
    private static final int SORT_MIN_DESC = 3;
    private static final int SORT_TARGET_ASC = 4;
    private static final int SORT_SIZE_DESC = 5;
    private static final int SORT_RECENT = 6;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        listView = (ListView) findViewById(R.id.appListView);
        searchEdit = (EditText) findViewById(R.id.searchEdit);
        apiFilterSpinner = (Spinner) findViewById(R.id.apiFilterSpinner);
        sortSpinner = (Spinner) findViewById(R.id.sortSpinner);
        hideSystemCheck = (CheckBox) findViewById(R.id.hideSystemCheck);
        incompatibleCheck = (CheckBox) findViewById(R.id.incompatibleCheck);
        countText = (TextView) findViewById(R.id.countText);
        emptyText = (TextView) findViewById(R.id.emptyText);
        progressBar = (ProgressBar) findViewById(R.id.progressBar);
        refreshButton = (Button) findViewById(R.id.refreshButton);

        setupFilters();
        setupListeners();

        adapter = new AppAdapter(this, filteredApps, this);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                AppInfo app = (AppInfo) parent.getItemAtPosition(position);
                onOpen(app);
            }
        });

        loadApps();
    }

    private void setupFilters() {
        apiFilters.clear();
        apiFilters.add(new ApiFilter(FILTER_ALL, 0, getString(R.string.filter_all)));
        apiFilters.add(new ApiFilter(FILTER_COMPATIBLE, 0, getString(R.string.filter_compatible)));
        apiFilters.add(new ApiFilter(FILTER_INCOMPATIBLE, 0, getString(R.string.filter_incompatible)));
        apiFilters.add(new ApiFilter(FILTER_LE, 18, getString(R.string.filter_le_18)));
        apiFilters.add(new ApiFilter(FILTER_LE, 19, getString(R.string.filter_le_19)));
        apiFilters.add(new ApiFilter(FILTER_LE, 21, getString(R.string.filter_le_21)));
        apiFilters.add(new ApiFilter(FILTER_LE, 23, getString(R.string.filter_le_23)));
        apiFilters.add(new ApiFilter(FILTER_LE, 26, getString(R.string.filter_le_26)));
        apiFilters.add(new ApiFilter(FILTER_LE, 28, getString(R.string.filter_le_28)));
        apiFilters.add(new ApiFilter(FILTER_LE, 29, getString(R.string.filter_le_29)));
        apiFilters.add(new ApiFilter(FILTER_LE, 30, getString(R.string.filter_le_30)));
        apiFilters.add(new ApiFilter(FILTER_LE, 31, getString(R.string.filter_le_31)));
        apiFilters.add(new ApiFilter(FILTER_LE, 33, getString(R.string.filter_le_33)));
        apiFilters.add(new ApiFilter(FILTER_LE, 34, getString(R.string.filter_le_34)));
        apiFilters.add(new ApiFilter(FILTER_GE, 26, getString(R.string.filter_ge_26)));
        apiFilters.add(new ApiFilter(FILTER_GE, 28, getString(R.string.filter_ge_28)));
        apiFilters.add(new ApiFilter(FILTER_GE, 30, getString(R.string.filter_ge_30)));
        apiFilters.add(new ApiFilter(FILTER_GE, 33, getString(R.string.filter_ge_33)));

        ArrayAdapter<ApiFilter> apiAdapter = new ArrayAdapter<ApiFilter>(this,
                android.R.layout.simple_spinner_item, apiFilters);
        apiAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        apiFilterSpinner.setAdapter(apiAdapter);

        String[] sorts = new String[]{
                getString(R.string.sort_name),
                getString(R.string.sort_package),
                getString(R.string.sort_min_api),
                getString(R.string.sort_min_api_desc),
                getString(R.string.sort_target_api),
                getString(R.string.sort_size),
                getString(R.string.sort_recent)
        };
        ArrayAdapter<String> sortAdapter = new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_item, sorts);
        sortAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sortSpinner.setAdapter(sortAdapter);
    }

    private void setupListeners() {
        searchEdit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { applyFilters(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        apiFilterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { applyFilters(); }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        sortSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { applyFilters(); }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        hideSystemCheck.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) { applyFilters(); }
        });

        incompatibleCheck.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) { applyFilters(); }
        });

        refreshButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { loadApps(); }
        });
    }

    private void loadApps() {
        progressBar.setVisibility(View.VISIBLE);
        emptyText.setVisibility(View.GONE);

        // Run on background thread to avoid jank; lightweight, no Rx
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<AppInfo> loaded = loadInstalledApps();
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        allApps = loaded;
                        progressBar.setVisibility(View.GONE);
                        applyFilters();
                    }
                });
            }
        }).start();
    }

    private List<AppInfo> loadInstalledApps() {
        List<AppInfo> result = new ArrayList<AppInfo>();
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> infos;
        try {
            infos = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        } catch (Exception e) {
            return result;
        }

        for (ApplicationInfo ai : infos) {
            try {
                AppInfo app = new AppInfo();
                app.packageName = ai.packageName;
                app.label = pm.getApplicationLabel(ai).toString();
                app.icon = pm.getApplicationIcon(ai);
                app.isSystem = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
                app.apkPath = ai.sourceDir;
                app.targetSdkVersion = ai.targetSdkVersion;
                app.isEnabled = ai.enabled;

                File apkFile = new File(ai.sourceDir);
                app.apkSize = apkFile.exists() ? apkFile.length() : 0;

                try {
                    PackageInfo pi = pm.getPackageInfo(ai.packageName, PackageManager.GET_META_DATA);
                    app.versionName = pi.versionName;
                    app.versionCode = pi.versionCode;
                    app.installTime = pi.firstInstallTime;
                    app.updateTime = pi.lastUpdateTime;
                    app.minSdkVersion = getMinSdk(pi, ai.sourceDir);
                } catch (Exception e) {
                    app.versionName = "?";
                    app.versionCode = 0;
                    app.minSdkVersion = 0;
                }

                app.isCompatible = (app.minSdkVersion <= 0) || (app.minSdkVersion <= Build.VERSION.SDK_INT);
                result.add(app);
            } catch (Exception ignored) {
            }
        }
        return result;
    }

    /**
     * Get minSdkVersion. PackageInfo.minSdkVersion exists on API 24+.
     * On older APIs use PackageParser reflection (works on 4.3).
     */
    private int getMinSdk(PackageInfo pi, String apkPath) {
        // API 24+ direct field
        if (Build.VERSION.SDK_INT >= 24) {
            try {
                Field f = PackageInfo.class.getField("minSdkVersion");
                return f.getInt(pi);
            } catch (Exception ignored) {}
        } else {
            // Try reflection for minSdkVersion field (may exist on some builds)
            try {
                Field f = PackageInfo.class.getDeclaredField("minSdkVersion");
                f.setAccessible(true);
                return f.getInt(pi);
            } catch (Exception ignored) {}
        }

        // Fallback: PackageParser reflection (API < 24, and as last resort)
        try {
            return parseMinSdkViaPackageParser(apkPath);
        } catch (Exception ignored) {}

        return 0; // unknown -> treated as compatible
    }

    private int parseMinSdkViaPackageParser(String apkPath) throws Exception {
        Class<?> parserClass = Class.forName("android.content.pm.PackageParser");
        Object parser = parserClass.newInstance();
        // parsePackage(File, String, DisplayMetrics, int)
        java.lang.reflect.Method parseMethod = null;
        for (java.lang.reflect.Method m : parserClass.getDeclaredMethods()) {
            if (m.getName().equals("parsePackage")) {
                parseMethod = m;
                break;
            }
        }
        if (parseMethod == null) return 0;
        parseMethod.setAccessible(true);
        Object pkg = parseMethod.invoke(parser, new File(apkPath), null, null, 0);
        if (pkg == null) return 0;
        // Try mMinSdkVersion field
        try {
            Field f = pkg.getClass().getField("mMinSdkVersion");
            return f.getInt(pkg);
        } catch (Exception e) {
            try {
                Field f = pkg.getClass().getDeclaredField("mMinSdkVersion");
                f.setAccessible(true);
                return f.getInt(pkg);
            } catch (Exception e2) {
                // Try minSdkVersion field name
                try {
                    Field f = pkg.getClass().getField("minSdkVersion");
                    return f.getInt(pkg);
                } catch (Exception e3) {
                    return 0;
                }
            }
        }
    }

    private void applyFilters() {
        String query = searchEdit.getText().toString().trim().toLowerCase();
        boolean hideSystem = hideSystemCheck.isChecked();
        boolean incompatibleOnly = incompatibleCheck.isChecked();
        ApiFilter apiFilter = (ApiFilter) apiFilterSpinner.getSelectedItem();
        int sortPos = sortSpinner.getSelectedItemPosition();

        List<AppInfo> filtered = new ArrayList<AppInfo>();
        for (AppInfo app : allApps) {
            if (hideSystem && app.isSystem) continue;
            if (incompatibleOnly && app.isCompatible) continue;

            if (!query.isEmpty()) {
                String label = app.label != null ? app.label.toLowerCase() : "";
                String pkg = app.packageName != null ? app.packageName.toLowerCase() : "";
                if (!label.contains(query) && !pkg.contains(query)) continue;
            }

            if (apiFilter != null) {
                int min = app.minSdkVersion;
                switch (apiFilter.mode) {
                    case FILTER_COMPATIBLE:
                        if (!app.isCompatible) continue;
                        break;
                    case FILTER_INCOMPATIBLE:
                        if (app.isCompatible) continue;
                        break;
                    case FILTER_LE:
                        // Show apps requiring API <= selected (minSdk <= value)
                        // Unknown (0) counts as compatible / <= all
                        if (min > apiFilter.value) continue;
                        break;
                    case FILTER_GE:
                        if (min < apiFilter.value) continue;
                        break;
                    case FILTER_ALL:
                    default:
                        break;
                }
            }

            filtered.add(app);
        }

        sortApps(filtered, sortPos);
        filteredApps = filtered;
        adapter.setApps(filteredApps);

        countText.setText(getString(R.string.apps_count, filtered.size()));
        emptyText.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void sortApps(List<AppInfo> list, int sortPos) {
        switch (sortPos) {
            case SORT_PACKAGE:
                Collections.sort(list, new Comparator<AppInfo>() {
                    @Override public int compare(AppInfo a, AppInfo b) {
                        return a.packageName.compareToIgnoreCase(b.packageName);
                    }
                });
                break;
            case SORT_MIN_ASC:
                Collections.sort(list, new Comparator<AppInfo>() {
                    @Override public int compare(AppInfo a, AppInfo b) {
                        return a.minSdkVersion - b.minSdkVersion;
                    }
                });
                break;
            case SORT_MIN_DESC:
                Collections.sort(list, new Comparator<AppInfo>() {
                    @Override public int compare(AppInfo a, AppInfo b) {
                        return b.minSdkVersion - a.minSdkVersion;
                    }
                });
                break;
            case SORT_TARGET_ASC:
                Collections.sort(list, new Comparator<AppInfo>() {
                    @Override public int compare(AppInfo a, AppInfo b) {
                        return a.targetSdkVersion - b.targetSdkVersion;
                    }
                });
                break;
            case SORT_SIZE_DESC:
                Collections.sort(list, new Comparator<AppInfo>() {
                    @Override public int compare(AppInfo a, AppInfo b) {
                        if (b.apkSize > a.apkSize) return 1;
                        if (b.apkSize < a.apkSize) return -1;
                        return 0;
                    }
                });
                break;
            case SORT_RECENT:
                Collections.sort(list, new Comparator<AppInfo>() {
                    @Override public int compare(AppInfo a, AppInfo b) {
                        if (b.updateTime > a.updateTime) return 1;
                        if (b.updateTime < a.updateTime) return -1;
                        return 0;
                    }
                });
                break;
            case SORT_NAME:
            default:
                Collections.sort(list, new Comparator<AppInfo>() {
                    @Override public int compare(AppInfo a, AppInfo b) {
                        String la = a.label != null ? a.label : "";
                        String lb = b.label != null ? b.label : "";
                        return la.compareToIgnoreCase(lb);
                    }
                });
                break;
        }
    }

    // ---- App actions ----

    @Override
    public void onOpen(AppInfo app) {
        Intent intent = getPackageManager().getLaunchIntentForPackage(app.packageName);
        if (intent == null) {
            Toast.makeText(this, R.string.no_launcher, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, R.string.no_launcher, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onSettings(AppInfo app) {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.parse("package:" + app.packageName));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, R.string.no_launcher, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onShare(final AppInfo app) {
        final ProgressDialog dialog = new ProgressDialog(this);
        dialog.setMessage(getString(R.string.copying));
        dialog.setCancelable(false);
        dialog.show();

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    File src = new File(app.apkPath);
                    if (!src.exists()) {
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                dialog.dismiss();
                                Toast.makeText(MainActivity.this, R.string.share_failed, Toast.LENGTH_SHORT).show();
                            }
                        });
                        return;
                    }

                    File outDir = new File(getCacheDir(), "shared_apks");
                    if (!outDir.exists()) outDir.mkdirs();
                    String outName = app.packageName + "_" + (app.versionName != null ? app.versionName : "1") + ".apk";
                    outName = outName.replaceAll("[^a-zA-Z0-9._-]", "_");
                    File outFile = new File(outDir, outName);
                    copyFile(src, outFile);

                    final Uri uri;
                    try {
                        uri = FileProvider.getUriForFile(MainActivity.this,
                                getPackageName() + ".fileprovider", outFile);
                    } catch (Exception e) {
                        // Fallback for very old devices: file://
                        uri = Uri.fromFile(outFile);
                    }

                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            dialog.dismiss();
                            try {
                                Intent share = new Intent(Intent.ACTION_SEND);
                                share.setType("application/vnd.android.package-archive");
                                share.putExtra(Intent.EXTRA_STREAM, uri);
                                share.putExtra(Intent.EXTRA_TEXT, app.label + " (" + app.packageName + ")");
                                share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                startActivity(Intent.createChooser(share, getString(R.string.share_title)));
                            } catch (Exception e) {
                                Toast.makeText(MainActivity.this, R.string.share_failed, Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            dialog.dismiss();
                            Toast.makeText(MainActivity.this, R.string.share_failed, Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        }).start();
    }

    private void copyFile(File src, File dst) throws IOException {
        FileInputStream in = new FileInputStream(src);
        FileOutputStream out = new FileOutputStream(dst);
        byte[] buf = new byte[8192];
        int len;
        try {
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
        } finally {
            try { in.close(); } catch (Exception ignored) {}
            try { out.close(); } catch (Exception ignored) {}
        }
    }
}
