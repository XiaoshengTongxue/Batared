            package com.codex.xhsweb;

            import android.app.Activity;
            import android.content.ActivityNotFoundException;
            import android.content.Intent;
            import android.content.res.ColorStateList;
            import android.graphics.Color;
            import android.graphics.drawable.GradientDrawable;
            import android.os.Build;
            import android.os.Bundle;
            import android.os.Handler;
            import android.os.Looper;
            import android.view.View;
            import android.view.Window;
            import android.widget.Button;
            import android.widget.FrameLayout;
            import android.widget.ImageView;
            import android.widget.LinearLayout;
            import android.widget.ProgressBar;
            import android.widget.ScrollView;
            import android.widget.TextView;
            import android.widget.Toast;
            import java.util.Iterator;
            import java.util.List;
            import java.util.Locale;
            
            /* JADX INFO: loaded from: classes.dex */
/* 26 */    public class DownloadManagerActivity extends Activity {
                private static final int BRAND_COLOR = Color.rgb(255, 36, 66);
                private int brandColor = BRAND_COLOR;
                public static final String EXTRA_DARK_MODE = "extra_dark_mode";
                private int cardBackground;
                private boolean darkMode;
                private int dividerColor;
                private LinearLayout listContainer;
                private int pageBackground;
                private int primaryText;
                private int secondaryText;
                private final Handler handler = new Handler(Looper.getMainLooper());
                private final Runnable refreshRunnable = new Runnable() { // from class: com.codex.xhsweb.DownloadManagerActivity.1
                    @Override // java.lang.Runnable
/* 44 */            public void run() {
/* 28 */                DownloadManagerActivity.this.renderList();
/* 28 */                DownloadManagerActivity.this.handler.postDelayed(this, 800L);
                    }
                };

                @Override // android.app.Activity
/* 51 */        protected void onCreate(Bundle bundle) {
/* 52 */            super.onCreate(bundle);
/* 53 */            AppLog.init(getApplicationContext());
/* 54 */            AppLog.i("Download", "open download manager");
                    /* 2.1.8：和 2.0.1 之前一样，下载页跟着网页的深浅色走。
                       优先用主界面传来的网页主题，拿不到才退回系统深浅色。 */
                    this.darkMode = getIntent().hasExtra(EXTRA_DARK_MODE)
                            ? getIntent().getBooleanExtra(EXTRA_DARK_MODE, false)
                            : MainActivity.currentDarkMode(this);
                    this.brandColor = ThemeColor.getPrimary(this);
/* 56 */            this.pageBackground = this.darkMode ? Color.rgb(10, 10, 10) : -1;
/* 57 */            int i = this.darkMode ? 26 : 247;
                    this.cardBackground = Color.rgb(i, i, i);
/* 58 */            int i2 = this.darkMode ? 242 : 35;
                    this.primaryText = Color.rgb(i2, i2, i2);
/* 59 */            int i3 = this.darkMode ? 168 : 122;
                    this.secondaryText = Color.rgb(i3, i3, i3);
/* 60 */            int i4 = this.darkMode ? 44 : 232;
                    this.dividerColor = Color.rgb(i4, i4, i4);
/* 61 */            configureWindow();
/* 62 */            setContentView(buildScreen());
                }

                @Override public void onWindowFocusChanged(boolean focus){
                    super.onWindowFocusChanged(focus);if(focus)configureWindow();
                }
/* 65 */        private void configureWindow() {
                    int i;
/* 66 */            Window window = getWindow();
/* 67 */            window.setStatusBarColor(this.pageBackground);
/* 68 */            window.setNavigationBarColor(this.pageBackground);
/* 70 */            if (this.darkMode) {
/* 70 */                i = 0;
                    } else {
                        i = 8192;
/* 74 */                if (Build.VERSION.SDK_INT >= 26) {
/* 75 */                    i = 8192 | 16;
                        }
                    }
/* 78 */            ReadingSystemBars.apply(window, AppSettings.fullscreenReading(this), i);
                }

/* 81 */        private LinearLayout buildScreen() {
/* 82 */            LinearLayout linearLayout = new LinearLayout(this);
/* 83 */            linearLayout.setOrientation(1);
/* 84 */            linearLayout.setBackgroundColor(this.pageBackground);
/* 85 */            linearLayout.addView(buildTopBar());
/* 87 */            ScrollView scrollView = new ScrollView(this);
/* 88 */            scrollView.setFillViewport(true);
/* 89 */            scrollView.setVerticalScrollBarEnabled(false);
/* 90 */            LinearLayout linearLayout2 = new LinearLayout(this);
/* 91 */            linearLayout2.setOrientation(1);
/* 92 */            linearLayout2.setPadding(dp(20), dp(16), dp(20), dp(30));
/* 93 */            scrollView.addView(linearLayout2, new FrameLayout.LayoutParams(-1, -2));
/* 96 */            linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
/* 99 */            TextView textView = new TextView(this);
/* 100 */           textView.setText("文件保存位置：下载/Batared");
/* 101 */           textView.setTextColor(this.secondaryText);
/* 102 */           textView.setTextSize(14.0f);
/* 103 */           textView.setPadding(dp(16), dp(14), dp(16), dp(14));
/* 104 */           textView.setBackground(roundedBackground(this.cardBackground, dp(14)));
/* 105 */           linearLayout2.addView(textView, new LinearLayout.LayoutParams(-1, -2));
/* 109 */           Button button = new Button(this);
/* 110 */           button.setText("打开系统下载目录");
/* 111 */           button.setTextColor(ThemeColor.onPrimary(this.brandColor));
/* 112 */           button.setTextSize(14.0f);
/* 113 */           button.setAllCaps(false);
/* 114 */           button.setBackground(roundedBackground(this.brandColor, dp(22)));
/* 115 */           button.setStateListAnimator(null);
/* 116 */           button.setOnClickListener(new View.OnClickListener() { // from class: com.codex.xhsweb.DownloadManagerActivity.2
                        @Override // android.view.View.OnClickListener
/* 119 */               public void onClick(View view) {
                            try {
/* 120 */                       DownloadManagerActivity.this.startActivity(new Intent("android.intent.action.VIEW_DOWNLOADS"));
                            } catch (ActivityNotFoundException e) {
/* 125 */                       Toast.makeText(DownloadManagerActivity.this, "未找到系统下载管理器", 0).show();
                            }
                        }
                    });
/* 129 */           LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, dp(48));
/* 131 */           layoutParams.topMargin = dp(14);
/* 132 */           linearLayout2.addView(button, layoutParams);
/* 134 */           TextView textView2 = new TextView(this);
/* 135 */           textView2.setText("下载记录");
/* 136 */           textView2.setTextColor(this.secondaryText);
/* 137 */           textView2.setTextSize(13.0f);
/* 138 */           textView2.setTypeface(null, 1);
/* 139 */           LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
/* 142 */           layoutParams2.topMargin = dp(24);
/* 143 */           layoutParams2.bottomMargin = dp(8);
/* 144 */           linearLayout2.addView(textView2, layoutParams2);
/* 146 */           this.listContainer = new LinearLayout(this);
/* 83 */            this.listContainer.setOrientation(1);
/* 148 */           linearLayout2.addView(this.listContainer, new LinearLayout.LayoutParams(-1, -2));
/* 151 */           return linearLayout;
                }

/* 154 */       private LinearLayout buildTopBar() {
/* 155 */           LinearLayout linearLayout = new LinearLayout(this);
/* 156 */           linearLayout.setOrientation(0);
/* 157 */           linearLayout.setGravity(16);
/* 156 */           linearLayout.setPadding(dp(6), 0, dp(16), 0);
/* 159 */           linearLayout.setBackgroundColor(this.pageBackground);
/* 160 */           linearLayout.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(56)));
/* 163 */           ImageView imageView = new ImageView(this);
/* 164 */           imageView.setImageResource(R.drawable.ic_back_round);
/* 165 */           imageView.setImageTintList(ColorStateList.valueOf(this.primaryText));
                    imageView.setPadding(dp(11), dp(11), dp(11), dp(11));
                    imageView.setBackgroundResource(R.drawable.bg_icon_ripple);
/* 166 */           imageView.setContentDescription("返回");
/* 167 */           imageView.setClickable(true);
/* 168 */           imageView.setFocusable(true);
/* 169 */           imageView.setOnClickListener(new View.OnClickListener() { // from class: com.codex.xhsweb.DownloadManagerActivity.3
                        @Override // android.view.View.OnClickListener
/* 171 */               public void onClick(View view) {
/* 172 */                   DownloadManagerActivity.this.finish();
                        }
                    });
/* 175 */           linearLayout.addView(imageView, new LinearLayout.LayoutParams(dp(44), dp(44)));
/* 177 */           TextView textView = new TextView(this);
/* 178 */           textView.setText("下载管理");
/* 179 */           textView.setTextColor(this.primaryText);
/* 180 */           textView.setTextSize(20.0f);
/* 167 */           textView.setTypeface(null, 1);
/* 182 */           LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
/* 185 */           layoutParams.leftMargin = dp(4);
/* 186 */           linearLayout.addView(textView, layoutParams);
/* 187 */           return linearLayout;
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 190 */       public void renderList() {
/* 191 */           if (this.listContainer == null) {
/* 192 */               return;
                    }
/* 194 */           List<DownloadStore.Item> listSnapshot = DownloadStore.snapshot();
/* 195 */           this.listContainer.removeAllViews();
/* 196 */           if (listSnapshot.isEmpty()) {
/* 197 */               TextView textView = new TextView(this);
/* 198 */               textView.setText("暂无下载记录");
/* 199 */               textView.setTextColor(this.secondaryText);
/* 200 */               textView.setTextSize(14.0f);
/* 201 */               textView.setGravity(17);
/* 202 */               textView.setPadding(dp(16), dp(28), dp(16), dp(28));
/* 203 */               this.listContainer.addView(textView, new LinearLayout.LayoutParams(-1, -2));
/* 206 */               return;
                    }
/* 208 */           Iterator<DownloadStore.Item> it = listSnapshot.iterator();
                    while (it.hasNext()) {
/* 209 */               this.listContainer.addView(createDownloadCard(it.next()));
                    }
                }

/* 213 */       private View createDownloadCard(final DownloadStore.Item item) {
                    int iRgb;
                    String str;
/* 214 */           LinearLayout linearLayout = new LinearLayout(this);
/* 215 */           linearLayout.setOrientation(1);
/* 214 */           linearLayout.setPadding(dp(14), dp(14), dp(14), dp(14));
/* 214 */           linearLayout.setBackground(roundedBackground(this.cardBackground, dp(14)));
/* 218 */           LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
/* 214 */           layoutParams.bottomMargin = dp(10);
/* 222 */           linearLayout.setLayoutParams(layoutParams);
/* 214 */           TextView textView = new TextView(this);
/* 225 */           textView.setText(item.name);
/* 226 */           textView.setTextColor(this.primaryText);
/* 227 */           textView.setTextSize(15.0f);
/* 215 */           textView.setTypeface(null, 1);
/* 229 */           linearLayout.addView(textView, new LinearLayout.LayoutParams(-1, -2));
/* 214 */           TextView textView2 = new TextView(this);
/* 235 */           if (item.status == DownloadStore.Status.FAILED) {
/* 236 */               iRgb = Color.rgb(220, 70, 70);
                    } else {
/* 237 */               iRgb = this.secondaryText;
                    }
/* 234 */           textView2.setTextColor(iRgb);
/* 238 */           textView2.setTextSize(12.0f);
/* 214 */           textView2.setPadding(0, dp(6), 0, 0);
/* 240 */           linearLayout.addView(textView2, new LinearLayout.LayoutParams(-1, -2));
/* 244 */           if (item.status == DownloadStore.Status.RUNNING) {
/* 214 */               ProgressBar progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
/* 247 */               progressBar.setMax(100);
/* 248 */               progressBar.setProgressTintList(ColorStateList.valueOf(this.brandColor));
/* 249 */               LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, dp(4));
/* 251 */               layoutParams2.topMargin = dp(10);
/* 252 */               linearLayout.addView(progressBar, layoutParams2);
                        if (item.total > 0) {
/* 254 */                   progressBar.setIndeterminate(false);
/* 255 */                   progressBar.setProgress((int) Math.min(100L, (item.bytes * 100) / item.total));
/* 257 */                   textView2.setText("下载中 " + formatBytes(item.bytes) + " / " + formatBytes(item.total));
                        } else {
/* 262 */                   progressBar.setIndeterminate(true);
/* 214 */                   textView2.setText("下载中 " + formatBytes(item.bytes));
                        }
                    } else if (item.status == DownloadStore.Status.SUCCESS) {
/* 214 */               textView2.setText("已完成 · " + formatBytes(item.bytes));
/* 267 */               if (item.uri != null) {
/* 214 */                   Button button = new Button(this);
/* 269 */                   button.setText("打开");
/* 270 */                   button.setTextColor(ThemeColor.onPrimary(this.brandColor));
/* 271 */                   button.setTextSize(13.0f);
/* 272 */                   button.setAllCaps(false);
/* 214 */                   button.setBackground(roundedBackground(this.brandColor, dp(18)));
/* 274 */                   button.setStateListAnimator(null);
/* 214 */                   button.setOnClickListener(new View.OnClickListener() { // from class: com.codex.xhsweb.DownloadManagerActivity.4
                                @Override // android.view.View.OnClickListener
/* 277 */                       public void onClick(View view) {
/* 28 */                            DownloadManagerActivity.this.openDownloadedFile(item);
                                }
                            });
/* 281 */                   LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(dp(92), dp(36));
/* 214 */                   layoutParams3.topMargin = dp(10);
/* 284 */                   linearLayout.addView(button, layoutParams3);
                        } else if (item.file != null) {
/* 214 */                   TextView textView3 = new TextView(this);
/* 287 */                   textView3.setText(item.file.getAbsolutePath());
/* 288 */                   textView3.setTextColor(this.secondaryText);
/* 289 */                   textView3.setTextSize(11.0f);
/* 214 */                   textView3.setPadding(0, dp(8), 0, 0);
/* 291 */                   linearLayout.addView(textView3);
                        }
                    } else {
/* 294 */               if (item.error == null || item.error.isEmpty()) {
/* 295 */                   str = "下载失败";
                        } else {
/* 296 */                   str = "下载失败：" + item.error;
                        }
/* 297 */               textView2.setText(str);
                    }
/* 214 */           TextView textView4 = new TextView(this);
/* 301 */           textView4.setText("删除记录");
/* 302 */           textView4.setTextColor(this.secondaryText);
/* 303 */           textView4.setTextSize(12.0f);
/* 304 */           textView4.setGravity(8388613);
/* 214 */           textView4.setPadding(0, dp(10), 0, 0);
/* 306 */           textView4.setClickable(true);
/* 307 */           textView4.setFocusable(true);
/* 214 */           textView4.setOnClickListener(new View.OnClickListener() { // from class: com.codex.xhsweb.DownloadManagerActivity.5
                        @Override // android.view.View.OnClickListener
/* 310 */               public void onClick(View view) {
/* 311 */                   DownloadStore.remove(item);
/* 28 */                    DownloadManagerActivity.this.renderList();
                        }
                    });
/* 315 */           linearLayout.addView(textView4, new LinearLayout.LayoutParams(-1, -2));
/* 318 */           return linearLayout;
                }

                /* JADX INFO: Access modifiers changed from: private */
/* 321 */       public void openDownloadedFile(DownloadStore.Item item) {
/* 322 */           if (item.uri == null) {
/* 323 */               return;
                    }
/* 325 */           Intent intent = new Intent("android.intent.action.VIEW");
/* 326 */           intent.setDataAndType(item.uri, item.mimeType == null ? "*/*" : item.mimeType);
/* 329 */           intent.addFlags(1);
/* 330 */           intent.addFlags(268435456);
                    try {
/* 332 */               startActivity(intent);
                    } catch (ActivityNotFoundException e) {
/* 334 */               Toast.makeText(this, "没有可打开该文件的应用", 0).show();
                    }
                }

/* 338 */       private String formatBytes(long j) {
                    if (j < 1024) {
/* 340 */               return j + " B";
                    }
                    if (j < 1048576) {
/* 343 */               return String.format(Locale.ROOT, "%.1f KB", Double.valueOf(j / 1024.0d));
                    }
/* 345 */           return String.format(Locale.ROOT, "%.1f MB", Double.valueOf(j / 1048576.0d));
                }

/* 351 */       private GradientDrawable roundedBackground(int i, int i2) {
/* 352 */           GradientDrawable gradientDrawable = new GradientDrawable();
/* 353 */           gradientDrawable.setColor(i);
/* 354 */           gradientDrawable.setCornerRadius(i2);
/* 355 */           return gradientDrawable;
                }

/* 358 */       private int dp(int i) {
/* 359 */           return Math.round(i * getResources().getDisplayMetrics().density);
                }

                @Override // android.app.Activity
/* 363 */       protected void onResume() {
/* 364 */           super.onResume();configureWindow();
/* 365 */           this.handler.post(this.refreshRunnable);
                }

                @Override // android.app.Activity
/* 369 */       protected void onPause() {
/* 370 */           this.handler.removeCallbacks(this.refreshRunnable);
/* 371 */           super.onPause();
                }
            }
