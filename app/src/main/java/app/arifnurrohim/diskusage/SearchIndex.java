package app.arifnurrohim.diskusage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

final class SearchIndex {
    private static final int MAX_CACHED = 32;

    static final class Result {
        final List<Node> items;
        final long bytes;

        Result(List<Node> items, long bytes) {
            this.items = items;
            this.bytes = bytes;
        }
    }

    private final Map<Node, String> lowerNames = new HashMap<>();
    private final Map<String, Result> cache = new LinkedHashMap<String, Result>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Result> eldest) {
            return size() > MAX_CACHED;
        }
    };

    void index(Scanner.Result result) {
        cache.clear();
        lowerNames.clear();
        if (result == null) {
            return;
        }
        for (Node file : result.allFiles) {
            lowerNames.put(file, lower(file.name));
        }
        Deque<Node> stack = new ArrayDeque<>();
        stack.push(result.root);
        while (!stack.isEmpty()) {
            Node node = stack.pop();
            if (node == null) {
                continue;
            }
            lowerNames.put(node, lower(node.name));
            if (node.children != null) {
                for (Node child : node.children) {
                    stack.push(child);
                }
            }
        }
    }

    void invalidate() {
        cache.clear();
    }

    String lowerName(Node node) {
        String cached = lowerNames.get(node);
        if (cached != null) {
            return cached;
        }
        String value = lower(node.name);
        lowerNames.put(node, value);
        return value;
    }

    Result query(String key, Supplier<Result> compute) {
        Result hit = cache.get(key);
        if (hit != null) {
            return hit;
        }
        Result computed = compute.get();
        cache.put(key, computed);
        return computed;
    }

    private static String lower(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }
}
