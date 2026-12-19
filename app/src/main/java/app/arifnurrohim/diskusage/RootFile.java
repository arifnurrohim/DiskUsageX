package app.arifnurrohim.diskusage;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

public final class RootFile {

    public static final class Entry {
        public final String name;
        public final String path;
        public final boolean directory;
        public final long size;
        public final long modified;

        Entry(String name, String path, boolean directory, long size, long modified) {
            this.name = name;
            this.path = path;
            this.directory = directory;
            this.size = size;
            this.modified = modified;
        }
    }

    private static final class ExecResult {
        final int exit;
        final List<String> lines;

        ExecResult(int exit, List<String> lines) {
            this.exit = exit;
            this.lines = lines;
        }
    }

    private static Boolean suAvailable;

    private RootFile() {
    }

    public static boolean available(Context context) {
        if (!Prefs.enableRoot(context)) {
            return false;
        }
        if (suAvailable == null) {
            ExecResult result = exec("id -u");
            suAvailable = result.exit == 0 && !result.lines.isEmpty()
                    && "0".equals(result.lines.get(0).trim());
        }
        return suAvailable;
    }

    public static List<Entry> list(Context context, File dir) {
        List<Entry> result = new ArrayList<>();
        if (dir == null) {
            return result;
        }
        File[] files = dir.listFiles();
        boolean root = available(context);
        if (files != null) {
            for (File file : files) {
                Entry entry = new Entry(file.getName(), file.getAbsolutePath(),
                        file.isDirectory(), file.length(), file.lastModified());
                if (root && !file.canRead()) {
                    Entry stat = statEntry(context, entry.path, entry.name);
                    if (stat != null) {
                        entry = stat;
                    }
                }
                result.add(entry);
            }
            return result;
        }
        if (!root) {
            return result;
        }
        ExecResult names = exec("ls -A1 -- " + quote(dir.getAbsolutePath()));
        if (names.exit != 0) {
            return result;
        }
        for (String name : names.lines) {
            if (name.isEmpty() || ".".equals(name) || "..".equals(name)) {
                continue;
            }
            Entry entry = statEntry(context, new File(dir, name).getAbsolutePath(), name);
            if (entry != null) {
                result.add(entry);
            }
        }
        return result;
    }

    public static File copyToCache(Context context, String path) {
        if (!available(context)) {
            return null;
        }
        File cache = context.getCacheDir();
        File[] old = cache.listFiles((dir, name) -> name.startsWith("root_open_"));
        if (old != null) {
            for (File file : old) {
                file.delete();
            }
        }
        File output = new File(cache, "root_open_" + System.currentTimeMillis());
        ExecResult result = exec("cp -- " + quote(path) + " " + quote(output.getAbsolutePath()));
        if (result.exit != 0 || !output.exists()) {
            output.delete();
            return null;
        }
        return output;
    }

    public static boolean delete(Context context, String path) {
        File file = new File(path);
        if (file.delete()) {
            return true;
        }
        if (!available(context)) {
            return false;
        }
        return exec("rm -f -- " + quote(path)).exit == 0;
    }

    private static Entry statEntry(Context context, String path, String name) {
        ExecResult result = exec("stat -c '%F\t%s\t%Y' -- " + quote(path));
        if (result.exit != 0 || result.lines.isEmpty()) {
            return null;
        }
        String[] parts = result.lines.get(0).split("\t");
        if (parts.length < 3) {
            return null;
        }
        long size = 0L;
        long modified = 0L;
        try {
            size = Long.parseLong(parts[1]);
            modified = Long.parseLong(parts[2]);
        } catch (NumberFormatException ignored) {
        }
        return new Entry(name, path, parts[0].startsWith("directory"), size, modified);
    }

    private static String quote(String value) {
        return "'" + value.replace("'", "'\\''") + "'";
    }

    private static ExecResult exec(String command) {
        Process process = null;
        try {
            process = Runtime.getRuntime().exec(new String[]{"su", "-c", command});
            List<String> lines = new ArrayList<>();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
            reader.close();
            if (!process.waitFor(15, TimeUnit.SECONDS)) {
                process.destroy();
                return new ExecResult(-1, Collections.emptyList());
            }
            return new ExecResult(process.exitValue(), lines);
        } catch (Exception e) {
            if (process != null) {
                process.destroy();
            }
            return new ExecResult(-1, Collections.emptyList());
        }
    }
}
