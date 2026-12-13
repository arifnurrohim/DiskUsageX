package app.arifnurrohim.diskusage;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.TypedValue;

public final class Colors {

    private Colors() {
    }

    private static int attr(Context context, int attr) {
        TypedValue value = new TypedValue();
        if (context.getTheme().resolveAttribute(attr, value, true)) {
            if (value.resourceId != 0) {
                return context.getResources().getColor(value.resourceId, context.getTheme());
            }
            return value.data;
        }
        return 0xFF000000;
    }

    public static int bg(Context context) {
        return attr(context, R.attr.duColorBg);
    }

    public static int surface(Context context) {
        return attr(context, R.attr.duColorSurface);
    }

    public static int surface2(Context context) {
        return attr(context, R.attr.duColorSurface2);
    }

    public static int text(Context context) {
        return attr(context, R.attr.duColorText);
    }

    public static int textDim(Context context) {
        return attr(context, R.attr.duColorTextDim);
    }

    public static int divider(Context context) {
        return attr(context, R.attr.duColorDivider);
    }

    public static int accent(Context context) {
        return attr(context, R.attr.duColorAccent);
    }

    public static int onAccent(Context context) {
        return attr(context, R.attr.duColorOnAccent);
    }

    public static int danger(Context context) {
        return context.getResources().getColor(R.color.danger, context.getTheme());
    }

    public static int category(Context context, Category category) {
        return context.getResources().getColor(category.colorRes, context.getTheme());
    }

    public static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    public static int mix(int from, int to, float ratio) {
        float r = 1f - ratio;
        int a = (int) (((from >>> 24) & 0xFF) * r + ((to >>> 24) & 0xFF) * ratio);
        int red = (int) (((from >> 16) & 0xFF) * r + ((to >> 16) & 0xFF) * ratio);
        int green = (int) (((from >> 8) & 0xFF) * r + ((to >> 8) & 0xFF) * ratio);
        int blue = (int) ((from & 0xFF) * r + (to & 0xFF) * ratio);
        return (a << 24) | (red << 16) | (green << 8) | blue;
    }

    public static int darker(int color, float factor) {
        return mix(color, 0xFF000000, factor);
    }

    public static int lighter(int color, float factor) {
        return mix(color, 0xFFFFFFFF, factor);
    }

    public static int[] typedArrayColors(TypedArray array) {
        if (array == null) {
            return new int[0];
        }
        int[] colors = new int[array.length()];
        for (int i = 0; i < colors.length; i++) {
            colors[i] = array.getColor(i, 0);
        }
        array.recycle();
        return colors;
    }
}
