package io.applist;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Lists installed apps with filtering and per-app actions. */
public class AppListActivity extends Activity {

    /** API levels offered in the filter spinners. */
    private static final int[] FILTER_APIS = {
            18, 19, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 36
    };

    private static final String PREFS = "filters";

    private ListView list;
    private TextView emptyView;
    private AppAdapter adapter;
    private ProgressDialog loading;

    private final List<AppEntry> allApps = new ArrayList<AppEntry>();

    private boolean hideSystem = true;
    private int minSdkFilter = 0;      // 0 = any
    private boolean minSdkAtLeast = true;
    private int targetSdkFilter = 0;   // 0 = any
    private boolean targetSdkAtLeast = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        list = (ListView) findViewById(R.id.list);
        emptyView = (TextView) findViewById(R.id.empty);
        adapter = new AppAdapter(this);
        list.setAdapter(adapter);
        list.setEmptyView(emptyView);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                showDetails((AppEntry) adapter.getItem(position));
            }
        });

        restorePrefs();
        loadApps();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        MenuItem hide = menu.findItem(R.id.action_hide_system);
        if (hide != null) {
            hide.setChecked(hideSystem);
        }
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_filter) {
            showFilterDialog();
            return true;
        }
        if (id == R.id.action_refresh) {
            loadApps();
            return true;
        }
        if (id == R.id.action_hide_system) {
            hideSystem = !item.isChecked();
            item.setChecked(hideSystem);
            applyFilters();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ---------------------------------------------------------------- loading

    private void loadApps() {
        if (loading == null || !loading.isShowing()) {
            loading = ProgressDialog.show(this, null, getString(R.string.loading), true, false);
        }
        final PackageManager pm = getPackageManager();
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<AppEntry> result = new ArrayList<AppEntry>();
                try {
                    List<PackageInfo> packages = pm.getInstalledPackages(0);
                    if (packages != null) {
                        for (PackageInfo pi : packages) {
                            if (pi == null) {
                                continue;
                            }
                            AppEntry entry = AppEntry.from(pm, pi);
                            if (entry != null) {
                                result.add(entry);
                            }
                        }
                    }
                } catch (Throwable t) {
                    // keep whatever we have
                }

                final Collator collator = Collator.getInstance(Locale.getDefault());
                Collections.sort(result, new Comparator<AppEntry>() {
                    @Override
                    public int compare(AppEntry a, AppEntry b) {
                        int c = collator.compare(a.label, b.label);
                        if (c != 0) {
                            return c;
                        }
                        return a.pkg.compareTo(b.pkg);
                    }
                });

                final List<AppEntry> sorted = result;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        allApps.clear();
                        allApps.addAll(sorted);
                        applyFilters();
                        dismissLoading();
                    }
                });
            }
        }, "app-loader").start();
    }

    private void dismissLoading() {
        if (loading != null) {
            try {
                if (loading.isShowing()) {
                    loading.dismiss();
                }
            } catch (Throwable ignored) {
                // ignore
            }
            loading = null;
        }
    }

    // --------------------------------------------------------------- filtering

    private boolean matches(AppEntry e) {
        if (hideSystem && e.system) {
            return false;
        }
        if (minSdkFilter != 0) {
            if (minSdkAtLeast ? e.minSdk < minSdkFilter : e.minSdk > minSdkFilter) {
                return false;
            }
        }
        if (targetSdkFilter != 0) {
            if (targetSdkAtLeast ? e.targetSdk < targetSdkFilter : e.targetSdk > targetSdkFilter) {
                return false;
            }
        }
        return true;
    }

    private void applyFilters() {
        List<AppEntry> shown = new ArrayList<AppEntry>(allApps.size());
        for (AppEntry e : allApps) {
            if (matches(e)) {
                shown.add(e);
            }
        }
        adapter.setItems(shown);

        String subtitle;
        if (shown.size() == allApps.size()) {
            subtitle = shown.size() + " apps";
        } else {
            subtitle = shown.size() + " of " + allApps.size() + " apps";
        }
        if (getActionBar() != null) {
            getActionBar().setSubtitle(subtitle);
        }
        if (allApps.isEmpty()) {
            emptyView.setText(R.string.no_apps);
        } else if (shown.isEmpty()) {
            emptyView.setText(R.string.no_matches);
        }
        savePrefs();
    }

    private void showFilterDialog() {
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_filter, null);

        final Spinner spMin = (Spinner) content.findViewById(R.id.sp_min_sdk);
        final Spinner spTarget = (Spinner) content.findViewById(R.id.sp_tgt_sdk);
        final RadioGroup rgMin = (RadioGroup) content.findViewById(R.id.rg_min_dir);
        final RadioGroup rgTarget = (RadioGroup) content.findViewById(R.id.rg_tgt_dir);

        String[] minLabels = new String[FILTER_APIS.length + 1];
        minLabels[0] = getString(R.string.any);
        String[] targetLabels = new String[FILTER_APIS.length + 1];
        targetLabels[0] = getString(R.string.any);
        for (int i = 0; i < FILTER_APIS.length; i++) {
            String name = AppEntry.versionName(FILTER_APIS[i]);
            minLabels[i + 1] = name + " (" + FILTER_APIS[i] + ")";
            targetLabels[i + 1] = String.valueOf(FILTER_APIS[i]);
        }

        ArrayAdapter<String> minAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, minLabels);
        minAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spMin.setAdapter(minAdapter);

        ArrayAdapter<String> targetAdapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, targetLabels);
        targetAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTarget.setAdapter(targetAdapter);

        spMin.setSelection(indexOfFilter(minSdkFilter));
        spTarget.setSelection(indexOfFilter(targetSdkFilter));
        rgMin.check(minSdkAtLeast ? R.id.rb_min_at_least : R.id.rb_min_at_most);
        rgTarget.check(targetSdkAtLeast ? R.id.rb_tgt_at_least : R.id.rb_tgt_at_most);

        new AlertDialog.Builder(this)
                .setTitle(R.string.filter_title)
                .setView(content)
                .setPositiveButton(R.string.filter_apply, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        minSdkFilter = filterValueAt(spMin.getSelectedItemPosition());
                        targetSdkFilter = filterValueAt(spTarget.getSelectedItemPosition());
                        minSdkAtLeast = rgMin.getCheckedRadioButtonId() == R.id.rb_min_at_least;
                        targetSdkAtLeast = rgTarget.getCheckedRadioButtonId() == R.id.rb_tgt_at_least;
                        applyFilters();
                    }
                })
                .setNeutralButton(R.string.filter_reset, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        minSdkFilter = 0;
                        targetSdkFilter = 0;
                        minSdkAtLeast = true;
                        targetSdkAtLeast = true;
                        applyFilters();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static int indexOfFilter(int value) {
        if (value == 0) {
            return 0;
        }
        for (int i = 0; i < FILTER_APIS.length; i++) {
            if (FILTER_APIS[i] == value) {
                return i + 1;
            }
        }
        return 0;
    }

    private static int filterValueAt(int position) {
        if (position <= 0 || position > FILTER_APIS.length) {
            return 0;
        }
        return FILTER_APIS[position - 1];
    }

    // --------------------------------------------------------------- details

    private void showDetails(final AppEntry entry) {
        StringBuilder msg = new StringBuilder();
        msg.append(getString(R.string.d_pkg, entry.pkg)).append('\n');
        String version = entry.versionName != null ? entry.versionName : "?";
        msg.append(getString(R.string.d_ver, version, entry.versionCode)).append('\n');
        msg.append(getString(R.string.d_req, entry.requirement(this))).append('\n');
        msg.append(getString(R.string.d_tgt, entry.targetSdk)).append('\n');
        msg.append(getString(R.string.d_size, formatSize(entry.apkSize))).append('\n');
        msg.append(getString(entry.system ? R.string.d_type_system : R.string.d_type_user)).append('\n');
        if (entry.sourceDir != null) {
            msg.append(getString(R.string.d_path, entry.sourceDir));
        }

        final String[] actions = new String[]{
                getString(R.string.open_app),
                getString(R.string.app_info),
                getString(R.string.share_apk)
        };

        new AlertDialog.Builder(this)
                .setTitle(entry.label)
                .setMessage(msg.toString())
                .setItems(actions, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            openApp(entry);
                        } else if (which == 1) {
                            openAppSettings(entry);
                        } else {
                            shareApk(entry);
                        }
                    }
                })
                .setNegativeButton(R.string.close, null)
                .show();
    }

    private void openApp(AppEntry entry) {
        try {
            Intent intent = getPackageManager().getLaunchIntentForPackage(entry.pkg);
            if (intent == null) {
                toast(R.string.no_launch);
                return;
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Throwable t) {
            toast(R.string.no_launch);
        }
    }

    private void openAppSettings(AppEntry entry) {
        try {
            Intent intent = new Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + entry.pkg));
            startActivity(intent);
        } catch (Throwable t) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Throwable ignored) {
                toast(R.string.settings_failed);
            }
        }
    }

    private void shareApk(AppEntry entry) {
        if (entry.sourceDir == null || !new File(entry.sourceDir).exists()) {
            toast(R.string.share_failed);
            return;
        }
        try {
            Uri uri = Uri.parse("content://" + getPackageName() + ".apk" + entry.sourceDir);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("application/vnd.android.package-archive");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send, getString(R.string.share_apk) + ": " + entry.label));
        } catch (Throwable t) {
            toast(R.string.share_failed);
        }
    }

    // ----------------------------------------------------------------- utils

    private static String formatSize(long bytes) {
        if (bytes <= 0) {
            return "?";
        }
        if (bytes < 1024) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024) {
            return String.format(Locale.US, "%.1f KB", kb);
        }
        double mb = kb / 1024.0;
        return String.format(Locale.US, "%.1f MB", mb);
    }

    private void toast(int resId) {
        Toast.makeText(this, resId, Toast.LENGTH_SHORT).show();
    }

    private void restorePrefs() {
        SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
        hideSystem = sp.getBoolean("hideSystem", true);
        minSdkFilter = sp.getInt("minSdkFilter", 0);
        minSdkAtLeast = sp.getBoolean("minSdkAtLeast", true);
        targetSdkFilter = sp.getInt("targetSdkFilter", 0);
        targetSdkAtLeast = sp.getBoolean("targetSdkAtLeast", true);
    }

    private void savePrefs() {
        SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
        sp.edit()
                .putBoolean("hideSystem", hideSystem)
                .putInt("minSdkFilter", minSdkFilter)
                .putBoolean("minSdkAtLeast", minSdkAtLeast)
                .putInt("targetSdkFilter", targetSdkFilter)
                .putBoolean("targetSdkAtLeast", targetSdkAtLeast)
                .apply();
    }
}
