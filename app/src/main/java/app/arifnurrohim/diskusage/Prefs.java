package app.arifnurrohim.diskusage;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class Prefs {

    public static final int ACCENT_LAVENDER = 0;
    public static final int ACCENT_TEAL = 1;
    public static final int ACCENT_PINK = 2;

    public static final int SORT_SIZE = 0;
    public static final int SORT_NAME = 1;
    public static final int SORT_DATE = 2;

    private static final String NAME = "disk_usage_x_settings";

    private Prefs() {
    }

    private static SharedPreferences p(Context context) {
        return context.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static void applyTheme(Activity activity) {
        activity.setTheme(themeRes(activity));
    }

    public static int themeRes(Context context) {
        boolean dark = isDark(context);
        int accent = accent(context);
        if (dark) {
            switch (accent) {
                case ACCENT_TEAL:
                    return R.style.Theme_DiskUsageX_Teal;
                case ACCENT_PINK:
                    return R.style.Theme_DiskUsageX_Pink;
                default:
                    return R.style.Theme_DiskUsageX;
            }
        }
        switch (accent) {
            case ACCENT_TEAL:
                return R.style.Theme_DiskUsageX_Light_Teal;
            case ACCENT_PINK:
                return R.style.Theme_DiskUsageX_Light_Pink;
            default:
                return R.style.Theme_DiskUsageX_Light;
        }
    }

    public static boolean isDark(Context context) {
        return p(context).getBoolean("dark", true);
    }

    public static void setDark(Context context, boolean value) {
        p(context).edit().putBoolean("dark", value).apply();
    }

    public static int accent(Context context) {
        return p(context).getInt("accent", ACCENT_LAVENDER);
    }

    public static void setAccent(Context context, int value) {
        p(context).edit().putInt("accent", value).apply();
    }

    public static boolean keepScreenOn(Context context) {
        return p(context).getBoolean("keep_screen_on", false);
    }

    public static void setKeepScreenOn(Context context, boolean value) {
        p(context).edit().putBoolean("keep_screen_on", value).apply();
    }

    public static boolean mapEnabled(Context context) {
        return p(context).getBoolean("map_enabled", false);
    }

    public static void setMapEnabled(Context context, boolean value) {
        p(context).edit().putBoolean("map_enabled", value).apply();
    }

    public static boolean scanOnLaunch(Context context) {
        return p(context).getBoolean("scan_on_launch", false);
    }

    public static void setScanOnLaunch(Context context, boolean value) {
        p(context).edit().putBoolean("scan_on_launch", value).apply();
    }

    public static String openWithPackage(Context context, String mime) {
        return p(context).getString("open_with_" + mime, null);
    }

    public static void setOpenWithPackage(Context context, String mime, String packageName) {
        if (packageName == null) {
            p(context).edit().remove("open_with_" + mime).apply();
            return;
        }
        p(context).edit().putString("open_with_" + mime, packageName).apply();
    }

    public static void clearOpenWithDefaults(Context context) {
        SharedPreferences prefs = p(context);
        SharedPreferences.Editor editor = prefs.edit();
        for (String key : prefs.getAll().keySet()) {
            if (key.startsWith("open_with_")) {
                editor.remove(key);
            }
        }
        editor.apply();
    }

    public static List<String> openWithKeys(Context context) {
        List<String> keys = new ArrayList<>();
        for (String key : p(context).getAll().keySet()) {
            if (key.startsWith("open_with_")) {
                keys.add(key.substring("open_with_".length()));
            }
        }
        Collections.sort(keys);
        return keys;
    }

    public static void clearOpenWithKey(Context context, String key) {
        p(context).edit().remove("open_with_" + key).apply();
    }

    public static boolean scanHiddenFiles(Context context) {
        return p(context).getBoolean("scan_hidden_files", false);
    }

    public static void setScanHiddenFiles(Context context, boolean value) {
        p(context).edit().putBoolean("scan_hidden_files", value).apply();
    }

    public static boolean scanHiddenFolders(Context context) {
        return p(context).getBoolean("scan_hidden_folders", false);
    }

    public static void setScanHiddenFolders(Context context, boolean value) {
        p(context).edit().putBoolean("scan_hidden_folders", value).apply();
    }

    public static boolean confirmDelete(Context context) {
        return p(context).getBoolean("confirm_delete", true);
    }

    public static void setConfirmDelete(Context context, boolean value) {
        p(context).edit().putBoolean("confirm_delete", value).apply();
    }

    public static boolean isCategoryEnabled(Context context, Category category) {
        return p(context).getBoolean("cat_" + category.name(), true);
    }

    public static void setCategoryEnabled(Context context, Category category, boolean value) {
        p(context).edit().putBoolean("cat_" + category.name(), value).apply();
    }

    public static int sortField(Context context) {
        return p(context).getInt("sort_field", SORT_SIZE);
    }

    public static void setSortField(Context context, int value) {
        p(context).edit().putInt("sort_field", value).apply();
    }

    public static boolean sortAscending(Context context) {
        return p(context).getBoolean("sort_ascending", false);
    }

    public static void setSortAscending(Context context, boolean value) {
        p(context).edit().putBoolean("sort_ascending", value).apply();
    }

    public static Set<String> selectedStorages(Context context) {
        String raw = p(context).getString("storages", "");
        Set<String> result = new LinkedHashSet<>();
        if (raw != null && !raw.isEmpty()) {
            for (String part : raw.split("\n")) {
                if (!part.isEmpty()) {
                    result.add(part);
                }
            }
        }
        return result;
    }

    public static Set<String> whitelistedFiles(Context context) {
        String raw = p(context).getString("whitelisted_files", "");
        Set<String> result = new LinkedHashSet<>();
        if (raw != null && !raw.isEmpty()) {
            for (String part : raw.split("\n")) {
                if (!part.isEmpty()) {
                    result.add(part);
                }
            }
        }
        return result;
    }

    public static void setWhitelistedFiles(Context context, Set<String> paths) {
        StringBuilder builder = new StringBuilder();
        for (String path : paths) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(path);
        }
        p(context).edit().putString("whitelisted_files", builder.toString()).apply();
    }

    public static void addWhitelistedFile(Context context, String path) {
        Set<String> paths = whitelistedFiles(context);
        if (paths.add(path)) {
            setWhitelistedFiles(context, paths);
        }
    }

    public static void clearWhitelistedFiles(Context context) {
        p(context).edit().remove("whitelisted_files").apply();
    }

    public static Set<String> excludedFolders(Context context) {
        String raw = p(context).getString("excluded_folders", "");
        Set<String> result = new LinkedHashSet<>();
        if (raw != null && !raw.isEmpty()) {
            for (String part : raw.split("\n")) {
                if (!part.isEmpty()) {
                    result.add(part);
                }
            }
        }
        return result;
    }

    public static Set<String> includedFolders(Context context) {
        String raw = p(context).getString("included_folders", "");
        Set<String> result = new LinkedHashSet<>();
        if (raw != null && !raw.isEmpty()) {
            for (String part : raw.split("\n")) {
                if (!part.isEmpty()) {
                    result.add(part);
                }
            }
        }
        return result;
    }

    public static void setIncludedFolders(Context context, Set<String> folders) {
        StringBuilder builder = new StringBuilder();
        for (String folder : folders) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(folder);
        }
        p(context).edit().putString("included_folders", builder.toString()).apply();
    }

    public static void setExcludedFolders(Context context, Set<String> folders) {
        StringBuilder builder = new StringBuilder();
        for (String folder : folders) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(folder);
        }
        p(context).edit().putString("excluded_folders", builder.toString()).apply();
    }

    public static void setSelectedStorages(Context context, Set<String> paths) {
        StringBuilder builder = new StringBuilder();
        for (String path : paths) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(path);
        }
        p(context).edit().putString("storages", builder.toString()).apply();
    }

    public static long lastRun(Context context) {
        return p(context).getLong("stats_last_run", 0L);
    }

    public static long execCount(Context context) {
        return p(context).getLong("stats_exec_count", 0L);
    }

    public static long lastFiles(Context context) {
        return p(context).getLong("stats_last_files", 0L);
    }

    public static long lastFolders(Context context) {
        return p(context).getLong("stats_last_folders", 0L);
    }

    public static long totalRecovered(Context context) {
        return p(context).getLong("stats_total_recovered", 0L);
    }

    public static final class ScanRecord {
        public final long time;
        public final long files;
        public final long folders;
        public final long recovered;

        ScanRecord(long time, long files, long folders, long recovered) {
            this.time = time;
            this.files = files;
            this.folders = folders;
            this.recovered = recovered;
        }
    }

    public static List<ScanRecord> scanHistory(Context context) {
        String raw = p(context).getString("scan_history", "");
        List<ScanRecord> result = new ArrayList<>();
        if (raw == null || raw.isEmpty()) {
            return result;
        }
        for (String line : raw.split("\n")) {
            String[] parts = line.split(",");
            if (parts.length < 4) {
                continue;
            }
            try {
                result.add(new ScanRecord(Long.parseLong(parts[0]), Long.parseLong(parts[1]),
                        Long.parseLong(parts[2]), Long.parseLong(parts[3])));
            } catch (NumberFormatException ignored) {
            }
        }
        return result;
    }

    private static String historyToString(List<ScanRecord> records) {
        StringBuilder builder = new StringBuilder();
        for (ScanRecord record : records) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(record.time).append(',')
                    .append(record.files).append(',')
                    .append(record.folders).append(',')
                    .append(record.recovered);
        }
        return builder.toString();
    }

    public static void recordScan(Context context, long files, long folders) {
        long now = System.currentTimeMillis();
        List<ScanRecord> history = new ArrayList<>(scanHistory(context));
        history.add(new ScanRecord(now, files, folders, 0L));
        while (history.size() > 7) {
            history.remove(0);
        }
        p(context).edit()
                .putLong("stats_last_run", now)
                .putLong("stats_exec_count", execCount(context) + 1)
                .putLong("stats_last_files", files)
                .putLong("stats_last_folders", folders)
                .putString("scan_history", historyToString(history))
                .apply();
    }

    public static void recordRecovered(Context context, long bytes) {
        long freed = Math.max(0L, bytes);
        List<ScanRecord> history = new ArrayList<>(scanHistory(context));
        if (!history.isEmpty()) {
            ScanRecord last = history.remove(history.size() - 1);
            history.add(new ScanRecord(last.time, last.files, last.folders, last.recovered + freed));
        }
        p(context).edit()
                .putLong("stats_total_recovered", totalRecovered(context) + freed)
                .putString("scan_history", historyToString(history))
                .apply();
    }

    public static void resetStats(Context context) {
        p(context).edit()
                .remove("stats_last_run")
                .remove("stats_exec_count")
                .remove("stats_last_files")
                .remove("stats_last_folders")
                .remove("stats_total_recovered")
                .remove("scan_history")
                .apply();
    }

    public static void resetAll(Context context) {
        p(context).edit().clear().apply();
    }
}
