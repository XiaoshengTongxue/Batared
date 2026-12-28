package com.codex.xhsweb;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.SystemClock;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.*;
import android.widget.*;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.LinearLayoutManager;
import org.json.*;
import java.util.*;
import static android.view.Gravity.*;
import static com.codex.xhsweb.OfficialSource.trusted;

/** Native relationship sheet. The already-open official profile supplies only visible rows. */
final class NativeRelations extends NativeUi {
    final NativeApp app;
    final NativeApp.Page owner;
    final OfficialSource source;
    final Dialog dialog;
    final LinearLayout content,tabBar;
    final RecyclerView scroll;
    final LinearLayoutManager lm;
    final ArrayList<JSONObject> filtered=new ArrayList<>();
    final HashMap<String,Integer> positions=new HashMap<>();
    final HashMap<String,Long> stableIds=new HashMap<>();
    long nextId=0;
    String activeFilter="";
    final Runnable applySearch=()->render(false);
    final RelationAdapter adapter=new RelationAdapter();
    final EditText search;
    final TextView summary,more;
    final BrandLoading moreBrand;
    final LinkedHashMap<String,JSONObject> records=new LinkedHashMap<>();
    String choice,relationPath;
    int ticket;
    boolean loaded,opening,closed,morePending,end;
    int expected=-1,moreToken,emptyAttempts,lastPage=-1;
    boolean buffered;
    String targetProfile="";
    long requestAt;
    private static NativeRelations active;
    private boolean openingRow;
    /** Closes the visible sheet without letting its dismiss handler touch a page that is no longer current. */
    static void dismissActive(){
        NativeRelations sheet=active;active=null;
        if(sheet==null)return;
        try{sheet.dialog.dismiss();}catch(Throwable ignored){}
    }
    private void openRelation(String key){
        if(openingRow||closed||!valid()){log("row-ignored opening="+openingRow+" closed="+closed+" valid="+valid());return;}
        openingRow=true;
        log("row-open key="+key);
        source.tapRelation(key,ok->{
            openingRow=false;
            log("row-result ok="+ok+" valid="+valid()+" closed="+closed);
            if(!valid())return;
            // On success the official row handler navigates to that profile;
            // NativeApp pushes the author page and dismisses this sheet.
            if(!ok)a.showToast("暂时无法打开这位用户的主页，请重试");
        });
    }
    String logTab(){return choice.equals("关注")?"following":"followers";}
    void log(String event){AppLog.i("Relations",event+" tab="+logTab());}
    NativeRelations(NativeApp app,NativeApp.Page owner,String name){
        super(app.a,app.dark,app.accent);this.app=app;this.owner=owner;source=app.source;choice=name;
        relationPath=Uri.parse(owner.url).getPath();
        dialog=new Dialog(a);dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        content=box(true);content.setBackgroundColor(paper);
        LinearLayout header=box(false);pad(header,4,0,14,0);
        header.addView(button(R.drawable.ic_back,"返回个人主页",dialog::dismiss),dp(48),dp(52));
        header.addView(line("关注与粉丝",20,ink,true),lp(0,dp(54),1));
        TextView finish=line("完成",15,accent,true);finish.setGravity(CENTER);click(finish,dialog::dismiss);header.addView(finish,dp(50),dp(48));content.addView(header,MATCH,WRAP);
        tabBar=box(false);pad(tabBar,16,3,16,6);content.addView(tabBar,MATCH,dp(52));
        LinearLayout searchBar=box(false);pad(searchBar,12,0,12,0);searchBar.setBackground(round(fog,15));
        searchBar.addView(icon(R.drawable.shell_search,muted,0),dp(20),dp(20));
        search=new EditText(a);search.setTextSize(14);search.setTextColor(ink);search.setHintTextColor(muted);search.setSingleLine(true);search.setBackground(null);search.setHint("搜索已加载的人");pad(search,9,0,0,0);searchBar.addView(search,lp(0,dp(44),1));
        LinearLayout.LayoutParams sp=lp(MATCH,dp(44),0);sp.setMargins(dp(16),dp(5),dp(16),dp(5));content.addView(searchBar,sp);
        summary=text("正在加载…",12,muted,false);pad(summary,18,8,18,8);content.addView(summary,MATCH,WRAP);
        scroll=new RecyclerView(a);lm=new LinearLayoutManager(a);scroll.setLayoutManager(lm);adapter.setHasStableIds(true);scroll.setAdapter(adapter);scroll.setHasFixedSize(true);scroll.setItemAnimator(null);scroll.setVerticalScrollBarEnabled(false);content.addView(scroll,lp(MATCH,0,1));
        more=line("加载更多",14,accent,true);more.setGravity(CENTER);click(more,this::next);more.setVisibility(View.GONE);content.addView(more,MATCH,dp(52));
        moreBrand=new BrandLoading(a,paper,accent,muted,"正在加载更多",true);moreBrand.setVisibility(View.GONE);content.addView(moreBrand,MATCH,dp(52));
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){search.removeCallbacks(applySearch);search.postDelayed(applySearch,130);}public void afterTextChanged(Editable e){}});
        scroll.addOnScrollListener(new RecyclerView.OnScrollListener(){@Override public void onScrolled(RecyclerView rv,int dx,int dy){if(dy>0&&nearEnd())scroll.post(()->{if(valid()&&nearEnd())next();});}});
        dialog.setContentView(content);dialog.setOnDismissListener(d->close());updateTabs();
    }
    boolean valid(){return !closed&&!app.closed&&app.current==owner&&app.source==source&&!app.official;}
    void show(){
        active=this;dialog.show();Window w=dialog.getWindow();
        if(w!=null){w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.setLayout(MATCH,MATCH);w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);w.setStatusBarColor(paper);w.setNavigationBarColor(paper);if(!dark)w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);}
        ReadingSystemBars.dialog(dialog);
        open();
    }
    void updateTabs(){
        tabBar.removeAllViews();
        for(String name:new String[]{"关注","粉丝"}){
            LinearLayout cell=box(true);cell.setGravity(CENTER);boolean active=name.equals(choice);
            TextView label=line(name,17,active?accent:muted,active);label.setGravity(CENTER);cell.addView(label,MATCH,dp(35));
            View mark=new View(a);mark.setBackground(round(active?accent:Color.TRANSPARENT,2));cell.addView(mark,dp(24),dp(3));cell.setSelected(active);click(cell,()->switchTab(name));tabBar.addView(cell,lp(0,MATCH,1));
        }
    }
    void open(){
        if(opening||!valid())return;opening=true;int t=++ticket;requestAt=SystemClock.elapsedRealtime();log("first-page request");summary.setText("正在加载"+choice+"…");
        JSONObject arg=new JSONObject();try{arg.put("path",relationPath);arg.put("name",choice);}catch(JSONException e){opening=false;return;}
        source.action("relation",arg.toString(),ok->{
            if(!valid()||t!=ticket)return;opening=false;log("open result="+ok+" elapsedMs="+(SystemClock.elapsedRealtime()-requestAt));
            if(!ok){summary.setText("官方入口暂未响应，点击重试");click(summary,this::open);return;}
            source.bind("relations",this::receive);deadline(t);
        });
    }
    void deadline(int t){
        summary.postDelayed(()->{if(valid()&&ticket==t&&!loaded){log("first-page timeout elapsedMs="+(SystemClock.elapsedRealtime()-requestAt));summary.setText("暂未读取到"+choice+"列表，点击重试");click(summary,()->{source.refresh();deadline(t);summary.setText("正在重新读取…");});}},6500);
    }
    void switchTab(String name){
        if(name.equals(choice)||opening||!valid())return;opening=true;
        source.action("relationTab",name,ok->{
            if(!valid())return;opening=false;
            if(!ok){summary.setText("暂未找到该栏目，请重试");return;}
            choice=name;requestAt=SystemClock.elapsedRealtime();log("tab switched");loaded=false;clearRows();morePending=false;end=false;emptyAttempts=0;expected=-1;lastPage=-1;moreToken++;
            search.setText("");activeFilter="";updateTabs();updateFooter();
            summary.setText("正在加载"+choice+"…");scroll.scrollToPosition(0);deadline(++ticket);source.refresh();
        });
    }
    void clearRows(){
        int n=filtered.size();records.clear();filtered.clear();positions.clear();stableIds.clear();nextId=0;
        if(n>0)adapter.notifyItemRangeRemoved(0,n);
    }
    boolean sameRow(JSONObject a,JSONObject b){
        for(String k:new String[]{"name","avatar","info","status","url"})if(!a.optString(k).equals(b.optString(k)))return false;
        return true;
    }
    boolean matches(JSONObject item,String filter){
        return filter.isEmpty()||(item.optString("name")+" "+item.optString("info")).toLowerCase(Locale.ROOT).contains(filter);
    }
    void receive(JSONObject data){
        if(!valid()||data==null)return;
        // RecyclerView cannot receive adapter notifications from layout callbacks.
        if(scroll.isComputingLayout()){int t=ticket;scroll.post(()->{if(valid()&&t==ticket)receive(data);});return;}
        if(data.optBoolean("blocked")||data.optBoolean("verify")){
            log("blocked="+data.optBoolean("blocked")+" verify="+data.optBoolean("verify"));loaded=false;morePending=false;moreToken++;clearRows();updateFooter();
            summary.setText("官方要求登录或验证，返回主页后完成验证");return;
        }
        if(data.optBoolean("adapterError")){moreToken++;morePending=false;updateFooter();log("adapter-error");summary.setText("暂未读取列表，点击重试");click(summary,source::refresh);return;}
        if(!data.optString("relation").equals(choice)||data.optBoolean("pending"))return;
        int seq=data.optInt("seq",-1);if(seq>=0&&seq<=lastPage)return;if(seq>=0)lastPage=seq;
        JSONArray arr=data.optJSONArray("rows");String empty=data.optString("empty");
        if(arr==null)return;
        int countBefore=records.size(),start=filtered.size();
        boolean rebuild=false;
        for(int i=0;i<arr.length();i++){
            JSONObject row=arr.optJSONObject(i);if(row==null||row.optString("key").isEmpty())continue;
            String key=row.optString("key");
            JSONObject old=records.get(key);
            if(old!=null&&sameRow(old,row))continue;
            records.put(key,row);
            if(old==null){
                stableIds.put(key,++nextId);
                if(matches(row,activeFilter)){positions.put(key,filtered.size());filtered.add(row);}
            }else{
                Integer position=positions.get(key);
                if((position!=null)!=matches(row,activeFilter)){rebuild=true;continue;}
                if(position!=null){filtered.set(position,row);adapter.notifyItemChanged(position);}
            }
        }
        if(filtered.size()>start)adapter.notifyItemRangeInserted(start,filtered.size()-start);
        if(rebuild)render(true);
        if(arr.length()==0&&records.isEmpty()&&empty.isEmpty()&&!data.optBoolean("end"))return;
        buffered=data.optBoolean("buffered");end=data.optBoolean("end");loaded=true;
        boolean newRows=records.size()>countBefore;
        log("batch seq="+seq+" count="+arr.length()+" added="+(records.size()-countBefore)+" total="+records.size()+" elapsedMs="+(SystemClock.elapsedRealtime()-requestAt)+" buffered="+buffered+" end="+end+" retry="+data.optBoolean("retry"));
        if(newRows||end){morePending=false;emptyAttempts=0;moreToken++;}
        else if(data.optBoolean("retry")&&morePending){
            morePending=false;moreToken++;emptyAttempts++;
            if(emptyAttempts<3&&activeFilter.isEmpty())scroll.postDelayed(()->{if(valid()&&nearEnd())next();},240);
        }
        if(records.isEmpty()&&!empty.isEmpty()){summary.setText(empty);morePending=false;moreToken++;updateFooter();}
        else {
            refreshSummary();updateFooter();
            // Don't fetch the entire list just because the first adapter layout
            // hasn't completed. Fetch only when the viewport is genuinely near end.
            if(newRows&&!end&&activeFilter.isEmpty())scroll.post(()->{if(valid()&&nearEnd())next();});
        }
    }
    boolean nearEnd(){
        int last=lm.findLastVisibleItemPosition();
        return last>=0&&(last>=filtered.size()-7||!scroll.canScrollVertically(1));
    }
    void refreshSummary(){
        String label=activeFilter.isEmpty()?"已加载 "+records.size()+" 人":"匹配 "+filtered.size()+" 人 · 仅搜索已加载列表";
        if(!label.contentEquals(summary.getText()))summary.setText(label);
    }
    void updateFooter(){
        boolean busy=loaded&&!closed&&!records.isEmpty()&&morePending&&!end;
        moreBrand.setVisibility(busy?View.VISIBLE:View.GONE);
        if(!loaded||closed||records.isEmpty()||busy){more.setVisibility(View.GONE);return;}
        more.setVisibility(View.VISIBLE);more.setEnabled(!end);
        String label=end?"已加载全部 "+records.size()+" 人":morePending?"正在加载…":emptyAttempts>=3?"继续尝试加载":"加载更多";
        if(!label.contentEquals(more.getText()))more.setText(label);
        more.setTextColor(end?muted:accent);
    }
    void render(boolean preserve){
        if(!valid())return;
        if(scroll.isComputingLayout()){scroll.post(()->render(preserve));return;}
        String filter=search.getText().toString().trim().toLowerCase(Locale.ROOT);
        if(filter.equals(activeFilter)&&!preserve)return;
        activeFilter=filter;
        int anchor=preserve?lm.findFirstVisibleItemPosition():0;
        View first=lm.findViewByPosition(anchor);int offset=first!=null?first.getTop():0;
        filtered.clear();positions.clear();
        for(JSONObject item:records.values()){
            if(matches(item,filter)){positions.put(item.optString("key"),filtered.size());filtered.add(item);}
        }
        adapter.notifyDataSetChanged(); // Only explicit search or membership change.
        if(!filtered.isEmpty())lm.scrollToPositionWithOffset(Math.max(0,Math.min(anchor,filtered.size()-1)),preserve?offset:0);
        refreshSummary();updateFooter();
    }
    final class RelationHolder extends RecyclerView.ViewHolder{
        final ImageView avatar;
        final TextView name,desc,state;
        final LinearLayout row;
        RelationHolder(LinearLayout row){
            super(row);this.row=row;pad(row,18,10,18,10);
            avatar=photo(24);row.addView(avatar,dp(46),dp(46));
            LinearLayout labels=box(true);pad(labels,12,0,8,0);
            name=line("",16,ink,true);labels.addView(name,MATCH,WRAP);
            desc=text("",12,muted,false);desc.setMaxLines(2);pad(desc,0,5,0,0);labels.addView(desc,MATCH,WRAP);
            row.addView(labels,lp(0,WRAP,1));
            state=line("",12,muted,false);pad(state,9,6,9,6);state.setGravity(CENTER);
            android.graphics.drawable.GradientDrawable bg=round(paper,16);bg.setStroke(dp(1),hair);state.setBackground(bg);row.addView(state,WRAP,WRAP);
        }
        void bind(JSONObject item){
            app.images.load(avatar,item.optString("avatar"),100,false,false,null);name.setText(item.optString("name"));
            desc.setText(item.optString("info"));desc.setVisibility(desc.length()==0?View.GONE:View.VISIBLE);
            state.setText(item.optString("status"));state.setVisibility(state.length()==0?View.GONE:View.VISIBLE);
            String url=item.optString("url");row.setOnClickListener(null);row.setClickable(false);
            if(trusted(url)&&Uri.parse(url).getPath().matches("/user/profile/[^/]+/?"))click(row,()->{targetProfile=url;dialog.dismiss();});
            else{
                // Newer sheets render plain rows without a profile anchor; let the official
                // avatar handler navigate and report the resulting profile through the source.
                final String key=item.optString("key");
                if(!key.isEmpty())click(row,()->openRelation(key));
            }
        }
    }
    final class RelationAdapter extends RecyclerView.Adapter<RelationHolder>{
        @Override public int getItemCount(){return filtered.size();}
        @Override public long getItemId(int position){Long id=stableIds.get(filtered.get(position).optString("key"));return id==null?RecyclerView.NO_ID:id;}
        @Override public void onViewRecycled(RelationHolder holder){app.images.clear(holder.avatar);super.onViewRecycled(holder);}
        @Override public RelationHolder onCreateViewHolder(ViewGroup parent,int type){
            LinearLayout row=box(false);row.setGravity(CENTER_VERTICAL);
            row.setLayoutParams(new RecyclerView.LayoutParams(MATCH,WRAP));return new RelationHolder(row);
        }
        @Override public void onBindViewHolder(RelationHolder h,int position){h.bind(filtered.get(position));}
    }
    void next(){
        if(!valid()||!loaded||morePending||records.isEmpty()||end)return;
        morePending=true;requestAt=SystemClock.elapsedRealtime();log("more-request loaded="+records.size()+" retries="+emptyAttempts);updateFooter();int token=++moreToken;
        source.action("relationMore",choice,ok->{if(!valid()||token!=moreToken)return;if(!ok){log("more-unavailable elapsedMs="+(SystemClock.elapsedRealtime()-requestAt));morePending=false;emptyAttempts=3;updateFooter();}});
        more.postDelayed(()->{
            if(!valid()||!morePending||token!=moreToken)return;
            morePending=false;emptyAttempts++;log("more-timeout elapsedMs="+(SystemClock.elapsedRealtime()-requestAt)+" retry="+emptyAttempts);updateFooter();
            // Virtual lists often need several viewport advances before the next page appears.
            if(emptyAttempts<3&&nearEnd()&&search.getText().length()==0)next();
        },3300);
    }
    void close(){
        if(closed)return;closed=true;if(active==this)active=null;morePending=false;moreToken++;updateFooter();search.removeCallbacks(applySearch);hideKeys(search);scroll.setAdapter(null);
        if(app.closed||app.current!=owner||app.source!=source)return;
        // 3.0.41：点有明确主页链接的行时立即跳转，不再等网页回执；
        // 旧逻辑在隐藏 WebView 回调丢失时会“点了没反应”。
        if(!targetProfile.isEmpty()){
            String target=targetProfile;targetProfile="";
            app.profile(target);
            source.action("relationClose","",null);
            return;
        }
        source.action("relationClose","",ok->{
            if(app.closed||app.current!=owner||app.source!=source)return;
            if(!targetProfile.isEmpty()){app.profile(targetProfile);return;}
            source.bind("profile",owner::accept);
            if(!ok)app.connect(owner,true);else source.refresh();
        });
    }
}
