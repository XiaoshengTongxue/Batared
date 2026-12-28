package com.codex.xhsweb;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewOutlineProvider;
import android.view.animation.PathInterpolator;
import android.widget.LinearLayout;

/** Draw behind the actual tab bounds, even after reordering or rotation. */
final class ShellTabs extends LinearLayout {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final LiveBarBackdrop backdrop=new LiveBarBackdrop(),selectedBackdrop=new LiveBarBackdrop();
    private final MainActivity host;
    private ValueAnimator motion;
    private int selected = -1;
    private float center;
    private float glideTo = -1f;
    private int style = AppSettings.BOTTOM_BAR_STYLE_CLASSIC;
    private boolean dark;
    private int paperColor = Color.WHITE;
    private int accentColor = Color.BLACK;
    private int blurDp = AppSettings.DEFAULT_BOTTOM_BAR_BLUR;
    private int transparency = AppSettings.DEFAULT_BOTTOM_BAR_TRANSPARENCY;
    private int selectedBlurDp = AppSettings.DEFAULT_BOTTOM_BAR_SELECTED_BLUR;
    private int selectedTransparency = AppSettings.DEFAULT_BOTTOM_BAR_SELECTED_TRANSPARENCY;
    // Long-press / press-and-slide: the selected capsule is grabbed and follows the finger.
    interface Pick { void pick(int index); }
    private Pick dragPick;
    private ValueAnimator pillAnim, dragCatch;
    private boolean dragArmed, dragActive;
    private boolean dragLongAllowed;
    private float dragDownX, dragDownY, dragX;
    // Long-press drag: the selected capsule lifts (grows) and follows the finger.
    private float pillScale = 1f;
    private static final float DRAG_SCALE = 1.22f;
    private final int dragSlop;
    private final Runnable dragLongPress = new Runnable() {
        @Override public void run() {
            if (dragArmed && !dragActive) startDrag(dragX);
        }
    };

    ShellTabs(MainActivity host) {
        super(host);
        this.host = host;
        dragSlop = ViewConfiguration.get(host).getScaledTouchSlop();
        setWillNotDraw(false);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                int w = view.getWidth(), h = view.getHeight();
                if (w <= 0 || h <= 0) {
                    outline.setEmpty();
                    return;
                }
                if (style == AppSettings.BOTTOM_BAR_STYLE_FLOATING) {
                    outline.setRoundRect(0, 0, w, h, h / 2f);
                } else {
                    outline.setRect(0, 0, w, h);
                }
            }
        });
    }

    void colors(boolean night, int paper, int softColor, int accent) {
        dark = night;
        paperColor = paper;
        accentColor = accent;
        setBackgroundColor(style == AppSettings.BOTTOM_BAR_STYLE_FLOATING ? Color.TRANSPARENT : paper);
    }

    void setStyle(int value) {
        if (style == value) return;
        boolean wasFloating = style == AppSettings.BOTTOM_BAR_STYLE_FLOATING;
        style = value;
        boolean floating = style == AppSettings.BOTTOM_BAR_STYLE_FLOATING;
        if (floating) {
            setBackgroundColor(Color.TRANSPARENT);
            setElevation(host.dp(9));

            refreshBackdrop();
        } else {
            setBackgroundColor(paperColor);
            setElevation(host.dp(4));
            if(wasFloating){backdrop.release();selectedBackdrop.release();}
        }
        invalidateOutline();
        invalidate();
    }

    /** Bar blur/transparency plus the selected pill's own blur/transparency. */
    void setGlass(int blurDp, int transparency, int selectedBlurDp, int selectedTransparency) {
        int b = Math.max(AppSettings.MIN_BOTTOM_BAR_BLUR, Math.min(AppSettings.MAX_BOTTOM_BAR_BLUR, blurDp));
        int t = Math.max(0, Math.min(100, transparency));
        int sb = Math.max(AppSettings.MIN_BOTTOM_BAR_BLUR, Math.min(AppSettings.MAX_BOTTOM_BAR_BLUR, selectedBlurDp));
        int st = Math.max(0, Math.min(100, selectedTransparency));
        if (b == this.blurDp && t == this.transparency
                && sb == this.selectedBlurDp && st == this.selectedTransparency) return;
        this.blurDp=b;this.transparency=t;this.selectedBlurDp=sb;this.selectedTransparency=st;
        refreshBackdrop();
    }
    private final Rect visibleRect=new Rect();
    private boolean visibleForGlass(){
        return isShown()&&getAlpha()>0f&&((getWidth()<=0||getHeight()<=0)||getGlobalVisibleRect(visibleRect));
    }
    boolean needsBackdrop(){
        // Insets may make getGlobalVisibleRect temporarily empty during GONE -> VISIBLE.
        // Demand follows attachment/visibility and the intended geometry; actual drawing
        // still respects the visual clipping rectangle. This rebuilds after IME dismissal.
        int bottomMargin=getLayoutParams() instanceof android.view.ViewGroup.MarginLayoutParams?
            ((android.view.ViewGroup.MarginLayoutParams)getLayoutParams()).bottomMargin:0;
        boolean wanted=isShown()&&getVisibility()==VISIBLE&&getAlpha()>0f
            &&(getHeight()<=0||getTranslationY()<getHeight()+bottomMargin);
        return style==AppSettings.BOTTOM_BAR_STYLE_FLOATING&&wanted&&
                (GlassRenderPolicy.sample(blurDp,transparency,true)||
                GlassRenderPolicy.sample(selectedBlurDp,selectedTransparency,blurDp==0&&transparency==100));
    }
    void refreshBackdrop(){
        host.syncGlassDemand();
        if(style==AppSettings.BOTTOM_BAR_STYLE_FLOATING&&visibleForGlass())invalidate();
    }
    @Override protected void onDetachedFromWindow(){
        removeCallbacks(dragLongPress);
        if(motion!=null){motion.cancel();motion=null;}
        if(pillAnim!=null){pillAnim.cancel();pillAnim=null;}
        if(dragCatch!=null){dragCatch.cancel();dragCatch=null;}
        dragArmed=dragActive=false;pillScale=1f;
        backdrop.release();selectedBackdrop.release();super.onDetachedFromWindow();
    }

    void select(int index, int color, boolean animate) {
        paint.setColor(color);
        invalidate();
        if (index == selected && motion != null && motion.isRunning()) return;
        if(index==selected&&index>=0&&index<getChildCount()&&!dragActive&&pillScale==1f){
            View slot=getChildAt(index);
            if(Math.abs(center-(slot.getLeft()+slot.getRight())*.5f)<.25f)return;
        }
        if (motion != null) motion.cancel();
        int previous = selected;
        selected = index;
        if (index < 0 || !isLaidOut()) return;
        View target = getChildAt(index);
        float to = (target.getLeft()+target.getRight())*.5f;
        // A freshly added tab has no bounds yet: gliding to 0 would park the capsule off the
        // bar. Leave it to onLayout, which places the capsule on the real slot.
        if (to <= 0) return;
        if (previous < 0 || !animate || !isShown()) { center = to; return; }
        glide(to);
    }
    /** Moves the selected capsule from its current position to the new tab. */
    private void glide(float to) {
        if (motion != null) motion.cancel();
        glideTo = to;
        motion = ValueAnimator.ofFloat(center, to);
        motion.setInterpolator(new PathInterpolator(.22f,.8f,.23f,1f));
        motion.setDuration(290);
        motion.addUpdateListener(a -> { center = (float)a.getAnimatedValue(); invalidate(); });
        motion.start();
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b) {
        super.onLayout(changed,l,t,r,b);
        if(style==AppSettings.BOTTOM_BAR_STYLE_FLOATING)host.syncGlassDemand();
        if (selected < 0 || selected >= getChildCount()) return;
        View target = getChildAt(selected);
        float to = (target.getLeft()+target.getRight())*.5f;
        if (to <= 0) return;
        if (motion != null && motion.isRunning()) {
            // Keep gliding towards the new tab centre; retarget when the tabs were re-laid out.
            center = (float) motion.getAnimatedValue();
            if (Math.abs(to - glideTo) > .5f) glide(to);
            return;
        }
        center = to;
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (style == AppSettings.BOTTOM_BAR_STYLE_FLOATING){
            host.syncGlassDemand(); // also covers IME/rotation/style layouts completed since the last visibility callback
            drawGlass(canvas,w,h);
        }
        if (selected < 0 || selected >= getChildCount()) return;
        int top = getPaddingTop(), ch = h - top - getPaddingBottom();
        if (ch <= 0) return;
        View tab = getChildAt(selected);
        if (style == AppSettings.BOTTOM_BAR_STYLE_CLASSIC) {
            float half = host.dp(12) * (1f + (pillScale - 1f) * .45f);
            canvas.drawRoundRect(center - half, top, center + half, top + host.dp(3), host.dp(2), host.dp(2), paint);
            return;
        }
        // 2.4.1 capsule highlight; inside the floating glass bar it becomes a frosted glass pill.
        // While long-press dragging, the selected capsule grows and tracks the finger.
        float s = pillScale;
        float half = Math.min(host.dp(49), tab.getWidth() * .45f) * s;
        float base = Math.min(host.dp(46), ch - host.dp(6));
        float height = Math.min(ch - host.dp(2), base * s);
        float y = top + ch * .5f;
        if (style == AppSettings.BOTTOM_BAR_STYLE_FLOATING) {
            drawGlassPill(canvas, center, half, y, height);
        } else {
            canvas.drawRoundRect(center - half, y - height / 2, center + half, y + height / 2,
                    height / 2, height / 2, paint);
        }
    }

    void setOnDragPick(Pick pick) { dragPick = pick; }

    private float clampDragX(float x) {
        int w = getWidth();
        float pad = Math.min(host.dp(24), w * .12f);
        return Math.max(pad, Math.min(w - pad, x));
    }

    /** The dragged capsule stays within the row of tab centres. */
    private float dragCenterFor(float x) {
        int n = getChildCount();
        if (n <= 0) return x;
        View first = getChildAt(0), last = getChildAt(n - 1);
        float lo = (first.getLeft() + first.getRight()) * .5f;
        float hi = (last.getLeft() + last.getRight()) * .5f;
        return Math.max(lo, Math.min(hi, x));
    }

    private int dragIndexAt(float x) {
        int best = -1;
        float bestDist = Float.MAX_VALUE;
        for (int i = 0; i < getChildCount(); i++) {
            View c = getChildAt(i);
            if (x >= c.getLeft() && x <= c.getRight()) return i;
            float d = Math.min(Math.abs(x - c.getLeft()), Math.abs(x - c.getRight()));
            if (d < bestDist) { bestDist = d; best = i; }
        }
        return best;
    }

    private void startDrag(float x) {
        if (dragActive) return;
        dragActive = true;
        dragX = clampDragX(x);
        removeCallbacks(dragLongPress);
        // Cancel the child's press so its click / long-click never fires.
        long now = SystemClock.uptimeMillis();
        MotionEvent cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, dragDownX, dragDownY, 0);
        super.dispatchTouchEvent(cancel);
        cancel.recycle();
        if (motion != null) motion.cancel();
        // The selected capsule is grabbed: it flies under the finger, then tracks it directly.
        float grab = dragCenterFor(dragX);
        if (dragCatch != null) dragCatch.cancel();
        dragCatch = ValueAnimator.ofFloat(center, grab);
        dragCatch.setDuration(110);
        dragCatch.setInterpolator(new PathInterpolator(.2f,.8f,.2f,1f));
        dragCatch.addUpdateListener(a -> { center = (float) a.getAnimatedValue(); invalidate(); });
        dragCatch.start();
        // The capsule lifts: it grows while held.
        if (pillAnim != null) pillAnim.cancel();
        pillScale = 1f;
        pillAnim = ValueAnimator.ofFloat(1f, DRAG_SCALE);
        pillAnim.setDuration(190);
        pillAnim.setInterpolator(new android.view.animation.PathInterpolator(.2f,.9f,.25f,1.12f));
        pillAnim.addUpdateListener(a -> { pillScale = (float) a.getAnimatedValue(); invalidate(); });
        pillAnim.start();
        Haptics.play(host, Haptics.TAP);
        invalidate();
    }

    private void endDrag(int pickIndex) {
        removeCallbacks(dragLongPress);
        dragActive = false;
        if (dragCatch != null) { dragCatch.cancel(); dragCatch = null; }
        if (pillAnim != null) pillAnim.cancel();
        pillAnim = ValueAnimator.ofFloat(pillScale, 1f);
        pillAnim.setDuration(150);
        pillAnim.addUpdateListener(a -> { pillScale = (float) a.getAnimatedValue(); invalidate(); });
        pillAnim.start();
        if (pickIndex >= 0 && dragPick != null) dragPick.pick(pickIndex);
        // Picking another tab makes select() glide the capsule on to the new slot; if the
        // selection did not move (same tab / cancelled), glide the capsule back home.
        if (selected >= 0 && selected < getChildCount() && (motion == null || !motion.isRunning())) {
            View tab = getChildAt(selected);
            glide((tab.getLeft() + tab.getRight()) * .5f);
        }
        invalidate();
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            removeCallbacks(dragLongPress);
            if (dragActive) {
                if (dragCatch != null) { dragCatch.cancel(); dragCatch = null; }
                if (pillAnim != null) pillAnim.cancel();
                dragActive = false;
                pillScale = 1f;
                if (selected >= 0 && selected < getChildCount()) {
                    View tab = getChildAt(selected);
                    center = (tab.getLeft() + tab.getRight()) * .5f;
                }
            }
            dragArmed = isEnabled() && getChildCount() > 0;
            dragDownX = e.getX();
            dragDownY = e.getY();
            dragX = clampDragX(e.getX());
            View hit = null;
            for (int i = 0; i < getChildCount(); i++) {
                View c = getChildAt(i);
                if (c.getLeft() <= e.getX() && e.getX() < c.getRight()) { hit = c; break; }
            }
            // "我的" keeps its long-press shortcut to Settings; sliding still starts the ripple.
            dragLongAllowed = hit == null || !"mine".equals(String.valueOf(hit.getTag()));
            if (dragArmed && dragLongAllowed) postDelayed(dragLongPress, ViewConfiguration.getLongPressTimeout());
        } else if (action == MotionEvent.ACTION_MOVE) {
            if (dragActive) {
                dragX = clampDragX(e.getX());
                if (dragCatch != null) { dragCatch.cancel(); dragCatch = null; }
                center = dragCenterFor(dragX);
                invalidate();
                return true;
            }
            if (dragArmed) {
                float dx = e.getX() - dragDownX, dy = e.getY() - dragDownY;
                if (Math.abs(dx) > dragSlop && Math.abs(dx) > Math.abs(dy) * 1.1f) {
                    startDrag(e.getX());
                    return true;
                }
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            removeCallbacks(dragLongPress);
            if (dragActive) {
                dragArmed = false;
                int index = dragIndexAt(dragCenterFor(dragX));
                endDrag(action == MotionEvent.ACTION_UP ? index : -1);
                return true;
            }
            dragArmed = false;
        } else if (action == MotionEvent.ACTION_POINTER_DOWN) {
            removeCallbacks(dragLongPress);
        }
        return super.dispatchTouchEvent(e);
    }

    /**
     * Selected highlight of the floating bar: its own frosted glass layer.
     * The area behind the capsule is blurred with the selected-blur setting and
     * tinted with the selected transparency, so both can be tuned independently
     * from the bar itself.
     */
    private void drawGlassPill(Canvas canvas, float cx, float half, float y, float height) {
        float left = cx - half, right = cx + half;
        float top = y - height / 2, bottom = y + height / 2;
        float r = height / 2;
        selectedBackdrop.draw(canvas,host,this,left,top,right,bottom,selectedBlurDp,selectedTransparency,dark,
                blurDp==0&&transparency==100,selectedBlurDp==blurDp?backdrop:null);
        // Hairline rim only: keeps the capsule readable without any gloss or accent paint.
        float stroke = Math.max(1f, host.dp(1) * .7f);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(stroke);
        edge.setColor(dark ? 0x33FFFFFF : 0x40FFFFFF);
        canvas.drawRoundRect(left + stroke / 2, top + stroke / 2, right - stroke / 2, bottom - stroke / 2,
                r - stroke / 2, r - stroke / 2, edge);
        edge.setColor(dark ? 0x26000000 : 0x14000000);
        canvas.drawRoundRect(left, top, right, bottom, r, r, edge);
    }

    /** Draws the blurred backdrop, glass tint and hairline border of the floating bar. */
    private void drawGlass(Canvas canvas, int w, int h) {
        float radius = h / 2f;
        backdrop.draw(canvas,host,this,0,0,w,h,blurDp,transparency,dark,true,null);
        float stroke = Math.max(1f, host.dp(1) * .75f);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(stroke);
        edge.setColor(dark ? 0x30FFFFFF : 0x1F000000);
        canvas.drawRoundRect(stroke / 2, stroke / 2, w - stroke / 2, h - stroke / 2,
                radius - stroke / 2, radius - stroke / 2, edge);
    }

}
