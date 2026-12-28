package com.codex.xhsweb;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.LinearLayout;

/** Floating header with a frame-synchronous view of the content beneath it. */
class GlassBar extends LinearLayout {
    private final MainActivity host;
    private final Paint edge=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final LiveBarBackdrop backdrop=new LiveBarBackdrop();

    private boolean glassOn;
    private boolean dark;
    private boolean hasOwnBackground;
    private int paperColor = Color.WHITE;
    private int blurDp = AppSettings.DEFAULT_TOP_BAR_BLUR;
    private int transparency = AppSettings.DEFAULT_TOP_BAR_TRANSPARENCY;

    GlassBar(MainActivity host) {
        super(host);
        this.host = host;
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setWillNotDraw(false);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                int w = view.getWidth(), h = view.getHeight();
                if (!glassOn || w <= 0 || h <= 0) {
                    outline.setEmpty();
                    return;
                }
                outline.setRoundRect(0, 0, w, h, h / 2f);
            }
        });
    }

    /** Keep the bar's own opaque colour for the classic (non-floating) look. */
    @Override public void setBackgroundColor(int color) {
        paperColor = color;
        hasOwnBackground = true;
        super.setBackgroundColor(glassOn ? Color.TRANSPARENT : color);
    }

    /** Bars without their own colour stay transparent in classic mode (the page paints paper). */
    private void applyBackground() {
        super.setBackgroundColor(glassOn || !hasOwnBackground ? Color.TRANSPARENT : paperColor);
    }

    void setGlassDark(boolean night) {
        dark = night;
        if (glassOn) invalidate();
    }

    void setGlass(boolean enabled, int blurDp, int transparency) {
        int b = Math.max(AppSettings.MIN_BOTTOM_BAR_BLUR, Math.min(AppSettings.MAX_BOTTOM_BAR_BLUR, blurDp));
        int t = Math.max(0, Math.min(100, transparency));
        boolean changed = enabled != glassOn || b != this.blurDp || t != this.transparency;
        if (!changed) return;
        boolean was = glassOn;
        glassOn = enabled;
        this.blurDp = b;
        this.transparency = t;
        applyBackground();
        setElevation(glassOn ? host.dp(8) : 0);
        if(was&&!glassOn)backdrop.release();
        invalidateOutline();
        invalidate();
    }

    boolean isGlassOn() { return glassOn; }

    private final Rect visibleRect=new Rect();
    boolean needsBackdrop(){
        return glassOn&&GlassRenderPolicy.sample(blurDp,transparency,true)&&visibleForGlass();
    }
    private boolean visibleForGlass(){
        return isShown()&&getAlpha()>0f&&((getWidth()<=0||getHeight()<=0)||getGlobalVisibleRect(visibleRect));
    }
    void refreshBackdrop(){
        host.syncGlassDemand();
        if(glassOn&&visibleForGlass())invalidate();
    }
    @Override protected void onDetachedFromWindow(){
        backdrop.release();super.onDetachedFromWindow();
    }
    @Override protected void onDraw(Canvas canvas) {
        if(glassOn && getWidth()>0 && getHeight()>0)drawGlass(canvas,getWidth(),getHeight());
        super.onDraw(canvas);
    }
    private void drawGlass(Canvas canvas,int w,int h){
        float radius=h*.5f;
        backdrop.draw(canvas,host,this,0,0,w,h,blurDp,transparency,dark,true,null);
        float stroke = Math.max(1f, host.dp(1) * .75f);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(stroke);
        edge.setColor(dark ? 0x30FFFFFF : 0x1F000000);
        canvas.drawRoundRect(stroke / 2, stroke / 2, w - stroke / 2, h - stroke / 2,
                radius - stroke / 2, radius - stroke / 2, edge);
    }

}
