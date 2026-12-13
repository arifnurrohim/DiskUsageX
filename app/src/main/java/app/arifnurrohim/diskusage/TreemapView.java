package app.arifnurrohim.diskusage;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class TreemapView extends View {

    public interface Listener {
        void onDirectory(Node node);

        void onFile(Node node);
    }

    private static final int MAX_DEPTH = 4;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint smallPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private final List<Cell> cells = new ArrayList<>();

    private Node root;
    private Node current;
    private Listener listener;

    private float density;
    private float downX;
    private float downY;
    private long downTime;

    public TreemapView(Context context) {
        this(context, null);
    }

    public TreemapView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = context.getResources().getDisplayMetrics().density;
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(Math.max(1f, density));
        textPaint.setFakeBoldText(true);
        setWillNotDraw(false);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setRoot(Node root) {
        this.root = root;
        this.current = root;
        invalidate();
    }

    public Node getRoot() {
        return root;
    }

    public Node getCurrent() {
        return current;
    }

    public void setCurrent(Node node) {
        this.current = node;
        invalidate();
    }

    public Node parentOfCurrent() {
        return current == null ? null : current.parent;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        cells.clear();
        if (current == null || !current.hasChildren()) {
            drawEmpty(canvas);
            return;
        }
        List<Node> children = visibleChildren(current);
        if (children.isEmpty()) {
            drawEmpty(canvas);
            return;
        }
        float pad = 6f * density;
        rect.set(pad, pad, getWidth() - pad, getHeight() - pad);
        if (rect.width() <= 0 || rect.height() <= 0) {
            return;
        }
        layoutGroup(canvas, children, rect, 0);
    }

    private void drawEmpty(Canvas canvas) {
        textPaint.setColor(Colors.textDim(getContext()));
        textPaint.setTextSize(14f * density);
        textPaint.setTextAlign(Paint.Align.CENTER);
        String text = getContext().getString(
                root == null ? R.string.map_empty : R.string.map_no_children);
        canvas.drawText(text, getWidth() / 2f, getHeight() / 2f, textPaint);
    }

    private static List<Node> visibleChildren(Node node) {
        List<Node> list = new ArrayList<>();
        if (node != null && node.children != null) {
            for (Node child : node.children) {
                if (child.size > 0) {
                    list.add(child);
                }
            }
        }
        Collections.sort(list, new Comparator<Node>() {
            @Override
            public int compare(Node a, Node b) {
                return Long.compare(b.size, a.size);
            }
        });
        return list;
    }

    private static long sum(List<Node> items, int start, int end) {
        long total = 0L;
        for (int i = start; i < end; i++) {
            total += items.get(i).size;
        }
        return total;
    }

    private void layoutGroup(Canvas canvas, List<Node> items, RectF area, int depth) {
        if (items.isEmpty() || area.width() <= 1f || area.height() <= 1f) {
            return;
        }
        if (items.size() == 1) {
            drawCell(canvas, items.get(0), area, depth);
            return;
        }
        long total = sum(items, 0, items.size());
        if (total <= 0) {
            return;
        }
        long half = total / 2;
        long running = 0;
        int split = 1;
        for (int i = 0; i < items.size() - 1; i++) {
            running += items.get(i).size;
            split = i + 1;
            if (running >= half) {
                break;
            }
        }
        long firstSize = sum(items, 0, split);
        float ratio = firstSize / (float) total;
        boolean vertical = area.width() >= area.height();
        RectF first;
        RectF second;
        if (vertical) {
            float splitX = area.left + area.width() * ratio;
            first = new RectF(area.left, area.top, splitX, area.bottom);
            second = new RectF(splitX, area.top, area.right, area.bottom);
        } else {
            float splitY = area.top + area.height() * ratio;
            first = new RectF(area.left, area.top, area.right, splitY);
            second = new RectF(area.left, splitY, area.right, area.bottom);
        }
        layoutGroup(canvas, new ArrayList<>(items.subList(0, split)), first, depth);
        layoutGroup(canvas, new ArrayList<>(items.subList(split, items.size())), second, depth);
    }

    private void drawCell(Canvas canvas, Node node, RectF area, int depth) {
        if (area.width() < 1f || area.height() < 1f) {
            return;
        }
        int base = Colors.category(getContext(), node.category);
        int fill;
        if (node.directory) {
            fill = Colors.darker(base, 0.55f);
        } else {
            fill = base;
        }
        fillPaint.setColor(fill);
        fillPaint.setStyle(Paint.Style.FILL);
        canvas.drawRect(area, fillPaint);
        strokePaint.setColor(Colors.withAlpha(Colors.lighter(base, 0.25f), node.directory ? 230 : 120));
        canvas.drawRect(area, strokePaint);

        float minLabelWidth = 54f * density;
        float minLabelHeight = 18f * density;
        if (area.width() >= minLabelWidth && area.height() >= minLabelHeight) {
            drawLabel(canvas, node, area);
        }
        cells.add(new Cell(node, new RectF(area), depth));

        if (node.directory && depth < MAX_DEPTH && node.hasChildren()) {
            List<Node> children = visibleChildren(node);
            if (!children.isEmpty()) {
                float pad = Math.max(1.5f * density, Math.min(area.width(), area.height()) * 0.02f);
                RectF inner = new RectF(area.left + pad, area.top + pad, area.right - pad, area.bottom - pad);
                if (inner.width() > 6f * density && inner.height() > 6f * density) {
                    layoutGroup(canvas, children, inner, depth + 1);
                }
            }
        }
    }

    private void drawLabel(Canvas canvas, Node node, RectF area) {
        int base = Colors.category(getContext(), node.category);
        int luminance = (int) (0.299 * Color.red(base) + 0.587 * Color.green(base) + 0.114 * Color.blue(base));
        int color = luminance > 170 ? 0xFF0B0F14 : 0xFFFFFFFF;
        float pad = 3f * density;
        int save = canvas.save();
        canvas.clipRect(area);
        boolean big = area.width() > 110f * density && area.height() > 38f * density;
        textPaint.setColor(color);
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTextSize((big ? 11.5f : 9.5f) * density);
        float x = area.left + pad;
        float y = area.top + pad + textPaint.getTextSize();
        String name = TextUtils.ellipsize(node.displayName(), textPaint,
                Math.max(0f, area.width() - pad * 2f), TextUtils.TruncateAt.END).toString();
        canvas.drawText(name, x, y, textPaint);
        if (big) {
            smallPaint.setColor(Colors.withAlpha(color, 190));
            smallPaint.setTextSize(9f * density);
            smallPaint.setTextAlign(Paint.Align.LEFT);
            canvas.drawText(FormatUtil.size(getContext(), node.size),
                    x, y + 11f * density, smallPaint);
        }
        canvas.restoreToCount(save);
    }

    private static final class Cell {
        final Node node;
        final RectF rect;
        final int depth;

        Cell(Node node, RectF rect, int depth) {
            this.node = node;
            this.rect = rect;
            this.depth = depth;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX();
                downY = event.getY();
                downTime = System.currentTimeMillis();
                return true;
            case MotionEvent.ACTION_UP:
                float dx = event.getX() - downX;
                float dy = event.getY() - downY;
                if (dx * dx + dy * dy < (18f * density) * (18f * density)
                        && System.currentTimeMillis() - downTime < 700) {
                    performClick();
                    handleTap(event.getX(), event.getY());
                }
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    private void handleTap(float x, float y) {
        Cell hit = null;
        for (Cell cell : cells) {
            if (cell.rect.contains(x, y)) {
                if (hit == null || cell.rect.width() * cell.rect.height() < hit.rect.width() * hit.rect.height()) {
                    hit = cell;
                }
            }
        }
        if (hit == null || listener == null) {
            return;
        }
        if (hit.node.directory) {
            if (hit.node.hasChildren()) {
                listener.onDirectory(hit.node);
            }
        } else {
            listener.onFile(hit.node);
        }
    }
}
