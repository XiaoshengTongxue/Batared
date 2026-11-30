            package com.codex.xhsweb;

            import android.app.Activity;
            import android.app.Dialog;
            import android.content.ActivityNotFoundException;
            import android.content.ClipData;
            import android.content.ClipboardManager;
            import android.content.ContentValues;
            import android.content.Intent;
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
                private static final int DISPLAY_BUILD_NUMBER = 211;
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
                private TextView bottomBarSummaryView;
                private TextView topLogoSummaryView;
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
/* 75 */            this.darkMode = getIntent().getBooleanExtra("extra_dark_mode", false);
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
/* 81 */            configureWindow();
/* 82 */            FrameLayout root = new FrameLayout(this);
                    root.addView(buildScreen(), new FrameLayout.LayoutParams(-1, -1));
                    this.fireworksOverlay = new FireworksOverlayView(this);
                    root.addView(this.fireworksOverlay,
                            new FrameLayout.LayoutParams(-1, -1));
                    setContentView(root);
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
/* 98 */            window.getDecorView().setSystemUiVisibility(i);
                }

/* 101 */       private LinearLayout buildScreen() {
/* 102 */           LinearLayout linearLayout = new LinearLayout(this);
/* 103 */           linearLayout.setOrientation(1);
/* 104 */           linearLayout.setBackgroundColor(this.pageBackground);
/* 106 */           linearLayout.addView(buildTopBar());
/* 108 */           ScrollView scrollView = new ScrollView(this);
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
/* 165 */           addSectionTitle(linearLayout2, "浏览设置");
/* 166 */           LinearLayout linearLayoutCreateCard2 = createCard();
                    addInfoRow(linearLayoutCreateCard2, "主题色",
                            ThemeColor.presetName(this.brandColor), true, new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    SettingsActivity.this.showThemeColorDialog();
                                }
                            });
                    /* 1.6.17 顶部 logo：字标 / 官方 logo 跟随主题色 / 官方 logo 原色 */
                    this.topLogoSummaryView = addInfoRow(linearLayoutCreateCard2, "顶部 Logo",
                            AppSettings.topLogoModeName(
                                    AppSettings.getTopLogoMode(this)), true,
                            new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    SettingsActivity.this.showTopLogoDialog();
                                }
                            });
/* 167 */           addSwitchRow(linearLayoutCreateCard2, "沉浸浏览Beta", "打开笔记时全屏展示图片和视频", AppSettings.isImmersiveBrowsingEnabled(this), new CompoundButton.OnCheckedChangeListener() { // from class: com.codex.xhsweb.SettingsActivity.1
                        @Override // android.widget.CompoundButton.OnCheckedChangeListener
/* 175 */               public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                            String str;
/* 176 */                   AppSettings.setImmersiveBrowsingEnabled(SettingsActivity.this, z);
/* 178 */                   SettingsActivity settingsActivity = SettingsActivity.this;
/* 180 */                   if (z) {
/* 181 */                       str = "已开启 沉浸浏览Beta";
                            } else {
/* 182 */                       str = "已关闭 沉浸浏览Beta";
                            }
/* 183 */                   Toast.makeText(settingsActivity, str, 0).show();
                        }
                    });
                    addSwitchRow(linearLayoutCreateCard2, "下滑隐藏底栏",
                            "向下滚动时自动隐藏，向上滚动立即显示",
                            AppSettings.isHideBottomBarOnScroll(this),
                            new CompoundButton.OnCheckedChangeListener() {
                                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                                public void onCheckedChanged(CompoundButton compoundButton, boolean enabled) {
                                    AppSettings.setHideBottomBarOnScroll(
                                            SettingsActivity.this, enabled);
                                    Toast.makeText(SettingsActivity.this,
                                            enabled ? "已开启下滑隐藏底栏" : "已关闭下滑隐藏底栏",
                                            Toast.LENGTH_SHORT).show();
                                }
                            });
                    this.bottomBarSummaryView = addInfoRow(linearLayoutCreateCard2, "底栏设置",
                            bottomBarSummary(), true, new View.OnClickListener() {
                                @Override // android.view.View.OnClickListener
                                public void onClick(View view) {
                                    SettingsActivity.this.showBottomBarSettingsDialog();
                                }
                            });
/* 186 */           linearLayout2.addView(linearLayoutCreateCard2, new LinearLayout.LayoutParams(-1, -2));
/* 190 */           addSectionTitle(linearLayout2, "使用与支持");
/* 191 */           LinearLayout linearLayoutCreateCard3 = createCard();
/* 192 */           addCurrentVersionRow(linearLayoutCreateCard3);
/* 203 */           addInfoRow(linearLayoutCreateCard3, "悬浮球设置", "查看", true, new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.3
                        @Override // android.view.View.OnClickListener
/* 210 */               public void onClick(View view) {
/* 47 */                    SettingsActivity.this.showFloatingBallSettingsDialog();
                        }
                    });
/* 214 */           addInfoRow(linearLayoutCreateCard3, "下载管理", "查看", true, new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.4
                        @Override // android.view.View.OnClickListener
/* 221 */               public void onClick(View view) {
/* 222 */                   Intent intent = new Intent(SettingsActivity.this, (Class<?>) DownloadManagerActivity.class);
/* 225 */                   intent.putExtra("extra_dark_mode", SettingsActivity.this.darkMode);
/* 228 */                   SettingsActivity.this.startActivity(intent);
                        }
                    });
/* 231 */           addInfoRow(linearLayoutCreateCard3, "导出日志", "分享/保存", true, new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.5
                        @Override // android.view.View.OnClickListener
/* 238 */               public void onClick(View view) {
/* 47 */                    SettingsActivity.this.exportLog();
                        }
                    });
/* 242 */           addInfoRow(linearLayoutCreateCard3, "使用说明与免责声明", "查看", true, new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.6
                        @Override // android.view.View.OnClickListener
/* 249 */               public void onClick(View view) {
/* 47 */                    SettingsActivity.this.showAgreementDialog();
                        }
                    });
/* 253 */           addInfoRow(linearLayoutCreateCard3, "官方 QQ 群", getString(R.string.official_qq_group), true, new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.7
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
/* 2.1.0 */        addInfoRow(linearLayoutCreateCard3, "项目支持", "项目赞助 / 技术支持", true, new View.OnClickListener() {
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
/* 291 */           textView5.setText("以后长按底栏「主页」可再次进入设置");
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
/* 305 */           linearLayout.setPadding(dp(8), 0, dp(16), 0);
/* 308 */           linearLayout.setBackgroundColor(this.pageBackground);
/* 309 */           linearLayout.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(56)));
/* 312 */           ImageView imageView = new ImageView(this);
/* 313 */           imageView.setImageResource(R.drawable.ic_back);
/* 314 */           imageView.setImageTintList(ColorStateList.valueOf(this.primaryText));
/* 315 */           imageView.setContentDescription("返回");
/* 316 */           imageView.setClickable(true);
/* 317 */           imageView.setFocusable(true);
/* 318 */           imageView.setOnClickListener(new View.OnClickListener() { // from class: com.codex.xhsweb.SettingsActivity.9
                        @Override // android.view.View.OnClickListener
/* 320 */               public void onClick(View view) {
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
/* 383 */           if (z && onClickListener != null) {
/* 384 */               linearLayout2.setOnClickListener(onClickListener);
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
/* 436 */           LinearLayout linearLayout2 = new LinearLayout(this);
/* 437 */           linearLayout2.setOrientation(0);
/* 438 */           linearLayout2.setGravity(16);
/* 439 */           linearLayout2.setMinimumHeight(dp(66));
/* 440 */           linearLayout2.setPadding(dp(16), dp(8), dp(12), dp(8));
/* 442 */           LinearLayout linearLayout3 = new LinearLayout(this);
/* 443 */           linearLayout3.setOrientation(1);
/* 445 */           TextView textView = new TextView(this);
/* 446 */           textView.setText(str);
/* 447 */           textView.setTextColor(this.primaryText);
/* 448 */           textView.setTextSize(15.0f);
/* 449 */           linearLayout3.addView(textView, new LinearLayout.LayoutParams(-1, -2));
/* 453 */           TextView textView2 = new TextView(this);
/* 454 */           textView2.setText(str2);
/* 455 */           textView2.setTextColor(this.secondaryText);
/* 456 */           textView2.setTextSize(12.0f);
/* 457 */           LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
/* 460 */           layoutParams2.topMargin = dp(2);
/* 461 */           linearLayout3.addView(textView2, layoutParams2);
/* 463 */           linearLayout2.addView(linearLayout3, new LinearLayout.LayoutParams(0, -2, 1.0f));
/* 466 */           Switch r11 = new Switch(this);
/* 467 */           r11.setChecked(z);
/* 437 */           int[][] iArr = {new int[]{android.R.attr.state_checked}, new int[0]};
/* 472 */           r11.setThumbTintList(new ColorStateList(iArr, new int[]{this.brandColor, Color.rgb(185, 185, 185)}));
/* 475 */           r11.setTrackTintList(new ColorStateList(iArr, new int[]{ThemeColor.withAlpha(this.brandColor, 80), Color.argb(55, 140, 140, 140)}));
/* 481 */           r11.setOnCheckedChangeListener(onCheckedChangeListener);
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
                    new android.app.AlertDialog.Builder(this)
                            .setTitle("更新提示")
                            .setItems(items, new android.content.DialogInterface.OnClickListener() {
                                @Override // android.content.DialogInterface.OnClickListener
                                public void onClick(android.content.DialogInterface dialogInterface, int which) {
                                    if (hasSkipped && which == 0) {
                                        AppSettings.clearSkippedUpdateVersion(SettingsActivity.this);
                                        refreshUpdateRowState();
                                        Toast.makeText(SettingsActivity.this,
                                                "已取消跳过，下次进入会重新提示",
                                                Toast.LENGTH_SHORT).show();
                                        return;
                                    }
                                    if (AppSettings.isUpdatePromptDisabled(SettingsActivity.this)) {
                                        showEnableUpdatePromptDialog();
                                    } else {
                                        showDisableUpdatePromptDialog();
                                    }
                                }
                            })
                            .show();
                }

                private void showEnableUpdatePromptDialog() {
                    new android.app.AlertDialog.Builder(this)
                            .setTitle("重新开启更新提示")
                            .setMessage("开启后，检测到新版本时会再次弹出更新窗口。")
                            .setPositiveButton("开启", new android.content.DialogInterface.OnClickListener() {
                                @Override // android.content.DialogInterface.OnClickListener
                                public void onClick(android.content.DialogInterface dialogInterface, int i) {
                                    AppSettings.setUpdatePromptDisabled(SettingsActivity.this, false);
                                    refreshUpdateRowState();
                                    Toast.makeText(SettingsActivity.this, "已重新开启更新提示",
                                            Toast.LENGTH_SHORT).show();
                                }
                            })
                            .setNegativeButton("取消", null)
                            .show();
                }

                /* 2.0.6：总开关的关闭入口挪到长按。弹窗里的「跳过此版本」只影响那一版。 */
                private void showDisableUpdatePromptDialog() {
                    new android.app.AlertDialog.Builder(this)
                            .setTitle("关闭更新提示")
                            .setMessage("关闭后即使发布了新版本也不会再弹窗，"
                                    + "检查更新也会一起停用。\n"
                                    + "只是不想被打断的话，可以留在更新弹窗里点「跳过此版本」。")
                            .setPositiveButton("关闭", new android.content.DialogInterface.OnClickListener() {
                                @Override // android.content.DialogInterface.OnClickListener
                                public void onClick(android.content.DialogInterface dialogInterface, int i) {
                                    AppSettings.setUpdatePromptDisabled(SettingsActivity.this, true);
                                    refreshUpdateRowState();
                                    Toast.makeText(SettingsActivity.this, "已关闭更新提示，长按可重新开启",
                                            Toast.LENGTH_SHORT).show();
                                }
                            })
                            .setNegativeButton("取消", null)
                            .show();
                }

/* 492 */       private String getVersionLabel() {
                    try {
/* 494 */               return getPackageManager().getPackageInfo(getPackageName(), 0).versionName + " (" + DISPLAY_BUILD_NUMBER + ")";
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
                                StringBuilder builder = new StringBuilder();
                                try (BufferedReader reader = new BufferedReader(
                                        new InputStreamReader(connection.getInputStream(), "UTF-8"))) {
                                    String line;
                                    while ((line = reader.readLine()) != null) {
                                        builder.append(line);
                                    }
                                }
                                UpdateConfig config = UpdateConfig.parse(builder.toString());
                                final String latestVersion = config.latestVersion;
                                final String notice = config.notice;
                                AppLog.i("Update", "manual current=" + currentVersionName
                                        + " latest=" + latestVersion + " noticeLength=" + notice.length());
                                final boolean hasUpdate = !latestVersion.isEmpty()
                                        && compareVersions(currentVersionName, latestVersion) < 0;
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
/* 630 */           String string = getString(R.string.official_qq_group);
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
/* 652 */       public void exportLog() {
                    try {
                        File fileCreateExportFile = AppLog.createExportFile(this);
/* 653 */               AppLog.i("Settings", "export log " + fileCreateExportFile.getAbsolutePath());
/* 655 */               Uri uriForFile = LogFileProvider.getUriForFile(this, fileCreateExportFile);
/* 656 */               Intent intent = new Intent("android.intent.action.SEND");
/* 657 */               intent.setType("text/plain");
/* 658 */               intent.putExtra("android.intent.extra.STREAM", uriForFile);
/* 659 */               intent.putExtra("android.intent.extra.SUBJECT", "Batared 运行日志");
/* 660 */               intent.addFlags(1);
/* 661 */               startActivity(Intent.createChooser(intent, "导出日志"));
                    } catch (Exception e) {
/* 653 */               AppLog.e("Settings", "export log failed", e);
/* 667 */               Toast.makeText(this, "导出失败：" + e.getMessage(), 1).show();
                    }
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
/* 692 */           textView2.setText("下载悬浮球与设置悬浮球可分别控制");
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
/* 722 */                       str = "已关闭下载悬浮球\n可点击设置悬浮球或长按底栏「主页」进入设置";
                            }
/* 724 */                   Toast.makeText(settingsActivity, str, !z ? 1 : 0).show();
                        }
                    });
/* 727 */           addSwitchRow(linearLayout2, "允许拖动下载悬浮球", "关闭后下载悬浮球固定在右下角", AppSettings.isFloatingBallDraggable(this), new CompoundButton.OnCheckedChangeListener() { // from class: com.codex.xhsweb.SettingsActivity.12
                        @Override // android.widget.CompoundButton.OnCheckedChangeListener
/* 735 */               public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
/* 736 */                   AppSettings.setFloatingBallDraggable(SettingsActivity.this, z);
                        }
                    });
/* 740 */           addSwitchRow(linearLayout2, "点击震动反馈", "点下载球时短震，下载成功两下、失败一下", AppSettings.isHapticFeedbackEnabled(this), new CompoundButton.OnCheckedChangeListener() { // from class: com.codex.xhsweb.SettingsActivity.12b
                        @Override // android.widget.CompoundButton.OnCheckedChangeListener
/* 2.0.9 */            public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                            AppSettings.setHapticFeedbackEnabled(SettingsActivity.this, z);
                            if (z) {
                                Haptics.play(SettingsActivity.this, Haptics.DONE);
                            }
                        }
                    });
/* 740 */           addSwitchRow(linearLayout2, "显示设置悬浮球", "默认开启；点击悬浮球进入设置", AppSettings.isSettingsBallEnabled(this), new CompoundButton.OnCheckedChangeListener() { // from class: com.codex.xhsweb.SettingsActivity.13
                        @Override // android.widget.CompoundButton.OnCheckedChangeListener
/* 748 */               public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                            String str;
/* 749 */                   AppSettings.setSettingsBallEnabled(SettingsActivity.this, z);
/* 751 */                   SettingsActivity settingsActivity = SettingsActivity.this;
/* 753 */                   if (z) {
/* 754 */                       str = "已显示设置悬浮球";
                            } else {
/* 755 */                       str = "已关闭设置悬浮球\n长按底栏「主页」可再次进入设置";
                            }
/* 757 */                   Toast.makeText(settingsActivity, str, !z ? 1 : 0).show();
                        }
                    });
/* 760 */           addSwitchRow(linearLayout2, "允许拖动设置悬浮球", "关闭后设置悬浮球固定在右下角", AppSettings.isSettingsBallDraggable(this), new CompoundButton.OnCheckedChangeListener() { // from class: com.codex.xhsweb.SettingsActivity.14
                        @Override // android.widget.CompoundButton.OnCheckedChangeListener
/* 768 */               public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
/* 769 */                   AppSettings.setSettingsBallDraggable(SettingsActivity.this, z);
                        }
                    });
/* 773 */           linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, -2));
/* 777 */           Button button = new Button(this);
/* 778 */           button.setText("关闭");
/* 779 */           button.setTextColor(-1);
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
/* 797 */           dialog.show();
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
                    return builder.length() == 0 ? "仅首页与主页" : builder.toString();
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
                        this.bottomBarSummaryView.setText(bottomBarSummary());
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

                /* JADX INFO: Access modifiers changed from: private */
                /* 1.6.13 主题色选择：选中后立即重建设置页，主界面返回时同步刷新 */
                public void showThemeColorDialog() {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(14));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView title = new TextView(this);
                    title.setText("主题色");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("底栏、设置页、顶部 logo 和笔记卡片描边会一起换成这个颜色。"
                            + "「默认」是加入主题色功能之前的原始状态。");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    hint.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(6);
                    hintParams.bottomMargin = dp(14);
                    card.addView(hint, hintParams);

                    int perRow = 4;
                    int total = ThemeColor.PRESETS.length;
                    int rows = (total + perRow - 1) / perRow;
                    for (int r = 0; r < rows; r++) {
                        LinearLayout row = new LinearLayout(this);
                        row.setOrientation(0);
                        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
                        if (r > 0) {
                            rowParams.topMargin = dp(14);
                        }
                        card.addView(row, rowParams);
                        for (int c = 0; c < perRow; c++) {
                            int index = r * perRow + c;
                            LinearLayout.LayoutParams cellParams =
                                    new LinearLayout.LayoutParams(0, -2, 1.0f);
                            if (index < total) {
                                row.addView(createThemeColorCell(dialog,
                                        ThemeColor.PRESETS[index],
                                        ThemeColor.PRESET_NAMES[index]), cellParams);
                            } else {
                                row.addView(new View(this), cellParams);
                            }
                        }
                    }

                    /* 2.0.5：预设里没有想要的颜色时，自己调 RGB */
                    LinearLayout customRow = new LinearLayout(this);
                    customRow.setOrientation(0);
                    customRow.setGravity(16);
                    customRow.setMinimumHeight(dp(54));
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
                    customRow.addView(customSwatch, new LinearLayout.LayoutParams(dp(26), dp(26)));

                    LinearLayout customTexts = new LinearLayout(this);
                    customTexts.setOrientation(1);
                    TextView customName = new TextView(this);
                    customName.setText("自定义颜色");
                    customName.setTextColor(this.primaryText);
                    customName.setTextSize(15.0f);
                    customTexts.addView(customName, new LinearLayout.LayoutParams(-1, -2));
                    TextView customDesc = new TextView(this);
                    customDesc.setText("预设里没有想要的？自己调 RGB 或填色号");
                    customDesc.setTextColor(this.secondaryText);
                    customDesc.setTextSize(12.0f);
                    LinearLayout.LayoutParams customDescParams = new LinearLayout.LayoutParams(-1, -2);
                    customDescParams.topMargin = dp(2);
                    customTexts.addView(customDesc, customDescParams);
                    LinearLayout.LayoutParams customTextParams =
                            new LinearLayout.LayoutParams(0, -2, 1.0f);
                    customTextParams.leftMargin = dp(12);
                    customRow.addView(customTexts, customTextParams);

                    TextView customHex = new TextView(this);
                    customHex.setText(ThemeColor.toHex(this.brandColor));
                    customHex.setTextColor(this.secondaryText);
                    customHex.setTextSize(13.0f);
                    customHex.setTypeface(Typeface.MONOSPACE);
                    customRow.addView(customHex, new LinearLayout.LayoutParams(-2, -2));

                    customRow.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                            SettingsActivity.this.showCustomColorDialog();
                        }
                    });
                    LinearLayout.LayoutParams customRowParams =
                            new LinearLayout.LayoutParams(-1, -2);
                    customRowParams.topMargin = dp(16);
                    card.addView(customRow, customRowParams);

                    TextView done = new TextView(this);
                    done.setText("完成");
                    done.setTextColor(this.secondaryText);
                    done.setTextSize(14.0f);
                    done.setGravity(17);
                    done.setPadding(0, dp(16), 0, dp(4));
                    done.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    card.addView(done, new LinearLayout.LayoutParams(-1, -2));

                    /* 2.0.5：多了「自定义颜色」一行，小屏上可能超出，套一层滚动兜底 */
                    ScrollView scroller = new ScrollView(this);
                    scroller.setFillViewport(false);
                    scroller.addView(card, new ScrollView.LayoutParams(-1, -2));
                    dialog.setContentView(scroller);
                    dialog.show();
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.9f), -2);
                    }
                }

                /* 1.6.17 顶部 logo 模式选择：字标 / 官方 logo 跟随主题色 / 官方 logo 原色 */
                public void showTopLogoDialog() {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(1);
                    card.setPadding(dp(20), dp(20), dp(20), dp(10));
                    card.setBackground(roundedBackground(this.cardBackground, dp(20)));

                    TextView title = new TextView(this);
                    title.setText("顶部 Logo");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    card.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("选「跟随主题色」时，官方 logo 的图形用当前主题色填充，换色即时同步；"
                            + "选「原色」则完全恢复站点原本的红色 logo。");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    hint.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(6);
                    hintParams.bottomMargin = dp(10);
                    card.addView(hint, hintParams);

                    int current = AppSettings.getTopLogoMode(this);
                    /* 2.0.2：点选后就地刷新选中态，不再 recreate() 整页重建（避免闪动） */
                    final java.util.List<Runnable> refreshers = new java.util.ArrayList<>();
                    card.addView(createLogoOptionRow(dialog, refreshers, AppSettings.LOGO_MODE_WORDMARK,
                            "Batared 字标", "用文字代替站点 logo，颜色跟随主题色", current));
                    card.addView(createLogoOptionRow(dialog, refreshers, AppSettings.LOGO_MODE_OFFICIAL_TINT,
                            "官方 logo · 跟随主题色", "恢复官方图形，图形用主题色填充", current));
                    card.addView(createLogoOptionRow(dialog, refreshers, AppSettings.LOGO_MODE_OFFICIAL_ORIGINAL,
                            "官方 logo · 原色", "完全恢复站点原始红色 logo", current));

                    TextView done = new TextView(this);
                    done.setText("取消");
                    done.setTextColor(this.secondaryText);
                    done.setTextSize(14.0f);
                    done.setGravity(17);
                    done.setPadding(0, dp(14), 0, dp(6));
                    done.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    card.addView(done, new LinearLayout.LayoutParams(-1, -2));

                    dialog.setContentView(card);
                    dialog.show();
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.88f), -2);
                    }
                }

                private View createLogoOptionRow(final Dialog dialog,
                        final java.util.List<Runnable> refreshers, final int mode,
                        String name, String desc, int current) {
                    boolean selected = mode == current;
                    final LinearLayout row = new LinearLayout(this);
                    row.setOrientation(0);
                    row.setGravity(16);
                    row.setMinimumHeight(dp(58));
                    row.setPadding(dp(12), dp(8), dp(12), dp(8));
                    row.setClickable(true);
                    row.setFocusable(true);
                    if (selected) {
                        row.setBackground(roundedBackground(
                                ThemeColor.withAlpha(this.brandColor, 26), dp(14)));
                    }
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            if (mode == AppSettings.getTopLogoMode(SettingsActivity.this)) {
                                return;
                            }
                            AppSettings.setTopLogoMode(SettingsActivity.this, mode);
                            /* 就地刷新三行的选中态（不整页重绘），再延迟关闭，让勾选反馈可见 */
                            for (int i = 0; i < refreshers.size(); i++) {
                                refreshers.get(i).run();
                            }
                            view.postDelayed(new Runnable() {
                                @Override // java.lang.Runnable
                                public void run() {
                                    if (dialog.isShowing()) {
                                        dialog.dismiss();
                                    }
                                }
                            }, 180L);
                        }
                    });

                    LinearLayout texts = new LinearLayout(this);
                    texts.setOrientation(1);
                    final TextView nameView = new TextView(this);
                    nameView.setText(name);
                    nameView.setTextColor(selected ? this.brandColor : this.primaryText);
                    nameView.setTextSize(15.0f);
                    if (selected) {
                        nameView.setTypeface(null, 1);
                    }
                    texts.addView(nameView, new LinearLayout.LayoutParams(-1, -2));

                    TextView descView = new TextView(this);
                    descView.setText(desc);
                    descView.setTextColor(this.secondaryText);
                    descView.setTextSize(12.0f);
                    LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(-1, -2);
                    descParams.topMargin = dp(2);
                    texts.addView(descView, descParams);
                    row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));

                    final TextView check = new TextView(this);
                    check.setText(selected ? "✓" : "");
                    check.setTextColor(this.brandColor);
                    check.setTextSize(16.0f);
                    check.setGravity(17);
                    row.addView(check, new LinearLayout.LayoutParams(dp(28), -2));

                    final int rowMode = mode;
                    refreshers.add(new Runnable() {
                        @Override // java.lang.Runnable
                        public void run() {
                            boolean on = rowMode == AppSettings.getTopLogoMode(SettingsActivity.this);
                            row.setBackground(on ? roundedBackground(
                                    ThemeColor.withAlpha(SettingsActivity.this.brandColor, 26), dp(14)) : null);
                            nameView.setTextColor(on ? SettingsActivity.this.brandColor
                                    : SettingsActivity.this.primaryText);
                            nameView.setTypeface(null, on ? 1 : 0);
                            check.setText(on ? "✓" : "");
                        }
                    });

                    LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
                    rowParams.topMargin = dp(4);
                    row.setLayoutParams(rowParams);
                    return row;
                }

                private View createThemeColorCell(final Dialog dialog, final int color, String name) {                    LinearLayout cell = new LinearLayout(this);
                    cell.setOrientation(1);
                    cell.setGravity(17);
                    cell.setPadding(0, dp(4), 0, dp(4));
                    cell.setClickable(true);
                    cell.setFocusable(true);

                    boolean selected = color == this.brandColor;
                    TextView circle = new TextView(this);
                    GradientDrawable shape = new GradientDrawable();
                    shape.setShape(GradientDrawable.OVAL);
                    shape.setColor(color);
                    shape.setStroke(dp(selected ? 2 : 1),
                            selected ? this.primaryText : Color.argb(38, 0, 0, 0));
                    circle.setBackground(shape);
                    circle.setGravity(17);
                    circle.setText(selected ? "✓" : "");
                    circle.setTextColor(ThemeColor.onPrimary(color));
                    circle.setTextSize(15.0f);
                    cell.addView(circle, new LinearLayout.LayoutParams(dp(42), dp(42)));

                    TextView label = new TextView(this);
                    label.setText(name);
                    label.setTextColor(selected ? this.primaryText : this.secondaryText);
                    label.setTextSize(11.0f);
                    LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-2, -2);
                    labelParams.topMargin = dp(6);
                    cell.addView(label, labelParams);

                    cell.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                            if (color == SettingsActivity.this.brandColor) {
                                return;
                            }
                            ThemeColor.setPrimary(SettingsActivity.this, color);
                            recreate();
                        }
                    });
                    return cell;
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
                            + "应用后底栏、设置页、悬浮球一起换。");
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
                    dialog.show();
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

                    LinearLayout rootLayout = new LinearLayout(this);
                    rootLayout.setOrientation(1);
                    rootLayout.setPadding(dp(20), dp(20), dp(20), dp(16));
                    rootLayout.setBackground(roundedBackground(this.pageBackground, dp(20)));

                    TextView title = new TextView(this);
                    title.setText("底栏设置");
                    title.setTextColor(this.primaryText);
                    title.setTextSize(19.0f);
                    title.setTypeface(null, 1);
                    rootLayout.addView(title, new LinearLayout.LayoutParams(-1, -2));

                    TextView hint = new TextView(this);
                    hint.setText("首页和主页固定显示；直播、点点、消息可以关闭，也可以用箭头调整左右顺序。");
                    hint.setTextColor(this.secondaryText);
                    hint.setTextSize(12.0f);
                    hint.setLineSpacing(dp(2), 1.0f);
                    LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
                    hintParams.topMargin = dp(6);
                    hintParams.bottomMargin = dp(12);
                    rootLayout.addView(hint, hintParams);

                    final LinearLayout list = new LinearLayout(this);
                    list.setOrientation(1);
                    list.setBackground(roundedBackground(this.cardBackground, dp(14)));
                    final java.util.List<String> order =
                            parseBottomBarOrder(AppSettings.getBottomBarConfig(this));
                    final java.util.Map<String, Boolean> flags =
                            parseBottomBarFlags(AppSettings.getBottomBarConfig(this));
                    renderBottomBarRows(list, order, flags);
                    rootLayout.addView(list, new LinearLayout.LayoutParams(-1, -2));

                    TextView reset = new TextView(this);
                    reset.setText("恢复默认（直播 · 点点 · 消息）");
                    reset.setTextColor(this.brandColor);
                    reset.setTextSize(13.0f);
                    reset.setGravity(17);
                    reset.setPadding(0, dp(14), 0, dp(4));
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
                                bottomBarSummaryView.setText(bottomBarSummary());
                            }
                        }
                    });
                    rootLayout.addView(reset, new LinearLayout.LayoutParams(-1, -2));

                    Button button = new Button(this);
                    button.setText("完成");
                    button.setTextColor(-1);
                    button.setTextSize(15.0f);
                    button.setAllCaps(false);
                    button.setBackground(roundedBackground(this.brandColor, dp(23)));
                    button.setStateListAnimator(null);
                    LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(-1, dp(46));
                    buttonParams.topMargin = dp(12);
                    button.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    rootLayout.addView(button, buttonParams);

                    dialog.setContentView(rootLayout);
                    dialog.show();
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
/* 864 */           button.setTextColor(-1);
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
/* 879 */           dialog.show();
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
/* 963 */           dialog.show();
/* 964 */           Window window = dialog.getWindow();
/* 965 */           if (window != null) {
/* 966 */               window.setBackgroundDrawable(new ColorDrawable(0));
/* 967 */               window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.88f), -2);
                    }
                }

                /* 项目支持：项目赞助 / 技术支持 名单 */
/* 2.1.0 */    public void showSupportersDialog() {
                    final Dialog dialog = new Dialog(this);
                    dialog.requestWindowFeature(1);
                    dialog.setCancelable(true);
                    dialog.setCanceledOnTouchOutside(true);
                    LinearLayout linearLayout = new LinearLayout(this);
                    linearLayout.setOrientation(1);
                    linearLayout.setPadding(dp(20), dp(20), dp(20), dp(12));
                    linearLayout.setBackground(roundedBackground(this.cardBackground, dp(20)));
                    TextView textView = new TextView(this);
                    textView.setText("项目支持");
                    textView.setTextColor(this.primaryText);
                    textView.setTextSize(19.0f);
                    textView.setTypeface(null, 1);
                    linearLayout.addView(textView, new LinearLayout.LayoutParams(-1, -2));
                    TextView textView2 = new TextView(this);
                    textView2.setText("感谢以下朋友的赞助与技术支持。");
                    textView2.setTextColor(this.secondaryText);
                    textView2.setTextSize(13.0f);
                    textView2.setLineSpacing(dp(3), 1.0f);
                    LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
                    layoutParams.topMargin = dp(8);
                    layoutParams.bottomMargin = dp(14);
                    linearLayout.addView(textView2, layoutParams);
                    linearLayout.addView(createSupporterRow(R.drawable.avatar_bao, "项目赞助", "精锐的豹勇士"),
                            new LinearLayout.LayoutParams(-1, -2));
                    LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
                    layoutParams2.topMargin = dp(10);
                    linearLayout.addView(createSupporterRow(R.drawable.avatar_jim, "技术支持", "吉姆"), layoutParams2);
                    TextView textView3 = new TextView(this);
                    textView3.setText("关闭");
                    textView3.setTextColor(this.secondaryText);
                    textView3.setTextSize(14.0f);
                    textView3.setGravity(17);
                    textView3.setPadding(0, dp(14), 0, dp(4));
                    textView3.setOnClickListener(new View.OnClickListener() {
                        @Override // android.view.View.OnClickListener
                        public void onClick(View view) {
                            dialog.dismiss();
                        }
                    });
                    linearLayout.addView(textView3, new LinearLayout.LayoutParams(-1, -2));
                    dialog.setContentView(linearLayout);
                    dialog.show();
                    Window window = dialog.getWindow();
                    if (window != null) {
                        window.setBackgroundDrawable(new ColorDrawable(0));
                        window.setLayout(Math.round(getResources().getDisplayMetrics().widthPixels * 0.88f), -2);
                    }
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
/* 976 */           button.setTextColor(-1);
/* 977 */           button.setTextSize(16.0f);
/* 978 */           button.setAllCaps(false);
/* 979 */           button.setBackground(roundedBackground(i, dp(14)));
/* 980 */           button.setStateListAnimator(null);
/* 981 */           return button;
                }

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
/* 1116 */          Toast.makeText(this, "正在打开支付宝", 0).show();
/* 1117 */          String strEncode = Uri.encode(ALIPAY_QR_URL);
/* 1118 */          String[] strArr = {"alipays://platformapi/startapp?saId=10000007&qrcode=" + strEncode, "alipayqr://platformapi/startapp?saId=10000007&qrcode=" + strEncode};
                    for (int i = 0; i < 2; i++) {
                        String str = strArr[i];
/* 1123 */              if (tryStartPayment(new Intent("android.intent.action.VIEW", Uri.parse(str)), ALIPAY_PACKAGE) || tryStartPayment(new Intent("android.intent.action.VIEW", Uri.parse(str)), null)) {
/* 1131 */                  return;
                        }
                    }
/* 1134 */          if (!tryStartPayment(new Intent("android.intent.action.VIEW", Uri.parse(ALIPAY_QR_URL)), ALIPAY_PACKAGE) && !tryStartPayment(new Intent("android.intent.action.VIEW", Uri.parse(ALIPAY_QR_URL)), null)) {
/* 1117 */              copyPaymentLink(ALIPAY_QR_URL, "未检测到支付宝，支付链接已复制");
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
