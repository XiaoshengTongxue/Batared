package com.codex.xhsweb;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;

/**
 * 2.2.8 莫奈取色（Material You 风格）：
 * 从系统壁纸提取主色，作为全 App 的主题色来源。
 * minSdk 24，WallpaperColors 是 API 27 才有的，低版本降级到默认主题色。
 */
public final class MonetColor {
    private MonetColor() {
    }

    /** 是否开启「莫奈取色」（跟随壁纸） */
    public static boolean isEnabled(Context context) {
        if (context == null) {
            return false;
        }
        return context.getSharedPreferences(AppSettings.PREFS_NAME, 0)
                .getBoolean(AppSettings.KEY_MONET_ENABLED, false);
    }

    public static void setEnabled(Context context, boolean enabled) {
        if (context == null) {
            return;
        }
        context.getSharedPreferences(AppSettings.PREFS_NAME, 0)
                .edit().putBoolean(AppSettings.KEY_MONET_ENABLED, enabled).apply();
    }

    /**
     * 解析当前应作为主题色的颜色。
     * 开启莫奈取色 → 实时从壁纸取主色并归一化；
     * 关闭或取色失败 → 回退到用户手动保存的主题色。
     */
    public static int resolve(Context context) {
        int manual = ThemeColor.getManualPrimary(context);
        if (!isEnabled(context)) {
            return manual;
        }
        int fromWallpaper = extractWallpaperAccent(context);
        return fromWallpaper != 0 ? fromWallpaper : manual;
    }

    /** 从系统壁纸提取主色；失败返回 0。 */
    private static int extractWallpaperAccent(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) {
            return 0;
        }
        try {
            WallpaperManager wm = WallpaperManager.getInstance(context);
            if (wm == null) {
                return 0;
            }
            WallpaperColors colors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
            if (colors == null) {
                colors = wm.getWallpaperColors(WallpaperManager.FLAG_LOCK);
            }
            if (colors == null) {
                return 0;
            }
            android.graphics.Color primary = colors.getPrimaryColor();
            if (primary == null) {
                return 0;
            }
            return normalize(primary.toArgb());
        } catch (Throwable t) {
            return 0;
        }
    }

    /**
     * 轻度归一化：壁纸主色可能过浅（接近白）或过灰，直接当主题色会看不清。
     * 保证饱和度不低于 0.32，亮度收敛到 0.40~0.82，深色/浅色主题都能用。
     */
    static int normalize(int color) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        if (hsv[1] < 0.32f) {
            hsv[1] = 0.32f;
        }
        if (hsv[2] < 0.40f) {
            hsv[2] = 0.40f;
        } else if (hsv[2] > 0.82f) {
            hsv[2] = 0.82f;
        }
        return Color.HSVToColor(hsv);
    }

    /** 给设置页显示用的当前色名 */
    public static String colorName(Context context) {
        return isEnabled(context) ? "莫奈取色（跟随壁纸）" : ThemeColor.presetName(ThemeColor.getManualPrimary(context));
    }
}
