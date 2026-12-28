package com.codex.xhsweb;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class AboutDeveloperActivity extends Activity {
    private int page, ink, muted, card, divider;
    private TextView name, biliStatus, coolStatus;
    private LinearLayout biliRow, coolRow;
    private CommunityInfo info;
    private final SharedPreferences.OnSharedPreferenceChangeListener listener=(prefs,key)->{
        if(key==null||key.startsWith("community_"))runOnUiThread(this::refresh);
    };
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        boolean dark=AppSettings.isNightMode(this);
        page=dark?0xff0a0a0a:Color.WHITE;
        ink=dark?0xfff2f2f2:0xff232323;
        muted=dark?0xffb1b1b1:0xff747478;
        card=dark?0xff1a1a1a:0xfff7f7f7;
        divider=dark?0xff2c2c2c:0xffe8e8e8;
        configureWindow();
        setContentView(build());
        EyeCareOverlay.attach(this);
        refresh();
    }
    @Override protected void onResume(){super.onResume();configureWindow();
        CommunityInfo.prefs(this).registerOnSharedPreferenceChangeListener(listener);refresh();
    }
    @Override protected void onPause(){
        CommunityInfo.prefs(this).unregisterOnSharedPreferenceChangeListener(listener);super.onPause();
    }
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)configureWindow();}
    private void configureWindow(){
        getWindow().setStatusBarColor(page);getWindow().setNavigationBarColor(page);
        int flags=page==Color.WHITE?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|(Build.VERSION.SDK_INT>=26?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0):0;
        ReadingSystemBars.apply(getWindow(),AppSettings.fullscreenReading(this),flags);
    }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView label(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(null,Typeface.BOLD);return t;
    }
    private GradientDrawable round(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    private RippleDrawable ripple(){return new RippleDrawable(ColorStateList.valueOf(0x22888888),null,round(Color.WHITE,12));}
    private LinearLayout column(){LinearLayout x=new LinearLayout(this);x.setOrientation(LinearLayout.VERTICAL);return x;}
    private View build(){
        LinearLayout root=column();root.setBackgroundColor(page);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(8),0,dp(16),0);
        ImageView back=new ImageView(this);back.setImageResource(R.drawable.ic_back_round);back.setColorFilter(ink);
        back.setPadding(dp(11),dp(11),dp(11),dp(11));back.setBackground(ripple());back.setContentDescription("返回");
        back.setOnClickListener(v->{Haptics.play(this,Haptics.TAP);finish();});
        header.addView(back,new LinearLayout.LayoutParams(dp(44),dp(44)));
        TextView title=label("关于作者",20,ink,true);header.addView(title);
        root.addView(header,new LinearLayout.LayoutParams(-1,dp(56)));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout body=column();body.setPadding(dp(20),dp(18),dp(20),dp(32));scroll.addView(body);
        LinearLayout profile=column();profile.setGravity(Gravity.CENTER);profile.setPadding(dp(20),dp(30),dp(20),dp(28));
        profile.setBackground(round(card,22));body.addView(profile,new LinearLayout.LayoutParams(-1,-2));
        ImageView avatar=new ImageView(this);avatar.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));avatar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        profile.addView(avatar,new LinearLayout.LayoutParams(dp(76),dp(76)));
        TextView role=label("开发者",12,ThemeColor.getPrimary(this),true);
        LinearLayout.LayoutParams roleParams=new LinearLayout.LayoutParams(-2,-2);roleParams.topMargin=dp(14);profile.addView(role,roleParams);
        name=label("暂未提供",24,ink,true);name.setGravity(Gravity.CENTER);name.setMaxLines(3);
        name.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);
        LinearLayout.LayoutParams nameP=new LinearLayout.LayoutParams(-1,-2);nameP.topMargin=dp(5);profile.addView(name,nameP);
        TextView project=label("Batared",13,muted,false);LinearLayout.LayoutParams projectP=new LinearLayout.LayoutParams(-2,-2);projectP.topMargin=dp(6);profile.addView(project,projectP);
        TextView social=label("社交平台",13,muted,true);
        LinearLayout.LayoutParams socialP=new LinearLayout.LayoutParams(-1,-2);socialP.setMargins(dp(4),dp(26),0,dp(8));body.addView(social,socialP);
        LinearLayout rows=column();rows.setBackground(round(card,18));body.addView(rows,new LinearLayout.LayoutParams(-1,-2));
        biliRow=platformRow(rows,"哔哩哔哩",R.drawable.ic_community_bilibili,0xfffce8ef,"bilibili");
        biliStatus=(TextView)((LinearLayout)biliRow.getChildAt(1)).getChildAt(1);
        View line=new View(this);line.setBackgroundColor(divider);LinearLayout.LayoutParams lineP=new LinearLayout.LayoutParams(-1,dp(1));lineP.setMargins(dp(68),0,dp(16),0);rows.addView(line,lineP);
        coolRow=platformRow(rows,"酷安",R.drawable.ic_community_cool,0xffe3f7ed,"cool");
        coolStatus=(TextView)((LinearLayout)coolRow.getChildAt(1)).getChildAt(1);
        return root;
    }
    private LinearLayout platformRow(LinearLayout parent,String title,int image,int badge,String platform){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14),dp(14),dp(14),dp(14));row.setMinimumHeight(dp(74));row.setBackground(ripple());
        ImageView icon=new ImageView(this);icon.setImageResource(image);icon.setPadding(dp(8),dp(8),dp(8),dp(8));icon.setBackground(round(badge,13));icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(icon,new LinearLayout.LayoutParams(dp(44),dp(44)));
        LinearLayout labels=column();LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.leftMargin=dp(12);
        labels.addView(label(title,16,ink,true));TextView status=label("暂未提供链接",12,muted,false);
        status.setSingleLine(true);status.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(4);labels.addView(status,sp);row.addView(labels,lp);
        ImageView arrow=new ImageView(this);arrow.setImageResource(R.drawable.ic_chevron_right);arrow.setColorFilter(muted);arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);row.addView(arrow,new LinearLayout.LayoutParams(dp(20),dp(20)));
        row.setOnClickListener(v->{
            CommunityInfo current=CommunityInfo.load(this);
            String url=platform.equals("bilibili")?current.bilibili:current.cool;
            if(url!=null&&!url.trim().isEmpty()){
                Haptics.play(this,Haptics.TAP);CommunityInfo.open(this,platform,url);
            }
        });parent.addView(row,new LinearLayout.LayoutParams(-1,-2));return row;
    }
    private void refresh(){
        if(name==null)return;
        info=CommunityInfo.load(this);String author=info.developer;
        name.setText(author==null||author.trim().isEmpty()?"暂未提供":author);
        refreshRow(biliRow,biliStatus,info.bilibili,"哔哩哔哩");
        refreshRow(coolRow,coolStatus,info.cool,"酷安");
    }
    private void refreshRow(LinearLayout row,TextView status,String url,String title){
        boolean active=url!=null&&!url.trim().isEmpty();
        status.setText(active?"查看作者主页":"暂未提供链接");
        row.setEnabled(active);row.setFocusable(active);row.setAlpha(active?1f:.64f);
        row.setContentDescription(title+"，"+status.getText());row.getChildAt(2).setVisibility(active?View.VISIBLE:View.INVISIBLE);
    }
}
