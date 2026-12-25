package app.arifnurrohim.diskusage;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class SettingsActivity extends BaseActivity {

    private static final String REPO_OWNER = "arifnurrohim";
    private static final String REPO_NAME = "DiskUsageX";
    private static final int REQUEST_INSTALL_UNKNOWN = 4101;

    private TextView checkUpdatesSubtitle;
    private View updateBanner;
    private TextView updateBannerText;
    private String latestVersion;
    private String latestApkUrl;
    private String latestPageUrl;
    private boolean checkingUpdate;
    private String pendingInstallPath;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        applyWindowInsets();
        findViewById(R.id.top_back).setOnClickListener(v -> finish());
        ((TextView) findViewById(R.id.top_title)).setText(R.string.settings);
        buildContent();
    }

    private void buildContent() {
        LinearLayout content = findViewById(R.id.settings_content);
        content.removeAllViews();

        section(content, R.string.settings_general);

        addSwitchRow(content, R.string.settings_dark_mode, R.string.settings_dark_mode_sub,
                Prefs.isDark(this), (button, checked) -> {
                    Prefs.setDark(this, checked);
                    recreate();
                });
        addColorRow(content);
        addSwitchRow(content, R.string.settings_keep_screen, R.string.settings_keep_screen_sub,
                Prefs.keepScreenOn(this), (button, checked) -> Prefs.setKeepScreenOn(this, checked));
        addSwitchRow(content, R.string.settings_map, R.string.settings_map_sub,
                Prefs.mapEnabled(this), (button, checked) -> Prefs.setMapEnabled(this, checked));
        addRow(content, R.string.settings_reset_open_with, R.string.settings_reset_open_with_sub,
                this::resetOpenWith);

        section(content, R.string.settings_scanning);
        addSwitchRow(content, R.string.settings_scan_on_launch, R.string.settings_scan_on_launch_sub,
                Prefs.scanOnLaunch(this), (button, checked) -> Prefs.setScanOnLaunch(this, checked));
        addSwitchRow(content, R.string.settings_hidden_files, R.string.settings_hidden_files_sub,
                Prefs.scanHiddenFiles(this), (button, checked) -> Prefs.setScanHiddenFiles(this, checked));
        addSwitchRow(content, R.string.settings_hidden_folders, R.string.settings_hidden_folders_sub,
                Prefs.scanHiddenFolders(this), (button, checked) -> Prefs.setScanHiddenFolders(this, checked));

        section(content, R.string.settings_excluded);
        addRow(content, R.string.settings_excluded, R.string.settings_excluded_sub, () -> showRuleDialog(false));

        section(content, R.string.settings_included);
        addRow(content, R.string.settings_included, R.string.settings_included_sub, () -> showRuleDialog(true));

        section(content, R.string.settings_file_types);
        addNote(content, R.string.settings_file_types_sub);
        addTypesActions(content);
        addCategoryGrid(content);

        section(content, R.string.settings_safety);
        addSwitchRow(content, R.string.settings_confirm_delete, R.string.settings_confirm_delete_sub,
                Prefs.confirmDelete(this), (button, checked) -> Prefs.setConfirmDelete(this, checked));

        section(content, R.string.settings_data);
        addRow(content, R.string.settings_stats, R.string.settings_stats_sub, this::showStats);
        addRow(content, R.string.settings_whitelist, R.string.settings_whitelist_sub,
                this::showWhitelist);
        addRow(content, R.string.settings_reset_stats, R.string.settings_reset_stats_sub, this::confirmResetStats);
        addRow(content, R.string.settings_reset, R.string.settings_reset_sub, this::confirmResetAll);

        section(content, R.string.settings_about);
        addRow(content, R.string.about, R.string.about_sub, () ->
                startActivity(new Intent(this, AboutActivity.class)));
        addRow(content, R.string.privacy, R.string.privacy_sub, this::showPrivacy);
        checkUpdatesSubtitle = addRowReturningSubtitle(content, R.string.check_updates,
                R.string.check_updates_sub, this::checkForUpdates);

        updateBanner = createUpdateBanner();
        content.addView(updateBanner);
        refreshUpdateBanner();

        TextView footer = new TextView(this);
        footer.setText(getString(R.string.version_footer, versionName()));
        footer.setTextColor(Colors.textDim(this));
        footer.setTextSize(12);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(dp(20), dp(28), dp(20), dp(28));
        content.addView(footer);
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "1.0.0";
        }
    }

    private TextView addRowReturningSubtitle(LinearLayout parent, int titleRes, int subtitleRes, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(20), dp(12), dp(20), dp(12));
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> action.run());

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText(titleRes);
        title.setTextColor(Colors.text(this));
        title.setTextSize(15);
        TextView subtitle = new TextView(this);
        subtitle.setText(subtitleRes);
        subtitle.setTextColor(Colors.textDim(this));
        subtitle.setTextSize(12);
        subtitle.setPadding(0, dp(2), 0, 0);
        texts.addView(title);
        texts.addView(subtitle);
        row.addView(texts, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        ImageView chevron = new ImageView(this);
        chevron.setImageResource(R.drawable.ic_chevron_right);
        chevron.setColorFilter(Colors.textDim(this));
        row.addView(chevron, new LinearLayout.LayoutParams(dp(20), dp(20)));
        parent.addView(row);
        divider(parent);
        return subtitle;
    }

    private View createUpdateBanner() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(20), dp(12), dp(20), dp(12));
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> showUpdateDialog());
        row.setVisibility(View.GONE);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        updateBannerText = new TextView(this);
        updateBannerText.setTextColor(Colors.accent(this));
        updateBannerText.setTextSize(14);
        texts.addView(updateBannerText);
        row.addView(texts, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        ImageView chevron = new ImageView(this);
        chevron.setImageResource(R.drawable.ic_chevron_right);
        chevron.setColorFilter(Colors.textDim(this));
        row.addView(chevron, new LinearLayout.LayoutParams(dp(20), dp(20)));
        return row;
    }

    private void refreshUpdateBanner() {
        if (updateBanner == null) {
            return;
        }
        if (latestVersion == null || latestVersion.isEmpty()) {
            updateBanner.setVisibility(View.GONE);
            return;
        }
        updateBannerText.setText(getString(R.string.update_available_footer, latestVersion));
        updateBanner.setVisibility(View.VISIBLE);
    }

    private void checkForUpdates() {
        if (checkingUpdate) {
            return;
        }
        checkingUpdate = true;
        if (checkUpdatesSubtitle != null) {
            checkUpdatesSubtitle.setText(R.string.check_updates_checking);
        }
        new Thread(() -> {
            try {
                final ReleaseInfo release = fetchLatestRelease();
                runOnUiThread(() -> {
                    checkingUpdate = false;
                    if (isNewer(release.version, versionName())) {
                        latestVersion = release.version;
                        latestApkUrl = release.apkUrl;
                        latestPageUrl = release.pageUrl;
                        if (checkUpdatesSubtitle != null) {
                            checkUpdatesSubtitle.setText(getString(R.string.check_updates_available, latestVersion));
                        }
                        refreshUpdateBanner();
                        showUpdateDialog();
                    } else {
                        latestVersion = null;
                        latestApkUrl = null;
                        latestPageUrl = null;
                        if (checkUpdatesSubtitle != null) {
                            checkUpdatesSubtitle.setText(R.string.check_updates_up_to_date);
                        }
                        refreshUpdateBanner();
                    }
                });
            } catch (Exception e) {
                String detail = e.toString();
                Log.e("DiskUsageXUpdate", "check failed: " + detail, e);
                runOnUiThread(() -> {
                    checkingUpdate = false;
                    if (checkUpdatesSubtitle != null) {
                        checkUpdatesSubtitle.setText(getString(R.string.check_updates_failed) + ": " + detail);
                    }
                });
            }
        }, "update-check").start();
    }

    private static final class ReleaseInfo {
        final String version;
        final String apkUrl;
        final String pageUrl;

        ReleaseInfo(String version, String apkUrl, String pageUrl) {
            this.version = version;
            this.apkUrl = apkUrl;
            this.pageUrl = pageUrl;
        }
    }

    private ReleaseInfo fetchLatestRelease() throws Exception {
        HttpURLConnection connection = (HttpURLConnection)
                new URL("https://api.github.com/repos/" + REPO_OWNER + "/" + REPO_NAME + "/releases/latest").openConnection();
        connection.setRequestMethod("GET");
        connection.setRequestProperty("Accept", "application/vnd.github+json");
        connection.setRequestProperty("User-Agent", "DiskUsageX/" + versionName());
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(15000);
        try {
            int code = connection.getResponseCode();
            InputStream stream = code >= 200 && code < 300
                    ? connection.getInputStream() : connection.getErrorStream();
            String body = readAll(stream);
            if (code < 200 || code >= 300) {
                throw new RuntimeException("HTTP " + code);
            }
            JSONObject json = new JSONObject(body);
            String version = json.optString("tag_name", "").trim();
            String pageUrl = json.optString("html_url", "").trim();
            String apkUrl = null;
            org.json.JSONArray assets = json.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.optJSONObject(i);
                    if (asset == null) {
                        continue;
                    }
                    String name = asset.optString("name", "");
                    String url = asset.optString("browser_download_url", "");
                    if (name.toLowerCase().endsWith(".apk") && !url.isEmpty()) {
                        apkUrl = url;
                        break;
                    }
                }
            }
            return new ReleaseInfo(version, apkUrl, pageUrl);
        } finally {
            connection.disconnect();
        }
    }

    private static String readAll(InputStream stream) throws Exception {
        StringBuilder builder = new StringBuilder();
        BufferedReader reader = new BufferedReader(new InputStreamReader(stream));
        String line;
        while ((line = reader.readLine()) != null) {
            builder.append(line);
        }
        reader.close();
        return builder.toString();
    }

    private static boolean isNewer(String latest, String current) {
        if (latest == null || latest.isEmpty()) {
            return false;
        }
        String l = latest.startsWith("v") || latest.startsWith("V") ? latest.substring(1) : latest;
        String c = current.startsWith("v") || current.startsWith("V") ? current.substring(1) : current;
        String[] lp = l.split("\\.");
        String[] cp = c.split("\\.");
        int max = Math.max(lp.length, cp.length);
        for (int i = 0; i < max; i++) {
            int lv = i < lp.length ? parseIntPart(lp[i]) : 0;
            int cv = i < cp.length ? parseIntPart(cp[i]) : 0;
            if (lv > cv) {
                return true;
            }
            if (lv < cv) {
                return false;
            }
        }
        return false;
    }

    private static int parseIntPart(String value) {
        if (value == null) {
            return 0;
        }
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch >= '0' && ch <= '9') {
                digits.append(ch);
            } else {
                break;
            }
        }
        if (digits.length() == 0) {
            return 0;
        }
        try {
            return Integer.parseInt(digits.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void showUpdateDialog() {
        if (latestVersion == null || latestVersion.isEmpty()) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.update_available)
                .setMessage(getString(R.string.update_available_message, latestVersion, versionName()))
                .setPositiveButton(R.string.update_now, (dialog, which) -> startUpdate())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void startUpdate() {
        if (latestApkUrl == null || latestApkUrl.isEmpty()) {
            if (latestPageUrl != null && !latestPageUrl.isEmpty()) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(latestPageUrl)));
            } else {
                toast(R.string.check_updates_failed);
            }
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !getPackageManager().canRequestPackageInstalls()) {
            pendingInstallPath = null;
            Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + getPackageName()));
            startActivityForResult(intent, REQUEST_INSTALL_UNKNOWN);
            return;
        }
        downloadAndInstall();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_INSTALL_UNKNOWN) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || getPackageManager().canRequestPackageInstalls()) {
                if (pendingInstallPath != null) {
                    installApk(pendingInstallPath);
                    pendingInstallPath = null;
                } else if (latestApkUrl != null) {
                    downloadAndInstall();
                }
            }
        }
    }

    private void downloadAndInstall() {
        final String url = latestApkUrl;
        final ProgressDialog dialog = new ProgressDialog(this);
        dialog.setMessage(getString(R.string.check_updates_checking));
        dialog.setCancelable(false);
        dialog.show();
        new Thread(() -> {
            try {
                final String path = downloadApk(url);
                runOnUiThread(() -> {
                    if (dialog.isShowing()) {
                        dialog.dismiss();
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !getPackageManager().canRequestPackageInstalls()) {
                        pendingInstallPath = path;
                        Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + getPackageName()));
                        startActivityForResult(intent, REQUEST_INSTALL_UNKNOWN);
                        return;
                    }
                    installApk(path);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (dialog.isShowing()) {
                        dialog.dismiss();
                    }
                    toast(R.string.check_updates_failed);
                });
            }
        }, "update-download").start();
    }

    private String downloadApk(String url) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setRequestProperty("User-Agent", "DiskUsageX/" + versionName());
        connection.setConnectTimeout(30000);
        connection.setReadTimeout(30000);
        try {
            connection.connect();
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new RuntimeException("HTTP " + code);
            }
            File out = new File(getExternalCacheDir() != null ? getExternalCacheDir() : getCacheDir(),
                    "DiskUsageX-update.apk");
            InputStream in = connection.getInputStream();
            FileOutputStream output = new FileOutputStream(out);
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            output.close();
            in.close();
            return out.getAbsolutePath();
        } finally {
            connection.disconnect();
        }
    }

    private void installApk(String path) {
        Uri uri = FileContentProvider.uriFor(path);
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    }

    private void section(LinearLayout parent, int titleRes) {
        TextView title = new TextView(this);
        title.setText(titleRes);
        title.setTextColor(Colors.accent(this));
        title.setTextSize(12);
        title.setAllCaps(true);
        title.setPadding(dp(20), dp(20), dp(20), dp(8));
        parent.addView(title);
    }

    private void addNote(LinearLayout parent, int textRes) {
        TextView note = new TextView(this);
        note.setText(textRes);
        note.setTextColor(Colors.textDim(this));
        note.setTextSize(13);
        note.setPadding(dp(20), 0, dp(20), dp(6));
        parent.addView(note);
    }

    private void divider(LinearLayout parent) {
        View divider = new View(this);
        divider.setBackgroundColor(Colors.divider(this));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        params.leftMargin = dp(20);
        params.rightMargin = dp(20);
        parent.addView(divider, params);
    }

    private void addSwitchRow(LinearLayout parent, int titleRes, int subtitleRes,
                              boolean checked, android.widget.CompoundButton.OnCheckedChangeListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(20), dp(12), dp(20), dp(12));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText(titleRes);
        title.setTextColor(Colors.text(this));
        title.setTextSize(15);
        TextView subtitle = new TextView(this);
        subtitle.setText(subtitleRes);
        subtitle.setTextColor(Colors.textDim(this));
        subtitle.setTextSize(12);
        subtitle.setPadding(0, dp(2), 0, 0);
        texts.addView(title);
        texts.addView(subtitle);
        row.addView(texts, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Switch toggle = new Switch(this);
        toggle.setChecked(checked);
        toggle.setOnCheckedChangeListener(listener);
        row.addView(toggle);
        parent.addView(row);
        divider(parent);
    }

    private void addCategoryGrid(LinearLayout parent) {
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(2);
        grid.setPadding(dp(14), 0, dp(14), dp(6));
        for (Category category : Category.values()) {
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.HORIZONTAL);
            cell.setGravity(Gravity.CENTER_VERTICAL);
            cell.setFocusable(true);
            cell.setClickable(true);
            cell.setPadding(dp(6), dp(8), dp(6), dp(8));

            View dot = new View(this);
            GradientDrawable dotBg = new GradientDrawable();
            dotBg.setShape(GradientDrawable.OVAL);
            dotBg.setColor(Colors.category(this, category));
            dot.setBackground(dotBg);
            LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dp(10), dp(10));
            dotParams.rightMargin = dp(8);
            cell.addView(dot, dotParams);

            TextView title = new TextView(this);
            title.setText(category.labelRes);
            title.setTextColor(Colors.text(this));
            title.setTextSize(14);
            cell.addView(title, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            CheckBox check = new CheckBox(this);
            check.setChecked(Prefs.isCategoryEnabled(this, category));
            check.setClickable(false);
            check.setFocusable(false);
            check.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (!isChecked && enabledCount() <= 1) {
                    buttonView.setChecked(true);
                    toast(R.string.keep_one_type);
                    return;
                }
                Prefs.setCategoryEnabled(this, category, isChecked);
            });
            cell.addView(check);
            cell.setOnClickListener(v -> check.setChecked(!check.isChecked()));

            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
            params.width = 0;
            params.height = GridLayout.LayoutParams.WRAP_CONTENT;
            params.setGravity(Gravity.FILL);
            grid.addView(cell, params);
        }
        parent.addView(grid);
        divider(parent);
    }

    private int enabledCount() {
        int count = 0;
        for (Category category : Category.values()) {
            if (Prefs.isCategoryEnabled(this, category)) {
                count++;
            }
        }
        return count;
    }

    private void addColorRow(LinearLayout parent) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(20), dp(12), dp(20), dp(12));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText(R.string.settings_accent);
        title.setTextColor(Colors.text(this));
        title.setTextSize(15);
        TextView subtitle = new TextView(this);
        subtitle.setText(R.string.settings_accent_sub);
        subtitle.setTextColor(Colors.textDim(this));
        subtitle.setTextSize(12);
        texts.addView(title);
        texts.addView(subtitle);
        row.addView(texts, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout swatches = new LinearLayout(this);
        swatches.setOrientation(LinearLayout.HORIZONTAL);
        swatches.setGravity(Gravity.CENTER_VERTICAL);
        int[] accents = {R.color.accent_lavender, R.color.accent_teal, R.color.accent_pink};
        int current = Prefs.accent(this);
        for (int i = 0; i < accents.length; i++) {
            final int index = i;
            View swatch = new View(this);
            GradientDrawable swatchBg = new GradientDrawable();
            swatchBg.setShape(GradientDrawable.OVAL);
            swatchBg.setColor(getResources().getColor(accents[i], getTheme()));
            if (current == i) {
                swatchBg.setStroke(dp(2), Colors.text(this));
            }
            swatch.setBackground(swatchBg);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(28), dp(28));
            params.leftMargin = dp(6);
            swatch.setOnClickListener(v -> {
                Prefs.setAccent(this, index);
                recreate();
            });
            swatches.addView(swatch, params);
        }
        row.addView(swatches);
        parent.addView(row);
        divider(parent);
    }

    private void resetOpenWith() {
        List<String> keys = Prefs.openWithKeys(this);
        if (keys.isEmpty()) {
            Toast.makeText(this, R.string.settings_reset_open_with_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[keys.size()];
        boolean[] checked = new boolean[keys.size()];
        for (int i = 0; i < keys.size(); i++) {
            labels[i] = displayOpenWithKey(keys.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_reset_open_with)
                .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton(R.string.reset_selected, (dialog, which) -> {
                    int count = 0;
                    for (int i = 0; i < keys.size(); i++) {
                        if (checked[i]) {
                            Prefs.clearOpenWithKey(this, keys.get(i));
                            count++;
                        }
                    }
                    if (count == 0) {
                        Toast.makeText(this, R.string.settings_reset_open_with_none, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, R.string.settings_reset_open_with_done, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNeutralButton(R.string.reset_all, (dialog, which) -> {
                    Prefs.clearOpenWithDefaults(this);
                    Toast.makeText(this, R.string.settings_reset_open_with_done, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private String displayOpenWithKey(String key) {
        if (key.startsWith("ext:")) {
            return key.substring(4);
        }
        if (key.startsWith("mime:")) {
            return key.substring(5);
        }
        return key;
    }

    private void addRow(LinearLayout parent, int titleRes, int subtitleRes, Runnable onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(20), dp(14), dp(20), dp(14));
        row.setClickable(true);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText(titleRes);
        title.setTextColor(Colors.text(this));
        title.setTextSize(15);
        TextView subtitle = new TextView(this);
        subtitle.setText(subtitleRes);
        subtitle.setTextColor(Colors.textDim(this));
        subtitle.setTextSize(12);
        texts.addView(title);
        texts.addView(subtitle);
        row.addView(texts, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        ImageView chevron = new ImageView(this);
        chevron.setImageResource(R.drawable.ic_chevron_right);
        chevron.setColorFilter(Colors.textDim(this));
        row.addView(chevron, new LinearLayout.LayoutParams(dp(20), dp(20)));
        row.setOnClickListener(v -> onClick.run());
        parent.addView(row);
        divider(parent);
    }

    private Set<String> ruleFolders(boolean include) {
        return new LinkedHashSet<>(include ? Prefs.includedFolders(this) : Prefs.excludedFolders(this));
    }

    private void saveRuleFolders(boolean include, Set<String> folders) {
        if (include) {
            Prefs.setIncludedFolders(this, folders);
        } else {
            Prefs.setExcludedFolders(this, folders);
        }
    }

    private void showRuleDialog(final boolean include) {
        Set<String> folders = ruleFolders(include);
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(include ? R.string.settings_included : R.string.settings_excluded);
        if (folders.isEmpty()) {
            builder.setMessage(include ? R.string.included_empty : R.string.excluded_empty);
        } else {
            final List<String> paths = new ArrayList<>(folders);
            String[] labels = new String[paths.size()];
            for (int i = 0; i < labels.length; i++) {
                labels[i] = paths.get(i);
            }
            builder.setItems(labels, (dialog, which) -> confirmRemoveRule(paths.get(which), include));
        }
        builder.setPositiveButton(include ? R.string.included_add : R.string.excluded_add,
                (dialog, which) -> showFolderPicker(include));
        builder.setNegativeButton(R.string.close, null);
        if (!folders.isEmpty()) {
            builder.setNeutralButton(include ? R.string.included_clear : R.string.excluded_clear,
                    (dialog, which) -> {
                        saveRuleFolders(include, Collections.emptySet());
                        toast(include ? R.string.included_cleared : R.string.excluded_cleared);
                    });
        }
        builder.show();
    }

    private void confirmRemoveRule(String path, final boolean include) {
        new AlertDialog.Builder(this)
                .setTitle(include ? R.string.included_remove_title : R.string.excluded_remove_title)
                .setMessage(getString(include ? R.string.included_remove_confirm
                        : R.string.excluded_remove_confirm, path))
                .setPositiveButton(R.string.remove, (dialog, which) -> {
                    Set<String> folders = ruleFolders(include);
                    folders.remove(path);
                    saveRuleFolders(include, folders);
                    showRuleDialog(include);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showFolderPicker(final boolean include) {
        List<StorageUtil.Storage> storages = StorageUtil.list(this);
        if (storages.isEmpty()) {
            toast(R.string.no_storage);
            return;
        }
        String startPath = null;
        Set<String> selected = Prefs.selectedStorages(this);
        for (StorageUtil.Storage storage : storages) {
            if (selected.contains(storage.path)) {
                startPath = storage.path;
                break;
            }
        }
        if (startPath == null) {
            startPath = storages.get(0).path;
        }
        showPickerFor(new File(startPath), new File(startPath), include);
    }

    private void showPickerFor(final File root, final File current, final boolean include) {
        final File[] all = current.listFiles();
        final List<File> dirs = new ArrayList<>();
        if (all != null) {
            for (File file : all) {
                if (file.isDirectory()) {
                    dirs.add(file);
                }
            }
        }
        Collections.sort(dirs, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        final List<String> entries = new ArrayList<>();
        entries.add(getString(R.string.select_this_folder));
        final boolean canGoUp = !current.getAbsolutePath().equals(root.getAbsolutePath());
        if (canGoUp) {
            entries.add(getString(R.string.up));
        }
        for (File dir : dirs) {
            entries.add(dir.getName() + "/");
        }
        new AlertDialog.Builder(this)
                .setTitle(current.getAbsolutePath())
                .setItems(entries.toArray(new String[0]), (dialog, which) -> {
                    if (which == 0) {
                        if (!canGoUp) {
                            toast(include ? R.string.included_root_warning : R.string.excluded_root_warning);
                            return;
                        }
                        String path = current.getAbsolutePath();
                        Set<String> folders = ruleFolders(include);
                        folders.add(path);
                        saveRuleFolders(include, folders);
                        toast(getString(include ? R.string.included_added : R.string.excluded_added, path));
                        showRuleDialog(include);
                    } else if (canGoUp && which == 1) {
                        showPickerFor(root, current.getParentFile(), include);
                    } else {
                        int index = which - (canGoUp ? 2 : 1);
                        showPickerFor(root, dirs.get(index), include);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void addTypesActions(LinearLayout parent) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        row.setPadding(dp(20), 0, dp(20), dp(4));

        TextView selectAll = typesAction(R.string.select_all_types);
        selectAll.setOnClickListener(v -> setAllCategories(true));
        row.addView(selectAll);

        TextView clearAll = typesAction(R.string.deselect_all_types);
        LinearLayout.LayoutParams clearParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clearParams.leftMargin = dp(18);
        clearAll.setLayoutParams(clearParams);
        clearAll.setOnClickListener(v -> setAllCategories(false));
        row.addView(clearAll);

        parent.addView(row);
    }

    private TextView typesAction(int textRes) {
        TextView view = new TextView(this);
        view.setText(textRes);
        view.setTextColor(Colors.accent(this));
        view.setTextSize(12);
        view.setTypeface(null, android.graphics.Typeface.BOLD);
        view.setPadding(dp(6), dp(8), dp(6), dp(8));
        view.setClickable(true);
        view.setFocusable(true);
        return view;
    }

    private void setAllCategories(boolean enabled) {
        for (Category category : Category.values()) {
            Prefs.setCategoryEnabled(this, category, enabled);
        }
        recreate();
    }

    private void showStats() {
        List<Prefs.ScanRecord> history = Prefs.scanHistory(this);
        long lastRun = Prefs.lastRun(this);
        if (history.isEmpty() && lastRun > 0) {
            history.add(new Prefs.ScanRecord(lastRun, Prefs.lastFiles(this),
                    Prefs.lastFolders(this), Prefs.totalRecovered(this)));
        }

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(20), dp(4), dp(20), dp(4));

        TextView hero = new TextView(this);
        hero.setText(FormatUtil.size(this, Prefs.totalRecovered(this)));
        hero.setTextColor(Colors.accent(this));
        hero.setTextSize(30);
        hero.setTypeface(null, android.graphics.Typeface.BOLD);
        container.addView(hero);

        TextView heroLabel = new TextView(this);
        heroLabel.setText(R.string.stats_recovered_label);
        heroLabel.setTextColor(Colors.textDim(this));
        heroLabel.setTextSize(12);
        container.addView(heroLabel);

        LinearLayout tiles = new LinearLayout(this);
        tiles.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tilesParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tilesParams.topMargin = dp(16);
        tiles.addView(statTile(FormatUtil.count((int) Prefs.execCount(this)),
                R.string.stats_executions_short), weightedTile());
        tiles.addView(statTile(FormatUtil.count((int) Prefs.lastFiles(this)),
                R.string.stats_files_short), weightedTile());
        tiles.addView(statTile(FormatUtil.count((int) Prefs.lastFolders(this)),
                R.string.stats_folders_short), weightedTile());
        container.addView(tiles, tilesParams);

        TextView chartTitle = new TextView(this);
        chartTitle.setText(R.string.stats_chart_title);
        chartTitle.setTextColor(Colors.accent(this));
        chartTitle.setTextSize(11);
        chartTitle.setAllCaps(true);
        LinearLayout.LayoutParams chartTitleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        chartTitleParams.topMargin = dp(20);
        container.addView(chartTitle, chartTitleParams);

        StatsChartView chart = new StatsChartView(this);
        chart.setRecords(history);
        LinearLayout.LayoutParams chartParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(140));
        chartParams.topMargin = dp(6);
        container.addView(chart, chartParams);

        TextView lastRunView = new TextView(this);
        lastRunView.setText(getString(R.string.stats_last_run,
                lastRun == 0 ? getString(R.string.never) : FormatUtil.date(lastRun)));
        lastRunView.setTextColor(Colors.textDim(this));
        lastRunView.setTextSize(11);
        LinearLayout.LayoutParams lastRunParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lastRunParams.topMargin = dp(8);
        container.addView(lastRunView, lastRunParams);

        new AlertDialog.Builder(this)
                .setTitle(R.string.statistics)
                .setView(container)
                .setPositiveButton(R.string.close, null)
                .setNeutralButton(R.string.reset, (dialog, which) -> confirmResetStats())
                .show();
    }

    private LinearLayout.LayoutParams weightedTile() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        params.rightMargin = dp(8);
        return params;
    }

    private View statTile(String value, int labelRes) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable background = new GradientDrawable();
        background.setColor(Colors.surface(this));
        background.setCornerRadius(dp(12));
        tile.setBackground(background);
        tile.setPadding(dp(10), dp(10), dp(10), dp(10));

        TextView valueView = new TextView(this);
        valueView.setText(value);
        valueView.setTextColor(Colors.text(this));
        valueView.setTextSize(16);
        valueView.setTypeface(null, android.graphics.Typeface.BOLD);
        tile.addView(valueView);

        TextView labelView = new TextView(this);
        labelView.setText(labelRes);
        labelView.setTextColor(Colors.textDim(this));
        labelView.setTextSize(10);
        labelView.setPadding(0, dp(2), 0, 0);
        tile.addView(labelView);
        return tile;
    }

    private void showWhitelist() {
        final List<String> paths = new ArrayList<>(Prefs.whitelistedFiles(this));
        if (paths.isEmpty()) {
            toast(R.string.settings_whitelist_empty);
            return;
        }
        Collections.sort(paths, (a, b) -> new File(a).getName()
                .compareToIgnoreCase(new File(b).getName()));
        final WhitelistAdapter adapter = new WhitelistAdapter(paths);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(getString(R.string.settings_whitelist_title, paths.size()))
                .setAdapter(adapter, null)
                .setPositiveButton(R.string.restore_all, null)
                .setNegativeButton(R.string.close, null)
                .create();
        adapter.setListener(() -> {
            if (paths.isEmpty()) {
                dialog.dismiss();
            } else {
                dialog.setTitle(getString(R.string.settings_whitelist_title, paths.size()));
            }
        });
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    Prefs.clearWhitelistedFiles(this);
                    toast(R.string.settings_whitelist_done);
                    dialog.dismiss();
                }));
        dialog.show();
    }

    private interface WhitelistListener {
        void onChanged();
    }

    private class WhitelistAdapter extends BaseAdapter {

        private final List<String> paths;
        private WhitelistListener listener;

        WhitelistAdapter(List<String> paths) {
            this.paths = paths;
        }

        void setListener(WhitelistListener listener) {
            this.listener = listener;
        }

        @Override
        public int getCount() {
            return paths.size();
        }

        @Override
        public String getItem(int position) {
            return paths.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout row;
            TextView name;
            TextView path;
            TextView remove;
            if (convertView == null) {
                row = new LinearLayout(SettingsActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(16), dp(7), dp(8), dp(7));

                LinearLayout texts = new LinearLayout(SettingsActivity.this);
                texts.setOrientation(LinearLayout.VERTICAL);
                name = new TextView(SettingsActivity.this);
                name.setTextSize(14);
                name.setTextColor(Colors.text(SettingsActivity.this));
                name.setMaxLines(1);
                name.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                path = new TextView(SettingsActivity.this);
                path.setTextSize(10);
                path.setTextColor(Colors.textDim(SettingsActivity.this));
                path.setMaxLines(1);
                path.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                texts.addView(name);
                texts.addView(path);
                row.addView(texts, new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                remove = new TextView(SettingsActivity.this);
                remove.setText("\u2715");
                remove.setTextSize(18);
                remove.setTextColor(SettingsActivity.this.getColor(R.color.danger));
                remove.setGravity(Gravity.CENTER);
                remove.setClickable(true);
                remove.setFocusable(true);
                remove.setContentDescription(getString(R.string.restore));
                LinearLayout.LayoutParams removeParams = new LinearLayout.LayoutParams(
                        dp(36), dp(36));
                row.addView(remove, removeParams);
                row.setTag(new Object[]{name, path, remove});
            } else {
                row = (LinearLayout) convertView;
                Object[] views = (Object[]) row.getTag();
                name = (TextView) views[0];
                path = (TextView) views[1];
                remove = (TextView) views[2];
            }
            final int index = position;
            String fullPath = paths.get(position);
            name.setText(new File(fullPath).getName());
            path.setText(fullPath);
            remove.setOnClickListener(v -> restorePath(index));
            return row;
        }

        private void restorePath(int index) {
            if (index < 0 || index >= paths.size()) {
                return;
            }
            String path = paths.get(index);
            Set<String> current = Prefs.whitelistedFiles(SettingsActivity.this);
            current.remove(path);
            Prefs.setWhitelistedFiles(SettingsActivity.this, current);
            paths.remove(index);
            notifyDataSetChanged();
            toast(getString(R.string.whitelist_restored, new File(path).getName()));
            if (listener != null) {
                listener.onChanged();
            }
        }
    }

    private void confirmResetStats() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_reset_stats)
                .setMessage(R.string.settings_reset_stats_confirm)
                .setPositiveButton(R.string.reset, (dialog, which) -> {
                    Prefs.resetStats(this);
                    toast(R.string.settings_reset_stats_done);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void confirmResetAll() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_reset)
                .setMessage(R.string.settings_reset_confirm)
                .setPositiveButton(R.string.reset, (dialog, which) -> {
                    Prefs.resetAll(this);
                    recreate();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showPrivacy() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.privacy)
                .setMessage(R.string.privacy_body)
                .setPositiveButton(R.string.close, null)
                .show();
    }
}
