package app.arifnurrohim.diskusage;

import android.content.Context;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class StorageUtil {

    public static final class Storage {
        public final String label;
        public final String path;
        public final boolean primary;
        public final boolean removable;

        Storage(String label, String path, boolean primary, boolean removable) {
            this.label = label;
            this.path = path;
            this.primary = primary;
            this.removable = removable;
        }
    }

    private StorageUtil() {
    }

    public static List<Storage> list(Context context) {
        List<Storage> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        String internal = Environment.getExternalStorageDirectory().getAbsolutePath();

        if (Prefs.enableRoot(context)) {
            addRoot(result, seen, new Storage(context.getString(R.string.storage_root), "/", false, false));
            addRoot(result, seen, new Storage(context.getString(R.string.storage_termux),
                    "/data/data/com.termux/files/home", false, false));
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            StorageManager manager = (StorageManager) context.getSystemService(Context.STORAGE_SERVICE);
            if (manager != null) {
                for (StorageVolume volume : manager.getStorageVolumes()) {
                    File dir = volume.getDirectory();
                    String path = dir == null ? null : dir.getAbsolutePath();
                    if (path == null && volume.isPrimary()) {
                        path = internal;
                    }
                    if (path == null) {
                        continue;
                    }
                    path = rootOf(path);
                    if (!add(result, seen, new Storage(
                            volume.getDescription(context), path,
                            volume.isPrimary() || volume.isEmulated(),
                            volume.isRemovable()))) {
                        continue;
                    }
                }
            }
        }

        if (add(result, seen, new Storage(
                context.getString(R.string.storage_internal), internal, true, false))) {
            // internal added
        }

        File[] external = context.getExternalFilesDirs(null);
        int index = 0;
        if (external != null) {
            for (File dir : external) {
                if (dir == null) {
                    continue;
                }
                String path = rootOf(dir.getAbsolutePath());
                String label = index == 0
                        ? context.getString(R.string.storage_external)
                        : context.getString(index == 1 ? R.string.storage_sd : R.string.storage_usb);
                add(result, seen, new Storage(label, path, false, true));
                index++;
            }
        }
        return result;
    }

    private static boolean addRoot(List<Storage> result, Set<String> seen, Storage storage) {
        if (storage.path == null || storage.path.isEmpty() || !seen.add(storage.path)) {
            return false;
        }
        for (Storage existing : result) {
            if (existing.path.equals(storage.path)) {
                return false;
            }
        }
        result.add(storage);
        return true;
    }

    private static boolean add(List<Storage> result, Set<String> seen, Storage storage) {
        if (storage.path == null || storage.path.isEmpty()) {
            return false;
        }
        File file = new File(storage.path);
        if (!file.exists()) {
            return false;
        }
        String canonical = storage.path;
        try {
            canonical = file.getCanonicalPath();
        } catch (Exception ignored) {
        }
        if (!seen.add(canonical)) {
            return false;
        }
        for (Storage existing : result) {
            if (existing.path.equals(storage.path)) {
                return false;
            }
        }
        result.add(storage);
        return true;
    }

    private static String rootOf(String path) {
        int marker = path.indexOf("/Android/");
        if (marker > 0) {
            return path.substring(0, marker);
        }
        if (path.endsWith("/Android")) {
            return path.substring(0, path.length() - "/Android".length());
        }
        return path;
    }

    public static long totalBytes(String path) {
        try {
            StatFs stat = new StatFs(path);
            return stat.getBlockCountLong() * stat.getBlockSizeLong();
        } catch (Exception e) {
            return 0L;
        }
    }

    public static long freeBytes(String path) {
        try {
            StatFs stat = new StatFs(path);
            return stat.getAvailableBlocksLong() * stat.getBlockSizeLong();
        } catch (Exception e) {
            return 0L;
        }
    }

    public static String labelFor(Context context, String path) {
        for (Storage storage : list(context)) {
            if (storage.path.equals(path)) {
                return storage.label;
            }
        }
        return path;
    }
}
