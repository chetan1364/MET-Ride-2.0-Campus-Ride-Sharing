package com.metbkc.metride.util;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;

public class GradientDrawableFactory {

    private GradientDrawableFactory() {}

    /**
     * Primary brand gradient: Violet (#8B5CF6) to Magenta (#CC4EE8)
     */
    public static GradientDrawable createPrimaryGradient(float cornerRadiusDp, float density) {
        int[] colors = new int[]{Color.parseColor("#8B5CF6"), Color.parseColor("#CC4EE8")};
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, colors);
        gd.setCornerRadius(cornerRadiusDp * density);
        return gd;
    }

    /**
     * Cool gradient: Sky Blue (#0EA5E9) to Violet (#8B5CF6)
     */
    public static GradientDrawable createCoolGradient(float cornerRadiusDp, float density) {
        int[] colors = new int[]{Color.parseColor("#0EA5E9"), Color.parseColor("#8B5CF6")};
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, colors);
        gd.setCornerRadius(cornerRadiusDp * density);
        return gd;
    }

    /**
     * Danger / SOS gradient: Red (#E8424A) to Dark Red (#CC1A22)
     */
    public static GradientDrawable createDangerGradient(float cornerRadiusDp, float density) {
        int[] colors = new int[]{Color.parseColor("#E8424A"), Color.parseColor("#CC1A22")};
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, colors);
        gd.setCornerRadius(cornerRadiusDp * density);
        return gd;
    }

    /**
     * Glass card background: Translucent dark background with subtle border
     */
    public static GradientDrawable createGlassCard(float cornerRadiusDp, float density) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor("#1C1F31"));
        gd.setCornerRadius(cornerRadiusDp * density);
        gd.setStroke((int) (1 * density), Color.parseColor("#1FFFFFFF"));
        return gd;
    }

    /**
     * Status badge pill with custom color and alpha background
     */
    public static GradientDrawable createBadge(int strokeColor, int bgColor, float density) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        gd.setCornerRadius(100f * density); // Pill
        gd.setStroke((int) (1 * density), strokeColor);
        return gd;
    }
}
