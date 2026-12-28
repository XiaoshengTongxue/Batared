package com.codex.xhsweb;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.FrameLayout;
import java.io.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import org.json.*;

/** One document, one foreground consumer. No JS interface exposed to frames. */
final class OfficialSource {
    static final String ORIGIN=Armor.recover("Kcgj3BFBo04inpdOKm00jDU3eHOZYKq1z7QHbdqBNcTwWmyW/JAgeVpYcXtkTwjAmanJjTfq0w==",11);
    private static final String HOST=Armor.recover("b+iA591CggmmLiwm7LR9ZSmi6ECZCblEyKoyDNJHtWkeoEQnm429pYAITyEkTgI=",73);
    private static final String ROOT=Armor.recover("ucvZpRFx+NQx42OrBieMcT72vuDv346JjxnBHKf3sfVG6BGuJgyoKM+RPw==",79);
    private static final String SUFFIX=Armor.recover("mdZ0s15Rs1DHhnjhCIfSmpxIJJplbmoDUBUu4e8m/I7+bK7ZuDKx9rc8FZs=",83);
    static final String HOME=ORIGIN+"/explore";
    static final String RED=ORIGIN+"/red_video";
    final WebView web;
    private final MainActivity host;
    private View customView;
    private WebChromeClient.CustomViewCallback customExit;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService parser=Executors.newSingleThreadExecutor();
    private Consumer<JSONObject> receiver;
    private final String script;
    private static String sharedAdapter;
    private boolean inbox,fullSite;
    private Consumer<String> inboxProfile;
    private Consumer<String> inboxNote;
    private java.util.function.Predicate<String> profileNav;
    private Runnable inboxLoading;
    private int paintedInbox=-1;
    private int installing=-1;
    private int installAttempts,httpStatus,errorCode,webMajor;
    private boolean fallbackTried,compatAdapter,legacySyntax,probing,usableSnapshot;
    private String mainAddress="",loadError="";
    private Runnable loadDeadline;
    private static String sharedCompat;
    private static final int COMPAT_UNSUPPORTED=1001,COMPAT_SYNTAX=1002,EMPTY_DOCUMENT=1003;
    String loadError(){return loadError;}
    int loadErrorCode(){return errorCode;}
    private JSONObject diagnostic(){
        JSONObject out=new JSONObject();
        try{out.put("loadError",loadError);out.put("errorCode",errorCode);}catch(JSONException ignored){}
        return out;
    }
    private void resetLoad(String address){
        if(loadDeadline!=null)main.removeCallbacks(loadDeadline);
        installAttempts=httpStatus=errorCode=0;installing=-1;fallbackTried=compatAdapter=legacySyntax=probing=usableSnapshot=false;
        mainAddress=address==null?"":address;loadError="";
        final int ticket=document;
        loadDeadline=()->{
            if(ticket!=document||disposed||usableSnapshot||!loadError.isEmpty())return;
            if(ready&&httpStatus==0&&(interactive||receiver==null))return; // ordinary official/prewarmed mode is not a native data request
            failLoad(httpStatus!=0?"http":legacySyntax?"compat":"empty",httpStatus!=0?httpStatus:legacySyntax?COMPAT_SYNTAX:EMPTY_DOCUMENT);
        };
        main.postDelayed(loadDeadline,"search".equals(type)?20000:13000);
    }
    private void goodSnapshot(){
        usableSnapshot=true;httpStatus=0;
        if(loadDeadline!=null)main.removeCallbacks(loadDeadline);
    }
    private void deliverDiagnostic(){
        if(receiver==null||paused||interactive||disposed||loadError.isEmpty())return;
        receiver.accept(diagnostic());
    }
    private void failLoad(String category,int code){
        if(disposed||!loadError.isEmpty())return;
        loadError=category;errorCode=code;
        main.removeCallbacks(fetch);
        if(loadDeadline!=null)main.removeCallbacks(loadDeadline);
        restoreCacheMode();
        AppLog.i("OfficialLoad","sdk="+Build.VERSION.SDK_INT+" webMajor="+webMajor+" error="+category+" code="+code);
        deliverDiagnostic();
    }
    private boolean currentMain(String address){
        return address!=null&&!mainAddress.isEmpty()&&address.equals(mainAddress);
    }
    private static int webMajor(){
        if(Build.VERSION.SDK_INT<26)return 0;
        try{
            android.content.pm.PackageInfo p=WebView.getCurrentWebViewPackage();
            String name=p==null?null:p.versionName;
            if(name!=null){java.util.regex.Matcher m=java.util.regex.Pattern.compile("^([0-9]{1,4})(?:\\.|$)").matcher(name);if(m.find())return Integer.parseInt(m.group(1));}
        }catch(Throwable ignored){}
        return 0;
    }
    private String loadCompat(){
        if(sharedCompat!=null)return sharedCompat;
        try(InputStream in=host.getAssets().open("compat-feed.js")){
            ByteArrayOutputStream raw=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;
            while((n=in.read(b))>0)raw.write(b,0,n);
            sharedCompat=raw.toString("UTF-8");return sharedCompat;
        }catch(IOException e){return "";}
    }
    private String type="",route="";
    private boolean paused,interactive,disposed,ready,force,dark;
    private boolean nativeVideo,renderPaused;
    private int idle;
    private String lastHint="";
    private int generation,document,upgrades;
    private boolean freshReload,freshStarted;
    private double installedOrigin,previousOrigin;
    private int savedCacheMode=WebSettings.LOAD_DEFAULT;
    private long fastUntil;
    private final Runnable fetch=this::sample;

    private static String loadScript(MainActivity a){
        try(InputStream in=a.getAssets().open(Armor.recover("8yHt5lMUdZ/CFxpv8fTOh5orBZHNgyeKJVZ9Sr0UGQLY",37))){
            java.io.ByteArrayOutputStream raw=new java.io.ByteArrayOutputStream();
            byte[] buf=new byte[8192];int n;
            while((n=in.read(buf))>0)raw.write(buf,0,n);
            return Armor.unpack(raw.toByteArray());
        }catch(IOException e){throw new IllegalStateException(e);}
    }
    static boolean trusted(String url){
        if(url==null||url.indexOf('\\')>=0)return false;
        Uri u=Uri.parse(url);
        return "https".equals(u.getScheme())&&HOST.equals(u.getEncodedAuthority());
    }
    OfficialSource(MainActivity a,FrameLayout layer){
        host=a;
        if(sharedAdapter==null)sharedAdapter=loadScript(a);
        script=sharedAdapter;
        dark=AppSettings.isNightMode(a);
        web=new WebView(a);
        webMajor=webMajor();
        AppLog.i("OfficialLoad","sdk="+Build.VERSION.SDK_INT+" webMajor="+webMajor);
        layer.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        web.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        web.setFocusable(false);web.setFocusableInTouchMode(false);
        WebSettings s=web.getSettings();
        s.setDomStorageEnabled(true);s.setJavaScriptEnabled(true);s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);s.setUserAgentString(MainActivity.AGENT);
        s.setLoadWithOverviewMode(true);s.setUseWideViewPort(true);s.setBuiltInZoomControls(true);s.setDisplayZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        if(Build.VERSION.SDK_INT>=29){
            try{s.setForceDark(dark?WebSettings.FORCE_DARK_ON:WebSettings.FORCE_DARK_OFF);}catch(Throwable ignored){}
        }
        if(Build.VERSION.SDK_INT>=33){
            try{s.setAlgorithmicDarkeningAllowed(dark);}catch(Throwable ignored){}
        }
        web.setBackgroundColor(dark?0xff15171b:Color.WHITE);
        CookieManager.getInstance().setAcceptCookie(true);
        web.setWebChromeClient(new WebChromeClient(){
            // Avoid WebView's stretched grey play glyph for clips without a poster.
            private final Bitmap emptyPoster=Bitmap.createBitmap(1,1,Bitmap.Config.ARGB_8888);
            @Override public Bitmap getDefaultVideoPoster(){return emptyPoster;}
            @Override public void onShowCustomView(View view,CustomViewCallback callback){
                if(disposed||!interactive||customView!=null||!trusted(web.getUrl())){
                    callback.onCustomViewHidden();return;
                }
                customView=view;customExit=callback;
                view.setBackgroundColor(Color.BLACK);
                a.addContentView(view,new FrameLayout.LayoutParams(-1,-1));
                a.bars(true);
            }
            @Override public void onHideCustomView(){hideCustomView();}
            @Override public void onProgressChanged(WebView w,int progress){
                // Only release the cover once the document has actually painted. The
                // exact live path varies across site revisions; requiring a strict
                // regex left the cover pinned over the player until the 16s fallback.
                if(interactive&&liveStarted!=null&&progress>=95&&trusted(w.getUrl())){
                    liveStarted.run();liveStarted=null;
                }
            }
            @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> callback,FileChooserParams params){
                if(!interactive||!trusted(w.getUrl()))return false;
                if(a.fileSelection!=null)a.fileSelection.onReceiveValue(null);
                a.fileSelection=callback;
                try{a.startActivityForResult(Intent.createChooser(params.createIntent(),"选择文件"),1001);return true;}
                catch(Exception e){a.fileSelection=null;return false;}
            }
        });
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){
                if(!r.isForMainFrame())return false;
                Uri uri=r.getUrl();String h=uri.getHost();
                if(openInboxNote(uri.toString(),false))return true;
                if(openInboxProfile(uri.toString(),false))return true;
                if(openProfileNav(uri.toString(),true))return true;
                if("http".equals(uri.getScheme())&&r.isRedirect()&&"GET".equals(r.getMethod())&&HOST.equals(uri.getEncodedAuthority())){
                    // Only reissue a same-site redirect over TLS, at most once per request.
                    String secure=uri.buildUpon().scheme("https").build().toString();
                    if(upgrades++==0&&trusted(secure))w.loadUrl(secure);
                    else failLoad("network",WebViewClient.ERROR_REDIRECT_LOOP);
                    return true;
                }
                return !"https".equals(uri.getScheme())||h==null||!(h.equals(ROOT)||h.endsWith(SUFFIX));
            }
            @Override public void doUpdateVisitedHistory(WebView w,String url,boolean reload){
                if(reload)return;
                if(openInboxNote(url,true))return;
                if(openInboxProfile(url,true))return;
                openProfileNav(url,false);
            }
            @Override public void onPageStarted(WebView w,String url,Bitmap icon){
                nativeVideo(false);lastHint="";
                document++;ready=false;main.removeCallbacks(fetch);resetLoad(url);
                if(freshReload)freshStarted=true;
                if(inbox&&interactive&&!fullSite&&!paused&&inboxLoading!=null)inboxLoading.run();
            }
            @Override public void onPageCommitVisible(WebView w,String url){install(url);}
            @Override public void onLoadResource(WebView w,String url){
                // Forward only this document's media URL, no request headers,
                // cookies or response bodies. The normal WebView request continues.
                if(!ready||interactive||disposed||paused||!"note".equals(type)||url==null||url.equals(lastHint)||
                        !url.startsWith("https://sns-video")||NativeImages.media(url).isEmpty())return;
                String current=w.getUrl();
                if(!trusted(current))return;
                String id=Uri.parse(current).getLastPathSegment();
                if(id==null||id.isEmpty())return;
                lastHint=url;
                eval("location.origin==='"+ORIGIN+"'&&window.__brData&&window.__brData.mediaHint&&window.__brData.mediaHint("+
                        JSONObject.quote(id)+","+JSONObject.quote(url)+")",null);
                if(!nativeVideo)schedule(40);
            }
            @Override public void onPageFinished(WebView w,String url){install(url);}
            @Override public void onReceivedError(WebView w,WebResourceRequest r,WebResourceError e){
                if(!r.isForMainFrame()||!currentMain(r.getUrl().toString())||disposed)return;
                int code=e.getErrorCode();
                // WebView may cancel an in-flight search navigation during a
                // user-selected redirect. ERR_ABORTED is not a network outage.
                if("search".equals(type)&&e.getDescription()!=null&&e.getDescription().toString().contains("ERR_ABORTED"))return;
                failLoad(code==WebViewClient.ERROR_FAILED_SSL_HANDSHAKE?"tls":"network",code);
            }
            @Override public void onReceivedSslError(WebView w,SslErrorHandler handler,android.net.http.SslError error){
                // Never proceed on an invalid certificate. Subresource failures are not
                // promoted to a main document failure.
                handler.cancel();
                if(error!=null&&currentMain(error.getUrl()))failLoad("tls",WebViewClient.ERROR_FAILED_SSL_HANDSHAKE);
            }
            @Override public void onReceivedHttpError(WebView w,WebResourceRequest r,WebResourceResponse response){
                if(!r.isForMainFrame()||disposed||!currentMain(r.getUrl().toString()))return;
                int status=response.getStatusCode();
                if(status>=400&&status<=599){
                    httpStatus=status;
                    // Login and verification can be delivered as an HTTP error document.
                    // Wait for real gate/content evidence rather than invalidating account state.
                    AppLog.i("OfficialLoad","sdk="+Build.VERSION.SDK_INT+" webMajor="+webMajor+" http="+status);
                    if("search".equals(type)){
                        final int ticket=document;
                        main.postDelayed(()->{
                            if(!disposed&&ticket==document&&httpStatus==status&&!usableSnapshot&&loadError.isEmpty()&&!interactive)
                                failLoad("http",status);
                        },1900);
                    }
                }
            }
        });
        layer.addView(web,new FrameLayout.LayoutParams(-1,-1));
    }
    private void install(String url){
        if(disposed||probing||!trusted(url)||!trusted(web.getUrl())||
                !Uri.parse(url).getPath().equals(Uri.parse(web.getUrl()).getPath()))return;
        if(!loadError.isEmpty()){
            // The real document arrived after the load deadline fired; the empty/compat
            // diagnosis is stale once the page commits, so still try to install.
            if(!"empty".equals(loadError)&&!"compat".equals(loadError))return;
            AppLog.i("OfficialLoad","late-install doc="+document+" old="+loadError+" attempts="+installAttempts);
            loadError="";errorCode=0;
            if(loadDeadline!=null)main.removeCallbacks(loadDeadline);
        }
        if(freshReload&&!freshStarted&&previousOrigin==0)return;
        int doc=document;
        if(installing==doc){if(ready)setMode();return;}
        if(installAttempts>=5){if(legacySyntax)installFallback(doc);else finishInstallFailure();return;}
        installing=doc;installAttempts++;
        evaluateAdapter(doc,script,false);
    }
    private void evaluateAdapter(int doc,String payload,boolean fallback){
        // This suffix must itself parse in older WebViews, even when the full
        // adapter was transpiled for them.
        String proofTail="\n;(function(){var a=window.__brData,p=window.performance;return {ok:!!a&&typeof a.get==='function'&&typeof a.act==='function'&&typeof a.silence==='function',compat:!!(a&&a.compatVersion),origin:Number(p&&(p.timeOrigin||(p.timing&&p.timing.navigationStart))||0)}})()";
        web.evaluateJavascript(payload+proofTail,r->{
            if(doc!=document||disposed)return;
            if(!loadError.isEmpty())return;
            JSONObject proof=null;
            try{proof=new JSONObject(r==null?"":r);}catch(JSONException ignored){}
            double origin=proof==null?0:proof.optDouble("origin",0);
            boolean stale=freshReload&&previousOrigin!=0&&origin==previousOrigin;
            if(stale)AppLog.i("PullRefresh","rejected same document callback "+doc);
            if(proof==null||!proof.optBoolean("ok")||stale){
                installing=-1;
                if(fallback){finishInstallFailure();return;}
                if(installAttempts==1&&!stale){probeSyntax(doc);return;}
                if(installAttempts<5)retryInstall(doc);else if(legacySyntax&&!stale)installFallback(doc);else finishInstallFailure();
                return;
            }
            compatAdapter=proof.optBoolean("compat");
            if(compatAdapter)AppLog.i("OfficialLoad","sdk="+Build.VERSION.SDK_INT+" webMajor="+webMajor+" mode=compat");
            if(freshReload)AppLog.i("PullRefresh","accepted new document "+doc+" originVerified="+(origin!=0&&origin!=previousOrigin));
            installedOrigin=origin;restoreCacheMode();ready=true;AppLog.i("OfficialLoad","installed doc="+doc+" type="+type+" receiver="+(receiver!=null)+" paused="+paused+" interactive="+interactive);setMode();refresh();
            // Preserve the current inbox visual-readiness handoff.
            if(inbox&&!interactive&&!paused&&chatPage())eval(InboxFirstFrame.PROBE,null);
        });
    }
    private void retryInstall(int doc){
        main.postDelayed(()->{if(doc==document&&!disposed&&!ready&&loadError.isEmpty())install(web.getUrl());},250L<<Math.min(3,Math.max(0,installAttempts-1)));
    }
    private void probeSyntax(int doc){
        probing=true;
        // CSP can disallow Function construction; only an actual SyntaxError
        // proves syntax incompatibility, all other failures remain unknown.
        web.evaluateJavascript("(function(){try{new Function('return ({a:1})?.a ?? 0');return 'supported'}catch(e){return e&&e.name==='SyntaxError'?'legacy':'unknown'}})()",r->{
            if(doc!=document||disposed||!loadError.isEmpty())return;
            probing=false;legacySyntax="\"legacy\"".equals(r);
            // Even on a confirmed legacy runtime, the production adapter is
            // the primary path. A syntax probe is diagnostic only until all
            // bounded attempts at executing that full adapter have failed.
            retryInstall(doc);
        });
    }
    private void installFallback(int doc){
        if(doc!=document||!legacySyntax||fallbackTried||disposed||!loadError.isEmpty())return;
        if(script==null||script.trim().isEmpty()){finishInstallFailure();return;}
        fallbackTried=true;
        String compat=loadCompat();
        if(compat.isEmpty()){finishInstallFailure();return;}
        installing=doc;
        evaluateAdapter(doc,compat,true);
    }
    private void finishInstallFailure(){
        failLoad(httpStatus!=0?"http":legacySyntax?"compat":"empty",httpStatus!=0?httpStatus:legacySyntax?COMPAT_SYNTAX:EMPTY_DOCUMENT);
    }
    private int inboxBottomPx, inboxWidth;
    void inboxBottom(int px){
        int n=Math.max(0,px);int width=web.getWidth();if(n==inboxBottomPx&&width==inboxWidth)return;inboxBottomPx=n;inboxWidth=width;syncInboxBottom();
    }
    private void syncInboxBottom(){
        if(!inbox||disposed||!ready||web.getWidth()<=0||!trusted(web.getUrl()))return;
        final int px=!fullSite&&interactive?inboxBottomPx:0;
        // Device pixels -> CSS pixels based on the real layout viewport. Standalone
        // desktop-width inboxes can have a non-1 initial WebView scale.
        final String css=
            "html.__br_chat .xhs-im-conv-list__scroll::after,html.__br_chat .conversation-list::after,html.__br_chat .chat-list::after,html.__br_chat .session-list::after{content:'';display:block;flex:0 0 var(--br-inbox-tail);height:var(--br-inbox-tail);pointer-events:none}"+
            "@supports not selector(:has(*)){html.__br_chat .xhs-im-conv-list>.xhs-im-conv-item:last-child{margin-bottom:var(--br-inbox-tail)!important}}"+
            "html.__br_chat .xhs-im-conv-list:not(:has(.xhs-im-conv-list__scroll))::after{content:'';display:block;flex:0 0 var(--br-inbox-tail);height:var(--br-inbox-tail);pointer-events:none}"+
            "html.__br_chat .xhs-im-conv-list:has(>.xhs-im-conv-item){overflow-y:auto!important}"+
            "html.__br_chat .xhs-im-chat-window:has(.xhs-im-input-bar),html.__br_chat .xhs-im-chat-window:has(.chat-footer){padding-bottom:var(--br-inbox-tail)!important}"+
            "html.__br_chat .xhs-im-input-bar,html.__br_chat .chat-footer{scroll-margin-bottom:var(--br-inbox-tail)!important}";
        web.evaluateJavascript("(function(){var d=document.documentElement;if(!d)return;var s=document.getElementById('__br_inset300');if(!"+px+"){if(s)s.remove();d.style.removeProperty('--br-inbox-tail');return;}if(!s){s=document.createElement('style');s.id='__br_inset300';s.textContent="+JSONObject.quote(css)+";(document.head||d).appendChild(s);}d.style.setProperty('--br-inbox-tail',Math.ceil("+px+"*d.clientWidth/"+Math.max(1,web.getWidth())+")+'px');})()",null);
    }
    void inboxMode(Consumer<String> open,Runnable loading,Consumer<String> note){
        inbox=true;inboxProfile=open;inboxLoading=loading;inboxNote=note;web.setVisibility(View.INVISIBLE);
    }
    boolean inboxPainted(){return inbox&&paintedInbox==document&&!disposed&&!fullSite;}
    /** Opening a note card from a chat must leave the inbox instead of rendering the note inside it. */
    private boolean openInboxNote(String url,boolean history){
        if(!inbox||!interactive||fullSite||disposed||paused||inboxNote==null||
                !trusted(url)||!Uri.parse(url).getPath().matches("^/(explore|discovery/item|red_video)/[^/]+.*"))return false;
        AppLog.i("Chat","intercept inbox note url="+url+" history="+history);
        if(history&&web.canGoBack())web.goBack();
        final Consumer<String> handler=inboxNote;
        main.post(()->{if(!disposed&&interactive&&!paused&&!fullSite)handler.accept(url);});
        return true;
    }
    /** A profile page that navigated to another user (for example from a follower row) belongs to that user. */
    void onProfileNav(java.util.function.Predicate<String> handler){profileNav=handler;}
    private boolean openProfileNav(String url,boolean intercept){
        // Native profile pages keep their supporting WebView hidden, so navigation
        // must be observed even when the source is not the visible interactive one.
        // Only the installed current document may trigger it: a reused WebView can
        // replay its previous profile URL right after we navigate it to a note, which
        // must never reopen the profile the user left earlier.
        if(inbox||fullSite||disposed||paused||!ready||profileNav==null||
                !trusted(url)||!Uri.parse(url).getPath().matches("/user/profile/[A-Za-z0-9_-]+/?"))return false;
        String target=Uri.parse(url).getPath().replaceAll("/+$","");
        String routePath="";
        try{routePath=Uri.parse(route).getPath();}catch(Throwable ignored){}
        if(routePath==null)routePath="";
        if(target.equals(routePath.replaceAll("/+$","")))return false;
        if(!intercept){
            // SPA history callbacks for an old page can arrive after a new navigation
            // starts. Treat it as a real navigation only while the WebView actually
            // sits on that profile URL.
            String now=web.getUrl();
            if(now==null||!trusted(now))return false;
            String nowPath="";
            try{nowPath=Uri.parse(now).getPath();}catch(Throwable ignored){}
            if(nowPath==null||!target.equals(nowPath.replaceAll("/+$","")))return false;
        }
        return profileNav.test(url);
    }
    private static final int RELATION_SEEK_STEPS = 24;
    private static final long RELATION_SEEK_DELAY = 110;
    private static final long RELATION_SEEK_TIMEOUT = 3400;
    /** Taps the avatar of a relation row inside the hidden page. The site only navigates for a real gesture. */
    void tapRelation(String key,Consumer<Boolean> done){
        if(!trusted(web.getUrl())||!ready||disposed){if(done!=null)done.accept(false);return;}
        if(!paused)render(false);
        seekRelation(key,0,SystemClock.uptimeMillis(),done);
    }
    /**
     * 3.0.41：原生关注/粉丝面板和背后网页各自滚动，网页里的那行可能已被虚拟列表回收。
     * 先让网页把列表滚回顶部再逐屏查找目标行，找到后滚动到视口中央再发真实触摸。
     */
    private void seekRelation(String key,int step,long started,Consumer<Boolean> done){
        if(disposed||!ready||!trusted(web.getUrl())){if(done!=null)done.accept(false);return;}
        int g=generation,d=document;
        String mode=step==0?"top":"down";
        String expr="location.origin==='"+ORIGIN+"'&&!!window.__brData&&window.__brData.relationSeek?window.__brData.relationSeek("+JSONObject.quote(key)+","+JSONObject.quote(mode)+"):\"\"";
        web.evaluateJavascript(expr,v->{
            if(disposed||g!=generation||d!=document){if(done!=null)done.accept(false);return;}
            String s=v==null?"":v.trim();
            try{if(s.length()>=2&&s.startsWith("\"")&&s.endsWith("\""))s=String.valueOf(new JSONTokener(s).nextValue());}catch(Exception ignored){s="";}
            String[] xy=s.split(",");
            if(xy.length==2){
                boolean ok=false;
                try{
                    float scale=web.getScale();
                    float x=Float.parseFloat(xy[0])*scale,y=Float.parseFloat(xy[1])*scale;
                    long t=SystemClock.uptimeMillis();
                    web.dispatchTouchEvent(MotionEvent.obtain(t,t,MotionEvent.ACTION_DOWN,x,y,0));
                    main.postDelayed(()->web.dispatchTouchEvent(MotionEvent.obtain(t,SystemClock.uptimeMillis(),MotionEvent.ACTION_UP,x,y,0)),70);
                    ok=true;
                }catch(Throwable ignored){ok=false;}
                if(done!=null)done.accept(ok);
                refresh();
                return;
            }
            long elapsed=SystemClock.uptimeMillis()-started;
            if("end".equals(s)||step>=RELATION_SEEK_STEPS||elapsed>=RELATION_SEEK_TIMEOUT){
                AppLog.i("Relations","tap-seek-miss step="+step+" result="+s+" elapsedMs="+elapsed);
                if(done!=null)done.accept(false);
                return;
            }
            main.postDelayed(()->seekRelation(key,step+1,started,done),RELATION_SEEK_DELAY);
        });
    }
    private boolean openInboxProfile(String url,boolean history){
        if(!inbox||!interactive||fullSite||disposed||paused||inboxProfile==null||
                !trusted(url)||!Uri.parse(url).getPath().matches("/user/profile/[A-Za-z0-9_-]+/?"))return false;
        AppLog.i("Chat","intercept inbox profile url="+url+" history="+history);
        if(history&&web.canGoBack())web.goBack();
        main.post(()->{if(!disposed&&interactive&&!paused&&!fullSite)inboxProfile.accept(url);});
        return true;
    }
    boolean ready(){return ready;}
    boolean chatPage(){
        String url=web.getUrl();
        return trusted(url)&&Uri.parse(url).getPath().matches("/(chat|im|message)(/.*)?");
    }
    void chatContent(Consumer<Boolean> result){
        if(!inbox||disposed||!interactive){result.accept(false);return;}
        String url=web.getUrl();
        if(url!=null&&!trusted(url)&&url.startsWith("https://")){result.accept(true);return;}
        if(inboxPainted()){result.accept(true);return;}
        // Require a visible list, chat window or login prompt. Bottom navigation
        // text alone is not a loaded inbox. Do not transfer conversation text.
        int doc=document;
        String check=InboxFirstFrame.PROBE;
        eval(check,v->{
            if(doc!=document||!interactive||paused||!"true".equals(v)){result.accept(false);return;}
            // An old compositor acknowledgement must not strand the only poll chain.
            final boolean[] delivered={false};
            Runnable retry=()->{if(!delivered[0]){delivered[0]=true;result.accept(false);}};
            main.postDelayed(retry,600);
            web.postVisualStateCallback(doc,new WebView.VisualStateCallback(){
                @Override public void onComplete(long request){
                    if(delivered[0])return;
                    delivered[0]=true;main.removeCallbacks(retry);
                    if(disposed||!interactive||paused||doc!=document||fullSite){result.accept(false);return;}
                    paintedInbox=doc;
                    // A real late-painting inbox beats an earlier adapter/no-data
                    // diagnosis, but never suppress a main frame transport failure.
                    if("empty".equals(loadError)||"compat".equals(loadError)){loadError="";errorCode=0;}
                    goodSnapshot();result.accept(true);
                }
            });
        });
    }
    void bind(String kind,Consumer<JSONObject> callback){
        nativeVideo(false);lastHint="";
        generation++;receiver=callback;type=kind;
        if(callback==null){main.removeCallbacks(fetch);return;}
        int g=generation,d=document;
        if(!loadError.isEmpty())main.post(()->{if(g==generation&&d==document)deliverDiagnostic();});
        else refresh();
    }
    void navigate(String url){
        if(!trusted(url)||disposed)return;
        restoreCacheMode();nativeVideo(false);
        document++;ready=false;upgrades=0;route=url;main.removeCallbacks(fetch);resetLoad(url);web.loadUrl(url);
    }
    void reloadFeed(String address){
        if(disposed||interactive||!trusted(address))return;
        restoreCacheMode();nativeVideo(false);
        // Bypass the HTTP resource cache only for this navigation. Don't clear shared cookies
        // or other pages. Old-document callbacks cannot satisfy a fresh reload.
        previousOrigin=installedOrigin;freshReload=true;freshStarted=false;
        savedCacheMode=web.getSettings().getCacheMode();web.getSettings().setCacheMode(WebSettings.LOAD_NO_CACHE);
        document++;ready=false;upgrades=0;route=address;main.removeCallbacks(fetch);resetLoad(address);web.stopLoading();
        AppLog.i("PullRefresh","uncached document navigation "+document);
        if(address.equals(web.getUrl()))web.reload();else web.loadUrl(address);
    }
    private void restoreCacheMode(){
        if(freshReload&&!disposed)web.getSettings().setCacheMode(savedCacheMode);
        freshReload=false;freshStarted=false;previousOrigin=0;
    }
    void reloadOfficial(String address){
        if(!interactive||disposed||!trusted(address))return;
        restoreCacheMode();if(!address.equals(web.getUrl())){navigate(address);return;}
        document++;ready=false;upgrades=0;route=address;main.removeCallbacks(fetch);resetLoad(address);
        web.reload();
    }
    String route(){return route;}
    boolean matches(String address){
        if(!address.equals(route))return false;
        if(!ready)return true;
        String actual=web.getUrl();
        if(!trusted(actual))return false;
        Uri requested=Uri.parse(address),loaded=Uri.parse(actual);
        String from=requested.getPath().replaceAll("/$","");
        if(searchPath(from))loaded=SearchSurface.effective(loaded);
        String to=loaded.getPath().replaceAll("/$","");
        if(!from.equals(to)&&!(searchPath(from)&&searchPath(to)))return false;
        String query=requested.getQueryParameter("keyword");
        String actualTerm=loaded.getQueryParameter("keyword");
        if(searchPath(from)&&searchPath(to)){
            String routeTerm=SearchSurface.keyword(loaded);
            return SearchTerm.matches(query,routeTerm,Uri.decode(routeTerm));
        }
        return query==null||query.equals(actualTerm)||(actualTerm!=null&&query.equals(Uri.decode(actualTerm)));
    }
    static boolean searchPath(String path){return path!=null&&path.matches("/search_result(_ai)?/?");}
    void expectSearch(String address){if(trusted(address))route=address;}
    void invalidate(){route="";document++;ready=false;main.removeCallbacks(fetch);resetLoad("");if(loadDeadline!=null)main.removeCallbacks(loadDeadline);}
    void standby(){bind("",null);pause();web.setVisibility(View.INVISIBLE);}
    void activate(){web.setVisibility(View.VISIBLE);resume();}
    // Pause just the hidden document's drawing and animations. Its login and
    // comment state can still be checked. Resume before any interactive action.
    private void render(boolean suspend){
        if(disposed||renderPaused==suspend)return;
        renderPaused=suspend;
        if(suspend)web.onPause();else web.onResume();
    }
    void nativeVideo(boolean on){
        if(disposed||nativeVideo==on)return;
        nativeVideo=on;
        if(on)fastUntil=Math.min(fastUntil,SystemClock.elapsedRealtime()+1000);
        else if(!paused)render(false);
    }
    void refresh(){
        if(!paused)render(false);
        idle=0;force=true;fastUntil=SystemClock.elapsedRealtime()+("profile".equals(type)?2100:3800);schedule(ready&&"profile".equals(type)?0:40);
    }
    void checkSelectedMedia(){
        if(disposed||paused||interactive||!ready||!"note".equals(type))return;
        // Dispatch the single follow-up read before constructing the decoder.
        // This lets the renderer resolve blob hints while Media3 initializes.
        main.removeCallbacks(fetch);force=true;sample();
    }
    void action(String op,String arg,Consumer<Boolean> done){
        if(!trusted(web.getUrl())||!ready||disposed){if(done!=null)done.accept(false);return;}
        if(!paused)render(false);
        int g=generation,d=document;
        String expr="location.origin==='"+ORIGIN+"'&&!!window.__brData&&"+
                ("search".equals(type)&&"search".equals(op)?SearchSurface.submit(host,arg):
                    "window.__brData.act("+JSONObject.quote(op)+","+JSONObject.quote(arg)+")");
        web.evaluateJavascript(expr,v->{
            if(disposed||g!=generation||d!=document)return;
            if(done!=null)done.accept("true".equals(v));
            refresh();
        });
    }
    void action(String op,String arg){action(op,arg,null);}
    private void schedule(long delay){
        main.removeCallbacks(fetch);
        if(!disposed&&ready&&loadError.isEmpty()&&!interactive&&!paused&&receiver!=null)main.postDelayed(fetch,delay);
    }
    private int searchSamplingDoc=-1,searchSamplingGeneration=-1,searchScriptDoc=-1;
    private long searchLastDelivery;
    private boolean searchRunning;
    void searchContinue(String term,String section,Consumer<JSONObject> done){
        if(disposed||paused||interactive||!ready||!"search".equals(type)||!trusted(web.getUrl())){
            done.accept(null);return;
        }
        final int g=generation,d=document;
        String expr="location.origin==='"+ORIGIN+"'&&window.__brData&&"+SearchSurface.more(host,term,section);
        web.evaluateJavascript(expr,value->{
            if(disposed||paused||interactive||g!=generation||d!=document)return;
            JSONObject result=null;
            try{if(value!=null&&value.startsWith("{"))result=new JSONObject(value);}catch(JSONException ignored){}
            done.accept(result);refresh();
        });
    }
    /** Search-only sampling: one renderer/read/parse/apply in flight. The installed
     * observer skips stable DOMs; rapid user actions coalesce instead of queueing
     * large overlapping snapshots. All other destinations retain their old timing. */
    private void sampleSearch(){
        final int g=generation,d=document;final boolean forced=force;
        if(searchRunning&&g==searchSamplingGeneration&&d==searchSamplingDoc)return;
        searchRunning=true;searchSamplingGeneration=g;searchSamplingDoc=d;
        force=false;
        final long start=SystemClock.elapsedRealtime();
        boolean install=searchScriptDoc!=d;
        String expr="location.origin==='"+ORIGIN+"'&&window.__brData&&"+SearchSurface.sample(host,forced,install);
        web.evaluateJavascript(expr,text->{
            if(disposed||g!=generation||d!=document||interactive||paused||!loadError.isEmpty()||receiver==null){
                // No stale evaluation is allowed to release a newer generation.
                if(searchSamplingGeneration==g&&searchSamplingDoc==d)searchRunning=false;
                return;
            }
            if(install&&text!=null&&("null".equals(text)||text.startsWith("{")))searchScriptDoc=d;
            if(text==null||!text.startsWith("{")||text.length()>2200000){
                if(text!=null&&text.length()>2200000)SearchDiagnostics.event("oversize",text.length(),0,0,0);
                searchDone(g,d,false,start);return;
            }
            parser.execute(()->{
                JSONObject data=null;
                try{data=new JSONObject(text);}catch(JSONException ignored){}
                final JSONObject result=data;
                main.post(()->{
                    if(disposed||g!=generation||d!=document||interactive||paused||receiver==null||!loadError.isEmpty()){
                        if(searchSamplingGeneration==g&&searchSamplingDoc==d)searchRunning=false;
                        return;
                    }
                    if(result!=null){
                        if(usable(result)||httpStatus==0&&result.optBoolean("unavailable"))goodSnapshot();
                        if(compatAdapter&&result.optBoolean("adapterError")){searchRunning=false;failLoad(httpStatus!=0?"http":"compat",httpStatus!=0?httpStatus:COMPAT_UNSUPPORTED);return;}
                        if(httpStatus==0||usableSnapshot)receiver.accept(result);
                    }
                    searchDone(g,d,result!=null,start);
                });
            });
        });
    }
    private void searchDone(int g,int d,boolean delivered,long started){
        if(disposed||g!=generation||d!=document||searchSamplingGeneration!=g||searchSamplingDoc!=d)return;
        searchRunning=false;
        long now=SystemClock.elapsedRealtime();
        if(delivered)searchLastDelivery=now;
        // Short steady polling is cheap (observer returns null without a scan)
        // and avoids the former several-second backoff during late hydration.
        long delay=force?35:now<fastUntil||now-searchLastDelivery<1800?420:850;
        schedule(Math.max(25,delay-Math.min(delay-25,now-started)));
    }
    private void sample(){
        if(disposed||!ready||!loadError.isEmpty()||paused||interactive||receiver==null||!trusted(web.getUrl()))return;
        if("search".equals(type)){sampleSearch();return;}
        final boolean forced=force;
        int g=generation,d=document;
        String expr="location.origin==='"+ORIGIN+"'&&window.__brData&&window.__brData.get("+JSONObject.quote(type)+","+force+")";
        force=false;
        web.evaluateJavascript(expr,text->{
            if(disposed||g!=generation||d!=document||interactive||paused||!loadError.isEmpty())return;
            boolean active=SystemClock.elapsedRealtime()<fastUntil;
            if(forced)AppLog.i("OfficialLoad","sample type="+type+" len="+(text==null?-1:text.length())+" recv="+(receiver!=null)+" active="+active);
            if(!active&&nativeVideo)render(true);
            if(text!=null&&text.startsWith("{"))idle=0;else if(!active)idle=Math.min(idle+1,6);
            // Keep rapid sampling for navigation and actions. Stable documents
            // back off, with an immediate refresh on the next user action.
            schedule(force?40:active?("profile".equals(type)&&idle<2?150:230):nativeVideo?3200:idle>=5?4000:idle>=2?2200:1150);
            if(text!=null&&text.length()>2200000){receiver.accept(null);return;}
            if(text==null||!text.startsWith("{"))return;
            parser.execute(()->{
                try{
                    JSONObject data=new JSONObject(text);
                    main.post(()->{
                        if(disposed||g!=generation||d!=document||interactive||paused||receiver==null||!loadError.isEmpty())return;
                        if(usable(data)||httpStatus==0&&data.optBoolean("unavailable"))goodSnapshot();
                        if(compatAdapter&&data.optBoolean("adapterError")){
                            failLoad(httpStatus!=0?"http":"compat",httpStatus!=0?httpStatus:COMPAT_UNSUPPORTED);return;
                        }
                        if(httpStatus!=0&&!usableSnapshot)return;
                        receiver.accept(data);
                    });
                }catch(JSONException ignored){}
            });
        });
    }
    private static boolean usable(JSONObject data){
        if(data.optBoolean("adapterError"))return false;
        if(data.optBoolean("blocked")||data.optBoolean("verify")||data.optBoolean("redVideo"))return true;
        JSONArray rows=data.optJSONArray("rows");
        JSONObject note=data.optJSONObject("note"),person=data.optJSONObject("person");
        return (rows!=null&&rows.length()>0)||(data.optBoolean("ready")&&!data.optString("empty").isEmpty())||
                (note!=null&&note.length()>0)||(person!=null&&!person.optString("name").isEmpty())||
                !data.optString("recipient").isEmpty();
    }
    private Runnable liveStarted;
    boolean hideCustomView(){
        if(customView==null)return false;
        View view=customView;customView=null;
        WebChromeClient.CustomViewCallback callback=customExit;customExit=null;
        if(view.getParent() instanceof ViewGroup)((ViewGroup)view.getParent()).removeView(view);
        host.bars(false);
        if(callback!=null)callback.onCustomViewHidden();
        return true;
    }
    void onRoomReady(Runnable callback){liveStarted=callback;}
    void present(boolean visible){
        present(visible,false);
    }
    void present(boolean visible,boolean full){
        nativeVideo(false);
        if(!visible)hideCustomView();
        fullSite=visible&&full;
        interactive=visible;if(full)paintedInbox=-1;if(!visible)liveStarted=null;
        if(inbox&&full)eval("(function(){var n=document.getElementById('__br_inbox_early');if(n&&n.parentNode)n.parentNode.removeChild(n)})()",null);
        ((ViewGroup)web.getParent()).setDescendantFocusability(visible?ViewGroup.FOCUS_AFTER_DESCENDANTS:ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        web.setImportantForAccessibility(visible?View.IMPORTANT_FOR_ACCESSIBILITY_AUTO:View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        web.setFocusable(visible);web.setFocusableInTouchMode(visible);
        if(!visible)web.clearFocus();
        setMode();refresh();
    }
    private void setMode(){
        if(!ready||disposed||!trusted(web.getUrl()))return;
        if(inbox)syncInboxBottom();
        web.evaluateJavascript("if(window.__brData){window.__brData.official="+interactive+";window.__brData.fullSite="+fullSite+";window.__brData.inbox="+inbox+";window.__brData.dark="+dark+";window.__brData.silence();if(document.getElementById('__br_chat')||window.__brData.fullSite){var n=document.getElementById('__br_inbox_early');if(n&&n.parentNode)n.parentNode.removeChild(n)}}",null);
    }
    void chatControl(String operation,Consumer<String> done){
        if(disposed||paused||!interactive||!inbox||fullSite||!ready||!chatPage())return;
        int g=generation,d=document;
        eval("location.origin==='"+ORIGIN+"'&&window.__brData&&window.__brData.chatControl&&window.__brData.chatControl("+JSONObject.quote(operation)+")",value->{
            if(disposed||paused||!interactive||fullSite||g!=generation||d!=document)return;
            try{done.accept((String)new JSONTokener(value).nextValue());}
            catch(Exception ignored){done.accept("unavailable");}
        });
    }
    void eval(String expression,java.util.function.Consumer<String> done){
        if(disposed||!trusted(web.getUrl())){if(done!=null)done.accept("");return;}
        web.evaluateJavascript(expression,v->{if(!disposed&&done!=null)done.accept(v==null?"":v);});
    }
    void pause(){paused=true;main.removeCallbacks(fetch);render(true);}
    void resume(){paused=false;if(!loadError.isEmpty())deliverDiagnostic();else refresh();}
    void release(){
        hideCustomView();
        disposed=true;receiver=null;main.removeCallbacksAndMessages(null);parser.shutdownNow();
        if(web.getParent()!=null)((ViewGroup)web.getParent()).removeView(web);
        web.stopLoading();web.setWebChromeClient(null);web.setWebViewClient(null);web.destroy();
    }
}
