package com.codex.xhsweb;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

/** Search-only final row. It never covers the grid, and the ordinary feed's
 * original loading footer remains unchanged. */
final class SearchTail extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private final Context context;private final int color,accent;private final Runnable retry;
    private String wanted="",shown="";private boolean canRetry,shownRetry;private int revision;
    SearchTail(Context context,int color,int accent,Runnable retry){this.context=context;this.color=color;this.accent=accent;this.retry=retry;}
    void set(RecyclerView list,String label,boolean clickable){
        if(wanted.equals(label)&&canRetry==clickable)return;
        wanted=label;canRetry=clickable;int token=++revision;
        list.post(()->sync(list,token));
    }
    private void sync(RecyclerView list,int token){
        if(token!=revision)return;
        if(list.isComputingLayout()){list.postOnAnimation(()->sync(list,token));return;}
        boolean had=!shown.isEmpty();shown=wanted;shownRetry=canRetry;boolean has=!shown.isEmpty();
        if(had&&!has)notifyItemRemoved(0);else if(!had&&has)notifyItemInserted(0);else if(has)notifyItemChanged(0);
    }
    @Override public int getItemCount(){return shown.isEmpty()?0:1;}
    @Override public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent,int type){
        TextView t=new TextView(context);t.setGravity(Gravity.CENTER);t.setTextSize(13);t.setTypeface(Typeface.DEFAULT);
        t.setPadding(10,0,10,0);
        int h=Math.max(Math.round(context.getResources().getDisplayMetrics().density*48),Math.round(context.getResources().getDisplayMetrics().scaledDensity*30));
        StaggeredGridLayoutManager.LayoutParams lp=new StaggeredGridLayoutManager.LayoutParams(-1,h);
        lp.setFullSpan(true);t.setLayoutParams(lp);
        return new RecyclerView.ViewHolder(t){};
    }
    @Override public void onBindViewHolder(RecyclerView.ViewHolder holder,int p){
        TextView t=(TextView)holder.itemView;
        t.setText(shown);t.setTextColor(shownRetry?accent:color);
        t.setOnClickListener(shownRetry?v->retry.run():null);t.setClickable(shownRetry);t.setFocusable(shownRetry);
    }
}
