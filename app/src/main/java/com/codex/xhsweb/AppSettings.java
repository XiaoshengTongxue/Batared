            package com.codex.xhsweb;

            import android.content.Context;
            import android.content.SharedPreferences;
            
            /* JADX INFO: loaded from: classes.dex */
/* 14 */    public final class AppSettings {
                public static final String KEY_FLOATING_BALL_DRAGGABLE = "floating_ball_draggable_v1";
                public static final String KEY_FLOATING_BALL_ENABLED = "floating_ball_enabled_v1";
                public static final String KEY_HIDE_BOTTOM_BAR_ON_SCROLL = "hide_bottom_bar_on_scroll_v1";
                private static final String KEY_THREE_COLUMN_HOME = "three_column_home_v1";
                private static final String KEY_VIDEO_SOURCE = "video_source_v1";
                private static final String KEY_VIDEO_QUALITY = "video_quality_v1";

                static int videoSource(Context context) {
                    return VideoSource.validSource(preferences(context).getInt(KEY_VIDEO_SOURCE, 0));
                }

                static void videoSource(Context context, int index) {
                    preferences(context).edit().putInt(KEY_VIDEO_SOURCE, VideoSource.validSource(index)).apply();
                }

                static int videoQuality(Context context) {
                    return VideoSource.validQuality(preferences(context).getInt(KEY_VIDEO_QUALITY, 0));
                }

                static void videoQuality(Context context, int index) {
                    preferences(context).edit().putInt(KEY_VIDEO_QUALITY, VideoSource.validQuality(index)).apply();
                }
            public static final String KEY_BOTTOM_BAR_CONFIG = "bottom_bar_config_v1";
            /* 2.2.0：底栏高度（dp），可在「阅读增强 → 底栏设置」里调 */
            public static final String KEY_BOTTOM_BAR_HEIGHT = "bottom_bar_height_v1";
            /* 3.0.40：底栏选中样式；默认保留 3.0.39 的细下划线，另可选 2.4.1 胶囊与悬浮毛玻璃 */
            public static final String KEY_BOTTOM_BAR_STYLE = "bottom_bar_style_v1";
            public static final int BOTTOM_BAR_STYLE_CLASSIC = 0;
            /* 3.0.46：2.4.1 胶囊样式已移除，保留常量只为把旧的存档值归位到经典下划线 */
            public static final int BOTTOM_BAR_STYLE_CAPSULE = 1;
            public static final int BOTTOM_BAR_STYLE_FLOATING = 2;
            public static final String[] BOTTOM_BAR_STYLES = {"经典下划线", "悬浮毛玻璃"};
            public static final int[] BOTTOM_BAR_STYLE_VALUES = {BOTTOM_BAR_STYLE_CLASSIC, BOTTOM_BAR_STYLE_FLOATING};
            /* 3.0.41：悬浮毛玻璃底栏的高斯模糊强度（dp，0 为不模糊）与背景透明度（%，100 为完全透明） */
            public static final String KEY_BOTTOM_BAR_BLUR = "bottom_bar_blur_v1";
            public static final String KEY_BOTTOM_BAR_TRANSPARENCY = "bottom_bar_transparency_v1";
            public static final int DEFAULT_BOTTOM_BAR_BLUR = 16;
            public static final int MIN_BOTTOM_BAR_BLUR = 0;
            public static final int MAX_BOTTOM_BAR_BLUR = 30;
            public static final int DEFAULT_BOTTOM_BAR_TRANSPARENCY = 85;
            /* 3.0.43：悬浮底栏选中项（玻璃胶囊）自己的高斯模糊与背景透明度 */
            public static final String KEY_BOTTOM_BAR_SELECTED_BLUR = "bottom_bar_selected_blur_v1";
            public static final String KEY_BOTTOM_BAR_SELECTED_TRANSPARENCY = "bottom_bar_selected_transparency_v1";
            public static final int DEFAULT_BOTTOM_BAR_SELECTED_BLUR = 14;
            public static final int DEFAULT_BOTTOM_BAR_SELECTED_TRANSPARENCY = 70;
            public static final int DEFAULT_BOTTOM_BAR_HEIGHT = 62;
            public static final int MIN_BOTTOM_BAR_HEIGHT = 48;
            public static final int MAX_BOTTOM_BAR_HEIGHT = 88;
            /* 3.0.42：悬浮毛玻璃顶栏（默认关闭，保持经典顶栏）及其模糊强度 / 背景透明度 */
            public static final String KEY_TOP_BAR_FLOATING = "top_bar_floating_v1";
            public static final String KEY_TOP_BAR_BLUR = "top_bar_blur_v1";
            public static final String KEY_TOP_BAR_TRANSPARENCY = "top_bar_transparency_v1";
            public static final int DEFAULT_TOP_BAR_BLUR = 16;
            public static final int DEFAULT_TOP_BAR_TRANSPARENCY = 85;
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
            public static final String TAB_DISCOVER = "DISCOVER";
            public static final String TAB_LIVE = "LIVE";
            public static final String TAB_PUBLISH = "PUBLISH";
            public static final String TAB_MESSAGES = "MESSAGES";
            /* 2.2.0：首次安装默认只显示首页 / 消息 / 主页；老用户已存的配置不动。
               v18：发现也可以关闭并参与排序，缺省的旧配置在 normalize 时补为开启。 */
            public static final String DEFAULT_BOTTOM_BAR_CONFIG = "DISCOVER:1,LIVE:0,PUBLISH:0,MESSAGES:1";
            private static final String[] BOTTOM_BAR_TAB_KEYS = {TAB_DISCOVER, TAB_LIVE, TAB_PUBLISH, TAB_MESSAGES};
                public static final String KEY_IMMERSIVE_BROWSING = "immersive_browsing_enabled_v1";
                public static final String KEY_SETTINGS_BALL_DRAGGABLE = "settings_ball_draggable_v1";
                public static final String KEY_SETTINGS_BALL_ENABLED = "settings_ball_enabled_v1";
                /* 2.0.9：点悬浮球 / 下载成功失败时的触感反馈，默认开 */
                public static final String KEY_HAPTIC_FEEDBACK = "haptic_feedback_v1";
                /* 2.0.17：消息页通知悬浮球独立开关，不再跟随其它悬浮球 */
                public static final String KEY_NOTIFICATION_BALL_ENABLED = "notification_ball_enabled_v1";
                /* 2.0.17：原生主题——不注入自绘壳 UI、不做主题色修饰，直接用官方网页外观 */
                public static final String KEY_NATIVE_THEME = "native_theme_v1";
                /* 2.1.7：长按设置球打开什么。默认笔记工具，也可改成多账号 */
                public static final String KEY_BALL_LONG_PRESS = "settings_ball_long_press_v1";
                public static final int BALL_LONG_ACCOUNTS = 0;
                public static final int BALL_LONG_TOOLKIT = 1;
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

                /* 2.0.17：通知悬浮球独立开关，默认通过工具箱访问；与下载球 / 设置球互不影响 */
                public static boolean isNotificationBallEnabled(Context context) {
                    return preferences(context).getBoolean(KEY_NOTIFICATION_BALL_ENABLED, false);
                }

                public static void setNotificationBallEnabled(Context context, boolean z) {
                    preferences(context).edit().putBoolean(KEY_NOTIFICATION_BALL_ENABLED, z).apply();
                }

                /* 2.0.17：原生主题，默认关闭（关闭=保留现有的自绘壳 UI 与主题色） */
                public static boolean isNativeThemeEnabled(Context context) {
                    return preferences(context).getBoolean(KEY_NATIVE_THEME, false);
                }

                public static void setNativeThemeEnabled(Context context, boolean z) {
                    preferences(context).edit().putBoolean(KEY_NATIVE_THEME, z).apply();
                }

                /* 系统当前是不是深色 */
                public static boolean isSystemNight(Context context) {
                    if (context == null) {
                        return false;
                    }
                    return (context.getResources().getConfiguration().uiMode
                            & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                            == android.content.res.Configuration.UI_MODE_NIGHT_YES;
                }

                // Existing installations keep the system setting until the user picks a mode.
                static final String[] DISPLAY_MODES = {"跟随系统","浅色","深色"};
                static int displayMode(Context c) {
                    int m=preferences(c).getInt("native_display_mode_v2",0);
                    return m>=0 && m<DISPLAY_MODES.length?m:0;
                }
                static void displayMode(Context c,int mode) {
                    if(mode>=0 && mode<DISPLAY_MODES.length) preferences(c).edit().putInt("native_display_mode_v2",mode).apply();
                }
                public static boolean isNightMode(Context context) {
                    int m=context==null?0:displayMode(context);
                    return m==0 ? isSystemNight(context) : m==2;
                }

                public static int getBallLongPressAction(Context context) {
                    int action = preferences(context).getInt(KEY_BALL_LONG_PRESS, BALL_LONG_TOOLKIT);
                    return (action != BALL_LONG_ACCOUNTS && action != BALL_LONG_TOOLKIT)
                            ? BALL_LONG_TOOLKIT : action;
                }

                public static void setBallLongPressAction(Context context, int action) {
                    preferences(context).edit().putInt(KEY_BALL_LONG_PRESS,
                            (action == BALL_LONG_ACCOUNTS || action == BALL_LONG_TOOLKIT)
                                    ? action : BALL_LONG_TOOLKIT).apply();
                }

/* 39 */        public static boolean isSettingsBallEnabled(Context context) {
/* 40 */            return preferences(context).getBoolean(KEY_SETTINGS_BALL_ENABLED, false);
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

                static boolean focusMode(Context context){return preferences(context).getBoolean("focus_search_only",false);}
                static void setFocusMode(Context context,boolean enabled){preferences(context).edit().putBoolean("focus_search_only",enabled).apply();}
                static boolean focusCleanReading(Context context){return preferences(context).getBoolean("focus_clean_v306",true);}
                static boolean focusImmersive(Context context){return preferences(context).getBoolean("focus_immersive_v306",true);}
                static void setFocusCleanReading(Context context,boolean enabled){preferences(context).edit().putBoolean("focus_clean_v306",enabled).apply();}
                static void setFocusImmersive(Context context,boolean enabled){preferences(context).edit().putBoolean("focus_immersive_v306",enabled).apply();}
                static boolean fullscreenReading(Context context){return preferences(context).getBoolean("reading_system_fullscreen",false);}
                static void fullscreenReading(Context context,boolean enabled){preferences(context).edit().putBoolean("reading_system_fullscreen",enabled).apply();}

/* 59 */        public static boolean isImmersiveBrowsingEnabled(Context context) {
/* 60 */            return preferences(context).getBoolean(KEY_IMMERSIVE_BROWSING, false);
                }

/* 64 */        public static void setImmersiveBrowsingEnabled(Context context, boolean z) {
/* 67 */            preferences(context).edit().putBoolean(KEY_IMMERSIVE_BROWSING, z).apply();
                }

                static int feedType(Context context) {
                    return clamp(preferences(context).getInt("home_note_type",0),0,2);
                }
                static void feedType(Context context,int type) {
                    preferences(context).edit().putInt("home_note_type",clamp(type,0,2)).apply();
                }
                static int minimumLikes(Context context) {
                    return Math.max(0,preferences(context).getInt("minimum_note_likes",0));
                }
                static void minimumLikes(Context context,int count) {
                    preferences(context).edit().putInt("minimum_note_likes",Math.max(0,count)).apply();
                }
                static boolean notePhotoOrderMigrated(Context context){
                    return preferences(context).getBoolean("note_current_before_all_297",false);
                }
                static void markNotePhotoOrderMigrated(Context context){
                    if(!notePhotoOrderMigrated(context))
                        preferences(context).edit().putBoolean("note_current_before_all_297",true).apply();
                }
                static String tools(Context context,String name){
                    return preferences(context).getString("tools_"+name,"");
                }
                static void tools(Context context,String name,String order){
                    preferences(context).edit().putString("tools_"+name,order).apply();
                }
                static final String[] HOME_LAYOUTS={"单列","双列","三列"};
                static int homeColumns(Context context){
                    SharedPreferences p=preferences(context);
                    return clamp(p.getInt("home_column_count",p.getBoolean(KEY_THREE_COLUMN_HOME,false)?3:2),1,3);
                }
                static void homeColumns(Context context,int columns){
                    preferences(context).edit().putInt("home_column_count",clamp(columns,1,3)).apply();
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

                /* 2.2.0：底栏高度，限制在 48~88dp，异常值回落到默认 62dp */
                public static int getBottomBarHeight(Context context) {
                    return clamp(preferences(context).getInt(KEY_BOTTOM_BAR_HEIGHT,
                            DEFAULT_BOTTOM_BAR_HEIGHT), MIN_BOTTOM_BAR_HEIGHT, MAX_BOTTOM_BAR_HEIGHT);
                }

                public static void setBottomBarHeight(Context context, int dp) {
                    preferences(context).edit().putInt(KEY_BOTTOM_BAR_HEIGHT,
                            clamp(dp, MIN_BOTTOM_BAR_HEIGHT, MAX_BOTTOM_BAR_HEIGHT)).apply();
                }

                public static int getBottomBarStyle(Context context) {
                    int style = preferences(context).getInt(KEY_BOTTOM_BAR_STYLE, BOTTOM_BAR_STYLE_CLASSIC);
                    return style == BOTTOM_BAR_STYLE_FLOATING ? style : BOTTOM_BAR_STYLE_CLASSIC;
                }

                public static void setBottomBarStyle(Context context, int style) {
                    int valid = style == BOTTOM_BAR_STYLE_FLOATING ? style : BOTTOM_BAR_STYLE_CLASSIC;
                    preferences(context).edit().putInt(KEY_BOTTOM_BAR_STYLE, valid).apply();
                }

                /* 3.0.41：悬浮底栏的高斯模糊强度（dp） */
                public static int getBottomBarBlur(Context context) {
                    return clamp(preferences(context).getInt(KEY_BOTTOM_BAR_BLUR,
                            DEFAULT_BOTTOM_BAR_BLUR), MIN_BOTTOM_BAR_BLUR, MAX_BOTTOM_BAR_BLUR);
                }

                public static void setBottomBarBlur(Context context, int dp) {
                    preferences(context).edit().putInt(KEY_BOTTOM_BAR_BLUR,
                            clamp(dp, MIN_BOTTOM_BAR_BLUR, MAX_BOTTOM_BAR_BLUR)).apply();
                }

                /* 3.0.41：悬浮底栏背景透明度（%），100 表示完全透明，只保留模糊画面 */
                public static int getBottomBarTransparency(Context context) {
                    return clamp(preferences(context).getInt(KEY_BOTTOM_BAR_TRANSPARENCY,
                            DEFAULT_BOTTOM_BAR_TRANSPARENCY), 0, 100);
                }

                public static void setBottomBarTransparency(Context context, int percent) {
                    preferences(context).edit().putInt(KEY_BOTTOM_BAR_TRANSPARENCY,
                            clamp(percent, 0, 100)).apply();
                }

                /* 3.0.43：悬浮底栏选中胶囊的高斯模糊强度（dp）与背景透明度（%） */
                public static int getBottomBarSelectedBlur(Context context) {
                    return clamp(preferences(context).getInt(KEY_BOTTOM_BAR_SELECTED_BLUR,
                            DEFAULT_BOTTOM_BAR_SELECTED_BLUR), MIN_BOTTOM_BAR_BLUR, MAX_BOTTOM_BAR_BLUR);
                }

                public static void setBottomBarSelectedBlur(Context context, int dp) {
                    preferences(context).edit().putInt(KEY_BOTTOM_BAR_SELECTED_BLUR,
                            clamp(dp, MIN_BOTTOM_BAR_BLUR, MAX_BOTTOM_BAR_BLUR)).apply();
                }

                public static int getBottomBarSelectedTransparency(Context context) {
                    return clamp(preferences(context).getInt(KEY_BOTTOM_BAR_SELECTED_TRANSPARENCY,
                            DEFAULT_BOTTOM_BAR_SELECTED_TRANSPARENCY), 0, 100);
                }

                public static void setBottomBarSelectedTransparency(Context context, int percent) {
                    preferences(context).edit().putInt(KEY_BOTTOM_BAR_SELECTED_TRANSPARENCY,
                            clamp(percent, 0, 100)).apply();
                }

                /* 3.0.42：顶栏悬浮毛玻璃开关 */
                public static boolean isTopBarFloating(Context context) {
                    return preferences(context).getBoolean(KEY_TOP_BAR_FLOATING, false);
                }

                public static void setTopBarFloating(Context context, boolean enabled) {
                    preferences(context).edit().putBoolean(KEY_TOP_BAR_FLOATING, enabled).apply();
                }

                public static int getTopBarBlur(Context context) {
                    return clamp(preferences(context).getInt(KEY_TOP_BAR_BLUR,
                            DEFAULT_TOP_BAR_BLUR), MIN_BOTTOM_BAR_BLUR, MAX_BOTTOM_BAR_BLUR);
                }

                public static void setTopBarBlur(Context context, int dp) {
                    preferences(context).edit().putInt(KEY_TOP_BAR_BLUR,
                            clamp(dp, MIN_BOTTOM_BAR_BLUR, MAX_BOTTOM_BAR_BLUR)).apply();
                }

                public static int getTopBarTransparency(Context context) {
                    return clamp(preferences(context).getInt(KEY_TOP_BAR_TRANSPARENCY,
                            DEFAULT_TOP_BAR_TRANSPARENCY), 0, 100);
                }

                public static void setTopBarTransparency(Context context, int percent) {
                    preferences(context).edit().putInt(KEY_TOP_BAR_TRANSPARENCY,
                            clamp(percent, 0, 100)).apply();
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
                            // Old configs lacked the discover switch; keep it right after
                            // 首页 so existing users see the same left-to-right order.
                            if (TAB_DISCOVER.equals(key)) {
                                order.add(0, key);
                            } else {
                                order.add(key);
                            }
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


                /* ===== 2.1.0 增强功能 ===== */
                /* 纯净阅读：剥离评论、推荐、底栏，只留正文与图片 */
                public static final String KEY_CLEAN_READING = "clean_reading_v1";
                /* 内容过滤 */
                public static final String KEY_FILTER_KEYWORDS = "filter_keywords_v1";
                public static final String KEY_FILTER_AUTHORS = "filter_authors_v1";
                public static final String KEY_FILTER_ADS = "filter_ads_v1";
                /* 界面 */
                public static final String KEY_HIDE_WEB_HEADER = "hide_web_header_v1";
                /* 评论区增强 */

                public static boolean isCleanReadingEnabled(Context context) {
                    return preferences(context).getBoolean(KEY_CLEAN_READING, false);
                }

                public static void setCleanReadingEnabled(Context context, boolean z) {
                    preferences(context).edit().putBoolean(KEY_CLEAN_READING, z).apply();
                }

                public static String getFilterKeywords(Context context) {
                    String value = preferences(context).getString(KEY_FILTER_KEYWORDS, "");
                    return value == null ? "" : value;
                }

                public static void setFilterKeywords(Context context, String value) {
                    preferences(context).edit().putString(KEY_FILTER_KEYWORDS, value == null ? "" : value).apply();
                }

                public static String getFilterAuthors(Context context) {
                    String value = preferences(context).getString(KEY_FILTER_AUTHORS, "");
                    return value == null ? "" : value;
                }

                public static void setFilterAuthors(Context context, String value) {
                    preferences(context).edit().putString(KEY_FILTER_AUTHORS, value == null ? "" : value).apply();
                }

                public static boolean isFilterAdsEnabled(Context context) {
                    return preferences(context).getBoolean(KEY_FILTER_ADS, true);
                }

                public static void setFilterAdsEnabled(Context context, boolean z) {
                    preferences(context).edit().putBoolean(KEY_FILTER_ADS, z).apply();
                }

                public static boolean isHideWebHeader(Context context) {
                    return preferences(context).getBoolean(KEY_HIDE_WEB_HEADER, false);
                }

                public static void setHideWebHeader(Context context, boolean z) {
                    preferences(context).edit().putBoolean(KEY_HIDE_WEB_HEADER, z).apply();
                }

                /* ===== 2.1.4 护眼模式 =====
                   直接盖在窗口内容层上的一层半透明色膜，不改网页样式、不动系统亮度，
                   所以首页 / 笔记 / 设置页看起来是同一个色调。 */
                /* 2.2.8 莫奈取色：主题色跟随系统壁纸 */
                public static final String KEY_MONET_ENABLED = "monet_enabled_v1";

                public static final String KEY_EYE_CARE_ENABLED = "eye_care_enabled_v1";
                public static final String KEY_EYE_CARE_COLOR = "eye_care_color_v1";
                public static final String KEY_EYE_CARE_STRENGTH = "eye_care_strength_v1";
                /* 默认暖米黄，跟纸质书内页接近 */
                public static final int EYE_CARE_DEFAULT_COLOR = 0xFFF3DCB2;
                public static final int EYE_CARE_DEFAULT_STRENGTH = 18;

                public static boolean isEyeCareEnabled(Context context) {
                    return preferences(context).getBoolean(KEY_EYE_CARE_ENABLED, false);
                }

                public static void setEyeCareEnabled(Context context, boolean z) {
                    preferences(context).edit().putBoolean(KEY_EYE_CARE_ENABLED, z).apply();
                }

                public static int getEyeCareColor(Context context) {
                    int value = preferences(context).getInt(KEY_EYE_CARE_COLOR, EYE_CARE_DEFAULT_COLOR);
                    /* 只保留 RGB，透明度统一由强度决定，避免存了半透明色之后越叠越淡 */
                    return 0xFF000000 | (value & 0x00FFFFFF);
                }

                public static void setEyeCareColor(Context context, int color) {
                    preferences(context).edit()
                            .putInt(KEY_EYE_CARE_COLOR, 0xFF000000 | (color & 0x00FFFFFF))
                            .apply();
                }

                public static int getEyeCareStrength(Context context) {
                    return clamp(preferences(context).getInt(KEY_EYE_CARE_STRENGTH,
                            EYE_CARE_DEFAULT_STRENGTH), 5, 60);
                }

                public static void setEyeCareStrength(Context context, int percent) {
                    preferences(context).edit()
                            .putInt(KEY_EYE_CARE_STRENGTH, clamp(percent, 5, 60))
                            .apply();
                }

                public static String eyeCareStrengthName(Context context) {
                    return getEyeCareStrength(context) + "%";
                }

                /* 色膜最终颜色：RGB 取用户所选，A 取强度（5%~60%） */
                public static int getEyeCareTintColor(Context context) {
                    int base = getEyeCareColor(context);
                    int alpha = Math.round(255f * getEyeCareStrength(context) / 100f);
                    return (base & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
                }

                /* 护眼色名：预设色给中文名，自定义色显示十六进制 */
                public static String eyeCareColorName(Context context) {
                    int color = getEyeCareColor(context) & 0x00FFFFFF;
                    int[] presets = EYE_CARE_PRESETS;
                    String[] names = EYE_CARE_PRESET_NAMES;
                    for (int i = 0; i < presets.length; i++) {
                        if ((presets[i] & 0x00FFFFFF) == color) {
                            return names[i];
                        }
                    }
                    return String.format("#%06X", color);
                }

                /* 预设护眼色：暖米黄 / 豆沙绿 / 淡青 / 玫瑰 / 浅灰 / 茶褐 */
                public static final int[] EYE_CARE_PRESETS = {
                        0xFFF3DCB2, 0xFFC9E4CB, 0xFFCFE3F0, 0xFFF2DCDC, 0xFFE6E6E6, 0xFFE3D3C3};
                public static final String[] EYE_CARE_PRESET_NAMES = {
                        "暖米黄", "豆沙绿", "淡青", "浅玫瑰", "中性灰", "茶褐"};

                private static int clamp(int value, int min, int max) {
                    return value < min ? min : (value > max ? max : value);
                }

/* 70 */        private static SharedPreferences preferences(Context context) {
/* 71 */            return context.getSharedPreferences(PREFS_NAME, 0);
                }
            }

