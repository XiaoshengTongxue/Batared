package com.codex.xhsweb;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** UI-thread-only launch coordinator. Never pops over consent, another activity or a reader dialog. */
final class StartupSheets {
    private StartupSheets(){}
    private static final AnnouncementQueue notices=new AnnouncementQueue();
    private static int generation;
    private static UpdateConfig nextUpdate;
    private static boolean visible;
    static int begin(){generation++;nextUpdate=null;visible=false;notices.reset();return generation;}
    static int generation(){return generation;}
    static void offer(int gen,CommunityInfo info,UpdateConfig update){
        if(gen!=generation)return;
        if(info!=null)notices.offer(info.announcement);
        nextUpdate=update;drain(MainActivity.peek());
    }
    static void metadataOnly(int gen,CommunityInfo info){
        if(gen!=generation||info==null)return; notices.offer(info.announcement);drain(MainActivity.peek());
    }
    static void drain(MainActivity a){
        if(visible||a==null||!a.canShowStartupSheet())return;
        int gen=generation;
        // Focus launch stays local and quiet. A release explicitly flagged as mandatory is the only update exception.
        if(AppSettings.focusMode(a)){
            notices.take();
            if(nextUpdate==null||!nextUpdate.isMustUpdate(a.getCurrentVersionName())){nextUpdate=null;return;}
        }
        if(nextUpdate!=null){
            UpdateConfig cfg=nextUpdate;nextUpdate=null;visible=true;
            UpdatePrompt.show(a,a.getCurrentVersionName(),cfg,null,()->finished(gen));return;
        }
        String text=notices.take();if(text.isEmpty())return;
        visible=true;showNotice(a,text,()->finished(gen));
    }
    static void activityGone(){visible=false;}
    private static void finished(int gen){if(gen!=generation)return;visible=false;
        MainActivity a=MainActivity.peek();if(a!=null&&!a.isDestroyed())a.getWindow().getDecorView().post(()->drain(MainActivity.peek()));}

    static void showNotice(MainActivity a,String notice,Runnable dismissed){
        ActionPanel p=new ActionPanel(a,"应用公告",null);
        LinearLayout heading=new LinearLayout(a);heading.setOrientation(LinearLayout.VERTICAL);
        TextView eyebrow=p.label("BATARED   /   消息板",11,p.accent,true);
        eyebrow.setLetterSpacing(.10f);heading.addView(eyebrow);
        TextView title=p.label("应用公告",23,p.ink,true);title.setPadding(0,p.dp(4),0,0);
        androidx.core.view.ViewCompat.setAccessibilityHeading(title,true);heading.addView(title);
        p.frame.removeViewAt(0);p.frame.addView(heading,0,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout sheet=new LinearLayout(a);sheet.setOrientation(LinearLayout.HORIZONTAL);
        sheet.setBackground(p.round(p.fog,14));sheet.setPadding(p.dp(12),p.dp(14),p.dp(14),p.dp(14));
        View rail=new View(a);rail.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        rail.setBackground(p.round(p.accent,2));sheet.addView(rail,new LinearLayout.LayoutParams(p.dp(3),p.dp(23)));
        TextView body=p.label(notice,15,p.ink,false);body.setGravity(Gravity.START);
        body.setTextIsSelectable(true);body.setLineSpacing(p.dp(4),1f);body.setPadding(p.dp(11),0,0,0);
        sheet.addView(body,new LinearLayout.LayoutParams(0,-2,1));p.body.addView(sheet,-1,-2);
        p.button("知道了",true,p.dialog::dismiss);p.dialog.setCancelable(true);
        p.dialog.setOnDismissListener(d->dismissed.run());p.show();
    }
}
