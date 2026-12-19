package app.arifnurrohim.diskusage;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FolderContentAdapter extends BaseAdapter {

    public interface Listener {
        void onSelectionChanged();
    }

    private static final int TYPE_FOLDER = 0;
    private static final int TYPE_FILE = 1;

    private final Context context;
    private final LayoutInflater inflater;
    private final List<Node> items = new ArrayList<>();
    private final Set<String> selected = new HashSet<>();
    private Listener listener;

    public FolderContentAdapter(Context context) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<Node> nodes) {
        items.clear();
        if (nodes != null) {
            items.addAll(nodes);
        }
        notifyDataSetChanged();
    }

    public void clearSelection() {
        selected.clear();
        notifyDataSetChanged();
        notifySelection();
    }

    public void selectAll() {
        for (Node node : items) {
            if (!node.directory) {
                selected.add(node.path);
            }
        }
        notifyDataSetChanged();
        notifySelection();
    }

    public List<Node> selectedNodes() {
        List<Node> result = new ArrayList<>();
        for (Node node : items) {
            if (!node.directory && selected.contains(node.path)) {
                result.add(node);
            }
        }
        return result;
    }

    public int selectedCount() {
        return selected.size();
    }

    public long selectedBytes() {
        long total = 0L;
        for (Node node : items) {
            if (!node.directory && selected.contains(node.path)) {
                total += node.size;
            }
        }
        return total;
    }

    public int selectableCount() {
        int count = 0;
        for (Node node : items) {
            if (!node.directory) {
                count++;
            }
        }
        return count;
    }

    public void retainExisting() {
        Set<String> available = new HashSet<>();
        for (Node node : items) {
            if (!node.directory) {
                available.add(node.path);
            }
        }
        selected.retainAll(available);
        notifySelection();
    }

    private void notifySelection() {
        if (listener != null) {
            listener.onSelectionChanged();
        }
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public Node getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public int getViewTypeCount() {
        return 2;
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).directory ? TYPE_FOLDER : TYPE_FILE;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        Node node = items.get(position);
        if (node.directory) {
            return folderView(node, convertView, parent);
        }
        return fileView(node, convertView, parent);
    }

    private View folderView(Node node, View convertView, ViewGroup parent) {
        View view = convertView;
        if (view == null) {
            view = inflater.inflate(R.layout.item_folder, parent, false);
        }
        TextView name = view.findViewById(R.id.folder_name);
        TextView subtitle = view.findViewById(R.id.folder_subtitle);
        TextView size = view.findViewById(R.id.folder_size);
        ImageView icon = view.findViewById(R.id.folder_icon);

        name.setText(node.name);
        subtitle.setText(context.getString(R.string.folder_subtitle,
                FormatUtil.count(node.fileCount)));
        size.setText(FormatUtil.size(context, node.size));

        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(8f * context.getResources().getDisplayMetrics().density);
        background.setColor(Colors.withAlpha(Colors.category(context, node.category), 60));
        icon.setBackground(background);
        icon.setImageResource(node.hasChildren() ? R.drawable.ic_folder : R.drawable.ic_folder_open);
        icon.setColorFilter(Colors.category(context, node.category));
        return view;
    }

    private View fileView(Node node, View convertView, ViewGroup parent) {
        View view = convertView;
        if (view == null) {
            view = inflater.inflate(R.layout.item_file, parent, false);
        }
        TextView name = view.findViewById(R.id.file_name);
        TextView path = view.findViewById(R.id.file_path);
        TextView size = view.findViewById(R.id.file_size);
        CheckBox check = view.findViewById(R.id.file_check);
        View dot = view.findViewById(R.id.file_dot);

        check.setVisibility(View.VISIBLE);
        name.setText(node.name);
        path.setText(node.path);
        size.setText(FormatUtil.size(context, node.size));
        check.setOnCheckedChangeListener(null);
        check.setChecked(selected.contains(node.path));
        check.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                selected.add(node.path);
            } else {
                selected.remove(node.path);
            }
            notifySelection();
        });

        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.OVAL);
        background.setColor(Colors.category(context, node.category));
        dot.setBackground(background);
        return view;
    }
}
