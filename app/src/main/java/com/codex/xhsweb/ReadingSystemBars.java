package com.codex.xhsweb;

import android.app.Dialog;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import java.lang.ref.WeakReference;
import java.util.WeakHashMap;

/** OS chrome only. Flags and cutout layout are scoped to each fullscreen Window, not the whole app. */
final class ReadingSystemBars {
    private ReadingSystemBars(){}
    private static final WeakHashMap<Window,State> active=new WeakHashMap<>();
    private static final int LEGACY=View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;

    private static final class State {
        final int priorCutout;
        WeakReference<View> imeTarget;
        int left,top,right,bottom;
        boolean edge,full;
        State(Window w){
            priorCutout=Build.VERSION.SDK_INT>=28?w.getAttributes().layoutInDisplayCutoutMode:0;
        }
        void fitKeyboard(Window w){
            if(Build.VERSION.SDK_INT<30)return;
            View host=w.findViewById(android.R.id.content);
            if(host==null || (imeTarget!=null && imeTarget.get()==host))return;
            // The content frame is ours. The app's reader, native controls and WebView remain children.
            // Once decor fitting is off, only the actual open IME should reduce their available area.
            imeTarget=new WeakReference<>(host);
            left=host.getPaddingLeft();top=host.getPaddingTop();right=host.getPaddingRight();bottom=host.getPaddingBottom();
            host.setOnApplyWindowInsetsListener((v,in)->{
                int k=in.getInsets(WindowInsets.Type.ime()).bottom;
                if(v.getPaddingBottom()!=bottom+k) v.setPadding(left,top,right,bottom+k);
                return in; // allow children to track original system/keyboard visibility
            });
            host.requestApplyInsets();
        }
        void restorePadding(){
            View host=imeTarget==null?null:imeTarget.get();
            if(host!=null){
                host.setOnApplyWindowInsetsListener(null);
                host.setPadding(left,top,right,bottom);
                host.requestApplyInsets();
            }
            imeTarget=null;
        }
    }

    private static void cutout(Window w,int mode){
        if(Build.VERSION.SDK_INT<28)return;
        WindowManager.LayoutParams p=w.getAttributes();
        if(p.layoutInDisplayCutoutMode!=mode){p.layoutInDisplayCutoutMode=mode;w.setAttributes(p);}
    }

    static void apply(Window w,boolean full,int ordinaryFlags){
        if(w==null)return;
        View decor=w.getDecorView();
        State prior=active.get(w);
        if(full){
            if(prior==null){prior=new State(w);active.put(w,prior);}
            // DEFAULT letterboxes the *entire app* beneath a camera notch when the status bar is hidden.
            if(Build.VERSION.SDK_INT>=30)cutout(w,WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS);
            else if(Build.VERSION.SDK_INT>=28)cutout(w,WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES);
        }else if(prior!=null){
            active.remove(w);
            cutout(w,prior.priorCutout);
            prior.restorePadding();
        }
        if(Build.VERSION.SDK_INT>=30){
            // Do not mix legacy LAYOUT_* flags with the modern decor/insets API.
            if(decor.getSystemUiVisibility()!=ordinaryFlags)decor.setSystemUiVisibility(ordinaryFlags);
            if(full || prior!=null)w.setDecorFitsSystemWindows(!full);
            WindowInsetsController ctl=w.getInsetsController();
            if(ctl!=null){
                int bars=WindowInsets.Type.statusBars()|WindowInsets.Type.navigationBars();
                if(full){
                    ctl.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    ctl.hide(bars);
                }else if(prior!=null){
                    ctl.show(bars);
                    ctl.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_DEFAULT);
                }
            }
            if(full)prior.fitKeyboard(w);
        }else{
            int flags=full?(ordinaryFlags|LEGACY):ordinaryFlags;
            if(decor.getSystemUiVisibility()!=flags)decor.setSystemUiVisibility(flags);
        }
        if((full || prior!=null) && decor.isAttachedToWindow())decor.requestApplyInsets();
    }
    /**
     * MainActivity: the window always draws edge-to-edge behind the status bar and the
     * gesture bar (transparent system bars), and the app lays its own chrome out around
     * the reported insets. [full] additionally hides both system bars for reading.
     */
    static void edge(Window w,boolean full,int ordinaryFlags){
        if(w==null)return;
        View decor=w.getDecorView();
        State st=active.get(w);
        if(st==null){st=new State(w);active.put(w,st);}
        if(Build.VERSION.SDK_INT>=30)cutout(w,WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS);
        else if(Build.VERSION.SDK_INT>=28)cutout(w,WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES);
        if(Build.VERSION.SDK_INT>=30){
            if(decor.getSystemUiVisibility()!=ordinaryFlags)decor.setSystemUiVisibility(ordinaryFlags);
            if(!st.edge)w.setDecorFitsSystemWindows(false);
            st.edge=true;st.full=full;
            WindowInsetsController ctl=w.getInsetsController();
            if(ctl!=null){
                int light=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                int want=(ordinaryFlags&(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR))!=0?light:0;
                ctl.setSystemBarsAppearance(want,light);
                ctl.setSystemBarsBehavior(full?WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE:WindowInsetsController.BEHAVIOR_DEFAULT);
                int bars=WindowInsets.Type.systemBars();
                if(full)ctl.hide(bars);else ctl.show(bars);
            }
            st.fitKeyboard(w);
        }else{
            int flags=ordinaryFlags|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
            if(Build.VERSION.SDK_INT>=29)flags|=View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if(full)flags|=LEGACY;
            if(decor.getSystemUiVisibility()!=flags)decor.setSystemUiVisibility(flags);
            st.edge=true;st.full=full;
        }
        if(decor.isAttachedToWindow())decor.requestApplyInsets();
    }
    static void dialog(Dialog dialog){
        if(dialog==null||dialog.getWindow()==null||!AppSettings.fullscreenReading(dialog.getContext()))return;
        Window w=dialog.getWindow();apply(w,true,w.getDecorView().getSystemUiVisibility()&~LEGACY);
    }
}
