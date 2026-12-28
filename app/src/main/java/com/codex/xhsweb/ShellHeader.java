package com.codex.xhsweb;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.function.Consumer;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** Native controls only. Shared home toolbar. */
final class ShellHeader extends GlassBar {
    private final MainActivity host;
    private final Consumer<String> submit;
    private final Wordmark brand;
    private final TextView cancel,feedType;
    private final LinearLayout typeButton;
    private final ImageView typeArrow;
    private final ImageView tools, searchIcon, clear, bell;
    private final LinearLayout search;
    private final EditText input;
    private boolean editing, dark;
    private int accent, paper, ink, muted, raised;
    private Dialog panel;

    private final Runnable toggleColumns,openSite;
    ShellHeader(MainActivity activity, Consumer<String> onSubmit,Runnable toggleColumns,Runnable openSite,Runnable refilter) {
        super(activity);
        this.toggleColumns=toggleColumns;
        this.openSite=openSite;
        host = activity;
        submit = onSubmit;
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(dp(16),0,dp(4),0);
        setFocusableInTouchMode(true);
        brand = new Wordmark();
        addView(brand, new LayoutParams(0, dp(48), 1));
        press(brand, host::handleShellHome);
        brand.setContentDescription("Batared，返回首页");
        typeButton=new LinearLayout(host);typeButton.setGravity(Gravity.CENTER_VERTICAL);
        typeButton.setPadding(dp(12),0,dp(8),0);
        feedType=label(FeedRules.TYPES[AppSettings.feedType(host)],14);
        feedType.setMaxWidth(dp(86));typeButton.addView(feedType,WRAP_CONTENT,MATCH_PARENT);
        typeArrow=icon(R.drawable.ic_chevron_right,20,16);typeArrow.setRotation(90);
        typeButton.addView(typeArrow,dp(20),dp(20));
        addView(typeButton,WRAP_CONTENT,dp(36));
        styleType();
        press(typeButton,()->{
            ActionPanel panel=new ActionPanel(host,"首页内容","仅筛选首页推荐，保留上次选择");
            int[] icons={R.drawable.shell_home,R.drawable.image_outline,R.drawable.n_play};
            for(int i=0;i<FeedRules.TYPES.length;i++){
                final int which=i;
                panel.row(FeedRules.TYPES[i],"",icons[i],i==AppSettings.feedType(host),true,()->{
                    AppSettings.feedType(host,which);feedType.setText(FeedRules.TYPES[which]);
                    styleType();refilter.run();
                });
            }
            panel.cancel();panel.show();
        });
        search = new LinearLayout(host);
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setPadding(dp(11),0,dp(11),0);
        addView(search, dp(44), dp(44));
        searchIcon = icon(R.drawable.shell_search, 22, 22);
        search.addView(searchIcon,dp(22),dp(22));
        search.setContentDescription("搜索笔记或用户");
        input = new EditText(host);
        input.setSingleLine(true);
        input.setHint("搜索笔记或用户");
        input.setTextSize(15);
        input.setBackground(null);
        input.setPadding(dp(7),0,0,0);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        input.setVisibility(GONE);
        input.setSaveEnabled(false);
        input.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH && (event == null || event.getKeyCode() != KeyEvent.KEYCODE_ENTER || event.getAction() != KeyEvent.ACTION_DOWN)) return false;
            String query = input.getText().toString().trim();
            if (!query.isEmpty()) {
                closeSearch();
                submit.accept(query);
            }
            return true;
        });
        search.addView(input, new LayoutParams(0,MATCH_PARENT,1));
        clear = icon(R.drawable.shell_close,36,18);
        clear.setContentDescription("清空搜索");
        clear.setVisibility(GONE);
        press(clear, () -> input.setText(""));
        search.addView(clear,dp(36),dp(36));
        search.setOnClickListener(v -> edit(true));
        bell = icon(R.drawable.shell_bell,44,22);
        bell.setContentDescription("通知");
        press(bell,host::openNotifications);
        addView(bell,dp(44),dp(44));
        tools = icon(R.drawable.shell_tools,48,22);
        tools.setContentDescription("打开工具箱");
        addView(tools, dp(48),dp(48));
        press(tools, this::openPanel);
        cancel = label("取消",15);
        cancel.setVisibility(GONE);
        addView(cancel,dp(58),dp(48));
        press(cancel,this::closeSearch);
    }

    // Same wordmark, search icon, outline and glass tint as the normal header.
    // The focus landing is a flat paper surface, with no live scene behind
    // the capsule. Do not let an elevation shadow darken the translucent fill.
    void focusLanding(Runnable exit,Runnable openSearch){
        setPadding(dp(16),0,dp(8),0);
        tools.setVisibility(GONE);bell.setVisibility(GONE);typeButton.setVisibility(GONE);
        brand.setOnClickListener(null);brand.setOnTouchListener(null);brand.setClickable(false);brand.setFocusable(false);brand.setContentDescription("Batared");
        cancel.setVisibility(GONE);
        editing=false;brand.setVisibility(VISIBLE);input.setVisibility(GONE);clear.setVisibility(GONE);
        search.setLayoutParams(new LayoutParams(dp(48),dp(48)));
        search.setPadding(0,0,0,0);
        searchIcon.setLayoutParams(new LayoutParams(dp(48),dp(44)));
        searchIcon.setPadding(dp(13),dp(11),dp(13),dp(11));
        searchIcon.setColorFilter(ink);
        search.setBackground(null);
        search.setContentDescription(null);
        searchIcon.setContentDescription("搜索");searchIcon.setFocusable(true);
        press(searchIcon,openSearch);
        search.setOnClickListener(v->openSearch.run());
        ImageView focusExit=icon(R.drawable.shell_leave_focus,48,22);
        focusExit.setColorFilter(ink);focusExit.setContentDescription("退出专注模式");
        if(android.os.Build.VERSION.SDK_INT>=26)focusExit.setTooltipText("退出专注模式");
        addView(focusExit,dp(48),dp(48));press(focusExit,exit);
        setElevation(0f);setTranslationZ(0f);
    }

    // Keep logo geometry independent of the system's text scale and measure the ink.
    private final class Wordmark extends View {
        private static final String TEXT = "Batared";
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        private final Paint art = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Bitmap tuber = BitmapFactory.decodeResource(getResources(), R.drawable.ic_brand_tuber);
        private final Rect bounds = new Rect();
        private final RectF logo = new RectF();
        private final float logoHeight = dp(30), textX;

        Wordmark() {
            super(ShellHeader.this.getContext());
            paint.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
            paint.setTextSize(dp(24));
            paint.setLetterSpacing(-.04f);
            paint.getTextBounds(TEXT, 0, TEXT.length(), bounds);
            float ratio = tuber == null ? 1f : tuber.getWidth() / (float)Math.max(1, tuber.getHeight());
            textX = dp(2) + logoHeight * ratio + dp(5);
        }
        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            int width = Math.max(bounds.width(), (int)Math.ceil(paint.measureText(TEXT)));
            setMeasuredDimension(resolveSize((int)Math.ceil(textX) + width + dp(16), widthSpec), resolveSize(dp(48), heightSpec));
        }
        @Override protected void onDraw(Canvas canvas) {
            float y = getHeight()/2f;
            float natural=textX+paint.measureText(TEXT)+dp(8);
            boolean compact=getWidth()<natural*.76f;
            canvas.save();
            if(!compact&&getWidth()<natural)canvas.scale(getWidth()/natural,getWidth()/natural,0,y);
            if (tuber != null) {
                float ratio = tuber.getWidth() / (float)Math.max(1, tuber.getHeight());
                float w = logoHeight * ratio;
                logo.set(dp(2), y - logoHeight/2f, dp(2) + w, y + logoHeight/2f);
                canvas.drawBitmap(tuber, null, logo, art);
            }
            paint.setColor(accent);
            if(!compact)canvas.drawText(TEXT, textX - bounds.left, y - bounds.exactCenterY(), paint);
            canvas.restore();
        }
    }

    private int dp(int n) { return host.dp(n); }
    private TextView label(String text, int size) {
        TextView v = new TextView(host);
        v.setText(text);
        v.setTextSize(size);
        v.setTextColor(ink);
        v.setSingleLine(true);
        v.setEllipsize(TextUtils.TruncateAt.END);
        v.setGravity(Gravity.CENTER);
        v.setIncludeFontPadding(false);
        return v;
    }
    private ImageView icon(int id,int box,int size) {
        ImageView v = new ImageView(host);
        v.setImageResource(id);
        int p = dp(box-size)/2;
        v.setPadding(p,p,p,p);
        v.setColorFilter(ink);
        return v;
    }
    private GradientDrawable round(int color, int radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radius));
        return bg;
    }
    private void press(View v, Runnable action) {
        v.setFocusable(true);
        v.setOnTouchListener((view, event) -> {
            int a = event.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                float scale = a == MotionEvent.ACTION_DOWN ? .92f : 1;
                view.animate().scaleX(scale).scaleY(scale).setDuration(scale == 1 ? 150 : 80).start();
            }
            return false;
        });
        v.setOnClickListener(view -> {
            Haptics.play(host, Haptics.TAP);
            action.run();
        });
    }
    private void styleType(){
        boolean filtered=AppSettings.feedType(host)!=0;
        int color=filtered?accent:ink;
        feedType.setTextColor(color);feedType.setTypeface(filtered?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        typeArrow.setColorFilter(color);
        typeButton.setBackground(new RippleDrawable(ColorStateList.valueOf(ThemeColor.withAlpha(accent,42)),
            round(filtered?ThemeColor.softColor(accent,dark):Color.TRANSPARENT,18),round(Color.WHITE,18)));
        typeButton.setContentDescription("首页内容，"+feedType.getText());
    }
    void colors(boolean night, int primary) {
        dark = night;
        paper = dark ? 0xff15171b : Color.WHITE;
        ink = dark ? 0xfff3f4f6 : 0xff202128;
        muted = dark ? 0xffadb1bc : 0xff767984;
        raised = dark ? 0xff272a31 : 0xfff3f4f7;
        accent = dark ? ThemeColor.primaryForDark(primary) : primary;
        setGlassDark(night);
        setBackgroundColor(paper);
        brand.invalidate();        input.setTextColor(ink);
        input.setHintTextColor(muted);
        cancel.setTextColor(ink);
        styleType();
        tools.setColorFilter(ink);
        bell.setColorFilter(ink);
        clear.setColorFilter(muted);
        styleSearch();
    }
    /** Re-apply the search chip colours when the bar switches between classic and glass. */
    void refreshGlassStyle() {
        styleSearch();
    }

    /** The focused search field is the same rounded material in both modes. */
    static RippleDrawable expandedSearchBackground(MainActivity host,boolean dark,int accent){
        GradientDrawable field=new GradientDrawable();field.setColor(dark?0xff272a31:0xfff3f4f7);
        field.setCornerRadius(host.dp(22));field.setStroke(host.dp(1),ThemeColor.withAlpha(accent,120));
        return new RippleDrawable(ColorStateList.valueOf(ThemeColor.withAlpha(accent,28)),field,null);
    }
    private void styleSearch() {
        searchIcon.setColorFilter(editing ? accent : ink);
        // On the floating glass bar the search button is a translucent chip instead of an opaque white disc.
        int idle = isGlassOn() ? (dark ? 0x38FFFFFF : 0x59FFFFFF) : paper;
        search.setBackground(editing?expandedSearchBackground(host,dark,accent):
            new RippleDrawable(ColorStateList.valueOf(ThemeColor.withAlpha(accent,28)),round(idle,22),null));
    }
    private void edit(boolean active) {
        if (editing == active) return;
        editing = active;
        if (isShown() && isLaidOut()) {
            AutoTransition transition = new AutoTransition();
            transition.setOrdering(android.transition.TransitionSet.ORDERING_TOGETHER);
            transition.setDuration(210);
            TransitionManager.beginDelayedTransition(this, transition);
        }
        brand.setVisibility(active ? GONE : VISIBLE);
        typeButton.setVisibility(active ? GONE : VISIBLE);
        tools.setVisibility(active ? GONE : VISIBLE);
        bell.setVisibility(active ? GONE : VISIBLE);
        search.setLayoutParams(active ? new LayoutParams(0,dp(42),1) : new LayoutParams(dp(44),dp(44)));
        search.setPadding(dp(11),0,dp(active ? 4 : 11),0);
        input.setVisibility(active ? VISIBLE : GONE);
        clear.setVisibility(active ? VISIBLE : GONE);
        cancel.setVisibility(active ? VISIBLE : GONE);
        styleSearch();
        InputMethodManager ime = (InputMethodManager)host.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (active) {
            input.requestFocus();
            input.selectAll();
            input.post(() -> { if (editing && input.isShown()) ime.showSoftInput(input,0); });
        } else {
            ime.hideSoftInputFromWindow(getWindowToken(),0);
            input.setText("");
            requestFocus();
        }
    }
    boolean closeSearch() {
        if (!editing) return false;
        edit(false);
        return true;
    }
    void showHeader(boolean visible) {
        if (!visible) closeSearch();
        setVisibility(visible ? VISIBLE : GONE);
    }
    void release() { if (panel != null) panel.dismiss(); }

    private void openPanel() {
        if (panel != null || host.isFinishing()) return;
        Dialog dialog = new Dialog(host, android.R.style.Theme_Material_Dialog_NoActionBar);
        panel = dialog;
        dialog.setOnDismissListener(d -> panel = null);
        dialog.setCanceledOnTouchOutside(true);
        ScrollView scroll = new ScrollView(host);
        scroll.setVerticalScrollBarEnabled(false);
        GradientDrawable shape = round(paper, 0);
        int r = dp(26);
        shape.setCornerRadii(new float[]{r,r,r,r,0,0,0,0});
        scroll.setBackground(shape);
        LinearLayout body = new LinearLayout(host);
        body.setOrientation(VERTICAL);
        body.setPadding(dp(16),dp(10),dp(16),dp(20));
        scroll.addView(body, MATCH_PARENT, WRAP_CONTENT);
        View grip = new View(host);
        grip.setBackground(round(dark ? 0xff484a50 : 0xffdedfe4, 2));
        LayoutParams gp = new LayoutParams(dp(34),dp(4));
        gp.gravity = Gravity.CENTER_HORIZONTAL;
        body.addView(grip,gp);
        grip.setOnTouchListener(new View.OnTouchListener(){
            float y;
            @Override public boolean onTouch(View v,MotionEvent e) {
                if (e.getActionMasked()==MotionEvent.ACTION_DOWN) {
                    y = e.getRawY();
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                } else if (e.getActionMasked()==MotionEvent.ACTION_MOVE) {
                    scroll.setTranslationY(Math.max(0,e.getRawY()-y));
                } else if (e.getActionMasked()==MotionEvent.ACTION_UP || e.getActionMasked()==MotionEvent.ACTION_CANCEL) {
                    if (e.getActionMasked()==MotionEvent.ACTION_UP && scroll.getTranslationY()>dp(62)) dialog.dismiss();
                    else scroll.animate().translationY(0).setDuration(160).start();
                }
                return true;
            }
        });
        LinearLayout title = new LinearLayout(host);
        title.setGravity(Gravity.CENTER_VERTICAL);
        TextView text = label("工具箱",21);
        text.setGravity(Gravity.CENTER_VERTICAL);
        text.setTypeface(Typeface.DEFAULT_BOLD);
        text.setPadding(dp(6),0,0,0);
        title.addView(text, new LayoutParams(0,MATCH_PARENT,1));
        // Keep retired slots (including general settings, ID 7) empty; never renumber subsequent tools.
        String[] names={null,"回到顶部",null,"下载管理","护眼模式","官方登录","点点",null,
                "首页列数","完整网页版","直播",null,"沉浸浏览","下滑隐藏底栏","外观与主题","深浅模式","内容过滤"};
        Toolbox config=new Toolbox(host,"home",names,
            new int[]{12,13,14,15,16,3,4,8,1,5,6,9,10},new int[]{8,1,5,6,9,10});
        TextView edit=label("编辑",15);edit.setTextColor(accent);edit.setGravity(Gravity.CENTER);
        edit.setBackground(round(ThemeColor.softColor(accent,dark),16));
        title.addView(edit,dp(60),dp(32));
        press(edit,()->{dialog.dismiss();config.edit(this::openPanel);});
        ImageView close = icon(R.drawable.shell_close,44,20);
        close.setContentDescription("关闭工具箱");
        title.addView(close,dp(44),dp(44));
        press(close,dialog::dismiss);
        body.addView(title,MATCH_PARENT,dp(56));
        AccountStore.Account current = AccountStore.find(AccountStore.load(host), AccountStore.getCurrentId(host));
        LinearLayout account = new LinearLayout(host);
        account.setGravity(Gravity.CENTER_VERTICAL);
        account.setBackground(round(ThemeColor.softColor(accent,dark),18));
        ImageView avatar = icon(R.drawable.shell_accounts,52,24);
        avatar.setColorFilter(accent);
        account.addView(avatar,dp(52),dp(52));
        TextView name = label(current == null ? "当前账号" : current.name,16);
        name.setGravity(Gravity.CENTER_VERTICAL);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        account.addView(name,new LayoutParams(0,MATCH_PARENT,1));
        TextView manage = label("切换账号",13);
        account.addView(manage,WRAP_CONTENT,MATCH_PARENT);
        account.addView(icon(R.drawable.ic_chevron_right,34,16),dp(34),dp(34));
        press(account,() -> {dialog.dismiss(); MainActivity.openSettingsWithAccounts();});
        LayoutParams ap = new LayoutParams(MATCH_PARENT,dp(60));
        ap.setMargins(dp(4),0,dp(4),dp(14));
        body.addView(account,ap);
        int[] icons={0,R.drawable.shell_top,0,R.drawable.shell_download,
                R.drawable.shell_eye,R.drawable.shell_site,R.drawable.ic_nav_ai,0,
                R.drawable.n_columns,R.drawable.shell_site,R.drawable.ic_nav_live,0,
                R.drawable.n_expand,R.drawable.t_bar_hide,R.drawable.t_palette,(dark?R.drawable.t_mode_night:R.drawable.t_mode),R.drawable.t_filter};
        Runnable[] handlers={null,host::scrollToTop,null,
            ()->host.startActivity(new Intent(host,DownloadManagerActivity.class).putExtra("extra_dark_mode",dark)),
            ()->{boolean on=!AppSettings.isEyeCareEnabled(host);AppSettings.setEyeCareEnabled(host,on);
              EyeCareOverlay.refresh(host);host.showToast(on?"护眼模式已开启":"护眼模式已关闭");},
            host::openLogin,host::openShellAi,null,toggleColumns,openSite,host::openShellLive,null,
            ()->{boolean on=!AppSettings.isImmersiveBrowsingEnabled(host);AppSettings.setImmersiveBrowsingEnabled(host,on);host.showToast(on?"下次打开笔记将直接进入沉浸浏览":"已关闭沉浸浏览");},
            ()->{boolean on=!AppSettings.isHideBottomBarOnScroll(host);AppSettings.setHideBottomBarOnScroll(host,on);host.showToast(on?"向下浏览时收起底栏，往回滑动恢复":"滑动时保留底栏");},
            ()->SettingsActivity.openClassicTool(host,"theme"),
            ()->SettingsActivity.pickMode(host,()->{if(dark!=AppSettings.isNightMode(host))host.recreate();}),
            ()->SettingsActivity.openClassicTool(host,"filter")};
        LinearLayout row=null;
        int columns=host.getResources().getConfiguration().screenWidthDp<360||getResources().getConfiguration().fontScale>1.15f?3:4;
        for(int id:config.visible()){
            if(row==null||row.getChildCount()==columns)row=row(body);
            tool(row,names[id],icons[id],handlers[id]);
        }
        if(row!=null)while(row.getChildCount()<columns)row.addView(new View(host),new LayoutParams(0,1,1));
        dialog.setContentView(scroll);
        Window w = dialog.getWindow();
        w.setGravity(Gravity.BOTTOM);
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.setDimAmount(.36f);
        w.setWindowAnimations(R.style.ShellPanelMotion);
        w.setLayout(Math.min(dp(540),host.getResources().getDisplayMetrics().widthPixels),WRAP_CONTENT);
        dialog.show(); ReadingSystemBars.dialog(dialog);
        grip.post(() -> {
            android.graphics.Rect area = new android.graphics.Rect();
            grip.getHitRect(area);
            area.inset(-dp(100),-dp(15));
            body.setTouchDelegate(new android.view.TouchDelegate(area,grip));
        });
    }
    private LinearLayout row(LinearLayout parent) {
        LinearLayout row = new LinearLayout(host);
        parent.addView(row,MATCH_PARENT,WRAP_CONTENT);
        return row;
    }
    private View tool(LinearLayout row,String title,int resource,Runnable action) {
        LinearLayout cell = new LinearLayout(host);
        cell.setOrientation(VERTICAL);
        cell.setGravity(Gravity.CENTER);
        ImageView image = icon(resource,48,23);
        boolean selected = (resource==R.drawable.shell_eye && AppSettings.isEyeCareEnabled(host))
                || (resource==R.drawable.n_expand && AppSettings.isImmersiveBrowsingEnabled(host))
                || (resource==R.drawable.t_bar_hide && AppSettings.isHideBottomBarOnScroll(host));
        image.setBackground(round(selected ? ThemeColor.softColor(accent,dark) : raised,16));
        if (selected) image.setColorFilter(accent);
        cell.addView(image,dp(48),dp(48));
        TextView caption = label(title,12);
        caption.setSingleLine(false);caption.setMaxLines(2);
        caption.setPadding(dp(2),dp(7),dp(2),0);
        cell.addView(caption,MATCH_PARENT,WRAP_CONTENT);
        boolean toggle=resource==R.drawable.shell_eye||resource==R.drawable.n_expand||resource==R.drawable.t_bar_hide;
        cell.setContentDescription(toggle?title+(selected?"，已开启":"，已关闭"):title);cell.setSelected(selected);
        cell.setPadding(0,dp(10),0,dp(10));
        row.addView(cell,new LayoutParams(0,WRAP_CONTENT,1));
        press(cell,() -> { if (panel != null) panel.dismiss(); action.run(); });
        return cell;
    }
}


