package com.codex.xhsweb;

import android.view.*;
import android.widget.FrameLayout;

/** Reserve only the left edge. The rest of a gallery belongs to the pager. */
final class NativeStage extends FrameLayout {
    final NativeApp app;
    final int slop,edge;
    float startX,startY;
    boolean candidate,drag,swallow;
    NativeApp.Page shown,previous;
    NativeStage(NativeApp app){
        super(app.a);this.app=app;
        slop=ViewConfiguration.get(getContext()).getScaledTouchSlop();edge=app.dp(30);
    }
    // An outgoing view can still be drawn above the active page. Ignore that entire tap.
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN)swallow=app.current==null||app.current.view!=getChildAt(getChildCount()-1);
        if(swallow){
            if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL)swallow=false;
            return true;
        }
        return super.dispatchTouchEvent(e);
    }
    @Override public boolean onInterceptTouchEvent(MotionEvent e){
        if(e.getActionMasked()==MotionEvent.ACTION_DOWN){
            startX=e.getX();startY=e.getY();drag=false;
            candidate=startX<edge&&!app.stack.isEmpty()&&!app.official&&app.current.view==getChildAt(getChildCount()-1)
                    &&(app.current.noticeSwipe==null||!app.current.noticeSwipe.containsScreenPoint(e.getRawX(),e.getRawY()))
                    &&(app.current.reader==null||!app.current.reader.nativeFullscreen());
        }else if(candidate&&e.getActionMasked()==MotionEvent.ACTION_MOVE){
            float x=e.getX()-startX,y=Math.abs(e.getY()-startY);
            if(y>slop&&y>x||x< -slop||e.getPointerCount()>1)candidate=false;
            if(candidate&&x>slop&&x>1.5f*y){
                shown=app.current;previous=app.stack.peek();
                if(previous==null||previous.view.getParent()!=this||shown.reader!=null&&(shown.reader.zoomed()||shown.reader.album.canScrollHorizontally(-1)))return false;
                shown.view.animate().cancel();shown.view.setAlpha(1);shown.view.setTranslationY(0);
                previous.view.setVisibility(VISIBLE);
                drag=true;return true;
            }
        }
        return false;
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(!drag)return super.onTouchEvent(e);
        if(shown!=app.current){candidate=drag=false;shown=previous=null;return true;}
        float distance=Math.min(getWidth(),Math.max(0,e.getX()-startX));
        shown.view.setTranslationX(distance);
        if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL){
            drag=candidate=false;
            if(e.getActionMasked()==MotionEvent.ACTION_UP&&distance>getWidth()*.23f)app.back();
            else{
                View old=previous.view;
                shown.view.animate().translationX(0).setDuration(170).setInterpolator(NativeUi.EASE).withEndAction(()->{if(app.current.view!=old)old.setVisibility(INVISIBLE);}).start();
            }
            previous=null;shown=null;
        }
        return true;
    }
}
