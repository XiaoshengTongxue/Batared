            package com.codex.xhsweb;

            import android.content.Context;
            import android.content.SharedPreferences;
            
            /* JADX INFO: loaded from: classes.dex */
/* 14 */    public final class AppSettings {
                public static final String KEY_FLOATING_BALL_DRAGGABLE = "floating_ball_draggable_v1";
                public static final String KEY_FLOATING_BALL_ENABLED = "floating_ball_enabled_v1";
                public static final String KEY_HIDE_BOTTOM_BAR_ON_SCROLL = "hide_bottom_bar_on_scroll_v1";
            public static final String KEY_BOTTOM_BAR_CONFIG = "bottom_bar_config_v1";
            public static final String KEY_UPDATE_PROMPT_DISABLED = "update_prompt_disabled_v1";
            /* 2.0.6：记录「跳过此版本」跳过的那一版，只对这一个版本静音 */
            public static final String KEY_SKIPPED_UPDATE_VERSION = "update_skipped_version_v1";
            /* 2.0.7：老全局布尔的一次性迁移标记 */
            public static final String KEY_UPDATE_PROMPT_MIGRATED = "update_prompt_migrated_v2";
            public static final String KEY_TOP_LOGO_MODE = "top_logo_mode_v1";
            /* 顶部品牌位：0 Batared 字标（默认）/ 1 官方 logo 跟随主题色 / 2 官方 logo 原色 */
            public static final int LOGO_MODE_WORDMARK = 0;
            public static final int LOGO_MODE_OFFICIAL_TINT = 1;
            public static final int LOGO_MODE_OFFICIAL_ORIGINAL = 2;
            public static final String TAB_LIVE = "LIVE";
            public static final String TAB_PUBLISH = "PUBLISH";
            public static final String TAB_MESSAGES = "MESSAGES";
            public static final String DEFAULT_BOTTOM_BAR_CONFIG = "LIVE:1,PUBLISH:1,MESSAGES:1";
            private static final String[] BOTTOM_BAR_TAB_KEYS = {TAB_LIVE, TAB_PUBLISH, TAB_MESSAGES};
                public static final String KEY_IMMERSIVE_BROWSING = "immersive_browsing_enabled_v1";
                public static final String KEY_SETTINGS_BALL_DRAGGABLE = "settings_ball_draggable_v1";
                public static final String KEY_SETTINGS_BALL_ENABLED = "settings_ball_enabled_v1";
                /* 2.0.9：点悬浮球 / 下载成功失败时的触感反馈，默认开 */
                public static final String KEY_HAPTIC_FEEDBACK = "haptic_feedback_v1";
                public static final String PREFS_NAME = "batared_prefs";

/* 15 */        private AppSettings() {
                }

/* 19 */        public static boolean isFloatingBallEnabled(Context context) {
/* 20 */            return preferences(context).getBoolean(KEY_FLOATING_BALL_ENABLED, false);
                }

/* 23 */        public static void setFloatingBallEnabled(Context context, boolean z) {
/* 26 */            preferences(context).edit().putBoolean(KEY_FLOATING_BALL_ENABLED, z).apply();
                }

/* 29 */        public static boolean isFloatingBallDraggable(Context context) {
/* 30 */            return preferences(context).getBoolean(KEY_FLOATING_BALL_DRAGGABLE, true);
                }

/* 33 */        public static void setFloatingBallDraggable(Context context, boolean z) {
/* 36 */            preferences(context).edit().putBoolean(KEY_FLOATING_BALL_DRAGGABLE, z).apply();
                }

/* 2.0.9 */     public static boolean isHapticFeedbackEnabled(Context context) {
                    return preferences(context).getBoolean(KEY_HAPTIC_FEEDBACK, true);
                }

/* 2.0.9 */     public static void setHapticFeedbackEnabled(Context context, boolean z) {
                    preferences(context).edit().putBoolean(KEY_HAPTIC_FEEDBACK, z).apply();
                }

/* 39 */        public static boolean isSettingsBallEnabled(Context context) {
/* 40 */            return preferences(context).getBoolean(KEY_SETTINGS_BALL_ENABLED, true);
                }

/* 43 */        public static void setSettingsBallEnabled(Context context, boolean z) {
/* 46 */            preferences(context).edit().putBoolean(KEY_SETTINGS_BALL_ENABLED, z).apply();
                }

/* 49 */        public static boolean isSettingsBallDraggable(Context context) {
/* 50 */            return preferences(context).getBoolean(KEY_SETTINGS_BALL_DRAGGABLE, true);
                }

/* 53 */        public static void setSettingsBallDraggable(Context context, boolean z) {
/* 56 */            preferences(context).edit().putBoolean(KEY_SETTINGS_BALL_DRAGGABLE, z).apply();
                }

/* 59 */        public static boolean isImmersiveBrowsingEnabled(Context context) {
/* 60 */            return preferences(context).getBoolean(KEY_IMMERSIVE_BROWSING, false);
                }

/* 64 */        public static void setImmersiveBrowsingEnabled(Context context, boolean z) {
/* 67 */            preferences(context).edit().putBoolean(KEY_IMMERSIVE_BROWSING, z).apply();
                }

                public static boolean isHideBottomBarOnScroll(Context context) {
                    return preferences(context).getBoolean(KEY_HIDE_BOTTOM_BAR_ON_SCROLL, true);
                }

                public static void setHideBottomBarOnScroll(Context context, boolean enabled) {
                    preferences(context).edit()
                            .putBoolean(KEY_HIDE_BOTTOM_BAR_ON_SCROLL, enabled)
                            .apply();
                }

                public static boolean isUpdatePromptDisabled(Context context) {
                    return preferences(context).getBoolean(KEY_UPDATE_PROMPT_DISABLED, false);
                }

                public static void setUpdatePromptDisabled(Context context, boolean disabled) {
                    preferences(context).edit()
                            .putBoolean(KEY_UPDATE_PROMPT_DISABLED, disabled)
                            .apply();
                }

                /* 2.0.6：弹窗里的「跳过此版本」只记住被跳过的那一版；
                   下次发布更高的版本时照常提示，不会一关到底。 */
                public static String getSkippedUpdateVersion(Context context) {
                    String version = preferences(context).getString(KEY_SKIPPED_UPDATE_VERSION, "");
                    return version == null ? "" : version;
                }

                public static void setSkippedUpdateVersion(Context context, String version) {
                    preferences(context).edit()
                            .putString(KEY_SKIPPED_UPDATE_VERSION, version == null ? "" : version)
                            .apply();
                }

                public static void clearSkippedUpdateVersion(Context context) {
                    preferences(context).edit()
                            .remove(KEY_SKIPPED_UPDATE_VERSION)
                            .apply();
                }

                /* 2.0.7：老版本（≤2.0.6）的「不再提示」写的是全局布尔，
                   升上来以后布尔还在，等于继续一关到底。这里一次性把它清掉并改记
                   「跳过当前这一版」——真正想永久关闭的人，长按版本行还能再关。 */
                public static boolean migrateLegacyUpdatePrompt(Context context) {
                    SharedPreferences prefs = preferences(context);
                    if (prefs.getBoolean(KEY_UPDATE_PROMPT_MIGRATED, false)) {
                        return false;
                    }
                    boolean changed = false;
                    if (prefs.getBoolean(KEY_UPDATE_PROMPT_DISABLED, false)) {
                        prefs.edit().putBoolean(KEY_UPDATE_PROMPT_DISABLED, false).apply();
                        changed = true;
                    }
                    prefs.edit().putBoolean(KEY_UPDATE_PROMPT_MIGRATED, true).apply();
                    return changed;
                }

                /* 1.6.17 顶部 logo 模式：字标 / 官方 logo（主题色）/ 官方 logo（原色） */
                public static int getTopLogoMode(Context context) {
                    int mode = preferences(context).getInt(KEY_TOP_LOGO_MODE, LOGO_MODE_WORDMARK);
                    return (mode < 0 || mode > 2) ? LOGO_MODE_WORDMARK : mode;
                }

                public static void setTopLogoMode(Context context, int mode) {
                    preferences(context).edit()
                            .putInt(KEY_TOP_LOGO_MODE, mode)
                            .apply();
                }

                public static String topLogoModeName(int mode) {
                    if (mode == LOGO_MODE_OFFICIAL_TINT) {
                        return "官方 logo · 跟随主题色";
                    }
                    if (mode == LOGO_MODE_OFFICIAL_ORIGINAL) {
                        return "官方 logo · 原色";
                    }
                    return "Batared 字标";
                }

                /* 底栏配置：逗号分隔的 "KEY:0|1"，顺序即显示顺序；首页与主页固定不参与 */
                public static String getBottomBarConfig(Context context) {
                    return normalizeBottomBarConfig(preferences(context)
                            .getString(KEY_BOTTOM_BAR_CONFIG, DEFAULT_BOTTOM_BAR_CONFIG));
                }

                public static void setBottomBarConfig(Context context, String config) {
                    preferences(context).edit()
                            .putString(KEY_BOTTOM_BAR_CONFIG, normalizeBottomBarConfig(config))
                            .apply();
                }

                /* 返回按显示顺序排列、已启用的底栏标签，例如 "LIVE,MESSAGES" */
                public static String getVisibleBottomBarTabs(Context context) {
                    StringBuilder builder = new StringBuilder();
                    for (String token : getBottomBarConfig(context).split(",")) {
                        String[] parts = token.split(":");
                        if (parts.length == 2 && "1".equals(parts[1])) {
                            if (builder.length() > 0) {
                                builder.append(',');
                            }
                            builder.append(parts[0]);
                        }
                    }
                    return builder.toString();
                }

                public static boolean isBottomBarTabEnabled(Context context, String key) {
                    return getVisibleBottomBarTabs(context).contains(key);
                }

                public static String normalizeBottomBarConfig(String config) {
                    java.util.ArrayList<String> order = new java.util.ArrayList<>();
                    java.util.HashMap<String, Boolean> flags = new java.util.HashMap<>();
                    if (config != null) {
                        for (String token : config.split(",")) {
                            String[] parts = token.split(":");
                            if (parts.length != 2) {
                                continue;
                            }
                            String key = parts[0].trim();
                            if (!isBottomBarTabKey(key) || flags.containsKey(key)) {
                                continue;
                            }
                            order.add(key);
                            flags.put(key, Boolean.valueOf("1".equals(parts[1].trim())));
                        }
                    }
                    for (String key : BOTTOM_BAR_TAB_KEYS) {
                        if (!flags.containsKey(key)) {
                            order.add(key);
                            flags.put(key, Boolean.TRUE);
                        }
                    }
                    StringBuilder builder = new StringBuilder();
                    for (String key : order) {
                        if (builder.length() > 0) {
                            builder.append(',');
                        }
                        builder.append(key).append(':').append(flags.get(key).booleanValue() ? '1' : '0');
                    }
                    return builder.toString();
                }

                private static boolean isBottomBarTabKey(String key) {
                    for (String candidate : BOTTOM_BAR_TAB_KEYS) {
                        if (candidate.equals(key)) {
                            return true;
                        }
                    }
                    return false;
                }

/* 70 */        private static SharedPreferences preferences(Context context) {
/* 71 */            return context.getSharedPreferences(PREFS_NAME, 0);
                }
            }
