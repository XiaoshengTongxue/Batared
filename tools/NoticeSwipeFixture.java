package com.codex.xhsweb;

import android.app.Activity;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import android.graphics.Color;
import android.view.Gravity;
import java.util.ArrayList;

/** Offline fixture that exercises the production alert gesture container via Android's
 * actual touch dispatch and child cancellation, without official network/account state. */
public final class NoticeSwipeFixture extends Activity {
    private int category=0, opens, avatarOpens, rowOpens, switches, avatarCancels, rowCancels;
    private int refreshes, scrollEvents;
    private NoticeSwipeSurface pager;
    private ScrollView scroll;
    private LinearLayout list;
    private TextView status, row, avatar, tabs;
    private View blank;
    private long down;
    private interface Step { void run(); }
    private final ArrayList<Step> tests=new ArrayList<>();
    private int testIndex, pass;
    private final String[] names={"Likes and saves","New followers","Comments and mentions"};
    private int dp(int d){return Math.round(d*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);
        tabs=new TextView(this);tabs.setGravity(Gravity.CENTER);tabs.setTextSize(18);
        root.addView(tabs,new LinearLayout.LayoutParams(-1,dp(48)));
        pager=new NoticeSwipeSurface(this,()->change(-1),()->change(1));
        root.addView(pager,new LinearLayout.LayoutParams(-1,0,1));
        scroll=new ScrollView(this);scroll.setFillViewport(true);
        list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list,new ScrollView.LayoutParams(-1,-2));
        pager.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
        for(int i=0;i<30;i++) {
            LinearLayout item=new LinearLayout(this);item.setOrientation(LinearLayout.HORIZONTAL);
            TextView face=new TextView(this);face.setText("Avatar "+i);face.setGravity(Gravity.CENTER);face.setBackgroundColor(0xffe7e7e7);
            TextView body=new TextView(this);body.setText("Notification "+i+" (open profile)");body.setGravity(Gravity.CENTER_VERTICAL);
            face.setOnClickListener(v->{opens++;avatarOpens++;update();});
            body.setOnClickListener(v->{opens++;rowOpens++;update();});
            face.setOnTouchListener((v,e)->{if(e.getActionMasked()==MotionEvent.ACTION_CANCEL)avatarCancels++;return false;});
            body.setOnTouchListener((v,e)->{if(e.getActionMasked()==MotionEvent.ACTION_CANCEL)rowCancels++;return false;});
            item.addView(face,new LinearLayout.LayoutParams(dp(76),-1));
            item.addView(body,new LinearLayout.LayoutParams(0,-1,1));
            list.addView(item,new LinearLayout.LayoutParams(-1,dp(80)));
            if(i==0){avatar=face;row=body;blank=new View(this);list.addView(blank,new LinearLayout.LayoutParams(-1,dp(48)));}
        }
        scroll.setOnScrollChangeListener((v,x,y,ox,oy)->{if(y!=oy)scrollEvents++;});
        status=new TextView(this);status.setTextSize(12);status.setGravity(Gravity.CENTER);
        root.addView(status,new LinearLayout.LayoutParams(-1,dp(48)));
        setContentView(root);update();
        // Real ADB swipes/taps can be tried after the self-tests (UI exposes counters).
        pager.postDelayed(()->{if(getIntent().getBooleanExtra("selftest",true))begin();},450);
    }
    private void change(int d){int next=Math.max(0,Math.min(names.length-1,category+d));if(next==category)return;category=next;switches++;update();}
    private void update(){
        tabs.setText(names[category]);
        status.setText("category="+category+" opens="+opens+" avatar="+avatarOpens+" row="+rowOpens+" switches="+switches);
    }
    private float px(View v,float frac) {int[] loc=new int[2];v.getLocationInWindow(loc);return loc[0]+v.getWidth()*frac;}
    private float py(View v,float frac) {int[] loc=new int[2];v.getLocationInWindow(loc);return loc[1]+v.getHeight()*frac;}
    private void send(int action,float x,float y,long time){
        MotionEvent e=MotionEvent.obtain(down,time,action,x,y,0);
        try {dispatchTouchEvent(e);} finally {e.recycle();}
    }
    private void gesture(float x,float y,float dx,float dy,boolean cancel,boolean reverse) {
        down=SystemClock.uptimeMillis();
        send(MotionEvent.ACTION_DOWN,x,y,down);
        for(int i=1;i<=8;i++)send(MotionEvent.ACTION_MOVE,x+dx*i/8,y+dy*i/8,down+i*17);
        if(reverse){for(int i=1;i<=8;i++)send(MotionEvent.ACTION_MOVE,x+dx*(8-i)/8,y+dy*(8-i)/8,down+(8+i)*17);}
        send(cancel?MotionEvent.ACTION_CANCEL:MotionEvent.ACTION_UP,reverse?x:x+dx,reverse?y:y+dy,down+300);
    }
    private void twoFinger(float x,float y,float delta) {
        down=SystemClock.uptimeMillis();send(MotionEvent.ACTION_DOWN,x,y,down);
        send(MotionEvent.ACTION_MOVE,x-delta*.25f,y,down+20);
        MotionEvent.PointerProperties[] props={new MotionEvent.PointerProperties(),new MotionEvent.PointerProperties()};
        props[0].id=0;props[1].id=1;props[0].toolType=props[1].toolType=MotionEvent.TOOL_TYPE_FINGER;
        MotionEvent.PointerCoords[] coords={new MotionEvent.PointerCoords(),new MotionEvent.PointerCoords()};
        coords[0].x=x-delta*.25f;coords[0].y=y;coords[1].x=coords[0].x;coords[1].y=y+dp(40);
        for(MotionEvent.PointerCoords c:coords){c.pressure=1;c.size=1;}
        multi(MotionEvent.ACTION_POINTER_DOWN|(1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),props,coords,down+40);
        coords[0].x=x-delta;coords[1].x=coords[0].x;
        multi(MotionEvent.ACTION_MOVE,props,coords,down+80);
        multi(MotionEvent.ACTION_POINTER_UP|(1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),props,coords,down+100);
        send(MotionEvent.ACTION_UP,coords[0].x,coords[0].y,down+120);
    }
    private void multi(int act,MotionEvent.PointerProperties[] props,MotionEvent.PointerCoords[] coords,long t) {
        MotionEvent e=MotionEvent.obtain(down,t,act,2,props,coords,0,0,1,1,0,0,android.view.InputDevice.SOURCE_TOUCHSCREEN,0);
        try{dispatchTouchEvent(e);}finally{e.recycle();}
    }
    private void check(String name,boolean condition) {
        if(!condition)throw new AssertionError(name+" cat="+category+" opens="+opens+" switches="+switches+" cancel="+avatarCancels+"/"+rowCancels+" scroll="+scroll.getScrollY());
        pass++;Log.i("Notice286","PASS "+name);
    }
    private void begin(){
        final float w=pager.getWidth(),y=py(row,.5f),sx=px(row,.85f),ax=px(avatar,.32f),dx=w*.52f;
        final float[] before={0};
        tests.add(()->gesture(sx,y,-dx,0,false,false));
        tests.add(()->{check("left over clickable row => next, no profile",category==1&&opens==0&&switches==1&&rowCancels>0);gesture(ax,y,dx,0,false,false);});
        tests.add(()->{check("right over nested avatar => previous, no profile",category==0&&opens==0&&switches==2&&avatarCancels>0);gesture(ax,y,dx,0,false,false);});
        tests.add(()->{check("first-category boundary does not click",category==0&&switches==2&&opens==0);gesture(sx,y,-dx,0,false,true);});
        tests.add(()->{check("gesture reverses to origin without a profile or tab change",category==0&&switches==2&&opens==0);gesture(sx,y,-dx,0,true,false);});
        tests.add(()->{check("ACTION_CANCEL keeps tab and suppresses click",category==0&&switches==2&&opens==0);twoFinger(sx,y,dx);});
        tests.add(()->{check("multi-touch suppresses navigation and click",category==0&&switches==2&&opens==0);gesture(ax,y,0,0,false,false);});
        tests.add(()->{check("true avatar tap opens exactly once",opens==1&&avatarOpens==1&&rowOpens==0);gesture(sx,y,0,0,false,false);});
        tests.add(()->{check("true row tap opens exactly once",opens==2&&avatarOpens==1&&rowOpens==1);gesture(px(blank,.85f),py(blank,.5f),-dx,0,false,false);});
        tests.add(()->{check("horizontal swipe on blank content switches even without child click target",category==1&&switches==3&&opens==2);gesture(sx,y,-dx,0,false,false);});
        tests.add(()->{check("second horizontal swipe reaches third category",category==2&&switches==4&&opens==2);gesture(sx,y,-dx,0,false,false);});
        tests.add(()->{check("last-category boundary does not click",category==2&&switches==4&&opens==2);before[0]=scroll.getScrollY();gesture(sx,py(pager,.75f),-dp(14),-dp(180),false,false);});
        tests.add(()->{check("vertical ScrollView drag remains scrolling, no click or category change",scroll.getScrollY()>before[0]&&scrollEvents>0&&category==2&&opens==2);});
        advance();
    }
    private void advance(){
        try {
            if(testIndex==tests.size()){Log.i("Notice286","RESULT PASS "+pass+" assertions");return;}
            tests.get(testIndex++).run();
            pager.postDelayed(this::advance,300);
        } catch(Throwable e) {Log.e("Notice286","RESULT FAIL step "+testIndex,e);}
    }
}
