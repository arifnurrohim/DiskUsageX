package app.arifnurrohim.diskusage;

import java.util.ArrayList;
import java.util.List;

public final class Node {
    public final String name;
    public final String path;
    public final boolean directory;
    public Node parent;
    public List<Node> children;
    public long size;
    public long modified;
    public int fileCount;
    public int depth;
    public Category category = Category.UNKNOWN;

    public Node(String name, String path, boolean directory) {
        this.name = name;
        this.path = path;
        this.directory = directory;
    }

    public boolean hasChildren() {
        return children != null && !children.isEmpty();
    }

    public List<Node> children() {
        if (children == null) {
            children = new ArrayList<>();
        }
        return children;
    }

    public void addChild(Node child) {
        children().add(child);
        child.parent = this;
    }

    public void removeFromParent() {
        if (parent != null && parent.children != null) {
            parent.children.remove(this);
            Node p = parent;
            while (p != null) {
                p.size -= size;
                p.fileCount -= fileCount;
                p = p.parent;
            }
            parent = null;
        }
    }

    public String displayName() {
        if (name == null || name.isEmpty()) {
            return path;
        }
        return name;
    }
}
