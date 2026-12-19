package app.arifnurrohim.diskusage;

import android.content.Context;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public final class ScanCache {

    private static final int MAGIC = 0x44555831;
    private static final int VERSION = 1;
    private static final String FILE_NAME = "last_scan.dat";

    public static final class Cached {
        public final Scanner.Result result;
        public final long savedAt;

        Cached(Scanner.Result result, long savedAt) {
            this.result = result;
            this.savedAt = savedAt;
        }
    }

    private ScanCache() {
    }

    private static File file(Context context) {
        return new File(context.getFilesDir(), FILE_NAME);
    }

    public static void save(Context context, Scanner.Result result, long savedAt) {
        if (context == null || result == null || result.root == null) {
            return;
        }
        File target = file(context);
        File temp = new File(target.getParentFile(), FILE_NAME + ".tmp");
        DataOutputStream out = null;
        try {
            out = new DataOutputStream(new BufferedOutputStream(
                    new GZIPOutputStream(new FileOutputStream(temp))));
            out.writeInt(MAGIC);
            out.writeInt(VERSION);
            out.writeLong(savedAt);
            out.writeInt(result.storageRoots.size());
            for (Node storage : result.storageRoots) {
                out.writeUTF(storage.name == null ? "" : storage.name);
                out.writeUTF(storage.path == null ? "" : storage.path);
            }
            out.writeInt(result.allFiles.size());
            for (Node node : result.allFiles) {
                out.writeUTF(node.path);
                out.writeLong(node.size);
                out.writeLong(node.modified);
                out.writeByte(node.category.ordinal());
            }
            out.close();
            out = null;
            if (target.exists() && !target.delete()) {
                return;
            }
            if (!temp.renameTo(target)) {
                temp.delete();
            }
        } catch (Exception e) {
            temp.delete();
        } finally {
            if (out != null) {
                try {
                    out.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    public static void clear(Context context) {
        if (context != null) {
            file(context).delete();
        }
    }

    public static Cached load(Context context) {
        if (context == null) {
            return null;
        }
        File source = file(context);
        if (!source.exists()) {
            return null;
        }
        DataInputStream in = null;
        try {
            in = new DataInputStream(new BufferedInputStream(
                    new GZIPInputStream(new FileInputStream(source))));
            if (in.readInt() != MAGIC || in.readInt() != VERSION) {
                return null;
            }
            long savedAt = in.readLong();
            int storageCount = in.readInt();
            if (storageCount <= 0) {
                return null;
            }
            List<StorageUtil.Storage> storages = new ArrayList<>();
            for (int i = 0; i < storageCount; i++) {
                String label = in.readUTF();
                String path = in.readUTF();
                storages.add(new StorageUtil.Storage(label, path, i == 0, false));
            }
            int fileCount = in.readInt();
            if (fileCount < 0) {
                return null;
            }

            Scanner.Result result = new Scanner.Result();
            result.root = new Node("", "", true);
            Map<String, Node> dirs = new HashMap<>();
            for (StorageUtil.Storage storage : storages) {
                String name = storage.label == null || storage.label.isEmpty()
                        ? storage.path : storage.label;
                Node root = new Node(name, storage.path, true);
                result.root.addChild(root);
                result.storageRoots.add(root);
                dirs.put(storage.path, root);
                result.folderCount++;
            }

            for (int i = 0; i < fileCount; i++) {
                String path = in.readUTF();
                long size = in.readLong();
                long modified = in.readLong();
                int category = in.readByte();
                String storagePath = findStorage(path, storages);
                if (storagePath == null) {
                    continue;
                }
                Node parent = ensureDirectory(path, storagePath, dirs, result);
                if (parent == null) {
                    continue;
                }
                String name = path.substring(path.lastIndexOf('/') + 1);
                Node node = new Node(name, path, false);
                node.size = Math.max(0L, size);
                node.modified = modified;
                node.depth = parent.depth + 1;
                node.category = category >= 0 && category < Category.values().length
                        ? Category.values()[category] : Category.UNKNOWN;
                parent.addChild(node);
                result.allFiles.add(node);
                result.totalBytes += node.size;
                result.fileCount++;
            }

            aggregate(result);
            return new Cached(result, savedAt);
        } catch (Exception e) {
            return null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static String findStorage(String path, List<StorageUtil.Storage> storages) {
        String best = null;
        for (StorageUtil.Storage storage : storages) {
            String base = storage.path;
            if (base == null || base.isEmpty()) {
                continue;
            }
            String prefix = base.endsWith("/") ? base : base + "/";
            if (path.equals(base) || path.startsWith(prefix)) {
                if (best == null || base.length() > best.length()) {
                    best = base;
                }
            }
        }
        return best;
    }

    private static Node ensureDirectory(String filePath, String storagePath,
                                        Map<String, Node> dirs, Scanner.Result result) {
        String path = parentOf(filePath);
        Deque<String> missing = new ArrayDeque<>();
        while (path != null && !dirs.containsKey(path)) {
            if (path.length() < storagePath.length()) {
                return null;
            }
            missing.push(path);
            path = parentOf(path);
        }
        Node parent = path == null ? null : dirs.get(path);
        if (parent == null) {
            return null;
        }
        while (!missing.isEmpty()) {
            String dirPath = missing.pop();
            Node dir = new Node(nameOf(dirPath), dirPath, true);
            dir.depth = parent.depth + 1;
            parent.addChild(dir);
            dirs.put(dirPath, dir);
            result.folderCount++;
            parent = dir;
        }
        return parent;
    }

    private static String parentOf(String path) {
        int index = path.lastIndexOf('/');
        if (index <= 0) {
            return null;
        }
        return path.substring(0, index);
    }

    private static String nameOf(String path) {
        return path.substring(path.lastIndexOf('/') + 1);
    }

    private static void aggregate(Scanner.Result result) {
        List<Node> nodes = new ArrayList<>();
        Deque<Node> stack = new ArrayDeque<>();
        for (Node storage : result.storageRoots) {
            stack.push(storage);
        }
        while (!stack.isEmpty()) {
            Node node = stack.pop();
            nodes.add(node);
            if (node.children != null) {
                for (Node child : node.children) {
                    stack.push(child);
                }
            }
        }
        for (int i = nodes.size() - 1; i >= 0; i--) {
            Node node = nodes.get(i);
            if (node.parent != null) {
                node.parent.size += node.size;
                node.parent.fileCount += node.fileCount;
            }
            if (node.directory && node.children != null) {
                Category best = Category.UNKNOWN;
                long bestSize = -1;
                for (Node child : node.children) {
                    if (child.size > bestSize) {
                        bestSize = child.size;
                        best = child.category;
                    }
                }
                if (bestSize >= 0) {
                    node.category = best;
                }
            }
        }
    }
}
