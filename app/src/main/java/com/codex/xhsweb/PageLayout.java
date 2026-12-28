package com.codex.xhsweb;

import android.content.Context;
import android.graphics.*;
import android.os.Build;
import android.view.View;
import android.widget.LinearLayout;

/**
 * Vertical LinearLayout for a page whose top bar can be pinned as an overlay.
 * The pinned child keeps its slot in the flow with height 0 so the content
 * starts at y=0 (behind the floating bar), is measured/laid out at the top
 * with its own margins, drawn last (above the content) and receives touches
 * first through a higher elevation.
 */
final class PageLayout extends LinearLayout implements GlassScene {
    @Override public View surface(){return this;}
    private View pinned;
    private int pinnedHeight;
    private boolean pinnedOn;
    private boolean liveGlass;
    private Runnable refreshCompatBars;
    private boolean legacyBodyDirty=true;
    private boolean sceneDirty=true, samplingDemand=true;
    void markSceneDirty(){sceneDirty=true;}
    public void setSamplingDemand(boolean demand){
        if(samplingDemand==demand)return;
        samplingDemand=demand;sceneDirty=true;legacyBodyDirty=true;
        if(!demand)releaseScene();
        invalidate();
    }
    private void releaseScene(){
        if(Build.VERSION.SDK_INT>=31&&scene!=null){scene.node.discardDisplayList();scene=null;}
    }
    void onCompatBodyChange(Runnable refresh){refreshCompatBars=refresh;}
    @Override public void onDescendantInvalidated(View child,View target){
        if(child!=pinned){legacyBodyDirty=true;sceneDirty=true;}
        super.onDescendantInvalidated(child,target);
    }
    private final android.view.ViewTreeObserver.OnPreDrawListener beforeDraw=()->{
        if(Build.VERSION.SDK_INT>=31||!liveGlass||!samplingDemand||!isShown()||refreshCompatBars==null)return true;
        boolean dirty=legacyBodyDirty;
        if(!dirty && Build.VERSION.SDK_INT<26){
            for(int i=0;i<getChildCount();i++){
                View child=getChildAt(i);
                if(child!=pinned&&child.getVisibility()==VISIBLE&&child.isDirty()){dirty=true;break;}
            }
        }
        legacyBodyDirty=false;
        if(dirty)refreshCompatBars.run();
        return true;
    };
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();legacyBodyDirty=true;sceneDirty=true;
        if(Build.VERSION.SDK_INT<31)getViewTreeObserver().addOnPreDrawListener(beforeDraw);
    }
    private Scene scene;
    @android.annotation.TargetApi(31)
    private static final class Scene {
        final RenderNode node=new RenderNode("Batared page below chrome");
    }
    void setLiveGlass(boolean live){
        if(liveGlass==live)return;
        liveGlass=live;sceneDirty=true;legacyBodyDirty=true;invalidate();
        if(!live)releaseScene();
    }
    public boolean hasScene(){return Build.VERSION.SDK_INT>=31&&samplingDemand&&scene!=null&&scene.node.hasDisplayList();}
    @android.annotation.TargetApi(31)
    public Object sceneNode(){return scene.node;}
    @Override protected void onDetachedFromWindow(){
        if(Build.VERSION.SDK_INT<31 && getViewTreeObserver().isAlive())getViewTreeObserver().removeOnPreDrawListener(beforeDraw);
        releaseScene();
        super.onDetachedFromWindow();
    }

    PageLayout(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setGravity(android.view.Gravity.START);
    }

    void pinOverlay(View bar, int height) {
        if(pinnedOn && pinned==bar && pinnedHeight==height)return;
        pinned = bar;
        pinnedHeight = height;
        pinnedOn = true;
        requestLayout();
    }

    void clearPinned() {
        pinned = null;
        pinnedHeight = 0;
        pinnedOn = false;
        requestLayout();
    }

    boolean isPinned() { return pinnedOn; }

    private LinearLayout.LayoutParams pinnedParams() {
        if (!pinnedOn || pinned == null) return null;
        return pinned.getLayoutParams() instanceof LinearLayout.LayoutParams
                ? (LinearLayout.LayoutParams) pinned.getLayoutParams() : null;
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        // The pinned bar's margins place the bar itself; they must not push the content down,
        // otherwise the page gains an extra status-bar inset of blank space under the bar.
        LinearLayout.LayoutParams lp = pinnedParams();
        int top = 0, bottom = 0;
        if (lp != null) { top = lp.topMargin; bottom = lp.bottomMargin; lp.topMargin = 0; lp.bottomMargin = 0; }
        super.onMeasure(widthSpec, heightSpec);
        if (lp != null) { lp.topMargin = top; lp.bottomMargin = bottom; }
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        sceneDirty=true;legacyBodyDirty=true;
        LinearLayout.LayoutParams flow = pinnedParams();
        int flowTop = 0, flowBottom = 0;
        if (flow != null) { flowTop = flow.topMargin; flowBottom = flow.bottomMargin; flow.topMargin = 0; flow.bottomMargin = 0; }
        super.onLayout(changed, l, t, r, b);
        if (flow != null) { flow.topMargin = flowTop; flow.bottomMargin = flowBottom; }
        if (pinnedOn && pinned != null) {
            // Measure after the flow layout pass so the pinned bar keeps its 0-height slot.
            int width = getMeasuredWidth() - getPaddingLeft() - getPaddingRight();
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) pinned.getLayoutParams();
            int bw = Math.max(0, width - lp.leftMargin - lp.rightMargin);
            pinned.measure(MeasureSpec.makeMeasureSpec(bw, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(pinnedHeight, MeasureSpec.EXACTLY));
            int left = getPaddingLeft() + lp.leftMargin;
            int top = getPaddingTop() + lp.topMargin;
            pinned.layout(left, top, left + pinned.getMeasuredWidth(), top + pinnedHeight);
        }
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        if(liveGlass && samplingDemand && Build.VERSION.SDK_INT>=31 && canvas.isHardwareAccelerated()
                && getWidth()>0 && getHeight()>0) {
            if(scene==null)scene=new Scene();
            android.graphics.RenderNode node=scene.node;
            // Chrome-only repaint (including selected capsule motion) reuses
            // the exact same scene; only a body/layout change records new commands.
            if(sceneDirty||!node.hasDisplayList()||node.getWidth()!=getWidth()||node.getHeight()!=getHeight()){
                node.setPosition(0,0,getWidth(),getHeight());
                android.graphics.RecordingCanvas frame=node.beginRecording(getWidth(),getHeight());
                sceneDirty=false;
                // The actual View already drew its paper background. Record
                // only its children to avoid another full-screen fill.
                try { drawBodyChildren(frame); }
                finally {node.endRecording();}
            }
            canvas.drawRenderNode(node);
        } else drawBodyChildren(canvas);
        if(pinnedOn && pinned!=null && pinned.getVisibility()==VISIBLE)
            drawChild(canvas,pinned,getDrawingTime());
    }
    // Same visual tree and native RecyclerView display lists as normal presentation.
    // Never draws the pinned header, so a bar cannot recursively sample itself.
    public void paintPageBackground(Canvas canvas){
        if(getBackground()!=null)getBackground().draw(canvas);
    }
    public int paperArgb(){
        return getBackground() instanceof android.graphics.drawable.ColorDrawable?
                ((android.graphics.drawable.ColorDrawable)getBackground()).getColor():Color.TRANSPARENT;
    }
    public void paintSoftwareBody(Canvas canvas) {
        paintPageBackground(canvas);drawBodyChildren(canvas);
    }
    private void drawBodyChildren(Canvas canvas) {
        if (!pinnedOn || pinned == null) {super.dispatchDraw(canvas);return;}
        int n = getChildCount();
        long time = getDrawingTime();
        for (int i = 0; i < n; i++) {
            View child = getChildAt(i);
            if (child == pinned || child.getVisibility() != VISIBLE) continue;
            drawChild(canvas, child, time);
        }

    }
}
