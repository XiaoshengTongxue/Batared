package com.codex.xhsweb;

import android.animation.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import androidx.recyclerview.widget.*;
import org.json.*;
import java.util.*;
import static android.view.Gravity.*;
import static android.view.View.*;

/** The note is immediately presentable from the card, independent of document loading. */
final class NativeReader extends NativeUi {
    final NativeApp app;
    final LinearLayout layout=box(true),body=box(true),thread=box(true),controls=box(false);
    private final LinearLayout nav=box(false),details=box(true);
    private boolean nativeFull;
    private int savedScroll,savedControls;
    // Resolve the drag direction before the vertical ScrollView can steal a
    // diagonal swipe from the horizontal pager. Keep edge-back on NativeStage.
    final FrameLayout media=new FullFrame(a);
    final ScrollView scroll=new ScrollView(a){
        private float downX,downY,swipeY;
        private boolean multi;
        @Override public boolean dispatchTouchEvent(MotionEvent event){
            if(event.getActionMasked()==MotionEvent.ACTION_DOWN){swipeY=event.getRawY();multi=false;}
            if(event.getPointerCount()>1)multi=true;
            if(!multi&&event.getActionMasked()==MotionEvent.ACTION_UP&&swipeY-event.getRawY()>dp(32)
                    &&event.getPointerCount()==1&&!zoomed()&&nearCommentsEnd())loadComments(true);
            return super.dispatchTouchEvent(event);
        }
        private boolean undecided,horizontal;
        @Override protected void onMeasure(int width,int height){
            if(nativeFull)media.getLayoutParams().height=MeasureSpec.getSize(height);
            super.onMeasure(width,height);
        }
        @Override public boolean onInterceptTouchEvent(MotionEvent event){
            if(nativeFull)return false;
            int action=event.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){
                downX=event.getX();downY=event.getY();horizontal=false;
                undecided=album.getVisibility()==VISIBLE&&downY+getScrollY()<media.getBottom();
                if(zoomed()&&undecided)return false;
                boolean intercepted=super.onInterceptTouchEvent(event);
                return !undecided&&intercepted;
            }
            if(undecided&&action==MotionEvent.ACTION_MOVE){
                float dx=Math.abs(event.getX()-downX),dy=Math.abs(event.getY()-downY);
                if(Math.max(dx,dy)<ViewConfiguration.get(a).getScaledTouchSlop())return false;
                horizontal=dx>dy;undecided=false;
            }
            if(horizontal||event.getPointerCount()>1||zoomed())return false;
            return super.onInterceptTouchEvent(event);
        }
    };
    final ImageView avatar=photo(30),poster=photo(0);
    final TextView author=line("",16,ink,true),title=text("",20,ink,true),description=text("",16,ink,false),time=text("",13,muted,false);
    final TextView count=line("",12,Color.WHITE,true),status=text("正在加载笔记…",14,muted,false);
    final TextView like,collect,replies;
    final RecyclerView album=new RecyclerView(a);
    final LinearLayoutManager pager=new LinearLayoutManager(a,RecyclerView.HORIZONTAL,false);
    final PagerSnapHelper snap=new PagerSnapHelper();
    final ArrayList<String> photos=new ArrayList<>();
    // Parallel to photos: live-photo motion clip for the same slide, or "".
    final ArrayList<String> liveStreams=new ArrayList<>();
    private boolean liveOnScreen=true;
    final JSONObject card;
    final ImageView expand;
    final TextView playerStatus=text("",13,muted,false);
    JSONObject data;
    private String filter="",lastComments="";
    private NotePlayer nativePlayer;
    private final NotePlayer.State playback=new NotePlayer.State();
    private final Set<String> failedStreams=new HashSet<>();
    private final Rect visibleVideo=new Rect();
    private final Runnable probeStreams=this::checkStreams;
    private boolean videoNote,waiting,finishedWaiting,reopenedNote;
    private int probes;
    private double videoRatio;
    private FrameLayout full;
    private boolean disposed,opening;
    private boolean photoShown,loadingNote;
    private BrandLoading mediaLoad,inlineLoad;
    private final Runnable renderLoader=this::renderNoteLoading;
    // Share the homepage animation. Never cover a decoded thumbnail or existing copy.
    void beginNoteLoading(){
        if(disposed||data!=null||loadingNote)return;
        loadingNote=true;status.setVisibility(GONE);
        layout.postDelayed(renderLoader,140);
    }
    private void renderNoteLoading(){
        if(disposed||!loadingNote||mediaLoad==null)return;
        boolean hasPicture=photoShown||poster.getDrawable()!=null;
        mediaLoad.setVisibility(hasPicture?GONE:VISIBLE);
        inlineLoad.setVisibility(!direct&&hasPicture?VISIBLE:GONE);
    }
    private void endNoteLoading(){
        loadingNote=false;layout.removeCallbacks(renderLoader);
        if(mediaLoad!=null)mediaLoad.setVisibility(GONE);
        if(inlineLoad!=null)inlineLoad.setVisibility(GONE);
    }
    boolean direct;
    private final TextView mediaMessage=line("",14,Color.WHITE,false);
    private final TextView commentFooter=line("加载更多评论",14,accent,false);
    private final LinkedHashMap<String,JSONObject> loadedComments=new LinkedHashMap<>();
    private boolean fetchingComments,commentsEnd,commentRetry;
    private final Runnable autoComments=()->{if(nearCommentsEnd())loadComments(false);};
    private final Runnable commentTimeout=()->{
        fetchingComments=false;commentRetry=true;showFooter();
    };
    private JSONObject deferred;
    private int commentGeneration;
    private int existingThreads;
    private View speedHint;
    private boolean speeding;
    private float pressX,pressY;
    private final int touchSlop=ViewConfiguration.get(a).getScaledTouchSlop();
    private final Runnable speedPress=()->{
        if(disposed||speeding||nativePlayer==null||!nativePlayer.fast(true))return;
        speeding=true;
        media.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        showSpeedHint(true);
    };
    private Zoom zoom;
    NativeReader(NativeApp owner,JSONObject item){
        super(owner.a,owner.dark,owner.accent);app=owner;card=item;
        direct=app.focusMode?AppSettings.focusImmersive(a):AppSettings.isImmersiveBrowsingEnabled(a);
        videoNote=item.optBoolean("video");
        layout.setClickable(true);layout.setFocusable(false);layout.setBackgroundColor(paper);
        pad(nav,2,0,5,0);nav.addView(button(R.drawable.ic_back,"返回",app::back),dp(46),dp(46));
        nav.addView(avatar,dp(34),dp(34));pad(author,9,0,4,0);nav.addView(author,lp(0,MATCH,1));
        click(avatar,this::openAuthor);click(author,this::openAuthor);
        nav.addView(button(R.drawable.shell_tools,"笔记工具",()->{if(!MainActivity.openToolkitFromSettings())a.showToast("请等待正文加载");}),dp(44),dp(44));
        TextView original=line("原文",14,muted,false);original.setGravity(CENTER);click(original,()->app.openNoteOriginal(this));if(!app.focusMode)nav.addView(original,dp(48),MATCH);
        layout.addView(nav,MATCH,dp(54));
        layout.addView(scroll,lp(MATCH,0,1));scroll.addView(body,MATCH,WRAP);scroll.setVerticalScrollBarEnabled(false);
        media.setBackgroundColor(base);body.addView(media,MATCH,dp(350));resize();
        poster.setScaleType(ImageView.ScaleType.FIT_CENTER);poster.setBackgroundColor(Color.TRANSPARENT);media.addView(poster,MATCH,MATCH);
        // The grid supplies its decoded drawable synchronously when available.
        poster.post(()->{
            if(!disposed&&!photoShown&&poster.getDrawable()==null&&poster.getVisibility()==VISIBLE)
                app.images.load(poster,item.optString("cover"),Math.max(360,(a.getResources().getDisplayMetrics().widthPixels-dp(6))/app.spans()-dp(6)),false,false,()->{if(loadingNote)renderNoteLoading();});
        });
        album.setLayoutManager(pager);album.setAdapter(new Gallery());album.setItemAnimator(null);album.setVisibility(GONE);snap.attachToRecyclerView(album);
        album.setNestedScrollingEnabled(false);
        album.addOnScrollListener(new RecyclerView.OnScrollListener(){
            @Override public void onScrollStateChanged(RecyclerView v,int state){
                if(state==RecyclerView.SCROLL_STATE_IDLE)counter();
                else if(poster.getVisibility()==VISIBLE)hidePoster(false);
            }
        });
        media.addView(album,MATCH,MATCH);
        mediaLoad=new BrandLoading(a,paper,accent,muted,"正在加载笔记");
        mediaLoad.setVisibility(GONE);mediaLoad.setClickable(false);media.addView(mediaLoad,MATCH,MATCH);
        count.setBackground(round(0x85000000,20));pad(count,10,5,10,5);count.setVisibility(GONE);
        FrameLayout.LayoutParams index=frame(WRAP,WRAP,TOP|START);
        index.setMargins(dp(14),dp(14),0,0);
        media.addView(count,index);
        body.addView(details,MATCH,WRAP);
        pad(playerStatus,18,9,18,9);playerStatus.setVisibility(GONE);details.addView(playerStatus,MATCH,WRAP);
        playerStatus.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        expand=overlay(R.drawable.n_expand,"全屏",this::fullscreen,END|TOP);
        expand.setVisibility(GONE);
        LinearLayout info=box(true);pad(info,18,14,18,18);details.addView(info,MATCH,WRAP);
        title.setText(item.optString("title"));title.setLineSpacing(dp(3),1);title.setTextIsSelectable(true);info.addView(title,MATCH,WRAP);
        description.setLineSpacing(dp(6),1);description.setTextIsSelectable(true);pad(description,0,10,0,0);info.addView(description,MATCH,WRAP);
        pad(time,0,14,0,2);info.addView(time,MATCH,WRAP);pad(status,0,10,0,10);info.addView(status,MATCH,WRAP);
        status.setVisibility(GONE);
        inlineLoad=new BrandLoading(a,paper,accent,muted,"正在加载笔记",true);
        inlineLoad.setVisibility(GONE);info.addView(inlineLoad,MATCH,dp(46));
        details.addView(thread,MATCH,WRAP);
        commentFooter.setGravity(CENTER);commentFooter.setVisibility(GONE);
        click(commentFooter,()->loadComments(true));details.addView(commentFooter,MATCH,dp(52));
        author.setText(item.optString("author"));
        if(!item.has("contact"))app.images.loadAvatar(avatar,item.optString("avatar"));
        controls.setBackgroundColor(paper);controls.setElevation(dp(6));pad(controls,12,6,8,6);
        TextView reply=chip("说点什么…",false,this::commentEditor);reply.setTextColor(muted);controls.addView(reply,lp(0,dp(40),1.45f));
        like=engage(R.drawable.n_heart,"点赞",()->react("like"));collect=engage(R.drawable.n_star,"收藏",()->react("collect"));replies=engage(R.drawable.shell_message,"评论",()->scroll.smoothScrollTo(0,details.getTop()+thread.getTop()));
        like.setText(item.optString("likes","赞"));layout.addView(controls,MATCH,dp(58));
        controls.addView(button(R.drawable.n_share,"分享笔记",this::share),dp(40),dp(44));
        boolean clean=app.focusMode?AppSettings.focusCleanReading(a):AppSettings.isCleanReadingEnabled(a);controls.setVisibility(clean?GONE:VISIBLE);        thread.setVisibility(clean?GONE:VISIBLE);
        scroll.setOnScrollChangeListener((v,x,y,ox,oy)->{
            // Transient layout and fullscreen changes must not stop playback.
            resumeFrameCheck();
            // A live photo (动图) only plays while its gallery is on screen.
            liveScreen(y<media.getBottom());
            if(y>oy&&nearCommentsEnd())loadComments(false);
        });
        if(direct){
            nativeFull=true;
            nav.setVisibility(GONE);details.setVisibility(GONE);controls.setVisibility(GONE);thread.setVisibility(GONE);
            layout.setBackgroundColor(Color.BLACK);media.setBackgroundColor(Color.BLACK);
            expand.setVisibility(VISIBLE);expand.setContentDescription("退出沉浸，查看笔记正文");
            mediaMessage.setBackground(round(0xa0000000,16));pad(mediaMessage,14,9,14,9);
            mediaMessage.setMaxLines(3);mediaMessage.setGravity(CENTER);
            FrameLayout.LayoutParams pos=frame(WRAP,WRAP,BOTTOM|CENTER_HORIZONTAL);pos.setMargins(dp(16),0,dp(16),dp(72));
            media.addView(mediaMessage,pos);mediaMessage.setVisibility(GONE);
        }
        applyBars();
    }
    /**
     * Edge-to-edge chrome: the reader lets the note scroll behind the status bar and the
     * gesture bar, while its own top and bottom bars grow by the matching insets.
     */
    void applyBars(){
        int top=app.insetTop,bottom=app.insetBottom;
        ViewGroup.LayoutParams nlp=nav.getLayoutParams();
        if(nlp!=null&&nlp.height!=dp(54)+top){nlp.height=dp(54)+top;nav.setLayoutParams(nlp);}
        if(nav.getPaddingTop()!=top)nav.setPadding(dp(2),top,dp(5),nav.getPaddingBottom());
        ViewGroup.LayoutParams clp=controls.getLayoutParams();
        if(clp!=null&&clp.height!=dp(58)+bottom){clp.height=dp(58)+bottom;controls.setLayoutParams(clp);}
        if(controls.getPaddingBottom()!=dp(6)+bottom)controls.setPadding(dp(12),dp(6),dp(8),dp(6)+bottom);
    }
    private boolean nearCommentsEnd(){
        return !disposed&&data!=null&&thread.getVisibility()==VISIBLE&&full==null&&!nativeFull&&
                !app.official&&!app.background&&app.current!=null&&app.current.reader==this&&
                scroll.getHeight()>0&&scroll.getScrollY()+scroll.getHeight()>=body.getHeight()-dp(210);
    }
    private void showFooter(){
        if(disposed)return;
        commentFooter.setVisibility(thread.getVisibility());
        commentFooter.setText(commentsEnd?"没有更多评论了":fetchingComments?"正在加载评论…":commentRetry?"点击重试或上拉加载更多评论":"加载更多评论");
        commentFooter.setTextColor(commentsEnd||fetchingComments?muted:accent);
        commentFooter.setEnabled(!commentsEnd&&!fetchingComments);
    }
    private void loadComments(boolean manual){
        if(!nearCommentsEnd()||fetchingComments||commentsEnd||(!manual&&(commentRetry||!filter.isEmpty())))return;
        if(!data.optString("url").equals(app.source.web.getUrl()))return;
        if(app.current.blocked){if(manual)app.login();return;}
        long now=android.os.SystemClock.elapsedRealtime();
        if(now-moreAt<800){
            if(!manual){layout.removeCallbacks(autoComments);layout.postDelayed(autoComments,820+moreAt-now);}
            return;
        }
        moreAt=now;fetchingComments=true;commentRetry=false;showFooter();
        layout.removeCallbacks(commentTimeout);layout.postDelayed(commentTimeout,5000);
        app.source.action("more","note",ok->{
            if(!ok&&fetchingComments){layout.removeCallbacks(commentTimeout);commentTimeout.run();}
        });
    }
    private void mergeComments(JSONObject note){
        if(app.current.blocked){loadedComments.clear();commentsEnd=false;fetchingComments=false;layout.removeCallbacks(commentTimeout);return;}
        int before=loadedComments.size();
        JSONArray rows=note.optJSONArray("comments");
        if(rows==null)return;
        for(int i=0;i<rows.length();i++){
            JSONObject c=rows.optJSONObject(i);if(c==null)continue;
            String key=c.optString("key",c.optString("id"));if(key.isEmpty())continue;
            loadedComments.put(key,c);
        }
        commentsEnd=note.optBoolean("commentsEnd");
        if(loadedComments.size()>before||commentsEnd){
            layout.removeCallbacks(commentTimeout);fetchingComments=commentRetry=false;
        }
        try{note.put("comments",new JSONArray(loadedComments.values()));}catch(JSONException ignored){}
        showFooter();
    }
    private void directNotice(String text,Runnable retry){
        if(!direct||disposed)return;
        mediaMessage.setText(text);mediaMessage.setVisibility(text.isEmpty()?GONE:VISIBLE);
        mediaMessage.setOnClickListener(retry==null?null:v->retry.run());mediaMessage.setClickable(retry!=null);
        if(!text.isEmpty())mediaMessage.bringToFront();
    }
    private String draft="",submitting="";
    private JSONObject replyTarget,submittedReply;
    private final java.util.HashMap<String,String> replyDrafts=new java.util.HashMap<>();
    private String replyKey(JSONObject target){return target==null?"":target.optString("key",target.optString("id"));}
    private android.app.Dialog composer;
    private EditText edit;
    private TextView send;
    private int previousMatches;
    private int matchingComments(String message){
        JSONArray rows=data==null?null:data.optJSONArray("comments");int n=0;
        if(rows!=null)for(int i=0;i<rows.length();i++){
            JSONObject row=rows.optJSONObject(i);
            if(row==null)continue;
            if(submittedReply==null){if(row.optString("content").trim().equals(message))n++;continue;}
            JSONArray replies=row.optJSONArray("replies");boolean thread=replyKey(row).equals(replyKey(submittedReply));
            if(replies!=null)for(int k=0;k<replies.length();k++){JSONObject child=replies.optJSONObject(k);if(child!=null&&replyKey(child).equals(replyKey(submittedReply)))thread=true;}
            if(thread&&replies!=null)for(int k=0;k<replies.length();k++){
                JSONObject child=replies.optJSONObject(k);if(child==null)continue;
                String self=app.accountUrl,profile=child.optString("profile");
                if(!self.isEmpty()&&!profile.isEmpty()&&!java.util.Objects.equals(android.net.Uri.parse(self).getPath(),android.net.Uri.parse(profile).getPath()))continue;
                String actual=child.optString("content").trim(),target=submittedReply.optString("user");
                if(actual.equals(message))n++;
                else if(!target.isEmpty())for(String prefix:new String[]{"回复 "+target+"：","回复 @"+target+"：","回复"+target+"：","回复 "+target+":","回复 @"+target+":"})if(actual.startsWith(prefix)&&actual.substring(prefix.length()).trim().equals(message)){n++;break;}
            }
        }
        return n;
    }
    private void commentEditor(){commentEditor(null);}
    private void commentEditor(JSONObject target){
        if(composer!=null||disposed||!submitting.isEmpty())return;
        if(data==null){a.showToast("请等待笔记加载");return;}
        if(app.current.blocked){app.login();return;}
        replyTarget=target;
        final String key=replyKey(target);final String initial=target==null?draft:replyDrafts.getOrDefault(key,"");
        pausePlayback();composer=new android.app.Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar);
        LinearLayout pane=box(true);pad(pane,16,12,16,16);pane.setBackground(round(paper,20));
        LinearLayout bar=box(false);bar.addView(line(target==null?"发表评论":"回复 "+target.optString("user"),17,ink,true),lp(0,WRAP,1));
        bar.addView(button(R.drawable.shell_close,"关闭评论框",()->{if(submitting.isEmpty())composer.dismiss();else a.showToast("正在发送，请稍候");}),dp(44),dp(44));pane.addView(bar,MATCH,WRAP);
        edit=new EditText(a);edit.setBackground(round(fog,15));edit.setHint(target==null?"说点什么…":"回复 "+target.optString("user")+"…");edit.setText(initial);edit.setSelection(initial.length());edit.setMinLines(3);edit.setMaxLines(6);edit.setGravity(TOP);edit.setTextSize(16);edit.setTextColor(ink);edit.setHintTextColor(muted);pad(edit,12,12,12,12);pane.addView(edit,MATCH,WRAP);
        LinearLayout actions=box(false);pad(actions,0,10,0,0);
        TextView fallback=line(target==null?"":"回复将发送至当前评论",12,muted,false);actions.addView(fallback,lp(0,dp(42),1));
        send=chip("发布",true,this::submitComment);actions.addView(send,dp(80),dp(42));pane.addView(actions,MATCH,WRAP);
        composer.setContentView(pane);composer.setOnDismissListener(d->{if(target==null)draft=edit.getText().toString();else replyDrafts.put(key,edit.getText().toString());composer=null;edit=null;send=null;replyTarget=null;resumeFrameCheck();});
        Window w=composer.getWindow();w.setGravity(BOTTOM);w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        composer.show();w.setLayout(MATCH,WRAP);edit.requestFocus();moveIn(pane,false);
    }
    private String commentTxn="",uncertainComment="";
    private boolean commentClicked,commentPollIssued;
    private long commentDeadline;
    private final Runnable pollComment=this::checkComment;
    private final Runnable sendDeadline=()->{if(!disposed&&!submitting.isEmpty())commentFailed(commentClicked||commentPollIssued?"未确认发送结果，请先检查评论区":"回复输入框或发送按钮仍未准备好，草稿已保留",commentClicked||commentPollIssued);};
    private String pendingKey(String body){return replyKey(replyTarget)+"|"+body;}
    private void submitComment(){
        if(!submitting.isEmpty()||edit==null||disposed)return;
        String text=edit.getText().toString().trim();if(text.isEmpty())return;
        if(uncertainComment.equals(pendingKey(text))){
            ActionPanel.confirm(a,"上次发送未确认","请先检查评论区。若确定上次没有发出，可以再次发送。","仍要发送",()->startComment(text));
            return;
        }
        startComment(text);
    }
    private void startComment(String text){
        if(edit==null||disposed||!submitting.isEmpty()||!text.equals(edit.getText().toString().trim()))return;
        submittedReply=replyTarget;previousMatches=matchingComments(text);submitting=text;send.setText("准备中");send.setEnabled(false);
        AppLog.i("Comment","native submission start reply="+(submittedReply!=null)+" sourceReady="+app.source.ready());
        commentClicked=false;commentPollIssued=false;commentTxn=java.util.UUID.randomUUID().toString();commentDeadline=android.os.SystemClock.elapsedRealtime()+22000;
        if(composer!=null)composer.setCancelable(false);
        layout.removeCallbacks(sendDeadline);layout.postDelayed(sendDeadline,22500);
        JSONObject payload=new JSONObject();
        try{payload.put("url",data.optString("url"));payload.put("body",text);
            if(submittedReply!=null){
                for(String k:new String[]{"id","key","user","content","profile"})payload.put(k,submittedReply.opt(k));
                payload.put("token",commentTxn);
            }
        }catch(JSONException e){commentFailed("参数有误，草稿已保留",false);return;}
        final String token=commentTxn;
        // Do not depend on a fixed 450 ms delay: official reply composer may
        // mount or enable its send button asynchronously. The transaction is
        // driven by the native page while the exact target stays verifiable.
        if(submittedReply==null){
            app.source.action("comment",payload.toString(),ok->{
                if(!token.equals(commentTxn)||disposed)return;
                if(!ok){commentFailed("评论编辑器暂不可用，草稿已保留",false);return;}
                commentClicked=true;if(send!=null)send.setText("等待确认");
            });
        }else{
            app.source.action("commentReply",payload.toString(),ok->{
                if(!token.equals(commentTxn)||disposed)return;
                if(!ok){commentFailed("未定位到这条评论的回复入口，草稿已保留",false);return;}
            });
        }
        layout.removeCallbacks(pollComment);layout.postDelayed(pollComment,250);
    }
    private void checkComment(){
        if(disposed||submitting.isEmpty()||commentTxn.isEmpty()||app.current.reader!=this)return;
        if(android.os.SystemClock.elapsedRealtime()>commentDeadline){
            commentFailed(commentClicked||commentPollIssued?"未确认发送结果，请先检查评论区":"回复输入框或发送按钮仍未准备好，草稿已保留",commentClicked||commentPollIssued);
            return;
        }
        if(submittedReply!=null&&!commentClicked){
            final String token=commentTxn;
            commentPollIssued=true;
            app.source.refresh(); // resume the official document even if native video paused drawing
            app.source.eval("location.origin==='"+OfficialSource.ORIGIN+"'&&window.__brData?.replyStatus("+JSONObject.quote(token)+")",result->{
                if(disposed||!token.equals(commentTxn)||submitting.isEmpty())return;
                commentPollIssued=false;
                try{
                    JSONObject status=new JSONObject(result);String phase=status.optString("phase");
                    if(phase.equals("clicked")){AppLog.i("Comment","官方回复提交已触发，等待结果");commentClicked=true;if(send!=null)send.setText("等待确认");app.source.refresh();}
                    else if(phase.equals("filled")){if(send!=null)send.setText("发送中");}
                    else if(phase.equals("failed")||phase.equals("cancelled")){
                        String reason=status.optString("reason");JSONObject info=status.optJSONObject("diag");AppLog.i("Comment","原生回复中止："+reason+" evidence="+(info==null?"{}":info.toString()));commentFailed(reason.equals("draft")?"官方输入框已有草稿，未覆盖":reason.equals("recipient")?"未确认回复对象，未发送，草稿已保留":reason.equals("context")?"笔记已改变，未发送，草稿已保留":"发送按钮未就绪，未发送，草稿已保留",false);return;
                    }
                }catch(Exception ignored){}
                if(!submitting.isEmpty()&&token.equals(commentTxn))layout.postDelayed(pollComment,300);
            });
        }else{
            app.source.refresh();layout.postDelayed(pollComment,550);
        }
    }
    private void commentFailed(String message,boolean uncertain){
        AppLog.i("Comment","submission stopped reply="+(submittedReply!=null)+" clicked="+commentClicked+" uncertain="+uncertain+" reason="+message);
        String token=commentTxn;layout.removeCallbacks(pollComment);layout.removeCallbacks(sendDeadline);commentTxn="";
        if(!token.isEmpty()&&submittedReply!=null&&!commentClicked){
            app.source.eval("location.origin==='"+OfficialSource.ORIGIN+"'&&window.__brData?.replyCancel("+JSONObject.quote(token)+")",null);
        }
        if(uncertain)uncertainComment=replyKey(submittedReply)+"|"+submitting;
        submitting="";submittedReply=null;commentClicked=false;commentPollIssued=false;
        if(composer!=null)composer.setCancelable(true);
        if(send!=null){send.setText("发布");send.setEnabled(true);}
        a.showToast(message);
    }
    Rect origin;
    private long moreAt;
    private ValueAnimator entrance;
    // Walk through the actual view matrices, including translated toolbars,
    // page insets and the RecyclerView's current scroll position.
    Rect bounds(View v){
        RectF box=new RectF(0,0,v.getWidth(),v.getHeight());
        while(v!=app.canvas){
            if(!(v.getParent() instanceof View))return new Rect();
            View parent=(View)v.getParent();
            v.getMatrix().mapRect(box);
            box.offset(v.getLeft()-parent.getScrollX(),v.getTop()-parent.getScrollY());v=parent;
        }
        Rect out=new Rect();box.round(out);return out;
    }
    // Transform only the media surface. Text stays at device resolution throughout.
    void enter(View page,Runnable finish){
        opening=true;
        // Normal reading keeps the card-to-page shared element, but a bitmap must never be
        // scaled non-uniformly. A temporary ImageView morphs its bounds from the tapped card
        // to the reader's fitted picture rect; CENTER_CROP keeps the picture's aspect intact
        // on every frame. Wait for the page's first layout so the target rect is real
        // (media.getHeight() used to be 0 before layout and blew the vertical scale up).
        if(origin==null){page.setAlpha(1f);media.setVisibility(VISIBLE);opening=false;finish.run();return;}
        Drawable cover=poster.getDrawable();
        page.setAlpha(0f);
        media.setVisibility(INVISIBLE);
        onceLaidOut(()->{
            if(disposed||app.current.reader!=this){opening=false;page.setAlpha(1f);media.setVisibility(VISIBLE);finish.run();return;}
            Rect from=new Rect(origin),to=fitted(cover);
            page.animate().alpha(1f).setDuration(170).setInterpolator(EASE).start();
            ghost(cover,from,to,225,()->{
                if(disposed||app.current.reader!=this)return;
                media.setVisibility(VISIBLE);
                opening=false;finish.run();
                if(deferred!=null)update(deferred);
                deferred=null;
            });
        });
    }
    private ViewTreeObserver.OnPreDrawListener preDraw;
    private void onceLaidOut(Runnable run){
        if(media.getWidth()>0&&media.getHeight()>0&&media.isLaidOut()){run.run();return;}
        preDraw=new ViewTreeObserver.OnPreDrawListener(){
            @Override public boolean onPreDraw(){
                if(preDraw!=null){ViewTreeObserver o=app.stage.getViewTreeObserver();if(o.isAlive())o.removeOnPreDrawListener(preDraw);preDraw=null;}
                run.run();return true;
            }
        };
        app.stage.getViewTreeObserver().addOnPreDrawListener(preDraw);
    }
    // Stage coordinates of the picture as the reader draws it (FIT_CENTER inside media).
    private Rect fitted(Drawable d){
        Rect mr=bounds(media);
        if(d==null||d.getIntrinsicWidth()<=0||d.getIntrinsicHeight()<=0)return mr;
        float s=Math.min(mr.width()/(float)d.getIntrinsicWidth(),mr.height()/(float)d.getIntrinsicHeight());
        int w=Math.max(1,Math.round(d.getIntrinsicWidth()*s)),h=Math.max(1,Math.round(d.getIntrinsicHeight()*s));
        int l=mr.left+(mr.width()-w)/2,t=mr.top+(mr.height()-h)/2;
        return new Rect(l,t,l+w,t+h);
    }
    private Drawable currentDrawable(){
        if(album.getVisibility()==VISIBLE&&album.getAdapter()!=null&&album.getAdapter().getItemCount()>0){
            View v=snap.findSnapView(pager);
            if(v instanceof ImageView){Drawable d=((ImageView)v).getDrawable();if(d!=null&&d.getIntrinsicWidth()>0&&d.getIntrinsicHeight()>0)return d;}
        }
        return poster.getDrawable();
    }
    // Every ImageView needs its own Drawable instance: sharing one mutates its bounds from
    // two views (the ghost vs. the poster), which corrupts the picture that replaces the ghost.
    private Drawable copy(Drawable d){
        if(d==null)return null;
        Drawable.ConstantState s=d.getConstantState();
        if(s==null)return d;
        Drawable c=s.newDrawable(a.getResources());
        return c==null?d:c;
    }
    private void showPoster(){
        poster.animate().cancel();
        poster.setAlpha(1f);poster.setVisibility(VISIBLE);
    }
    private void hidePoster(boolean fade){
        poster.animate().cancel();
        if(!fade){poster.setAlpha(1f);poster.setVisibility(GONE);return;}
        poster.animate().alpha(0f).setDuration(200).setInterpolator(EASE).withEndAction(()->{
            if(!disposed){poster.setVisibility(GONE);poster.setAlpha(1f);}
        }).start();
    }
    // Animate a clipped drawable without remeasuring the whole activity per frame.
    private void ghost(Drawable d,Rect from,Rect to,int ms,Runnable done){
        Drawable pic=copy(d);
        if(pic==null||pic.getIntrinsicWidth()<1||pic.getIntrinsicHeight()<1||from.isEmpty()||to.isEmpty()){
            if(done!=null)done.run();return;
        }
        int width=pic.getIntrinsicWidth(),height=pic.getIntrinsicHeight();
        pic.setBounds(0,0,width,height);
        class FlyingCover extends View {
            final RectF area=new RectF();
            final Path clip=new Path();
            float fraction;
            FlyingCover(){super(NativeReader.this.a);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
            @Override protected void onDraw(Canvas c){
                float f=fraction;
                area.set(from.left+(to.left-from.left)*f,from.top+(to.top-from.top)*f,
                        from.right+(to.right-from.right)*f,from.bottom+(to.bottom-from.bottom)*f);
                float radius=dp(12)*(done==null?f:1-f);
                float scale=Math.max(area.width()/width,area.height()/height);
                int save=c.save();
                clip.rewind();clip.addRoundRect(area,radius,radius,Path.Direction.CW);c.clipPath(clip);
                c.translate(area.centerX()-width*scale/2,area.centerY()-height*scale/2);
                c.scale(scale,scale);pic.draw(c);c.restoreToCount(save);
            }
        }
        FlyingCover g=new FlyingCover();
        app.canvas.addView(g,MATCH,MATCH);
        ValueAnimator anim=ValueAnimator.ofFloat(0f,1f);
        if(done!=null)entrance=anim;
        anim.setDuration(ms);anim.setInterpolator(EASE);
        anim.addUpdateListener(v->{g.fraction=(float)v.getAnimatedValue();g.invalidate();});
        anim.addListener(new AnimatorListenerAdapter(){
            boolean cancelled;
            @Override public void onAnimationCancel(Animator animation){cancelled=true;}
            @Override public void onAnimationEnd(Animator animation){
                if(entrance==animation)entrance=null;
                if(g.getParent()!=null)app.canvas.removeView(g);
                if(!cancelled&&done!=null)done.run();
            }
        });
        anim.start();
    }
    boolean shrinkTo(NativeApp.Page previous){
        if(origin==null||opening||disposed||previous.list==null||previous.hint!=null||
                scroll.getScrollY()>=dp(30)||media.getWidth()<=0||app.stage.getWidth()!=media.getWidth()||
                (album.getVisibility()==VISIBLE&&(pager.findFirstVisibleItemPosition()!=0||album.getScrollState()!=RecyclerView.SCROLL_STATE_IDLE)))return false;
        String key=card.optString("key");
        if(key.isEmpty())return false;
        Drawable d=currentDrawable();
        if(d==null||d.getConstantState()==null)return false;
        for(int i=0;i<previous.list.getChildCount();i++){
            View child=previous.list.getChildAt(i);
            RecyclerView.ViewHolder holder=previous.list.getChildViewHolder(child);
            if(!(holder instanceof NativeApp.Row))continue;NativeApp.Row row=(NativeApp.Row)holder;
            if(row.item==null||!key.equals(row.item.optString("key"))||!row.cover.isShown())continue;
            Rect target=bounds(row.cover),from=fitted(d);
            if(target.isEmpty()||from.isEmpty()||!Rect.intersects(bounds(previous.list),target)||
                    target.top<0||target.bottom>app.canvas.getHeight())return false;
            media.setVisibility(INVISIBLE);
            ghost(d,from,target,210,null);return true;
        }
        return false;
    }
    private void share(){
        String address=data==null?card.optString("url"):data.optString("url");
        if(!OfficialSource.trusted(address)){a.showToast("请等待笔记加载");return;}
        android.content.Intent send=new android.content.Intent(android.content.Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(android.content.Intent.EXTRA_TEXT,(title.getText()+"\n"+address).trim());
        a.startActivity(android.content.Intent.createChooser(send,"分享笔记"));
    }
    private void setDescription(String raw){
        android.text.SpannableString text=new android.text.SpannableString(raw);
        java.util.regex.Matcher match=HASHTAG.matcher(raw);
        boolean linked=false;
        while(match.find()){
            final String keyword=match.group(1);
            text.setSpan(new android.text.style.ClickableSpan(){
                @Override public void onClick(View v){if(!disposed&&app.current.reader==NativeReader.this)app.search(keyword);}
                @Override public void updateDrawState(android.text.TextPaint paint){
                    paint.setColor(dark?0xffa2c8ff:0xff284b79);paint.setUnderlineText(false);
                }
            },match.start(),match.end(),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            linked=true;
        }
        description.setText(text);
        if(linked)description.setMovementMethod(android.text.method.LinkMovementMethod.getInstance());
    }
    private static final java.util.regex.Pattern HASHTAG=java.util.regex.Pattern.compile("#([\\p{L}\\p{M}\\p{N}_]{1,60})");
    void openAuthor(){String u=data==null?"":data.optString("profile");app.profile(u.isEmpty()?card.optString("profile"):u);}
    ImageView overlay(int icon,String label,Runnable tap,int gravity){
        ImageView b=button(icon,label,tap);pad(b,8,8,8,8);b.setBackground(round(0x85000000,24));b.setColorFilter(Color.WHITE);
        FrameLayout.LayoutParams lp=frame(dp(38),dp(38),gravity);lp.setMargins(dp(12),dp(12),dp(12),dp(12));media.addView(b,lp);return b;
    }
    TextView engage(int icon,String label,Runnable run){
        LinearLayout box=box(false);box.setGravity(CENTER);ImageView i=icon(icon,ink,0);box.addView(i,dp(22),dp(22));
        TextView value=line(label,13,ink,false);pad(value,4,0,0,0);box.addView(value,WRAP,WRAP);box.setContentDescription(label);click(box,run);controls.addView(box,lp(0,MATCH,1));return value;
    }
    void value(TextView v,String s,String fallback,boolean active){v.setText(s.isEmpty()?fallback:s);v.setTextColor(active?accent:ink);((ImageView)((LinearLayout)v.getParent()).getChildAt(0)).setColorFilter(active?accent:ink);}
    void react(String op){
        if(app.current.blocked){app.login();return;}
        if(data==null){a.showToast("请等待笔记加载");return;}
        Haptics.play(a,Haptics.TAP);app.source.action(op,data.optString("url"),ok->{if(!ok)a.showToast("官方页面暂未提供该操作");});
        layout.postDelayed(()->{if(!disposed&&app.current.reader==this&&app.current.blocked)app.login();},650);
    }
    void problem(String reason,boolean login){
        endNoteLoading();
        if(direct){
            directNotice(reason+(login?"  ·  去登录或验证":"  ·  重试"),()->{
                if(login)app.login();else app.reload();
            });return;
        }
        status.setVisibility(VISIBLE);status.setText(reason+(login?"  ·  去登录或验证":"  ·  重试"));status.setTextColor(accent);
        click(status,()->{if(login)app.login();else if(OfficialSource.trusted(app.current.url)||app.focusMode)app.reload();else app.present("官方原文",false);});
    }
    void receive(JSONObject note){
        if(opening){deferred=note;return;}
        update(note);
    }
    void update(JSONObject note){
        if(disposed)return;
        endNoteLoading();
        if(direct){
            data=note;
            if(note.optBoolean("isVideo")){videoNote=true;syncPlayer(note);}
            else if(nativePlayer==null)syncGallery(note.optJSONArray("images"),note.optJSONArray("lives"));
            return;
        }
        mergeComments(note);data=note;status.setVisibility(GONE);
        if(!submitting.isEmpty()&&(submittedReply==null||commentClicked)&&matchingComments(submitting)>previousMatches){
            AppLog.i("Comment","submission confirmed reply="+(submittedReply!=null));
            layout.removeCallbacks(pollComment);layout.removeCallbacks(sendDeadline);commentTxn="";uncertainComment="";commentClicked=false;commentPollIssued=false;
            if(edit!=null&&edit.getText().toString().trim().equals(submitting)){edit.setText("");composer.dismiss();}
            if(submittedReply==null&&draft.trim().equals(submitting))draft="";
            else if(submittedReply!=null)replyDrafts.remove(replyKey(submittedReply));
            submittedReply=null;submitting="";if(send!=null){send.setText("发布");send.setEnabled(true);}
        }
        String name=note.optString("author");if(!name.isEmpty()&&!name.contentEquals(author.getText()))author.setText(name);
        app.images.loadAvatar(avatar,note.optString("avatar"));
        String heading=note.optString("title");
        if(!heading.isEmpty()&&!heading.contentEquals(title.getText()))title.setText(heading);
        title.setVisibility(title.length()>0?VISIBLE:GONE);
        String bodyText=note.optString("desc"),date=note.optString("date"),declaration=note.optString("declaration");
        if(!declaration.isEmpty()&&!date.contains(declaration))date+=(date.isEmpty()?"":"  ·  ")+declaration;
        if(!bodyText.contentEquals(description.getText()))setDescription(bodyText);
        if(!date.contentEquals(time.getText()))time.setText(date);
        value(like,note.optString("likes"),"赞",note.optBoolean("liked"));value(collect,note.optString("collect"),"收藏",note.optBoolean("collected"));value(replies,note.optString("count"),"评论",false);
        if(note.optBoolean("isVideo")){videoNote=true;syncPlayer(note);}
        else if(nativePlayer==null)syncGallery(note.optJSONArray("images"),note.optJSONArray("lives"));
        String comments=note.optString("count")+note.optString("comments");if(!comments.equals(lastComments)){lastComments=comments;comments(filter);}
    }
    private void syncGallery(JSONArray arr,JSONArray lives){
        if(arr==null||arr.length()==0)return;
        // A lazy swiper may only mount nearby slides. Keep their original indices
        // and grow this note's list without resetting zoom, scroll or decoded cells.
        ArrayList<String> next=new ArrayList<>();
        boolean valid=false;
        for(int i=0;i<arr.length();i++){
            String url=NativeImages.media(arr.optString(i));
            if(!url.isEmpty())valid=true;
            next.add(url);
        }
        if(!valid)return;
        int old=photos.size();
        boolean liveChanged=false;
        for(int i=0;i<next.size();i++){
            String live=lives!=null?NativeImages.media(lives.optString(i)):"";
            if(i>=liveStreams.size()){liveStreams.add(live);liveChanged=true;}
            else if(!live.equals(liveStreams.get(i))){liveStreams.set(i,live);liveChanged=true;}
            if(i>=old)photos.add(next.get(i));
            else if(photos.get(i).isEmpty()&&!next.get(i).isEmpty()){
                photos.set(i,next.get(i));album.getAdapter().notifyItemChanged(i);
            }
        }
        while(liveStreams.size()<photos.size())liveStreams.add("");
        if(photos.size()==old&&!liveChanged)return;
        if(photos.size()>old)album.getAdapter().notifyItemRangeInserted(old,photos.size()-old);
        else album.getAdapter().notifyItemRangeChanged(0,photos.size());
        album.setVisibility(VISIBLE);
        expand.setVisibility(VISIBLE);
        counter();
        album.post(this::refreshLive);
    }
    // ---- 动图 (live photo): the official note keeps a short mp4 motion clip per
    // live image; play it muted and looped over the still poster for the visible slide.
    private int currentPhoto(){
        View v=snap.findSnapView(pager);
        if(v==null)return 0;
        int p=album.getChildAdapterPosition(v);
        return p<0?0:p;
    }
    /** URL of the gallery image the reader currently shows (or "" before images arrive). */
    String currentImageUrl(){
        int p=currentPhoto();
        if(p>=0&&p<photos.size()&&!photos.get(p).isEmpty())return photos.get(p);
        JSONArray arr=data==null?null:data.optJSONArray("images");
        if(arr!=null&&p>=0&&p<arr.length()){
            String u=NativeImages.media(arr.optString(p));
            if(!u.isEmpty())return u;
        }
        return "";
    }
    int currentImageIndex(){int p=currentPhoto();return p<0?0:p;}
    private void liveScreen(boolean on){
        if(liveOnScreen==on)return;
        liveOnScreen=on;refreshLive();
    }
    private void refreshLive(){
        if(album.getAdapter()==null)return;
        int current=currentPhoto();
        for(int i=0;i<album.getChildCount();i++){
            View child=album.getChildAt(i);
            RecyclerView.ViewHolder holder=album.getChildViewHolder(child);
            if(!(holder instanceof PhotoHolder))continue;
            PhotoHolder h=(PhotoHolder)holder;
            int pos=album.getChildAdapterPosition(child);
            h.live.active=pos==current&&zoom==null&&liveOnScreen;
            h.live.apply();
        }
    }
    void comments(String term){
        int generation=++commentGeneration;
        if(!filter.equals(term))thread.removeAllViews();
        filter=term;
        if(data==null||thread.getVisibility()==GONE)return;
        JSONArray comments=data.optJSONArray("comments");if(comments==null)return;
        if(thread.getChildCount()==0){
            View divider=new View(a);divider.setBackgroundColor(hair);thread.addView(divider,MATCH,1);
            TextView header=text("",16,ink,true);pad(header,18,18,18,8);thread.addView(header,MATCH,WRAP);
            if(!term.isEmpty())click(header,()->comments(""));
        }
        existingThreads=0;
        String total=data.optString("count");
        if(total.equals("评论"))total="";
        ((TextView)thread.getChildAt(1)).setText(term.isEmpty()?("评论  "+total).trim():"筛选评论 · "+term+"    清除");
        appendComments(comments,0,term,generation);
    }
    // A reply now uses the original page's confirmed, working editor.
    // Keep the current document so the selected comment is still loaded;
    // do not reload a video note or simulate a submit in the background.
    private void openOfficialReply(JSONObject c){
        if(app.focusMode||disposed||app.official||app.current.reader!=this||data==null)return;
        JSONObject payload=new JSONObject();
        try{
            payload.put("url",data.optString("url"));
            for(String k:new String[]{"id","key","user","content","profile"})payload.put(k,c.opt(k));
        }catch(JSONException error){return;}
        pause();app.present("官方原文",false);
        if(!app.official)return;
        AppLog.i("Comment","opened official reply editor");
        app.source.action("replyTo",payload.toString(),ok->{
            if(disposed||app.current.reader!=this||!app.official)return;
            if(ok){app.source.web.requestFocus();AppLog.i("Comment","official reply target opened");}
            else{a.showToast("原文已打开，请在对应评论下点击回复");AppLog.i("Comment","official reply target unavailable; manual selection");}
        });
    }
    private void commentAction(String op,JSONObject c,View button){
        if(disposed||app.current.reader!=this||data==null||!button.isEnabled())return;
        if(app.current.blocked){app.login();return;}
        if(op.equals("replyTo")){openOfficialReply(c);return;}
        JSONObject payload=new JSONObject();
        try{
            payload.put("url",data.optString("url"));
            for(String k:new String[]{"id","user","content","liked","more"})payload.put(k,c.opt(k));
        }catch(JSONException e){return;}
        button.setEnabled(false);
        layout.postDelayed(()->button.setEnabled(true),900);
        app.source.action(op,payload.toString(),ok->{
            if(disposed||app.current.reader!=this)return;
            if(!ok)a.showToast("评论已更新，请重试");
        });
    }
    private void commentRow(LinearLayout group,JSONObject c,boolean child){
        LinearLayout row=box(false);row.setGravity(TOP);pad(row,child?62:18,child?4:11,16,3);
        ImageView pic=photo(20);app.images.loadAvatar(pic,c.optString("avatar"));
        row.addView(pic,dp(child?25:35),dp(child?25:35));
        String profile=c.optString("profile");if(!profile.isEmpty())click(pic,()->app.profile(profile));
        LinearLayout texts=box(true);pad(texts,10,0,0,0);
        TextView name=line(c.optString("user"),13,muted,true);
        if(c.optBoolean("creator")||(!profile.isEmpty()&&profile.equals(data.optString("profile")))){
            LinearLayout identity=box(false);
            name.setMaxWidth(dp(210));identity.addView(name,WRAP,WRAP);
            TextView badge=line("作者",11,accent,true);badge.setBackground(round(soft,8));pad(badge,6,2,6,2);
            LinearLayout.LayoutParams lp=lp(WRAP,WRAP,0);lp.leftMargin=dp(6);
            identity.addView(badge,lp);texts.addView(identity,MATCH,WRAP);
        }else texts.addView(name);
        if(!profile.isEmpty())click(name,()->app.profile(profile));
        TextView msg=text(c.optString("content"),child?14:15,ink,false);
        msg.setLineSpacing(dp(3),1);pad(msg,0,4,0,0);if(msg.length()>0)texts.addView(msg);
        commentPhotos(texts,c.optJSONArray("photos"));
        LinearLayout foot=box(false);
        TextView date=line(c.optString("date"),12,muted,false);foot.addView(date,lp(0,dp(36),1));
        TextView reply=line("回复",13,muted,true);reply.setGravity(CENTER);
        reply.setContentDescription("回复 "+c.optString("user"));click(reply,()->commentAction("replyTo",c,reply));
        if(!app.focusMode)foot.addView(reply,dp(54),dp(38));
        boolean liked=c.optBoolean("liked");int color=liked?accent:muted;
        LinearLayout vote=box(false);vote.setGravity(CENTER);pad(vote,10,0,4,0);
        vote.addView(icon(R.drawable.n_heart,color,0),dp(17),dp(17));
        String count=c.optString("likes");
        TextView number=line(count.isEmpty()?"赞":count,13,color,liked);pad(number,4,0,0,0);vote.addView(number);
        vote.setSelected(liked);vote.setContentDescription((liked?"取消点赞 ":"点赞 ")+c.optString("user")+" 的评论");
        click(vote,()->commentAction("commentLike",c,vote));foot.addView(vote,WRAP,dp(38));
        texts.addView(foot,MATCH,WRAP);row.addView(texts,lp(0,WRAP,1));group.addView(row,MATCH,WRAP);
    }
    private android.app.Dialog picture;
    private void commentPhotos(LinearLayout parent,JSONArray images){
        if(images==null||images.length()==0)return;
        HorizontalScrollView strip=new HorizontalScrollView(a);strip.setHorizontalScrollBarEnabled(false);
        LinearLayout row=box(false);pad(row,0,7,0,2);strip.addView(row,WRAP,WRAP);
        int size=dp(images.length()==1?112:86);
        for(int i=0;i<images.length();i++){
            String url=NativeImages.media(images.optString(i));if(url.isEmpty())continue;
            ImageView thumb=photo(9);thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumb.setContentDescription("查看评论配图 "+(i+1));
            LinearLayout.LayoutParams lp=lp(size,size,0);lp.rightMargin=dp(6);row.addView(thumb,lp);
            app.images.load(thumb,url,size,false,false,null);
            click(thumb,()->previewComment(url,thumb));
        }
        if(row.getChildCount()>0)parent.addView(strip,MATCH,WRAP);
    }
    private void previewComment(String url,ImageView thumb){
        if(picture!=null||disposed)return;
        pausePlayback();
        android.app.Dialog dialog=new android.app.Dialog(a,android.R.style.Theme_Material_NoActionBar_Fullscreen);
        picture=dialog;
        FrameLayout frame=new FrameLayout(a);frame.setBackgroundColor(Color.BLACK);
        Zoom image=new Zoom(dialog::dismiss);image.setContentDescription("评论配图，双击缩放，轻点关闭");
        frame.addView(image,MATCH,MATCH);
        ImageView close=button(R.drawable.shell_close,"关闭配图",dialog::dismiss);
        close.setBackground(round(0x90000000,22));close.setColorFilter(Color.WHITE);
        FrameLayout.LayoutParams lp=frame(dp(44),dp(44),TOP|END);lp.setMargins(0,dp(20),dp(16),0);frame.addView(close,lp);
        app.images.load(image,url,1800,true,false,null);
        if(image.getDrawable()==null&&thumb.getDrawable()!=null)image.setImageDrawable(copy(thumb.getDrawable()));
        dialog.setContentView(frame);
        dialog.setOnDismissListener(d->{image.reset();app.images.clear(image);picture=null;resumeFrameCheck();});
        dialog.show(); ReadingSystemBars.dialog(dialog);dialog.getWindow().setLayout(MATCH,MATCH);
    }
    private void appendComments(JSONArray comments,int start,String term,int generation){
        if(disposed||commentGeneration!=generation)return;
        int end=Math.min(comments.length(),start+5);
        for(int i=start;i<end;i++){
            JSONObject c=comments.optJSONObject(i);if(c==null)continue;
            JSONArray replies=c.optJSONArray("replies");
            boolean parentMatch=c.optString("content").contains(term);
            ArrayList<JSONObject> children=new ArrayList<>();
            if(replies!=null)for(int j=0;j<replies.length();j++){
                JSONObject row=replies.optJSONObject(j);
                if(row!=null&&(parentMatch||row.optString("content").contains(term)))children.add(row);
            }
            if(!parentMatch&&children.isEmpty())continue;
            // Keep stable rows attached when votes, replies or pagination change.
            int slot=2+existingThreads++;
            String signature=c.toString();
            View prior=thread.getChildAt(slot);
            if(prior!=null&&signature.equals(prior.getTag()))continue;
            LinearLayout group=box(true);group.setTag(signature);
            commentRow(group,c,false);
            for(JSONObject child:children)commentRow(group,child,true);
            if(!c.optString("more").isEmpty()){
                TextView more=line(c.optString("moreLabel","展开更多回复"),13,accent,true);
                pad(more,65,0,16,0);click(more,()->commentAction("expandReplies",c,more));
                group.addView(more,MATCH,dp(40));
            }
            if(prior!=null)thread.removeViewAt(slot);
            thread.addView(group,slot,lp(MATCH,WRAP,0));
        }
        if(end<comments.length()){
            thread.postOnAnimation(()->appendComments(comments,end,term,generation));return;
        }
        layout.removeCallbacks(autoComments);
        if(!fetchingComments&&!commentsEnd&&!commentRetry&&term.isEmpty())layout.postDelayed(autoComments,320);
        while(thread.getChildCount()>existingThreads+2)thread.removeViewAt(thread.getChildCount()-1);
        if(existingThreads==0){TextView empty=text(term.isEmpty()?"暂无可显示的评论":"未找到匹配的评论",14,muted,false);pad(empty,18,10,18,24);thread.addView(empty);}
    }
    boolean isVideoNote(){return videoNote;}
    void stopBlockedVideo(){
        if(!videoNote)return;
        detachPlayer();exitFull();videoNotice("原文需要登录或验证",false);
    }
    private void pausePlayback(){
        if(nativePlayer!=null)nativePlayer.pause();
    }
    private boolean currentVideo(){
        return !disposed&&!app.background&&!app.official&&app.current!=null&&
                app.current.reader==this&&!app.current.blocked&&videoNote;
    }
    private void stopWaiting(){
        waiting=false;layout.removeCallbacks(probeStreams);
    }
    private void waitForStreams(){
        if(waiting||finishedWaiting)return;
        waiting=true;probes=0;
        layout.postDelayed(probeStreams,300);
    }
    private void checkStreams(){
        if(!waiting||!currentVideo()||nativePlayer!=null){stopWaiting();return;}
        // The page may populate its store without changing the DOM. Force a
        // fresh read, then open the same signed note once if an inline modal
        // still has only a blob. Never put the document in the video view.
        probes++;
        if(probes==2)videoNotice("正在获取视频…",false);
        if(probes==5&&!reopenedNote&&app.current.inline&&OfficialSource.trusted(app.current.url)){
            reopenedNote=true;failedStreams.clear();
            app.reload();
        }else app.source.refresh();
        if(probes>=9){
            stopWaiting();finishedWaiting=true;
            videoNotice(failedStreams.isEmpty()?"未获取到可用的视频地址":"视频暂时无法播放",true);
        }else layout.postDelayed(probeStreams,probes<4?550:1500);
    }
    List<String> downloadCandidates(){
        LinkedHashSet<String> save=new LinkedHashSet<>();
        if(!currentVideo()||data==null||data.optBoolean("saveBlocked"))return new ArrayList<>();
        JSONArray offers=data.optJSONArray("playback");
        ArrayList<VideoSource> files=new ArrayList<>();
        for(int i=0;offers!=null&&i<offers.length()&&i<32;i++){
            JSONObject row=offers.optJSONObject(i);if(row==null)continue;
            String url=NativeImages.media(row.optString("url"));if(url.isEmpty())continue;
            VideoSource s=new VideoSource(url,row.optString("origin"),row.optString("codec"),
                    row.optInt("pixels"),row.optInt("mark"),row.optBoolean("stream"));
            if(!s.adaptive)files.add(s);
        }
        int quality=AppSettings.videoQuality(a);
        files.sort(VideoSource.order(AppSettings.videoSource(a),quality,
                VideoSource.target(quality,a.getResources().getDisplayMetrics().widthPixels,false)));
        String active=nativePlayer==null?"":nativePlayer.selectedUrl();
        for(VideoSource s:files)if(s.url.equals(active))save.add(s.url);
        for(VideoSource s:files)if(save.size()<5)save.add(s.url);
        return new ArrayList<>(save);
    }
    private void syncPlayer(JSONObject note){
        if(!currentVideo())return;
        if(!OfficialSource.trusted(note.optString("url")))return;
        JSONArray urls=note.optJSONArray("playback");
        ArrayList<VideoSource> sources=new ArrayList<>();
        for(int i=0;urls!=null&&i<urls.length()&&i<32;i++){
            JSONObject row=urls.optJSONObject(i);
            if(row==null)continue;
            String url=NativeImages.media(row.optString("url"));
            if(!url.isEmpty()&&!failedStreams.contains(url)){
                sources.add(new VideoSource(url,row.optString("origin"),row.optString("codec"),
                        row.optInt("pixels"),row.optInt("mark"),row.optBoolean("stream")));
            }
        }
        if(nativePlayer!=null){
            nativePlayer.addSources(sources);
            resumeFrameCheck();return;
        }
        if(sources.isEmpty()){waitForStreams();return;}
        stopWaiting();finishedWaiting=false;
        nativePlayer=new NotePlayer(this,playback,sources);
        app.source.eval("window.__brData?.silence()",null);
        FrameLayout view=nativePlayer.view;
        media.addView(view,media.indexOfChild(poster),frame(MATCH,MATCH,CENTER));
        view.setOnTouchListener(this::touchVideo);
        media.setBackgroundColor(Color.BLACK);
        album.setVisibility(GONE);count.setVisibility(GONE);
        expand.setVisibility(VISIBLE);videoNotice("",false);
        speedHint=speedHintLayer();
        FrameLayout.LayoutParams lp=frame(WRAP,dp(30),TOP|CENTER_HORIZONTAL);
        lp.topMargin=dp(18);media.addView(speedHint,lp);
        view.post(this::resumeFrameCheck);
    }
    void nativeSize(NotePlayer sender,double ratio){
        if(nativePlayer==sender&&Math.abs(ratio-videoRatio)>.025){videoRatio=ratio;resize();}
    }
    void nativeFrame(NotePlayer sender){
        if(nativePlayer==sender){
            endNoteLoading();hidePoster(false);videoNotice("",false);
            app.source.nativeVideo(true);
        }
    }
    void nativeFailed(NotePlayer sender){
        if(sender!=nativePlayer||disposed)return;
        failedStreams.addAll(sender.sources());
        detachPlayer();
        if(!currentVideo())return;
        if(app.current.inline&&!reopenedNote&&OfficialSource.trusted(app.current.url)){
            reopenedNote=true;failedStreams.clear();
            videoNotice("正在重新获取视频…",false);app.reload();
            waitForStreams();
        }else{
            finishedWaiting=true;
            videoNotice("视频暂时无法播放",true);
            app.source.refresh();
        }
    }
    void resumeFrameCheck(){
        if(!currentVideo()||nativePlayer==null||composer!=null||picture!=null||opening)return;
        boolean visible=nativePlayer.view.getGlobalVisibleRect(visibleVideo);
        if(visible&&visibleVideo.height()>=dp(36))nativePlayer.start();
        else if(!visible&&scroll.getScrollY()>=media.getBottom()&&!nativeFull)nativePlayer.outOfView();
    }
    private void videoNotice(String label,boolean retry){
        if(disposed||app.current.reader!=this||app.official)return;
        if(direct)directNotice(retry?label+" · 重试":label,retry?()->playerStatus.performClick():null);
        if(label.isEmpty()){
            if(playerStatus.getVisibility()!=GONE){playerStatus.setVisibility(GONE);playerStatus.setText("");}
            return;
        }
        String message=retry?label+" · 重试":label;
        if(message.contentEquals(playerStatus.getText())&&playerStatus.getVisibility()==VISIBLE)return;
        playerStatus.setText(message);playerStatus.setVisibility(VISIBLE);
        if(retry)AppLog.i("Playback",label);
        if(retry)click(playerStatus,()->{
            failedStreams.clear();finishedWaiting=false;reopenedNote=false;playback.play=true;
            detachPlayer();videoNotice("正在重新加载视频",false);app.reload();
            waitForStreams();
        });else {playerStatus.setOnClickListener(null);playerStatus.setClickable(false);}
    }
    private void detachPlayer(){
        stopWaiting();
        if(nativePlayer==null)return;
        View active=nativePlayer.view;
        active.removeCallbacks(speedPress);active.setOnTouchListener(null);
        if(speedHint!=null){speedHint.animate().cancel();media.removeView(speedHint);speedHint=null;}
        speeding=false;expand.setVisibility(direct?VISIBLE:GONE);
        if(nativeFull&&!direct)exitFull();
        nativePlayer.release();nativePlayer=null;app.source.nativeVideo(false);
        media.removeView(active);showPoster();
    }
    // Child controls handle taps and scrubbing. Long press on the right to speed up.
    private boolean touchVideo(View v,MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                pressX=e.getX();pressY=e.getY();
                if(pressX>v.getWidth()*.5f&&pressY<v.getHeight()-dp(60))v.postDelayed(speedPress,340);
                break;
            case MotionEvent.ACTION_MOVE:
                if(Math.abs(e.getX()-pressX)<=touchSlop&&Math.abs(e.getY()-pressY)<=touchSlop)break;
                // fall through
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                v.removeCallbacks(speedPress);
                if(speeding){
                    endSpeed();
                    if(nativePlayer!=null&&e.getActionMasked()==MotionEvent.ACTION_UP){
                        v.setPressed(false);return true;
                    }
                }
                break;
        }
        return false;
    }
    private View speedHintLayer(){
        LinearLayout pill=box(false);
        pill.setGravity(CENTER);
        pill.setClickable(false);pill.setFocusable(false);
        pill.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        pill.setBackground(round(0x4D000000,14));
        pad(pill,11,4,11,4);
        TextView label=line("2× 倍速播放中",12,0xCCFFFFFF,false);
        pill.addView(label,WRAP,WRAP);
        pill.setVisibility(GONE);
        return pill;
    }
    private void showSpeedHint(boolean on){
        final View hint=speedHint;if(hint==null)return;
        hint.animate().cancel();
        if(on){
            hint.setVisibility(VISIBLE);hint.setAlpha(0f);
            hint.animate().alpha(1f).setDuration(120).start();
        }else{
            hint.animate().alpha(0f).setDuration(140).withEndAction(()->{
                if(speedHint==hint){hint.setVisibility(GONE);hint.setAlpha(1f);}
            }).start();
        }
    }
    private void endSpeed(){
        if(!speeding)return;
        speeding=false;
        if(nativePlayer!=null)nativePlayer.fast(false);
        showSpeedHint(false);
    }
    void counter(){int p=currentPhoto();count.setVisibility(photos.size()>1?VISIBLE:GONE);count.setText((p+1)+" / "+photos.size());refreshLive();}
    void resize(){
        if(full!=null||nativeFull)return;
        int width=a.getResources().getDisplayMetrics().widthPixels,height=a.getResources().getDisplayMetrics().heightPixels;
        double ratio=videoRatio>0?videoRatio:card.optDouble("ratio",.82);
        int target=Math.max(dp(110),Math.min((int)(height*.57f),(int)(width/Math.max(.55,ratio))));
        if(media.getLayoutParams().height!=target){media.getLayoutParams().height=target;media.requestLayout();}
    }
    private final class FullFrame extends FrameLayout {
        final int edge=dp(30),slop=ViewConfiguration.get(getContext()).getScaledTouchSlop();
        float downX,downY,travel;boolean edgeReady,pulling;
        FullFrame(MainActivity host){super(host);}
        @Override public boolean onInterceptTouchEvent(MotionEvent e){
            if(this==media&&!nativeFull)return false;
            if(e.getPointerCount()>1){edgeReady=false;return false;}
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    downX=e.getX();downY=e.getY();pulling=false;edgeReady=downX<edge&&!zoomed()&&!album.canScrollHorizontally(-1);return false;
                case MotionEvent.ACTION_MOVE:
                    if(edgeReady&&!pulling){
                        float dx=e.getX()-downX,dy=Math.abs(e.getY()-downY);
                        if(dx>slop&&dx>1.5f*dy){edgeReady=false;pulling=true;animate().cancel();return true;}
                        if(dx< -slop||(dy>slop*2&&dx<slop))edgeReady=false;
                    }
                    return false;
                default:return false;
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(!pulling)return false;
            travel=Math.min(getWidth(),Math.max(0,e.getX()-downX));
            setTranslationX(travel);
            int act=e.getActionMasked();
            if(act==MotionEvent.ACTION_UP||act==MotionEvent.ACTION_CANCEL){
                boolean exit=act==MotionEvent.ACTION_UP&&travel>getWidth()*.23f;
                pulling=false;edgeReady=false;
                if(exit){if(direct)app.back();else exitFull();}
                else animate().translationX(0).setDuration(170).setInterpolator(EASE).start();
            }
            return true;
        }
    }
    boolean nativeFullscreen(){return nativeFull;}
    void fullscreen(){
        if(direct){leaveImmersive();return;}
        if(full!=null||nativeFull){exitFull();return;}
        if(nativePlayer!=null){
            // Resize in place to keep the decoder and surface attached.
            savedScroll=scroll.getScrollY();savedControls=controls.getVisibility();
            nativeFull=true;scroll.scrollTo(0,0);
            nav.setVisibility(GONE);details.setVisibility(GONE);controls.setVisibility(GONE);
            expand.setContentDescription("退出全屏");a.bars(true);scroll.requestLayout();
            return;
        }
        full=new FullFrame(a);full.setBackgroundColor(Color.BLACK);full.setClickable(true);
        body.removeView(media);full.addView(media,MATCH,MATCH);media.setBackgroundColor(Color.BLACK);
        app.root.addView(full,MATCH,MATCH);a.bars(true);expand.setContentDescription("退出全屏");moveIn(full,false);
    }
    private void leaveImmersive(){
        if(!direct||disposed)return;
        direct=false;nativeFull=false;
        media.animate().cancel();media.setTranslationX(0);
        layout.setBackgroundColor(paper);media.setBackgroundColor(base);
        nav.setVisibility(VISIBLE);details.setVisibility(VISIBLE);
        boolean clean=app.focusMode?AppSettings.focusCleanReading(a):AppSettings.isCleanReadingEnabled(a);
        controls.setVisibility(clean?GONE:VISIBLE);thread.setVisibility(clean?GONE:VISIBLE);
        mediaMessage.setVisibility(GONE);media.removeView(mediaMessage);
        expand.setContentDescription("全屏");a.bars(false);resize();scroll.scrollTo(0,0);
        scroll.requestLayout();resumeFrameCheck();
        if(data!=null)update(data);else app.source.refresh();
    }
    void exitFull(){
        if(direct){
            if(disposed&&nativeFull){nativeFull=false;a.bars(false);}
            return;
        }
        if(nativeFull){
            nativeFull=false;media.animate().cancel();media.setTranslationX(0);
            nav.setVisibility(VISIBLE);details.setVisibility(VISIBLE);controls.setVisibility(savedControls);
            scroll.post(()->{if(!disposed&&!nativeFull)scroll.scrollTo(0,savedScroll);});
        }else{
            if(full==null)return;
            full.removeView(media);app.root.removeView(full);full=null;
            body.addView(media,0,new LinearLayout.LayoutParams(MATCH,dp(350)));
            media.setBackgroundColor(base);
        }
        expand.setContentDescription("全屏");a.bars(false);resize();
    }
    boolean zoomed(){return zoom!=null&&zoom.state.scale>1.001f;}
    boolean back(){if(direct)return false;if(zoomed()){zoom.reset();return true;}if(full!=null||nativeFull){exitFull();return true;}return false;}
    void pause(){
        layout.removeCallbacks(autoComments);layout.removeCallbacks(commentTimeout);
        fetchingComments=false;showFooter();detachPlayer();
    }
    void release(){
        if(disposed)return;endNoteLoading();disposed=true;deferred=null;
        if(entrance!=null)entrance.cancel();
        layout.removeCallbacks(autoComments);layout.removeCallbacks(commentTimeout);loadedComments.clear();layout.removeCallbacks(pollComment);layout.removeCallbacks(sendDeadline);if(!commentTxn.isEmpty()&&submittedReply!=null&&!commentClicked)app.source.eval("location.origin===\'"+OfficialSource.ORIGIN+"\'&&window.__brData?.replyCancel("+JSONObject.quote(commentTxn)+")",null);commentTxn="";if(composer!=null)composer.dismiss();
        if(picture!=null)picture.dismiss();
        detachPlayer();
        if(preDraw!=null){ViewTreeObserver o=app.stage.getViewTreeObserver();if(o.isAlive())o.removeOnPreDrawListener(preDraw);preDraw=null;}
        exitFull();
    }
    final class Gallery extends RecyclerView.Adapter<PhotoHolder>{
        @Override public int getItemCount(){return photos.size();}
        @Override public PhotoHolder onCreateViewHolder(ViewGroup group,int t){
            FrameLayout root=new FrameLayout(a);
            root.setLayoutParams(new RecyclerView.LayoutParams(MATCH,MATCH));
            Zoom z=new Zoom();root.addView(z,new FrameLayout.LayoutParams(MATCH,MATCH));
            Live live=new Live();root.addView(live,new FrameLayout.LayoutParams(MATCH,MATCH));
            return new PhotoHolder(root,z,live);
        }
        @Override public void onBindViewHolder(PhotoHolder h,int pos){
            h.pic.reset();
            h.live.bind(pos<liveStreams.size()?liveStreams.get(pos):"");
            h.pic.setContentDescription("第 "+(pos+1)+" 张，共 "+photos.size()+(direct?" 张，轻点返回，双击缩放":" 张，轻点全屏，双击缩放"));
            app.images.load(h.pic,photos.get(pos),1800,true,false,()->{
                if(pos!=0||disposed||photoShown)return;
                photoShown=true;endNoteLoading();
                // Both images are ready in this frame. Never animate both alpha
                // channels at once, which exposed the background mid-transition.
                app.images.clear(poster);hidePoster(false);directNotice("",null);
            });
            h.live.active=pos==currentPhoto()&&zoom==null&&liveOnScreen;
            h.live.apply();
        }
        @Override public void onViewRecycled(PhotoHolder h){h.pic.reset();h.live.reset();app.images.clear(h.pic);}
    }
    final class PhotoHolder extends RecyclerView.ViewHolder {
        final Zoom pic;final Live live;
        PhotoHolder(FrameLayout root,Zoom z,Live l){super(root);pic=z;live=l;}
    }
    /** Muted, looping motion clip laid over the still image of a 动图 slide. */
    final class Live extends FrameLayout implements TextureView.SurfaceTextureListener,MediaPlayer.OnPreparedListener,MediaPlayer.OnErrorListener,MediaPlayer.OnInfoListener {
        final TextureView texture;
        MediaPlayer player;
        Surface surface;
        String url="";
        int videoWidth,videoHeight;
        boolean prepared,active,onScreen=true,visible=true,rendered;
        final Runnable reveal=()->{if(url.isEmpty()||disposed||player==null||!prepared)return;if(player.isPlaying()&&!rendered){rendered=true;apply();}};
        Live(){
            super(a);
            setClickable(false);setFocusable(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            texture=new TextureView(a);
            texture.setClickable(false);texture.setFocusable(false);
            texture.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            texture.setSurfaceTextureListener(this);
            // A TextureView only creates a SurfaceTexture while it is VISIBLE, so it
            // must never start INVISIBLE/GONE or the player would wait forever for a
            // surface that never arrives. Keep it visible and transparent until the
            // first video frame is actually rendered.
            texture.setVisibility(VISIBLE);
            texture.setAlpha(0f);
            addView(texture,new FrameLayout.LayoutParams(MATCH,MATCH,Gravity.CENTER));
            setVisibility(GONE);
        }
        void bind(String next){
            if(next==null)next="";
            if(url.equals(next))return;
            stop();
            url=next;
            if(!url.isEmpty()&&!disposed){
                setVisibility(VISIBLE);
                ensure();
            }
        }
        void reset(){stop();url="";}
        void stop(){
            releasePlayer();
            setVisibility(GONE);
        }
        void releasePlayer(){
            removeCallbacks(reveal);
            if(player!=null){
                try{player.reset();}catch(Throwable ignored){}
                try{player.release();}catch(Throwable ignored){}
                player=null;
            }
            if(surface!=null){try{surface.release();}catch(Throwable ignored){}surface=null;}
            prepared=false;rendered=false;videoWidth=videoHeight=0;
            texture.setAlpha(0f);invalidate();requestLayout();
        }
        private void ensure(){
            if(url.isEmpty()||disposed||player!=null)return;
            SurfaceTexture st=texture.getSurfaceTexture();
            if(st==null||!texture.isAvailable())return;
            try{
                surface=new Surface(st);
                MediaPlayer mp=new MediaPlayer();player=mp;
                mp.setSurface(surface);
                mp.setLooping(true);mp.setVolume(0f,0f);
                mp.setOnPreparedListener(this);mp.setOnErrorListener(this);mp.setOnInfoListener(this);
                HashMap<String,String> headers=new HashMap<>();
                headers.put("Referer",OfficialSource.ORIGIN+"/");
                headers.put("User-Agent",MainActivity.AGENT);
                mp.setDataSource(a,Uri.parse(url),headers);
                mp.prepareAsync();
            }catch(Throwable error){releasePlayer();}
        }
        @Override public void onSurfaceTextureAvailable(SurfaceTexture st,int width,int height){ensure();}
        @Override public void onSurfaceTextureSizeChanged(SurfaceTexture st,int width,int height){}
        @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture st){releasePlayer();return true;}
        @Override public void onSurfaceTextureUpdated(SurfaceTexture st){}
        @Override public void onPrepared(MediaPlayer mp){
            if(mp!=player)return;
            prepared=true;videoWidth=mp.getVideoWidth();videoHeight=mp.getVideoHeight();
            setVisibility(VISIBLE);requestLayout();apply();
        }
        @Override public boolean onError(MediaPlayer mp,int what,int extra){
            if(mp==player)releasePlayer();
            return true;
        }
        @Override public boolean onInfo(MediaPlayer mp,int what,int extra){
            if(mp==player&&what==MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START){rendered=true;apply();}
            return false;
        }
        void apply(){
            if(player==null||!prepared){texture.setAlpha(0f);return;}
            boolean play=active&&onScreen&&(visible||isShown())&&isShown()&&!disposed;
            texture.setAlpha(play&&rendered?1f:0f);
            if(play){
                if(!player.isPlaying()){try{player.start();}catch(Throwable ignored){}}
                removeCallbacks(reveal);
                // Some ROMs never deliver MEDIA_INFO_VIDEO_RENDERING_START; reveal after
                // the first frames have had time to decode while playing.
                if(!rendered)postDelayed(reveal,180);
            }else{
                removeCallbacks(reveal);
                if(player.isPlaying()){try{player.pause();}catch(Throwable ignored){}}
            }
        }
        @Override public void onVisibilityAggregated(boolean isVisible){
            super.onVisibilityAggregated(isVisible);
            if(visible!=isVisible){visible=isVisible;apply();}
        }
        @Override protected void onMeasure(int widthSpec,int heightSpec){
            int w=MeasureSpec.getMode(widthSpec)==MeasureSpec.UNSPECIFIED?0:MeasureSpec.getSize(widthSpec);
            int h=MeasureSpec.getMode(heightSpec)==MeasureSpec.UNSPECIFIED?0:MeasureSpec.getSize(heightSpec);
            int tw=w,th=h;
            if(videoWidth>0&&videoHeight>0&&w>0&&h>0){
                float scale=Math.min((float)w/videoWidth,(float)h/videoHeight);
                tw=Math.max(1,Math.round(videoWidth*scale));th=Math.max(1,Math.round(videoHeight*scale));
            }
            texture.measure(MeasureSpec.makeMeasureSpec(Math.max(0,tw),MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(Math.max(0,th),MeasureSpec.EXACTLY));
            setMeasuredDimension(w,h);
        }
        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
            int w=r-l,h=b-t,tw=Math.min(w,texture.getMeasuredWidth()),th=Math.min(h,texture.getMeasuredHeight());
            int left=(w-tw)/2,top=(h-th)/2;
            texture.layout(left,top,left+tw,top+th);
        }
    }
    final class Zoom extends ImageView {
        final GestureDetector gestures;
        final PhotoTransform state=new PhotoTransform();
        private ValueAnimator motion;
        private float lastX,lastY,span;
        private boolean multiple;
        Zoom(){this(null);}
        Zoom(Runnable onTap){
            super(NativeReader.this.a);
            setLayoutParams(new RecyclerView.LayoutParams(MATCH,MATCH));setScaleType(ScaleType.FIT_CENTER);
            setContentDescription("图片，轻点全屏，双击或双指缩放");
            gestures=new GestureDetector(a,new GestureDetector.SimpleOnGestureListener(){
                @Override public boolean onDown(MotionEvent e){return true;}
                @Override public boolean onSingleTapConfirmed(MotionEvent e){
                    if(disposed||!isAttachedToWindow()||multiple)return false;
                    if(onTap!=null)onTap.run();else if(app.current.reader==NativeReader.this)fullscreen();
                    return true;
                }
                @Override public boolean onDoubleTap(MotionEvent e){
                    float x=e.getX(),y=e.getY();
                    float end=state.scale>1.01f?1:2.35f;
                    motion=ValueAnimator.ofFloat(state.scale,end);
                    motion.setDuration(200);motion.setInterpolator(EASE);
                    motion.addUpdateListener(anim->change(x,y,x,y,(float)anim.getAnimatedValue()));
                    motion.start();return true;
                }
            });
            gestures.setIsLongpressEnabled(false);
        }
        @Override protected void onDraw(Canvas c){
            if(state.scale<=1){super.onDraw(c);return;}
            int save=c.save();
            c.translate(state.tx,state.ty);c.scale(state.scale,state.scale,getWidth()*.5f,getHeight()*.5f);
            super.onDraw(c);c.restoreToCount(save);
        }
        private void fit(){
            Drawable d=getDrawable();
            if(d!=null)state.fit(getWidth(),getHeight(),d.getIntrinsicWidth(),d.getIntrinsicHeight());
        }
        @Override protected void onSizeChanged(int w,int h,int ow,int oh){super.onSizeChanged(w,h,ow,oh);fit();}
        private void change(float fromX,float fromY,float x,float y,float next){
            if(getDrawable()==null)return;
            fit();state.move(fromX,fromY,x,y,next);
            boolean wasZoomed=zoom!=null;
            if(state.scale>1)zoom=this;else if(zoom==this)zoom=null;
            if(wasZoomed!=(zoom!=null))refreshLive();
            invalidate();
        }
        private void stopMotion(){if(motion!=null){motion.cancel();motion=null;}}
        void reset(){stopMotion();boolean was=zoom==this;if(was)zoom=null;state.reset();multiple=false;invalidate();if(was)refreshLive();}
        private void capture(){
            ViewParent parent=getParent();
            if(parent!=null)parent.requestDisallowInterceptTouchEvent(true);
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            int action=e.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){
                stopMotion();multiple=false;span=0;
                lastX=e.getX();lastY=e.getY();
                if(state.scale>1)capture();
            }
            if(action==MotionEvent.ACTION_POINTER_DOWN){
                stopMotion();multiple=true;capture();
                if(e.getPointerCount()==2)album.stopScroll();
            }
            if(e.getPointerCount()>=2||multiple||state.scale>1)capture();
            gestures.onTouchEvent(e);
            if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_UP){span=0;return true;}
            // Rebase after lifting either finger, including a transition from pinch to pan.
            int lifted=action==MotionEvent.ACTION_POINTER_UP?e.getActionIndex():-1;
            int first=lifted==0?1:0,second=first+1;
            if(second==lifted)second++;
            if(first>=e.getPointerCount())return true;
            float x=e.getX(first),y=e.getY(first),distance=0;
            if(second<e.getPointerCount()){
                float x2=e.getX(second),y2=e.getY(second);
                distance=(float)Math.hypot(x2-x,y2-y);
                x=(x+x2)*.5f;y=(y+y2)*.5f;
            }
            if(action==MotionEvent.ACTION_MOVE){
                if(distance>1&&span>1)change(lastX,lastY,x,y,state.scale*distance/span);
                else if(state.scale>1&&span==0&&(motion==null||!motion.isRunning()))change(lastX,lastY,x,y,state.scale);
            }
            lastX=x;lastY=y;span=distance;
            return true;
        }
    }
}

