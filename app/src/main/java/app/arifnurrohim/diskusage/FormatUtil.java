package app.arifnurrohim.diskusage;

import android.content.Context;
import android.text.format.Formatter;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class FormatUtil {

    private FormatUtil() {
    }

    public static String size(Context context, long bytes) {
        return Formatter.formatShortFileSize(context, Math.max(0L, bytes));
    }

    public static String sizeLong(Context context, long bytes) {
        return Formatter.formatFileSize(context, Math.max(0L, bytes));
    }

    public static String percent(long part, long total) {
        if (total <= 0) {
            return "0%";
        }
        return Math.round((part * 100.0) / total) + "%";
    }

    public static String count(int value) {
        return String.format(Locale.getDefault(), "%,d", value);
    }

    public static String date(long millis) {
        if (millis <= 0) {
            return "—";
        }
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date(millis));
    }
}
