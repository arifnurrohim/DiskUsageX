package app.arifnurrohim.diskusage;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class TypeAdapter extends BaseAdapter {

    public static final class Stat {
        public final Category category;
        public final long size;
        public final int count;
        public final float fraction;

        public Stat(Category category, long size, int count, float fraction) {
            this.category = category;
            this.size = size;
            this.count = count;
            this.fraction = fraction;
        }
    }

    private final Context context;
    private final LayoutInflater inflater;
    private final List<Stat> items = new ArrayList<>();

    public TypeAdapter(Context context) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
    }

    public void setItems(List<Stat> stats) {
        items.clear();
        if (stats != null) {
            items.addAll(stats);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public Stat getItem(int position) {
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
            view = inflater.inflate(R.layout.item_type, parent, false);
        }
        Stat stat = items.get(position);
        View dot = view.findViewById(R.id.type_dot);
        TextView name = view.findViewById(R.id.type_name);
        TextView count = view.findViewById(R.id.type_count);
        TextView size = view.findViewById(R.id.type_size);
        TextView percent = view.findViewById(R.id.type_percent);
        ProgressBar bar = view.findViewById(R.id.type_bar);

        int color = Colors.category(context, stat.category);
        GradientDrawable background = new GradientDrawable();
        background.setShape(GradientDrawable.OVAL);
        background.setColor(color);
        dot.setBackground(background);

        name.setText(stat.category.labelRes);
        count.setText(context.getString(R.string.type_file_count, stat.count));
        size.setText(FormatUtil.size(context, stat.size));
        percent.setText(FormatUtil.percent(Math.round(stat.fraction * 1000f), 1000L));
        bar.setProgress(Math.max(1, Math.round(stat.fraction * 1000f)));
        if (bar.getProgressDrawable() != null) {
            bar.getProgressDrawable().setTint(color);
        }
        return view;
    }
}
