package app.arifnurrohim.diskusage;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class FileAdapter extends BaseAdapter {

    public interface Listener {
        void onSelectionChanged();
    }

    private final Context context;
    private final LayoutInflater inflater;
    private final List<Node> items = new ArrayList<>();
    private final Set<String> selected = new HashSet<>();
    private Listener listener;

    public FileAdapter(Context context) {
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
            selected.add(node.path);
        }
        notifyDataSetChanged();
        notifySelection();
    }

    public List<Node> selectedNodes() {
        List<Node> result = new ArrayList<>();
        for (Node node : items) {
            if (selected.contains(node.path)) {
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
            if (selected.contains(node.path)) {
                total += node.size;
            }
        }
        return total;
    }

    public void retainExisting() {
        Set<String> available = new HashSet<>();
        for (Node node : items) {
            available.add(node.path);
        }
        selected.retainAll(available);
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

    public void toggle(Node node) {
        if (!selected.remove(node.path)) {
            selected.add(node.path);
        }
        notifyDataSetChanged();
        notifySelection();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View view = convertView;
        if (view == null) {
            view = inflater.inflate(R.layout.item_file, parent, false);
        }
        final Node node = items.get(position);
        TextView name = view.findViewById(R.id.file_name);
        TextView path = view.findViewById(R.id.file_path);
        TextView size = view.findViewById(R.id.file_size);
        CheckBox check = view.findViewById(R.id.file_check);
        View dot = view.findViewById(R.id.file_dot);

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
        view.setOnClickListener(v -> toggle(node));
        return view;
    }
}
