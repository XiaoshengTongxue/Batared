package com.codex.xhsweb;

import android.app.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.webkit.CookieManager;
import android.widget.*;
import androidx.recyclerview.widget.*;
import org.json.*;
import java.util.*;
import static android.view.Gravity.*;
import static android.view.View.*;
import static com.codex.xhsweb.OfficialSource.*;

/** Owns native top-level destinations and a separate drill-down stack. */
final class NativeApp extends NativeUi {
    final FrameLayout root,canvas;
    final SwipeLayer webLayer;
    GlassScene chatGlassScene(){return webLayer;}
    final NativeStage stage;
    final boolean focusMode;
    final OfficialSource feedSource;
    OfficialSource source,secondary,inboxSource,mineSource;
    private final Runnable discardMine=this::trimProfile;
    void trimProfile(){
        if(mineSource!=null&&mineSource!=source){
            mineSource.release();mineSource=null;
        }
    }
    void clearPrivatePages(){clearPrivatePages(true);}
    private void clearPrivatePages(boolean explicitAccountChange){
        cancelChatCommand();
        identity.clear();accountUrl="";mineCache.clear();thumbs.clear();
        // Explicit account/session changes still discard all private UI.
        // A transient ready/guest signal from the currently loaded official
        // document follows 295: don't discard the just received home cards.
        if(explicitAccountChange)images.evictCache();
        main.removeCallbacks(warmInbox);warming=false;
        if(current!=null)current.forgetAlerts();
        for(Page stacked:stack)stacked.forgetAlerts();
        Page hp=pages.get("home");if(hp!=null){
            if(explicitAccountChange){hp.clear();hp.resetPull();hp.complete=false;hp.replace=false;hp.removeHint();}
            hp.homeSeenKeys.clear();
        }
        Page dp=pages.get("discover");if(dp!=null){dp.clear();dp.complete=false;dp.replace=false;dp.removeHint();dp.channel="";}
        Page p=pages.get("mine");
        if(p!=null){
            p.clear();p.clearProfile();p.section="";p.url="";p.replace=false;p.complete=false;
            p.renderOptions(p.personalTabs,0);p.removeHint();
        }
        if(mineSource!=null)mineSource.invalidate();
        trimProfile();
        if(inboxSource!=null){
            if(inboxSource!=source){inboxSource.release();inboxSource=null;}
            else{inboxSource.invalidate();inboxSource.navigate(ORIGIN+"/chat");if(chatTab)chatProgress();}
        }
    }
    final MineCache mineCache;
    final StartupIdentity identity;
    final StartThumbs thumbs;
    void localSessionChanged(){
        String old=identity.fingerprint,slot=identity.slot;
        identity.refresh();
        if(!old.equals(identity.fingerprint)||!slot.equals(identity.slot))clearPrivatePages();
    }
    private boolean warming;
    private final Runnable warmInbox=this::preloadInbox;
    private boolean mayWarm(){
        return !focusMode&&!closed&&!official&&!background&&!chatTab&&current!=null&&current.key.equals("home")&&current.complete
            &&!current.blocked&&keys.contains("chat")&&!accountUrl.isEmpty()&&!mineCache.owner().isEmpty()&&inboxSource==null
            &&!a.getSystemService(ActivityManager.class).isLowRamDevice();
    }
    private void preloadInbox(){
        warming=false;if(!mayWarm())return;
        // Avoid constructing another WebView while the list is still handling a gesture.
        if(current.list!=null&&current.list.getScrollState()!=RecyclerView.SCROLL_STATE_IDLE){maybeWarm();return;}
        // Dedicated, initially invisible WebView. Never copy conversation text to disk.
        inbox().navigate(ORIGIN+"/chat");
    }
    private void maybeWarm(){
        if(!warming&&mayWarm()){warming=true;main.postDelayed(warmInbox,900);}
    }
    private String profileScope(String user){
        if(!trusted(user))return "";String id=Uri.parse(user).getLastPathSegment();
        String slot=AccountStore.getCurrentId(a);
        if(id==null||!id.matches("[A-Za-z0-9_-]{1,100}")||slot==null||slot.isEmpty()||!slot.equals(AccountStore.getAppliedId(a)))return "";
        return slot+"|"+id;
    }
    private ImageView roomExit;
    boolean signingIn,room;
    private int loginTicket;
    ProgressBar roomLoading;
    View roomCover;
    final NativeImages images=new NativeImages();
    final ShellHeader header;
    final ShellTabs tabs;
    private final TabRetap tabTap=new TabRetap();
    private static final int REFRESH_TAB_ACTION=View.generateViewId();
    final LinkedHashMap<String,Page> pages=new LinkedHashMap<>();
    final ArrayDeque<Page> stack=new ArrayDeque<>();
    final ArrayList<String> keys=new ArrayList<>();
    String accountUrl="",config="";
    int tabHeight;
    int tabsStyle=AppSettings.BOTTOM_BAR_STYLE_CLASSIC;
    boolean tabsFloating;
    boolean topFloating;
    int topBarBlur=AppSettings.DEFAULT_TOP_BAR_BLUR;
    int topBarTransparency=AppSettings.DEFAULT_TOP_BAR_TRANSPARENCY;
    boolean tabsRaised=true;
    // Window insets for the edge-to-edge window: top = status bar / cutout, bottom = gesture bar.
    int insetTop,insetBottom,rawTop,rawBottom;
    boolean barsHidden;
    int tabsReserve(){return tabHeight+(tabsFloating?dp(12):0)+insetBottom;}
    private String rowArg(JSONObject item){return rowArg(item,false);}
    private String rowArg(JSONObject item,boolean grid){
        return "{\"id\":"+JSONObject.quote(item.optString("id"))+",\"key\":"+JSONObject.quote(item.optString("key"))+",\"name\":"+JSONObject.quote(grid?"":item.optString("contact"))+",\"grid\":"+grid+"}";
    }
    Page current;
    View webBar,chatCover;
    boolean official,closed,background,chatTab;
    private final Handler main=new Handler(Looper.getMainLooper());
    final int[] symbols={R.drawable.n_heart,R.drawable.shell_me,R.drawable.shell_message};
    final String[] category={"赞和收藏","新增关注","评论和@"};
    NativeApp(MainActivity activity,boolean dark,int color){
        super(activity,dark,color);focusMode=AppSettings.focusMode(activity);mineCache=new MineCache(activity);identity=new StartupIdentity(activity);
        // No persisted homepage note/thumbnail or account bootstrap. The active
        // document confirms identity just as the old homepage did.
        thumbs=new StartThumbs(activity);identity.clear();
        topFloating=AppSettings.isTopBarFloating(activity);
        topBarBlur=AppSettings.getTopBarBlur(activity);
        topBarTransparency=AppSettings.getTopBarTransparency(activity);
        barsHidden=activity.barsHidden();
        root=new FrameLayout(a);root.setBackgroundColor(paper);
        root.setOnApplyWindowInsetsListener((v,in)->{
            int t,b;boolean keyboard;
            if(Build.VERSION.SDK_INT>=30){
                t=in.getInsets(WindowInsets.Type.statusBars()|WindowInsets.Type.displayCutout()).top;
                b=in.getInsets(WindowInsets.Type.navigationBars()|WindowInsets.Type.displayCutout()).bottom;
                keyboard=in.isVisible(WindowInsets.Type.ime());
            }else{
                t=in.getSystemWindowInsetTop();
                if(Build.VERSION.SDK_INT>=28){DisplayCutout dc=in.getDisplayCutout();if(dc!=null)t=Math.max(t,dc.getSafeInsetTop());}
                int stable=in.getStableInsetBottom();
                keyboard=in.getSystemWindowInsetBottom()>stable+dp(72);
                // Legacy adjustResize reports a combined bottom inset while typing.
                // The keyboard must never be interpreted as the navigation/gesture bar.
                b=Build.VERSION.SDK_INT>=29?(keyboard?stable:in.getSystemWindowInsetBottom()):0;
            }
            systemInsets(t,b);
            setImeVisibility(keyboard);
            if(chatTab&&!official)sizeChat(true);
            return Build.VERSION.SDK_INT>=30?WindowInsets.CONSUMED:in.consumeSystemWindowInsets();
        });
        // The message document may use the whole window under a floating native tab bar.
        // Never let that bar obscure the keyboard or an active text composer.
        // Keep the document attached for viewport and lazy loading, but exclude its pixels
        // from Android composition unless the user has opened the official view.
        webLayer=new SwipeLayer(a);webLayer.setAlpha(0f);root.addView(webLayer,MATCH,MATCH);
        source=feedSource=new OfficialSource(a,webLayer);watchProfile(source);
        // After an explicit focused search, the one attached document is the secondary
        // search source. No independent feed WebView is kept alive without a home tab.
        if(focusMode)secondary=source;
        canvas=new FrameLayout(a);canvas.setBackgroundColor(paper);root.addView(canvas,MATCH,MATCH);
        stage=new NativeStage(this);stage.setBackgroundColor(paper);canvas.addView(stage,MATCH,MATCH);
        header=new ShellHeader(a,this::search,this::toggleColumns,this::openSite,()->{
            Page p=pages.get("home");
            if(p!=null&&p==current&&!p.blocked){p.resetFiltering();top();}
        });header.colors(dark,color);
        tabs=new ShellTabs(a);tabs.setBackgroundColor(paper);tabs.setElevation(dp(4));
        tabs.setOnDragPick(i->{if(i>=0&&i<keys.size())onBottomTap(keys.get(i));});
        // The bottom chrome is a permanent sibling of both content layers. No detach/reparent
        // during tab changes: that used to cancel capsule motion and drop its live scene.
        root.addView(tabs,frame(MATCH,dp(62),BOTTOM));
    }
    void start(){if(focusMode){a.backToFocusSearch();return;}configureTabs();configureTopBars();home();}
    void startFocusSearch(String term){
        if(!focusMode||current!=null)return;
        tabs.setVisibility(GONE);search(term);
    }
    private boolean focusDestination(Page page){
        return !focusMode||!page.primary&&(page.key.equals("results")||page.key.equals("author")||page.key.equals("detail"));
    }
    private void systemInsets(int top,int bottom){
        rawTop=top;rawBottom=bottom;
        applyInsets(barsHidden?0:top,barsHidden?0:bottom);
    }
    /** Reading fullscreen hides both system bars: content may then use the whole screen. */
    void setBarsHidden(boolean hidden){
        if(barsHidden==hidden)return;
        barsHidden=hidden;
        applyInsets(hidden?0:rawTop,hidden?0:rawBottom);
    }
    private void applyInsets(int top,int bottom){
        if(top==insetTop&&bottom==insetBottom)return;
        insetTop=top;insetBottom=bottom;
        layoutTabs();if(chatTab&&!official)sizeChat(true);
        for(Page p:pages.values())p.insetChanged();
        for(Page p:stack)p.insetChanged();
        if(current!=null)current.insetChanged();
        webInsets();
    }
    /** Re-read the floating top bar setting and apply it to every page's bar. */
    void configureTopBars(){
        topFloating=AppSettings.isTopBarFloating(a);
        topBarBlur=AppSettings.getTopBarBlur(a);
        topBarTransparency=AppSettings.getTopBarTransparency(a);
        for(Page p:pages.values())p.applyTopBarStyle();
        for(Page p:stack)p.applyTopBarStyle();
        if(current!=null)current.applyTopBarStyle();
    }
    void clearCaches(){
        clearPrivatePages();
        Page hp=pages.get("home");if(hp!=null)hp.homeSeenKeys.clear();
        images.evictCache();
        // WebView's HTTP resource cache is shared across this process.
        feedSource.web.clearCache(true);
    }
    void toggleColumns(){
        ActionPanel.choices(a,"首页列数","双指捏合增加一列，向外张开减少一列",
            AppSettings.HOME_LAYOUTS,AppSettings.homeColumns(a)-1,index->setColumns(index+1));
    }
    void setColumns(int count){
        Page home=pages.get("home");
        if(home==null||count<1||count>3||home.spans()==count)return;
        AppSettings.homeColumns(a,count);
        home.applyColumns();Haptics.play(a,Haptics.TAP);
        // Column changes are visible immediately; no redundant toast.
    }
    void configureTabs(){
        if(focusMode){tabs.setVisibility(GONE);return;}
        int style=AppSettings.getBottomBarStyle(a);
        int blur=AppSettings.getBottomBarBlur(a), transparency=AppSettings.getBottomBarTransparency(a);
        int selectedBlur=AppSettings.getBottomBarSelectedBlur(a), selectedTransparency=AppSettings.getBottomBarSelectedTransparency(a);
        tabs.colors(dark,paper,soft,accent);
        String setting=AppSettings.getVisibleBottomBarTabs(a)+"/"+AppSettings.getBottomBarHeight(a)+"/"+style+"/"+blur+"/"+transparency+"/"+selectedBlur+"/"+selectedTransparency;
        if(setting.equals(config))return;
        tabTap.reset();config=setting;keys.clear();markedTab=-1;tabs.removeAllViews();tabHeight=dp(AppSettings.getBottomBarHeight(a));
        tabsStyle=style;tabsFloating=style==AppSettings.BOTTOM_BAR_STYLE_FLOATING;
        tabs.setGlass(blur,transparency,selectedBlur,selectedTransparency);tabs.setStyle(style);
        addTab("home","首页",R.drawable.shell_home);
        for(String key:AppSettings.getVisibleBottomBarTabs(a).split(",")){
            if(key.equals("DISCOVER"))addTab("discover","发现",R.drawable.n_discover);
            if(key.equals("LIVE"))addTab("live","直播",R.drawable.ic_nav_live);
            if(key.equals("PUBLISH"))addTab("ai","点点",R.drawable.ic_nav_ai);
            if(key.equals("MESSAGES"))addTab("chat","消息",R.drawable.shell_message);
        }
        addTab("mine","我的",R.drawable.shell_me);
        layoutTabs();
        for(Page p:pages.values())p.insetChanged();
        if(current!=null){if(stack.isEmpty()&&!keys.contains(current.key))home();else mark();}
        if(chatTab){sizeChat(true);bottom(true);}
    }
    /** Bottom bar frame: full-bleed styles extend their paper background behind the gesture bar. */
    private void layoutTabs(){
        if(tabHeight<=0)return;
        FrameLayout.LayoutParams barLp=(FrameLayout.LayoutParams)tabs.getLayoutParams();
        if(barLp==null)return;
        // Classic bars sit flush on the window bottom and grow by the gesture-bar inset, so the
        // page never shows through underneath them; only the floating pill keeps a margin.
        int side=tabsFloating?dp(14):0;
        int margin=tabsFloating?dp(12)+insetBottom:0;
        int height=tabsFloating?tabHeight:tabHeight+insetBottom;
        int bottom=tabsFloating?0:insetBottom;
        if(barLp.height!=height||barLp.leftMargin!=side||barLp.rightMargin!=side||barLp.bottomMargin!=margin||tabs.getPaddingBottom()!=bottom){
            barLp.height=height;barLp.leftMargin=side;barLp.rightMargin=side;barLp.bottomMargin=margin;
            tabs.setLayoutParams(barLp);
            tabs.setPadding(0,0,0,bottom);
        }
    }
    void addTab(String key,String name,int res){
        final boolean capsule=tabsStyle!=AppSettings.BOTTOM_BAR_STYLE_CLASSIC;
        keys.add(key);LinearLayout cell=box(!capsule);cell.setGravity(CENTER);cell.setContentDescription(name);cell.setTag(key);cell.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        ImageView icon=icon(res,muted,0);cell.addView(icon,dp(23),dp(23));
        final TextView label=line(name,capsule?14:11,muted,false);if(!capsule)pad(label,0,3,0,0);cell.addView(label,WRAP,WRAP);
        if(capsule){
            // 2.4.1: icon and label sit side by side while the tab is wide enough,
            // and stack vertically on narrow screens or with enlarged system fonts.
            final int[] mode={-1};
            cell.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
                int width=r-l;if(width<=0||(width==or-ol&&b-t==ob-ot))return;
                boolean compact=width<dp(96)||a.getResources().getConfiguration().fontScale>1.2f;
                int next=compact?0:1;if(mode[0]==next)return;mode[0]=next;
                cell.setOrientation(compact?1:0);
                label.setTextSize(compact?10:14);
                label.setPadding(compact?0:dp(5),compact?dp(3):0,0,0);
            });
        }
        if(capsule){
            // Capsule / floating tabs: no ripple at all. A light press dims the cell;
            // on release the selected capsule glides over from the old tab to the new one.
            cell.setForeground(null);
            cell.setOnTouchListener((v,e)->{
                int action=e.getActionMasked();
                if(action==MotionEvent.ACTION_DOWN){v.animate().cancel();v.animate().alpha(.62f).setDuration(90).start();}
                else if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){v.animate().cancel();v.animate().alpha(1f).setDuration(140).start();}
                return false;
            });
            cell.setOnClickListener(v->onBottomTap(key));
        } else click(cell,()->onBottomTap(key));
        cell.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View v,android.view.accessibility.AccessibilityNodeInfo node){
                super.onInitializeAccessibilityNodeInfo(v,node);
                if(current!=null&&current.key.equals(key)&&stack.isEmpty())node.addAction(
                    new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(REFRESH_TAB_ACTION,"刷新当前栏目"));
            }
            @Override public boolean performAccessibilityAction(View v,int action,Bundle args){
                if(action==REFRESH_TAB_ACTION&&isCurrentTab(key)){tabTap.reset();refreshSelectedTab();return true;}
                return super.performAccessibilityAction(v,action,args);
            }
        });
        if(key.equals("mine"))cell.setOnLongClickListener(v->{tabTap.reset();a.openSettings();return true;});
        tabs.addView(cell,lp(0,MATCH,1));
    }
    private boolean isCurrentTab(String key){
        return !closed&&!official&&!background&&current!=null&&current.primary&&stack.isEmpty()&&current.key.equals(key);
    }
    private void onBottomTap(String key){
        if(closed||official||background||!stack.isEmpty())return;
        long window=ViewConfiguration.getDoubleTapTimeout();
        TabRetap.Result intent=tabTap.tap(key,isCurrentTab(key),SystemClock.uptimeMillis(),window);
        if(intent==TabRetap.Result.SWITCH){Haptics.play(a,Haptics.TAP);switchTab(key);return;}
        if(intent==TabRetap.Result.REFRESH){refreshSelectedTab();return;}
        final int ticket=tabTap.revision();
        main.postDelayed(()->{
            if(!tabTap.takeSingle(ticket)||!isCurrentTab(key))return;
            Haptics.play(a,Haptics.TAP);if(chatTab)bottom(true);else top();
        },window+1);
    }
    private void refreshSelectedTab(){
        Page p=current;if(p==null||!isCurrentTab(p.key))return;
        if(chatTab){refreshChatTab();return;}
        if(p.refreshing||p.sending)return;
        if(p.pullHint!=null){
            p.finishMore();p.beginPull(); // Home uses the same seen-key/fresh document pipeline as the pull gesture.
        }else{
            // Optional assistant tab has no pull surface. Its native draft stays intact.
            long now=SystemClock.elapsedRealtime();
            if(now<p.nextTabReload&&!p.complete)return;
            p.nextTabReload=now+15500;Haptics.play(a,Haptics.TAP);reload();
        }
    }
    void mark(){
        if(focusMode||!stack.isEmpty()){tabs.setVisibility(GONE);a.syncGlassDemand();return;}
        applyTabVisibility();bottom(!current.hideTabs);int pos=keys.indexOf(current.key);
        boolean capsule=tabsStyle!=AppSettings.BOTTOM_BAR_STYLE_CLASSIC;
        boolean changed=pos!=markedTab;markedTab=pos;
        for(int i=0;i<tabs.getChildCount();i++){
            LinearLayout v=(LinearLayout)tabs.getChildAt(i);boolean sel=i==pos;v.setSelected(sel);
            // 3.0.42: 胶囊 / 悬浮底栏的未选中图标文字用墨色（更清晰），经典下划线保持灰色。
            int idle=tabsStyle==AppSettings.BOTTOM_BAR_STYLE_CLASSIC?muted:ink;
            ImageView glyph=(ImageView)v.getChildAt(0);glyph.setColorFilter(sel?accent:idle);
            TextView l=(TextView)v.getChildAt(1);l.setTextColor(sel?accent:idle);l.setTypeface(sel?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
            if(sel){
                if(capsule){
                    // 2.4.1: the selected icon pops in with a small overshoot.
                    if(changed){glyph.setScaleX(.76f);glyph.setScaleY(.76f);glyph.animate().scaleX(1).scaleY(1).setDuration(310).setInterpolator(new android.view.animation.OvershootInterpolator(1.8f)).start();}
                }else if(changed){
                    v.setScaleX(.9f);v.setScaleY(.9f);v.animate().scaleX(1).scaleY(1).setDuration(240).setInterpolator(EASE).start();
                }
            }
        }
        tabs.select(pos,capsule?soft:accent,true);
        tabs.refreshBackdrop();
    }
    private int markedTab=-1;
    // Bar hide / show: a gentle ease-in-out, slightly slower than the page transitions.
    private static final android.view.animation.PathInterpolator BAR_EASE=new android.view.animation.PathInterpolator(.4f,0f,.2f,1f);
    private static final long BAR_HIDE_MS=250, BAR_SHOW_MS=290;
    void bottom(boolean show){
        if(focusMode)return;
        if(current!=null&&current.primary){current.hideTabs=!show;current.slideTop(show);}
        float dest=show?0:tabsReserve()+dp(8);
        if(tabsRaised==show)return;
        tabsRaised=show;
        if(imeUp){tabs.animate().cancel();tabs.setTranslationY(dest);return;}
        long ms=show?BAR_SHOW_MS:BAR_HIDE_MS;
        tabs.animate().translationY(dest).setInterpolator(BAR_EASE).setDuration(ms)
                .setUpdateListener(animation->tabs.refreshBackdrop()).start();
    }
    void home(){switchTab("home");}
    void switchTab(String key){
        if(focusMode)return;
        if(key.equals("chat")){openChatTab();return;}
        if(chatTab)endChatTab();
        if(current!=null&&current.key.equals(key)&&stack.isEmpty()){if(current.items.isEmpty()&&!current.complete)reload();else top();return;}
        Page p=pages.get(key);
        if(p==null){
            switch(key){
                case "home":p=new Page(key,"feed","首页",HOME,true);break;
                case "discover":p=new Page(key,"feed","发现",HOME,true);break;
                case "live":p=new Page(key,"live","直播",ORIGIN+"/livelist",true);break;
                case "ai":p=new Page(key,"ai","点点",ORIGIN+"/ai_chat",true);break;
                default:p=new Page(key,"profile","我的",accountUrl,true);
            }
            pages.put(key,p);
        }
        boolean uncached=p.key.equals("discover")||p.key.equals("mine");
        if(uncached){p.clear();p.removeHint();p.complete=false;p.replace=true;if(p.key.equals("mine"))p.clearProfile();}
        display(p,false);connect(p,uncached);
    }
    void display(Page p,boolean push){
        tabTap.reset();Page prev=current;
        if(prev!=null){
            prev.stop();hideKeys(prev.view);
            prev.view.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            if(push)stack.push(prev);
        }
        header.closeSearch();
        // Keep the origin list attached. Detaching a staggered grid invalidates its span offsets.
        current=p;
        p.feedDocument=p.reader==null?p.key.equals("home"):prev!=null&&prev.feedDocument;
        p.mineDocument=p.reader==null?p.key.equals("mine"):prev!=null&&prev.mineDocument;
        activateSource(p);
        if(p.view.getParent()==null)stage.addView(p.view,MATCH,MATCH);
        else p.view.bringToFront();
        p.view.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        p.view.setVisibility(VISIBLE);mark();
        if(prev!=null){
            if(p.reader!=null&&p.reader.direct){
                a.bars(true);prev.view.setVisibility(INVISIBLE);p.view.setAlpha(1f);
            }else if(p.reader!=null&&p.reader.origin!=null){
                p.reader.enter(p.view,()->{if(current==p&&!stage.drag)prev.view.setVisibility(INVISIBLE);});
            }else if(p.key.equals("chat")){
                // Keep the actual outgoing page behind the incoming inbox for the transition.
                // The inbox, not this empty routing placeholder, supplies the new scene.
                p.view.setVisibility(INVISIBLE);
            }else{
                prev.view.setVisibility(INVISIBLE);moveIn(p.view,push);
            }
        }
    }
    // The recommendation document never goes through a Discover category switch.
    // Keep chat independent so that navigation elsewhere doesn't discard a thread.
    private OfficialSource inbox(){
        if(inboxSource==null){
            inboxSource=new OfficialSource(a,webLayer);watchProfile(inboxSource);
            inboxSource.inboxMode(url->{
                AppLog.i("Chat","inboxProfile url="+url+" chatTab="+chatTab+" sourceOk="+(source==inboxSource)+" cur="+(current==null?"null":current.key));
                if(!chatTab||closed||official||source!=inboxSource)return;
                endChatTab();profile(url);
            },()->{if(chatTab&&!official&&source==inboxSource)chatProgress();},url->{
                // A note card in chat opens its own native note page; the inbox keeps
                // its conversation document so returning to 消息 shows the same thread.
                AppLog.i("Chat","inboxNote url="+url+" chatTab="+chatTab+" sourceOk="+(source==inboxSource)+" cur="+(current==null?"null":current.key));
                if(!chatTab||closed||official||source!=inboxSource)return;
                openLink(url);
            });
        }
        return inboxSource;
    }
    private void watchProfile(OfficialSource s){
        s.onProfileNav(url->{
            if(closed||official||background||chatTab||source!=s)return false;
            // Only a visible profile page owns profile links. Never let a hidden
            // supporting WebView (note reader, chat, etc.) push an author page.
            if(current==null||!"profile".equals(current.kind))return false;
            main.post(()->{if(!closed&&!official&&!background&&!chatTab&&source==s&&current!=null&&"profile".equals(current.kind))profileFromPage(url);});
            return true;
        });
    }
    private void profileFromPage(String url){
        if(official||closed||background||!trusted(url)||!Uri.parse(url).getPath().matches("/user/profile/[^/]+/?"))return;
        // Push first: the old sheet then ignores its own dismiss callback because
        // the page beneath it is no longer the current one.
        profile(url);
        NativeRelations.dismissActive();
    }
    void activateSource(Page p){
        OfficialSource target;
        // Search uses the same dedicated source in normal and focus mode; the recommendation source
        // remains inactive and never navigates to HOME in focus mode.
        if(p.feedDocument)target=feedSource;
        else if(p.key.equals("chat"))target=inbox();
        else if(p.mineDocument&&!a.getSystemService(ActivityManager.class).isLowRamDevice()){
            main.removeCallbacks(discardMine);
            if(mineSource==null){mineSource=new OfficialSource(a,webLayer);watchProfile(mineSource);}
            target=mineSource;
        }
        else{
            if(secondary==null){secondary=new OfficialSource(a,webLayer);watchProfile(secondary);}
            target=secondary;
        }
        if(source==target){if(focusMode)source.activate();return;}
        if(source==mineSource)main.postDelayed(discardMine,120000);
        source.standby();source=target;source.activate();
    }
    void push(Page p){if(!focusDestination(p))return;AppLog.i("Nav","push "+p.key+" prev="+(current==null?"null":current.key));display(p,true);connect(p,false);}
    void connect(Page p,boolean force){
        if(closed||p!=current||!focusDestination(p))return;
        if(p.key.equals("mine"))p.url=accountUrl;
        p.checkMinimum();
        if(p.reader!=null&&p.url.isEmpty()){p.reader.problem("请重新打开这篇笔记",false);return;}
        if(p.url.isEmpty()){
            p.waitData();
            source.bind("feed",data->{
                if(current!=p||official||closed)return;
                if(data==null||data.has("loadError")||data.optBoolean("adapterError")){
                    p.sourceProblem(data==null?"empty":data.optString("loadError","empty"),data==null?0:data.optInt("errorCode"));return;
                }
                remember(data);
                if(!accountUrl.isEmpty()){connect(p,false);return;}
                if(data.optBoolean("guest")||data.optBoolean("blocked")||data.optBoolean("verify")){
                    p.blocked=true;p.gate(data.optBoolean("verify"));
                }
            });
            if(!source.matches(HOME)||force)source.navigate(HOME);
            return;
        }
        if(!trusted(p.url)){p.status("暂时无法打开","没有可用的官方链接","返回",this::back);return;}
        if(!force&&p.key.equals("mine")&&p.complete&&!p.replace&&!p.blocked&&source.ready()&&source.matches(p.url)){
            source.bind(p.kind,data->{if(current==p)p.accept(data);});return;
        }
        p.waitData();
        bindPage(p,force);
    }
    private void bindPage(Page p,boolean force){
        if(closed||current!=p)return;
        if(force&&p.kind.equals("search"))p.url=searchUrl(p.title);
        if(p.kind.equals("search")&&(force||!source.matches(p.url))){
            // Rebind only after navigate() invalidates the previous document.
            // A queued old diagnostic or a stale snapshot must not replace the
            // brand loader for this explicit query.
            p.inline=false;p.searchAlternate="/search_result".equals(Uri.parse(p.url).getPath());
            p.searchDomAttempted=p.searchDomPending=false;p.searchRouteKnown=false;
            if(SearchFilters.active(p.filters)){
                p.resetSearch();p.replace=true;p.clear();
                p.renderOptions(p.searchLabels(),p.section.equals("用户")?1:0);
            }
            source.bind("search",null);source.navigate(p.url);
            source.bind("search",data->{if(current==p)p.accept(data);});
            return;
        }
        source.bind(p.kind,data->{if(current==p)p.accept(data);});
        if(force||!source.matches(p.url)){
            p.inline=false;
            if(force&&(p.refreshing||p.key.equals("home"))&&p.reader==null)source.reloadFeed(p.url);
            else source.navigate(p.url);
        }
    }
    void remember(JSONObject d){
        String u=d.optString("user");
        boolean gate=d.optBoolean("guest")||d.optBoolean("blocked")||d.optBoolean("verify");
        if(gate){
            if(d.optBoolean("ready")&&(!accountUrl.isEmpty()||!mineCache.owner().isEmpty())){
                accountUrl="";clearPrivatePages(false);
            }
            return;
        }
        if(trusted(u)&&Uri.parse(u).getPath().matches("/user/profile/[^/]+/?")){
            String scope=profileScope(u);
            if(!accountUrl.isEmpty()&&!Uri.parse(accountUrl).getPath().replaceAll("/$","").equals(Uri.parse(u).getPath().replaceAll("/$","")))clearPrivatePages();
            accountUrl=u;
            if(d.optBoolean("ready")&&!scope.isEmpty()){
                identity.confirm(Uri.parse(u).getLastPathSegment());mineCache.identify(scope);maybeWarm();
            }
        }
    }
    void top(){if(current!=null&&current.list!=null){current.list.scrollToPosition(0);bottom(true);}}
    void reload(){if(current==null)return;
        if(chatTab){refreshChatTab();return;}
        if(current.kind.equals("conversation")){current.waitData();source.refresh();return;}
        current.extraPages=0;current.resetSearch();current.replace=true;current.requested=false;current.loadingMore=false;connect(current,true);}
    String searchUrl(String term){return searchUrl(term,false);}
    String searchUrl(String term,boolean alternate){return Uri.parse(ORIGIN+(alternate?"/search_result":"/search_result_ai")).buildUpon().appendQueryParameter("keyword",term).appendQueryParameter("source","web_search_result_notes").build().toString();}
    void search(String query){String term=query.trim();if(!term.isEmpty()){
        if(focusMode)a.updateFocusTerm(term);
        push(new Page("results","search",term,searchUrl(term),false));
    }}
    void editSearch(String query){
        ActionPanel panel=new ActionPanel(a,"搜索笔记或用户","");
        EditText input=panel.field("输入关键词",query,InputType.TYPE_CLASS_TEXT);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        Dialog dialog=panel.dialog;
        Runnable submit=()->{
            String term=input.getText().toString().trim();if(term.isEmpty())return;
            dialog.dismiss();if(term.equals(query)){if(focusMode)a.updateFocusTerm(term);reload();return;}
            if(focusMode)a.updateFocusTerm(term);
            Page old=current;old.dispose();stage.removeView(old.view);current=null;
            Page results=new Page("results","search",term,searchUrl(term),false);display(results,false);connect(results,false);
        };
        input.setOnEditorActionListener((v,action,event)->{
            if(event!=null){
                if(event.getKeyCode()!=KeyEvent.KEYCODE_ENTER&&event.getKeyCode()!=KeyEvent.KEYCODE_NUMPAD_ENTER)return false;
                if(event.getAction()==KeyEvent.ACTION_DOWN&&event.getRepeatCount()==0)submit.run();
                return true;
            }
            if(action!=EditorInfo.IME_ACTION_SEARCH&&action!=EditorInfo.IME_ACTION_DONE)return false;
            submit.run();return true;
        });
        panel.cancel();panel.button("搜索",true,submit);panel.show();input.requestFocus();
    }
    void notifications(int idx){
        Page p=new Page("alerts","alert","通知",ORIGIN+"/notification",false);
        p.section=category[idx];p.renderOptions(category,idx);push(p);
    }
    void profile(String url){if(trusted(url)&&Uri.parse(url).getPath().matches("/user/profile/[^/]+/?"))push(new Page("author","profile","个人主页",url,false));else a.showToast("暂时无法打开作者主页");}
    void ai(){if(keys.contains("ai")&&stack.isEmpty())switchTab("ai");else push(new Page("assistant","ai","点点",ORIGIN+"/ai_chat",false));}
    void live(){if(keys.contains("live")&&stack.isEmpty())switchTab("live");else push(new Page("streams","live","直播",ORIGIN+"/livelist",false));}
    void openRow(Page from,JSONObject item,ImageView trigger){openRow(from,item,trigger,null);}
    void openRow(Page from,JSONObject item,ImageView trigger,ImageView avatar){
        if(current!=from||official||closed)return;
        String url=item.optString("url");
        if(from.kind.equals("chat")){
            if(!source.matches(from.url)||from.blocked){if(from.blocked)login();else reload();return;}
            Page p=new Page("thread","conversation",item.optString("name"),from.url,false);
            display(p,true);p.waitData();source.bind(p.kind,data->{if(current==p)p.accept(data);});
            source.action("read",rowArg(item),ok->{
                if(ok||current!=p)return;
                // 列表 DOM 可能在点击前被采样重排，导致引用失效。稍等一拍再按姓名重试。
                main.postDelayed(()->{
                    if(current!=p||p.complete)return;
                    source.action("read",rowArg(item,false),retry->{
                        if(retry||current!=p||p.complete)return;
                        // 仍失败不直接判死：给出可操作的兜底，而不是空白的“会话未加载成功”。
                        p.complete=true;
                        p.status("会话暂时打不开","官方页面可查看这条会话","打开官方消息",()->present("官方消息",false));
                    });
                },360);
            });return;
        }
        if(from.kind.equals("live")){
            if(trusted(url)&&Uri.parse(url).getPath().matches("/(livestream|live)/.+")){
                present("直播间",false);source.navigate(url);
            }else source.action("room",item.optString("key"),ok->{
                if(current!=from)return;
                if(ok)present("直播间",false);else a.showToast("直播间链接已更新，请刷新直播列表");
            });
            return;
        }
        if(from.kind.equals("alert")&&url.isEmpty()&&item.optString("cover").isEmpty()){profile(item.optString("profile"));return;}
        Page p=new Page("detail","note","笔记",url,false);
        p.reader=new NativeReader(this,item);
        if(avatar!=null&&p.reader.avatar.getDrawable()==null&&avatar.getDrawable()!=null){
            android.graphics.drawable.Drawable.ConstantState state=avatar.getDrawable().getConstantState();
            if(state!=null)p.reader.avatar.setImageDrawable(state.newDrawable(a.getResources()));
        }
        if(trigger.isShown()&&trigger.getDrawable()!=null&&from.grid&&trigger.getWidth()>0&&trigger.getHeight()>0){
            from.list.stopScroll();
            p.reader.origin=p.reader.bounds(trigger);
            android.graphics.drawable.Drawable.ConstantState thumb=trigger.getDrawable().getConstantState();
            if(thumb!=null)p.reader.poster.setImageDrawable(thumb.newDrawable(a.getResources()));
        }
        p.view.addView(p.reader.layout,MATCH,MATCH);
        display(p,true);p.waitData();
        // The cover and typography are already present. Coalesce incoming page snapshots
        // until the opening transform ends, including all comment layout and player setup.
        source.bind("note",d->{if(current==p)p.accept(d);});
        Runnable direct=()->{
            if(current!=p||official||closed)return;
            p.inline=false;
            if(trusted(url))source.navigate(url);else p.reader.problem("未取得笔记地址，请返回列表刷新",false);
        };
        if(!source.matches(from.url)){direct.run();return;}
        source.action("read",rowArg(item,from.grid),ok->{
            if(!ok){direct.run();return;}
            p.inline=true;
            // Follow the original link only if the click never left the list. A pending
            // modal or slow media must never be interrupted by a second navigation.
            main.postDelayed(()->{
                if(current==p&&!p.complete&&!official&&!closed&&!p.blocked&&p.inline&&trusted(url)&&source.matches(from.url))
                    source.action("stillList",Uri.parse(from.url).getPath(),still->{if(still&&!p.complete)direct.run();});
            },3200);
        });
    }
    JSONObject note(){return current==null||current.reader==null?null:current.reader.data;}
    void filterComments(String word){if(current.reader!=null)current.reader.comments(word);}
    void login(){present("官方登录",true);}
    void hideChatCover(){chatProbeEpoch++;if(chatCover!=null){webLayer.removeView(chatCover);chatCover=null;}}
    private boolean imeUp;
    private boolean showBottomTabs(){return !focusMode&&!official&&!imeUp&&current!=null&&(stack.isEmpty()||chatTab);}
    private void applyTabVisibility(){
        if(tabs==null)return;
        int target=showBottomTabs()?VISIBLE:GONE;
        if(tabs.getVisibility()!=target){
            tabs.setVisibility(target);
            if(target==VISIBLE){
                tabs.refreshBackdrop();
                // Run once after the actual inset/layout transaction; the bar may still
                // be outside the old keyboard-clipped viewport during this method.
                tabs.postOnAnimation(()->{if(!closed&&showBottomTabs()){a.syncGlassDemand();tabs.refreshBackdrop();if(chatTab)webLayer.fullInboxFrame();}});
            }
        }
    }
    private void setImeVisibility(boolean keyboard){
        if(imeUp==keyboard)return;
        imeUp=keyboard;
        // This is an orthogonal, temporary hide: do not mutate scroll-hide or animate the
        // toolbar into the keyboard. Restore its prior logical position upon dismissal.
        tabs.animate().cancel();
        tabs.setTranslationY(tabsRaised?0:tabsReserve()+dp(8));
        applyTabVisibility();
        for(Page p:pages.values())p.imeChanged();
        if(current!=null&&!pages.containsValue(current))current.imeChanged();
        a.syncGlassDemand();
    }
    private void sizeChat(boolean visible){
        // Web document and native stage share the same permanent bottom overlay.
        if(visible){
            applyTabVisibility();if(root.indexOfChild(tabs)!=root.getChildCount()-1)tabs.bringToFront();
        }
        if(inboxSource!=null)inboxSource.inboxBottom(visible&&!imeUp&&tabsFloating?tabsReserve():0);
        FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)webLayer.getLayoutParams();
        int margin=visible&&!imeUp&&!tabsFloating?tabsReserve():0;
        if(lp.bottomMargin!=margin){lp.bottomMargin=margin;webLayer.setLayoutParams(lp);}
        webLayer.setPadding(0,0,0,0);
    }
    private View chatEnterFrom;
    private int chatMotionTicket;
    private void cancelChatMotion(){
        chatMotionTicket++;webLayer.animate().cancel();
        if(chatEnterFrom!=null&&current!=null&&chatEnterFrom!=current.view)chatEnterFrom.setVisibility(INVISIBLE);
        chatEnterFrom=null;
        webLayer.setTranslationY(0);
    }
    private void showChatMotion(View previous){
        cancelChatMotion();chatEnterFrom=previous;
        int ticket=++chatMotionTicket;
        webLayer.setTranslationX(0);webLayer.setTranslationY(dp(8));webLayer.setAlpha(.18f);
        // Same spatial/duration language as native top-level pages. No extra timer for
        // the loading state: a ready inbox is already in the very first blended frame.
        webLayer.animate().alpha(1f).translationY(0).setDuration(205).setInterpolator(EASE)
            .setUpdateListener(animation->{if(chatTab&&!imeUp)tabs.refreshBackdrop();})
            .withEndAction(()->{
                if(ticket!=chatMotionTicket||!chatTab)return;
                if(chatEnterFrom!=null&&current!=null&&chatEnterFrom!=current.view)chatEnterFrom.setVisibility(INVISIBLE);
                chatEnterFrom=null;
                webLayer.fullInboxFrame();tabs.refreshBackdrop();
            }).start();
    }
    void openChatTab(){
        if(focusMode||official||closed)return;
        if(chatTab){bottom(true);return;}
        View previous=current!=null&&!current.key.equals("chat")?current.view:null;
        Page p=pages.get("chat");
        if(p==null){
            p=new Page("chat","web","消息",ORIGIN+"/chat",true);
            pages.put("chat",p);
        }
        if(current!=p)display(p,false);
        else activateSource(p);
        cancelChatCommand();
        chatTab=true;
        hideChatCover();
        sizeChat(true);
        cancelChatMotion();webLayer.setTranslationX(0);
        applyTabVisibility();bottom(true);
        source.bind("",null);
        source.present(true);
        String address=ORIGIN+"/chat";
        // Load once and keep the legitimately rendered, same-session conversation/document.
        // A ready redirect into the inbox is also a reusable document.
        boolean wrongRoute=!address.equals(source.route())&&!source.chatPage();
        boolean failed=!source.loadError().isEmpty()&&!source.inboxPainted();
        if(wrongRoute||source.ready()&&!source.chatPage()&&!source.inboxPainted()||failed)source.navigate(address);
        if(!source.inboxPainted())chatProgress();
        root.bringChildToFront(webLayer);sizeChat(true);a.syncGlassDemand();showChatMotion(previous);
    }
    private int chatProbeEpoch;
    private void paintChatShell(FrameLayout shield){
        shield.removeAllViews();shield.setTag(null);
        // Restore the branded loader from 296/297. The existing cover and
        // single-flight visual probe remain reused while the document opens.
        shield.addView(new BrandLoading(a,paper,accent,muted,"正在打开消息"),MATCH,MATCH);
    }
    private void chatProgress(){
        // Keep the same native surface while loading, including repeated onPageStarted
        // callbacks. Do not fabricate a cached conversation or retain prior-account pixels.
        FrameLayout shield;
        if(chatCover instanceof FrameLayout){
            shield=(FrameLayout)chatCover;
            if(shield.getTag() instanceof String)paintChatShell(shield);
        }else{
            shield=new FrameLayout(a);shield.setClickable(true);shield.setBackgroundColor(paper);
            paintChatShell(shield);chatCover=shield;webLayer.addView(shield,MATCH,MATCH);
        }
        final int ticket=++chatProbeEpoch;
        long deadline=SystemClock.elapsedRealtime()+15500;
        main.postDelayed(()->{if(chatTab&&!official&&!background&&!closed&&chatCover==shield&&ticket==chatProbeEpoch)chatIssue(shield);},15500);
        checkChat(shield,ticket,deadline,0);
    }
    private void checkChat(FrameLayout indicator,int ticket,long deadline,int step){
        if(closed||!chatTab||chatCover!=indicator||background||ticket!=chatProbeEpoch)return;
        source.chatContent(visible->{
            if(closed||!chatTab||chatCover!=indicator||background||ticket!=chatProbeEpoch)return;
            if(visible){hideChatCover();webLayer.fullInboxFrame();return;}
            if(SystemClock.elapsedRealtime()>=deadline||!source.loadError().isEmpty())chatIssue(indicator);
            if(step<45)main.postDelayed(()->checkChat(indicator,ticket,deadline,step+1),step<8?140:step<26?350:1000);
        });
    }
    private void chatIssue(FrameLayout indicator){
        if(!chatTab||official||closed||background||chatCover!=indicator)return;
        String reason=source.loadError();int code=source.loadErrorCode();
        String tag=reason+":"+code;if(tag.equals(indicator.getTag()))return;indicator.setTag(tag);
        SourceIssue issue=SourceIssue.forReason(reason,code);indicator.removeAllViews();
        LinearLayout panel=box(true);panel.setGravity(CENTER);pad(panel,24,16,24,16);
        TextView t=text(issue.title,17,ink,true);t.setGravity(CENTER);panel.addView(t);
        TextView d=text(issue.detail,14,muted,false);d.setGravity(CENTER);pad(d,0,8,0,18);panel.addView(d);
        panel.addView(chip("重新加载消息",true,()->{if(chatTab){source.navigate(ORIGIN+"/chat");chatProgress();}}),WRAP,dp(44));
        panel.addView(chip("查看官方页面",false,NativeApp.this::openSite),WRAP,dp(44));
        indicator.addView(panel,frame(MATCH,WRAP,CENTER));
    }
    void endChatTab(){
        if(!chatTab)return;
        cancelChatCommand();cancelChatMotion();chatTab=false;
        hideChatCover();
        if(official)return;
        source.present(false);
        sizeChat(false);
        webLayer.animate().cancel();webLayer.setAlpha(0f);webLayer.setTranslationX(0);webLayer.setTranslationY(0);webLayer.setSamplingDemand(false);
        root.bringChildToFront(canvas);tabs.bringToFront();a.syncGlassDemand();
    }
    // The inbox owns its back stack; a root back press is always consumed.
    // A command is single-flight and the old callback cannot act after leaving inbox.
    private int chatCommandTicket;
    private boolean chatCommandBusy;
    private void cancelChatCommand(){chatCommandTicket++;chatCommandBusy=false;}
    void chatBack(){runChatCommand("back");}
    void refreshChatTab(){runChatCommand("refresh");}
    private void runChatCommand(String operation){
        if(!chatTab||closed||official||background||source!=inboxSource||chatCommandBusy||!source.ready()||chatCover!=null)return;
        OfficialSource target=source;
        int ticket=++chatCommandTicket;
        chatCommandBusy=true;
        // Release even when a document reload cancels the JavaScript callback.
        main.postDelayed(()->{if(ticket==chatCommandTicket)chatCommandBusy=false;},1250);
        target.chatControl(operation,result->{
            if(ticket!=chatCommandTicket||!chatTab||closed||official||background||source!=target)return;
            if("retain".equals(result)){
                if("refresh".equals(operation))a.showToast("当前会话已保留，请返回消息列表刷新");
                else a.showToast("请使用会话返回按钮，已保留当前内容");
            }else if("unavailable".equals(result)&&"refresh".equals(operation)){
                a.showToast("消息尚未准备好，请稍后刷新");
            }else if("refresh".equals(result))a.showToast("正在刷新当前会话");
        });
    }
    void openLink(String raw){
        AppLog.i("Chat","openLink raw="+raw+" chatTab="+chatTab+" cur="+(current==null?"null":current.key));
        if(focusMode||official||closed||raw==null)return;
        String link=raw.trim();
        Uri parsed=Uri.parse(link);
        String host=parsed.getHost()==null?"":parsed.getHost().toLowerCase(Locale.ROOT);
        if("xiaohongshu.com".equals(host)){link=parsed.buildUpon().authority("www.xiaohongshu.com").build().toString();parsed=Uri.parse(link);host="www.xiaohongshu.com";}
        if(!"www.xiaohongshu.com".equals(host)){a.showToast("仅支持打开小红书官方链接");return;}
        if(link.startsWith("http://"))link="https://"+link.substring(7);
        if(!trusted(link)){a.showToast("链接格式不受支持");return;}
        String path=parsed.getPath()==null?"":parsed.getPath();
        if(chatTab)endChatTab();
        if(path.matches("^/(explore|discovery/item|red_video)/[^/]+.*")||path.matches("^/discovery/item/.+")){openNoteUrl(link);return;}
        if(path.startsWith("/search_result")){
            String keyword=parsed.getQueryParameter("keyword");
            push(new Page("results","search",keyword==null?"":keyword,link,false));return;
        }
        if(path.matches("^/user/profile/.+")){profile(link);return;}
        present("官方页面",false);
        if(official)source.navigate(link);
    }
    void openNoteUrl(String url){
        AppLog.i("Chat","openNoteUrl "+url);
        if(official||closed||!trusted(url))return;
        Page p=new Page("detail","note","笔记",url,false);
        p.reader=new NativeReader(this,new JSONObject());
        p.view.addView(p.reader.layout,MATCH,MATCH);
        push(p);
    }
    private boolean fullSite;
    private int siteStart;
    void openSite(){
        if(focusMode||official||closed)return;
        present("完整网页版",false,true);
        if(!trusted(source.web.getUrl()))source.navigate(trusted(current.url)?current.url:HOME);
    }
    void openRed(){
        if(focusMode||official||closed)return;
        present("RED 视频",false,true);
        siteStart++;source.navigate(RED);
    }
    void openNoteOriginal(NativeReader reader){
        if(official||closed||current==null||current.reader!=reader)return;
        String address=reader.data==null?current.url:reader.data.optString("url",current.url);
        if(!trusted(address))address=current.url;
        present("官方原文",false);
        if(official&&reader.isVideoNote()&&trusted(address))source.reloadOfficial(address);
    }
    private void openFocusSearchPage(){
        if(!focusMode||closed||official||current==null||!current.kind.equals("search"))return;
        // Explicit user choice: keep this query's own trusted source visible;
        // do not introduce recommendation pages to the focused landing.
        String actual=source.web.getUrl();
        present("官方搜索",false,true);
        if(!official)return;
        if(!trusted(actual)){source.navigate(current.url);return;}
        String path=Uri.parse(actual).getPath();
        // An earlier cold route can have landed on recommendations. The
        // explicit official-search action starts this keyword instead.
        if("/explore".equals(path)||"/explore/".equals(path)||"/".equals(path)){
            Uri effective=SearchSurface.effective(Uri.parse(actual));
            if(!searchPath(effective.getPath()))source.navigate(current.url);
        }
    }
    void present(String title,boolean login){present(title,login,false);}
    void present(String title,boolean login,boolean full){
        if(official||closed||(focusMode&&!login&&!("官方搜索".equals(title)&&current!=null&&current.kind.equals("search"))))return;
        if(chatTab){cancelChatCommand();cancelChatMotion();chatTab=false;hideChatCover();sizeChat(false);webLayer.setSamplingDemand(false);}
        if(login){loginTicket++;clearPrivatePages();}
        current.stop();official=true;applyTabVisibility();a.syncGlassDemand();signingIn=login;fullSite=full;room="直播间".equals(title);
        siteStart=source.web.copyBackForwardList().getCurrentIndex();
        source.present(true,fullSite);
        LinearLayout bar=box(false);bar.setBackgroundColor(paper);pad(bar,4,0,8,0);
        bar.addView(button(R.drawable.shell_close,"返回应用",this::closeWeb),dp(46),dp(46));
        bar.addView(line(title,17,ink,true),lp(0,MATCH,1));
        if(fullSite){
            bar.addView(button(R.drawable.ic_back,"网页后退",this::back),dp(44),dp(46));
            bar.addView(button(R.drawable.shell_refresh,"刷新网页",source.web::reload),dp(44),dp(46));
        }else if("官方原文".equals(title)){
            bar.addView(button(R.drawable.shell_refresh,"刷新网页",()->source.reloadOfficial(source.web.getUrl())),dp(44),dp(46));
        }
        if(room)bar.addView(button(R.drawable.n_expand,"直播全屏",()->roomFull(true)),dp(46),dp(46));
        bar.addView(chip("完成",true,this::closeWeb),WRAP,WRAP);
        if(room){
            LinearLayout loading=box(true);loading.setGravity(CENTER);loading.setBackgroundColor(0xff101115);
            roomLoading=new ProgressBar(a);loading.addView(roomLoading,dp(34),dp(34));
            TextView caption=line("正在进入直播间…",15,Color.WHITE,false);caption.setGravity(CENTER);pad(caption,0,14,0,0);loading.addView(caption);
            roomCover=loading;webLayer.addView(loading,MATCH,MATCH);
            source.onRoomReady(()->{if(roomCover==loading)hideRoomCover();});
            ProgressBar pending=roomLoading;
            main.postDelayed(()->{if(!closed&&official&&roomLoading==pending&&pending.isShown()){
                hideRoomCover();a.showToast("直播间加载较慢，可返回列表重新进入");
            }},16000);
        }
        webBar=bar;root.addView(bar,frame(MATCH,dp(52)+insetTop,TOP));
        root.bringChildToFront(webLayer);root.bringChildToFront(bar);
        // Reserve the toolbar inside webLayer via padding, not topMargin. With a
        // MATCH_PARENT height, a top margin pushes the bottom past the screen and
        // clips the live picture; padding keeps every child inside the content box.
        webInsets();
        canvas.setVisibility(GONE);moveIn(webLayer,true);
        if(login){
            final int ticket=loginTicket;
            source.action("login","",ok->{if(!focusMode&&!ok&&official){source.navigate(HOME);main.postDelayed(()->{if(official&&signingIn&&webBar==bar&&ticket==loginTicket)source.action("login","");},2300);}});
            main.postDelayed(()->watchLogin(bar,ticket),1100);
        }
    }
    // Site login state probe. Require an explicit non-guest user with an id from
    // __INITIAL_STATE__, or, after an SPA QR login where that state object stays stale,
    // a sidebar link to a concrete profile / creator cookies that only exist logged in.
    // A bare web_session cookie must not count: the site sets one for guests too, so
    // treating it as logged in closed the login page before the user ever signed in (#8).
    private static final String LOGGED_PROBE="(function(){try{var s=window.__INITIAL_STATE__||{};var u=(s.user&&s.user.userInfo)||{};if(u.guest===false&&(u.userId||u.user_id))return true;var a=document.querySelector('.side-bar a[href*=\"/user/profile/\"],.sidebar a[href*=\"/user/profile/\"],.side-bar-component a[href*=\"/user/profile/\"]');if(a&&/\\/user\\/profile\\/[^/?#]+/.test(a.getAttribute('href')||''))return true;return /(?:^|;\\s*)(?:access-token-creator|x-user-id)=[^;\\s]/.test(document.cookie);}catch(e){return false}})()";
    private void watchLogin(View bar,int ticket){
        if(closed||!official||!signingIn||webBar!=bar||ticket!=loginTicket)return;
        OfficialSource src=source;
        src.eval(LOGGED_PROBE,v->{
            if(closed||!official||!signingIn||webBar!=bar||ticket!=loginTicket||src!=source)return;
            if(!"true".equals(v)){main.postDelayed(()->watchLogin(bar,ticket),700);return;}
            // Confirm twice so a transient success splash or stale state cannot close the page early.
            main.postDelayed(()->{
                if(closed||!official||!signingIn||webBar!=bar||ticket!=loginTicket||src!=source)return;
                src.eval(LOGGED_PROBE,v2->{
                    if(closed||!official||!signingIn||webBar!=bar||ticket!=loginTicket||src!=source)return;
                    if("true".equals(v2)){a.showToast(focusMode?"登录成功，正在返回搜索":"登录成功，正在返回首页");closeWeb(true);}
                    else main.postDelayed(()->watchLogin(bar,ticket),800);
                });
            },600);
        });
    }
    private boolean roomFullscreen;
    private void roomFull(boolean on){
        if(!room||webBar==null||on==(roomExit!=null))return;
        roomFullscreen=on;
        webBar.setVisibility(on?GONE:VISIBLE);
        if(on){
            roomExit=button(R.drawable.ic_back,"退出直播全屏",()->roomFull(false));
            roomExit.setBackground(round(0x95000000,24));roomExit.setColorFilter(Color.WHITE);
            FrameLayout.LayoutParams lp=frame(dp(44),dp(44),START|TOP);
            lp.setMargins(dp(14),dp(14),0,0);root.addView(roomExit,lp);
        }else{
            root.removeView(roomExit);roomExit=null;
        }
        webInsets();
        a.bars(on);
        webLayer.requestLayout();
    }
    /** Keeps the web toolbar below the status bar and lets the page run behind the gesture bar. */
    private void webInsets(){
        if(webBar==null)return;
        if(roomFullscreen){
            webLayer.setPadding(0,0,0,0);
            if(roomExit!=null){
                ViewGroup.LayoutParams lp=roomExit.getLayoutParams();
                if(lp instanceof FrameLayout.LayoutParams){
                    FrameLayout.LayoutParams flp=(FrameLayout.LayoutParams)lp;
                    int m=dp(14)+insetTop;
                    if(flp.topMargin!=m){flp.topMargin=m;roomExit.setLayoutParams(flp);}
                }
            }
            return;
        }
        ViewGroup.LayoutParams lp=webBar.getLayoutParams();
        int h=dp(52)+insetTop;
        if(lp!=null&&lp.height!=h){lp.height=h;webBar.setLayoutParams(lp);}
        if(webBar.getPaddingTop()!=insetTop)webBar.setPadding(webBar.getPaddingLeft(),insetTop,webBar.getPaddingRight(),webBar.getPaddingBottom());
        webLayer.setPadding(0,h,0,insetBottom);
    }
    void hideRoomCover(){
        if(roomCover!=null)webLayer.removeView(roomCover);
        roomCover=null;roomLoading=null;
    }
    void closeWeb(){closeWeb(signingIn);}
    void closeWeb(boolean loginFinished){
        if(!official)return;
        loginTicket++;
        roomFull(false);
        if(room)source.web.stopLoading();
        hideRoomCover();
        if(chatCover!=null){webLayer.removeView(chatCover);chatCover=null;}
        room=false;roomFullscreen=false;boolean fromSite=fullSite;fullSite=false;
        hideKeys(source.web);official=false;source.present(false);webLayer.animate().cancel();webLayer.setAlpha(0f);webLayer.setTranslationX(0);root.removeView(webBar);webBar=null;
        webLayer.setPadding(0,0,0,0);canvas.setVisibility(VISIBLE);root.bringChildToFront(canvas);tabs.bringToFront();applyTabVisibility();a.syncGlassDemand();
        moveIn(canvas,false);
        if(!signingIn&&!loginFinished)localSessionChanged();
        if(signingIn||loginFinished){
            signingIn=false;accountUrl="";clearPrivatePages();
            if(source!=feedSource)feedSource.invalidate();
            if(secondary!=null&&source!=secondary)secondary.invalidate();
            if(inboxSource!=null&&source!=inboxSource){inboxSource.release();inboxSource=null;}
            for(Page p:pages.values())if(p.key.equals("chat")||p.key.equals("mine")){p.clear();p.clearProfile();}
        }
        if(loginFinished&&focusMode){
            // Stay on the requested search or note; never substitute the normal-mode home document.
            try{CookieManager.getInstance().flush();}catch(Throwable ignored){}
            current.blocked=false;current.replace=true;connect(current,true);return;
        }
        if(loginFinished){
            // Login overlay finished (auto-detected or confirmed by the user): always land on a
            // freshly reloaded home feed instead of re-evaluating the login gate on the old page.
            try{CookieManager.getInstance().flush();}catch(Throwable ignored){}
            stack.clear();
            Page hp=pages.get("home");
            if(hp==null){home();return;}
            if(current!=hp)display(hp,false);
            hp.replace=true;hp.blocked=false;hp.requested=false;hp.loadingMore=false;
            connect(hp,true);
            if(hp.list!=null)hp.list.scrollToPosition(0);
            return;
        }
        if(current.key.equals("chat")){openChatTab();return;}
        if(current.kind.equals("conversation")){back();return;}
        if(current.reader!=null){
            if(current.url.isEmpty()){back();return;}
            if(current.complete&&current.reader.data!=null&&current.reader.data.optString("url").equals(source.web.getUrl())){source.refresh();return;}
        }
        if(fromSite&&current.key.equals("home")){
            current.replace=true;connect(current,true);
        }else if(fromSite&&source.matches(current.url)){
            connect(current,false);
        }else connect(current,true);
    }
    boolean back(){
        if(source.hideCustomView()){if(roomExit!=null)a.bars(true);return true;}
        if(roomExit!=null){roomFull(false);return true;}
        if(official){
            if(fullSite&&source.web.canGoBack()&&source.web.copyBackForwardList().getCurrentIndex()>siteStart)source.web.goBack();
            else closeWeb();
            return true;
        }
        if(chatTab){chatBack();return true;}
        if(header.closeSearch())return true;
        if(current.reader!=null&&current.reader.back())return true;
        if(!stack.isEmpty()){
            Page old=current,p=stack.pop();old.stop();current=p;activateSource(p);p.checkMinimum();
            p.view.animate().cancel();p.view.setAlpha(1f);p.view.setTranslationX(0);p.view.setTranslationY(0);
            p.view.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_AUTO);
            p.view.setVisibility(VISIBLE);mark();
            old.view.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            old.view.animate().cancel();
            hideKeys(old.view);
            if(old.reader!=null&&old.reader.direct){
                stage.removeView(old.view);
            }else if(old.reader!=null&&old.view.getTranslationX()==0&&old.reader.shrinkTo(p)){
                old.view.animate().alpha(0).setStartDelay(35).setDuration(175).setInterpolator(EASE).withEndAction(()->stage.removeView(old.view)).start();
            }else old.view.animate().translationX(old.view.getTranslationX()>0?stage.getWidth():Math.max(dp(80),stage.getWidth()*.34f)).alpha(0).setDuration(180).setInterpolator(EASE).withEndAction(()->stage.removeView(old.view)).start();
            if(old.reader!=null)old.reader.release();
            if(p.key.equals("chat")){openChatTab();return true;}
            if(old.inline&&p.url.equals(source.route())&&old.reader!=null){
                int returning=p.epoch;
                source.bind(p.kind,d->{if(current==p)p.accept(d);});
                source.action("back","",ok->{if(!ok&&current==p)connect(p,!source.matches(p.url));});
                main.postDelayed(()->{if(current==p&&returning==p.epoch&&!closed&&!official&&!source.matches(p.url))connect(p,true);},1400);
            }else if(p.reader!=null&&p.reader.data!=null&&p.reader.data.optString("url").equals(source.web.getUrl())){
                source.bind("note",d->{if(current==p)p.accept(d);});
            }else connect(p,old.kind.equals("conversation")||p.reader!=null);
            return true;
        }
        if(focusMode){a.backToFocusSearch();return true;}
        if(!current.key.equals("home")){home();return true;}
        return false;
    }
    void pause(){
        tabTap.reset();background=true;cancelChatCommand();main.removeCallbacks(warmInbox);warming=false;
        if(inboxSource!=null&&inboxSource!=source)inboxSource.pause();
        source.pause();
        if(signingIn)loginTicket++;
        if(current!=null)current.stop();
    }
    void resume(){
        boolean returning=background;
        if(returning&&!official)localSessionChanged();
        background=false;configureTabs();configureTopBars();source.resume();
        if(current!=null&&current.reader!=null)current.reader.resumeFrameCheck();
        Page home=pages.get("home");if(home!=null)home.applyColumns();
        if(roomExit!=null)a.bars(true);
        if(returning&&official&&signingIn)watchLogin(webBar,loginTicket);
        if(returning&&chatTab&&chatCover!=null)chatProgress();
        if(current!=null&&!official&&!chatTab){
            if(!current.replace&&!current.blocked&&(current.hint==null||!current.records.isEmpty()))current.refilter();
            else current.checkMinimum();
            current.inset();
            if(!current.complete&&!current.blocked&&!current.url.isEmpty())current.waitData();
        }
        if(chatTab)sizeChat(true);else maybeWarm();
        bottom(true);
    }
    void resized(){
        for(Page p:pages.values())p.resize();
        for(Page p:stack)if(!p.primary)p.resize();
        if(current!=null&&!current.primary)current.resize();
        if(chatTab)sizeChat(true);
    }
    void release(){
        closed=true;cancelChatMotion();webLayer.setSamplingDemand(false);mineCache.close();main.removeCallbacksAndMessages(null);header.release();
        if(current!=null)current.dispose();
        for(Page p:stack)p.dispose();
        feedSource.release();if(secondary!=null&&secondary!=feedSource)secondary.release();if(inboxSource!=null)inboxSource.release();if(mineSource!=null)mineSource.release();
        images.release();
    }
    int spans(){int w=a.getResources().getConfiguration().screenWidthDp;return w>=880?4:w>=600?3:2;}

    final class Page {
        final String key,kind,title;
        NoticeSwipeSurface noticeSwipe;
        void stepNotice(int delta){
            if(current!=this||closed||background||official||!kind.equals("alert"))return;
            int index=Arrays.asList(category).indexOf(section),next=index+delta;
            if(index<0||next<0||next>=category.length||options.getChildCount()!=category.length)return;
            // Use the same active-tab, data/epoch, loading, and haptics path as a real tab press.
            View tab=options.getChildAt(next);
            if(!tab.isSelected())tab.performClick();
        }
        final boolean primary,grid;
        final PageLayout view=new PageLayout(a);
        final LinearLayout options=box(false),intro=box(true);
        // Observe events above the moving list. Raw touch coordinates stay stable
        // while the card, top bar and RecyclerView move under the finger.
        final FrameLayout content=new FrameLayout(a){
            @Override protected void onMeasure(int widthSpec,int heightSpec){
                // Reserve one header height below the stage, clipped by the parent until it slides up.
                if(primary&&grid&&MeasureSpec.getMode(heightSpec)==MeasureSpec.EXACTLY){
                    int extra=topShift();
                    if(extra>0)heightSpec=MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(heightSpec)+extra,MeasureSpec.EXACTLY);
                }
                super.onMeasure(widthSpec,heightSpec);
            }
            @Override public boolean dispatchTouchEvent(MotionEvent e){
                int action=e.getActionMasked();
                if(pageFooter!=null&&current==Page.this&&!official&&!chatTab){
                    if(action==MotionEvent.ACTION_DOWN){
                        watchEndSwipe=!list.canScrollVertically(1)&&!items.isEmpty()&&!loadingMore;
                        edgeTicket=moreTicket;edgeY=e.getRawY();edgeX=e.getRawX();
                    }else if(action==MotionEvent.ACTION_POINTER_DOWN||action==MotionEvent.ACTION_CANCEL){watchEndSwipe=false;}
                    else if(action==MotionEvent.ACTION_UP&&watchEndSwipe){
                        watchEndSwipe=false;
                        float step=edgeY-e.getRawY();
                        if(edgeTicket==moreTicket&&step>dp(38)&&step>1.4f*Math.abs(edgeX-e.getRawX())&&!list.canScrollVertically(1))more();
                    }
                }
                if(current==Page.this&&grid&&primary&&!official&&!chatTab){
                    if(action==MotionEvent.ACTION_DOWN){
                        pinching=pinched=false;
                        scrollIntent.reset();
                        trackBars=AppSettings.isHideBottomBarOnScroll(a);
                    }
                    if(action==MotionEvent.ACTION_POINTER_DOWN){
                        trackBars=false;
                        if(key.equals("home")&&!pinching&&!refreshing&&e.getPointerCount()==2){
                            MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
                            super.dispatchTouchEvent(cancel);cancel.recycle();
                            list.stopScroll();cancelGesture();pinching=true;
                            fingerSpan=distance(e);
                        }
                    }
                    if(pinching){
                        if(action==MotionEvent.ACTION_MOVE&&e.getPointerCount()==2&&!pinched){
                            int target=FeedRules.pinch(fingerSpan,distance(e),dp(26));
                            if(target!=0){pinched=true;setColumns(spans()+(target==3?1:-1));}
                        }
                        if(action==MotionEvent.ACTION_POINTER_UP||e.getPointerCount()>2)pinched=true;
                        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
                            pinching=false;drainQueuedPull();
                        }
                        return true;
                    }
                }
                if(pullHint!=null&&current==Page.this&&!chatTab&&!official){
                    if(action==MotionEvent.ACTION_DOWN){
                        pullCandidate=true;pullActive=false;gestureCanceled=false;
                        if(pullCandidate){
                            pullTravel=0;pullHint.animate().cancel();if(!refreshing)pullHint.setAlpha(0);
                            if(atStart())list.stopScroll();
                        }
                        pullX=e.getRawX();pullY=e.getRawY();
                    }else if(action==MotionEvent.ACTION_POINTER_DOWN){
                        pullCandidate=false;
                        if(pullActive){gestureCanceled=true;cancelGesture();return true;}
                    }else if(gestureCanceled){
                        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){gestureCanceled=false;drainQueuedPull();}
                        return true;
                    }else if(action==MotionEvent.ACTION_MOVE&&pullCandidate&&!pullActive){
                        if(!atStart()){
                            pullX=e.getRawX();pullY=e.getRawY();
                        }else{
                            float dx=Math.abs(e.getRawX()-pullX),dy=e.getRawY()-pullY;
                            if(dy>ViewConfiguration.get(a).getScaledTouchSlop()&&dy>dx*1.25f){
                                MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
                                super.dispatchTouchEvent(cancel);cancel.recycle();
                                list.stopScroll();list.animate().cancel();
                                pullHint.animate().cancel();pullHint.bringToFront();
                                pullActive=true;
                            }else if(dy<0){pullY=e.getRawY();pullX=e.getRawX();}
                            else if(dx>dp(32)&&dx>2*Math.abs(dy))pullCandidate=false;
                        }
                    }
                    if(pullActive){
                        if(action==MotionEvent.ACTION_MOVE)pullMove(e);
                        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){pullEnd(e);}
                        return true;
                    }
                    if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){pullCandidate=false;drainQueuedPull();}
                }
                return super.dispatchTouchEvent(e);
            }
        };
        final LinkedHashMap<String,JSONObject> records=new LinkedHashMap<>();
        final ArrayList<JSONObject> items=new ArrayList<>();
        final RowAdapter adapter=new RowAdapter(this);
        String url,channel="",optionSig="",personSig="";
        boolean searchAlternate,searchDomAttempted,searchDomPending,searchRouteKnown;
        boolean videoFallback,requested,inline,blocked,loadingMore,complete,replace,sending,hideTabs,continueAfterRestore,feedDocument,mineDocument;
        int epoch,attempts;
        String pendingEmpty="";
        final Runnable emptyInbox=()->{
            if(closed||official||current!=this||blocked||complete||pendingEmpty.isEmpty())return;
            complete=true;clear();status(pendingEmpty,"","刷新",NativeApp.this::reload);
        };
        boolean channelsPage(){return kind.equals("feed")||kind.equals("live");}
        int spans(){return key.equals("home")?AppSettings.homeColumns(a):NativeApp.this.spans();}
        float distance(MotionEvent e){return (float)Math.hypot(e.getX(0)-e.getX(1),e.getY(0)-e.getY(1));}
        int columnVersion;
        void animateGrid(Map<String,Rect> old,int version){
            if(version!=columnVersion||current!=this||!list.isShown()||background||closed)return;
            for(int i=0;i<list.getChildCount();i++){
                View cell=list.getChildAt(i);
                RecyclerView.ViewHolder child=list.getChildViewHolder(cell);
                if(!(child instanceof Row))continue;Row row=(Row)child;
                if(row.item==null||cell.getWidth()==0||cell.getHeight()==0)continue;
                Rect from=old.get(row.item.optString("key"));
                cell.animate().cancel();
                if(from!=null){
                    cell.setTranslationX(from.exactCenterX()-(cell.getLeft()+cell.getRight())*.5f);
                    cell.setTranslationY(from.exactCenterY()-(cell.getTop()+cell.getBottom())*.5f);
                    cell.setScaleX((float)from.width()/cell.getWidth());
                    cell.setScaleY((float)from.height()/cell.getHeight());
                }else{
                    cell.setAlpha(.25f);cell.setScaleX(.94f);cell.setScaleY(.94f);cell.setTranslationY(dp(16));
                }
                cell.animate().alpha(1).translationX(0).translationY(0).scaleX(1).scaleY(1)
                        .setDuration(230).setInterpolator(EASE).start();
            }
        }
        void applyColumns(){
            if(!grid||list==null)return;
            StaggeredGridLayoutManager lm=(StaggeredGridLayoutManager)list.getLayoutManager();
            int count=spans();
            if(lm.getSpanCount()==count)return;
            int first=Integer.MAX_VALUE;
            for(int index:lm.findFirstVisibleItemPositions(null))if(index>=0&&index<items.size())first=Math.min(first,index);
            int version=++columnVersion;
            Map<String,Rect> old=new HashMap<>();
            if(current==this&&hint==null&&list.isLaidOut()&&!background&&!official&&
               (Build.VERSION.SDK_INT<26||android.animation.ValueAnimator.areAnimatorsEnabled())){
                for(int i=0;i<list.getChildCount();i++){
                    View cell=list.getChildAt(i);RecyclerView.ViewHolder child=list.getChildViewHolder(cell);
                    if(!(child instanceof Row))continue;Row holder=(Row)child;
                    if(holder.item==null||cell.getBottom()<0||cell.getTop()>list.getHeight())continue;
                    RectF screen=new RectF(0,0,cell.getWidth(),cell.getHeight());
                    cell.getMatrix().mapRect(screen);screen.offset(cell.getLeft(),cell.getTop());
                    Rect before=new Rect();screen.round(before);
                    old.put(holder.item.optString("key"),before);
                }
            }
            View anchor=first<items.size()?lm.findViewByPosition(first):null;
            int offset=anchor==null?0:lm.getDecoratedTop(anchor)-list.getPaddingTop();
            list.stopScroll();lm.setSpanCount(count);lm.invalidateSpanAssignments();adapter.notifyDataSetChanged();
            if(first<items.size())lm.scrollToPositionWithOffset(first,Math.min(0,offset));
            if(!old.isEmpty())androidx.core.view.OneShotPreDrawListener.add(list,()->animateGrid(old,version));
            if(hint instanceof BrandLoading)skeleton();

        }
        boolean red(){return kind.equals("feed")&&RED.equals(url);}
        String pendingBody="",pendingKey="",recipient="";
        String section="";
        float fingerSpan;
        final BarScrollIntent scrollIntent=new BarScrollIntent();
        boolean trackBars,pinching,pinched;
        final String[] personalTabs={"笔记","收藏","点赞","浏览记录"};
        int searchType,extraPages;
        boolean popular,applyingFilters;
        int[] filters=new int[SearchFilters.GROUPS.length];
        String userFilter="";
        void resetSearch(){
            if(!kind.equals("search"))return;
            Arrays.fill(filters,0);searchType=0;popular=false;applyingFilters=false;
            renderOptions(searchLabels(),section.equals("用户")?1:0);
        }
        String[] searchLabels(){
            boolean filtered=section.equals("用户")?!userFilter.isEmpty():SearchFilters.active(filters);
            return new String[]{"笔记","用户",filtered?"筛选 · 已选":"筛选"};
        }
        long lastMore,nextTabReload;
        PagingFooter pageFooter;
        SearchTail searchTail;
        int searchFillRounds,searchSteps;
        long searchPageStarted;
        boolean searchRetryRequired,searchFillQueued;
        final Runnable searchAutoFill=()->{searchFillQueued=false;fillSearchViewport();};
        void cancelSearchFill(){main.removeCallbacks(searchAutoFill);searchFillQueued=false;}
        boolean profileAppeared;
        int moreTicket,edgeTicket; boolean moreEnd,watchEndSwipe;
        float edgeX,edgeY; Set<String> oldListKeys;
        View hint;RecyclerView list;HorizontalScrollView strip;EditText editor;
        TextView pullHint;float pullX,pullY,pullTravel;
        boolean pullCandidate,pullActive,refreshing,queuedPull,gestureCanceled;
        final Set<String> pullBefore=new HashSet<>(),suppressedRefreshKeys=new HashSet<>();
        final LinkedHashSet<String> homeSeenKeys=new LinkedHashSet<>();
        int pullRound,pullMore;
        boolean freshMoreScheduled;
        long pullAt;
        final Runnable startAgain=()->{
            if(current!=this||closed||official||background||blocked||refreshing||!queuedPull||pullCandidate||pullActive||pinching)return;
            queuedPull=false;beginPull();
        };
        final Runnable searchForFreshRows=this::requestFreshMore;
        void requestFreshMore(){
            freshMoreScheduled=false;
            if(current!=this||closed||official||background||!refreshing||!key.equals("home"))return;
            if(pullMore>=5){pullFailed("官方暂无新内容");return;}
            pullMore++;
            AppLog.i("PullRefresh","feed same response; request next official page "+pullMore);
            int round=pullRound;
            source.action("more",kind,ok->{
                if(current!=this||!refreshing||round!=pullRound)return;
                if(!ok){pullFailed("官方暂未返回新内容");return;}
                scheduleFreshRows(2200);
            });
        }
        View topBar;int topHeight;boolean topRaised=true;
        boolean topPinned,topOverlayContent;
        int topReserve(){return key.equals("home")&&topBar!=null?topShift():0;}
        /** Height taken by the top bar plus the status bar the page draws behind. */
        int topShift(){return (topFloating&&topBar!=null&&key.equals("home"))?topHeight+dp(16)+insetTop:topHeight+insetTop;}
        NativeReader reader;
        JSONObject minePerson;
        final Runnable timeout=()->{
            if(current!=this||official||complete||closed)return;
            if(refreshing&&!blocked&&hasContent()){pullFailed("刷新超时，已保留原内容");return;}
            if(!blocked&&reader==null&&!hasContent()){sourceProblem(source.loadError(),source.loadErrorCode());return;}
            finishPull("timeout");
            if(reader!=null)reader.problem(blocked?"请登录或验证":"笔记加载超时",blocked);
            else if(blocked)gate(false);
            else if(items.isEmpty()||replace)unavailable();
        };
        Page(String id,String type,String label,String address,boolean top){
            key=id;kind=type;title=label;url=address;primary=top;
            grid=kind.equals("feed")||kind.equals("profile")||kind.equals("search")||kind.equals("live");
            view.setBackgroundColor(paper);view.setClickable(true);view.setFocusable(false);
            if(Build.VERSION.SDK_INT<31)view.onCompatBodyChange(()->{
                if(current!=Page.this||!primary||official||chatTab)return;
                if(tabsFloating)tabs.refreshBackdrop();
                if(topPinned&&topFloating&&topBar instanceof GlassBar)((GlassBar)topBar).refreshBackdrop();
            });
            if(Build.VERSION.SDK_INT>=26)view.setDefaultFocusHighlightEnabled(false);
            if(type.equals("note")||type.equals("web"))return;
            buildHeader();
            if(key.equals("discover"))discovery();
            if(kind.equals("chat"))inbox();
            view.addView(intro,MATCH,WRAP);
            strip=new HorizontalScrollView(a);strip.setHorizontalScrollBarEnabled(false);strip.setOverScrollMode(OVER_SCROLL_NEVER);strip.addView(options,WRAP,MATCH);strip.setVisibility(GONE);
            LinearLayout body=view;
            if(kind.equals("alert")){
                noticeSwipe=new NoticeSwipeSurface(a,()->stepNotice(-1),()->stepNotice(1));
                body=box(true);noticeSwipe.addView(body,MATCH,MATCH);
                view.addView(noticeSwipe,lp(MATCH,0,1));
            }
            body.addView(strip,MATCH,dp(key.equals("discover")?86:49));pad(options,12,0,8,0);
            if(kind.equals("search")){section="笔记";renderOptions(searchLabels(),0);}
            if(key.equals("mine"))renderOptions(personalTabs,0);
            body.addView(content,lp(MATCH,0,1));
            list=new RecyclerView(a);
            list.setBackgroundColor(grid?base:paper);list.setClipToPadding(false);list.setOverScrollMode(OVER_SCROLL_IF_CONTENT_SCROLLS);
            list.setLayoutManager(grid?new StaggeredGridLayoutManager(spans(),1):new LinearLayoutManager(a));
            if(grid)((StaggeredGridLayoutManager)list.getLayoutManager()).setGapStrategy(StaggeredGridLayoutManager.GAP_HANDLING_NONE);
            list.setItemAnimator(null);
            if(grid||kind.equals("chat")||kind.equals("alert")){
                pageFooter=new PagingFooter(a,grid?base:paper,accent,muted);
                if(kind.equals("search")){
                    searchTail=new SearchTail(a,muted,accent,this::retrySearchMore);
                    list.setAdapter(new ConcatAdapter(adapter,pageFooter,searchTail));
                    // An IME resize or orientation change may make a previously
                    // filled grid short; use the actual laid-out viewport.
                    list.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
                        if(r-l!=or-ol||b-t!=ob-ot)scheduleSearchFill(400);
                    });
                }else list.setAdapter(new ConcatAdapter(adapter,pageFooter));
            }else list.setAdapter(adapter);
            list.setVerticalScrollBarEnabled(false);
            list.setItemViewCacheSize(grid?5:3);content.addView(list,MATCH,MATCH);inset();
            if(key.equals("home")||key.equals("discover")||key.equals("mine")||kind.equals("alert")||kind.equals("live")){
                pullHint=line("下拉刷新",13,muted,false);pullHint.setGravity(CENTER);pullHint.setBackground(round(fog,18));pad(pullHint,14,6,14,6);pullHint.setAlpha(0f);
                FrameLayout.LayoutParams plp=frame(WRAP,WRAP,TOP|CENTER_HORIZONTAL);plp.topMargin=dp(8);
                content.setClickable(true);content.addView(pullHint,plp);
            }
            list.addOnScrollListener(new RecyclerView.OnScrollListener(){
                @Override public void onScrollStateChanged(RecyclerView v,int state){
                    if(state==RecyclerView.SCROLL_STATE_IDLE){scrollIntent.reset();trackBars=false;if(kind.equals("search"))scheduleSearchFill(420);}
                    else if(state==RecyclerView.SCROLL_STATE_DRAGGING&&!pinching)
                        trackBars=AppSettings.isHideBottomBarOnScroll(a);
                }
                @Override public void onScrolled(RecyclerView v,int dx,int dy){
                if(current!=Page.this)return;
                if(dx!=0||dy!=0)view.markSceneDirty();
                if(!kind.equals("search")){
                    if(tabsFloating)tabs.refreshBackdrop();
                    if(topFloating&&topBar instanceof GlassBar)((GlassBar)topBar).refreshBackdrop();
                }
                if(dy==0)return;
                // A single signal for drag and fling. Ignore relayout/adapter callbacks;
                // moving an overlay cannot change the scroll geometry or issue a reversal.
                if(primary&&grid&&trackBars&&!imeUp&&!official&&!chatTab&&!refreshing&&!pullActive&&!pinching
                        &&v.getScrollState()!=RecyclerView.SCROLL_STATE_IDLE){
                    int intent=scrollIntent.step(dy,hideTabs,list.canScrollVertically(-1),
                            list.canScrollVertically(1),dp(50),dp(34));
                    if(intent!=0)bottom(intent>0);
                }
                if(dy>0&&!items.isEmpty()&&(grid||kind.equals("chat")||kind.equals("alert"))){
                    int max=0;for(int i=0;i<v.getChildCount();i++)max=Math.max(max,v.getChildAdapterPosition(v.getChildAt(i)));
                    if(max>=items.size()-5&&(key.equals("home")||v.getScrollState()!=RecyclerView.SCROLL_STATE_IDLE))more();
                }
            }});
            if(kind.equals("conversation")||kind.equals("ai"))compose();
            applyTopBarStyle();
        }
        /**
         * Floating top bar: the bar is pinned over the content (height 0 in the flow),
         * blurred as frosted glass. On home the scrollable feed runs underneath it;
         * on pages with fixed sub-headers (tabs, search row) the page content keeps
         * its slot below the floating bar.
         */
        void applyTopBarStyle(){
            view.setLiveGlass(primary&&(tabsFloating||(topFloating&&key.equals("home"))));
            if(topBar==null)return;
            // 悬浮毛玻璃顶栏只在首页生效，其余页面保持经典顶栏。
            boolean want=topFloating&&key.equals("home");
            if(topBar instanceof GlassBar){
                GlassBar gb=(GlassBar)topBar;
                gb.setGlassDark(dark);
                gb.setGlass(want,topBarBlur,topBarTransparency);
                if(key.equals("home"))header.refreshGlassStyle();
            }
            if(key.equals("home")){
                topPinned=topOverlayContent=true;
                applyBarInset();
                if(view.getPaddingTop()!=0)view.setPadding(0,0,0,0);
                if(pullHint!=null){
                    FrameLayout.LayoutParams plp=(FrameLayout.LayoutParams)pullHint.getLayoutParams();
                    if(plp!=null&&plp.topMargin!=topReserve()+dp(8)){
                        plp.topMargin=topReserve()+dp(8);pullHint.setLayoutParams(plp);
                    }
                }
            }else applyBarInset();
            inset();
            if(want&&topBar instanceof GlassBar)((GlassBar)topBar).refreshBackdrop();
        }
        void applyBarInset(){
            if(topBar==null)return;
            ViewGroup.LayoutParams glp=topBar.getLayoutParams();
            if(glp==null)return;
            if(topPinned){
                boolean floating=topFloating;
                LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)glp;
                int side=floating?dp(14):0,m=floating?dp(8)+insetTop:0;
                if(lp.height!=0||lp.leftMargin!=side||lp.rightMargin!=side||lp.topMargin!=m){
                    lp.height=0;lp.leftMargin=side;lp.rightMargin=side;lp.topMargin=m;topBar.setLayoutParams(lp);
                }
                view.pinOverlay(topBar,topHeight+(floating?0:insetTop));
                // Positive Z ensures that the overlay wins touch dispatch above the list.
                topBar.setElevation(floating?dp(10):dp(1));
            }else{
                int h=topHeight+insetTop;
                if(glp.height!=h){glp.height=h;topBar.setLayoutParams(glp);}
            }
            int pt=topPinned&&topFloating?0:insetTop;
            if(topBar.getPaddingTop()!=pt)topBar.setPadding(topBar.getPaddingLeft(),pt,topBar.getPaddingRight(),topBar.getPaddingBottom());
        }
        /** Window insets changed: refresh the bar, list paddings and the note reader chrome. */
        void imeChanged(){
            if(editor!=null&&primary){int inset=imeUp?0:tabsReserve();if(view.getPaddingBottom()!=inset)pad(view,0,0,0,inset);}
            inset();
        }
        void insetChanged(){
            applyTopBarStyle();
            if(editor!=null&&primary)pad(view,0,0,0,imeUp?0:tabsReserve());
            inset();
            if(reader!=null)reader.applyBars();
        }
        void slideTop(boolean show){
            if(topBar==null||topHeight<=0||topRaised==show)return;
            topRaised=show;
            float shift=topShift();
            long ms=show?BAR_SHOW_MS:BAR_HIDE_MS;
            if(key.equals("home")){
                // The RecyclerView never moves or changes its viewport/padding under the finger.
                topBar.animate().translationY(show?0:-shift).setInterpolator(BAR_EASE).setDuration(ms)
                        .setUpdateListener(animation->{if(topBar instanceof GlassBar)((GlassBar)topBar).refreshBackdrop();}).start();
                return;
            }
            for(int i=0;i<view.getChildCount();i++)
                view.getChildAt(i).animate().translationY(show?0:-shift).setInterpolator(BAR_EASE).setDuration(ms).start();
            inset();
        }
        void buildHeader(){
            if(key.equals("home")){topBar=header;topHeight=dp(54);view.addView(header,MATCH,topHeight);return;}
            GlassBar bar=new GlassBar(a);pad(bar,primary?18:4,0,6,0);
            if(!primary)bar.addView(button(R.drawable.ic_back,"返回",NativeApp.this::back),dp(46),dp(46));
            TextView head=line(title,primary?23:18,ink,true);click(head,NativeApp.this::top);bar.addView(head,lp(0,MATCH,1));
            if(key.equals("mine"))bar.addView(button(R.drawable.shell_accounts,"切换账号",MainActivity::openSettingsWithAccounts),dp(46),dp(46));
            if(kind.equals("search"))bar.addView(button(R.drawable.shell_search,"修改搜索词",()->editSearch(title)),dp(46),dp(46));
            if(kind.equals("chat")||kind.equals("conversation"))bar.addView(button(R.drawable.shell_message,"官方消息",()->present("官方消息",false)),dp(44),dp(44));
            if(kind.equals("chat"))bar.addView(button(R.drawable.shell_bell,"全部通知",()->notifications(0)),dp(46),dp(46));
            if(!focusMode&&!key.equals("mine")&&!key.equals("discover")&&(grid||kind.equals("alert")||kind.equals("ai")))bar.addView(button(R.drawable.shell_site,"打开完整网页版",NativeApp.this::openSite),dp(44),dp(46));
            bar.addView(button(R.drawable.shell_refresh,"刷新",NativeApp.this::reload),dp(46),dp(46));
            if(primary)bar.addView(button(R.drawable.shell_settings,"设置",a::openSettings),dp(46),dp(46));
            topBar=bar;topHeight=dp(56);view.addView(bar,MATCH,topHeight);
        }
        void discovery(){
            LinearLayout row=box(false);pad(row,14,4,14,7);
            LinearLayout field=box(false);field.setBackground(round(fog,22));pad(field,12,0,10,0);
            field.addView(icon(R.drawable.shell_search,muted,0),dp(20),dp(20));
            EditText input=new EditText(a);input.setSingleLine(true);input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);input.setTextColor(ink);input.setHintTextColor(muted);input.setTextSize(15);input.setBackground(null);input.setHint("搜索笔记或用户");pad(input,8,0,0,0);
            input.setOnEditorActionListener((v,act,event)->{
                if(event!=null&&(event.getKeyCode()!=KeyEvent.KEYCODE_ENTER||event.getAction()!=KeyEvent.ACTION_DOWN||event.getRepeatCount()!=0))return false;
                if(event==null&&act!=EditorInfo.IME_ACTION_SEARCH)return false;
                hideKeys(input);input.clearFocus();search(input.getText().toString());return true;
            });
            field.addView(input,lp(0,MATCH,1));row.addView(field,lp(0,dp(42),1));
            LinearLayout.LayoutParams live=lp(WRAP,dp(42),0);live.leftMargin=dp(9);row.addView(chip("直播",true,NativeApp.this::live),live);view.addView(row,MATCH,WRAP);
        }
        void inbox(){
            LinearLayout row=box(false);pad(row,8,12,8,20);
            int[] colors={0xfffb4864,0xff4186f6,0xff13ac8d};
            for(int i=0;i<3;i++){
                final int j=i;LinearLayout action=box(true);action.setGravity(CENTER);
                ImageView icon=icon(symbols[i],Color.WHITE,11);icon.setBackground(round(colors[i],17));action.addView(icon,dp(48),dp(48));
                TextView name=line(category[i],13,ink,false);pad(name,0,9,0,0);name.setGravity(CENTER);action.addView(name,MATCH,WRAP);click(action,()->notifications(j));row.addView(action,lp(0,WRAP,1));
            }
            view.addView(row,MATCH,WRAP);View rule=new View(a);rule.setBackgroundColor(base);view.addView(rule,MATCH,dp(8));
            TextView recent=line("最近会话",16,ink,true);pad(recent,18,16,0,10);view.addView(recent,MATCH,WRAP);
        }
        void compose(){
            LinearLayout row=box(false);pad(row,12,8,12,8);editor=new EditText(a);editor.setBackground(round(fog,21));editor.setMaxLines(4);editor.setHint("输入消息");editor.setHintTextColor(muted);editor.setTextColor(ink);editor.setTextSize(15);pad(editor,14,9,14,9);
            row.addView(editor,lp(0,WRAP,1));LinearLayout.LayoutParams lp=lp(WRAP,dp(42),0);lp.leftMargin=dp(8);
            TextView send=chip("发送",true,()->{
                String message=editor.getText().toString().trim();if(message.isEmpty())return;
                if(blocked){login();return;}
                if(sending)return;
                if(kind.equals("conversation")&&!title.equals(recipient)){a.showToast("无法确认收件人，草稿已保留");return;}
                sending=true;pendingBody=message;pendingKey=items.isEmpty()?"":items.get(items.size()-1).optString("key");
                JSONObject req=new JSONObject();
                try{req.put("to",title);req.put("body",message);req.put("ai",kind.equals("ai"));}catch(JSONException ignored){sending=false;return;}
                source.action("send",req.toString(),ok->{
                    if(!ok){sending=false;a.showToast("暂时无法发送，草稿已保留");return;}
                    main.postDelayed(()->{if(sending&&current==this){sending=false;a.showToast("尚未确认发送，已保留草稿，请核对会话");}},4500);
                });
            });row.addView(send,lp);view.addView(row,MATCH,WRAP);if(primary)pad(view,0,0,0,imeUp?0:tabsReserve());
        }
        boolean atStart(){
            RecyclerView.LayoutManager lm=list.getLayoutManager();
            if(lm==null||list.getChildCount()==0)return true;
            View first=lm.findViewByPosition(0);
            if(first!=null&&lm.getDecoratedTop(first)>=list.getPaddingTop()-1)return true;
            return !list.canScrollVertically(-1);
        }
        void pullMove(MotionEvent e){
            pullTravel=Math.max(0f,Math.min(dp(108),(e.getRawY()-pullY)*.62f));
            list.setTranslationY(pullTravel);
            pullHint.setAlpha(Math.min(1f,pullTravel/dp(34)));
            pullHint.setText(pullTravel>=dp(34)?(refreshing?"松开后继续刷新":"松开刷新"):(refreshing?"正在刷新…":"下拉刷新"));
        }
        void pullEnd(MotionEvent e){
            if(e.getActionMasked()==MotionEvent.ACTION_UP)pullMove(e);
            boolean fire=e.getActionMasked()==MotionEvent.ACTION_UP&&pullTravel>=dp(34);
            AppLog.i("PullRefresh","gesture "+key+" accepted="+fire+" refreshing="+refreshing);
            pullActive=false;pullCandidate=false;
            list.animate().translationY(0).setDuration(160).setInterpolator(EASE).start();
            if(!fire){if(refreshing){pullHint.setText("正在刷新…");pullHint.setAlpha(1);}else pullHint.animate().alpha(0).setDuration(130).start();drainQueuedPull();return;}
            if(refreshing){queuedPull=true;pullHint.setText("正在刷新…");pullHint.setAlpha(1);AppLog.i("PullRefresh","queued "+key+" round "+pullRound);return;}
            queuedPull=false;beginPull();
        }
        void beginPull(){
            if(current!=this||closed||official||background||refreshing)return;
            main.removeCallbacks(startAgain);main.removeCallbacks(searchForFreshRows);main.removeCallbacks(fillFiltered);
            refreshing=true;pullRound++;pullMore=0;freshMoreScheduled=false;pullAt=SystemClock.elapsedRealtime();
            pullBefore.clear();if(key.equals("home")){pullBefore.addAll(homeSeenKeys);pullBefore.addAll(records.keySet());}
            suppressedRefreshKeys.clear();
            loadingMore=false;lastMore=0;continueAfterRestore=false;bottom(true);Haptics.play(a,Haptics.TAP);
            removeHint();pullHint.animate().cancel();pullHint.setText("正在刷新…");pullHint.setAlpha(1f);pullHint.bringToFront();
            AppLog.i("PullRefresh","begin "+key+" round "+pullRound+" old rows "+pullBefore.size());
            reload();
        }
        void cancelGesture(){
            pullCandidate=pullActive=false;pullTravel=0;list.animate().cancel();list.setTranslationY(0);
            if(pullHint!=null){pullHint.animate().cancel();pullHint.setAlpha(refreshing?1:0);
                if(refreshing)pullHint.setText("正在刷新…");}
        }
        void resetPull(){
            if(pullHint==null)return;
            main.removeCallbacks(startAgain);main.removeCallbacks(searchForFreshRows);
            queuedPull=gestureCanceled=false;refreshing=false;freshMoreScheduled=false;pullBefore.clear();suppressedRefreshKeys.clear();
            cancelGesture();
        }
        void drainQueuedPull(){
            main.removeCallbacks(startAgain);
            if(queuedPull&&!refreshing&&!pullCandidate&&!pullActive&&!pinching)main.postDelayed(startAgain,120);
        }
        void scheduleFreshRows(long delay){
            if(freshMoreScheduled)return;freshMoreScheduled=true;main.postDelayed(searchForFreshRows,delay);
        }
        void finishPull(){finishPull("received");}
        void finishPull(String result){
            if(!refreshing)return;
            refreshing=false;freshMoreScheduled=false;pullBefore.clear();main.removeCallbacks(searchForFreshRows);
            AppLog.i("PullRefresh",key+" "+result+" round "+pullRound+" elapsed "+(SystemClock.elapsedRealtime()-pullAt)+"ms");
            // A new finger can already be dragging when the previous request completes.
            // Keep candidate/active/origin untouched until UP/CANCEL ends that gesture.
            if(!pullActive&&!pullCandidate){
                list.animate().cancel();list.setTranslationY(0);
                pullHint.animate().cancel();pullHint.setAlpha(0);
            }
            drainQueuedPull();
        }
        void pullFailed(String reason){
            replace=false;complete=true;loadingMore=false;
            AppLog.i("PullRefresh","preserved "+items.size()+" visible rows: "+reason);
            main.removeCallbacks(timeout);removeHint();finishPull("no new rows");
            if(!pullActive&&!pullCandidate&&!queuedPull){pullHint.setText(reason);pullHint.setAlpha(1f);
                final int round=pullRound;
                main.postDelayed(()->{if(round==pullRound&&!refreshing&&!pullCandidate&&!pullActive)pullHint.animate().alpha(0).setDuration(180).start();},1400);}
        }
        void inset(){if(list!=null){
            int side=grid?dp(3):0;
            int top=side;
            if(topOverlayContent)top=topReserve()+dp(2);
            int shift=topShift();
            int bottom=dp(6)+(imeUp?0:insetBottom);
            if(!imeUp&&primary&&editor==null&&(key.equals("home")||!hideTabs))
                bottom=tabsReserve()+(grid?shift:0)+dp(6);
            if(list.getPaddingLeft()!=side||list.getPaddingTop()!=top||list.getPaddingRight()!=side||list.getPaddingBottom()!=bottom)
                list.setPadding(side,top,side,bottom);
        }}
        void resize(){if(list!=null&&grid){((StaggeredGridLayoutManager)list.getLayoutManager()).setSpanCount(spans());adapter.notifyDataSetChanged();}if(reader!=null)reader.resize();}
        void waitData(){
            if(reader!=null)reader.beginNoteLoading();
            finishMore();moreEnd=false;
            main.removeCallbacks(emptyInbox);pendingEmpty="";
            epoch++;attempts=0;requested=false;videoFallback=false;blocked=false;complete=false;main.removeCallbacks(timeout);main.postDelayed(timeout,kind.equals("search")?22500:15500);
            if(kind.equals("search")){
                cancelSearchFill();searchFillRounds=searchSteps=0;searchPageStarted=0;searchRetryRequired=false;
                searchTail.set(list,"",false);
                SearchDiagnostics.event("start",focusMode?1:0,root.getWidth(),root.getHeight(),section.equals("用户")?1:0);
            }
            if(kind.equals("alert")){
                // The three notification categories are lists, not grids. Refresh painted rows
                // in place; a switch has already removed the old category's rows.
                if(items.isEmpty())skeleton();else removeHint();
            }else if(reader==null&&!refreshing&&(items.isEmpty()||replace&&!key.equals("mine"))){
                if(grid)skeleton();else status("正在加载…","","",null);
            }
            if(refreshing)pullHint.bringToFront();
        }
        boolean hasContent(){return !items.isEmpty()||intro.getChildCount()>0;}
        void skeleton(){
            String dest=section.isEmpty()?(channel.isEmpty()?title:channel):section;
            String label="正在加载"+dest;
            if(hint instanceof BrandLoading){((BrandLoading)hint).setLabel(label);return;}
            removeHint();hint=new BrandLoading(a,paper,accent,muted,label);
            content.addView(hint,MATCH,MATCH);
        }
        void removeHint(){if(hint!=null){content.removeView(hint);hint=null;}}
        void status(String title,String sub,String label,Runnable fn){
            if(fn!=null)finishPull("status");
            if(hint!=null&&title.equals(hint.getTag()))return;
            removeHint();LinearLayout state=box(true);state.setTag(title);state.setGravity(CENTER);pad(state,24,16,24,primary?70:20);
            if(fn==null){ProgressBar spin=new ProgressBar(a);spin.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(accent));state.addView(spin,dp(28),dp(28));}
            else{ImageView icon=icon(kind.equals("profile")?R.drawable.shell_me:kind.equals("chat")?R.drawable.shell_message:kind.equals("alert")?R.drawable.shell_bell:R.drawable.n_discover,accent,17);icon.setBackground(round(soft,40));state.addView(icon,dp(72),dp(72));}
            TextView h=text(title,17,ink,true);h.setGravity(CENTER);pad(h,0,16,0,0);state.addView(h);
            if(!sub.isEmpty()){TextView m=text(sub,14,muted,false);m.setGravity(CENTER);pad(m,0,8,0,0);state.addView(m);}
            if(fn!=null){TextView action=chip(label,false,fn);action.setTextColor(ThemeColor.onPrimary(accent));action.setBackground(round(accent,24));LinearLayout.LayoutParams l=lp(dp(136),dp(44),0);l.topMargin=dp(22);state.addView(action,l);}
            if(fn!=null&&"重新加载".equals(label)&&(!focusMode||kind.equals("search"))){
                TextView fallback=chip(focusMode?"查看官方搜索":"查看官方页面",false,
                        focusMode?NativeApp.this::openFocusSearchPage:NativeApp.this::openSite);
                LinearLayout.LayoutParams more=lp(WRAP,dp(42),0);more.topMargin=dp(10);state.addView(fallback,more);
            }
            ScrollView scroller=new ScrollView(a);scroller.setTag(title);scroller.setBackgroundColor(paper);scroller.setClickable(true);scroller.setFillViewport(true);scroller.addView(state,MATCH,WRAP);hint=scroller;content.addView(hint,MATCH,MATCH);
        }
        void sourceProblem(String reason,int code){
            if(closed||official||background||current!=this)return;
            if(kind.equals("search")&&!complete&&!blocked&&!hasContent()&&"http".equals(reason)&&code==404&&alternateSearch())return;
            AppLog.i("Page","problem key="+key+" reason="+reason+" code="+code+" content="+hasContent()+" hint="+(hint!=null));
            if(blocked){if(hint==null)gate(false);return;}
            finishMore();main.removeCallbacks(timeout);main.removeCallbacks(emptyInbox);
            SourceIssue issue=SourceIssue.forReason(reason,code);
            // Keep confirmed rows instead of replacing a good list with an error screen.
            if(kind.equals("search")&&hasContent()&&reader==null){
                // A late transport failure must not replace confirmed results (or call
                // the HOME-specific pull hint, which search does not own).
                complete=true;replace=false;removeHint();searchRetryRequired=true;
                searchTail.set(list,"加载失败，已保留结果 · 点击重试",true);
                SearchDiagnostics.event("error",code,records.size(),items.size(),searchFillRounds);return;
            }
            if(hasContent()&&reader==null){if(refreshing||replace||hint instanceof BrandLoading){pullFailed(issue.title+"，已保留原内容");}return;}
            finishPull("source error");applyingFilters=false;
            if(reader!=null){if(!complete)reader.problem(issue.title+"。"+issue.detail,false);return;}
            if(kind.equals("search")&&reason.isEmpty()&&searchRouteKnown){
                status("搜索结果暂未返回","官方搜索页面已打开，但尚未返回这个关键词的可显示内容。可以重新加载。","重新加载",NativeApp.this::reload);return;
            }
            String detail=focusMode?focusIssue(reason,code,issue):issue.detail;
            status(issue.title,detail,"重新加载",NativeApp.this::reload);
        }
        void unavailable(){
            if(kind.equals("alert")&&!items.isEmpty()&&!blocked){pullFailed("刷新失败，已保留通知");return;}
            applyingFilters=false;
            if(reader!=null){reader.problem("暂时无法读取笔记",false);return;}
            if(items.isEmpty()||replace){
                String name=!section.isEmpty()?section:kind.equals("chat")?"会话列表":kind.equals("alert")?"通知":kind.equals("search")?"搜索结果":kind.equals("live")?"直播列表":kind.equals("conversation")?"会话":channel.isEmpty()?title:channel;
                if(key.equals("mine")&&!section.isEmpty()){
                    status(name+"暂未加载","请重新加载当前栏目，或在官方页面确认登录状态及栏目是否可见","重新加载",NativeApp.this::reload);
                }else status(name+"未加载成功","请检查网络连接，或重新加载这个页面","重新加载",NativeApp.this::reload);
            }
        }
        void clear(){finishMore();moreEnd=false;continueAfterRestore=false;records.clear();items.clear();adapter.notifyDataSetChanged();
            if(kind.equals("search")){cancelSearchFill();searchFillRounds=searchSteps=0;searchRetryRequired=false;searchTail.set(list,"",false);}
        }
        void forgetAlerts(){
            if(!kind.equals("alert"))return;
            main.removeCallbacks(emptyInbox);pendingEmpty="";clear();complete=false;replace=true;
            if(current==this&&!official&&!closed)skeleton();
        }
        void clearProfile(){intro.removeAllViews();personSig="";minePerson=null;}
        void finishMore(){
            if(!loadingMore&&(pageFooter==null||!pageFooter.requested()))return;
            moreTicket++;loadingMore=false;oldListKeys=null;
            if(pageFooter!=null)pageFooter.setPending(list,false);
        }
        // Search-only initial-window fill. Keep the full prior 295 home path
        // (including its original scroll threshold and timing) intact.
        private void scheduleSearchFill(long delay){
            if(!kind.equals("search")||searchTail==null||closed||official||background||current!=this||!complete||replace||
                    blocked||loadingMore||moreEnd||searchRetryRequired||searchFillRounds>=3||items.isEmpty()&&records.isEmpty())return;
            if(!searchFillQueued){searchFillQueued=true;main.postDelayed(searchAutoFill,delay);}
        }
        private void fillSearchViewport(){
            if(current!=this||closed||official||background||imeUp||!complete||replace||blocked||loadingMore||moreEnd||searchRetryRequired||searchFillRounds>=3||
                    list.getHeight()<dp(120)||list.isComputingLayout()||list.getScrollState()!=RecyclerView.SCROLL_STATE_IDLE)return;
            boolean scrollable=list.canScrollVertically(1)||list.canScrollVertically(-1);
            SearchDiagnostics.event("layout",items.size(),records.size(),list.getHeight(),scrollable?1:0);
            // Layout callbacks, not a guessed count, decide if there is a usable first screen.
            if(!scrollable)searchMore(true);
        }
        private void retrySearchMore(){
            if(current!=this||closed||background||official||blocked)return;
            SearchDiagnostics.event("retry",0,records.size(),items.size(),searchFillRounds);
            searchRetryRequired=false;searchFillRounds=0;
            if(!source.ready()||!source.loadError().isEmpty()||!searchRouteKnown){reload();return;}
            searchMore(false);
        }
        private void searchMore(boolean automatic){
            if(current!=this||closed||background||official||blocked||loadingMore||moreEnd||!complete||replace||searchRetryRequired||
                    !searchRouteKnown||automatic&&searchFillRounds>=3)return;
            if(!source.ready()||!source.loadError().isEmpty()){
                searchFailed(7,"当前搜索页面尚未就绪 · 点击重试");return;
            }
            cancelSearchFill();if(automatic)searchFillRounds++;else searchFillRounds=0;
            loadingMore=true;searchSteps=0;searchPageStarted=SystemClock.elapsedRealtime();
            int pageEpoch=epoch,request=++moreTicket;OfficialSource active=source;
            searchTail.set(list,"",false);
            if(!items.isEmpty())pageFooter.setPending(list,true);else skeleton();
            SearchDiagnostics.event("more",automatic?1:0,records.size(),items.size(),searchFillRounds);
            searchStep(pageEpoch,request,active);
            main.postDelayed(()->{
                if(validSearchMore(pageEpoch,request,active))searchFailed(8,"暂未加载到更多搜索结果 · 点击重试");
            },11000);
        }
        private boolean validSearchMore(int pageEpoch,int request,OfficialSource active){
            return pageEpoch==epoch&&request==moreTicket&&loadingMore&&source==active&&current==this&&!closed&&!official&&!background&&!blocked;
        }
        private void searchStep(int pageEpoch,int request,OfficialSource active){
            if(!validSearchMore(pageEpoch,request,active))return;
            if(++searchSteps>10)return; // bounded ordinary scrolling per explicit next-page request
            active.searchContinue(title,section,result->{
                if(!validSearchMore(pageEpoch,request,active))return;
                String state=result==null?"none":result.optString("state","none");
                int code=Arrays.asList("none","step","edge","button","busy","end","blocked").indexOf(state);
                SearchDiagnostics.event("motion",Math.max(0,code),result==null?0:result.optInt("range"),result==null?0:result.optInt("top"),searchSteps);
                if("end".equals(state)){moreEnd=true;finishMore();showSearchEnd();return;}
                if("blocked".equals(state)){
                    searchRouteKnown=false;searchFailed(6,"官方搜索页面已变化 · 点击重试");return;
                }
                // Move in viewport-sized steps for virtual lists; after a real
                // end scroll or click, wait for its response, never spam it.
                if("step".equals(state)||"busy".equals(state))
                    main.postDelayed(()->searchStep(pageEpoch,request,active),"busy".equals(state)?1100:600);
                else if("none".equals(state)&&searchSteps<2)
                    main.postDelayed(()->searchStep(pageEpoch,request,active),1600);
            });
        }
        private void searchFailed(int reason,String title){
            if(!kind.equals("search")||current!=this||closed||official||blocked)return;
            finishMore();cancelSearchFill();searchRetryRequired=true;
            SearchDiagnostics.event("error",reason,records.size(),items.size(),searchFillRounds);
            if(items.isEmpty())status("搜索结果尚未返回","官方暂未提供更多可显示内容，已保留本次搜索。","重新加载",NativeApp.this::reload);
            else{removeHint();searchTail.set(list,title,true);}
        }
        private void showSearchEnd(){
            if(!kind.equals("search")||searchTail==null||items.isEmpty())return;
            cancelSearchFill();searchRetryRequired=false;
            searchTail.set(list,"已显示全部搜索结果",false);
            SearchDiagnostics.event("end",0,records.size(),items.size(),searchFillRounds);
        }
        private void searchRecordsChanged(int oldCount){
            if(!kind.equals("search"))return;
            if(records.size()>oldCount){
                SearchDiagnostics.event("complete",records.size(),items.size(),searchPageStarted==0?0:(int)(SystemClock.elapsedRealtime()-searchPageStarted),searchFillRounds);
                searchRetryRequired=false;searchTail.set(list,"",false);
            }
            if(moreEnd){showSearchEnd();return;}
            if(searchFillRounds>=3){
                // Bound automatic fill only. Test the actual new layout before
                // presenting a manual continuation; don't overwrite full results.
                list.postOnAnimation(()->{
                    if(current!=this||loadingMore||moreEnd||searchRetryRequired||searchFillRounds<3||closed||official)return;
                    if(!list.canScrollVertically(1)&&!list.canScrollVertically(-1)){
                        searchRetryRequired=true;
                        if(items.isEmpty())status("暂无符合筛选的搜索结果","已浏览多页，可调整筛选或重新加载","重新加载",NativeApp.this::reload);
                        else searchTail.set(list,"可继续加载搜索结果 · 点击加载",true);
                    }
                });return;
            }
            scheduleSearchFill(650);
        }
        void more(){
            if(kind.equals("search")){searchMore(false);return;}
            long now=SystemClock.elapsedRealtime();
            if(pageFooter==null||current!=this||background||official||closed||blocked||!complete||refreshing||loadingMore||moreEnd||now-lastMore<1300)return;
            lastMore=now;
            if(!source.matches(url)){continueAfterRestore=true;connect(this,true);return;}
            requestMore();
        }
        void requestMore(){
            if(pageFooter==null||loadingMore||moreEnd||blocked||closed||background||official||current!=this||refreshing)return;
            loadingMore=true;int token=++moreTicket,ticket=epoch;
            if(!grid){oldListKeys=new HashSet<>();for(JSONObject row:items)oldListKeys.add(row.optString("key"));}
            source.action("more",kind,ok->{
                if(ticket!=epoch||token!=moreTicket||!loadingMore||current!=this)return;
                if(!ok){finishMore();showHomeFilteredEmpty();return;}
                if(!items.isEmpty())pageFooter.setPending(list,true);else if(key.equals("home"))skeleton();
            });
            // One outstanding request. Ignore repeated snapshots of the same rows,
            // then release on new identities, an official end/error or a bounded retry deadline.
            main.postDelayed(()->{if(ticket==epoch&&token==moreTicket){finishMore();showHomeFilteredEmpty();}},6800);
        }
        void stop(){searchDomPending=false;finishMore();epoch++;columnVersion++;main.removeCallbacks(fillFiltered);cancelSearchFill();resetPull();main.removeCallbacks(emptyInbox);sending=false;main.removeCallbacks(timeout);
            if(key.equals("mine")){intro.animate().cancel();intro.setAlpha(1f);intro.setTranslationY(0);profileAppeared=false;}
            if(reader!=null)reader.pause();if(list!=null)list.stopScroll();
        }
        void dispose(){stop();if(reader!=null)reader.release();}
        void gate(boolean verify){
            finishMore();resetPull();main.removeCallbacks(timeout);main.removeCallbacks(emptyInbox);
            if(!grid||key.equals("mine")||kind.equals("search")&&section.equals("用户")){clear();clearProfile();}
            String message=red()?"登录后查看 RED 视频":kind.equals("chat")?"登录后查看消息":kind.equals("alert")?"登录后查看通知":kind.equals("search")?"登录后查看搜索结果":kind.equals("live")?"登录后查看直播":"登录后继续浏览";
            status(verify?"需要官方验证":message,verify?"完成验证后，点完成返回":kind.equals("search")?"登录后点完成，将重新搜索「"+title+"」":"在官方页面登录后，点完成返回",verify?"去验证":"去登录",NativeApp.this::login);
        }
        void selectOption(String op,String name){
            if(requested||attempts>=4||name.isEmpty())return;
            requested=true;int ticket=epoch,attempt=++attempts;
            main.postDelayed(()->{
                if(ticket!=epoch||current!=this||official||closed||!requested||attempts!=attempt)return;
                source.action(op.equals("search")?"searchTab":op,name,ok->{
                    if(ticket!=epoch||current!=this||closed||official||attempts!=attempt)return;
                    main.postDelayed(()->{
                        if(ticket!=epoch||current!=this||closed||official||!requested||attempts!=attempt)return;
                        requested=false;source.refresh();
                    },ok?900:380);
                });
            },attempt==1?0:180);
        }
        boolean acceptSection(JSONObject d){
            JSONArray labels=d.optJSONArray("tabs");
            boolean alerts=kind.equals("alert");
            if(labels==null||labels.length()==0)return !alerts&&(section.isEmpty()||section.equals("笔记"));
            String[] names=strings(labels);
            int active=d.optInt("tab",-1);
            String actual=labels.optString(active,"");
            if(section.isEmpty())section=actual.isEmpty()?names[0]:actual;
            String[] shown=alerts?category:kind.equals("search")?searchLabels():key.equals("mine")?personalTabs:names;
            int index=Arrays.asList(shown).indexOf(section);
            if(index>=0)renderOptions(shown,index);
            if(!section.equals(actual)){
                if(d.optBoolean("ready")&&Arrays.asList(names).contains(section))selectOption(kind,section);
                return false;
            }
            requested=false;
            return !d.optBoolean("pending");
        }
        private String focusIssue(String error,int code,SourceIssue issue){
            if("network".equals(error))return "连接失败或请求超时，请检查网络后重新加载。";
            if("http".equals(error)&&(code==401||code==403))return "官方页面未允许访问。可返回普通模式确认官方登录状态后再搜索。";
            if("http".equals(error)&&code>=400&&code<500&&code!=429)return "服务器返回 HTTP "+code+"。请重新加载或稍后重试。";
            if("compat".equals(error))return "请更新系统 WebView 或提供内核的浏览器后重新搜索。";
            if(!"tls".equals(error)&&!"http".equals(error)&&!"render".equals(error))return "官方页面尚未返回此搜索词的内容。请重新加载。";
            return issue.detail;
        }
        private boolean searchAddressMatches(JSONObject d){
            String raw=d.optString("rawQuery"),decoded=d.optString("query");
            if(!raw.isEmpty()||!decoded.isEmpty())return SearchTerm.matches(title,raw,decoded);
            return d.optBoolean("searchScope")&&SearchTerm.equivalent(title,d.optString("searchInput"));
        }
        private boolean searchQueryMatches(JSONObject d){
            if(!searchAddressMatches(d)||d.optBoolean("searchStale"))return false;
            String input=d.optString("searchInput"),rendered=d.optString("searchResultKeyword");
            if(!input.isEmpty()&&!SearchTerm.equivalent(title,input))return false;
            return rendered.isEmpty()||SearchTerm.equivalent(title,rendered);
        }
        // Both currently used, same-origin search routes are ordinary public site navigations.
        // The alternate URL is attempted only after a confirmed route problem, never a network,
        // security, verification, rate-limit or service error.
        private boolean alternateSearch(){
            if(!kind.equals("search")||searchAlternate||searchDomPending||complete||blocked||closed||official||current!=this)return false;
            searchAlternate=true;url=searchUrl(title,true);inline=false;
            AppLog.i("SearchRoute","retry canonical search route");
            renewSearchDeadline();source.navigate(url);return true;
        }
        private void renewSearchDeadline(){
            main.removeCallbacks(timeout);main.postDelayed(timeout,22500);
        }
        // The server sometimes redirects a cold search to its landing route. If it does
        // so even on the canonical URL, submit the explicit pending query once through the
        // real site's own search input/button. Its home cards are never accepted by this Page.
        private void submitRedirectedSearch(){
            if(searchDomAttempted||searchDomPending||blocked||closed||official||current!=this)return;
            searchDomAttempted=searchDomPending=true;int ticket=epoch;OfficialSource src=source;
            AppLog.i("SearchRoute","official search entry handoff");
            renewSearchDeadline();src.expectSearch(url);
            src.action("search",title,ok->{
                if(ticket!=epoch||current!=this||closed||official||source!=src||blocked||!searchDomPending)return;
                if(!ok){
                    searchDomPending=false;main.removeCallbacks(timeout);
                    status("搜索暂未打开","官方搜索入口当前不可用，请重新加载。","重新加载",NativeApp.this::reload);
                }
            });
            // A navigation can invalidate the action callback. A matching new page clears
            // the pending flag; if it never arrives, stop at a finite, actionable error.
            main.postDelayed(()->{
                if(ticket!=epoch||current!=this||closed||official||source!=src||blocked||!searchDomPending)return;
                searchDomPending=false;main.removeCallbacks(timeout);
                status("搜索暂未打开","官方搜索未返回该关键词的页面，请重新加载。","重新加载",NativeApp.this::reload);
            },12500);
        }
        private boolean waitForSearchRoute(JSONObject d,String path){
            if(!kind.equals("search"))return false;
            // Never try a different route or form in response to an official
            // login/verification/security restriction.
            if(d.optBoolean("searchRestricted")){
                blocked=true;searchDomPending=false;main.removeCallbacks(timeout);
                status("官方页面暂时限制访问","请确认官方登录状态或稍后重试。不会自动绕过限制。","重新加载",NativeApp.this::reload);
                return true;
            }
            if(blocked){searchDomPending=false;gate(d.optBoolean("verify"));return true;}
            if(searchPath(path)&&searchAddressMatches(d)){
                searchRouteKnown=true;
                // The URL may have changed before the visible results do. Wait
                // for current-keyword input and real list evidence rather than
                // switching routes or exposing the previous keyword.
                if(!searchQueryMatches(d))return true;
                searchDomPending=false;
                return false;
            }
            if(complete||!d.optBoolean("ready")||searchDomPending)return true;
            boolean homePath="/explore".equals(path)||"/explore/".equals(path)||"/".equals(path);
            boolean wrongRoute=homePath||path.startsWith("/404")||searchPath(path);
            if(wrongRoute&&alternateSearch())return true;
            if(homePath&&d.optBoolean("searchReady")&&!searchDomAttempted)submitRedirectedSearch();
            else if(path.startsWith("/404")){main.removeCallbacks(timeout);unavailable();}
            return true;
        }
        void accept(JSONObject d){
            if(current!=this||official||closed)return;
            if(d==null||d.has("loadError")||d.optBoolean("adapterError")){
                AppLog.i("Page","diagnostic key="+key+" d="+(d==null?"null":d.has("loadError")?d.optString("loadError"):"adapterError"));
                sourceProblem(d==null?"empty":d.optString("loadError","empty"),d==null?0:d.optInt("errorCode"));return;
            }
            String path=d.optString("path");
            boolean verify=d.optBoolean("verify");blocked=d.optBoolean("blocked")||verify;
            // Neither the account snapshot nor card rows from a search redirect may
            // become the native result; first confirm the actual keyword/route.
            if(kind.equals("search")){
                JSONObject m=d.optJSONObject("searchMetrics");
                if(m!=null)SearchDiagnostics.event("snapshot",m.optInt(section.equals("用户")?"users":"links"),m.optInt("rows"),m.optInt("scopes"),m.optInt("ms"));
            }
            if(waitForSearchRoute(d,path))return;
            remember(d);
            if(key.equals("mine")&&(d.optBoolean("guest")||d.optBoolean("verify")||d.optBoolean("blocked"))){blocked=true;gate(d.optBoolean("verify"));return;}
            if(key.equals("mine")&&!accountUrl.isEmpty()&&!Objects.equals(Uri.parse(accountUrl).getPath(),Uri.parse(url).getPath())){connect(this,false);return;}
            if(reader!=null){
                if(blocked)reader.stopBlockedVideo();
                JSONObject note=d.optJSONObject("note");
                if(!complete&&note==null&&d.optBoolean("unavailable")){
                    complete=true;reader.problem("原文当前无法打开，可点右上角查看原文",false);return;
                }
                boolean playable=note!=null&&note.optBoolean("isVideo")&&(note.optBoolean("playerReady")||
                        note.optJSONArray("playback")!=null&&note.optJSONArray("playback").length()>0);
                boolean album=note!=null&&note.optJSONArray("images")!=null&&note.optJSONArray("images").length()>0;
                if(note!=null&&(playable||album||!note.optString("author").isEmpty()||!note.optString("desc").isEmpty()||!note.optString("title").isEmpty())){
                    String expected=Uri.parse(url).getLastPathSegment();
                    if(expected!=null&&!expected.isEmpty()&&!path.replaceAll("/$","").endsWith("/"+expected))return;
                    complete=true;reader.receive(note);
                }
                if(blocked&&!complete)reader.problem(verify?"请完成官方验证":"登录后继续阅读",true);
                return;
            }
            JSONArray rows=d.optJSONArray("rows");boolean any=rows!=null&&rows.length()>0;
            String wanted=Uri.parse(url).getPath().replaceAll("/$","");
            boolean matches=path.replaceAll("/$","").equals(wanted)||((kind.equals("chat")||kind.equals("conversation"))&&(path.startsWith("/chat")||path.startsWith("/im/")||path.startsWith("/message/")));
            if(kind.equals("search")&&searchPath(path)&&searchPath(wanted))matches=true;
            if(!matches){
                if(red()&&path.startsWith("/red_video/")&&d.optBoolean("redVideo")&&!complete&&!any){
                    status("RED 视频","当前为连续播放模式","进入视频流",NativeApp.this::openSite);
                    complete=true;return;
                }
                if(path.matches("/(explore|red_video|search_result|discovery/item)/[^/]+/?")&&grid)return;
                if(blocked||(d.optBoolean("guest")&&path.equals("/explore")&&!kind.equals("feed"))){blocked=true;gate(verify);}
                else if(path.startsWith("/404")&&d.optBoolean("ready")&&!complete)unavailable();
                return;
            }
            if(verify||(key.equals("mine")||kind.equals("alert"))&&d.optBoolean("guest")||blocked&&(!grid||key.equals("mine")||kind.equals("search")&&section.equals("用户")||(!any&&!d.optBoolean("pending")&&!channelsPage()))){blocked=true;gate(verify);return;}
            if(red()&&d.optBoolean("redVideo")&&!any&&!blocked){
                complete=true;finishPull();main.removeCallbacks(timeout);
                status("RED 视频","当前为连续播放模式","进入视频流",NativeApp.this::openSite);
                return;
            }
            if(kind.equals("profile")){
                JSONObject person=d.optJSONObject("person");if(person!=null&&!person.optString("name").isEmpty())renderPerson(person);
            }
            if(d.optBoolean("sectionUnavailable")&&!key.equals("home")&&d.optString("switchTarget").equals(channelsPage()?channel:section)){
                if(blocked){gate(verify);return;}
                if(kind.equals("profile")&&attempts<2){
                    requested=false;selectOption(kind,section);
                }
                // Slow official responses can still arrive after the initial
                // handoff. Keep the retry deadline and never show stale rows.
                return;
            }
            if(kind.equals("search")&&!searchQueryMatches(d))return;
            if((kind.equals("profile")||kind.equals("alert")||kind.equals("search"))&&!acceptSection(d))return;
            if(applyingFilters&&kind.equals("search")&&section.equals("笔记")){
                JSONObject result=d.optJSONObject("filterResult");
                if(result==null)return;
                applyingFilters=false;resolveFilters(result);
            }
            if(kind.equals("chat")||kind.equals("alert")){
                String empty=d.optString("empty");
                if(!any&&!blocked&&!empty.isEmpty()){
                    if(d.optBoolean("guest")){blocked=true;gate(false);return;}
                    if(!empty.equals(pendingEmpty)){
                        pendingEmpty=empty;main.removeCallbacks(emptyInbox);
                        main.postDelayed(emptyInbox,d.optBoolean("accountReady")?750:4200);
                    }
                    return;
                }
                pendingEmpty="";main.removeCallbacks(emptyInbox);
            }
            if(channelsPage()&&!red()&&!key.equals("home")){
                JSONArray labels=d.optJSONArray("channels");
                if(labels!=null&&labels.length()>0){
                    int selected=d.optInt("index",-1);String actual=labels.optString(selected,"");
                    if(channel.isEmpty()&&!actual.isEmpty())channel=actual;
                    int target=Arrays.asList(strings(labels)).indexOf(channel);
                    if(target>=0||channel.isEmpty())renderOptions(strings(labels),Math.max(0,target));
                    if(!channel.isEmpty()&&!channel.equals(actual)){
                        if(d.optBoolean("ready")&&target>=0)selectOption("channel",channel);
                        if(blocked&&attempts>=4)gate(false);
                        return;
                    }
                    requested=false;
                }else if(!channel.isEmpty())return;
            }
            if(d.optBoolean("pending")){
                if(kind.equals("feed")&&"视频".equals(channel)&&!red()&&!videoFallback){
                    videoFallback=true;int ticket=epoch;
                    main.postDelayed(()->{
                        if(ticket!=epoch||current!=this||closed||official||complete||!videoFallback)return;
                        videoFallback=false;
                        status("视频频道暂未更新","可直接浏览官方视频流","打开 RED 视频",NativeApp.this::openRed);
                    },3800);
                }
                return;
            }
            videoFallback=false;
            if(blocked&&!any){if(!complete||items.isEmpty())gate(verify);return;}
            if(editor!=null){
                recipient=d.optString("recipient");
                // 收件人头部节点改版时 recipient 会为空；空值不应丢弃整个会话内容。
                if(kind.equals("conversation")&&!recipient.isEmpty()&&!title.equals(recipient))return;
                if(kind.equals("conversation")&&!any&&!recipient.isEmpty()){
                    complete=true;removeHint();
                }
            }
            if(pageFooter!=null){
                moreEnd=d.optBoolean("pageEnd");
                if(moreEnd||!any&&!d.optString("empty").isEmpty()){finishMore();if(kind.equals("search")&&moreEnd)showSearchEnd();}
            }
            if(any){
                if(refreshing&&key.equals("home")&&!pullBefore.isEmpty()){
                    // A genuine new document can still contain the same recommendation IDs.
                    // Keep the old cards painted until the official feed produces unseen ones.
                    JSONArray fresh=new JSONArray();
                    for(int i=0;i<rows.length();i++){
                        JSONObject row=rows.optJSONObject(i);
                        if(row!=null&&!row.optString("key").isEmpty()&&!row.optString("cover").isEmpty()&&!pullBefore.contains(row.optString("key"))&&allowsRefreshCard(row))fresh.put(row);
                    }
                    if(fresh.length()==0){
                        if(pullMore==0&&!freshMoreScheduled){AppLog.i("PullRefresh","duplicate or filtered official rows "+rows.length());} 
                        if(pullMore==0)scheduleFreshRows(400);
                        return;
                    }
                    suppressedRefreshKeys.addAll(pullBefore);rows=fresh;
                    AppLog.i("PullRefresh","fresh recommendation rows "+fresh.length());
                }
                if(hint!=null)AppLog.i("Page","rows clear hint key="+key+" rows="+rows.length()+" replace="+replace);
                complete=true;removeHint();if(refreshing)AppLog.i("PullRefresh","accepted official rows "+rows.length());finishPull();
                if(replace){
                    if(key.equals("home")&&grid){
                        StaggeredGridLayoutManager lm=new StaggeredGridLayoutManager(spans(),RecyclerView.VERTICAL);
                        lm.setGapStrategy(StaggeredGridLayoutManager.GAP_HANDLING_NONE);list.setLayoutManager(lm);
                        clear();
                    }else if(grid){records.clear();}
                    else clear();
                    replace=false;if(pageFooter!=null)moreEnd=d.optBoolean("pageEnd");
                }
                main.removeCallbacks(timeout);
                if(grid){
                    int count=items.size();merge(rows);if(key.equals("home"))maybeWarm();
                    if(continueAfterRestore){
                        continueAfterRestore=false;
                        if(count==items.size())requestMore();
                    }
                }else{
                    records.clear();items.clear();
                    for(int i=0;i<rows.length();i++){
                        JSONObject row=rows.optJSONObject(i);if(row==null)continue;items.add(row);
                        if(loadingMore&&oldListKeys!=null&&!oldListKeys.contains(row.optString("key")))finishMore();
                    }
                    adapter.notifyDataSetChanged();
                    if(editor!=null){
                        list.scrollToPosition(Math.max(0,items.size()-1));
                        if(sending&&!items.isEmpty()){
                            JSONObject last=items.get(items.size()-1);
                            if(!pendingKey.equals(last.optString("key"))&&last.optBoolean("mine")&&last.optString("body").equals(pendingBody)&&editor.getText().toString().trim().equals(pendingBody)){
                                editor.setText("");sending=false;
                            }
                        }
                    }
                }
            }else if(!d.optString("empty").isEmpty()){
                if(refreshing&&key.equals("home")&&hasContent()){pullFailed("官方暂未返回新内容");return;}
                complete=true;replace=false;clear();status(d.optString("empty"),"","刷新",NativeApp.this::reload);
            }else if(kind.equals("ai")){
                complete=true;status("向点点提问","在下方输入你想了解的内容","官方登录",NativeApp.this::login);
            }else if(kind.equals("profile")&&intro.getChildCount()>0&&items.isEmpty()&&!replace&&!refreshing)removeHint();
        }
        String[] strings(JSONArray labels){String[] names=new String[labels.length()];for(int i=0;i<names.length;i++)names[i]=labels.optString(i);return names;}
        TextView followButton;
        void renderPerson(JSONObject obj){
            if(key.equals("mine"))minePerson=obj;String sig=obj.toString();if(personSig.equals(sig))return;
            boolean reveal=key.equals("mine")&&current==this&&!profileAppeared&&intro.getChildCount()==0&&
                    (Build.VERSION.SDK_INT<26||android.animation.ValueAnimator.areAnimatorsEnabled());
            personSig=sig;intro.removeAllViews();
            LinearLayout bio=box(false);pad(bio,17,13,17,12);
            ImageView avatar=photo(50);images.load(avatar,obj.optString("avatar"),220,false);bio.addView(avatar,dp(72),dp(72));
            LinearLayout labels=box(true);pad(labels,15,0,0,0);labels.addView(line(obj.optString("name"),21,ink,true));
            String followingCount=obj.optString("followingCount"),fansCount=obj.optString("fansCount");
            boolean hasLists=!followingCount.isEmpty()||!fansCount.isEmpty();
            for(String field:new String[]{"identity","about","stats"}){
                if(hasLists&&field.equals("stats"))continue;String s=obj.optString(field);if(s.isEmpty())continue;TextView line=text(s,13,field.equals("stats")?ink:muted,false);line.setMaxLines(2);pad(line,0,6,0,0);labels.addView(line);}
            bio.addView(labels,lp(0,WRAP,1));
            // Expose the official follow action natively. Hidden unless the official
            // page actually rendered a follow control for this profile.
            String label=obj.optString("follow");
            if(!label.isEmpty()){
                boolean following=obj.optBoolean("following");
                followButton=chip(following?"已关注":"关注",following,()->{
                    if(blocked){login();return;}
                    if(followButton==null)return;
                    boolean wasFollowing=following;
                    String live=source.web.getUrl();
                    String path=live==null?"":Uri.parse(live).getPath();
                    if(path==null)path="";
                    path=path.replaceAll("/$","");
                    source.action("follow",path,ok->{
                        if(!ok){if(current==this&&!blocked)a.showToast(wasFollowing?"取消关注失败，可打开官方主页操作":"未找到关注按钮，可打开官方主页操作");return;}
                        // Official state may settle a beat after the click; nudge once more
                        // and surface a fallback if the profile state never flips.
                        main.postDelayed(()->{
                            if(current!=this||official||closed)return;
                            source.refresh();
                            if(followButton!=null){
                                String now=String.valueOf(followButton.getText());
                                if(wasFollowing?"已关注".equals(now):"关注".equals(now))
                                    a.showToast(wasFollowing?"取消关注请求已发送，若未更新可打开官方主页操作":"关注请求已发送，若未更新可打开官方主页操作");
                            }
                        },1500);
                    });
                });
                followButton.setPadding(dp(22),dp(5),dp(22),dp(5));
                LinearLayout.LayoutParams fp=lp(WRAP,dp(34),0);fp.leftMargin=dp(10);
                bio.addView(followButton,fp);
            }else followButton=null;
            intro.addView(bio,MATCH,WRAP);
            if(hasLists||!obj.optString("receivedCount").isEmpty()){
                LinearLayout counts=box(false);pad(counts,14,2,14,12);
                if(!followingCount.isEmpty())relationButton(counts,"关注",followingCount);
                if(!fansCount.isEmpty())relationButton(counts,"粉丝",fansCount);
                String liked=obj.optString("receivedCount");
                if(!liked.isEmpty())statistic(counts,"获赞与收藏",liked,null);
                intro.addView(counts,MATCH,WRAP);
            }
            if(key.equals("mine")){
                profileAppeared=true;
                if(reveal){
                    intro.animate().cancel();intro.setAlpha(0f);intro.setTranslationY(dp(6));
                    // The card takes its real height immediately; only its drawing
                    // animates, so the RecyclerView is not remeasured every frame.
                    intro.animate().alpha(1f).translationY(0f).setDuration(260).setInterpolator(EASE).start();
                }
            }
        }
        void statistic(LinearLayout counts,String name,String count,Runnable action){
            LinearLayout item=box(true);item.setGravity(CENTER);pad(item,2,5,2,5);
            TextView value=line(count,17,ink,true);value.setGravity(CENTER);
            TextView label=line(name,12,muted,false);label.setGravity(CENTER);pad(label,0,4,0,0);
            item.addView(value,MATCH,WRAP);item.addView(label,MATCH,WRAP);
            item.setContentDescription(count+" "+name);
            if(action!=null)click(item,action);
            counts.addView(item,lp(0,dp(58),1));
        }
        void relationButton(LinearLayout counts,String name,String count){
            statistic(counts,name,count,()->{
                if(current!=this||closed||official)return;
                if(blocked){login();return;}
                if(!source.ready()||!source.matches(url)){a.showToast("正在恢复个人主页，请稍后再试");return;}
                new NativeRelations(NativeApp.this,this,name).show();
            });
        }
        View channelTile(String name,boolean active){
            int res,tint;
            switch(name){
                case "推荐":res=R.drawable.n_discover;tint=accent;break;
                case "视频":res=R.drawable.n_play;tint=0xffed4b63;break;
                case "RED":res=R.drawable.n_spark;tint=0xffed4b63;break;
                case "穿搭":res=R.drawable.n_shirt;tint=0xff8260ce;break;
                case "美食":res=R.drawable.n_meal;tint=0xffe7842a;break;
                case "彩妆":res=R.drawable.n_beauty;tint=0xffdc5287;break;
                case "影视":res=R.drawable.n_film;tint=0xff3879d6;break;
                case "职场":res=R.drawable.n_work;tint=0xff33889d;break;
                case "情感":res=R.drawable.n_heart;tint=0xffed4b63;break;
                case "家居":res=R.drawable.shell_home;tint=0xff258f76;break;
                case "游戏":res=R.drawable.n_game;tint=0xff7365d6;break;
                default:res=R.drawable.n_star;tint=0xff5080bc;
            }
            LinearLayout tile=box(true);tile.setGravity(CENTER);
            int color=active?accent:tint;
            ImageView glyph=icon(res,active?ThemeColor.onPrimary(accent):dark?ThemeColor.primaryForDark(color):color,10);
            glyph.setBackground(round(active?accent:ThemeColor.withAlpha(color,dark?48:27),16));
            glyph.setTag(tint);tile.addView(glyph,dp(43),dp(43));
            TextView caption=line(name,13,active?accent:ink,active);pad(caption,0,6,0,0);caption.setGravity(CENTER);
            tile.addView(caption,MATCH,WRAP);return tile;
        }
        private String[] optionNames;
        private void highlight(View btn,boolean active){
            btn.setSelected(active);
            TextView label;
            if(btn instanceof LinearLayout){
                LinearLayout tile=(LinearLayout)btn;
                ImageView glyph=(ImageView)tile.getChildAt(0);
                int tint=(Integer)glyph.getTag();
                glyph.setColorFilter(active?ThemeColor.onPrimary(accent):dark?ThemeColor.primaryForDark(tint):tint);
                glyph.setBackground(round(active?accent:ThemeColor.withAlpha(tint,dark?48:27),16));
                label=(TextView)tile.getChildAt(1);label.setTextColor(active?accent:ink);
            }else{
                label=(TextView)btn;label.setTextColor(active?accent:muted);
                label.setTextSize(active?16:15);label.setBackground(active?round(soft,19):null);
            }
            label.setTypeface(active?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        }
        private void revealSelected(View btn){
            btn.post(()->{
                if(btn.getParent()!=options||!btn.isSelected())return;
                int left=btn.getLeft()-strip.getScrollX(),width=strip.getWidth();
                if(left>=0&&left+btn.getWidth()<=width)return;
                strip.smoothScrollTo(Math.max(0,btn.getLeft()+btn.getWidth()/2-width/2),0);
            });
        }
        void renderOptions(String[] labels,int selected){
            String sig=Arrays.toString(labels)+selected;if(optionSig.equals(sig))return;optionSig=sig;
            // Home stays on the default recommended feed; its channel strip is removed.
            if(key.equals("home")){strip.setVisibility(GONE);options.removeAllViews();return;}
            // Keep each button attached through selection changes. Rebuilding
            // the entire strip can cancel the next tap during a rapid switch.
            if(Arrays.equals(optionNames,labels)&&options.getChildCount()==labels.length){
                for(int i=0;i<labels.length;i++){
                    View btn=options.getChildAt(i);
                    if(btn.isSelected()!=(selected==i))highlight(btn,selected==i);
                    if(i==selected)revealSelected(btn);
                }
                return;
            }
            optionNames=labels.clone();
            strip.setVisibility(VISIBLE);options.removeAllViews();
            for(int i=0;i<labels.length;i++){
                final int index=i;String name=labels[i];boolean active=selected==i;
                boolean discover=key.equals("discover");
                View btn;
                if(discover)btn=channelTile(name,active);
                else{
                    TextView label=line(name,active?16:15,active?accent:muted,active);
                    label.setGravity(CENTER);pad(label,12,0,12,0);
                    if(active)label.setBackground(round(soft,19));btn=label;
                }
                btn.setSelected(active);
                click(btn,()->{
                    if(kind.equals("search")&&index==2){filterSearch();return;}
                    if(applyingFilters){a.showToast("正在筛选，请稍候");return;}
                    if(btn.isSelected()){if(complete&&!items.isEmpty()&&hint==null)top();else if(blocked||hint!=null&&hint.getTag()!=null)reload();return;}
                    if(blocked&&!channelsPage()&&!kind.equals("alert")){login();return;}
                    Haptics.play(a,Haptics.TAP);
                    resetPull();clear();replace=true;loadingMore=false;extraPages=0;renderOptions(labels,index);
                    if(channelsPage()){
                        channel=name;
                        if(kind.equals("feed"))url="RED".equalsIgnoreCase(name)?RED:HOME;
                    }else{
                        section=name;
                        if(kind.equals("search"))renderOptions(searchLabels(),index);
                    }
                    boolean sameDocument=!blocked&&source.ready()&&source.matches(url);
                    connect(this,false);
                    if(sameDocument&&!red())selectOption(channelsPage()?"channel":kind,name);
                });
                options.addView(btn,discover?Math.max(dp(66),Math.round(dp(63)*a.getResources().getConfiguration().fontScale)):WRAP,dp(discover?80:36));
                if(active)revealSelected(btn);
            }
        }
        void filterSearch(){
            if(blocked){login();return;}
            if(section.equals("用户")){
                ActionPanel panel=new ActionPanel(a,"筛选已加载的用户","");
                EditText term=panel.field("昵称或小红书号",userFilter,InputType.TYPE_CLASS_TEXT);term.setSelectAllOnFocus(true);
                panel.button("重置",false,()->{panel.dialog.dismiss();userFilter="";resetFiltering();renderOptions(searchLabels(),1);});
                panel.cancel();
                panel.button("确定",true,()->{panel.dialog.dismiss();userFilter=term.getText().toString().trim();resetFiltering();renderOptions(searchLabels(),1);});
                panel.show();
                return;
            }
            if(applyingFilters){a.showToast("正在筛选，请稍候");return;}
            SearchFilters.show(a,filters,this::applyFilters);
        }
        void applyFilters(int[] next){
            if(current!=this||blocked||closed||official||Arrays.equals(next,filters))return;
            if(!source.ready()||!source.matches(url)){a.showToast("搜索页尚未就绪，请稍后再试");return;}
            JSONObject request=SearchFilters.values(next);
            try{request.put("previous",SearchFilters.values(filters));}catch(JSONException ignored){return;}
            int ticket=epoch;
            source.action("applyFilters",request.toString(),ok->{
                if(current!=this||closed||official||ticket!=epoch)return;
                if(!ok){a.showToast("暂时无法打开原文筛选");return;}
                filters=next;applyingFilters=true;popular=false;
                searchType=next[1]==1?2:next[1]==2?1:0;
                extraPages=0;clear();replace=true;waitData();renderOptions(searchLabels(),0);
            });
        }
        void resolveFilters(JSONObject result){
            JSONArray failed=result.optJSONArray("failed");
            if(failed==null||failed.length()==0)return;
            JSONObject values=result.optJSONObject("values");
            ArrayList<String> unavailable=new ArrayList<>();
            boolean local=false;
            for(int i=0;i<failed.length();i++){
                String label=failed.optString(i);
                int g=Arrays.asList(SearchFilters.GROUPS).indexOf(label);
                if(g<0)continue;
                if(g==1){local=true;continue;}
                if(g==0&&filters[0]==2){popular=true;local=true;continue;}
                String actual=values==null?"":values.optString(label);
                filters[g]=Math.max(0,Arrays.asList(SearchFilters.OPTIONS[g]).indexOf(actual));
                unavailable.add(label);
            }
            if(!unavailable.isEmpty())a.showToast("原文暂未提供"+TextUtils.join("、",unavailable)+"筛选");
            else if(local)a.showToast("当前仅对已加载的笔记筛选");
            renderOptions(searchLabels(),0);
        }
        int appliedMinimum=-1;
        int minimum(){
            return kind.equals("feed")||kind.equals("search")?AppSettings.minimumLikes(a):0;
        }
        void checkMinimum(){
            if(grid&&!records.isEmpty()&&appliedMinimum!=minimum())refilter();
        }
        void resetFiltering(){
            extraPages=0;refilter();if(list!=null)list.scrollToPosition(0);
        }
        boolean allowsRefreshCard(JSONObject row){
            int type=AppSettings.feedType(a);
            if(!FeedRules.allow(type,row.optBoolean("video"),minimum(),row.optString("likes")))return false;
            if(AppSettings.isFilterAdsEnabled(a)&&row.optBoolean("ad"))return false;
            return !matches(AppSettings.getFilterKeywords(a).split("[\\n,，;；]"),row.optString("title"))&&
                    !matches(AppSettings.getFilterAuthors(a).split("[\\n,，;；]"),row.optString("author"));
        }
        void merge(JSONArray rows){
            int oldCount=records.size();boolean changed=false;
            for(int i=0;i<rows.length();i++){
                JSONObject row=rows.optJSONObject(i);if(row==null||row.optString("cover").isEmpty()&&!row.optBoolean("live")&&!row.optBoolean("person"))continue;
                if(kind.equals("search")&&row.optBoolean("person")!=section.equals("用户"))continue;
                String k=row.optString("key");if(k.isEmpty()||key.equals("home")&&suppressedRefreshKeys.contains(k))continue;
                if(key.equals("home")){
                    homeSeenKeys.add(k);if(homeSeenKeys.size()>900)homeSeenKeys.remove(homeSeenKeys.iterator().next());
                }
                JSONObject old=records.put(k,row);
                if(old==null||!sameCard(old,row))changed=true;
            }
            if(records.size()>oldCount&&loadingMore)finishMore();
            if(changed){refilter();}else if(items.isEmpty()){
                if(records.isEmpty()){if(kind.equals("search"))skeleton();else unavailable();}
                else refilter();
            }
            if(kind.equals("search"))searchRecordsChanged(oldCount);
        }
        boolean sameCard(JSONObject a,JSONObject b){
            for(String k:new String[]{"id","cover","avatar","author","title","likes","url","ratio","video"})if(!a.optString(k).equals(b.optString(k)))return false;
            return true;
        }
        void refilter(){
            if(key.equals("home")){refilterHome();return;}
            if(!grid)return;
            String[] words=AppSettings.getFilterKeywords(a).split("[\\n,，;；]");String[] names=AppSettings.getFilterAuthors(a).split("[\\n,，;；]");
            boolean ads=AppSettings.isFilterAdsEnabled(a);
            ArrayList<JSONObject> before=new ArrayList<>(items);items.clear();
            int type=key.equals("home")?AppSettings.feedType(a):kind.equals("search")?searchType:0;
            int minimum=minimum();appliedMinimum=minimum;
            for(JSONObject row:records.values()){
                if(row.optBoolean("person")){
                    if(userFilter.isEmpty()||(row.optString("author")+" "+row.optString("title")).toLowerCase(Locale.ROOT).contains(userFilter.toLowerCase(Locale.ROOT)))items.add(row);
                    continue;
                }
                if(!FeedRules.allow(type,row.optBoolean("video"),minimum,row.optString("likes")))continue;
                if((ads&&row.optBoolean("ad"))||matches(words,row.optString("title"))||matches(names,row.optString("author")))continue;
                items.add(row);
            }
            if(popular&&!section.equals("用户"))items.sort((x,y)->Long.compare(FeedRules.likes(y.optString("likes")),FeedRules.likes(x.optString("likes"))));
            int n=0;while(n<before.size()&&n<items.size()&&items.get(n).optString("key").equals(before.get(n).optString("key")))n++;
            if(n<Math.min(before.size(),items.size())){
                // Stable identities preserve bound covers and anchor offsets, with no intermediate empty adapter.
                final ArrayList<JSONObject> after=new ArrayList<>(items);
                if(before.size()+after.size()<=300){
                    DiffUtil.calculateDiff(new DiffUtil.Callback(){
                        @Override public int getOldListSize(){return before.size();}
                        @Override public int getNewListSize(){return after.size();}
                        @Override public boolean areItemsTheSame(int a,int b){return before.get(a).optString("key").equals(after.get(b).optString("key"));}
                        @Override public boolean areContentsTheSame(int a,int b){return sameCard(before.get(a),after.get(b));}
                    },false).dispatchUpdatesTo(adapter);
                }else adapter.notifyDataSetChanged();
            }
            else{
                for(int i=0;i<n;i++)if(items.get(i)!=before.get(i)&&!sameCard(items.get(i),before.get(i)))adapter.notifyItemChanged(i);
                if(items.size()>n)adapter.notifyItemRangeInserted(n,items.size()-n);else if(before.size()>n)adapter.notifyItemRangeRemoved(n,before.size()-n);
            }
            main.removeCallbacks(fillFiltered);
            boolean canFill=items.size()<spans()*3&&items.size()<records.size()&&extraPages<3&&!moreEnd&&current==this
                &&(section.equals("用户")?!userFilter.isEmpty():type!=0||minimum>0);
            if(kind.equals("search")){
                if(items.isEmpty()){
                    if(!moreEnd&&!searchRetryRequired&&searchFillRounds<3)skeleton();
                    else if(!loadingMore)status("暂无符合筛选的搜索结果","可调整筛选条件或继续加载","重新加载",NativeApp.this::reload);
                }else removeHint();
                scheduleSearchFill(650);
                return;
            }
            if(items.isEmpty())status("内容已被过滤","调整筛选条件或继续浏览下一页","加载更多",this::more);else removeHint();
            if(canFill&&!loadingMore)main.postDelayed(fillFiltered,Math.max(180,1450+lastMore-SystemClock.elapsedRealtime()));
        }
        void refilterHome(){
            if(!grid||records.isEmpty())return;
            String[] words=AppSettings.getFilterKeywords(a).split("[\\n,，;；]");String[] names=AppSettings.getFilterAuthors(a).split("[\\n,，;；]");
            boolean ads=AppSettings.isFilterAdsEnabled(a);
            ArrayList<JSONObject> before=new ArrayList<>(items);items.clear();
            int type=key.equals("home")?AppSettings.feedType(a):kind.equals("search")?searchType:0;
            int minimum=minimum();appliedMinimum=minimum;
            for(JSONObject row:records.values()){
                if(row.optBoolean("person")){
                    if(userFilter.isEmpty()||(row.optString("author")+" "+row.optString("title")).toLowerCase(Locale.ROOT).contains(userFilter.toLowerCase(Locale.ROOT)))items.add(row);
                    continue;
                }
                if(!FeedRules.allow(type,row.optBoolean("video"),minimum,row.optString("likes")))continue;
                if((ads&&row.optBoolean("ad"))||matches(words,row.optString("title"))||matches(names,row.optString("author")))continue;
                items.add(row);
            }
            if(popular&&!section.equals("用户"))items.sort((x,y)->Long.compare(FeedRules.likes(y.optString("likes")),FeedRules.likes(x.optString("likes"))));
            int n=0;while(n<before.size()&&n<items.size()&&items.get(n).optString("key").equals(before.get(n).optString("key")))n++;
            if(n<Math.min(before.size(),items.size()))adapter.notifyDataSetChanged();
            else{
                for(int i=0;i<n;i++)if(items.get(i)!=before.get(i)&&!sameCard(items.get(i),before.get(i)))adapter.notifyItemChanged(i);
                if(items.size()>n)adapter.notifyItemRangeInserted(n,items.size()-n);else if(before.size()>n)adapter.notifyItemRangeRemoved(n,before.size()-n);
            }
            main.removeCallbacks(fillFiltered);
            boolean fill=items.size()<spans()*3&&items.size()<records.size()&&extraPages<3&&
                    current==this&&(section.equals("用户")?!userFilter.isEmpty():type!=0||minimum>0);
            if(items.isEmpty()){
                if(!moreEnd&&(loadingMore||fill))skeleton();else showHomeFilteredEmpty();
            }else removeHint();
            if(fill)main.postDelayed(fillFiltered,Math.max(180,1450+lastMore-SystemClock.elapsedRealtime()));
        }
        void showHomeFilteredEmpty(){
            if(!key.equals("home")||!items.isEmpty()||closed||current!=this||official||!complete||refreshing||blocked)return;
            status("内容已被过滤","调整筛选条件或继续浏览下一页","加载更多",this::more);
        }
        final Runnable fillFiltered=()->{
            if(closed||current!=this||background||official||blocked||refreshing||loadingMore||!complete||replace||extraPages>=3)return;
            if(!list.canScrollVertically(1)){extraPages++;more();}
        };
        boolean matches(String[] tokens,String text){for(String token:tokens)if(!token.trim().isEmpty()&&text.contains(token.trim()))return true;return false;}
    }
    // The embedded chat page owns the whole screen through webLayer, above the stage.
    // Handle its left-edge back swipe here and slide the web layer to reveal the app.
    @android.annotation.TargetApi(31)
    private static final class InboxSceneNode {
        final android.graphics.RenderNode node=new android.graphics.RenderNode("Batared inbox below chrome");
    }
    private final class SwipeLayer extends FrameLayout implements GlassScene {
        private boolean samplingDemand,sceneDirty=true;
        private InboxSceneNode scene;
        private android.webkit.WebView layeredInbox;
        private int priorInboxLayer;
        private void ensureInboxLayer(){
            android.webkit.WebView target=chatTab&&!official&&samplingDemand&&Build.VERSION.SDK_INT>=31&&inboxSource!=null?inboxSource.web:null;
            if(layeredInbox==target)return;
            // HWUI must composite the WebView exactly once into its own texture. Its
            // Chromium functor can then be reused by the actual page and the tiny
            // blurred strip without requesting mutually clipped compositor tiles.
            if(layeredInbox!=null)layeredInbox.setLayerType(priorInboxLayer,null);
            layeredInbox=target;
            if(target!=null){priorInboxLayer=target.getLayerType();if(priorInboxLayer!=LAYER_TYPE_HARDWARE)target.setLayerType(LAYER_TYPE_HARDWARE,null);target.invalidate();}
            sceneDirty=true;
        }
        void fullInboxFrame(){
            if(!chatTab||official)return;
            ensureInboxLayer();sceneDirty=true;invalidate();
            if(inboxSource!=null){inboxSource.web.invalidate();inboxSource.web.postInvalidateOnAnimation();}
            if(tabs!=null)tabs.postInvalidateOnAnimation();
        }
        @Override public View surface(){return this;}
        @Override public int paperArgb(){return paper;}
        @Override public void paintPageBackground(android.graphics.Canvas c){c.drawColor(paper);}
        @Override public boolean hasScene(){return Build.VERSION.SDK_INT>=31&&samplingDemand&&scene!=null&&scene.node.hasDisplayList();}
        @android.annotation.TargetApi(31)
        @Override public Object sceneNode(){return scene.node;}
        @Override public void setSamplingDemand(boolean demand){
            if(samplingDemand==demand){ensureInboxLayer();return;}
            samplingDemand=demand;sceneDirty=true;ensureInboxLayer();
            if(demand&&tabs!=null)tabs.postInvalidateOnAnimation();
            if(!demand&&Build.VERSION.SDK_INT>=31&&scene!=null){scene.node.discardDisplayList();scene=null;}
            invalidate();
        }
        private void bodyChanged(){
            sceneDirty=true;
            if(chatTab&&!official&&samplingDemand&&tabs!=null&&tabs.needsBackdrop())tabs.postInvalidateOnAnimation();
        }
        @Override public void onDescendantInvalidated(View child,View target){
            bodyChanged();super.onDescendantInvalidated(child,target);
        }
        @Override protected void onSizeChanged(int w,int h,int ow,int oh){super.onSizeChanged(w,h,ow,oh);bodyChanged();}
        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){super.onLayout(changed,l,t,r,b);bodyChanged();}
        @Override protected void onDetachedFromWindow(){
            if(Build.VERSION.SDK_INT<31&&getViewTreeObserver().isAlive())getViewTreeObserver().removeOnPreDrawListener(compatGlass);
            setSamplingDemand(false);super.onDetachedFromWindow();
        }
        @Override public void paintSoftwareBody(android.graphics.Canvas c){
            paintPageBackground(c);super.dispatchDraw(c);
        }
        @Override protected void dispatchDraw(android.graphics.Canvas c){
            if(chatTab&&!official&&samplingDemand&&Build.VERSION.SDK_INT>=31&&c.isHardwareAccelerated()&&getWidth()>0&&getHeight()>0){
                if(scene==null)scene=new InboxSceneNode();
                android.graphics.RenderNode node=scene.node;
                if(sceneDirty||!node.hasDisplayList()||node.getWidth()!=getWidth()||node.getHeight()!=getHeight()){
                    node.setPosition(0,0,getWidth(),getHeight());
                    android.graphics.RecordingCanvas rc=node.beginRecording(getWidth(),getHeight());
                    sceneDirty=false;
                    try{super.dispatchDraw(rc);}finally{node.endRecording();}
                }
                c.drawRenderNode(node);
            }else super.dispatchDraw(c);
        }
        final int edge=dp(30),slop=ViewConfiguration.get(a).getScaledTouchSlop();
        float downX,downY;boolean edgeReady,pulling;
        SwipeLayer(MainActivity host){super(host);}
        private final android.view.ViewTreeObserver.OnPreDrawListener compatGlass=()->{
            if(Build.VERSION.SDK_INT<31&&chatTab&&!official&&samplingDemand&&sceneDirty&&tabs!=null){
                sceneDirty=false;tabs.postInvalidateOnAnimation();
            }
            return true;
        };
        @Override protected void onAttachedToWindow(){super.onAttachedToWindow();if(Build.VERSION.SDK_INT<31)getViewTreeObserver().addOnPreDrawListener(compatGlass);}
        @Override public boolean onInterceptTouchEvent(MotionEvent e){
            if(!chatTab||official)return false;
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    downX=e.getX();downY=e.getY();pulling=false;edgeReady=downX<edge;return false;
                case MotionEvent.ACTION_MOVE:
                    if(edgeReady&&!pulling){
                        float dx=e.getX()-downX,dy=Math.abs(e.getY()-downY);
                        if(dx>slop&&dx>1.5f*dy){
                            edgeReady=false;pulling=true;webLayer.animate().cancel();return true;
                        }
                        if(dx< -slop||(dy>slop*2&&dx<slop))edgeReady=false;
                    }
                    return false;
                default:return false;
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(!pulling)return false;
            float distance=Math.min(getWidth(),Math.max(0,e.getX()-downX));
            webLayer.setTranslationX(distance);
            int act=e.getActionMasked();
            if(act==MotionEvent.ACTION_UP||act==MotionEvent.ACTION_CANCEL){
                boolean go=act==MotionEvent.ACTION_UP&&distance>getWidth()*.23f;
                pulling=false;edgeReady=false;
                webLayer.animate().translationX(0).setDuration(170).setInterpolator(EASE).start();
                if(go)chatBack();
            }
            return true;
        }
        @Override public void requestDisallowInterceptTouchEvent(boolean disallow){
            // WebView asks ancestors not to steal its drags; the left-edge back gesture
            // still belongs to the shell while the message sheet is displayed.
            if(!chatTab||official)super.requestDisallowInterceptTouchEvent(disallow);
        }
    }
    final class RowAdapter extends RecyclerView.Adapter<Row>{
        final Page page;
        RowAdapter(Page p){page=p;}
        @Override public int getItemCount(){return page.items.size();}
        @Override public int getItemViewType(int pos){return page.items.get(pos).optBoolean("person")?1:0;}
        @Override public Row onCreateViewHolder(ViewGroup parent,int type){return new Row(page,box(true),type==1);}
        @Override public void onBindViewHolder(Row row,int pos){row.bind(page.items.get(pos));}
        @Override public void onViewRecycled(Row row){images.clear(row.cover);images.clear(row.avatar);row.clearTransform();}
    }
    final class Row extends RecyclerView.ViewHolder {
        final Page page;
        final LinearLayout cell,by=box(false);
        final ImageView cover=photo(0),avatar=photo(48),heart=icon(R.drawable.n_heart,muted,0);
        final TextView title=text("",14,ink,true),name=line("",12,muted,false),likes=line("",11,muted,false),brief=text("",14,muted,false);
        final FrameLayout art=new FrameLayout(a);
        final ImageView play=icon(R.drawable.n_play,Color.WHITE,5);
        JSONObject item;
        Row(Page p,LinearLayout layout,boolean person){
            super(layout);cell=layout;page=p;
            RecyclerView.LayoutParams params=new RecyclerView.LayoutParams(MATCH,WRAP);
            if(person){
                StaggeredGridLayoutManager.LayoutParams full=new StaggeredGridLayoutManager.LayoutParams(MATCH,WRAP);
                full.setFullSpan(true);params=full;
                cell.setBackgroundColor(paper);pad(by,16,14,16,14);by.addView(avatar,dp(52),dp(52));
                LinearLayout labels=box(true);pad(labels,14,0,8,0);
                name.setTextColor(ink);name.setTypeface(Typeface.DEFAULT_BOLD);name.setTextSize(16);
                labels.addView(name,MATCH,WRAP);brief.setMaxLines(3);brief.setTextSize(13);pad(brief,0,5,0,0);
                labels.addView(brief,MATCH,WRAP);by.addView(labels,lp(0,WRAP,1));
                by.addView(icon(R.drawable.ic_chevron_right,muted,0),dp(18),dp(18));cell.addView(by,MATCH,WRAP);
                View divider=new View(a);divider.setBackgroundColor(hair);cell.addView(divider,MATCH,1);
                click(cell,()->profile(item.optString("profile")));
            }else if(p.grid){
                int m=dp(3);params.setMargins(m,m,m,m);cell.setBackground(round(paper,12));cell.setClipToOutline(true);
                art.addView(cover,MATCH,MATCH);play.setBackground(round(0x69000000,20));FrameLayout.LayoutParams badge=frame(dp(26),dp(26),END|TOP);badge.setMargins(0,dp(9),dp(9),0);art.addView(play,badge);cell.addView(art,MATCH,dp(216));
                title.setMaxLines(2);title.setEllipsize(TextUtils.TruncateAt.END);title.setLineSpacing(dp(2),1);pad(title,10,9,10,0);cell.addView(title,MATCH,WRAP);
                pad(by,10,9,10,11);by.addView(avatar,dp(20),dp(20));pad(name,6,0,5,0);by.addView(name,lp(0,WRAP,1));by.addView(heart,dp(15),dp(15));pad(likes,3,0,0,0);by.addView(likes,WRAP,WRAP);cell.addView(by,MATCH,WRAP);
                click(cell,()->openRow(page,item,cover,avatar));
                cell.setOnTouchListener((v,e)->{int act=e.getActionMasked();if(act==MotionEvent.ACTION_DOWN||act==MotionEvent.ACTION_UP||act==MotionEvent.ACTION_CANCEL){float z=act==MotionEvent.ACTION_DOWN?.975f:1;v.animate().scaleX(z).scaleY(z).setDuration(105).start();}return false;});
            }else if(p.editor==null){
                pad(by,17,14,17,14);by.addView(avatar,dp(50),dp(50));LinearLayout lines=box(true);pad(lines,12,0,8,0);
                name.setTextSize(16);name.setTextColor(ink);name.setTypeface(Typeface.DEFAULT_BOLD);LinearLayout top=box(false);top.addView(name,lp(0,WRAP,1));top.addView(likes);lines.addView(top,MATCH,WRAP);brief.setMaxLines(3);brief.setEllipsize(TextUtils.TruncateAt.END);pad(brief,0,6,0,0);lines.addView(brief,MATCH,WRAP);by.addView(lines,lp(0,WRAP,1));
                by.addView(cover,dp(46),dp(54));title.setBackground(round(accent,15));title.setTextColor(ThemeColor.onPrimary(accent));title.setTextSize(11);pad(title,7,4,7,4);by.addView(title);cell.addView(by,MATCH,WRAP);click(cell,()->openRow(page,item,cover));
            }else{
                pad(cell,16,6,16,6);brief.setTextColor(ink);brief.setMaxWidth(dp(290));brief.setTextIsSelectable(true);pad(brief,14,11,14,11);cell.addView(brief,WRAP,WRAP);cell.addView(cover,dp(190),dp(180));
            }
            cell.setLayoutParams(params);
        }
        void clearTransform(){
            cell.animate().cancel();cell.setAlpha(1f);cell.setScaleX(1);cell.setScaleY(1);
            cell.setTranslationX(0);cell.setTranslationY(0);
        }
        void bind(JSONObject d){
            boolean same=item!=null&&d.optString("key").equals(item.optString("key"));
            if(!same)clearTransform();
            item=d;
            if(d.optBoolean("person")){
                name.setText(d.optString("author"));brief.setText(d.optString("title"));
                brief.setVisibility(brief.length()>0?VISIBLE:GONE);images.load(avatar,d.optString("avatar"),160,false,false,null);
            }else if(page.grid){
                int columns=((StaggeredGridLayoutManager)page.list.getLayoutManager()).getSpanCount();
                int width=(a.getResources().getDisplayMetrics().widthPixels-dp(6))/columns-dp(6);
                boolean compact=width<dp(155);
                if(!Boolean.valueOf(compact).equals(by.getTag())){
                    by.setTag(compact);
                    int inset=compact?6:10;
                    title.setTextSize(compact?12:14);pad(title,inset,compact?6:9,inset,0);
                    pad(by,inset,compact?6:9,inset,compact?8:11);
                    avatar.getLayoutParams().width=avatar.getLayoutParams().height=dp(compact?16:20);
                    heart.getLayoutParams().width=heart.getLayoutParams().height=dp(compact?12:15);
                    name.setTextSize(compact?10:12);likes.setTextSize(compact?10:11);
                    pad(name,compact?3:6,0,compact?2:5,0);likes.setMaxWidth(dp(compact?39:60));
                    play.getLayoutParams().width=play.getLayoutParams().height=dp(compact?21:26);
                }
                double ratio=Math.max(.65,Math.min(1.8,d.optDouble("ratio",.8)));int height=(int)(width/ratio);
                if(art.getLayoutParams().height!=height){art.getLayoutParams().height=height;art.requestLayout();}
                images.loadCover(cover,d.optString("cover"),Math.max(width,360),same);
                images.load(avatar,d.optString("avatar"),100,false,false,null);
                avatar.setVisibility(d.optString("avatar").isEmpty()?GONE:VISIBLE);
                play.setVisibility(d.optBoolean("video")||d.optBoolean("live")?VISIBLE:GONE);play.setContentDescription(d.optBoolean("live")?"直播":"视频");
                title.setText(d.optString("title"));title.setVisibility(title.length()==0?GONE:VISIBLE);name.setText(d.optString("author"));likes.setText(d.optString("likes"));heart.setVisibility(d.optBoolean("live")?GONE:VISIBLE);
                String url=d.optString("profile");avatar.setOnClickListener(trusted(url)?v->profile(url):null);avatar.setClickable(trusted(url));
            }else if(page.editor==null){
                images.load(avatar,d.optString("avatar"),160,false);name.setText(d.optString("name"));likes.setText(d.optString("date"));title.setText(d.optString("badge"));title.setVisibility(title.length()>0?VISIBLE:GONE);
                brief.setText((d.optString("preview")+" "+d.optString("body")).trim());cover.setVisibility(d.optString("cover").isEmpty()?GONE:VISIBLE);images.load(cover,d.optString("cover"),160,false);
            }else{
                boolean mine=d.optBoolean("mine");cell.setGravity(mine?END:START);brief.setText(d.optString("body"));brief.setVisibility(brief.length()>0?VISIBLE:GONE);brief.setBackground(round(mine?soft:fog,16));cover.setVisibility(d.optString("cover").isEmpty()?GONE:VISIBLE);images.load(cover,d.optString("cover"),540,true);
            }
        }
    }
}


