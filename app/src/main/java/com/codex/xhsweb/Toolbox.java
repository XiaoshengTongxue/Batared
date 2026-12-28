package com.codex.xhsweb;

import android.app.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Indexes in each catalogue are permanent. New entries are appended by default. */
final class Toolbox {
    private final Activity host;
    private final String key;
    private final String[] names;
    private final ArrayList<Integer> order=new ArrayList<>();
    private final Set<Integer> hidden=new HashSet<>();
    private ActionPanel panel;

    private final int[] defaults;
    private final Set<Integer> normallyHidden = new HashSet<>();
    Toolbox(Activity activity,String key,String[] names){
        this(activity,key,names,null,new int[0]);
    }
    Toolbox(Activity activity,String key,String[] names,int[] preferred,int[] disabled){
        defaults=preferred==null?new int[names.length]:preferred.clone();
        if(preferred==null)for(int i=0;i<names.length;i++)defaults[i]=i;
        for(int id:disabled)normallyHidden.add(id);
        host=activity;this.key=key;this.names=names;
        String stored=AppSettings.tools(host,key);
        boolean retired=false;
        for(String token:stored.split(",")){
            try{
                boolean off=token.startsWith("-");
                int id=Integer.parseInt(off?token.substring(1):token);
                if(id<0||id>=names.length||order.contains(id))continue;
                if(names[id]==null){retired=true;continue;}
                order.add(id);if(off)hidden.add(id);
            }catch(NumberFormatException ignored){}
        }
        // v284 omitted the dedicated mode (15). Put it next to the existing theme
        // without reordering the user's shortcuts. Respect an existing hidden -15.
        if("home".equals(key)&&order.contains(14)&&!order.contains(15)){
            order.add(order.indexOf(14)+1,15);retired=true;
        }
        for(int id:defaults)if(!order.contains(id)){
            order.add(id);if(normallyHidden.contains(id))hidden.add(id);
        }
        if("note".equals(key) && !stored.isEmpty() && !AppSettings.notePhotoOrderMigrated(host)){
            // Insert only the current-photo action before the existing album action.
            // Other custom positions and hidden flags survive the upgrade.
            NoteToolOrder.migrate(order);
            saveOrder();
            AppSettings.markNotePhotoOrderMigrated(host);
        } else if(retired)saveOrder();
        if("note".equals(key) && stored.isEmpty())AppSettings.markNotePhotoOrderMigrated(host);
    }
    private void saveOrder(){
        StringBuilder value=new StringBuilder();
        for(int id:order){
            if(value.length()>0)value.append(',');
            if(hidden.contains(id))value.append('-');
            value.append(id);
        }
        AppSettings.tools(host,key,value.toString());
    }
    List<Integer> visible(){
        ArrayList<Integer> result=new ArrayList<>(order);result.removeAll(hidden);return result;
    }
    private void render(){
        LinearLayout rows=panel.body;rows.removeAllViews();
        for(int id:order){
            LinearLayout line=new LinearLayout(host);line.setGravity(Gravity.CENTER_VERTICAL);
            boolean visible=!hidden.contains(id);
            LinearLayout toggle=new LinearLayout(host);toggle.setGravity(Gravity.CENTER_VERTICAL);
            toggle.setPadding(panel.dp(8),0,0,0);toggle.setMinimumHeight(panel.dp(52));toggle.setBackground(panel.ripple(0,12));
            ActionPanel.Mark mark=new ActionPanel.Mark(host,panel.accent,panel.muted,visible);
            toggle.addView(mark,panel.dp(24),panel.dp(24));
            TextView label=panel.label(names[id],15,visible?panel.ink:panel.muted,false);
            label.setPadding(panel.dp(9),panel.dp(6),0,panel.dp(6));
            toggle.addView(label,new LinearLayout.LayoutParams(0,-2,1));
            toggle.setSelected(visible);toggle.setContentDescription(names[id]+(visible?"，已显示":"，已隐藏"));
            panel.bind(toggle,()->{
                boolean enabled=hidden.remove(id);
                if(!enabled)hidden.add(id);
                mark.setSelected(enabled);mark.invalidate();toggle.setSelected(enabled);
                label.setTextColor(enabled?panel.ink:panel.muted);
                toggle.setContentDescription(names[id]+(enabled?"，已显示":"，已隐藏"));
            });
            line.addView(toggle,new LinearLayout.LayoutParams(0,-2,1));
            for(int delta:new int[]{-1,1}){
                ImageView arrow=panel.icon(R.drawable.ic_chevron_right,panel.muted,12);
                arrow.setRotation(delta*90f);arrow.setBackground(panel.ripple(panel.fog,14));
                arrow.setContentDescription((delta<0?"上移":"下移")+names[id]);
                int index=order.indexOf(id),to=index+delta;
                if(to>=0&&to<order.size())panel.bind(arrow,()->{
                    Collections.swap(order,index,to);render();
                    rows.post(()->{
                        View target=rows.getChildAt(to);
                        if(target!=null)target.requestRectangleOnScreen(new android.graphics.Rect(0,0,target.getWidth(),target.getHeight()),false);
                    });
                });
                else {arrow.setEnabled(false);arrow.setAlpha(.32f);}
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(panel.dp(42),panel.dp(42));lp.leftMargin=panel.dp(5);
                line.addView(arrow,lp);
            }
            rows.addView(line,-1,-2);
        }
    }
    void edit(Runnable reopen){
        panel=new ActionPanel(host,"自定义"+(key.equals("home")?"工具箱":"笔记工具"),"勾选要显示的工具，用右侧箭头调整顺序");
        render();
        Dialog dialog=panel.dialog;
        dialog.setOnDismissListener(d->{if(!host.isFinishing()&&!host.isDestroyed())reopen.run();});
        panel.button("恢复默认",false,()->{hidden.clear();hidden.addAll(normallyHidden);order.clear();for(int id:defaults)order.add(id);render();panel.scroll.scrollTo(0,0);});
        panel.cancel();
        panel.button("保存",true,()->{
            if(visible().isEmpty()){Toast.makeText(host,"请至少保留一个工具",Toast.LENGTH_SHORT).show();return;}
            saveOrder();dialog.dismiss();
        });
        panel.show();
    }
}
