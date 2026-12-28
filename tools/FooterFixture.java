package com.codex.xhsweb;

import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
import android.view.*;
import android.util.Log;
import androidx.recyclerview.widget.*;
import android.graphics.*;
import java.util.*;
import android.os.Build;

/** Offline, isolated emulator test for the actual release footer and brand view. No accounts or network permission. */
public final class FooterFixture extends Activity {
    int rows=32;boolean busy,completed,saw;
    RecyclerView list;TextView nav;PagingFooter footer;
    final FooterFixture a=this,current=this;
    final android.view.animation.Interpolator EASE=new android.view.animation.LinearInterpolator();
    final ArrayList<Integer> items=new ArrayList<>();
    boolean grid=true,closed,background,official,reflow;int columnVersion,desired=2;View hint;
    int spans(){return desired;}void skeleton(){}
    static class Item{final int pos;Item(int k){pos=k;}String optString(String k){return "card"+pos;}}
    static class Row extends RecyclerView.ViewHolder{Item item;Row(View v){super(v);}}
    // INSERT_GRID_METHODS
    class Cards extends RecyclerView.Adapter<RecyclerView.ViewHolder>{
        public int getItemCount(){return rows;}
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup p,int t){
            TextView v=new TextView(FooterFixture.this);v.setGravity(17);v.setLayoutParams(new RecyclerView.LayoutParams(-1,dp(85)));
            return new Row(v);
        }
        public void onBindViewHolder(RecyclerView.ViewHolder h,int pos){((Row)h).item=new Item(pos);((TextView)h.itemView).setText("测试卡片 "+(pos+1));}
    }
    int dp(int i){return Math.round(getResources().getDisplayMetrics().density*i);}
    final Cards cards=new Cards(),adapter=cards;
    @Override public void onCreate(Bundle b){super.onCreate(b);
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);setContentView(body);
        body.setBackgroundColor(0xfffafafa);
        list=new RecyclerView(this);list.setItemAnimator(null);
        boolean linear=getIntent().getBooleanExtra("linear",false);grid=!linear;for(int i=0;i<rows;i++)items.add(i);
        list.setLayoutManager(linear?new LinearLayoutManager(this):new StaggeredGridLayoutManager(2,RecyclerView.VERTICAL));
        footer=new PagingFooter(this,0xfffafafa,0xffcc2451,0xff555555);
        list.setAdapter(new ConcatAdapter(cards,footer));body.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        nav=new TextView(this);nav.setText("底部导航（仅测试）");nav.setGravity(17);body.addView(nav,-1,dp(52));
        list.addOnScrollListener(new RecyclerView.OnScrollListener(){public void onScrolled(RecyclerView r,int dx,int dy){
            if(dy>0&&!busy&&!completed&&!list.canScrollVertically(1)){
                busy=true;footer.setPending(list,true);list.postDelayed(()->{
                    rows+=4;cards.notifyItemRangeInserted(rows-4,4);footer.setPending(list,false);completed=true;busy=false;
                    list.postDelayed(()->Log.i("Footer281","finished removed="+(footer.getItemCount()==0)+" previousRowsIntact="+(cards.getItemCount()==36)+" visibleWasChecked="+saw+" reflow="+reflow),350);
                },4800);
            }
        }});
        list.getViewTreeObserver().addOnPreDrawListener(()->{
            if(saw||!busy)return true;
            for(int i=0;i<list.getChildCount();i++){View v=list.getChildAt(i);if(!(v instanceof BrandLoading))continue;
                int[] xy=new int[2],bar=new int[2];v.getLocationOnScreen(xy);nav.getLocationOnScreen(bar);
                if(v.getWidth()==list.getWidth()&&xy[1]+v.getHeight()<=bar[1]){
                    saw=true;Log.i("Footer281","painted fullWidth=true aboveNav=true linear="+linear);
                    if(!linear)list.post(()->{desired=3;applyColumns();list.postDelayed(()->{desired=2;applyColumns();reflow=true;},300);});
                    break;
                }
            }
            return true;
        });
    }
}
