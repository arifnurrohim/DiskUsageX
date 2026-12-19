package app.arifnurrohim.diskusage;

import android.content.Context;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class Scanner {

    public interface Listener {
        void onProgress(long files, long bytes, String currentPath);

        void onFinished(Result result);

        void onError(Throwable error);
    }

    public static final class Result {
        public Node root;
        public final List<Node> storageRoots = new ArrayList<>();
        public final List<Node> allFiles = new ArrayList<>();
        public long totalBytes;
        public int fileCount;
        public int folderCount;
        public long elapsedMs;
        public boolean cancelled;
    }

    private static final int MAX_DEPTH = 64;

    private final Context context;
    private final List<StorageUtil.Storage> storages;
    private final boolean hiddenFiles;
    private final boolean hiddenFolders;
    private final Set<Category> enabled;
    private final Set<String> excludedFolders;
    private final Set<String> includedFolders;
    private final boolean hasIncludes;
    private final Listener listener;

    private volatile boolean cancelled;
    private int progressFiles;
    private long progressBytes;
    private long lastProgress;
    private String progressPath = "";

    public Scanner(Context context, List<StorageUtil.Storage> storages, boolean hiddenFiles,
                   boolean hiddenFolders, Set<Category> enabled, Set<String> excludedFolders,
                   Set<String> includedFolders, Listener listener) {
        this.context = context;
        this.storages = storages;
        this.hiddenFiles = hiddenFiles;
        this.hiddenFolders = hiddenFolders;
        this.enabled = enabled;
        this.excludedFolders = normalizeFolders(excludedFolders);
        this.includedFolders = normalizeFolders(includedFolders);
        this.hasIncludes = !this.includedFolders.isEmpty();
        this.listener = listener;
    }

    private static Set<String> normalizeFolders(Set<String> folders) {
        Set<String> result = new HashSet<>();
        if (folders != null) {
            for (String folder : folders) {
                if (folder == null || folder.isEmpty()) {
                    continue;
                }
                String value = folder;
                while (value.length() > 1 && value.endsWith("/")) {
                    value = value.substring(0, value.length() - 1);
                }
                result.add(value);
            }
        }
        return result;
    }

    private boolean isUnder(String path, String folder) {
        if (path.equals(folder)) {
            return true;
        }
        String prefix = folder.endsWith("/") ? folder : folder + "/";
        return path.startsWith(prefix);
    }

    private boolean isExcluded(String path) {
        for (String excluded : excludedFolders) {
            if (isUnder(path, excluded)) {
                return true;
            }
        }
        return false;
    }

    private boolean isIncluded(String path) {
        if (!hasIncludes) {
            return true;
        }
        for (String included : includedFolders) {
            if (isUnder(path, included)) {
                return true;
            }
        }
        return false;
    }

    private boolean leadsToInclude(String path) {
        if (!hasIncludes) {
            return true;
        }
        for (String included : includedFolders) {
            if (isUnder(included, path)) {
                return true;
            }
        }
        return false;
    }

    public void cancel() {
        cancelled = true;
    }

    private void progress(String path) {
        progressPath = path;
        long now = System.currentTimeMillis();
        if (now - lastProgress >= 200 && listener != null) {
            lastProgress = now;
            listener.onProgress(progressFiles, progressBytes, progressPath);
        }
    }

    public void scan() {
        long start = System.currentTimeMillis();
        Result result = new Result();
        result.root = new Node("", "", true);
        List<Node> nodes = new ArrayList<>();
        nodes.add(result.root);
        Deque<Node> stack = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();

        boolean rootSelected = false;
        for (StorageUtil.Storage storage : storages) {
            if ("/".equals(storage.path)) {
                rootSelected = true;
            }
            String name = storage.label == null || storage.label.isEmpty() ? storage.path : storage.label;
            Node root = new Node(name, storage.path, true);
            result.root.addChild(root);
            result.storageRoots.add(root);
            nodes.add(root);
            result.folderCount++;
            String canonical;
            try {
                canonical = new File(storage.path).getCanonicalPath();
            } catch (Exception e) {
                canonical = storage.path;
            }
            visited.add(canonical);
            stack.push(root);
        }

        if (Prefs.enableRoot(context) && !rootSelected) {
            Node browse = new Node(context.getString(R.string.storage_root), "/", true);
            result.root.addChild(browse);
            result.folderCount++;
            for (RootFile.Entry child : RootFile.list(context, new File("/"))) {
                if (!hiddenFolders && child.name.startsWith(".")) {
                    continue;
                }
                Node node = new Node(child.name, child.path, child.directory);
                node.size = child.size;
                node.modified = child.modified;
                if (child.directory) {
                    node.fileCount = 0;
                    result.folderCount++;
                } else {
                    node.fileCount = 1;
                    node.category = Category.of(child.name);
                    result.allFiles.add(node);
                    result.fileCount++;
                    result.totalBytes += child.size;
                }
                browse.addChild(node);
                nodes.add(node);
            }
        }

        try {
            while (!stack.isEmpty() && !cancelled) {
                Node dir = stack.pop();
                if (dir.depth >= MAX_DEPTH) {
                    continue;
                }
                progress(dir.path);
                List<RootFile.Entry> children = RootFile.list(context, new File(dir.path));
                for (RootFile.Entry file : children) {
                    if (cancelled) {
                        break;
                    }
                    String name = file.name;
                    boolean isDirectory = file.directory;
                    if (isDirectory) {
                        if (!hiddenFolders && name.startsWith(".")) {
                            continue;
                        }
                        String dirPath = file.path;
                        if (isExcluded(dirPath)) {
                            continue;
                        }
                        if (!isIncluded(dirPath) && !leadsToInclude(dirPath)) {
                            continue;
                        }
                        Node child = new Node(name, dirPath, true);
                        child.depth = dir.depth + 1;
                        dir.addChild(child);
                        nodes.add(child);
                        result.folderCount++;
                        String canonical;
                        try {
                            canonical = new File(file.path).getCanonicalPath();
                        } catch (Exception e) {
                            canonical = child.path;
                        }
                        if (visited.add(canonical)) {
                            stack.push(child);
                        }
                    } else {
                        if (!hiddenFiles && name.startsWith(".")) {
                            continue;
                        }
                        if (!isIncluded(file.path)) {
                            continue;
                        }
                        Category category = Category.of(name);
                        if (!enabled.contains(category)) {
                            continue;
                        }
                        long length = file.size;
                        if (length < 0) {
                            length = 0;
                        }
                        Node child = new Node(name, file.path, false);
                        child.depth = dir.depth + 1;
                        child.size = length;
                        child.fileCount = 1;
                        child.modified = file.modified;
                        child.category = category;
                        dir.addChild(child);
                        nodes.add(child);
                        result.allFiles.add(child);
                        result.totalBytes += length;
                        result.fileCount++;
                        progressBytes = result.totalBytes;
                    }
                    progressFiles = result.fileCount;
                    progress(file.path);
                }
            }

            for (int i = nodes.size() - 1; i >= 0; i--) {
                Node node = nodes.get(i);
                if (node.parent != null) {
                    node.parent.size += node.size;
                    node.parent.fileCount += node.fileCount;
                }
                if (node.directory) {
                    Category best = Category.UNKNOWN;
                    long bestSize = -1;
                    if (node.children != null) {
                        for (Node child : node.children) {
                            if (child.size > bestSize) {
                                bestSize = child.size;
                                best = child.category;
                            }
                        }
                    }
                    if (bestSize >= 0) {
                        node.category = best;
                    }
                }
            }
        } catch (Throwable error) {
            result.elapsedMs = System.currentTimeMillis() - start;
            result.cancelled = cancelled;
            if (listener != null) {
                listener.onError(error);
            }
            return;
        }

        result.elapsedMs = System.currentTimeMillis() - start;
        result.cancelled = cancelled;
        if (listener != null) {
            listener.onFinished(result);
        }
    }
}
