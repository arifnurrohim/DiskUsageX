package app.arifnurrohim.diskusage;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
        final String stderr;

        ExecResult(int exit, List<String> lines, String stderr) {
            this.exit = exit;
            this.lines = lines;
            this.stderr = stderr;
        }
    }

    private static Boolean suAvailable;
    private static long lastRootCheck;

    private RootFile() {
    }

    public static boolean available(Context context) {
        if (!Prefs.enableRoot(context)) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (suAvailable == null || (!suAvailable && now - lastRootCheck > 1000L)) {
            ExecResult result = exec("id -u");
            suAvailable = result.exit == 0 && !result.lines.isEmpty()
                    && "0".equals(result.lines.get(0).trim());
            lastRootCheck = now;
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
            List<String> statPaths = new ArrayList<>();
            for (File file : files) {
                if (root && !file.canRead()) {
                    statPaths.add(file.getAbsolutePath());
                }
            }
            Map<String, Entry> stats = statEntries(context, statPaths);
            for (File file : files) {
                Entry entry = new Entry(file.getName(), file.getAbsolutePath(),
                        file.isDirectory(), file.length(), file.lastModified());
                Entry stat = stats.get(entry.path);
                if (stat != null) {
                    entry = stat;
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
        List<String> paths = new ArrayList<>();
        for (String name : names.lines) {
            if (name.isEmpty() || ".".equals(name) || "..".equals(name)) {
                continue;
            }
            paths.add(new File(dir, name).getAbsolutePath());
        }
        Map<String, Entry> stats = statEntries(context, paths);
        for (String path : paths) {
            Entry entry = stats.get(path);
            if (entry == null) {
                File file = new File(path);
                entry = new Entry(file.getName(), path, file.isDirectory(),
                        file.isDirectory() ? 4096L : 0L, file.lastModified());
            }
            result.add(entry);
        }
        return result;
    }

    public static boolean exists(Context context, String path) {
        if (new File(path).exists()) {
            return true;
        }
        if (!available(context)) {
            return false;
        }
        return exec("test -e " + quote(path)).exit == 0;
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

    private static Map<String, Entry> statEntries(Context context, List<String> paths) {
        Map<String, Entry> result = new HashMap<>();
        if (paths.isEmpty()) {
            return result;
        }
        for (int start = 0; start < paths.size(); start += 80) {
            int end = Math.min(start + 80, paths.size());
            StringBuilder command = new StringBuilder("stat -c '%n\t%F\t%s\t%Y' --");
            for (int i = start; i < end; i++) {
                command.append(' ').append(quote(paths.get(i)));
            }
            ExecResult output = exec(command.toString());
            for (String line : output.lines) {
                String[] parts = line.split("\t", 4);
                if (parts.length < 4) {
                    continue;
                }
                long size = 0L;
                long modified = 0L;
                try {
                    size = Long.parseLong(parts[2]);
                    modified = Long.parseLong(parts[3]);
                } catch (NumberFormatException ignored) {
                }
                result.put(parts[0], new Entry(new File(parts[0]).getName(), parts[0],
                        parts[1].startsWith("directory"), size, modified));
            }
        }
        return result;
    }

    private static String quote(String value) {
        return "'" + value.replace("'", "'\\''") + "'";
    }

    private static ExecResult exec(String command) {
        Process process = null;
        try {
            process = Runtime.getRuntime().exec(new String[]{"su", "-mm", "-c", command});
            List<String> lines = new ArrayList<>();
            StringBuilder stderr = new StringBuilder();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
            reader.close();
            BufferedReader errorReader = new BufferedReader(
                    new InputStreamReader(process.getErrorStream()));
            String errorLine;
            while ((errorLine = errorReader.readLine()) != null) {
                stderr.append(errorLine).append('\n');
            }
            errorReader.close();
            if (!process.waitFor(15, TimeUnit.SECONDS)) {
                process.destroy();
                return new ExecResult(-1, Collections.emptyList(), "");
            }
            return new ExecResult(process.exitValue(), lines, stderr.toString());
        } catch (Exception e) {
            if (process != null) {
                process.destroy();
            }
            return new ExecResult(-1, Collections.emptyList(), "");
        }
    }
}
