package app.arifnurrohim.diskusage;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class StatsChartView extends View {

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF barRect = new RectF();
    private final List<Prefs.ScanRecord> records = new ArrayList<>();
    private final float density;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM", Locale.getDefault());
    private final String emptyText;

    public StatsChartView(Context context) {
        this(context, null);
    }

    public StatsChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        emptyText = context.getString(R.string.stats_no_history);
        barPaint.setColor(Colors.accent(context));
        gridPaint.setColor(Colors.withAlpha(Colors.divider(context), 120));
        gridPaint.setStrokeWidth(density);
        valuePaint.setColor(Colors.text(context));
        valuePaint.setTextSize(10f * density);
        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setFakeBoldText(true);
        labelPaint.setColor(Colors.textDim(context));
        labelPaint.setTextSize(9f * density);
        labelPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setRecords(List<Prefs.ScanRecord> newRecords) {
        records.clear();
        if (newRecords != null) {
            records.addAll(newRecords);
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        float left = 6f * density;
        float right = width - 6f * density;
        float top = 20f * density;
        float bottom = height - 22f * density;
        if (bottom <= top) {
            return;
        }
        if (records.isEmpty()) {
            Paint emptyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            emptyPaint.setColor(Colors.textDim(getContext()));
            emptyPaint.setTextSize(12f * density);
            emptyPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(emptyText, width / 2f, height / 2f, emptyPaint);
            return;
        }

        for (int i = 1; i <= 2; i++) {
            float y = top + (bottom - top) * i / 3f;
            canvas.drawLine(left, y, right, y, gridPaint);
        }

        long max = 1L;
        for (Prefs.ScanRecord record : records) {
            max = Math.max(max, record.files);
        }

        int count = records.size();
        float slot = (right - left) / count;
        float barWidth = Math.min(slot * 0.55f, 26f * density);
        for (int i = 0; i < count; i++) {
            Prefs.ScanRecord record = records.get(i);
            float centerX = left + slot * i + slot / 2f;
            float barHeight = (bottom - top) * (record.files / (float) max);
            if (barHeight < 2f * density) {
                barHeight = 2f * density;
            }
            barRect.set(centerX - barWidth / 2f, bottom - barHeight,
                    centerX + barWidth / 2f, bottom);
            canvas.drawRoundRect(barRect, 4f * density, 4f * density, barPaint);
            canvas.drawText(shortCount(record.files), centerX, bottom - barHeight - 4f * density,
                    valuePaint);
            canvas.drawText(dateFormat.format(new Date(record.time)), centerX,
                    bottom + 13f * density, labelPaint);
        }
    }

    private static String shortCount(long value) {
        if (value >= 1000000000L) {
            return String.format(Locale.getDefault(), "%.1fB", value / 1000000000.0);
        }
        if (value >= 1000000L) {
            return String.format(Locale.getDefault(), "%.1fM", value / 1000000.0);
        }
        if (value >= 1000L) {
            return String.format(Locale.getDefault(), "%.0fk", value / 1000.0);
        }
        return String.valueOf(value);
    }
}
