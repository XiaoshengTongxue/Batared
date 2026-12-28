package com.codex.xhsweb;

import android.content.Context;
import android.view.ViewGroup;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

/** A genuine optional last row; never overlays the card or the app's navigation. */
final class PagingFooter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private final Context context;
    private final int paper,accent,muted,height;
    private boolean wanted,shown;
    private int revision;
    private RecyclerView.OnScrollListener reveal;
    PagingFooter(Context c,int paper,int accent,int muted){
        this.context=c;this.paper=paper;this.accent=accent;this.muted=muted;
        height=Math.max(Math.round(48*c.getResources().getDisplayMetrics().density),
                Math.round(26*c.getResources().getDisplayMetrics().scaledDensity));
    }
    boolean requested(){return wanted||shown;}
    void setPending(RecyclerView list,boolean on){
        if(wanted==on)return;
        wanted=on;int token=++revision;cancelReveal(list);
        // More can be dispatched during RecyclerView.onScrolled. Publish outside layout;
        // coalesce fast responses and let rows that complete in one frame skip the spinner.
        list.post(()->sync(list,token));
    }
    private void sync(RecyclerView list,int token){
        if(token!=revision||shown==wanted)return;
        if(list.isComputingLayout()){list.postOnAnimation(()->sync(list,token));return;}
        boolean atEnd=onEnd(list);
        shown=wanted;
        if(shown){
            notifyItemInserted(0);
            // If already stopped at the boundary, expose the new row rather than requiring
            // an extra swipe. Never snap readers who are still scrolling toward it or away.
            if(atEnd){
                reveal=new RecyclerView.OnScrollListener(){
                    @Override public void onScrolled(RecyclerView rv,int dx,int dy){if(dy<0)cancelReveal(rv);}
                    @Override public void onScrollStateChanged(RecyclerView rv,int state){
                        if(state==RecyclerView.SCROLL_STATE_IDLE)rv.postOnAnimation(()->revealAtRest(rv,token));
                    }
                };
                list.addOnScrollListener(reveal);list.postOnAnimation(()->revealAtRest(list,token));
            }
        }else notifyItemRemoved(0);
    }
    private void cancelReveal(RecyclerView list){
        if(reveal!=null){list.removeOnScrollListener(reveal);reveal=null;}
    }
    private void revealAtRest(RecyclerView list,int token){
        if(reveal==null||token!=revision||!shown||!list.isShown()||list.getScrollState()!=RecyclerView.SCROLL_STATE_IDLE)return;
        cancelReveal(list);list.smoothScrollBy(0,height);
    }
    private boolean onEnd(RecyclerView list){return list.getChildCount()>0&&!list.canScrollVertically(1);}
    @Override public int getItemCount(){return shown?1:0;}
    @Override public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup group,int type){
        BrandLoading brand=new BrandLoading(context,paper,accent,muted,"正在加载更多",true);
        RecyclerView.LayoutParams lp;
        if(((RecyclerView)group).getLayoutManager() instanceof StaggeredGridLayoutManager){
            StaggeredGridLayoutManager.LayoutParams full=new StaggeredGridLayoutManager.LayoutParams(-1,height);
            full.setFullSpan(true);lp=full;
        }else lp=new RecyclerView.LayoutParams(-1,height);
        brand.setLayoutParams(lp);return new RecyclerView.ViewHolder(brand){};
    }
    @Override public void onBindViewHolder(RecyclerView.ViewHolder holder,int position){}
}
