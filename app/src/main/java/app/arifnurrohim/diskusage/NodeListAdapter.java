package app.arifnurrohim.diskusage;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class NodeListAdapter extends BaseAdapter {

    private final Context context;
    private final LayoutInflater inflater;
    private final List<Node> items = new ArrayList<>();

    public NodeListAdapter(Context context) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
    }

    public void setItems(List<Node> nodes) {
        items.clear();
        if (nodes != null) {
            items.addAll(nodes);
        }
        notifyDataSetChanged();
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
    public View getView(int position, View convertView, ViewGroup parent) {
        View view = convertView;
        if (view == null) {
            view = inflater.inflate(R.layout.item_folder, parent, false);
        }
        Node node = items.get(position);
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
}
