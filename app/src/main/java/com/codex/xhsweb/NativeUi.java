package com.codex.xhsweb;

import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.TextUtils;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.widget.*;
import static android.view.Gravity.*;

class NativeUi {
    final MainActivity a;
    final boolean dark;
    final int paper,ink,muted,fog,base,accent,hair,soft;
    static final int MATCH=-1,WRAP=-2;
    static final PathInterpolator EASE=new PathInterpolator(.2f,.78f,.18f,1);
    NativeUi(MainActivity activity,boolean night,int color){
        a=activity;dark=night;accent=night?ThemeColor.primaryForDark(color):color;
        paper=night?0xff15171b:Color.WHITE;ink=night?0xfff7f7f9:0xff1b1c22;muted=night?0xffacafbc:0xff717481;
        fog=night?0xff2a2d35:0xfff1f2f6;base=night?0xff101115:0xfff6f6f8;hair=night?0xff2b2e36:0xffededf1;
        soft=ThemeColor.softColor(accent,night);
    }
    int dp(int n){return a.dp(n);}
    LinearLayout box(boolean vertical){LinearLayout l=new LinearLayout(a);l.setOrientation(vertical?1:0);l.setGravity(vertical?START:CENTER_VERTICAL);return l;}
    LinearLayout.LayoutParams lp(int w,int h,float weight){return new LinearLayout.LayoutParams(w,h,weight);}
    FrameLayout.LayoutParams frame(int w,int h,int gravity){return new FrameLayout.LayoutParams(w,h,gravity);}
    void pad(View v,int l,int t,int r,int b){v.setPadding(dp(l),dp(t),dp(r),dp(b));}
    TextView text(String s,float size,int color,boolean bold){
        TextView v=new TextView(a);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setGravity(CENTER_VERTICAL);
        v.setIncludeFontPadding(false);if(bold)v.setTypeface(Typeface.DEFAULT_BOLD);return v;
    }
    TextView line(String s,float size,int color,boolean bold){TextView v=text(s,size,color,bold);v.setMaxLines(1);v.setEllipsize(TextUtils.TruncateAt.END);return v;}
    GradientDrawable round(int color,int r){GradientDrawable b=new GradientDrawable();b.setColor(color);b.setCornerRadius(dp(r));return b;}
    void click(View v,Runnable fn){
        v.setForeground(new RippleDrawable(ColorStateList.valueOf(ThemeColor.withAlpha(accent,28)),null,round(Color.WHITE,12)));
        v.setOnClickListener(x->fn.run());
    }
    ImageView icon(int res,int color,int padding){ImageView i=new ImageView(a);i.setImageResource(res);i.setColorFilter(color);pad(i,padding,padding,padding,padding);return i;}
    ImageView button(int res,String desc,Runnable fn){ImageView b=icon(res,ink,12);b.setContentDescription(desc);click(b,fn);return b;}
    TextView chip(String s,boolean active,Runnable fn){TextView v=line(s,14,active?accent:ink,active);pad(v,15,9,15,9);v.setGravity(CENTER);v.setBackground(round(active?soft:fog,20));v.setSelected(active);click(v,fn);return v;}
    ImageView photo(int radius){ImageView i=new ImageView(a);i.setBackground(round(fog,radius));i.setClipToOutline(true);i.setScaleType(ImageView.ScaleType.CENTER_CROP);return i;}
    void moveIn(View v,boolean push){
        v.animate().cancel();v.setAlpha(.25f);v.setTranslationX(push?dp(40):0);v.setTranslationY(push?0:dp(9));
        v.animate().alpha(1).translationX(0).translationY(0).setDuration(push?235:180).setInterpolator(EASE).start();
    }
    void hideKeys(View view){((android.view.inputmethod.InputMethodManager)a.getSystemService(android.content.Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(view.getWindowToken(),0);}
}
