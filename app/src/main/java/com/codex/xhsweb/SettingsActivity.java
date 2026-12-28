            package com.codex.xhsweb;

            import android.app.Activity;
            import android.app.Dialog;
            import android.content.ActivityNotFoundException;
            import android.content.ClipData;
            import android.content.ClipboardManager;
            import android.content.ContentValues;
            import android.content.Intent;
            import android.content.pm.PackageInfo;
            import android.content.pm.PackageManager;
            import android.content.res.ColorStateList;
            import android.graphics.Bitmap;
            import android.graphics.BitmapFactory;
            import android.graphics.Color;
            import android.graphics.Typeface;
            import android.graphics.drawable.ColorDrawable;
            import android.graphics.drawable.GradientDrawable;
            import android.media.MediaScannerConnection;
            import android.net.Uri;
            import android.os.Build;
            import android.os.Bundle;
            import android.os.Environment;
            import android.provider.MediaStore;
            import android.text.TextUtils;
            import android.text.Editable;
            import android.text.InputFilter;
            import android.text.InputType;
            import android.text.TextWatcher;
            import android.view.Gravity;
            import android.view.HapticFeedbackConstants;
            import android.view.MotionEvent;
            import android.view.View;
            import android.view.Window;
            import android.widget.Button;
            import android.widget.CompoundButton;
            import android.widget.EditText;
            import android.widget.FrameLayout;
            import android.widget.ImageView;
            import android.widget.LinearLayout;
            import android.widget.ScrollView;
            import android.widget.SeekBar;
            import android.widget.Switch;
            import android.widget.TextView;
            import android.widget.Toast;
            import java.io.BufferedReader;
            import java.io.File;
            import java.io.FileOutputStream;
            import java.io.InputStreamReader;
            import java.io.OutputStream;
            import java.net.HttpURLConnection;
            import java.net.URL;
            
            /* JADX INFO: loaded from: classes.dex */
/* 45 */    public class SettingsActivity extends Activity {
                private static final String ALIPAY_PACKAGE = "com.eg.android.AlipayGphone";
                private static final String ALIPAY_QR_URL = "https://qr.alipay.com/fkx11954raq5fqdad2rh489";
                private static final int BRAND_COLOR = Color.rgb(255, 36, 66);
                private static final int DISPLAY_BUILD_NUMBER = 234;
                private static final int SECRET_TAP_COUNT = 7;
                private static final long SECRET_TAP_WINDOW_MS = 1200;
                public static final String EXTRA_DARK_MODE = "extra_dark_mode";
                private static final String UPDATE_URL = UpdateConfig.CONFIG_URL;
                private static final String WECHAT_PACKAGE = "com.tencent.mm";
                private static final String WECHAT_PAY_URL = "wxp://f2f0pf4T7y5Zs-xk3ZJwJLItEbfqrzrQi0CaLSyJ4EQJMJs";
                private int cardBackground;
                private boolean darkMode;
                private int dividerColor;
                private int pageBackground;
                private int primaryText;
                private int secondaryText;
                private boolean updateCheckRunning;
                private FireworksOverlayView fireworksOverlay;
                private ScrollView settingsScroll;
                private TextView modeSummaryView;
                static void openClassicTool(Activity host,String action){
                    if(!"theme".equals(action)&&!"filter".equals(action))return;
                    host.startActivity(new Intent(host,SettingsActivity.class).putExtra("classic_tool",action));
                }
                /** Both shortcuts show their existing dialog over the original single-page settings.
                 * Scroll after measurement: dismissing it leaves the originating settings row in sight. */
                private void openRequestedTool(){
                    String tool=getIntent().getStringExtra("classic_tool");
                    if(tool==null)return;
                    getIntent().removeExtra("classic_tool");
                    settingsScroll.post(()->{
                        if(isFinishing()||isDestroyed())return;
                        TextView target="theme".equals(tool)?appearanceSummaryView:filterSummaryView;
                        if(target!=null){
                            View row=(View)target.getParent();
                            android.graphics.Rect r=new android.graphics.Rect();row.getDrawingRect(r);
                            settingsScroll.offsetDescendantRectToMyCoords(row,r);
                            settingsScroll.scrollTo(0,Math.max(0,r.top-dp(20)));
                        }
                        if("theme".equals(tool))showAppearanceDialog();
                        else if("filter".equals(tool))showFilterDialog();
                    });
                }
                static void pickMode(Activity host,Runnable redraw){
                    ActionPanel.choices(host,"深浅模式","设置应用界面的明暗，或让它随系统变化。",AppSettings.DISPLAY_MODES,AppSettings.displayMode(host),i->{
                        if(i==AppSettings.displayMode(host))return;
                        AppSettings.displayMode(host,i);redraw.run();
                    });
                }
                private TextView bottomBarSummaryView;
                /* 2.1.5：外观与主题 / 护眼模式合并成单行后，用这两个引用就地刷新摘要 */
                private TextView appearanceSummaryView;
                private TextView eyeCareSummaryView;
                /* 2.1.6：阅读增强四项合并成一行后，靠它就地刷新摘要 */
                private TextView readingSummaryView;
                private TextView sourceSummaryView, qualitySummaryView;
                /* 2.1.7：内容过滤三项合并成一行；长按设置球跳转目标 */
                private TextView filterSummaryView;
                private TextView ballLongPressSummaryView;
                /* 2.1.5：从面板里跳到「自定义颜色」时先压住整页重建，否则 Activity 正在
                   recreate，新弹窗刚 show 出来就跟着一起没了 */
                private boolean suppressAppearanceRebuild;
                /* 建页时的主题色：面板里换了预设、又去自定义颜色里点了取消时，靠它判断
                   页面上的配色要不要重建一次 */
                private int brandColorAtBuild;
                private TextView accountSummaryView;
                private LinearLayout updateRow;
                private TextView updateLabelView;
                private TextView updateValueView;
                private ImageView updateChevron;
                private int brandColor = BRAND_COLOR;
                private int brandTapCount;
                private long lastBrandTapAt;

                @Override // android.app.Activity
/* 71 */        protected void onCreate(Bundle bundle) {
/* 72 */            super.onCreate(bundle);
/* 73 */            AppLog.init(getApplicationContext());
/* 74 */            AppLog.i("Settings", "open settings");
                    /* 2.1.8：和 2.0.1 之前一样，设置页跟着网页的深浅色走。
                       优先用主界面传来的网页主题，拿不到才退回系统深浅色。 */
                    this.darkMode=AppSettings.isNightMode(this);
/* 76 */            this.pageBackground = this.darkMode ? Color.rgb(10, 10, 10) : -1;
/* 77 */            int i = this.darkMode ? 26 : 247;
                    this.cardBackground = Color.rgb(i, i, i);
/* 78 */            int i2 = this.darkMode ? 242 : 35;
                    this.primaryText = Color.rgb(i2, i2, i2);
/* 79 */            int i3 = this.darkMode ? 168 : 122;
                    this.secondaryText = Color.rgb(i3, i3, i3);
/* 80 */            int i4 = this.darkMode ? 44 : 232;
                    this.dividerColor = Color.rgb(i4, i4, i4);
                    this.brandColor = ThemeColor.getPrimary(this);
                    this.brandColorAtBuild = this.brandColor;
/* 81 */            configureWindow();
/* 82 */            FrameLayout root = new FrameLayout(this);
                    root.addView(buildScreen(), new FrameLayout.LayoutParams(-1, -1));
                    this.fireworksOverlay = new FireworksOverlayView(this);
                    root.addView(this.fireworksOverlay,
                            new FrameLayout.LayoutParams(-1, -1));
                    setContentView(root);
                    /* 2.1.4：设置页也挂同一层护眼色膜，边调边能看到效果 */
                    EyeCareOverlay.attach(this);
                    /* 2.1.7：长按设置球选了「多账号」，进来就把账号面板弹出来 */
                    if (getIntent().getBooleanExtra("extra_open_accounts", false)) {
                        getIntent().removeExtra("extra_open_accounts");
                        showAccountsDialog();
                    } else {openRequestedTool();}
                }

                @Override public void onWindowFocusChanged(boolean focus){
                    super.onWindowFocusChanged(focus);if(focus)configureWindow();
                }
                private TextView qqGroupSummaryView;
                private final android.content.SharedPreferences.OnSharedPreferenceChangeListener communityListener=(prefs,key)->{
                    if(key==null||key.startsWith("community_"))runOnUiThread(this::refreshCommunityRows);
                };
                private String communityQq(){
                    String qq=CommunityInfo.load(this).qq;
                    return qq!=null && qq.matches("[1-9][0-9]{4,11}") ? qq : getString(R.string.official_qq_group);
                }
                private void refreshCommunityRows(){
                    if(qqGroupSummaryView!=null)qqGroupSummaryView.setText(communityQq());
                }
                @Override protected void onResume(){
                    super.onResume();configureWindow();
                    CommunityInfo.prefs(this).registerOnSharedPreferenceChangeListener(communityListener);
                    refreshCommunityRows();
                }
                @Override protected void onPause(){
                    CommunityInfo.prefs(this).unregisterOnSharedPreferenceChangeListener(communityListener);
                    super.onPause();
                }
/* 85 */        private void configureWindow() {
                    int i;
/* 86 */            Window window = getWindow();
/* 87 */            window.setStatusBarColor(this.pageBackground);
/* 88 */            window.setNavigationBarColor(this.pageBackground);
/* 90 */            if (this.darkMode) {
/* 90 */                i = 0;
                    } else {
                        i = 8192;
/* 94 */                if (Build.VERSION.SDK_INT >= 26) {
/* 95 */                    i = 8192 | 16;
                        }
                    }
/* 98 */            ReadingSystemBars.apply(window, AppSettings.fullscreenReading(this), i);
                }

/* 101 */       private LinearLayout buildScreen() {
/* 102 */           LinearLayout linearLayout = new LinearLayout(this);
/* 103 */           linearLayout.setOrientation(1);
/* 104 */           linearLayout.setBackgroundColor(this.pageBackground);
/* 106 */           linearLayout.addView(buildTopBar());
/* 108 */           ScrollView scrollView = new ScrollView(this);settingsScroll=scrollView;
/* 109 */           scrollView.setFillViewport(true);
/* 110 */           scrollView.setVerticalScrollBarEnabled(false);
/* 111 */           LinearLayout linearLayout2 = new LinearLayout(this);
/* 112 */           linearLayout2.setOrientation(1);
/* 113 */           linearLayout2.setPadding(dp(20), dp(12), dp(20), dp(30));
/* 114 */           scrollView.addView(linearLayout2, new FrameLayout.LayoutParams(-1, -2));
/* 117 */           linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
/* 120 */           ImageView imageView = new ImageView(this);
/* 121 */           imageView.setImageResource(R.drawable.ic_launcher);
                    imageView.setClickable(true);
                    imageView.setFocusable(true);
                    imageView.setContentDescription("Batared 图标，连续点击可触发彩蛋");
                    imageView.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            handleBrandTap(view);
                        }
                    });
/* 122 */           LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(dp(78), dp(78));
/* 123 */           layoutParams.gravity = 1;
/* 124 */           layoutParams.topMargin = dp(10);
/* 125 */           linearLayout2.addView(imageView, layoutParams);
/* 127 */           TextView textView = new TextView(this);
/* 128 */           textView.setText(R.string.app_name);
/* 129 */           textView.setTextColor(this.brandColor);
/* 130 */           textView.setTextSize(28.0f);
/* 131 */           textView.setGravity(17);
/* 103 */           textView.setTypeface(null, 1);
/* 133 */           LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
/* 136 */           layoutParams2.topMargin = dp(10);
/* 137 */           linearLayout2.addView(textView, layoutParams2);
/* 139 */           TextView textView2 = new TextView(this);
/* 140 */           textView2.setText(R.string.app_slogan);
/* 141 */           textView2.setTextColor(this.brandColor);
/* 142 */           textView2.setTextSize(14.0f);
/* 143 */           textView2.setGravity(17);
/* 144 */           LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
/* 147 */           layoutParams3.topMargin = dp(4);
/* 148 */           linearLayout2.addView(textView2, layoutParams3);
/* 150 */           addSectionTitle(linearLayout2, "关于应用");
/* 151 */           LinearLayout linearLayoutCreateCard = createCard();
/* 152 */           TextView textView3 = new TextView(this);
/* 153 */           textView3.setText(R.string.app_intro);
/* 154 */           textView3.setTextColor(this.secondaryText);
/* 155 */           textView3.setTextSize(14.0f);
/* 156 */           textView3.setLineSpacing(dp(4), 1.0f);
/* 157 */           textView3.setPadding(dp(16), dp(16), dp(16), dp(16));
/* 158 */           linearLayoutCreateCard.addView(textView3, new LinearLayout.LayoutParams(-1, -2));
/* 161 */           linearLayout2.addView(linearLayoutCreateCard, new LinearLayout.LayoutParams(-1, -2));
                    /* 2.1.8：多账号放在「关于应用」下面，应用介绍之后、浏览设置之前 */
                    LinearLayout accountCard = createCard();
                    this.accountSummaryView = addInfoRow(accountCard, "多账号",
                            currentAccountName(), true, new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    SettingsActivity.this.showAccountsDialog();
                                }
                            });
                    /* 2.1.9：和上一张「关于应用」卡片拉开间距，避免两张卡片贴在一起 */
                    LinearLayout.LayoutParams accountParams = new LinearLayout.LayoutParams(-1, -2);
                    accountParams.topMargin = dp(12);
                    linearLayout2.addView(accountCard, accountParams);
                    addSectionTitle(linearLayout2,"外观显示");
                    LinearLayout displayCard=createCard();
                    linearLayout2.addView(displayCard,new LinearLayout.LayoutParams(-1,-2));
                    this.appearanceSummaryView = addInfoRow(displayCard, "外观与主题",
                            appearanceSummary(), true, new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    SettingsActivity.this.showAppearanceDialog();
                                }
                            });
                    modeSummaryView=addInfoRow(displayCard,"深浅模式",
                        AppSettings.DISPLAY_MODES[AppSettings.displayMode(this)],true,v->pickMode(this,()->{
                          if(this.darkMode!=AppSettings.isNightMode(this))recreate();
                          else modeSummaryView.setText(AppSettings.DISPLAY_MODES[AppSettings.displayMode(this)]);
                        }));
                    TextView columns=addInfoRow(displayCard,"首页列数",
                            AppSettings.HOME_LAYOUTS[AppSettings.homeColumns(this)-1],true,null);
                    ((View)columns.getParent()).setOnClickListener(v->ActionPanel.choices(this,"首页列数",
                        "双指捏合增加一列，向外张开减少一列",AppSettings.HOME_LAYOUTS,AppSettings.homeColumns(this)-1,index->{
                            AppSettings.homeColumns(this,index+1);columns.setText(AppSettings.HOME_LAYOUTS[index]);
                        }));
                    addEyeCareRow(displayCard);
                    /* 3.0.41：底栏设置挪到「外观显示」，和主题、列数、护眼放在一起 */
                    /* 3.0.43：顶栏设置并入同一行、同一个弹窗 */
                    this.bottomBarSummaryView = addInfoRow(displayCard, "顶栏与底栏",
                            barsSummary(), true, new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    SettingsActivity.this.showBottomBarSettingsDialog();
                                }
                            });
                    addSectionTitle(linearLayout2,"播放与媒体");
                    LinearLayout mediaCard=createCard();
                    linearLayout2.addView(mediaCard,new LinearLayout.LayoutParams(-1,-2));
                    sourceSummaryView = addInfoRow(mediaCard, "视频源",
                            VideoSource.SOURCES[AppSettings.videoSource(this)], true,
                            view -> showChoiceDialog("视频源",
                                    "都用内置播放器。原文优先使用网页选中的版本，水印可能因片源而异。播放失败时会自动尝试其他可用地址。",
                                    VideoSource.SOURCES, AppSettings.videoSource(this), index -> {
                                        AppSettings.videoSource(this, index);
                                        sourceSummaryView.setText(VideoSource.SOURCES[index]);
                                    }));
                    qualitySummaryView = addInfoRow(mediaCard, "视频画质",
                            VideoSource.QUALITIES[AppSettings.videoQuality(this)], true,
                            view -> showChoiceDialog("视频画质",
                                    "自动模式兼顾画质和耗电。手动选择时优先匹配画质，同档再按视频源选择。实际画质以笔记提供的版本为准。",
                                    VideoSource.QUALITIES, AppSettings.videoQuality(this), index -> {
                                        AppSettings.videoQuality(this, index);
                                        qualitySummaryView.setText(VideoSource.QUALITIES[index]);
                                    }));
                    addSectionTitle(linearLayout2,"交互体验");
                    LinearLayout interactionCard=createCard();
                    linearLayout2.addView(interactionCard,new LinearLayout.LayoutParams(-1,-2));
                    addSwitchRow(interactionCard, "专注模式", "打开应用只显示搜索，可随时返回普通模式",
                            AppSettings.focusMode(this),(button,enabled)->{
                                AppSettings.setFocusMode(this,enabled);
                                MainActivity host=MainActivity.peek();
                                if(host!=null)host.focusPreferenceChanged();
                                finish();
                            });
                    addSwitchRow(interactionCard, "触感反馈",
                            null,
                            AppSettings.isHapticFeedbackEnabled(this),
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public void onCheckedChanged(CompoundButton compoundButton, boolean enabled) {
                                    /* 2.1.5：开关自身的点击震动由 addSwitchRow 统一给，这里不再补 DONE，
                                       否则一次点击会连震两下 */
                                    AppSettings.setHapticFeedbackEnabled(SettingsActivity.this, enabled);
                                }
                            });
                    addSectionTitle(linearLayout2,"工具功能");
                    LinearLayout utilityCard=createCard();
                    linearLayout2.addView(utilityCard,new LinearLayout.LayoutParams(-1,-2));
                    addInfoRow(utilityCard, "笔记工具",
                            "导出 / 下载 / 摘要", true,
                            new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    if (MainActivity.canOpenToolkit()) {
                                        SettingsActivity.this.finish();
                                        MainActivity.openToolkitFromSettings();
                                    } else {
                                        toast("打开一篇笔记后，点右上角工具按钮");
                                    }
                                }
                            });
                    this.readingSummaryView = addInfoRow(utilityCard, "阅读增强",
                            readingSummary(), true, new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    SettingsActivity.this.showReadingDialog();
                                }
                            });
                    this.filterSummaryView = addInfoRow(utilityCard, "内容过滤",
                            filterSummary(), true, new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    SettingsActivity.this.showFilterDialog();
                                }
                            });

/* 190 */           addSectionTitle(linearLayout2, "使用与支持");
/* 191 */           LinearLayout linearLayoutCreateCard3 = createCard();
/* 192 */           addCurrentVersionRow(linearLayoutCreateCard3);
/* 214 */           addInfoRow(linearLayoutCreateCard3, "下载管理", "查看", true, new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.4
                        @Override // android.view.View.OnClickListener
/* 221 */               public void onClick(View view) {
/* 222 */                   Intent intent = new Intent(SettingsActivity.this, (Class<?>) DownloadManagerActivity.class);
/* 225 */                   intent.putExtra("extra_dark_mode", SettingsActivity.this.darkMode);
/* 228 */                   SettingsActivity.this.startActivity(intent);
                        }
                    });
                    addInfoRow(linearLayoutCreateCard3, "清理缓存", "图片和网页", true,
                            view -> showClearCacheDialog());
/* 231 */           TextView logPickerValue = addInfoRow(linearLayoutCreateCard3, "运行日志", "导出日志", true, new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.5
                        @Override // android.view.View.OnClickListener
/* 238 */               public void onClick(View view) {
/* 47 */                    SettingsActivity.this.exportLog();
                        }
                    });
                    /* 2.3.1：长按这一行直接导出日志——弹窗万一有异常也有条直路 */
                    View logPickerRow = (View) logPickerValue.getParent();
                    if (logPickerRow != null) {
                        logPickerRow.setOnLongClickListener(new View.OnLongClickListener() {
                            @Override // android.view.View.OnLongClickListener
                            public boolean onLongClick(View view) {
                                Haptics.play(view.getContext(), Haptics.TAP);
                                SettingsActivity.this.exportLog();
                                return true;
                            }
                        });
                    }
/* 242 */           addInfoRow(linearLayoutCreateCard3, "使用说明与免责声明", "查看", true, new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.6
                        @Override // android.view.View.OnClickListener
/* 249 */               public void onClick(View view) {
/* 47 */                    SettingsActivity.this.showAgreementDialog();
                        }
                    });
                    TextView githubValue=addInfoRow(linearLayoutCreateCard3,"GitHub 项目","查看项目",true,
                            v->CommunityInfo.open(this,"github",CommunityInfo.GITHUB_URL));
                    LinearLayout githubRow=(LinearLayout)githubValue.getParent();
                    ImageView githubIcon=new ImageView(this);
                    githubIcon.setImageResource(R.drawable.ic_community_github);
                    githubIcon.setColorFilter(primaryText);
                    githubIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                    LinearLayout.LayoutParams githubIconParams=new LinearLayout.LayoutParams(dp(22),dp(22));
                    githubIconParams.rightMargin=dp(12);githubRow.addView(githubIcon,0,githubIconParams);
                    addInfoRow(linearLayoutCreateCard3,"关于作者","查看",true,
                            v->startActivity(new Intent(this,AboutDeveloperActivity.class)));
/* 253 */           qqGroupSummaryView=addInfoRow(linearLayoutCreateCard3, "官方 QQ 群", communityQq(), true, new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.7
                        @Override // android.view.View.OnClickListener
/* 260 */               public void onClick(View view) {
/* 47 */                    SettingsActivity.this.openQqGroup();
                        }
                    });
/* 264 */           addInfoRow(linearLayoutCreateCard3, "请作者喝杯咖啡", "微信 / 支付宝", true, new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.8
                        @Override // android.view.View.OnClickListener
/* 271 */               public void onClick(View view) {
/* 47 */                    SettingsActivity.this.showCoffeeDialog();
                        }
                    });
/* 2.1.0 */        addInfoRow(linearLayoutCreateCard3, "项目鸣谢", "查看名单", true, new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
/* 2.1.0 */            public void onClick(View view) {
                            SettingsActivity.this.showSupportersDialog();
                        }
                    });
/* 275 */           linearLayout2.addView(linearLayoutCreateCard3, new LinearLayout.LayoutParams(-1, -2));
/* 279 */           TextView textView4 = new TextView(this);
/* 280 */           textView4.setText("Batared · 让浏览回归纯粹");
/* 281 */           textView4.setTextColor(this.secondaryText);
/* 282 */           textView4.setTextSize(12.0f);
/* 283 */           textView4.setGravity(17);
/* 284 */           LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, -2);
/* 287 */           layoutParams4.topMargin = dp(24);
/* 288 */           linearLayout2.addView(textView4, layoutParams4);
/* 290 */           TextView textView5 = new TextView(this);
/* 291 */           textView5.setText("以后长按底栏「我的」可再次进入设置");
/* 292 */           textView5.setTextColor(this.secondaryText);
/* 293 */           textView5.setTextSize(12.0f);
/* 294 */           textView5.setGravity(17);
/* 295 */           LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(-1, -2);
/* 298 */           layoutParams5.topMargin = dp(8);
/* 299 */           linearLayout2.addView(textView5, layoutParams5);
/* 300 */           return linearLayout;
                }

                private void handleBrandTap(View icon) {
                    long now = System.currentTimeMillis();
                    if (now - this.lastBrandTapAt > SECRET_TAP_WINDOW_MS) {
                        this.brandTapCount = 0;
                    }
                    this.lastBrandTapAt = now;
                    this.brandTapCount++;

                    icon.animate().cancel();
                    icon.setScaleX(0.92f);
                    icon.setScaleY(0.92f);
                    icon.animate().scaleX(1.0f).scaleY(1.0f)
                            .setDuration(110).start();

                    if (this.brandTapCount < SECRET_TAP_COUNT) {
                        return;
                    }

                    this.brandTapCount = 0;
                    icon.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    if (this.fireworksOverlay != null) {
                        this.fireworksOverlay.launch();
                    }
                    AppLog.i("Settings", "secret fireworks triggered");
                    Toast.makeText(this, "🎉 彩蛋触发：Batared 烟花庆典！",
                            Toast.LENGTH_SHORT).show();
                }

/* 303 */       private LinearLayout buildTopBar() {
/* 304 */           LinearLayout linearLayout = new LinearLayout(this);
/* 305 */           linearLayout.setOrientation(0);
/* 306 */           linearLayout.setGravity(16);
/* 305 */           linearLayout.setPadding(dp(6), 0, dp(16), 0);
/* 308 */           linearLayout.setBackgroundColor(this.pageBackground);
/* 309 */           linearLayout.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(56)));
/* 312 */           ImageView imageView = new ImageView(this);
                    /* 2.1.5：换成圆头把手的细线返回箭头（原来那个是实心材料箭头，边缘发硬），
                       外圈加一层圆形涟漪，点下去有反馈 */
/* 313 */           imageView.setImageResource(R.drawable.ic_back_round);
/* 314 */           imageView.setImageTintList(ColorStateList.valueOf(this.primaryText));
                    imageView.setPadding(dp(11), dp(11), dp(11), dp(11));
                    imageView.setBackgroundResource(R.drawable.bg_icon_ripple);
/* 315 */           imageView.setContentDescription("返回");
/* 316 */           imageView.setClickable(true);
/* 317 */           imageView.setFocusable(true);
/* 318 */           imageView.setOnClickListener(new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.9
                        @Override // android.view.View.OnClickListener
/* 320 */               public void onClick(View view) {
                            Haptics.play(SettingsActivity.this, Haptics.TAP);
/* 321 */                   SettingsActivity.this.finish();
                        }
                    });
/* 324 */           linearLayout.addView(imageView, new LinearLayout.LayoutParams(dp(44), dp(44)));
/* 326 */           TextView textView = new TextView(this);
/* 327 */           textView.setText("设置");
/* 328 */           textView.setTextColor(this.primaryText);
/* 329 */           textView.setTextSize(20.0f);
/* 316 */           textView.setTypeface(null, 1);
/* 331 */           LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
/* 334 */           layoutParams.leftMargin = dp(4);
/* 335 */           linearLayout.addView(textView, layoutParams);
/* 336 */           return linearLayout;
                }

/* 339 */       private void addSectionTitle(LinearLayout linearLayout, String str) {
/* 340 */           TextView textView = new TextView(this);
/* 341 */           textView.setText(str);
/* 342 */           textView.setTextColor(this.secondaryText);
/* 343 */           textView.setTextSize(13.0f);
/* 344 */           textView.setTypeface(null, 1);
/* 345 */           LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
/* 348 */           layoutParams.topMargin = dp(24);
/* 349 */           layoutParams.bottomMargin = dp(8);
/* 350 */           linearLayout.addView(textView, layoutParams);
                }

/* 353 */       private LinearLayout createCard() {
/* 354 */           LinearLayout linearLayout = new LinearLayout(this);
/* 355 */           linearLayout.setOrientation(1);
/* 356 */           linearLayout.setBackground(roundedBackground(this.cardBackground, dp(16)));
/* 357 */           return linearLayout;
                }

/* 365 */       private TextView addInfoRow(LinearLayout linearLayout, String str, String str2, boolean z, View.OnClickListener onClickListener) {
/* 366 */           if (linearLayout.getChildCount() > 0) {
/* 367 */               View view = new View(this);
/* 368 */               view.setBackgroundColor(this.dividerColor);
/* 369 */               LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(1));
/* 371 */               layoutParams.leftMargin = dp(16);
/* 372 */               layoutParams.rightMargin = dp(16);
/* 373 */               linearLayout.addView(view, layoutParams);
                    }
/* 376 */           LinearLayout linearLayout2 = new LinearLayout(this);
/* 377 */           linearLayout2.setOrientation(0);
/* 378 */           linearLayout2.setGravity(16);
/* 379 */           linearLayout2.setMinimumHeight(dp(56));
/* 377 */           linearLayout2.setPadding(dp(16), 0, dp(12), 0);
/* 381 */           linearLayout2.setClickable(z);
/* 382 */           linearLayout2.setFocusable(z);
/* 383 */                               if (z && onClickListener != null) {
                            /* 2.1.5：震动从「按下」挪到「按下并抬起成一次点击」——
                               原来滑设置页时手指蹭到哪一行就震一下，划两屏能震十几次；
                               现在只有真正点中（没被滑动取消）的那一次会震。 */
                            final View.OnClickListener click = onClickListener;
                            linearLayout2.setOnClickListener(new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    Haptics.play(view.getContext(), Haptics.TAP);
                                    click.onClick(view);
                                }
                            });
                    }
/* 387 */           TextView textView = new TextView(this);
/* 388 */           textView.setText(str);
/* 389 */           textView.setTextColor(this.primaryText);
/* 390 */           textView.setTextSize(15.0f);
/* 391 */           linearLayout2.addView(textView, new LinearLayout.LayoutParams(0, -2, 1.0f));
/* 394 */           TextView textView2 = new TextView(this);
/* 395 */           textView2.setText(str2);
/* 396 */           textView2.setTextColor(this.secondaryText);
/* 397 */           textView2.setTextSize(14.0f);
/* 398 */           textView2.setGravity(8388613);
/* 399 */           textView2.setMaxLines(1);
/* 400 */           textView2.setEllipsize(TextUtils.TruncateAt.END);
                    /* 2.1.5：摘要太长会把左边标题压成 0 宽——「笔记工具」那行整行只剩一句灰字
                       就是这么消失的。给摘要封个宽度上限，超了走省略号，标题不再被挤没。 */
                    textView2.setMaxWidth(Math.round(
                            getResources().getDisplayMetrics().widthPixels * 0.56f));
/* 401 */           linearLayout2.addView(textView2, new LinearLayout.LayoutParams(-2, -2));
/* 405 */           if (z) {
/* 406 */               ImageView imageView = new ImageView(this);
/* 407 */               imageView.setImageResource(R.drawable.ic_chevron_right);
/* 408 */               imageView.setImageTintList(ColorStateList.valueOf(this.secondaryText));
/* 409 */               LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(dp(20), dp(20));
/* 411 */               layoutParams2.leftMargin = dp(6);
/* 412 */               linearLayout2.addView(imageView, layoutParams2);
                    }
/* 415 */           linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
                    return textView2;
                }

/* 425 */       private void addSwitchRow(LinearLayout linearLayout, String str, String str2, boolean z, CompoundButton.OnCheckedChangeListener onCheckedChangeListener) {
/* 426 */           if (linearLayout.getChildCount() > 0) {
/* 427 */               View view = new View(this);
/* 428 */               view.setBackgroundColor(this.dividerColor);
/* 429 */               LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(1));
/* 431 */               layoutParams.leftMargin = dp(16);
/* 432 */               layoutParams.rightMargin = dp(16);
/* 433 */               linearLayout.addView(view, layoutParams);
                    }
                    /* 2.0.18：副标题可空——传 null 就只显示标题，行高收到 56dp，和信息行一致 */
                    boolean hasSub = str2 != null && str2.length() > 0;
/* 436 */           LinearLayout linearLayout2 = new LinearLayout(this);
/* 437 */           linearLayout2.setOrientation(0);
/* 438 */           linearLayout2.setGravity(16);
/* 439 */           linearLayout2.setMinimumHeight(dp(hasSub ? 66 : 56));
/* 440 */           linearLayout2.setPadding(dp(16), hasSub ? dp(8) : 0, dp(12), hasSub ? dp(8) : 0);
/* 442 */           LinearLayout linearLayout3 = new LinearLayout(this);
/* 443 */           linearLayout3.setOrientation(1);
/* 445 */           TextView textView = new TextView(this);
/* 446 */           textView.setText(str);
/* 447 */           textView.setTextColor(this.primaryText);
/* 448 */           textView.setTextSize(15.0f);
/* 449 */           linearLayout3.addView(textView, new LinearLayout.LayoutParams(-1, -2));
                    if (hasSub) {
/* 453 */               TextView textView2 = new TextView(this);
/* 454 */               textView2.setText(str2);
/* 455 */               textView2.setTextColor(this.secondaryText);
/* 456 */               textView2.setTextSize(12.0f);
/* 457 */               LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
/* 460 */               layoutParams2.topMargin = dp(2);
/* 461 */               linearLayout3.addView(textView2, layoutParams2);
                    }
/* 463 */           linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
/* 466 */           Switch r11 = new Switch(this);
                    r11.setContentDescription(str);
                    linearLayout2.setOnClickListener(view -> r11.toggle());
/* 467 */           r11.setChecked(z);
/* 437 */           int[][] iArr = {new int[]{android.R.attr.state_checked}, new int[0]};
/* 472 */           r11.setThumbTintList(new ColorStateList(iArr, new int[]{this.brandColor, Color.rgb(185, 185, 185)}));
/* 475 */           r11.setTrackTintList(new ColorStateList(iArr, new int[]{ThemeColor.withAlpha(this.brandColor, 80), Color.argb(55, 140, 140, 140)}));
/* 481 */           /* 2.1.5：震动挂在「真的切换了」这一刻，不再挂 ACTION_DOWN——
                       原来手指在设置页上下滑动、蹭到开关就先震一下，一路划一路震 */
                    final CompoundButton.OnCheckedChangeListener changed = onCheckedChangeListener;
                    r11.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                        @Override // android.widget.CompoundButton.OnCheckedChangeListener
                        public void onCheckedChanged(CompoundButton compoundButton, boolean checked) {
                            Haptics.play(compoundButton.getContext(), Haptics.TAP);
                            if (changed != null) {
                                changed.onCheckedChanged(compoundButton, checked);
                            }
                        }
                    });
/* 482 */           linearLayout2.addView(r11, new LinearLayout.LayoutParams(-2, -2));
/* 486 */           linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
                }

                /* 1.6.12 当前版本行：点击检查更新并弹出更新窗口；关闭提示后变成纯信息行 */
                private void addCurrentVersionRow(LinearLayout card) {
                    if (card.getChildCount() > 0) {
                        View divider = new View(this);
                        divider.setBackgroundColor(this.dividerColor);
                        LinearLayout.LayoutParams dividerParams =
                                new LinearLayout.LayoutParams(-1, dp(1));
                        dividerParams.leftMargin = dp(16);
                        dividerParams.rightMargin = dp(16);
                        card.addView(divider, dividerParams);
                    }
                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(0);
                    row.setGravity(16);
                    row.setMinimumHeight(dp(56));
                    row.setPadding(dp(16), 0, dp(12), 0);

                    TextView label = new TextView(this);
                    label.setText("当前版本");
                    label.setTextColor(this.primaryText);
                    label.setTextSize(15.0f);
                    label.setMaxLines(1);
                    label.setEllipsize(TextUtils.TruncateAt.END);
                    row.addView(label, new LinearLayout.LayoutParams(0, -2, 1.0f));

                    TextView value = new TextView(this);
                    value.setText(getVersionLabel());
                    value.setTextColor(this.secondaryText);
                    value.setTextSize(14.0f);
                    value.setGravity(8388613);
                    value.setMaxLines(1);
                    value.setEllipsize(TextUtils.TruncateAt.END);
                    row.addView(value, new LinearLayout.LayoutParams(-2, -2));

                    ImageView chevron = new ImageView(this);
                    chevron.setImageResource(R.drawable.ic_chevron_right);
                    chevron.setImageTintList(ColorStateList.valueOf(this.secondaryText));
                    LinearLayout.LayoutParams chevronParams =
                            new LinearLayout.LayoutParams(dp(20), dp(20));
                    chevronParams.leftMargin = dp(6);
                    row.addView(chevron, chevronParams);

                    row.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            /* 2.0.7：关闭提示后整行仍可点，点一下说明原因，
                               不再是「点了没反应」。 */
                            if (AppSettings.isUpdatePromptDisabled(SettingsActivity.this)) {
                                Toast.makeText(SettingsActivity.this,
                                        "更新提示已关闭，长按这一行可以重新开启",
                                        Toast.LENGTH_SHORT).show();
                                return;
                            }
                            checkForUpdatesManually();
                        }
                    });
                    row.setOnLongClickListener(new View.OnLongClickListener() {
                        @Override // android.view.View.OnLongClickListener
                        public boolean onLongClick(View view) {
                            showUpdateOptionsDialog();
                            return true;
                        }
                    });

                    card.addView(row, new LinearLayout.LayoutParams(-1, -2));
                    this.updateRow = row;
                    this.updateLabelView = label;
                    this.updateValueView = value;
                    this.updateChevron = chevron;
                    refreshUpdateRowState();
                }

                private void refreshUpdateRowState() {
                    boolean disabled = AppSettings.isUpdatePromptDisabled(this);
                    String skipped = AppSettings.getSkippedUpdateVersion(this);
                    if (this.updateChevron != null) {
                        this.updateChevron.setVisibility(disabled ? View.GONE : View.VISIBLE);
                    }
                    if (this.updateRow != null) {
                        this.updateRow.setClickable(true);
                        this.updateRow.setFocusable(true);
                    }
                    if (this.updateLabelView != null) {
                        if (disabled) {
                            this.updateLabelView.setText("当前版本 · 提示已关闭");
                        } else if (!skipped.isEmpty()) {
                            this.updateLabelView.setText("当前版本 · 跳过 " + skipped);
                        } else {
                            this.updateLabelView.setText("当前版本");
                        }
                    }
                    if (this.updateValueView != null) {
                        this.updateValueView.setText(getVersionLabel());
                    }
                }

                /* 2.0.7：长按版本行 = 更新提示的总管理入口。
                   「跳过某一版」和「永久关闭」是两件事，这里分开列出来，当前状态一目了然。 */
                private void showUpdateOptionsDialog() {
                    final String skipped = AppSettings.getSkippedUpdateVersion(this);
                    final boolean disabled = AppSettings.isUpdatePromptDisabled(this);
                    final boolean hasSkipped = !skipped.isEmpty();
                    String[] items = hasSkipped
                            ? new String[]{"取消跳过 " + skipped, disabled ? "重新开启更新提示" : "关闭更新提示"}
                            : new String[]{disabled ? "重新开启更新提示" : "关闭更新提示"};
                    ActionPanel.choices(this,"更新提示","",items,-1,which->{
                        if(hasSkipped&&which==0){
                            AppSettings.clearSkippedUpdateVersion(this);refreshUpdateRowState();
                            Toast.makeText(this,"已取消跳过，下次进入会重新提示",Toast.LENGTH_SHORT).show();return;
                        }
                        String message=disabled?"检测到新版本时会再次提示。":"关闭后将停用自动检查和更新提醒。长按版本号可重新开启。";
                        ActionPanel.confirm(this,disabled?"重新开启更新提示":"关闭更新提示",message,disabled?"开启":"关闭",()->{
                            AppSettings.setUpdatePromptDisabled(this,!disabled);refreshUpdateRowState();
                            Toast.makeText(this,disabled?"已重新开启更新提示":"已关闭更新提示",Toast.LENGTH_SHORT).show();
                        });
                    });
                }

/* 492 */       private String getVersionLabel() {
                    try {
/* 494 */               PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
                        return info.versionName + " (" + info.versionCode + ")";
                    } catch (PackageManager.NameNotFoundException e) {
/* 496 */               return "未知";
                    }
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 500 */       public void checkForUpdatesManually() {
/* 501 */           if (this.updateCheckRunning) {
/* 502 */               return;
                    }
/* 504 */           this.updateCheckRunning = true;
/* 505 */           final String currentVersionName = getCurrentVersionName();
                    new Thread(new Runnable() {
                        @Override // java.lang.Runnable
                        public void run() {
                            HttpURLConnection connection = null;
                            try {
                                connection = (HttpURLConnection) new URL(SettingsActivity.UPDATE_URL).openConnection();
                                connection.setConnectTimeout(10000);
                                connection.setReadTimeout(10000);
                                connection.setInstanceFollowRedirects(true);
                                connection.setRequestProperty("User-Agent", "Batared/" + currentVersionName);
                                connection.setRequestProperty("Accept", "application/json");
                                int responseCode = connection.getResponseCode();
                                if (responseCode != 200) {
                                    throw new IllegalStateException("HTTP " + responseCode);
                                }
                                String raw;
                                try(BufferedReader r=new BufferedReader(new InputStreamReader(connection.getInputStream(),"UTF-8"))){raw=CommunityInfo.read(r);}
                                CommunityInfo metadata=CommunityInfo.accept(SettingsActivity.this.getApplicationContext(),raw);
                                int launch=StartupSheets.generation();
                                if(metadata!=null)runOnUiThread(()->StartupSheets.metadataOnly(launch,metadata));
                                UpdateConfig config=UpdateConfig.parse(raw);
                                final String latestVersion = config.latestVersion;
                                final String notice = config.notice;
                                AppLog.i("Update", "manual current=" + currentVersionName
                                        + " latest=" + latestVersion + " noticeLength=" + notice.length());
                                /* 2.2.3：must 命中当前版本时，即使已是最新也要弹强制更新 */
                                final boolean mandatory = config.isMustUpdate(currentVersionName);
                                final boolean hasUpdate = mandatory || (!latestVersion.isEmpty()
                                        && compareVersions(currentVersionName, latestVersion) < 0);
                                runOnUiThread(() -> {
                                    updateCheckRunning = false;
                                    if (!hasUpdate) {
                                        Toast.makeText(SettingsActivity.this,
                                                "当前已是最新版本 " + currentVersionName,
                                                Toast.LENGTH_SHORT).show();
                                        return;
                                    }
                                    UpdatePrompt.show(SettingsActivity.this, currentVersionName,
                                            config, new UpdatePrompt.OnMutedListener() {
                                                @Override // com.codex.xhsweb.UpdatePrompt.OnMutedListener
                                                public void onMuted() {
                                                    refreshUpdateRowState();
                                                }
                                            });
                                });
                            } catch (Exception e) {
                                AppLog.e("Update", "manual check failed", e);
                                runOnUiThread(() -> {
                                    updateCheckRunning = false;
                                    Toast.makeText(SettingsActivity.this,
                                            "检查更新失败，请稍后重试", Toast.LENGTH_SHORT).show();
                                });
                            } finally {
                                if (connection != null) {
                                    connection.disconnect();
                                }
                            }
                        }
                    }, "Batared-manual-update").start();
                }

/* 589 */       private String getCurrentVersionName() {
                    try {
/* 591 */               return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                    } catch (Exception e) {
/* 594 */               return "0";
                    }
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 598 */       public int compareVersions(String str, String str2) {
                    if (str == null) {
/* 599 */               str = "0";
                    }
/* 602 */           if (str2 == null) {
/* 599 */               str2 = "0";
                    }
/* 605 */           String[] strArrSplit = str.split("[^0-9]+");
/* 606 */           String[] strArrSplit2 = str2.split("[^0-9]+");
/* 607 */           int iMax = Math.max(strArrSplit.length, strArrSplit2.length);
                    for (int i = 0; i < iMax; i++) {
/* 609 */               int versionPart = parseVersionPart(strArrSplit, i);
/* 610 */               int versionPart2 = parseVersionPart(strArrSplit2, i);
/* 611 */               if (versionPart != versionPart2) {
                            return versionPart < versionPart2 ? -1 : 1;
                        }
                    }
/* 608 */           return 0;
                }

/* 618 */       private int parseVersionPart(String[] strArr, int i) {
/* 619 */           if (i >= strArr.length || strArr[i].isEmpty()) {
                        return 0;
                    }
                    try {
/* 623 */               return Integer.parseInt(strArr[i]);
                    } catch (Exception e) {
                        return 0;
                    }
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 629 */       public void openQqGroup() {
/* 630 */           String string = communityQq();
/* 631 */           Intent intent = new Intent("android.intent.action.VIEW", Uri.parse("mqqapi://card/show_pslcard?src_type=internal&version=1&uin=" + string + "&card_type=group&source=qrcode"));
/* 635 */           intent.setPackage("com.tencent.mobileqq");
                    try {
/* 637 */               startActivity(intent);
                    } catch (ActivityNotFoundException e) {
/* 640 */               ClipboardManager clipboardManager = (ClipboardManager) getSystemService("clipboard");
/* 641 */               if (clipboardManager != null) {
/* 642 */                   clipboardManager.setPrimaryClip(ClipData.newPlainText("QQ群", string));
                        }
/* 647 */               Toast.makeText(this, "未检测到 QQ，群号已复制：" + string, 1).show();
                    }
                }

                /* JADX INFO: Access modifiers changed from: private */
                private static final int SAVE_LOG=1271;
                  private void shareSearchDiagnostic(){
                      try{
                          File file=SearchDiagnostics.export(this);
                          Uri uri=LogFileProvider.getUriForFile(this,file);
                          Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain")
                              .putExtra(Intent.EXTRA_STREAM,uri).putExtra(Intent.EXTRA_SUBJECT,"Batared 搜索诊断")
                              .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                          send.setClipData(ClipData.newUri(getContentResolver(),"Batared 搜索诊断",uri));
                          startActivity(Intent.createChooser(send,"分享搜索诊断"));
                      }catch(Exception e){Toast.makeText(this,"暂时无法分享搜索诊断",Toast.LENGTH_SHORT).show();}
                  }
                public void exportLog() {
                    ActionPanel panel=new ActionPanel(this,"导出运行日志","日志可能包含使用记录，请在分享前检查内容");
                    panel.row("保存到文件","选择保存位置，导出 TXT 文件",R.drawable.shell_download,false,false,()->{
                            Intent create=new Intent(Intent.ACTION_CREATE_DOCUMENT)
                                .addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain")
                                .putExtra(Intent.EXTRA_TITLE,"Batared-log-"+System.currentTimeMillis()+".txt");
                            try{startActivityForResult(create,SAVE_LOG);}
                            catch(ActivityNotFoundException e){
                                Toast.makeText(this,"没有可用的文件选择器，可选择分享日志",Toast.LENGTH_LONG).show();
                            }
                    });
                    panel.row("分享日志","使用系统分享菜单发送副本",R.drawable.n_share,false,false,()->writeLog(null));
                    panel.row("分享搜索诊断","仅包含加载数量与耗时，不含搜索词或账号信息",R.drawable.n_share,false,false,this::shareSearchDiagnostic);
                    panel.cancel();panel.show();
                }
                @Override protected void onActivityResult(int code,int result,Intent data){
                    super.onActivityResult(code,result,data);
                    if(code!=SAVE_LOG||result!=RESULT_OK)return;
                    Uri uri=data==null?null:data.getData();
                    if(uri!=null&&"content".equals(uri.getScheme()))writeLog(uri);
                    else Toast.makeText(this,"未取得可写文件，请重新选择位置",Toast.LENGTH_LONG).show();
                }
                private void writeLog(Uri dest){
                    new Thread(()->{
                        try{
                            AppLog.i("Settings","export requested");
                            File file=AppLog.createExportFile(this);
                            if(dest!=null){
                                try(java.io.InputStream in=new java.io.FileInputStream(file);
                                    OutputStream out=getContentResolver().openOutputStream(dest,"wt")){
                                    if(out==null)throw new java.io.IOException("无法写入选择的位置");
                                    byte[] buffer=new byte[16384];int n;
                                    while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
                                    out.flush();
                                }finally{file.delete();}
                            }
                            runOnUiThread(()->{
                                if(isFinishing()||isDestroyed())return;
                                if(dest!=null){Toast.makeText(this,"日志已保存",Toast.LENGTH_SHORT).show();return;}
                                Uri uri=LogFileProvider.getUriForFile(this,file);
                                Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain")
                                    .putExtra(Intent.EXTRA_STREAM,uri).putExtra(Intent.EXTRA_SUBJECT,"Batared 运行日志")
                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                send.setClipData(ClipData.newUri(getContentResolver(),"Batared 运行日志",uri));
                                try{startActivity(Intent.createChooser(send,"分享运行日志"));}
                                catch(Exception e){Toast.makeText(this,"无法分享，请选择保存到文件",Toast.LENGTH_LONG).show();}
                            });
                        }catch(Exception e){
                            AppLog.e("Settings","export failed",e);
                            runOnUiThread(()->Toast.makeText(getApplicationContext(),"导出失败，请检查存储空间和保存位置",Toast.LENGTH_LONG).show());
                        }
                    },"Batared-log-export").start();
                }

                /* 2.0.16：多账号 —— 每个账号独立保存 Cookie，切换后主界面重载，互不影响 */
                private String effectiveAccountId() {
                    String applied = AccountStore.getAppliedId(this);
                    if (applied != null && !applied.isEmpty()) {
                        return applied;
                    }
                    String cur = AccountStore.getCurrentId(this);
                    return cur == null ? "" : cur;
                }

                private String currentAccountName() {
                    AccountStore.Account a = AccountStore.find(
                            AccountStore.load(this), effectiveAccountId());
                    return a == null ? "未设置" : a.name;
                }

                private void refreshAccountSummary() {
                    if (this.accountSummaryView != null) {
                        this.accountSummaryView.setText(currentAccountName());
                    }
                }

                /* ---------- 2.0.18：账号相关弹窗统一成应用内卡片 ----------
                   原来用系统 AlertDialog（重命名 / 删除 / 长按操作），配色和设置页完全不是一套；
                   这里统一成圆角卡片 + 主题色按钮 + 深色模式跟随。 */
                private interface ConfirmAction {
                    boolean onConfirm();
                }

                private Dialog newCardDialog() {
                    Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);
                    return dialog;
                }

                private LinearLayout newDialogCard(int padTop, int padBottom) {
                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(padTop), dp(20), dp(padBottom));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));
                    return card;
                }

                private void showCardDialog(Dialog dialog, LinearLayout card) {
                    dialog.setContentView(card);
                    dialog.show(); ReadingSystemBars.dialog(dialog);
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(
                                getResources().getDisplayMetrics().widthPixels * 0.9f), -2);
                    }
                }

                private void addDialogDivider(LinearLayout parent) {
                    View divider = new View(this);
                    divider.setBackgroundColor(this.dividerColor);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(1));
                    lp.leftMargin = dp(14);
                    lp.rightMargin = dp(14);
                    parent.addView(divider, lp);
                }

                private void addDialogRow(LinearLayout parent, String label, int labelColor,
                                          final Runnable action) {
                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(0);
                    row.setGravity(16);
                    row.setMinimumHeight(dp(52));
                    row.setPadding(dp(14), 0, dp(14), 0);
                    row.setClickable(true);
                    row.setFocusable(true);
                    TextView label2 = new TextView(this);
                    label2.setText(label);
                    label2.setTextColor(labelColor);
                    label2.setTextSize(15.0f);
                    row.addView(label2, new LinearLayout.LayoutParams(0, -2, 1.0f));
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            Haptics.play(view.getContext(), Haptics.TAP);
                            if (action != null) {
                                action.run();
                            }
                        }
                    });
                    parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
                }

                private void addDialogButtons(LinearLayout parent, final Dialog dialog,
                                              String cancelText, String confirmText,
                                              int confirmColor, final ConfirmAction onConfirm) {
                    LinearLayout actions = new LinearLayout(this);
                    actions.setOrientation(0);
                    LinearLayout.LayoutParams actionsLp =
                            new LinearLayout.LayoutParams(-1, dp(44));
                    actionsLp.topMargin = dp(16);
                    parent.addView(actions, actionsLp);

                    Button cancel = new Button(this);
                    cancel.setText(cancelText);
                    cancel.setTextColor(this.secondaryText);
                    cancel.setTextSize(15.0f);
                    cancel.setAllCaps(false);
                    cancel.setStateListAnimator(null);
                    cancel.setBackground(roundedBackground(this.pageBackground, dp(22)));
                    cancel.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    actions.addView(cancel, new LinearLayout.LayoutParams(0, -1, 1.0f));

                    Button confirm = new Button(this);
                    confirm.setText(confirmText);
                    confirm.setTextColor(ThemeColor.onPrimary(confirmColor));
                    confirm.setTextSize(15.0f);
                    confirm.setAllCaps(false);
                    confirm.setStateListAnimator(null);
                    confirm.setBackground(roundedBackground(confirmColor, dp(22)));
                    confirm.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            if (onConfirm == null || onConfirm.onConfirm()) {
                                dialog.dismiss();
                            }
                        }
                    });
                    LinearLayout.LayoutParams confirmLp =
                            new LinearLayout.LayoutParams(0, -1, 1.0f);
                    confirmLp.leftMargin = dp(10);
                    actions.addView(confirm, confirmLp);
                }

                private TextView dialogAvatar(String name) {
                    TextView avatar = new TextView(this);
                    String initial = (name == null || name.isEmpty())
                            ? "账" : name.substring(0, 1);
                    avatar.setText(initial);
                    avatar.setTextColor(ThemeColor.onPrimary(this.brandColor));
                    avatar.setTextSize(17.0f);
                    avatar.setTypeface(null, 1);
                    avatar.setGravity(17);
                    GradientDrawable shape = new GradientDrawable();
                    shape.setShape(GradientDrawable.OVAL);
                    shape.setColor(this.brandColor);
                    avatar.setBackground(shape);
                    return avatar;
                }

                private int dangerColor() {
                    return this.darkMode ? Color.rgb(240, 122, 122) : Color.rgb(214, 58, 66);
                }

                private void showAccountsDialog() {
                    final Dialog dialog = newCardDialog();
                    LinearLayout root = newDialogCard(20, 16);

                    TextView title = new TextView(this);
                    title.setText("多账号");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    root.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("每个账号的登录状态互相独立。点一下切换，长按可改名或删除；切换后主界面会重新加载。");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    hint.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(-1, -2);
                    hintLp.topMargin = dp(4);
                    hintLp.bottomMargin = dp(14);
                    root.addView(hint, hintLp);

                    java.util.List<AccountStore.Account> accounts = AccountStore.load(this);
                    LinearLayout list = new LinearLayout(this);
                    list.setOrientation(1);
                    list.setBackground(roundedBackground(this.pageBackground, dp(14)));
                    for (final AccountStore.Account a : accounts) {
                        boolean isCurrent = a.id.equals(effectiveAccountId());
                        TextView value = addInfoRow(list, a.name, isCurrent ? "当前" : "切换", true,
                                new View.OnClickListener() {
                                    @Override // android.view.View.OnClickListener
                                    public void onClick(View view) {
                                        if (a.id.equals(effectiveAccountId())) {
                                            Toast.makeText(SettingsActivity.this,
                                                    "「" + a.name + "」已经是当前账号",
                                                    Toast.LENGTH_SHORT).show();
                                            return;
                                        }
                                        switchAccount(a.id, a.name);
                                        dialog.dismiss();
                                    }
                                });
                        View row = (View) value.getParent();
                        if (row != null) {
                            /* 当前账号：名字与右侧状态都用主题色标出来，一眼能看出在用哪个 */
                            if (isCurrent) {
                                if (row instanceof LinearLayout
                                        && ((LinearLayout) row).getChildCount() > 0) {
                                    View label = ((LinearLayout) row).getChildAt(0);
                                    if (label instanceof TextView) {
                                        ((TextView) label).setTextColor(this.brandColor);
                                    }
                                }
                                value.setTextColor(this.brandColor);
                            }
                            row.setOnLongClickListener(new View.OnLongClickListener() {
                                @Override // android.view.View.OnLongClickListener
                                public boolean onLongClick(View view) {
                                    Haptics.play(SettingsActivity.this, Haptics.TAP);
                                    dialog.dismiss();
                                    showAccountActions(a);
                                    return true;
                                }
                            });
                        }
                    }
                    /* 账号多了也不会把弹窗撑出屏幕：超过 4 个就限高滚动 */
                    ScrollView listScroll = new ScrollView(this);
                    listScroll.setVerticalScrollBarEnabled(false);
                    listScroll.addView(list, new FrameLayout.LayoutParams(-1, -2));
                    root.addView(listScroll, new LinearLayout.LayoutParams(
                            -1, accounts.size() > 4 ? dp(298) : -2));

                    Button addButton = new Button(this);
                    addButton.setText("添加新账号");
                    addButton.setTextColor(ThemeColor.onPrimary(this.brandColor));
                    addButton.setTextSize(15.0f);
                    addButton.setAllCaps(false);
                    addButton.setBackground(roundedBackground(this.brandColor, dp(23)));
                    addButton.setStateListAnimator(null);
                    LinearLayout.LayoutParams addLp = new LinearLayout.LayoutParams(-1, dp(46));
                    addLp.topMargin = dp(14);
                    addButton.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                            addAccount();
                        }
                    });
                    root.addView(addButton, addLp);

                    Button closeButton = new Button(this);
                    closeButton.setText("关闭");
                    closeButton.setTextColor(this.secondaryText);
                    closeButton.setTextSize(15.0f);
                    closeButton.setAllCaps(false);
                    closeButton.setBackground(roundedBackground(this.pageBackground, dp(23)));
                    closeButton.setStateListAnimator(null);
                    LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(-1, dp(46));
                    closeLp.topMargin = dp(8);
                    closeButton.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    root.addView(closeButton, closeLp);

                    showCardDialog(dialog, root);
                }

                private void switchAccount(String id, String name) {
                    java.util.List<AccountStore.Account> list = AccountStore.load(this);
                    /* 存的是真正在用的那个账号，连续切换也不会把 A 的 Cookie 写进 B */
                    AccountStore.capture(this, list, effectiveAccountId());
                    AccountStore.setCurrentId(this, id);
                    refreshAccountSummary();
                    AppLog.i("Account", "settings switch -> " + id);
                    Toast.makeText(this, "已切换到「" + name + "」，返回后自动重载",
                            Toast.LENGTH_LONG).show();
                }

                private void addAccount() {
                    java.util.List<AccountStore.Account> list = AccountStore.load(this);
                    AccountStore.capture(this, list, effectiveAccountId());
                    AccountStore.Account a = AccountStore.add(this, list, "账号 " + (list.size() + 1));
                    AccountStore.setCurrentId(this, a.id);
                    refreshAccountSummary();
                    AppLog.i("Account", "settings add -> " + a.id);
                    Toast.makeText(this, "已新建「" + a.name + "」，返回后自动重载，在页面里登录即可",
                            Toast.LENGTH_LONG).show();
                }

                /* 长按账号：应用内卡片，不再是系统列表弹窗 */
                private void showAccountActions(final AccountStore.Account a) {
                    final Dialog dialog = newCardDialog();
                    LinearLayout card = newDialogCard(18, 16);

                    LinearLayout header = new LinearLayout(this);
                    header.setOrientation(0);
                    header.setGravity(16);
                    header.addView(dialogAvatar(a.name),
                            new LinearLayout.LayoutParams(dp(44), dp(44)));

                    LinearLayout headText = new LinearLayout(this);
                    headText.setOrientation(1);
                    TextView nameView = new TextView(this);
                    nameView.setText(a.name);
                    nameView.setTextColor(this.primaryText);
                    nameView.setTextSize(16.0f);
                    nameView.setTypeface(null, 1);
                    nameView.setMaxLines(1);
                    nameView.setEllipsize(TextUtils.TruncateAt.END);
                    headText.addView(nameView, new LinearLayout.LayoutParams(-1, -2));

                    TextView subView = new TextView(this);
                    subView.setText(a.id.equals(effectiveAccountId())
                            ? "当前账号 · 选择要执行的操作" : "选择要执行的操作");
                    subView.setTextColor(this.secondaryText);
                    subView.setTextSize(12.0f);
                    LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-1, -2);
                    subLp.topMargin = dp(3);
                    headText.addView(subView, subLp);

                    LinearLayout.LayoutParams headTextLp =
                            new LinearLayout.LayoutParams(0, -2, 1.0f);
                    headTextLp.leftMargin = dp(12);
                    header.addView(headText, headTextLp);
                    card.addView(header, new LinearLayout.LayoutParams(-1, -2));

                    LinearLayout group = new LinearLayout(this);
                    group.setOrientation(1);
                    group.setBackground(roundedBackground(this.pageBackground, dp(14)));
                    LinearLayout.LayoutParams groupLp = new LinearLayout.LayoutParams(-1, -2);
                    groupLp.topMargin = dp(16);
                    card.addView(group, groupLp);

                    addDialogRow(group, "重命名", this.primaryText, new Runnable() {
                        @Override // java.lang.Runnable
                        public void run() {
                            dialog.dismiss();
                            renameAccount(a);
                        }
                    });
                    addDialogDivider(group);
                    addDialogRow(group, "删除账号", dangerColor(), new Runnable() {
                        @Override // java.lang.Runnable
                        public void run() {
                            dialog.dismiss();
                            deleteAccount(a);
                        }
                    });

                    Button cancel = new Button(this);
                    cancel.setText("取消");
                    cancel.setTextColor(this.secondaryText);
                    cancel.setTextSize(15.0f);
                    cancel.setAllCaps(false);
                    cancel.setStateListAnimator(null);
                    cancel.setBackground(roundedBackground(this.pageBackground, dp(22)));
                    cancel.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    LinearLayout.LayoutParams cancelLp =
                            new LinearLayout.LayoutParams(-1, dp(44));
                    cancelLp.topMargin = dp(16);
                    card.addView(cancel, cancelLp);

                    showCardDialog(dialog, card);
                }

                private void renameAccount(final AccountStore.Account a) {
                    final Dialog dialog = newCardDialog();
                    LinearLayout card = newDialogCard(20, 16);

                    TextView title = new TextView(this);
                    title.setText("重命名账号");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(18.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("只改这台手机上的显示名称，不影响账号本身");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(-1, -2);
                    hintLp.topMargin = dp(4);
                    card.addView(hint, hintLp);

                    final EditText input = new EditText(this);
                    input.setText(a.name);
                    input.setSingleLine(true);
                    input.setSelection(a.name.length());
                    input.setTextColor(this.primaryText);
                    input.setHint("账号名称");
                    input.setHintTextColor(this.secondaryText);
                    input.setTextSize(15.0f);
                    input.setBackground(roundedBackground(this.pageBackground, dp(12)));
                    input.setPadding(dp(14), dp(12), dp(14), dp(12));
                    LinearLayout.LayoutParams inputLp = new LinearLayout.LayoutParams(-1, -2);
                    inputLp.topMargin = dp(14);
                    card.addView(input, inputLp);

                    addDialogButtons(card, dialog, "取消", "保存", this.brandColor,
                            new ConfirmAction() {
                                @Override // com.codex.xhsweb.SettingsActivity.ConfirmAction
                                public boolean onConfirm() {
                                    String name = input.getText().toString().trim();
                                    if (name.isEmpty()) {
                                        Toast.makeText(SettingsActivity.this, "名称不能为空",
                                                Toast.LENGTH_SHORT).show();
                                        return false;
                                    }
                                    AccountStore.rename(SettingsActivity.this,
                                            AccountStore.load(SettingsActivity.this), a.id, name);
                                    refreshAccountSummary();
                                    Toast.makeText(SettingsActivity.this, "已改名为「" + name + "」",
                                            Toast.LENGTH_SHORT).show();
                                    return true;
                                }
                            });

                    showCardDialog(dialog, card);
                }

                private void showClearCacheDialog() {
                    Dialog dialog = newCardDialog();
                    LinearLayout card = newDialogCard(20, 16);
                    TextView title = new TextView(this);
                    title.setText("清理缓存");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(18.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView message = new TextView(this);
                    message.setText("清理图片和网页资源缓存后，部分内容需要重新加载。登录状态、草稿、下载文件和设置都会保留。");
                    message.setTextColor(this.secondaryText);
                    message.setTextSize(13.5f);
                    message.setLineSpacing(dp(3), 1.0f);
                    LinearLayout.LayoutParams messageLp = new LinearLayout.LayoutParams(-1, -2);
                    messageLp.topMargin = dp(8);
                    card.addView(message, messageLp);

                    addDialogButtons(card, dialog, "取消", "清理缓存", this.brandColor, () -> {
                        MainActivity host = MainActivity.peek();
                        if (host != null && host.clearCachesFromSettings()) {
                            toast("已清理图片和网页缓存");
                        } else {
                            toast("清理未完成，请返回首页后重试");
                        }
                        return true;
                    });
                    showCardDialog(dialog, card);
                }

                private void deleteAccount(final AccountStore.Account a) {
                    final boolean wasEffective = a.id.equals(effectiveAccountId());
                    final Dialog dialog = newCardDialog();
                    LinearLayout card = newDialogCard(20, 16);

                    TextView title = new TextView(this);
                    title.setText("删除账号");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(18.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView message = new TextView(this);
                    message.setText("删除「" + a.name + "」后，它的 Cookie 和登录状态会一起清除，无法恢复。");
                    message.setTextColor(this.secondaryText);
                    message.setTextSize(13.5f);
                    message.setLineSpacing(dp(3), 1.0f);
                    LinearLayout.LayoutParams messageLp = new LinearLayout.LayoutParams(-1, -2);
                    messageLp.topMargin = dp(8);
                    card.addView(message, messageLp);

                    addDialogButtons(card, dialog, "取消", "删除", dangerColor(),
                            new ConfirmAction() {
                                @Override // com.codex.xhsweb.SettingsActivity.ConfirmAction
                                public boolean onConfirm() {
                                    AccountStore.remove(SettingsActivity.this,
                                            AccountStore.load(SettingsActivity.this), a.id);
                                    java.util.List<AccountStore.Account> list =
                                            AccountStore.load(SettingsActivity.this);
                                    if (list.isEmpty()) {
                                        AccountStore.Account first = AccountStore.add(
                                                SettingsActivity.this, list, "账号 1");
                                        AccountStore.setCurrentId(SettingsActivity.this, first.id);
                                        /* 清空 applied，回到主界面强制按新账号重载 */
                                        AccountStore.setAppliedId(SettingsActivity.this, "");
                                    } else if (wasEffective || a.id.equals(
                                            AccountStore.getCurrentId(SettingsActivity.this))) {
                                        AccountStore.setCurrentId(SettingsActivity.this, list.get(0).id);
                                    }
                                    refreshAccountSummary();
                                    Toast.makeText(SettingsActivity.this, "已删除「" + a.name + "」",
                                            Toast.LENGTH_SHORT).show();
                                    return true;
                                }
                            });

                    showCardDialog(dialog, card);
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 671 */       public void showFloatingBallSettingsDialog() {
/* 672 */           final Dialog dialog = new Dialog(this);
/* 673 */           dialog.requestWindowFeature(1);
/* 674 */           dialog.setCancelable(true);
/* 675 */           dialog.setCanceledOnTouchOutside(true);
/* 677 */           LinearLayout linearLayout = new LinearLayout(this);
/* 678 */           linearLayout.setOrientation(1);
/* 679 */           linearLayout.setPadding(dp(20), dp(20), dp(20), dp(16));
/* 679 */           linearLayout.setBackground(roundedBackground(this.pageBackground, dp(20)));
/* 682 */           TextView textView = new TextView(this);
/* 683 */           textView.setText("悬浮球设置");
/* 684 */           textView.setTextColor(this.primaryText);
/* 685 */           textView.setTextSize(19.0f);
/* 673 */           textView.setTypeface(null, 1);
/* 687 */           linearLayout.addView(textView, new LinearLayout.LayoutParams(-1, -2));
/* 691 */           TextView textView2 = new TextView(this);
/* 692 */           textView2.setText("三个悬浮球各自开关；默认都可拖动、点击都有反馈");
/* 693 */           textView2.setTextColor(this.secondaryText);
/* 694 */           textView2.setTextSize(12.0f);
/* 695 */           LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
/* 699 */           layoutParams.topMargin = dp(4);
/* 700 */           layoutParams.bottomMargin = dp(12);
/* 701 */           linearLayout.addView(textView2, layoutParams);
/* 703 */           LinearLayout linearLayout2 = new LinearLayout(this);
/* 704 */           linearLayout2.setOrientation(1);
/* 705 */           linearLayout2.setBackground(roundedBackground(this.cardBackground, dp(14)));
/* 707 */           addSwitchRow(linearLayout2, "显示下载悬浮球", "默认关闭；开启后进入笔记页显示", AppSettings.isFloatingBallEnabled(this), new CompoundButton.OnCheckedChangeListener() { // from class: com.codex.xhsweb.SettingsActivity.11
                        @Override // android.widget.CompoundButton.OnCheckedChangeListener
/* 715 */               public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                            String str;
/* 716 */                   AppSettings.setFloatingBallEnabled(SettingsActivity.this, z);
/* 718 */                   SettingsActivity settingsActivity = SettingsActivity.this;
/* 720 */                   if (z) {
/* 721 */                       str = "已开启，进入笔记页后显示";
                            } else {
/* 722 */                       str = "已关闭下载悬浮球\n可点击设置悬浮球或长按底栏「我的」进入设置";
                            }
/* 724 */                   Toast.makeText(settingsActivity, str, !z ? 1 : 0).show();
                        }
                    });
/* 740 */           addSwitchRow(linearLayout2, "显示设置悬浮球", "默认关闭，也可从工具箱或长按底栏「我的」进入设置", AppSettings.isSettingsBallEnabled(this), new CompoundButton.OnCheckedChangeListener() { // from class: com.codex.xhsweb.SettingsActivity.13
                        @Override // android.widget.CompoundButton.OnCheckedChangeListener
/* 748 */               public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                            String str;
/* 749 */                   AppSettings.setSettingsBallEnabled(SettingsActivity.this, z);
/* 751 */                   SettingsActivity settingsActivity = SettingsActivity.this;
/* 753 */                   if (z) {
/* 754 */                       str = "已显示设置悬浮球";
                            } else {
/* 755 */                       str = "已关闭设置悬浮球\n长按底栏「我的」可再次进入设置";
                            }
/* 757 */                   Toast.makeText(settingsActivity, str, !z ? 1 : 0).show();
                        }
                    });
                    /* 2.0.17：通知球独立开关，不受下载球 / 设置球开关影响 */
                    addSwitchRow(linearLayout2, "显示消息通知球",
                            "消息页右下角的通知球，与其它悬浮球互不影响",
                            AppSettings.isNotificationBallEnabled(this),
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                                    AppSettings.setNotificationBallEnabled(SettingsActivity.this, z);
                                    Toast.makeText(SettingsActivity.this,
                                            z ? "已显示消息通知球" : "已关闭消息通知球",
                                            Toast.LENGTH_SHORT).show();
                                }
                            });
/* 773 */                    /* 2.1.7：长按设置球跳哪儿，默认笔记工具，可改成多账号 */
                    this.ballLongPressSummaryView = addInfoRow(linearLayout2,
                            "长按设置球打开", ballLongPressName(), true,
                            new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    SettingsActivity.this.showBallLongPressDialog();
                                }
                            });
           linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
/* 777 */           Button button = new Button(this);
/* 778 */           button.setText("关闭");
/* 779 */           button.setTextColor(ThemeColor.onPrimary(this.brandColor));
/* 780 */           button.setTextSize(15.0f);
/* 781 */           button.setAllCaps(false);
/* 782 */           button.setBackground(roundedBackground(this.brandColor, dp(23)));
/* 783 */           button.setStateListAnimator(null);
/* 784 */           LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(46));
/* 787 */           layoutParams2.topMargin = dp(12);
/* 788 */           button.setOnClickListener(new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.15
                        @Override // android.view.View.OnClickListener
/* 790 */               public void onClick(View view) {
/* 791 */                   dialog.dismiss();
                        }
                    });
/* 794 */           linearLayout.addView(button, layoutParams2);
/* 796 */           dialog.setContentView(linearLayout);
/* 797 */           dialog.show(); ReadingSystemBars.dialog(dialog);
/* 798 */           Window window = dialog.getWindow();
/* 799 */           if (window != null) {
/* 800 */               window.setBackgroundDrawable(new ColorDrawable(0));
/* 801 */               window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.9f), -2);
                    }
                }

                /* JADX INFO: Access modifiers changed from: private */
                /* 1.6.11 底栏设置：直播 / 点点 / 消息 可关闭、可排序（首页与主页固定） */
                private java.util.List<String> parseBottomBarOrder(String config) {
                    java.util.ArrayList<String> order = new java.util.ArrayList<>();
                    for (String token : config.split(",")) {
                        String[] parts = token.split(":");
                        if (parts.length == 2) {
                            order.add(parts[0]);
                        }
                    }
                    return order;
                }

                private java.util.Map<String, Boolean> parseBottomBarFlags(String config) {
                    java.util.HashMap<String, Boolean> flags = new java.util.HashMap<>();
                    for (String token : config.split(",")) {
                        String[] parts = token.split(":");
                        if (parts.length == 2) {
                            flags.put(parts[0], Boolean.valueOf("1".equals(parts[1])));
                        }
                    }
                    return flags;
                }

                private String bottomBarTabLabel(String key) {
                    if (AppSettings.TAB_DISCOVER.equals(key)) {
                        return "发现";
                    }
                    if (AppSettings.TAB_LIVE.equals(key)) {
                        return "直播";
                    }
                    if (AppSettings.TAB_PUBLISH.equals(key)) {
                        return "点点";
                    }
                    if (AppSettings.TAB_MESSAGES.equals(key)) {
                        return "消息";
                    }
                    return key;
                }

                private String bottomBarSummary() {
                    String config = AppSettings.getBottomBarConfig(this);
                    java.util.List<String> order = parseBottomBarOrder(config);
                    java.util.Map<String, Boolean> flags = parseBottomBarFlags(config);
                    StringBuilder builder = new StringBuilder();
                    for (String key : order) {
                        Boolean enabled = flags.get(key);
                        if (enabled != null && enabled.booleanValue()) {
                            if (builder.length() > 0) {
                                builder.append(" · ");
                            }
                            builder.append(bottomBarTabLabel(key));
                        }
                    }
                    if (builder.length() == 0) {
                        builder.append("首页和我的");
                    }
                    /* 2.2.0：高度不是默认时一并显示，免得用户忘了调过 */
                    int height = AppSettings.getBottomBarHeight(this);
                    if (height != AppSettings.DEFAULT_BOTTOM_BAR_HEIGHT) {
                        builder.append(" · 高度 ").append(height);
                    }
                    /* 3.0.40：非默认底栏样式一并显示 */
                    int barStyle = AppSettings.getBottomBarStyle(this);
                    if (barStyle == AppSettings.BOTTOM_BAR_STYLE_FLOATING) {
                        builder.append(" · 悬浮毛玻璃 · 模糊 ")
                                .append(AppSettings.getBottomBarBlur(this)).append("dp · 透明 ")
                                .append(AppSettings.getBottomBarTransparency(this)).append("%");
                    }
                    return builder.toString();
                }

                private String topBarSummary() {
                    if (!AppSettings.isTopBarFloating(this)) {
                        return "经典顶栏";
                    }
                    return "悬浮毛玻璃 · 模糊 " + AppSettings.getTopBarBlur(this)
                            + "dp · 透明 " + AppSettings.getTopBarTransparency(this) + "%";
                }

                private String barsSummary() {
                    return bottomBarSummary() + " · 顶栏"
                            + (AppSettings.isTopBarFloating(this) ? "悬浮毛玻璃" : "经典");
                }

                private void saveBottomBarConfig(java.util.List<String> order,
                        java.util.Map<String, Boolean> flags) {
                    StringBuilder builder = new StringBuilder();
                    for (String key : order) {
                        if (builder.length() > 0) {
                            builder.append(',');
                        }
                        Boolean enabled = flags.get(key);
                        builder.append(key).append(':')
                                .append(enabled != null && enabled.booleanValue() ? '1' : '0');
                    }
                    AppSettings.setBottomBarConfig(this, builder.toString());
                    if (this.bottomBarSummaryView != null) {
                        this.bottomBarSummaryView.setText(barsSummary());
                    }
                }

                private TextView createArrowButton(String symbol, boolean enabled) {
                    TextView textView = new TextView(this);
                    textView.setText(symbol);
                    textView.setTextSize(15.0f);
                    textView.setGravity(17);
                    textView.setTextColor(this.primaryText);
                    textView.setAlpha(enabled ? 1.0f : 0.3f);
                    textView.setClickable(enabled);
                    textView.setFocusable(enabled);
                    textView.setBackground(roundedBackground(
                            this.darkMode ? Color.rgb(48, 48, 48) : Color.rgb(238, 238, 238), dp(9)));
                    return textView;
                }

                private void renderBottomBarRows(final LinearLayout container,
                        final java.util.List<String> order,
                        final java.util.Map<String, Boolean> flags) {
                    container.removeAllViews();
                    for (int i = 0; i < order.size(); i++) {
                        final int index = i;
                        final String key = order.get(i);
                        if (container.getChildCount() > 0) {
                            View divider = new View(this);
                            divider.setBackgroundColor(this.dividerColor);
                            LinearLayout.LayoutParams dividerParams =
                                    new LinearLayout.LayoutParams(-1, dp(1));
                            dividerParams.leftMargin = dp(16);
                            dividerParams.rightMargin = dp(16);
                            container.addView(divider, dividerParams);
                        }
                        LinearLayout row = new LinearLayout(this);
                        row.setOrientation(0);
                        row.setGravity(16);
                        row.setMinimumHeight(dp(56));
                        row.setPadding(dp(16), dp(4), dp(10), dp(4));

                        TextView label = new TextView(this);
                        label.setText(bottomBarTabLabel(key));
                        label.setTextColor(this.primaryText);
                        label.setTextSize(15.0f);
                        row.addView(label, new LinearLayout.LayoutParams(0, -2, 1.0f));

                        TextView up = createArrowButton("↑", index > 0);
                        up.setContentDescription(bottomBarTabLabel(key) + " 上移");
                        LinearLayout.LayoutParams upParams =
                                new LinearLayout.LayoutParams(dp(30), dp(30));
                        upParams.rightMargin = dp(6);
                        up.setOnClickListener(new View.OnClickListener() {
                            @Override // android.view.View.OnClickListener
                            public void onClick(View view) {
                                if (index <= 0) {
                                    return;
                                }
                                java.util.Collections.swap(order, index, index - 1);
                                saveBottomBarConfig(order, flags);
                                renderBottomBarRows(container, order, flags);
                            }
                        });
                        row.addView(up, upParams);

                        TextView down = createArrowButton("↓", index < order.size() - 1);
                        down.setContentDescription(bottomBarTabLabel(key) + " 下移");
                        LinearLayout.LayoutParams downParams =
                                new LinearLayout.LayoutParams(dp(30), dp(30));
                        downParams.rightMargin = dp(10);
                        down.setOnClickListener(new View.OnClickListener() {
                            @Override // android.view.View.OnClickListener
                            public void onClick(View view) {
                                if (index >= order.size() - 1) {
                                    return;
                                }
                                java.util.Collections.swap(order, index, index + 1);
                                saveBottomBarConfig(order, flags);
                                renderBottomBarRows(container, order, flags);
                            }
                        });
                        row.addView(down, downParams);

                        Switch switchView = new Switch(this);
                        Boolean enabled = flags.get(key);
                        switchView.setChecked(enabled == null || enabled.booleanValue());
                        int[][] states = {new int[]{android.R.attr.state_checked}, new int[0]};
                        switchView.setThumbTintList(new ColorStateList(states,
                                new int[]{this.brandColor, Color.rgb(185, 185, 185)}));
                        switchView.setTrackTintList(new ColorStateList(states,
                                new int[]{ThemeColor.withAlpha(this.brandColor, 80), Color.argb(55, 140, 140, 140)}));
                        switchView.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                            @Override // android.widget.CompoundButton.OnCheckedChangeListener
                            public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                                flags.put(key, Boolean.valueOf(z));
                                saveBottomBarConfig(order, flags);
                            }
                        });
                        row.addView(switchView, new LinearLayout.LayoutParams(-2, -2));

                        container.addView(row, new LinearLayout.LayoutParams(-1, -2));
                    }
                }

                /**
                 * 2.0.5：自定义主题色。三条滑杆调 RGB，右侧色号可直接输入或粘贴（#RRGGBB）。
                 * 「应用」按钮实时用当前颜色填充，还没点下去就能看到最终效果。
                 */
                public void showCustomColorDialog() {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    final int start = this.brandColor;
                    final int[] rgb = {Color.red(start), Color.green(start), Color.blue(start)};
                    /* 滑杆 / 色号互相回写时用它挡回环，避免「改 A 触发 B 又改 A」死循环 */
                    final boolean[] syncing = {false};
                    final Runnable[] refresh = new Runnable[1];

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(12));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView title = new TextView(this);
                    title.setText("自定义颜色");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("拖滑杆调 RGB，也可以直接改右侧色号（#RRGGBB）。"
                            + "应用后底栏和设置页一起换。");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    hint.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(6);
                    hintParams.bottomMargin = dp(14);
                    card.addView(hint, hintParams);

                    /* 预览色块 + 色号输入 */
                    LinearLayout previewRow = new LinearLayout(this);
                    previewRow.setOrientation(0);
                    previewRow.setGravity(16);

                    final TextView swatch = new TextView(this);
                    previewRow.addView(swatch, new LinearLayout.LayoutParams(dp(56), dp(56)));

                    final EditText hexInput = new EditText(this);
                    hexInput.setText(ThemeColor.toHex(start));
                    hexInput.setSingleLine(true);
                    hexInput.setGravity(Gravity.CENTER);
                    hexInput.setTypeface(Typeface.MONOSPACE);
                    hexInput.setTextSize(16.0f);
                    hexInput.setTextColor(this.primaryText);
                    hexInput.setHint("#RRGGBB");
                    hexInput.setHintTextColor(this.secondaryText);
                    hexInput.setInputType(InputType.TYPE_CLASS_TEXT
                            | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                            | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
                    hexInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
                    hexInput.setBackground(roundedBackground(
                            ThemeColor.withAlpha(this.brandColor, 22), dp(10)));
                    hexInput.setPadding(dp(12), dp(8), dp(12), dp(8));
                    LinearLayout.LayoutParams hexParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
                    hexParams.leftMargin = dp(14);
                    previewRow.addView(hexInput, hexParams);
                    LinearLayout.LayoutParams previewParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    previewParams.bottomMargin = dp(8);
                    card.addView(previewRow, previewParams);

                    final SeekBar[] bars = new SeekBar[3];
                    final TextView[] values = new TextView[3];
                    final int[] channelColors = {
                            Color.rgb(229, 57, 53), Color.rgb(67, 160, 71), Color.rgb(30, 136, 229)
                    };
                    final String[] labels = {"R", "G", "B"};

                    for (int i = 0; i < 3; i++) {
                        LinearLayout row = new LinearLayout(this);
                        row.setOrientation(0);
                        row.setGravity(16);

                        TextView label = new TextView(this);
                        label.setText(labels[i]);
                        label.setTextColor(channelColors[i]);
                        label.setTextSize(13.0f);
                        label.setTypeface(null, 1);
                        label.setGravity(Gravity.CENTER);
                        row.addView(label, new LinearLayout.LayoutParams(dp(20), -2));

                        SeekBar bar = new SeekBar(this);
                        bar.setMax(255);
                        bar.setProgress(rgb[i]);
                        /* 轨道和滑块用对应通道的颜色，拖的时候一眼看出在调哪条 */
                        ColorStateList tint = ColorStateList.valueOf(channelColors[i]);
                        bar.setProgressTintList(tint);
                        bar.setThumbTintList(tint);
                        row.addView(bar, new LinearLayout.LayoutParams(0, -2, 1.0f));

                        TextView value = new TextView(this);
                        value.setText(String.valueOf(rgb[i]));
                        value.setTextColor(this.secondaryText);
                        value.setTextSize(12.0f);
                        value.setTypeface(Typeface.MONOSPACE);
                        value.setGravity(Gravity.END);
                        value.setMinWidth(dp(32));
                        row.addView(value, new LinearLayout.LayoutParams(-2, -2));

                        card.addView(row, new LinearLayout.LayoutParams(-1, -2));
                        bars[i] = bar;
                        values[i] = value;

                        final int index = i;
                        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                            @Override // android.widget.SeekBar.OnSeekBarChangeListener
                            public void onProgressChanged(SeekBar seekBar, int progress,
                                                          boolean fromUser) {
                                if (syncing[0]) {
                                    return;
                                }
                                rgb[index] = progress;
                                syncing[0] = true;
                                String hex = ThemeColor.toHex(
                                        Color.rgb(rgb[0], rgb[1], rgb[2]));
                                hexInput.setText(hex);
                                hexInput.setSelection(hex.length());
                                syncing[0] = false;
                                refresh[0].run();
                            }

                            @Override // android.widget.SeekBar.OnSeekBarChangeListener
                            public void onStartTrackingTouch(SeekBar seekBar) {
                            }

                            @Override // android.widget.SeekBar.OnSeekBarChangeListener
                            public void onStopTrackingTouch(SeekBar seekBar) {
                            }
                        });
                    }

                    /* 取消 / 应用 */
                    LinearLayout buttonRow = new LinearLayout(this);
                    buttonRow.setOrientation(0);
                    buttonRow.setGravity(Gravity.CENTER_VERTICAL);
                    LinearLayout.LayoutParams buttonRowParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    buttonRowParams.topMargin = dp(18);

                    TextView cancel = new TextView(this);
                    cancel.setText("取消");
                    cancel.setTextColor(this.secondaryText);
                    cancel.setTextSize(15.0f);
                    cancel.setGravity(Gravity.CENTER);
                    cancel.setPadding(dp(16), dp(12), dp(16), dp(12));
                    cancel.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                            /* 面板里先点了预设色、又来这里点取消：颜色其实已经写进去了，
                               页面配色还是旧的，补一次重建（没换过色就不动，保住滚动位置） */
                            if (SettingsActivity.this.brandColor != brandColorAtBuild) {
                                rebuildPage();
                            }
                        }
                    });
                    buttonRow.addView(cancel, new LinearLayout.LayoutParams(0, -2, 1.0f));

                    final TextView apply = new TextView(this);
                    apply.setText("应用");
                    apply.setTextSize(15.0f);
                    apply.setTypeface(null, 1);
                    apply.setGravity(Gravity.CENTER);
                    apply.setPadding(dp(16), dp(12), dp(16), dp(12));
                    apply.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            int picked = Color.rgb(rgb[0], rgb[1], rgb[2]);
                            dialog.dismiss();
                            if (picked == SettingsActivity.this.brandColor) {
                                return;
                            }
                            ThemeColor.setPrimary(SettingsActivity.this, picked);
                            recreate();
                        }
                    });
                    buttonRow.addView(apply, new LinearLayout.LayoutParams(0, -2, 1.0f));
                    card.addView(buttonRow, buttonRowParams);

                    refresh[0] = new Runnable() {
                        @Override // java.lang.Runnable
                        public void run() {
                            int current = Color.rgb(rgb[0], rgb[1], rgb[2]);
                            GradientDrawable shape = new GradientDrawable();
                            shape.setShape(GradientDrawable.OVAL);
                            shape.setColor(current);
                            shape.setStroke(dp(2), Color.argb(38, 0, 0, 0));
                            swatch.setBackground(shape);
                            for (int i = 0; i < 3; i++) {
                                values[i].setText(String.valueOf(rgb[i]));
                            }
                            apply.setBackground(roundedBackground(current, dp(22)));
                            apply.setTextColor(ThemeColor.onPrimary(current));
                        }
                    };
                    refresh[0].run();

                    hexInput.addTextChangedListener(new TextWatcher() {
                        @Override // android.text.TextWatcher
                        public void beforeTextChanged(CharSequence s, int start1, int count, int after) {
                        }

                        @Override // android.text.TextWatcher
                        public void onTextChanged(CharSequence s, int start1, int before, int count) {
                        }

                        @Override // android.text.TextWatcher
                        public void afterTextChanged(Editable editable) {
                            if (syncing[0]) {
                                return;
                            }
                            int parsed = parseHexColor(editable.toString());
                            if (parsed < 0) {
                                return;
                            }
                            rgb[0] = Color.red(parsed);
                            rgb[1] = Color.green(parsed);
                            rgb[2] = Color.blue(parsed);
                            syncing[0] = true;
                            bars[0].setProgress(rgb[0]);
                            bars[1].setProgress(rgb[1]);
                            bars[2].setProgress(rgb[2]);
                            syncing[0] = false;
                            refresh[0].run();
                        }
                    });

                    dialog.setContentView(card);
                    dialog.show(); ReadingSystemBars.dialog(dialog);
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.88f), -2);
                    }
                }

                /* "#1E9BD7" / "1e9bd7" 都认；不是 6 位十六进制就返回 -1，让调用方保持原值 */
                private int parseHexColor(String raw) {
                    if (raw == null) {
                        return -1;
                    }
                    String text = raw.trim();
                    if (text.startsWith("#")) {
                        text = text.substring(1);
                    }
                    if (text.length() != 6) {
                        return -1;
                    }
                    try {
                        return 0xFF000000 | Integer.parseInt(text, 16);
                    } catch (NumberFormatException e) {
                        return -1;
                    }
                }

                public void showBottomBarSettingsDialog() {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    android.widget.ScrollView dialogScroll = new android.widget.ScrollView(this);
                    dialogScroll.setBackground(roundedBackground(this.pageBackground, dp(20)));
                    dialogScroll.setVerticalScrollBarEnabled(false);
                    final LinearLayout rootLayout = new LinearLayout(this);
                    rootLayout.setOrientation(1);
                    rootLayout.setPadding(dp(20), dp(18), dp(20), dp(16));

                    TextView title = new TextView(this);
                    title.setText("顶栏与底栏");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    rootLayout.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("所有改动即时保存，回到首页即可看到效果。");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(4);
                    rootLayout.addView(hint, hintParams);

                    /* 统一的卡片间距：先收集，最后一次性写入上边距 */
                    final java.util.List<LinearLayout> cards = new java.util.ArrayList<>();

                    /* ── 底栏 ── */
                    TextView bottomHeading = new TextView(this);
                    bottomHeading.setText("底栏");
                    bottomHeading.setTextColor(this.primaryText);
                    bottomHeading.setTextSize(13.0f);
                    bottomHeading.setTypeface(null, 1);
                    LinearLayout.LayoutParams bottomHeadingParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    bottomHeadingParams.topMargin = dp(14);
                    bottomHeadingParams.bottomMargin = dp(2);
                    rootLayout.addView(bottomHeading, bottomHeadingParams);

                    /* 样式：只保留经典下划线与悬浮毛玻璃，两项并排 */
                    LinearLayout styleCard = new LinearLayout(this);
                    styleCard.setOrientation(1);
                    styleCard.setPadding(dp(14), dp(10), dp(14), dp(12));
                    styleCard.setBackground(roundedBackground(this.cardBackground, dp(14)));
                    TextView styleName = new TextView(this);
                    styleName.setText("样式");
                    styleName.setTextColor(this.primaryText);
                    styleName.setTextSize(14.0f);
                    styleCard.addView(styleName, new LinearLayout.LayoutParams(-1, -2));
                    TextView styleDesc = new TextView(this);
                    styleDesc.setText("经典下划线：底栏贴合屏幕底部，选中栏目上方显示细线。悬浮毛玻璃：底栏悬浮在内容之上，背景透明，实时高斯模糊背后的画面。");
                    styleDesc.setTextColor(this.secondaryText);
                    styleDesc.setTextSize(11.0f);
                    styleDesc.setLineSpacing(dp(1), 1.0f);
                    LinearLayout.LayoutParams styleDescParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    styleDescParams.topMargin = dp(1);
                    styleDescParams.bottomMargin = dp(8);
                    styleCard.addView(styleDesc, styleDescParams);

                    LinearLayout styleChoices = new LinearLayout(this);
                    styleChoices.setOrientation(0);
                    final int styleCount = AppSettings.BOTTOM_BAR_STYLES.length;
                    final TextView[] styleButtons = new TextView[styleCount];
                    final Runnable paintStyle = new Runnable() {
                        @Override // java.lang.Runnable
                        public void run() {
                            int picked = AppSettings.getBottomBarStyle(SettingsActivity.this);
                            for (int k = 0; k < styleButtons.length; k++) {
                                boolean on = AppSettings.BOTTOM_BAR_STYLE_VALUES[k] == picked;
                                TextView choice = styleButtons[k];
                                choice.setSelected(on);
                                choice.setTextColor(on ? brandColor : secondaryText);
                                choice.setTypeface(null, on ? 1 : 0);
                                int background = on
                                        ? ThemeColor.softColor(brandColor, darkMode)
                                        : (darkMode ? Color.rgb(48, 48, 48) : Color.rgb(238, 238, 238));
                                choice.setBackground(roundedBackground(background, dp(20)));
                            }
                        }
                    };
                    for (int s = 0; s < styleCount; s++) {
                        final int styleIndex = s;
                        TextView choice = new TextView(this);
                        choice.setText(AppSettings.BOTTOM_BAR_STYLES[s]);
                        choice.setTextSize(13.0f);
                        choice.setGravity(17);
                        choice.setPadding(dp(8), dp(9), dp(8), dp(9));
                        LinearLayout.LayoutParams choiceParams =
                                new LinearLayout.LayoutParams(0, -2, 1.0f);
                        if (s > 0) {
                            choiceParams.leftMargin = dp(8);
                        }
                        choice.setOnClickListener(new View.OnClickListener() {
                            @Override // android.view.View.OnClickListener
                            public void onClick(View view) {
                                Haptics.play(view.getContext(), Haptics.TAP);
                                AppSettings.setBottomBarStyle(SettingsActivity.this,
                                        AppSettings.BOTTOM_BAR_STYLE_VALUES[styleIndex]);
                                paintStyle.run();
                                if (bottomBarSummaryView != null) {
                                    bottomBarSummaryView.setText(barsSummary());
                                }
                            }
                        });
                        styleButtons[s] = choice;
                        styleChoices.addView(choice, choiceParams);
                    }
                    paintStyle.run();
                    styleCard.addView(styleChoices, new LinearLayout.LayoutParams(-1, -2));
                    rootLayout.addView(styleCard, new LinearLayout.LayoutParams(-1, -2));
                    cards.add(styleCard);

                    /* 悬浮毛玻璃外观：底栏与选中胶囊的模糊、透明度放在同一张卡片 */
                    LinearLayout glassCard = new LinearLayout(this);
                    glassCard.setOrientation(1);
                    glassCard.setPadding(dp(14), dp(10), dp(14), dp(6));
                    glassCard.setBackground(roundedBackground(this.cardBackground, dp(14)));
                    TextView glassName = new TextView(this);
                    glassName.setText("悬浮毛玻璃外观");
                    glassName.setTextColor(this.primaryText);
                    glassName.setTextSize(14.0f);
                    glassCard.addView(glassName, new LinearLayout.LayoutParams(-1, -2));
                    TextView glassDesc = new TextView(this);
                    glassDesc.setText("仅「悬浮毛玻璃」样式生效。模糊 0 为关闭模糊；透明度 100% 时完全透明，只显示模糊后的画面。选中胶囊可以单独设置。");
                    glassDesc.setTextColor(this.secondaryText);
                    glassDesc.setTextSize(11.0f);
                    glassDesc.setLineSpacing(dp(1), 1.0f);
                    LinearLayout.LayoutParams glassDescParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    glassDescParams.topMargin = dp(1);
                    glassCard.addView(glassDesc, glassDescParams);
                    addColorSlider(glassCard, "底栏模糊（dp）",
                            AppSettings.MIN_BOTTOM_BAR_BLUR,
                            AppSettings.MAX_BOTTOM_BAR_BLUR,
                            AppSettings.getBottomBarBlur(this),
                            new OnIndexPicked() {
                                @Override // com.codex.xhsweb.SettingsActivity.OnIndexPicked
                                public void onPick(int index) {
                                    AppSettings.setBottomBarBlur(SettingsActivity.this, index);
                                    if (bottomBarSummaryView != null) {
                                        bottomBarSummaryView.setText(barsSummary());
                                    }
                                }
                            });
                    addColorSlider(glassCard, "底栏透明度（%）",
                            0, 100,
                            AppSettings.getBottomBarTransparency(this),
                            new OnIndexPicked() {
                                @Override // com.codex.xhsweb.SettingsActivity.OnIndexPicked
                                public void onPick(int index) {
                                    AppSettings.setBottomBarTransparency(SettingsActivity.this, index);
                                    if (bottomBarSummaryView != null) {
                                        bottomBarSummaryView.setText(barsSummary());
                                    }
                                }
                            });
                    addColorSlider(glassCard, "选中胶囊模糊（dp）",
                            AppSettings.MIN_BOTTOM_BAR_BLUR,
                            AppSettings.MAX_BOTTOM_BAR_BLUR,
                            AppSettings.getBottomBarSelectedBlur(this),
                            new OnIndexPicked() {
                                @Override // com.codex.xhsweb.SettingsActivity.OnIndexPicked
                                public void onPick(int index) {
                                    AppSettings.setBottomBarSelectedBlur(SettingsActivity.this, index);
                                    if (bottomBarSummaryView != null) {
                                        bottomBarSummaryView.setText(barsSummary());
                                    }
                                }
                            });
                    addColorSlider(glassCard, "选中胶囊透明度（%）",
                            0, 100,
                            AppSettings.getBottomBarSelectedTransparency(this),
                            new OnIndexPicked() {
                                @Override // com.codex.xhsweb.SettingsActivity.OnIndexPicked
                                public void onPick(int index) {
                                    AppSettings.setBottomBarSelectedTransparency(SettingsActivity.this, index);
                                    if (bottomBarSummaryView != null) {
                                        bottomBarSummaryView.setText(barsSummary());
                                    }
                                }
                            });
                    rootLayout.addView(glassCard, new LinearLayout.LayoutParams(-1, -2));
                    cards.add(glassCard);

                    /* 底栏高度 */
                    LinearLayout heightCard = new LinearLayout(this);
                    heightCard.setOrientation(1);
                    heightCard.setPadding(dp(14), dp(8), dp(14), dp(4));
                    heightCard.setBackground(roundedBackground(this.cardBackground, dp(14)));
                    addColorSlider(heightCard, "底栏高度（dp）",
                            AppSettings.MIN_BOTTOM_BAR_HEIGHT,
                            AppSettings.MAX_BOTTOM_BAR_HEIGHT,
                            AppSettings.getBottomBarHeight(this),
                            new OnIndexPicked() {
                                @Override // com.codex.xhsweb.SettingsActivity.OnIndexPicked
                                public void onPick(int index) {
                                    AppSettings.setBottomBarHeight(SettingsActivity.this, index);
                                }
                            });
                    rootLayout.addView(heightCard, new LinearLayout.LayoutParams(-1, -2));
                    cards.add(heightCard);

                    /* 栏目与排序 */
                    LinearLayout tabsCard = new LinearLayout(this);
                    tabsCard.setOrientation(1);
                    tabsCard.setPadding(dp(14), dp(10), dp(14), dp(6));
                    tabsCard.setBackground(roundedBackground(this.cardBackground, dp(14)));
                    TextView tabsName = new TextView(this);
                    tabsName.setText("栏目与排序");
                    tabsName.setTextColor(this.primaryText);
                    tabsName.setTextSize(14.0f);
                    tabsCard.addView(tabsName, new LinearLayout.LayoutParams(-1, -2));
                    TextView tabsDesc = new TextView(this);
                    tabsDesc.setText("首页和我的固定显示；发现、直播、点点、消息可以关闭或调整顺序。");
                    tabsDesc.setTextColor(this.secondaryText);
                    tabsDesc.setTextSize(11.0f);
                    tabsDesc.setLineSpacing(dp(1), 1.0f);
                    LinearLayout.LayoutParams tabsDescParams = new LinearLayout.LayoutParams(-1, -2);
                    tabsDescParams.topMargin = dp(1);
                    tabsDescParams.bottomMargin = dp(6);
                    tabsCard.addView(tabsDesc, tabsDescParams);

                    final LinearLayout list = new LinearLayout(this);
                    list.setOrientation(1);
                    final java.util.List<String> order =
                            parseBottomBarOrder(AppSettings.getBottomBarConfig(this));
                    final java.util.Map<String, Boolean> flags =
                            parseBottomBarFlags(AppSettings.getBottomBarConfig(this));
                    renderBottomBarRows(list, order, flags);
                    tabsCard.addView(list, new LinearLayout.LayoutParams(-1, -2));

                    TextView reset = new TextView(this);
                    reset.setText("恢复默认栏目");
                    reset.setTextColor(this.brandColor);
                    reset.setTextSize(13.0f);
                    reset.setGravity(17);
                    reset.setPadding(0, dp(10), 0, dp(4));
                    reset.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            AppSettings.setBottomBarConfig(SettingsActivity.this,
                                    AppSettings.DEFAULT_BOTTOM_BAR_CONFIG);
                            String fresh = AppSettings.getBottomBarConfig(SettingsActivity.this);
                            order.clear();
                            order.addAll(parseBottomBarOrder(fresh));
                            flags.clear();
                            flags.putAll(parseBottomBarFlags(fresh));
                            renderBottomBarRows(list, order, flags);
                            if (bottomBarSummaryView != null) {
                                bottomBarSummaryView.setText(barsSummary());
                            }
                        }
                    });
                    tabsCard.addView(reset, new LinearLayout.LayoutParams(-1, -2));
                    rootLayout.addView(tabsCard, new LinearLayout.LayoutParams(-1, -2));
                    cards.add(tabsCard);

                    /* ── 顶栏 ── */
                    TextView topHeading = new TextView(this);
                    topHeading.setText("顶栏");
                    topHeading.setTextColor(this.primaryText);
                    topHeading.setTextSize(13.0f);
                    topHeading.setTypeface(null, 1);
                    LinearLayout.LayoutParams topHeadingParams = new LinearLayout.LayoutParams(-1, -2);
                    topHeadingParams.topMargin = dp(18);
                    topHeadingParams.bottomMargin = dp(2);
                    rootLayout.addView(topHeading, topHeadingParams);

                    LinearLayout topCard = new LinearLayout(this);
                    topCard.setOrientation(1);
                    topCard.setPadding(dp(14), dp(4), dp(14), dp(6));
                    topCard.setBackground(roundedBackground(this.cardBackground, dp(14)));
                    addSwitchRow(topCard, "悬浮毛玻璃顶栏",
                            "只在首页生效：顶栏悬浮在内容之上，背景透明，实时高斯模糊背后的画面",
                            AppSettings.isTopBarFloating(this),
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public void onCheckedChanged(CompoundButton compoundButton, boolean checked) {
                                    AppSettings.setTopBarFloating(SettingsActivity.this, checked);
                                    if (bottomBarSummaryView != null) {
                                        bottomBarSummaryView.setText(barsSummary());
                                    }
                                }
                            });
                    addColorSlider(topCard, "顶栏模糊（dp）",
                            AppSettings.MIN_BOTTOM_BAR_BLUR,
                            AppSettings.MAX_BOTTOM_BAR_BLUR,
                            AppSettings.getTopBarBlur(this),
                            new OnIndexPicked() {
                                @Override // com.codex.xhsweb.SettingsActivity.OnIndexPicked
                                public void onPick(int index) {
                                    AppSettings.setTopBarBlur(SettingsActivity.this, index);
                                    if (bottomBarSummaryView != null) {
                                        bottomBarSummaryView.setText(barsSummary());
                                    }
                                }
                            });
                    addColorSlider(topCard, "顶栏透明度（%）",
                            0, 100,
                            AppSettings.getTopBarTransparency(this),
                            new OnIndexPicked() {
                                @Override // com.codex.xhsweb.SettingsActivity.OnIndexPicked
                                public void onPick(int index) {
                                    AppSettings.setTopBarTransparency(SettingsActivity.this, index);
                                    if (bottomBarSummaryView != null) {
                                        bottomBarSummaryView.setText(barsSummary());
                                    }
                                }
                            });
                    rootLayout.addView(topCard, new LinearLayout.LayoutParams(-1, -2));
                    cards.add(topCard);

                    for (int i = 0; i < cards.size(); i++) {
                        LinearLayout.LayoutParams cardParams =
                                (LinearLayout.LayoutParams) cards.get(i).getLayoutParams();
                        cardParams.topMargin = dp(8);
                        cards.get(i).setLayoutParams(cardParams);
                    }

                    Button button = new Button(this);
                    button.setText("完成");
                    button.setTextColor(ThemeColor.onPrimary(this.brandColor));
                    button.setTextSize(15.0f);
                    button.setAllCaps(false);
                    button.setBackground(roundedBackground(this.brandColor, dp(23)));
                    button.setStateListAnimator(null);
                    LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(-1, dp(46));
                    buttonParams.topMargin = dp(14);
                    button.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    rootLayout.addView(button, buttonParams);

                    dialogScroll.addView(rootLayout, new FrameLayout.LayoutParams(-1, -2));
                    dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                        @Override // android.content.DialogInterface.OnDismissListener
                        public void onDismiss(android.content.DialogInterface dialogInterface) {
                            if (bottomBarSummaryView != null) {
                                bottomBarSummaryView.setText(barsSummary());
                            }
                        }
                    });
                    dialog.setContentView(dialogScroll);
                    dialog.show(); ReadingSystemBars.dialog(dialog);
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.9f), -2);
                    }
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 807 */       public void showAgreementDialog() {
/* 808 */           final Dialog dialog = new Dialog(this);
/* 809 */           dialog.requestWindowFeature(1);
/* 810 */           dialog.setCancelable(true);
/* 811 */           dialog.setCanceledOnTouchOutside(true);
/* 813 */           LinearLayout linearLayout = new LinearLayout(this);
/* 814 */           linearLayout.setOrientation(1);
/* 815 */           linearLayout.setPadding(dp(20), dp(20), dp(20), dp(18));
/* 815 */           linearLayout.setBackground(roundedBackground(this.cardBackground, dp(20)));
/* 818 */           TextView textView = new TextView(this);
/* 819 */           textView.setText(R.string.agreement_title);
/* 820 */           textView.setTextColor(this.primaryText);
/* 821 */           textView.setTextSize(19.0f);
/* 809 */           textView.setTypeface(null, 1);
/* 823 */           linearLayout.addView(textView, new LinearLayout.LayoutParams(-1, -2));
/* 827 */           ScrollView scrollView = new ScrollView(this);
/* 828 */           scrollView.setVerticalScrollBarEnabled(false);
/* 829 */           TextView textView2 = new TextView(this);
/* 830 */           textView2.setText(R.string.agreement_text);
/* 831 */           textView2.setTextColor(this.secondaryText);
/* 832 */           textView2.setTextSize(14.0f);
/* 833 */           textView2.setLineSpacing(dp(4), 1.0f);
/* 828 */           textView2.setPadding(0, dp(14), 0, dp(10));
/* 835 */           scrollView.addView(textView2, new FrameLayout.LayoutParams(-1, -2));
/* 838 */           linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
/* 841 */           TextView textView3 = new TextView(this);
/* 842 */           textView3.setText("查看《Batared 用户许可协议（EULA）》");
/* 843 */           textView3.setTextColor(this.brandColor);
/* 844 */           textView3.setTextSize(13.0f);
/* 845 */           textView3.setGravity(17);
/* 846 */           textView3.setTypeface(null, 1);
/* 828 */           textView3.setPadding(0, dp(6), 0, dp(8));
/* 848 */           textView3.setOnClickListener(new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.16
                        @Override // android.view.View.OnClickListener
/* 850 */               public void onClick(View view) {
/* 851 */                   EulaDialog.show(SettingsActivity.this, SettingsActivity.this.cardBackground, SettingsActivity.this.primaryText, SettingsActivity.this.secondaryText);
                        }
                    });
/* 858 */           linearLayout.addView(textView3, new LinearLayout.LayoutParams(-1, -2));
/* 862 */           Button button = new Button(this);
/* 863 */           button.setText("关闭");
/* 864 */           button.setTextColor(ThemeColor.onPrimary(this.brandColor));
/* 865 */           button.setTextSize(15.0f);
/* 866 */           button.setAllCaps(false);
/* 867 */           button.setBackground(roundedBackground(this.brandColor, dp(23)));
/* 868 */           button.setStateListAnimator(null);
/* 869 */           button.setOnClickListener(new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.17
                        @Override // android.view.View.OnClickListener
/* 871 */               public void onClick(View view) {
/* 872 */                   dialog.dismiss();
                        }
                    });
/* 875 */           linearLayout.addView(button, new LinearLayout.LayoutParams(-1, dp(46)));
/* 878 */           dialog.setContentView(linearLayout);
/* 879 */           dialog.show(); ReadingSystemBars.dialog(dialog);
/* 880 */           Window window = dialog.getWindow();
/* 881 */           if (window != null) {
/* 882 */               window.setBackgroundDrawable(new ColorDrawable(0));
/* 883 */               window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.9f), Math.round(getResources().getDisplayMetrics().heightPixels * 0.72f));
                    }
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 889 */       public void showCoffeeDialog() {
/* 890 */           final Dialog dialog = new Dialog(this);
/* 891 */           dialog.requestWindowFeature(1);
/* 892 */           dialog.setCancelable(true);
/* 893 */           dialog.setCanceledOnTouchOutside(true);
/* 895 */           LinearLayout linearLayout = new LinearLayout(this);
/* 896 */           linearLayout.setOrientation(1);
/* 897 */           linearLayout.setPadding(dp(20), dp(20), dp(20), dp(16));
/* 897 */           linearLayout.setBackground(roundedBackground(this.cardBackground, dp(20)));
/* 900 */           TextView textView = new TextView(this);
/* 901 */           textView.setText("请作者喝杯咖啡");
/* 902 */           textView.setTextColor(this.primaryText);
/* 903 */           textView.setTextSize(19.0f);
/* 891 */           textView.setTypeface(null, 1);
/* 905 */           linearLayout.addView(textView, new LinearLayout.LayoutParams(-1, -2));
/* 909 */           TextView textView2 = new TextView(this);
/* 910 */           textView2.setText("如果 Batared 对你有帮助，可以请作者喝杯咖啡。\n感谢你的支持。");
/* 912 */           textView2.setTextColor(this.secondaryText);
/* 913 */           textView2.setTextSize(13.0f);
/* 914 */           textView2.setLineSpacing(dp(3), 1.0f);
/* 915 */           LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
/* 918 */           layoutParams.topMargin = dp(8);
/* 919 */           layoutParams.bottomMargin = dp(14);
/* 920 */           linearLayout.addView(textView2, layoutParams);
/* 922 */           Button buttonCreatePaymentButton = createPaymentButton("微信支付", Color.rgb(7, 193, 96));
/* 923 */           buttonCreatePaymentButton.setOnClickListener(new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.18
                        @Override // android.view.View.OnClickListener
/* 925 */               public void onClick(View view) {
/* 926 */                   dialog.dismiss();
/* 47 */                    SettingsActivity.this.openWechatPay();
                        }
                    });
/* 930 */           linearLayout.addView(buttonCreatePaymentButton, new LinearLayout.LayoutParams(-1, dp(48)));
/* 933 */           Button buttonCreatePaymentButton2 = createPaymentButton("支付宝", Color.rgb(22, 119, 255));
/* 934 */           LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(48));
/* 936 */           layoutParams2.topMargin = dp(10);
/* 937 */           buttonCreatePaymentButton2.setOnClickListener(new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.19
                        @Override // android.view.View.OnClickListener
/* 939 */               public void onClick(View view) {
/* 940 */                   dialog.dismiss();
/* 47 */                    SettingsActivity.this.openAlipay();
                        }
                    });
/* 944 */           linearLayout.addView(buttonCreatePaymentButton2, layoutParams2);
/* 946 */           TextView textView3 = new TextView(this);
/* 947 */           textView3.setText("取消");
/* 948 */           textView3.setTextColor(this.secondaryText);
/* 949 */           textView3.setTextSize(14.0f);
/* 950 */           textView3.setGravity(17);
/* 951 */           textView3.setPadding(0, dp(14), 0, dp(4));
/* 952 */           textView3.setOnClickListener(new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.20
                        @Override // android.view.View.OnClickListener
/* 954 */               public void onClick(View view) {
/* 955 */                   dialog.dismiss();
                        }
                    });
/* 958 */           linearLayout.addView(textView3, new LinearLayout.LayoutParams(-1, -2));
/* 962 */           dialog.setContentView(linearLayout);
/* 963 */           dialog.show(); ReadingSystemBars.dialog(dialog);
/* 964 */           Window window = dialog.getWindow();
/* 965 */           if (window != null) {
/* 966 */               window.setBackgroundDrawable(new ColorDrawable(0));
/* 967 */               window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.88f), -2);
                    }
                }

                /* 项目支持：项目赞助 / 技术支持 名单 */
/* 2.1.0 */    public void showSupportersDialog() {
                    startActivity(new Intent(this,ThanksActivity.class));
                }

                /* 一行支持名单：左边圆形头像，右边「角色 + 名字」 */
/* 2.1.0 */    private LinearLayout createSupporterRow(int i, String str, String str2) {
                    LinearLayout linearLayout = new LinearLayout(this);
                    linearLayout.setOrientation(0);
                    linearLayout.setGravity(16);
                    linearLayout.setPadding(dp(12), dp(12), dp(12), dp(12));
                    int red = Color.red(this.brandColor);
                    int green = Color.green(this.brandColor);
                    int blue = Color.blue(this.brandColor);
                    linearLayout.setBackground(roundedBackground(
                            Color.argb(this.darkMode ? 42 : 20, red, green, blue), dp(14)));
                    ImageView imageView = new ImageView(this);
                    imageView.setImageResource(i);
                    imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    linearLayout.addView(imageView, new LinearLayout.LayoutParams(dp(48), dp(48)));
                    LinearLayout linearLayout2 = new LinearLayout(this);
                    linearLayout2.setOrientation(1);
                    LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
                    layoutParams.leftMargin = dp(12);
                    linearLayout.addView(linearLayout2, layoutParams);
                    TextView textView = new TextView(this);
                    textView.setText(str);
                    textView.setTextColor(this.secondaryText);
                    textView.setTextSize(12.0f);
                    linearLayout2.addView(textView, new LinearLayout.LayoutParams(-1, -2));
                    TextView textView2 = new TextView(this);
                    textView2.setText(str2);
                    textView2.setTextColor(this.primaryText);
                    textView2.setTextSize(16.0f);
                    textView2.setTypeface(null, 1);
                    LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
                    layoutParams2.topMargin = dp(3);
                    linearLayout2.addView(textView2, layoutParams2);
                    return linearLayout;
                }

/* 973 */       private Button createPaymentButton(String str, int i) {
/* 974 */           Button button = new Button(this);
/* 975 */           button.setText(str);
/* 976 */           button.setTextColor(ThemeColor.onPrimary(i));
/* 977 */           button.setTextSize(16.0f);
/* 978 */           button.setAllCaps(false);
/* 979 */           button.setBackground(roundedBackground(i, dp(14)));
/* 980 */           button.setStateListAnimator(null);
/* 981 */           return button;
                }

                /* 2.2.2：微信快捷金额行——左边金额，右边文案，点一下拉起微信对应收款码 */
                /* JADX INFO: Access modifiers changed from: private */
/* 984 */       public void openWechatPay() {
                    String str;
/* 985 */           if (!isPackageInstalled(WECHAT_PACKAGE)) {
/* 986 */               copyPaymentLink(WECHAT_PAY_URL, "未检测到微信，请安装微信后重试");
/* 987 */               return;
                    }
/* 989 */           boolean zSaveWechatQrToGallery = saveWechatQrToGallery();
/* 990 */           if (launchWechatScanner()) {
/* 993 */               if (zSaveWechatQrToGallery) {
/* 994 */                   str = "收款码已保存到相册，请在微信扫一扫中点击相册选择";
                        } else {
/* 995 */                   str = "请在微信扫一扫中从相册选择收款码";
                        }
/* 996 */               Toast.makeText(this, str, 1).show();
/* 997 */               return;
                    }
/* 999 */           if (zSaveWechatQrToGallery) {
/* 1003 */              Toast.makeText(this, "收款码已保存到相册，请打开微信扫一扫并从相册选择", 1).show();
                    } else {
/* 1005 */              copyPaymentLink(WECHAT_PAY_URL, "无法打开微信，请手动扫描收款码");
                    }
                }

/* 1009 */      private boolean launchWechatScanner() {
/* 1010 */          String[] strArr = {"weixin://scanqrcode", "weixin://dl/scan"};
                    for (int i = 0; i < 2; i++) {
                        String str = strArr[i];
/* 1015 */              if (tryStartPayment(new Intent("android.intent.action.VIEW", Uri.parse(str)), WECHAT_PACKAGE) || tryStartPayment(new Intent("android.intent.action.VIEW", Uri.parse(str)), null)) {
                            return true;
                        }
                    }
/* 1027 */          Intent launchIntentForPackage = getPackageManager().getLaunchIntentForPackage(WECHAT_PACKAGE);
/* 1028 */          if (launchIntentForPackage != null) {
                        try {
/* 1030 */                  startActivity(launchIntentForPackage);
                            return true;
                        } catch (Exception e) {
                        }
                    }
/* 1014 */          return false;
                }

/* 1038 */      private boolean saveWechatQrToGallery() {
/* 1039 */          Bitmap bitmapDecodeResource = BitmapFactory.decodeResource(getResources(), R.drawable.wechat_pay_qr);
                    if (bitmapDecodeResource == null) {
/* 1041 */              return false;
                    }
/* 1045 */          String str = "Batared_微信收款码_" + System.currentTimeMillis() + ".png";
                    try {
/* 1047 */              if (Build.VERSION.SDK_INT < 29) {
/* 1078 */                  File file = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Batared");
/* 1082 */                  if (!file.exists() && !file.mkdirs()) {
/* 1102 */                      bitmapDecodeResource.recycle();
/* 1041 */                      return false;
                            }
/* 1085 */                  File file2 = new File(file, str);
/* 1086 */                  FileOutputStream fileOutputStream = new FileOutputStream(file2);
                            try {
/* 1088 */                      bitmapDecodeResource.compress(Bitmap.CompressFormat.PNG, 100, fileOutputStream);
/* 1089 */                      fileOutputStream.flush();
/* 1091 */                      fileOutputStream.close();
/* 1093 */                      MediaScannerConnection.scanFile(this, new String[]{file2.getAbsolutePath()}, new String[]{"image/png"}, null);
/* 1102 */                      bitmapDecodeResource.recycle();
                                return true;
                            } catch (Throwable th) {
                                fileOutputStream.close();
/* 1092 */                      throw th;
                            }
                        }
/* 1048 */              ContentValues contentValues = new ContentValues();
/* 1049 */              contentValues.put("_display_name", str);
/* 1050 */              contentValues.put("mime_type", "image/png");
/* 1051 */              contentValues.put("relative_path", Environment.DIRECTORY_PICTURES + "/Batared");
/* 1039 */              contentValues.put("is_pending", (Integer) 1);
/* 1055 */              Uri uriInsert = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues);
/* 1057 */              if (uriInsert == null) {
/* 1102 */                  bitmapDecodeResource.recycle();
/* 1041 */                  return false;
                        }
/* 1061 */              OutputStream outputStreamOpenOutputStream = getContentResolver().openOutputStream(uriInsert);
/* 1062 */              if (outputStreamOpenOutputStream == null) {
/* 1063 */                  getContentResolver().delete(uriInsert, null, null);
/* 1102 */                  bitmapDecodeResource.recycle();
/* 1041 */                  return false;
                        }
                        try {
/* 1067 */                  bitmapDecodeResource.compress(Bitmap.CompressFormat.PNG, 100, outputStreamOpenOutputStream);
/* 1068 */                  outputStreamOpenOutputStream.flush();
/* 1070 */                  outputStreamOpenOutputStream.close();
/* 1072 */                  ContentValues contentValues2 = new ContentValues();
/* 1039 */                  contentValues2.put("is_pending", (Integer) 0);
/* 1074 */                  getContentResolver().update(uriInsert, contentValues2, null, null);
/* 1102 */                  bitmapDecodeResource.recycle();
                            return true;
                        } catch (Throwable th2) {
                            outputStreamOpenOutputStream.close();
/* 1071 */                  throw th2;
                        }
                    } catch (Exception e) {
/* 1102 */              bitmapDecodeResource.recycle();
/* 1041 */              return false;
                    } catch (Throwable th3) {
                        bitmapDecodeResource.recycle();
/* 1103 */              throw th3;
                    }
                }

/* 1107 */      private boolean isPackageInstalled(String str) {
                    try {
/* 1108 */              getPackageManager().getPackageInfo(str, 0);
/* 1109 */              return true;
                    } catch (Exception e) {
/* 1108 */              return false;
                    }
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 1115 */      public void openAlipay() {
                    launchAlipayQr(ALIPAY_QR_URL, "正在打开支付宝");
                }

                /* 2.2.2：微信快捷金额——每档对应一张固定金额收款码，优先用微信 scheme 直接打开该收款页 */
                private void launchAlipayQr(String qrUrl, String message) {
/* 1116 */          Toast.makeText(this, message, 0).show();
/* 1117 */          String strEncode = Uri.encode(qrUrl);
/* 1118 */          String[] strArr = {"alipays://platformapi/startapp?saId=10000007&qrcode=" + strEncode, "alipayqr://platformapi/startapp?saId=10000007&qrcode=" + strEncode};
                    for (int i = 0; i < 2; i++) {
                        String str = strArr[i];
/* 1123 */              if (tryStartPayment(new Intent("android.intent.action.VIEW", Uri.parse(str)), ALIPAY_PACKAGE) || tryStartPayment(new Intent("android.intent.action.VIEW", Uri.parse(str)), null)) {
/* 1131 */                  return;
                        }
                    }
/* 1134 */          if (!tryStartPayment(new Intent("android.intent.action.VIEW", Uri.parse(qrUrl)), ALIPAY_PACKAGE) && !tryStartPayment(new Intent("android.intent.action.VIEW", Uri.parse(qrUrl)), null)) {
/* 1117 */              copyPaymentLink(qrUrl, "未检测到支付宝，支付链接已复制");
                    }
                }

/* 1147 */      private boolean tryStartPayment(Intent intent, String str) {
/* 1148 */          if (str != null) {
/* 1149 */              intent.setPackage(str);
                    }
                    try {
/* 1152 */              startActivity(intent);
/* 1153 */              return true;
                    } catch (Exception e) {
/* 1155 */              return false;
                    }
                }

/* 1159 */      private void copyPaymentLink(String str, String str2) {
/* 1161 */          ClipboardManager clipboardManager = (ClipboardManager) getSystemService("clipboard");
/* 1162 */          if (clipboardManager != null) {
/* 1163 */              clipboardManager.setPrimaryClip(ClipData.newPlainText("赞赏链接", str));
                    }
/* 1165 */          Toast.makeText(this, str2, 1).show();
                }

                /* ================= 2.1.0 增强功能弹窗 ================= */

                private interface OnIndexPicked {
                    void onPick(int index);
                }

                private interface OnTextPicked {
                    void onPick(String text);
                }

                private void toast(String message) {
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                }

                private String keywordSummary() {
                    String value = AppSettings.getFilterKeywords(this);
                    if (value.trim().isEmpty()) {
                        return "未设置";
                    }
                    return countTokens(value) + " 个词";
                }

                private String authorSummary() {
                    String value = AppSettings.getFilterAuthors(this);
                    if (value.trim().isEmpty()) {
                        return "未设置";
                    }
                    return countTokens(value) + " 位博主";
                }

                private int countTokens(String value) {
                    int count = 0;
                    for (String token : value.split("[,，\\n]")) {
                        if (!token.trim().isEmpty()) {
                            count++;
                        }
                    }
                    return count;
                }

                /* ================= 2.1.4 护眼模式 ================= */

                /* 设置页自己也挂色膜：一边调一边就能看到效果 */
                private void appEyeCare() {
                    EyeCareOverlay.refresh(this);
                }

                private GradientDrawable swatchBackground(int color, boolean selected) {
                    GradientDrawable drawable = new GradientDrawable();
                    drawable.setShape(GradientDrawable.RECTANGLE);
                    drawable.setCornerRadius(dp(12));
                    drawable.setColor(0xFF000000 | (color & 0x00FFFFFF));
                    if (selected) {
                        drawable.setStroke(dp(3), this.darkMode ? -1 : Color.rgb(30, 30, 32));
                    }
                    return drawable;
                }

                private void showEyeCareColorDialog() {
                    final int original = AppSettings.getEyeCareColor(this);
                    final int[] color = {original};
                    final float[] hsv = new float[3];
                    Color.colorToHSV(original, hsv);

                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(16));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView titleView = new TextView(this);
                    titleView.setText("护眼色");
                    titleView.setTextColor(this.primaryText);
                    titleView.setTextSize(18.0f);
                    titleView.setTypeface(null, 1);
                    card.addView(titleView, new LinearLayout.LayoutParams(-1, -2));

                    final TextView hintView = new TextView(this);
                    hintView.setText("先点一个预设，或者拖下面三根滑杆自己调");
                    hintView.setTextColor(this.secondaryText);
                    hintView.setTextSize(12.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(5);
                    hintParams.bottomMargin = dp(12);
                    card.addView(hintView, hintParams);

                    final View preview = new View(this);
                    preview.setBackground(roundedBackground(0xFF000000 | (color[0] & 0x00FFFFFF), dp(14)));
                    LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(-1, dp(56));
                    previewParams.bottomMargin = dp(12);
                    card.addView(preview, previewParams);

                    final View[] swatches = new View[AppSettings.EYE_CARE_PRESETS.length];
                    LinearLayout presetRow = new LinearLayout(this);
                    presetRow.setOrientation(0);
                    for (int i = 0; i < AppSettings.EYE_CARE_PRESETS.length; i++) {
                        final int preset = AppSettings.EYE_CARE_PRESETS[i];
                        final View swatch = new View(this);
                        swatch.setBackground(swatchBackground(preset, (preset & 0x00FFFFFF) == (color[0] & 0x00FFFFFF)));
                        LinearLayout.LayoutParams swatchParams =
                                new LinearLayout.LayoutParams(0, dp(40), 1.0f);
                        if (i > 0) {
                            swatchParams.leftMargin = dp(8);
                        }
                        swatch.setClickable(true);
                        swatch.setOnClickListener(new View.OnClickListener() {
                            @Override // android.view.View.OnClickListener
                            public void onClick(View view) {
                                color[0] = preset;
                                Color.colorToHSV(preset, hsv);
                                preview.setBackground(roundedBackground(0xFF000000 | (preset & 0x00FFFFFF), dp(14)));
                                hintView.setText(AppSettings.EYE_CARE_PRESET_NAMES[indexOfPreset(preset)]
                                        + "　" + String.format("#%06X", preset & 0x00FFFFFF));
                                refreshSwatches(swatches, preset);
                            }
                        });
                        swatches[i] = swatch;
                        presetRow.addView(swatch, swatchParams);
                    }
                    card.addView(presetRow, new LinearLayout.LayoutParams(-1, -2));

                    addColorSlider(card, "色相", 0, 360, Math.round(hsv[0]), new OnIndexPicked() {
                        @Override
                        public void onPick(int value) {
                            hsv[0] = value;
                            applyHsv(color, hsv, preview, hintView, swatches);
                        }
                    });
                    addColorSlider(card, "饱和度", 0, 100, Math.round(hsv[1] * 100), new OnIndexPicked() {
                        @Override
                        public void onPick(int value) {
                            hsv[1] = value / 100f;
                            applyHsv(color, hsv, preview, hintView, swatches);
                        }
                    });
                    addColorSlider(card, "明度", 55, 100, Math.round(hsv[2] * 100), new OnIndexPicked() {
                        @Override
                        public void onPick(int value) {
                            hsv[2] = value / 100f;
                            applyHsv(color, hsv, preview, hintView, swatches);
                        }
                    });

                    LinearLayout buttons = new LinearLayout(this);
                    buttons.setOrientation(0);
                    Button cancel = new Button(this);
                    cancel.setText("取消");
                    cancel.setAllCaps(false);
                    cancel.setTextSize(15.0f);
                    cancel.setTextColor(this.primaryText);
                    cancel.setBackground(roundedBackground(editBackground(), dp(23)));
                    cancel.setStateListAnimator(null);
                    cancel.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            AppSettings.setEyeCareColor(SettingsActivity.this, original);
                            dialog.dismiss();
                        }
                    });
                    Button confirm = new Button(this);
                    confirm.setText("应用");
                    confirm.setAllCaps(false);
                    confirm.setTextSize(15.0f);
                    confirm.setTextColor(ThemeColor.onPrimary(this.brandColor));
                    confirm.setBackground(roundedBackground(this.brandColor, dp(23)));
                    confirm.setStateListAnimator(null);
                    confirm.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            AppSettings.setEyeCareColor(SettingsActivity.this, color[0]);
                            dialog.dismiss();
                        }
                    });
                    LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(0, dp(44), 1.0f);
                    buttons.addView(cancel, buttonParams);
                    LinearLayout.LayoutParams confirmParams = new LinearLayout.LayoutParams(0, dp(44), 1.0f);
                    confirmParams.leftMargin = dp(10);
                    buttons.addView(confirm, confirmParams);
                    LinearLayout.LayoutParams buttonsParams = new LinearLayout.LayoutParams(-1, -2);
                    buttonsParams.topMargin = dp(14);
                    card.addView(buttons, buttonsParams);

                    dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                        @Override // android.content.DialogInterface.OnDismissListener
                        public void onDismiss(android.content.DialogInterface dialogInterface) {
                            rebuildPage();
                        }
                    });
                    dialog.setContentView(card);
                    dialog.show(); ReadingSystemBars.dialog(dialog);
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.92f), -2);
                    }
                }

                private int indexOfPreset(int color) {
                    for (int i = 0; i < AppSettings.EYE_CARE_PRESETS.length; i++) {
                        if ((AppSettings.EYE_CARE_PRESETS[i] & 0x00FFFFFF) == (color & 0x00FFFFFF)) {
                            return i;
                        }
                    }
                    return 0;
                }

                private void refreshSwatches(View[] swatches, int selected) {
                    for (int i = 0; i < swatches.length; i++) {
                        swatches[i].setBackground(swatchBackground(AppSettings.EYE_CARE_PRESETS[i],
                                (AppSettings.EYE_CARE_PRESETS[i] & 0x00FFFFFF) == (selected & 0x00FFFFFF)));
                    }
                }

                private void applyHsv(int[] color, float[] hsv, View preview, TextView hint,
                                      View[] swatches) {
                    color[0] = Color.HSVToColor(new float[]{hsv[0], hsv[1], hsv[2]});
                    preview.setBackground(roundedBackground(0xFF000000 | (color[0] & 0x00FFFFFF), dp(14)));
                    hint.setText("自定义　" + String.format("#%06X", color[0] & 0x00FFFFFF));
                    refreshSwatches(swatches, color[0]);
                    AppSettings.setEyeCareColor(this, color[0]);
                    appEyeCare();
                }

                private void addColorSlider(LinearLayout card, String label, int min, int max,
                                            int value, final OnIndexPicked picked) {
                    LinearLayout header = new LinearLayout(this);
                    header.setOrientation(0);
                    header.setGravity(16);
                    LinearLayout.LayoutParams headerParams = new LinearLayout.LayoutParams(-1, -2);
                    headerParams.topMargin = dp(10);
                    TextView name = new TextView(this);
                    name.setText(label);
                    name.setTextColor(this.primaryText);
                    name.setTextSize(13.0f);
                    header.addView(name, new LinearLayout.LayoutParams(0, -2, 1.0f));
                    final TextView number = new TextView(this);
                    number.setText(String.valueOf(value));
                    number.setTextColor(this.secondaryText);
                    number.setTextSize(12.0f);
                    header.addView(number, new LinearLayout.LayoutParams(-2, -2));
                    card.addView(header, headerParams);

                    SeekBar bar = new SeekBar(this);
                    bar.setMax(max - min);
                    bar.setProgress(Math.max(0, Math.min(max - min, value - min)));
                    bar.setProgressTintList(ColorStateList.valueOf(this.brandColor));
                    bar.setThumbTintList(ColorStateList.valueOf(this.brandColor));
                    bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                        @Override // android.widget.SeekBar.OnSeekBarChangeListener
                        public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                            number.setText(String.valueOf(progress + min));
                            picked.onPick(progress + min);
                        }

                        @Override // android.widget.SeekBar.OnSeekBarChangeListener
                        public void onStartTrackingTouch(SeekBar seekBar) {
                        }

                        @Override // android.widget.SeekBar.OnSeekBarChangeListener
                        public void onStopTrackingTouch(SeekBar seekBar) {
                        }
                    });
                    card.addView(bar, new LinearLayout.LayoutParams(-1, dp(36)));
                }

                private void showKeywordDialog() {
                    showInputDialog("屏蔽关键词",
                            "一行一个，或用逗号分隔。标题、正文、作者命中任意一个就隐藏",
                            AppSettings.getFilterKeywords(this), new OnTextPicked() {
                                @Override
                                public void onPick(String text) {
                                    AppSettings.setFilterKeywords(SettingsActivity.this, text);
                                    toast(countTokens(text) == 0 ? "已清空屏蔽词"
                                            : "已保存 " + countTokens(text) + " 个屏蔽词");
                                    rebuildPage();
                                }
                            });
                }

                private void showAuthorDialog() {
                    showInputDialog("屏蔽博主",
                            "一行一个昵称，命中后信息流里该作者的笔记直接隐藏",
                            AppSettings.getFilterAuthors(this), new OnTextPicked() {
                                @Override
                                public void onPick(String text) {
                                    AppSettings.setFilterAuthors(SettingsActivity.this, text);
                                    toast(countTokens(text) == 0 ? "已清空屏蔽博主"
                                            : "已保存 " + countTokens(text) + " 位博主");
                                    rebuildPage();
                                }
                            });
                }

                private void rebuildPage() {
                    /* 设置页本身不用重建，只刷新当前界面上的摘要文字 */
                    recreate();
                }

                private void showChoiceDialog(String title, String hint, String[] labels,
                                              int selected, final OnIndexPicked picked) {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(10));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView titleView = new TextView(this);
                    titleView.setText(title);
                    titleView.setTextColor(this.primaryText);
                    titleView.setTextSize(18.0f);
                    titleView.setTypeface(null, 1);
                    card.addView(titleView, new LinearLayout.LayoutParams(-1, -2));

                    TextView hintView = new TextView(this);
                    hintView.setText(hint);
                    hintView.setTextColor(this.secondaryText);
                    hintView.setTextSize(12.0f);
                    hintView.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(5);
                    hintParams.bottomMargin = dp(10);
                    card.addView(hintView, hintParams);

                    for (int i = 0; i < labels.length; i++) {
                        final int index = i;
                        LinearLayout row = new LinearLayout(this);
                        row.setOrientation(0);
                        row.setGravity(16);
                        row.setMinimumHeight(dp(50));
                        row.setPadding(dp(14), dp(8), dp(14), dp(8));
                        row.setClickable(true);
                        row.setFocusable(true);
                        if (i == selected) {
                            row.setBackground(roundedBackground(
                                    ThemeColor.withAlpha(this.brandColor, 28), dp(13)));
                        }
                        TextView label = new TextView(this);
                        label.setText(labels[i]);
                        label.setTextColor(i == selected ? this.brandColor : this.primaryText);
                        label.setTextSize(15.0f);
                        row.addView(label, new LinearLayout.LayoutParams(0, -2, 1.0f));
                        row.setOnClickListener(new View.OnClickListener() {
                            @Override // android.view.View.OnClickListener
                            public void onClick(View view) {
                                dialog.dismiss();
                                picked.onPick(index);
                            }
                        });
                        card.addView(row, new LinearLayout.LayoutParams(-1, -2));
                    }

                    TextView cancel = new TextView(this);
                    cancel.setText("取消");
                    cancel.setTextColor(this.secondaryText);
                    cancel.setTextSize(14.0f);
                    cancel.setGravity(17);
                    cancel.setPadding(0, dp(14), 0, dp(6));
                    cancel.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    card.addView(cancel, new LinearLayout.LayoutParams(-1, -2));

                    ScrollView options = new ScrollView(this);
                    options.setBackground(roundedBackground(this.cardBackground, dp(20)));
                    options.setClipToOutline(true);
                    options.addView(card, new ScrollView.LayoutParams(-1, -2));
                    dialog.setContentView(options);
                    dialog.show(); ReadingSystemBars.dialog(dialog);
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.88f), -2);
                    }
                }

                private void showInputDialog(String title, String hint, String initial,
                                             final OnTextPicked picked) {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(16));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView titleView = new TextView(this);
                    titleView.setText(title);
                    titleView.setTextColor(this.primaryText);
                    titleView.setTextSize(18.0f);
                    titleView.setTypeface(null, 1);
                    card.addView(titleView, new LinearLayout.LayoutParams(-1, -2));

                    TextView hintView = new TextView(this);
                    hintView.setText(hint);
                    hintView.setTextColor(this.secondaryText);
                    hintView.setTextSize(12.0f);
                    hintView.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(5);
                    hintParams.bottomMargin = dp(10);
                    card.addView(hintView, hintParams);

                    final android.widget.EditText input = new android.widget.EditText(this);
                    input.setText(initial == null ? "" : initial);
                    input.setTextSize(14.0f);
                    input.setTextColor(this.primaryText);
                    input.setHintTextColor(this.secondaryText);
                    input.setHint("一行一个");
                    input.setMinLines(3);
                    input.setMaxLines(8);
                    input.setGravity(48);
                    input.setBackground(roundedBackground(this.editBackground(), dp(12)));
                    input.setPadding(dp(12), dp(10), dp(12), dp(10));
                    card.addView(input, new LinearLayout.LayoutParams(-1, -2));

                    Button confirm = new Button(this);
                    confirm.setText("保存");
                    confirm.setAllCaps(false);
                    confirm.setTextSize(15.0f);
                    confirm.setTextColor(ThemeColor.onPrimary(this.brandColor));
                    confirm.setBackground(roundedBackground(this.brandColor, dp(23)));
                    confirm.setStateListAnimator(null);
                    confirm.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            String text = input.getText() == null ? "" : input.getText().toString();
                            dialog.dismiss();
                            picked.onPick(text.trim());
                        }
                    });
                    LinearLayout.LayoutParams confirmParams = new LinearLayout.LayoutParams(-1, dp(44));
                    confirmParams.topMargin = dp(12);
                    card.addView(confirm, confirmParams);

                    dialog.setContentView(card);
                    dialog.show(); ReadingSystemBars.dialog(dialog);
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.9f), -2);
                    }
                }

                private int editBackground() {
                    return this.darkMode ? android.graphics.Color.rgb(42, 44, 50)
                            : android.graphics.Color.rgb(244, 244, 247);
                }

                /* ==================== 2.1.5 合并后的设置面板 ==================== */

                /* 外观与主题：主题色 · 原生主题 · 顶部 Logo 收进一个弹窗 */
                private String appearanceSummary() {
                    return ThemeColor.presetName(this.brandColor);
                }

                private String eyeCareSummary() {
                    String detail = AppSettings.eyeCareColorName(this)
                            + " · " + AppSettings.eyeCareStrengthName(this);
                    return (AppSettings.isEyeCareEnabled(this) ? "已开启 · " : "未开启 · ") + detail;
                }

                private void refreshEyeCareSummary() {
                    if (this.eyeCareSummaryView != null) {
                        this.eyeCareSummaryView.setText(eyeCareSummary());
                    }
                }

                private void refreshAppearanceSummary() {
                    if (this.appearanceSummaryView != null) {
                        this.appearanceSummaryView.setText(appearanceSummary());
                    }
                }

                /* 面板里的小标题：左边名字，右边当前值（返回右边那个 TextView，方便就地改） */
                /* 弹窗内容超过一屏时，ScrollView 会把卡片底边裁成直角。
                   给滚动容器本身套一层圆角裁剪，上下两端任何时候都是圆的。 */
                private void roundScroller(ScrollView scroller, int color) {
                    final int radius = dp(20);
                    scroller.setBackground(roundedBackground(color, radius));
                    scroller.setOutlineProvider(new android.view.ViewOutlineProvider() {
                        @Override
                        public void getOutline(android.view.View view, android.graphics.Outline outline) {
                            outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
                        }
                    });
                    scroller.setClipToOutline(true);
                }

                private TextView addPanelLabel(LinearLayout card, String label) {
                    LinearLayout header = new LinearLayout(this);
                    header.setOrientation(0);
                    header.setGravity(16);
                    LinearLayout.LayoutParams headerParams = new LinearLayout.LayoutParams(-1, -2);
                    headerParams.topMargin = dp(16);
                    headerParams.bottomMargin = dp(8);
                    TextView name = new TextView(this);
                    name.setText(label);
                    name.setTextColor(this.primaryText);
                    name.setTextSize(14.0f);
                    name.setTypeface(null, 1);
                    header.addView(name, new LinearLayout.LayoutParams(0, -2, 1.0f));
                    TextView value = new TextView(this);
                    value.setTextColor(this.secondaryText);
                    value.setTextSize(12.0f);
                    header.addView(value, new LinearLayout.LayoutParams(-2, -2));
                    card.addView(header, headerParams);
                    return value;
                }

                private void paintThemeCell(TextView circle, TextView label, int color, boolean selected) {
                    GradientDrawable shape = new GradientDrawable();
                    shape.setShape(GradientDrawable.OVAL);
                    shape.setColor(color);
                    shape.setStroke(dp(selected ? 2 : 1),
                            selected ? this.primaryText : Color.argb(38, 0, 0, 0));
                    circle.setBackground(shape);
                    circle.setText(selected ? "✓" : "");
                    circle.setTextColor(ThemeColor.onPrimary(color));
                    label.setText(ThemeColor.presetName(color));
                    label.setTextColor(selected ? this.primaryText : this.secondaryText);
                }

                /* 「阅读增强」行右侧摘要：开着哪几项就写哪几项，全开 / 全关单独给一句话 */
                private String readingSummary() {
                    String[] names = {"全屏模式", "沉浸浏览", "纯净阅读", "下滑隐藏"};
                    boolean[] states = {
                            AppSettings.fullscreenReading(this),
                            AppSettings.isImmersiveBrowsingEnabled(this),
                            AppSettings.isCleanReadingEnabled(this),
                            AppSettings.isHideBottomBarOnScroll(this)};
                    StringBuilder builder = new StringBuilder();
                    int count = 0;
                    for (int i = 0; i < states.length; i++) {
                        if (!states[i]) {
                            continue;
                        }
                        count++;
                        if (builder.length() > 0) {
                            builder.append(" · ");
                        }
                        builder.append(names[i]);
                    }
                    if (count == 0) {
                        return "全部关闭";
                    }
                    if (count == states.length) {
                        return "全部开启";
                    }
                    return builder.toString();
                }

                private void refreshReadingSummary() {
                    if (this.readingSummaryView != null) {
                        this.readingSummaryView.setText(readingSummary());
                    }
                }

                /* 阅读增强：纯净阅读 / 隐藏网页顶栏 / 沉浸浏览 / 下滑隐藏底栏，一页收完 */
                private void showReadingDialog() {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(14));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView title = new TextView(this);
                    title.setText("阅读增强");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("设置笔记的显示方式");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    hint.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(6);
                    card.addView(hint, hintParams);

                    LinearLayout switchCard = new LinearLayout(this);
                    switchCard.setOrientation(1);
                    switchCard.setBackground(roundedBackground(
                            ThemeColor.withAlpha(this.primaryText, 10), dp(14)));
                    LinearLayout.LayoutParams switchCardParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    switchCardParams.topMargin = dp(14);
                    card.addView(switchCard, switchCardParams);

                    addPanelSwitchRow(switchCard,"全屏模式",
                            "隐藏系统状态栏和底部导航条；从屏幕边缘滑动可临时显示。",
                            AppSettings.fullscreenReading(this),(button,enabled)->{
                                AppSettings.fullscreenReading(this,enabled);
                                configureWindow();
                                int ordinary=darkMode?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
                                        (Build.VERSION.SDK_INT>=26?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0);
                                ReadingSystemBars.apply(dialog.getWindow(),enabled,ordinary);
                                refreshReadingSummary();
                            });
                    addPanelSwitchRow(switchCard, "沉浸浏览",
                            "打开笔记直接全屏看图或视频，右上角按钮返回笔记正文",
                            AppSettings.isImmersiveBrowsingEnabled(this),(button,enabled)->{
                                AppSettings.setImmersiveBrowsingEnabled(this,enabled);
                                refreshReadingSummary();
                            });
                    addPanelSwitchRow(switchCard, "纯净阅读模式",
                            "阅读笔记时隐藏评论和互动栏",
                            AppSettings.isCleanReadingEnabled(this),
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public void onCheckedChanged(CompoundButton compoundButton, boolean enabled) {
                                    AppSettings.setCleanReadingEnabled(SettingsActivity.this, enabled);
                                    refreshReadingSummary();
                                }
                            });
                    addPanelSwitchRow(switchCard, "下滑隐藏底栏",
                            "向下浏览时隐藏顶栏和底栏，往回滑动时显示",
                            AppSettings.isHideBottomBarOnScroll(this),
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public void onCheckedChanged(CompoundButton compoundButton, boolean enabled) {
                                    AppSettings.setHideBottomBarOnScroll(SettingsActivity.this, enabled);
                                    refreshReadingSummary();
                                }
                            });

                    Button done = new Button(this);
                    done.setText("完成");
                    done.setAllCaps(false);
                    done.setTextSize(15.0f);
                    done.setTextColor(ThemeColor.onPrimary(this.brandColor));
                    done.setBackground(roundedBackground(this.brandColor, dp(23)));
                    done.setStateListAnimator(null);
                    done.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    LinearLayout.LayoutParams doneParams = new LinearLayout.LayoutParams(-1, dp(44));
                    doneParams.topMargin = dp(16);
                    card.addView(done, doneParams);

                    dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                        @Override // android.content.DialogInterface.OnDismissListener
                        public void onDismiss(android.content.DialogInterface dialogInterface) {
                            refreshReadingSummary();
                        }
                    });

                    ScrollView scroller = new ScrollView(this);
                    scroller.setFillViewport(false);
                    roundScroller(scroller, this.cardBackground);
                    scroller.addView(card, new ScrollView.LayoutParams(-1, -2));
                    dialog.setContentView(scroller);
                    dialog.show(); ReadingSystemBars.dialog(dialog);
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.92f), -2);
                    }
                }

                /* 面板里的一行开关：左边标题 + 说明，右边开关，行间自动补分隔线 */
                private void addPanelSwitchRow(LinearLayout card, String name, String desc,
                                               boolean checked,
                                               final CompoundButton.OnCheckedChangeListener listener) {
                    if (card.getChildCount() > 0) {
                        View divider = new View(this);
                        divider.setBackgroundColor(this.dividerColor);
                        LinearLayout.LayoutParams dividerParams =
                                new LinearLayout.LayoutParams(-1, dp(1));
                        dividerParams.leftMargin = dp(12);
                        dividerParams.rightMargin = dp(12);
                        card.addView(divider, dividerParams);
                    }
                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(0);
                    row.setGravity(16);
                    row.setMinimumHeight(dp(58));
                    row.setPadding(dp(12), dp(6), dp(8), dp(6));
                    LinearLayout texts = new LinearLayout(this);
                    texts.setOrientation(1);
                    TextView nameView = new TextView(this);
                    nameView.setText(name);
                    nameView.setTextColor(this.primaryText);
                    nameView.setTextSize(14.0f);
                    texts.addView(nameView, new LinearLayout.LayoutParams(-1, -2));
                    TextView descView = new TextView(this);
                    descView.setText(desc);
                    descView.setTextColor(this.secondaryText);
                    descView.setTextSize(11.0f);
                    LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(-1, -2);
                    descParams.topMargin = dp(1);
                    texts.addView(descView, descParams);
                    row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
                    Switch toggle = new Switch(this);
                    toggle.setChecked(checked);
                    int[][] states = {new int[]{android.R.attr.state_checked}, new int[0]};
                    toggle.setThumbTintList(new ColorStateList(states,
                            new int[]{this.brandColor, Color.rgb(185, 185, 185)}));
                    toggle.setTrackTintList(new ColorStateList(states,
                            new int[]{ThemeColor.withAlpha(this.brandColor, 80),
                                    Color.argb(55, 140, 140, 140)}));
                    toggle.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                        @Override // android.widget.CompoundButton.OnCheckedChangeListener
                        public void onCheckedChanged(CompoundButton compoundButton, boolean isChecked) {
                            Haptics.play(compoundButton.getContext(), Haptics.TAP);
                            if (listener != null) {
                                listener.onCheckedChanged(compoundButton, isChecked);
                            }
                        }
                    });
                    row.addView(toggle, new LinearLayout.LayoutParams(-2, -2));
                    card.addView(row, new LinearLayout.LayoutParams(-1, -2));
                }

                /* 内容过滤：三项共用一行，摘要写当前设了几个词 / 几位博主 */
                private String filterSummary() {
                    StringBuilder builder = new StringBuilder();
                    int words = countTokens(AppSettings.getFilterKeywords(this));
                    int authors = countTokens(AppSettings.getFilterAuthors(this));
                    if (words > 0) {
                        builder.append("关键词 ").append(words).append(" 个");
                    }
                    if (authors > 0) {
                        if (builder.length() > 0) {
                            builder.append(" · ");
                        }
                        builder.append("博主 ").append(authors).append(" 位");
                    }
                    int minimum=AppSettings.minimumLikes(this);
                    if(minimum>0){
                        if(builder.length()>0)builder.append(" · ");
                        builder.append("至少 ").append(minimum).append(" 赞");
                    }
                    if (AppSettings.isFilterAdsEnabled(this)) {
                        if (builder.length() > 0) {
                            builder.append(" · ");
                        }
                        builder.append("推广过滤");
                    }
                    return builder.length() == 0 ? "未设置" : builder.toString();
                }

                private void refreshFilterSummary() {
                    if (this.filterSummaryView != null) {
                        this.filterSummaryView.setText(filterSummary());
                    }
                }

                /* 屏蔽关键词 / 屏蔽博主 / 过滤推广笔记，一页收完 */
                private void editMinimumLikes() {
                    int value=AppSettings.minimumLikes(this);
                    ActionPanel panel=new ActionPanel(this,"过滤低赞笔记","用于首页、发现和笔记搜索。只显示达到最低赞数的笔记，暂未显示赞数的笔记会先隐藏。");
                    EditText input=panel.field("最低点赞数，填 0 关闭",value>0?String.valueOf(value):"",InputType.TYPE_CLASS_NUMBER);
                    input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(9)});input.setSelectAllOnFocus(true);
                    panel.button("关闭过滤",false,()->{AppSettings.minimumLikes(this,0);refreshFilterSummary();panel.dialog.dismiss();});
                    panel.cancel();
                    panel.button("保存",true,()->{
                        String text=input.getText().toString().trim();
                        int min=text.isEmpty()?0:Integer.parseInt(text);
                        AppSettings.minimumLikes(this,min);refreshFilterSummary();panel.dialog.dismiss();
                        Toast.makeText(this,min==0?"低赞过滤已关闭":"只显示至少 "+min+" 赞的笔记",Toast.LENGTH_SHORT).show();
                    });
                    panel.show();
                }
                private void showFilterDialog() {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(14));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView title = new TextView(this);
                    title.setText("内容过滤");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("保存后，返回信息流即可看到筛选结果");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    hint.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(6);
                    card.addView(hint, hintParams);

                    LinearLayout rows = new LinearLayout(this);
                    rows.setOrientation(1);
                    rows.setBackground(roundedBackground(
                            ThemeColor.withAlpha(this.primaryText, 10), dp(14)));
                    LinearLayout.LayoutParams rowsParams = new LinearLayout.LayoutParams(-1, -2);
                    rowsParams.topMargin = dp(14);
                    card.addView(rows, rowsParams);

                    addInfoRow(rows, "屏蔽关键词",
                            keywordSummary(), true, new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    dialog.dismiss();
                                    SettingsActivity.this.showKeywordDialog();
                                }
                            });
                    addInfoRow(rows, "屏蔽博主", authorSummary(), true,
                            new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    dialog.dismiss();
                                    SettingsActivity.this.showAuthorDialog();
                                }
                            });
                    int minimum=AppSettings.minimumLikes(this);
                    addInfoRow(rows,"过滤低赞笔记",minimum==0?"关闭":"至少 "+minimum+" 赞",true,
                            v->{dialog.dismiss();editMinimumLikes();});
                    addSwitchRow(rows, "过滤推广笔记",
                            "信息流里带广告、赞助标注的直接隐藏",
                            AppSettings.isFilterAdsEnabled(this),
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public void onCheckedChanged(CompoundButton compoundButton, boolean enabled) {
                                    AppSettings.setFilterAdsEnabled(SettingsActivity.this, enabled);
                                    refreshFilterSummary();
                                }
                            });

                    Button done = new Button(this);
                    done.setText("完成");
                    done.setAllCaps(false);
                    done.setTextSize(15.0f);
                    done.setTextColor(ThemeColor.onPrimary(this.brandColor));
                    done.setBackground(roundedBackground(this.brandColor, dp(23)));
                    done.setStateListAnimator(null);
                    done.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    LinearLayout.LayoutParams doneParams = new LinearLayout.LayoutParams(-1, dp(44));
                    doneParams.topMargin = dp(16);
                    card.addView(done, doneParams);

                    dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                        @Override // android.content.DialogInterface.OnDismissListener
                        public void onDismiss(android.content.DialogInterface dialogInterface) {
                            refreshFilterSummary();
                        }
                    });
                    ScrollView scroller=new ScrollView(this);
                    roundScroller(scroller,cardBackground);
                    scroller.addView(card,-1,-2);
                    dialog.setContentView(scroller);
                    dialog.show(); ReadingSystemBars.dialog(dialog);
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.92f), -2);
                    }
                }

                /* 长按设置球跳哪儿：多账号 / 笔记工具，二选一 */
                private String ballLongPressName() {
                    return AppSettings.getBallLongPressAction(this) == AppSettings.BALL_LONG_ACCOUNTS
                            ? "多账号" : "笔记工具";
                }

                private void refreshBallLongPressSummary() {
                    if (this.ballLongPressSummaryView != null) {
                        this.ballLongPressSummaryView.setText(ballLongPressName());
                    }
                }

                private void showBallLongPressDialog() {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(12));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView title = new TextView(this);
                    title.setText("长按设置球打开");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("单击设置球仍然是进设置；这里只改长按那一下");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(6);
                    card.addView(hint, hintParams);

                    final int[] actions = {AppSettings.BALL_LONG_ACCOUNTS,
                            AppSettings.BALL_LONG_TOOLKIT};
                    final String[] names = {"多账号", "笔记工具"};
                    final String[] descs = {"长按设置球直接打开多账号面板",
                            "长按设置球打开笔记工具（默认）"};
                    final LinearLayout[] rows = new LinearLayout[actions.length];
                    final TextView[] ticks = new TextView[actions.length];
                    for (int i = 0; i < actions.length; i++) {
                        final int index = i;
                        LinearLayout row = new LinearLayout(this);
                        row.setOrientation(0);
                        row.setGravity(16);
                        row.setMinimumHeight(dp(58));
                        row.setPadding(dp(12), dp(4), dp(12), dp(4));
                        row.setClickable(true);
                        row.setFocusable(true);
                        LinearLayout texts = new LinearLayout(this);
                        texts.setOrientation(1);
                        TextView name = new TextView(this);
                        name.setText(names[i]);
                        name.setTextColor(this.primaryText);
                        name.setTextSize(14.0f);
                        texts.addView(name, new LinearLayout.LayoutParams(-1, -2));
                        TextView desc = new TextView(this);
                        desc.setText(descs[i]);
                        desc.setTextColor(this.secondaryText);
                        desc.setTextSize(11.0f);
                        LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(-1, -2);
                        descParams.topMargin = dp(1);
                        texts.addView(desc, descParams);
                        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
                        TextView tick = new TextView(this);
                        tick.setText("✓");
                        tick.setTextSize(15.0f);
                        tick.setTextColor(this.brandColor);
                        row.addView(tick, new LinearLayout.LayoutParams(-2, -2));
                        row.setOnClickListener(new View.OnClickListener() {
                            @Override // android.view.View.OnClickListener
                            public void onClick(View view) {
                                Haptics.play(view.getContext(), Haptics.TAP);
                                AppSettings.setBallLongPressAction(
                                        SettingsActivity.this, actions[index]);
                                for (int k = 0; k < rows.length; k++) {
                                    paintModeRow(rows[k], ticks[k], k == index);
                                }
                                refreshBallLongPressSummary();
                                toast("长按设置球 → " + names[index]);
                                dialog.dismiss();
                            }
                        });
                        rows[i] = row;
                        ticks[i] = tick;
                        cell_add: {
                            LinearLayout.LayoutParams rowParams =
                                    new LinearLayout.LayoutParams(-1, -2);
                            if (i > 0) {
                                rowParams.topMargin = dp(6);
                            }
                            card.addView(row, rowParams);
                        }
                    }
                    for (int i = 0; i < actions.length; i++) {
                        paintModeRow(rows[i], ticks[i],
                                actions[i] == AppSettings.getBallLongPressAction(this));
                    }
                    dialog.setContentView(card);
                    dialog.show(); ReadingSystemBars.dialog(dialog);
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.9f), -2);
                    }
                }

                private void showAppearanceDialog() {
                    final int startColor = this.brandColor;
                    final int startLogo = AppSettings.getTopLogoMode(this);

                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(14));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView title = new TextView(this);
                    title.setText("外观与主题");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    /* ---------- 主题色 ---------- */
                    final TextView colorValue = addPanelLabel(card, "主题色");
                    colorValue.setText(ThemeColor.presetName(this.brandColor));

                    final TextView[] circles = new TextView[ThemeColor.PRESETS.length];
                    final TextView[] labels = new TextView[ThemeColor.PRESETS.length];
                    int perRow = 4;
                    int rows = (ThemeColor.PRESETS.length + perRow - 1) / perRow;
                    for (int r = 0; r < rows; r++) {
                        LinearLayout row = new LinearLayout(this);
                        row.setOrientation(0);
                        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
                        if (r > 0) {
                            rowParams.topMargin = dp(6);
                        }
                        card.addView(row, rowParams);
                        for (int c = 0; c < perRow; c++) {
                            final int index = r * perRow + c;
                            if (index >= ThemeColor.PRESETS.length) {
                                row.addView(new View(this), new LinearLayout.LayoutParams(0, -2, 1.0f));
                                continue;
                            }
                            LinearLayout cell = new LinearLayout(this);
                            cell.setOrientation(1);
                            cell.setGravity(17);
                            cell.setPadding(0, dp(2), 0, dp(2));
                            cell.setClickable(true);
                            cell.setFocusable(true);
                            final TextView circle = new TextView(this);
                            circle.setGravity(17);
                            circle.setTextSize(15.0f);
                            final TextView label = new TextView(this);
                            label.setTextSize(11.0f);
                            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-2, -2);
                            labelParams.topMargin = dp(4);
                            cell.addView(circle, new LinearLayout.LayoutParams(dp(38), dp(38)));
                            cell.addView(label, labelParams);
                            cell.setOnClickListener(new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    Haptics.play(view.getContext(), Haptics.TAP);
                                    ThemeColor.setPrimary(SettingsActivity.this,
                                            ThemeColor.PRESETS[index]);
                                    SettingsActivity.this.brandColor = ThemeColor.PRESETS[index];
                                    for (int k = 0; k < circles.length; k++) {
                                        paintThemeCell(circles[k], labels[k],
                                                ThemeColor.PRESETS[k], k == index);
                                    }
                                    colorValue.setText(ThemeColor.PRESET_NAMES[index]);
                                }
                            });
                            circles[index] = circle;
                            labels[index] = label;
                            row.addView(cell, new LinearLayout.LayoutParams(0, -2, 1.0f));
                        }
                    }
                    for (int i = 0; i < circles.length; i++) {
                        paintThemeCell(circles[i], labels[i], ThemeColor.PRESETS[i],
                                ThemeColor.PRESETS[i] == this.brandColor);
                    }

                    /* 预设里没有想要的颜色时，自己去调 RGB */
                    LinearLayout customRow = new LinearLayout(this);
                    customRow.setOrientation(0);
                    customRow.setGravity(16);
                    customRow.setMinimumHeight(dp(48));
                    customRow.setPadding(dp(12), dp(6), dp(12), dp(6));
                    customRow.setBackground(roundedBackground(
                            ThemeColor.withAlpha(this.brandColor, 22), dp(14)));
                    customRow.setClickable(true);
                    customRow.setFocusable(true);
                    TextView customSwatch = new TextView(this);
                    GradientDrawable swatchShape = new GradientDrawable();
                    swatchShape.setShape(GradientDrawable.OVAL);
                    swatchShape.setColor(this.brandColor);
                    swatchShape.setStroke(dp(1), Color.argb(48, 0, 0, 0));
                    customSwatch.setBackground(swatchShape);
                    customRow.addView(customSwatch, new LinearLayout.LayoutParams(dp(22), dp(22)));
                    TextView customName = new TextView(this);
                    customName.setText("自定义颜色");
                    customName.setTextColor(this.primaryText);
                    customName.setTextSize(14.0f);
                    LinearLayout.LayoutParams customNameParams =
                            new LinearLayout.LayoutParams(0, -2, 1.0f);
                    customNameParams.leftMargin = dp(10);
                    customRow.addView(customName, customNameParams);
                    TextView customHex = new TextView(this);
                    customHex.setText(ThemeColor.toHex(this.brandColor));
                    customHex.setTextColor(this.secondaryText);
                    customHex.setTextSize(12.0f);
                    customHex.setTypeface(Typeface.MONOSPACE);
                    customRow.addView(customHex, new LinearLayout.LayoutParams(-2, -2));
                    customRow.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            suppressAppearanceRebuild = true;
                            dialog.dismiss();
                            SettingsActivity.this.showCustomColorDialog();
                        }
                    });
                    LinearLayout.LayoutParams customRowParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    customRowParams.topMargin = dp(10);
                    card.addView(customRow, customRowParams);

                    /* ---------- 2.2.8 莫奈取色（跟随壁纸） ---------- */
                    LinearLayout monetRow = new LinearLayout(this);
                    monetRow.setOrientation(0);
                    monetRow.setGravity(16);
                    monetRow.setMinimumHeight(dp(52));
                    monetRow.setPadding(dp(12), dp(4), dp(12), dp(4));
                    LinearLayout monetTexts = new LinearLayout(this);
                    monetTexts.setOrientation(1);
                    TextView monetName = new TextView(this);
                    monetName.setText("莫奈取色");
                    monetName.setTextColor(this.primaryText);
                    monetName.setTextSize(14.0f);
                    monetTexts.addView(monetName, new LinearLayout.LayoutParams(-1, -2));
                    TextView monetDesc = new TextView(this);
                    monetDesc.setText("主题色跟随系统壁纸，换壁纸自动变色");
                    monetDesc.setTextColor(this.secondaryText);
                    monetDesc.setTextSize(11.0f);
                    LinearLayout.LayoutParams monetDescParams = new LinearLayout.LayoutParams(-1, -2);
                    monetDescParams.topMargin = dp(1);
                    monetTexts.addView(monetDesc, monetDescParams);
                    monetRow.addView(monetTexts, new LinearLayout.LayoutParams(0, -2, 1.0f));
                    Switch monetSwitch = new Switch(this);
                    monetSwitch.setChecked(MonetColor.isEnabled(this));
                    int[][] monetStates = {new int[]{android.R.attr.state_checked}, new int[0]};
                    monetSwitch.setThumbTintList(new ColorStateList(monetStates,
                            new int[]{this.brandColor, Color.rgb(185, 185, 185)}));
                    monetSwitch.setTrackTintList(new ColorStateList(monetStates,
                            new int[]{ThemeColor.withAlpha(this.brandColor, 80),
                                    Color.argb(55, 140, 140, 140)}));
                    monetSwitch.setOnCheckedChangeListener(
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public void onCheckedChanged(CompoundButton compoundButton,
                                                             boolean enabled) {
                                    Haptics.play(compoundButton.getContext(), Haptics.TAP);
                                    MonetColor.setEnabled(SettingsActivity.this, enabled);
                                    /* 切换后立即重算整页主题色，不用等返回 */
                                    SettingsActivity.this.brandColor =
                                            ThemeColor.getPrimary(SettingsActivity.this);
                                    toast(enabled ? "已开启莫奈取色\n主题色跟随系统壁纸"
                                            : "已关闭莫奈取色\n恢复手动选择的主题色");
                                    /* 抑制面板关闭回调里的重复重建 */
                                    SettingsActivity.this.suppressAppearanceRebuild = true;
                                    SettingsActivity.this.rebuildPage();
                                }
                            });
                    monetRow.addView(monetSwitch, new LinearLayout.LayoutParams(-2, -2));
                    LinearLayout.LayoutParams monetRowParams = new LinearLayout.LayoutParams(-1, -2);
                    monetRowParams.topMargin = dp(8);
                    card.addView(monetRow, monetRowParams);

                    /* ---------- 完成 ---------- */
                    Button done = new Button(this);
                    done.setText("完成");
                    done.setAllCaps(false);
                    done.setTextSize(15.0f);
                    done.setTextColor(ThemeColor.onPrimary(this.brandColor));
                    done.setBackground(roundedBackground(this.brandColor, dp(23)));
                    done.setStateListAnimator(null);
                    done.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    LinearLayout.LayoutParams doneParams = new LinearLayout.LayoutParams(-1, dp(44));
                    doneParams.topMargin = dp(18);
                    card.addView(done, doneParams);

                    dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                        @Override // android.content.DialogInterface.OnDismissListener
                        public void onDismiss(android.content.DialogInterface dialogInterface) {
                            if (suppressAppearanceRebuild) {
                                suppressAppearanceRebuild = false;
                                return;
                            }
                            boolean colorChanged = SettingsActivity.this.brandColor != startColor;
                            boolean logoChanged = AppSettings.getTopLogoMode(SettingsActivity.this)
                                    != startLogo;
                            if (colorChanged) {
                                /* 换主题色要整页重画一次，摘要和配色才会一起对上 */
                                rebuildPage();
                            } else if (logoChanged) {
                                refreshAppearanceSummary();
                            }
                        }
                    });

                    ScrollView scroller = new ScrollView(this);
                    scroller.setFillViewport(false);
                    roundScroller(scroller, this.cardBackground);
                    scroller.addView(card, new ScrollView.LayoutParams(-1, -2));
                    dialog.setContentView(scroller);
                    dialog.show(); ReadingSystemBars.dialog(dialog);
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.92f),
                                Math.round(getResources().getDisplayMetrics().heightPixels * 0.86f));
                    }
                }

                /* 三选一行（顶部 Logo 用）：选中行铺一层主题色浅底 + 右侧勾 */
                private void paintModeRow(LinearLayout row, TextView tick, boolean selected) {
                    row.setBackground(selected
                            ? roundedBackground(ThemeColor.withAlpha(this.brandColor, 26), dp(12))
                            : null);
                    tick.setVisibility(selected ? View.VISIBLE : View.INVISIBLE);
                }

                /* 护眼模式：开关 + 强度 + 颜色都在一个面板里，改一项立刻能看到 */
                private void showEyeCareDialog() {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(14));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView title = new TextView(this);
                    title.setText("护眼模式");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("整屏盖一层护眼色，网页和界面同时生效；强度和颜色都在这里调");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    hint.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(6);
                    card.addView(hint, hintParams);

                    /* 开关 */
                    LinearLayout switchRow = new LinearLayout(this);
                    switchRow.setOrientation(0);
                    switchRow.setGravity(16);
                    switchRow.setMinimumHeight(dp(52));
                    switchRow.setPadding(dp(12), dp(4), dp(12), dp(4));
                    TextView switchName = new TextView(this);
                    switchName.setText("开启护眼模式");
                    switchName.setTextColor(this.primaryText);
                    switchName.setTextSize(14.0f);
                    switchRow.addView(switchName, new LinearLayout.LayoutParams(0, -2, 1.0f));
                    final Switch toggle = new Switch(this);
                    toggle.setChecked(AppSettings.isEyeCareEnabled(this));
                    int[][] states = {new int[]{android.R.attr.state_checked}, new int[0]};
                    toggle.setThumbTintList(new ColorStateList(states,
                            new int[]{this.brandColor, Color.rgb(185, 185, 185)}));
                    toggle.setTrackTintList(new ColorStateList(states,
                            new int[]{ThemeColor.withAlpha(this.brandColor, 80),
                                    Color.argb(55, 140, 140, 140)}));
                    toggle.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                        @Override // android.widget.CompoundButton.OnCheckedChangeListener
                        public void onCheckedChanged(CompoundButton compoundButton, boolean enabled) {
                            Haptics.play(compoundButton.getContext(), Haptics.TAP);
                            AppSettings.setEyeCareEnabled(SettingsActivity.this, enabled);
                            appEyeCare();
                            refreshEyeCareSummary();
                        }
                    });
                    switchRow.addView(toggle, new LinearLayout.LayoutParams(-2, -2));
                    LinearLayout.LayoutParams switchRowParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    switchRowParams.topMargin = dp(10);
                    card.addView(switchRow, switchRowParams);

                    /* 强度 */
                    final TextView strengthValue = addPanelLabel(card, "强度");
                    strengthValue.setText(AppSettings.eyeCareStrengthName(this));
                    SeekBar bar = new SeekBar(this);
                    bar.setMax(55);
                    bar.setProgress(AppSettings.getEyeCareStrength(this) - 5);
                    bar.setProgressTintList(ColorStateList.valueOf(this.brandColor));
                    bar.setThumbTintList(ColorStateList.valueOf(this.brandColor));
                    bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                        @Override // android.widget.SeekBar.OnSeekBarChangeListener
                        public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                            int percent = progress + 5;
                            AppSettings.setEyeCareStrength(SettingsActivity.this, percent);
                            strengthValue.setText(percent + "%");
                            appEyeCare();
                            refreshEyeCareSummary();
                        }

                        @Override // android.widget.SeekBar.OnSeekBarChangeListener
                        public void onStartTrackingTouch(SeekBar seekBar) {
                        }

                        @Override // android.widget.SeekBar.OnSeekBarChangeListener
                        public void onStopTrackingTouch(SeekBar seekBar) {
                        }
                    });
                    card.addView(bar, new LinearLayout.LayoutParams(-1, dp(36)));

                    /* 颜色 */
                    final TextView colorValue = addPanelLabel(card, "颜色");
                    colorValue.setText(AppSettings.eyeCareColorName(this));
                    final View[] swatches = new View[AppSettings.EYE_CARE_PRESETS.length];
                    LinearLayout presetRow = new LinearLayout(this);
                    presetRow.setOrientation(0);
                    for (int i = 0; i < AppSettings.EYE_CARE_PRESETS.length; i++) {
                        final int preset = AppSettings.EYE_CARE_PRESETS[i];
                        final int presetIndex = i;
                        final View swatch = new View(this);
                        swatch.setBackground(swatchBackground(preset,
                                (preset & 0x00FFFFFF)
                                        == (AppSettings.getEyeCareColor(this) & 0x00FFFFFF)));
                        LinearLayout.LayoutParams swatchParams =
                                new LinearLayout.LayoutParams(0, dp(40), 1.0f);
                        if (i > 0) {
                            swatchParams.leftMargin = dp(8);
                        }
                        swatch.setClickable(true);
                        swatch.setOnClickListener(new View.OnClickListener() {
                            @Override // android.view.View.OnClickListener
                            public void onClick(View view) {
                                Haptics.play(view.getContext(), Haptics.TAP);
                                AppSettings.setEyeCareColor(SettingsActivity.this, preset);
                                refreshSwatches(swatches, preset);
                                colorValue.setText(
                                        AppSettings.EYE_CARE_PRESET_NAMES[presetIndex]);
                                appEyeCare();
                                refreshEyeCareSummary();
                            }
                        });
                        swatches[i] = swatch;
                        presetRow.addView(swatch, swatchParams);
                    }
                    card.addView(presetRow, new LinearLayout.LayoutParams(-1, -2));

                    TextView customColor = new TextView(this);
                    customColor.setText("自定义颜色（色相 / 饱和度 / 明度）");
                    customColor.setTextColor(this.brandColor);
                    customColor.setTextSize(13.0f);
                    customColor.setPadding(dp(2), dp(12), dp(2), dp(2));
                    customColor.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                            SettingsActivity.this.showEyeCareColorDialog();
                        }
                    });
                    card.addView(customColor, new LinearLayout.LayoutParams(-1, -2));

                    Button done = new Button(this);
                    done.setText("完成");
                    done.setAllCaps(false);
                    done.setTextSize(15.0f);
                    done.setTextColor(ThemeColor.onPrimary(this.brandColor));
                    done.setBackground(roundedBackground(this.brandColor, dp(23)));
                    done.setStateListAnimator(null);
                    done.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    LinearLayout.LayoutParams doneParams = new LinearLayout.LayoutParams(-1, dp(44));
                    doneParams.topMargin = dp(16);
                    card.addView(done, doneParams);

                    dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                        @Override // android.content.DialogInterface.OnDismissListener
                        public void onDismiss(android.content.DialogInterface dialogInterface) {
                            appEyeCare();
                            refreshEyeCareSummary();
                        }
                    });

                    dialog.setContentView(card);
                    dialog.show(); ReadingSystemBars.dialog(dialog);
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.92f), -2);
                    }
                }

                /* 护眼行：左边标题+摘要可点开面板，右边开关只负责快速开关 */
                private void addEyeCareRow(LinearLayout card) {
                    if (card.getChildCount() > 0) {
                        View divider = new View(this);
                        divider.setBackgroundColor(this.dividerColor);
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(1));
                        lp.leftMargin = dp(16);
                        lp.rightMargin = dp(16);
                        card.addView(divider, lp);
                    }
                    LinearLayout row = new LinearLayout(this);
                    row.setOrientation(0);
                    row.setGravity(16);
                    row.setMinimumHeight(dp(56));
                    row.setPadding(dp(16), 0, dp(12), 0);

                    LinearLayout texts = new LinearLayout(this);
                    texts.setOrientation(1);
                    texts.setPadding(0, dp(8), 0, dp(8));
                    texts.setClickable(true);
                    texts.setFocusable(true);
                    TextView name = new TextView(this);
                    name.setText("护眼模式");
                    name.setTextColor(this.primaryText);
                    name.setTextSize(15.0f);
                    texts.addView(name, new LinearLayout.LayoutParams(-1, -2));
                    this.eyeCareSummaryView = new TextView(this);
                    this.eyeCareSummaryView.setText(eyeCareSummary());
                    this.eyeCareSummaryView.setTextColor(this.secondaryText);
                    this.eyeCareSummaryView.setTextSize(12.0f);
                    this.eyeCareSummaryView.setMaxLines(1);
                    this.eyeCareSummaryView.setEllipsize(TextUtils.TruncateAt.END);
                    LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(-1, -2);
                    subParams.topMargin = dp(2);
                    texts.addView(this.eyeCareSummaryView, subParams);
                    texts.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            Haptics.play(view.getContext(), Haptics.TAP);
                            showEyeCareDialog();
                        }
                    });
                    row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));

                    Switch toggle = new Switch(this);
                    toggle.setChecked(AppSettings.isEyeCareEnabled(this));
                    int[][] states = {new int[]{android.R.attr.state_checked}, new int[0]};
                    toggle.setThumbTintList(new ColorStateList(states,
                            new int[]{this.brandColor, Color.rgb(185, 185, 185)}));
                    toggle.setTrackTintList(new ColorStateList(states,
                            new int[]{ThemeColor.withAlpha(this.brandColor, 80),
                                    Color.argb(55, 140, 140, 140)}));
                    toggle.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                        @Override // android.widget.CompoundButton.OnCheckedChangeListener
                        public void onCheckedChanged(CompoundButton compoundButton, boolean enabled) {
                            Haptics.play(compoundButton.getContext(), Haptics.TAP);
                            AppSettings.setEyeCareEnabled(SettingsActivity.this, enabled);
                            appEyeCare();
                            refreshEyeCareSummary();
                        }
                    });
                    row.addView(toggle, new LinearLayout.LayoutParams(-2, -2));
                    card.addView(row, new LinearLayout.LayoutParams(-1, -2));
                }

/* 1168 */      private GradientDrawable roundedBackground(int i, int i2) {
/* 1169 */          GradientDrawable gradientDrawable = new GradientDrawable();
/* 1170 */          gradientDrawable.setColor(i);
/* 1171 */          gradientDrawable.setCornerRadius(i2);
/* 1172 */          return gradientDrawable;
                }

/* 1175 */      private int dp(int i) {
/* 1176 */          return Math.round(i * getResources().getDisplayMetrics().density);
                }
            }


