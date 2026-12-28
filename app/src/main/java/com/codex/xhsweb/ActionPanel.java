package com.codex.xhsweb;

import android.app.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.function.IntConsumer;
import static android.view.ViewGroup.LayoutParams.*;
import static android.view.Gravity.*;

/** In-app controls share the reading surface, type scale and user-selected colour. */
final class ActionPanel {
    final Activity host;
    final Dialog dialog;
    final LinearLayout frame,body,footer;
    final ScrollView scroll;
    final int paper,ink,muted,accent,soft,fog;
    final boolean dark;
    final float density;
    ActionPanel(Activity a,String title,String hint){
        host=a;density=a.getResources().getDisplayMetrics().density;
        dark=AppSettings.isNightMode(a);
        int primary=ThemeColor.getPrimary(a);
        accent=dark?ThemeColor.primaryForDark(primary):primary;
        paper=dark?0xff1a1b20:Color.WHITE;
        ink=dark?0xfff4f4f6:0xff202128;
        muted=dark?0xffb7b8c2:0xff666976;
        fog=dark?0xff292b32:0xfff4f5f8;
        soft=ThemeColor.softColor(accent,dark);
        dialog=new Dialog(a,dark?android.R.style.Theme_Material_Dialog_NoActionBar:android.R.style.Theme_Material_Light_Dialog_NoActionBar);
        dialog.setCanceledOnTouchOutside(true);
        frame=column();frame.setBackground(round(paper,22));frame.setClipToOutline(true);
        frame.setPadding(dp(18),dp(18),dp(18),dp(14));
        TextView heading=label(title,19,ink,true);
        heading.setPadding(dp(3),0,dp(3),0);androidx.core.view.ViewCompat.setAccessibilityHeading(heading,true);
        frame.addView(heading,MATCH_PARENT,WRAP_CONTENT);
        if(hint!=null&&!hint.isEmpty()){
            TextView sub=label(hint,13,muted,false);sub.setLineSpacing(dp(2),1);
            sub.setPadding(dp(3),dp(6),dp(3),0);frame.addView(sub,MATCH_PARENT,WRAP_CONTENT);
        }
        scroll=new ScrollView(a);scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        body=column();scroll.addView(body,MATCH_PARENT,WRAP_CONTENT);
        LinearLayout.LayoutParams list=new LinearLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT,1f);
        list.topMargin=dp(14);frame.addView(scroll,list);
        footer=new LinearLayout(a);footer.setGravity(CENTER_VERTICAL);
        LinearLayout.LayoutParams actions=new LinearLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT);
        actions.topMargin=dp(14);frame.addView(footer,actions);
    }
    int dp(int n){return Math.round(n*density);}
    LinearLayout column(){LinearLayout v=new LinearLayout(host);v.setOrientation(LinearLayout.VERTICAL);return v;}
    GradientDrawable round(int color,int radius){
        GradientDrawable shape=new GradientDrawable();shape.setColor(color);shape.setCornerRadius(dp(radius));return shape;
    }
    Drawable ripple(int base,int radius){
        return new RippleDrawable(ColorStateList.valueOf(ThemeColor.withAlpha(accent,48)),round(base,radius),round(Color.WHITE,radius));
    }
    TextView label(String title,int size,int color,boolean bold){
        TextView v=new TextView(host);v.setText(title);v.setTextSize(size);v.setTextColor(color);
        if(bold)v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setGravity(CENTER_VERTICAL);v.setIncludeFontPadding(false);return v;
    }
    ImageView icon(int res,int tint,int padding){
        ImageView v=new ImageView(host);v.setImageResource(res);v.setColorFilter(tint);
        int p=dp(padding);v.setPadding(p,p,p,p);return v;
    }
    void bind(View view,Runnable run){
        view.setFocusable(true);view.setOnClickListener(v->{Haptics.play(host,Haptics.TAP);run.run();});
    }
    TextView button(String text,boolean primary,Runnable run){
        TextView action=label(text,15,primary?ThemeColor.onPrimary(accent):ink,true);
        action.setGravity(CENTER);action.setPadding(dp(6),dp(9),dp(6),dp(9));
        action.setMinHeight(dp(46));action.setBackground(ripple(primary?accent:fog,23));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,WRAP_CONTENT,1f);
        if(footer.getChildCount()>0)lp.leftMargin=dp(10);
        bind(action,run);footer.addView(action,lp);return action;
    }
    void cancel(){button("取消",false,dialog::dismiss);}
    void heading(String text){
        TextView v=label(text,12,muted,true);v.setPadding(dp(8),dp(10),0,dp(5));body.addView(v,MATCH_PARENT,WRAP_CONTENT);
    }
    void row(String text,String description,int res,boolean selected,boolean choice,Runnable click){
        LinearLayout line=new LinearLayout(host);line.setGravity(CENTER_VERTICAL);line.setMinimumHeight(dp(52));
        line.setPadding(dp(12),dp(9),dp(9),dp(9));
        line.setBackground(ripple(selected?soft:Color.TRANSPARENT,14));line.setSelected(selected);
        if(res!=0){
            ImageView im=icon(res,selected?accent:ink,7);im.setBackground(round(selected?paper:fog,11));
            line.addView(im,dp(36),dp(36));
        }
        LinearLayout titles=column();titles.setPadding(res==0?0:dp(12),0,dp(6),0);
        titles.addView(label(text,15,selected?accent:ink,selected),MATCH_PARENT,WRAP_CONTENT);
        if(description!=null&&!description.isEmpty()){
            TextView sub=label(description,12,muted,false);sub.setPadding(0,dp(4),0,0);titles.addView(sub,MATCH_PARENT,WRAP_CONTENT);
        }
        line.addView(titles,new LinearLayout.LayoutParams(0,WRAP_CONTENT,1));
        if(choice)line.addView(new Mark(host,accent,muted,selected),dp(24),dp(24));
        else line.addView(icon(R.drawable.ic_chevron_right,muted,3),dp(24),dp(24));
        bind(line,()->{dialog.dismiss();click.run();});
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT);
        lp.bottomMargin=dp(3);body.addView(line,lp);
    }
    static final class Mark extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path tick=new Path();
        final int accent,muted;
        Mark(Activity a,int primary,int grey,boolean selected){
            super(a);accent=primary;muted=grey;setSelected(selected);
            paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
            tick.moveTo(7.5f,12);tick.lineTo(10.6f,15.2f);tick.lineTo(16.7f,8.8f);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onDraw(Canvas c){
            c.save();c.scale(getWidth()/24f,getHeight()/24f);
            paint.setStyle(isSelected()?Paint.Style.FILL:Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f);paint.setColor(isSelected()?accent:ThemeColor.withAlpha(muted,136));
            c.drawCircle(12,12,9.5f,paint);
            if(isSelected()){paint.setStyle(Paint.Style.STROKE);paint.setColor(ThemeColor.onPrimary(accent));paint.setStrokeWidth(2.1f);c.drawPath(tick,paint);}
            c.restore();
        }
    }
    EditText field(String hint,String initial,int type){
        EditText input=new EditText(host);input.setTextSize(16);input.setTextColor(ink);input.setHintTextColor(muted);
        input.setBackground(round(fog,14));input.setMinHeight(dp(52));input.setPadding(dp(14),dp(11),dp(14),dp(11));
        input.setInputType(type);input.setSingleLine(true);input.setHint(hint);input.setText(initial);
        input.setSelection(initial.length());input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        body.addView(input,MATCH_PARENT,WRAP_CONTENT);return input;
    }
    void show(){
        if(host.isFinishing()||host.isDestroyed())return;
        dialog.setContentView(frame);Window window=dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));window.setDimAmount(.38f);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dialog.show(); ReadingSystemBars.dialog(dialog);
        int width=host.getWindow().getDecorView().getWidth();
        if(width==0)width=host.getResources().getDisplayMetrics().widthPixels;
        window.setLayout(Math.min(dp(480),width-dp(width<dp(370)?24:38)),WRAP_CONTENT);
    }
    static void choices(Activity host,String title,String hint,String[] labels,int selected,IntConsumer picked){
        ActionPanel panel=new ActionPanel(host,title,hint);
        for(int i=0;i<labels.length;i++){
            final int index=i;
            panel.row(labels[i],"",0,index==selected,selected>=0,()->picked.accept(index));
        }
        panel.cancel();panel.show();
    }
    static void confirm(Activity host,String title,String message,String ok,Runnable run){
        ActionPanel p=new ActionPanel(host,title,"");
        TextView text=p.label(message,14,p.muted,false);text.setLineSpacing(p.dp(3),1);
        text.setPadding(p.dp(3),0,p.dp(3),0);p.body.addView(text,MATCH_PARENT,WRAP_CONTENT);
        p.cancel();p.button(ok,true,()->{p.dialog.dismiss();run.run();});p.show();
    }
}
