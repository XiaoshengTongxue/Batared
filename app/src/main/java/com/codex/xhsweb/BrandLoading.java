package com.codex.xhsweb;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.provider.Settings;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** A single, allocation-free drawing surface. No layout passes or timer when off screen. */
final class BrandLoading extends View {
    private final Drawable mark;
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval=new RectF();
    private final int tint, muted;
    private final float density, font;
    private String label;
    private final boolean compact;
    private ValueAnimator ticker;
    private float phase;
    BrandLoading(Context context,int surface,int tint,int text,String name){
        this(context,surface,tint,text,name,false);
    }
    BrandLoading(Context context,int surface,int tint,int text,String name,boolean compact){
        super(context);this.tint=tint;muted=text;label=name;this.compact=compact;
        density=getResources().getDisplayMetrics().density;font=getResources().getDisplayMetrics().scaledDensity;
        mark=context.getDrawable(R.drawable.ic_brand_tuber).mutate();
        mark.setBounds(-25,-25,25,25);
        setBackgroundColor(surface);setClickable(!compact);setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);setContentDescription(name);
    }
    void setLabel(String name){
        if(label.equals(name))return;
        label=name;setContentDescription(name);invalidate();
    }
    private boolean motion(){
        if(Build.VERSION.SDK_INT>=26)return ValueAnimator.areAnimatorsEnabled();
        return Settings.Global.getFloat(getContext().getContentResolver(),Settings.Global.ANIMATOR_DURATION_SCALE,1f)>0f;
    }
    private void update(){
        if(!isAttachedToWindow()||getWindowVisibility()!=VISIBLE||!isShown()||!motion()){stop();return;}
        if(ticker!=null)return;
        ticker=ValueAnimator.ofFloat(0f,1f);ticker.setDuration(1700);ticker.setRepeatCount(ValueAnimator.INFINITE);
        ticker.setInterpolator(new LinearInterpolator());
        ticker.addUpdateListener(v->{phase=(float)v.getAnimatedValue();invalidate();});ticker.start();
    }
    private void stop(){if(ticker!=null){ticker.cancel();ticker.removeAllUpdateListeners();ticker=null;}phase=0;invalidate();}
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();update();}
    @Override protected void onDetachedFromWindow(){stop();super.onDetachedFromWindow();}
    @Override protected void onVisibilityChanged(View v,int visibility){super.onVisibilityChanged(v,visibility);if(mark!=null)update();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(mark!=null)update();}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        if(compact){
            pen.setTextSize(13*font);pen.setTextAlign(Paint.Align.LEFT);
            float cy=getHeight()*.5f,tw=pen.measureText(label);
            float left=(getWidth()-tw-56*density)*.5f;
            c.save();c.translate(left+12*density,cy);c.scale(.40f*density,.40f*density);
            c.rotate((float)Math.sin(phase*2*Math.PI)*8);c.translate(0,(float)(Math.cos(phase*2*Math.PI)-1)*2.5f);mark.draw(c);c.restore();
            pen.setColor(muted);c.drawText(label,left+32*density,cy-(pen.ascent()+pen.descent())*.5f,pen);
            for(int i=0;i<3;i++){float t=(float)(1+Math.cos(phase*2*Math.PI-i*.9))*.5f;pen.setColor(tint);pen.setAlpha((int)(65+120*t));
                c.drawCircle(left+tw+(40+i*6)*density,cy,(1.35f+t*.45f)*density,pen);}
            return;
        }
        float cx=getWidth()*.5f,cy=getHeight()*.42f;
        c.save();c.translate(cx,cy);c.scale(density,density);
        double wave=(1-Math.cos(phase*Math.PI*2))*.5;float lift=(float)(wave*5.5);
        pen.setColor(tint);pen.setAlpha(24);oval.set(-30+lift,32,30-lift,36-lift*.32f);c.drawOval(oval,pen);
        c.save();c.translate(0,-lift);c.rotate((float)Math.sin(phase*2*Math.PI)*4);mark.draw(c);c.restore();
        for(int i=0;i<3;i++){
            double t=(1+Math.cos(phase*2*Math.PI-i*.85))*.5;
            pen.setColor(tint);pen.setAlpha((int)(60+120*t));c.drawCircle((i-1)*9f,77,1.75f+(float)t*.65f,pen);
        }
        c.restore();
        pen.setColor(muted);pen.setTextSize(13*font);pen.setTextAlign(Paint.Align.CENTER);
        c.drawText(label,cx,cy+58*density,pen);
    }
}