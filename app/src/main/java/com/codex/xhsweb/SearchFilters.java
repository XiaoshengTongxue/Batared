package com.codex.xhsweb;

import android.app.Activity;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.Consumer;
import org.json.JSONObject;

/** Keep the three different 不限 controls scoped to their own group. */
final class SearchFilters {
    static final String[] GROUPS={"排序依据","笔记类型","发布时间","搜索范围"};
    static final String[][] OPTIONS={
        {"综合","最新","最多点赞","最多评论","最多收藏"},
        {"不限","视频","图文"},
        {"不限","一天内","一周内","半年内"},
        {"不限","已看过","未看过","已关注"}
    };
    static JSONObject values(int[] selection){
        JSONObject data=new JSONObject();
        try{
            for(int group=0;group<GROUPS.length;group++)
                data.put(GROUPS[group],OPTIONS[group][selection[group]]);
        }catch(org.json.JSONException e){throw new IllegalStateException(e);}
        return data;
    }
    static boolean active(int[] selection){
        for(int i:selection)if(i!=0)return true;
        return false;
    }
    static void show(Activity a,int[] original,Consumer<int[]> apply){
        ActionPanel p=new ActionPanel(a,"筛选笔记","");
        int[] chosen=original.clone();
        int columns=a.getResources().getConfiguration().screenWidthDp<352||
                a.getResources().getConfiguration().fontScale>1.15f?2:3;
        TextView[][] buttons=new TextView[GROUPS.length][];
        Runnable update=()->{
            for(int g=0;g<GROUPS.length;g++)for(int j=0;j<buttons[g].length;j++){
                TextView button=buttons[g][j];
                boolean on=j==chosen[g];
                button.setSelected(on);
                button.setTypeface(on?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
                button.setTextColor(on?p.accent:p.ink);
                button.setBackground(p.ripple(on?p.soft:p.fog,12));
            }
        };
        for(int group=0;group<GROUPS.length;group++){
            p.heading(GROUPS[group]);
            buttons[group]=new TextView[OPTIONS[group].length];
            LinearLayout row=null;
            for(int j=0;j<OPTIONS[group].length;j++){
                if(j%columns==0){
                    row=new LinearLayout(a);row.setBaselineAligned(false);
                    p.body.addView(row,-1,-2);
                }
                int g=group,i=j;
                TextView b=p.label(OPTIONS[group][j],14,p.ink,false);
                b.setGravity(Gravity.CENTER);b.setMinHeight(p.dp(42));
                b.setPadding(p.dp(3),p.dp(6),p.dp(3),p.dp(6));
                p.bind(b,()->{chosen[g]=i;update.run();});
                buttons[g][i]=b;
                LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(0,-2,1);
                cell.setMargins(p.dp(4),p.dp(4),p.dp(4),p.dp(4));
                row.addView(b,cell);
            }
            while(row.getChildCount()<columns){
                LinearLayout.LayoutParams gap=new LinearLayout.LayoutParams(0,1,1);
                gap.setMargins(p.dp(4),0,p.dp(4),0);row.addView(new android.view.View(a),gap);
            }
        }
        p.button("重置",false,()->{java.util.Arrays.fill(chosen,0);update.run();});
        p.button("确定",true,()->{p.dialog.dismiss();apply.accept(chosen);});
        update.run();p.show();
    }
}
