package com.codex.xhsweb;

import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

/** Touch arbitration only for notification categories. Observe before child dispatch so
 * disallow-intercept requests from the scroll view cannot turn a drag into a row click. */
final class NoticeSwipeSurface extends FrameLayout {
    private static final int WAIT=0, HORIZONTAL=1, VERTICAL=2, CONSUMED=3;
    private final Runnable previous,next;
    private final int slop;
    private final float density;
    private final int[] position=new int[2];
    private float startX,startY;
    private int owner=WAIT,dir,pointer=-1;
    NoticeSwipeSurface(Context context,Runnable previous,Runnable next){
        super(context);this.previous=previous;this.next=next;
        slop=ViewConfiguration.get(context).getScaledTouchSlop();
        density=getResources().getDisplayMetrics().density;
        setClickable(true);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    boolean containsScreenPoint(float x,float y){
        if(!isShown())return false;
        getLocationOnScreen(position);
        return x>=position[0]&&x<position[0]+getWidth()&&y>=position[1]&&y<position[1]+getHeight();
    }
    private void cancelChild(MotionEvent e){
        MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
        try{super.dispatchTouchEvent(cancel);}finally{cancel.recycle();}
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        final int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            owner=WAIT;dir=0;pointer=e.getPointerId(0);startX=e.getX();startY=e.getY();
            return super.dispatchTouchEvent(e);
        }
        if(pointer==-1)return super.dispatchTouchEvent(e);
        if(action==MotionEvent.ACTION_CANCEL){
            if(owner!=HORIZONTAL&&owner!=CONSUMED)cancelChild(e);
            pointer=-1;owner=WAIT;return true;
        }
        if(action==MotionEvent.ACTION_POINTER_DOWN||action==MotionEvent.ACTION_POINTER_UP||e.getPointerCount()!=1||e.findPointerIndex(pointer)<0){
            if(owner!=HORIZONTAL&&owner!=CONSUMED)cancelChild(e);
            owner=CONSUMED;if(action==MotionEvent.ACTION_UP)pointer=-1;return true;
        }
        if(action!=MotionEvent.ACTION_MOVE&&action!=MotionEvent.ACTION_UP){
            return owner==HORIZONTAL||owner==CONSUMED||super.dispatchTouchEvent(e);
        }
        final float dx=e.getX()-startX,dy=e.getY()-startY,ax=Math.abs(dx),ay=Math.abs(dy);
        if(owner==WAIT){
            if(ax>slop&&ax>ay*1.25f){
                cancelChild(e);owner=HORIZONTAL;dir=dx>0?1:-1;
            }else if(ay>slop&&ay>=ax){
                if(action==MotionEvent.ACTION_UP){cancelChild(e);owner=CONSUMED;}else owner=VERTICAL;
            }else if(action==MotionEvent.ACTION_UP&&Math.max(ax,ay)>slop){
                cancelChild(e);owner=CONSUMED;
            }
        }
        if(owner==HORIZONTAL||owner==CONSUMED){
            if(action==MotionEvent.ACTION_UP){
                float threshold=Math.max(2.5f*slop,Math.min(56*density,Math.max(32*density,getWidth()*.12f)));
                boolean turn=owner==HORIZONTAL&&ax>=threshold&&ax>ay*1.25f&&dir*dx>0;
                pointer=-1;owner=WAIT;
                if(turn)(dx>0?previous:next).run();
            }
            return true;
        }
        if(action==MotionEvent.ACTION_UP)pointer=-1;
        return super.dispatchTouchEvent(e);
    }
}
