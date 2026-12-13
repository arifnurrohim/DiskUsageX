package app.arifnurrohim.diskusage;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class SettingsActivity extends BaseActivity {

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
        addCategoryGrid(content);

        section(content, R.string.settings_safety);
        addSwitchRow(content, R.string.settings_confirm_delete, R.string.settings_confirm_delete_sub,
                Prefs.confirmDelete(this), (button, checked) -> Prefs.setConfirmDelete(this, checked));

        section(content, R.string.settings_data);
        addRow(content, R.string.settings_stats, R.string.settings_stats_sub, this::showStats);
        addRow(content, R.string.settings_reset_stats, R.string.settings_reset_stats_sub, this::confirmResetStats);
        addRow(content, R.string.settings_reset, R.string.settings_reset_sub, this::confirmResetAll);

        section(content, R.string.settings_about);
        addRow(content, R.string.about, R.string.about_sub, () ->
                startActivity(new Intent(this, AboutActivity.class)));
        addRow(content, R.string.privacy, R.string.privacy_sub, this::showPrivacy);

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

    private void showStats() {
        long lastRun = Prefs.lastRun(this);
        String message = getString(R.string.stats_last_run,
                lastRun == 0 ? getString(R.string.never) : FormatUtil.date(lastRun))
                + "\n" + getString(R.string.stats_executions, Prefs.execCount(this))
                + "\n" + getString(R.string.stats_files, FormatUtil.count((int) Prefs.lastFiles(this)))
                + "\n" + getString(R.string.stats_folders, FormatUtil.count((int) Prefs.lastFolders(this)))
                + "\n" + getString(R.string.stats_recovered, FormatUtil.size(this, Prefs.totalRecovered(this)));
        new AlertDialog.Builder(this)
                .setTitle(R.string.statistics)
                .setMessage(message)
                .setPositiveButton(R.string.close, null)
                .setNeutralButton(R.string.reset, (dialog, which) -> confirmResetStats())
                .show();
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
