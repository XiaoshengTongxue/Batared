package com.codex.xhsweb;

import android.app.*;
import android.content.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.concurrent.*;
import org.json.*;

/** Activity owns the Android navigation stack, agreement, and system integrations. */
public final class MainActivity extends Activity {
    static final String AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36";
    private static final int BLOB_READY=1, BLOB_PREPARING=0;
    private static final String UPDATE_URL=UpdateConfig.CONFIG_URL;
    private static final String PREF_AGREEMENT_ACCEPTED="agreement_accepted_v1", LEGACY_PREFS_NAME="tubered_prefs";
    private static java.lang.ref.WeakReference<MainActivity> live;
    private final ExecutorService downloads=Executors.newFixedThreadPool(3);
    private String appliedAccountId;
    private boolean switching, darkMode;
    private int brandColor;
    private NativeApp app;
    private FocusSearchLanding focusLanding;
    private boolean updateCheckQueued;
    ValueCallback<Uri[]> fileSelection;
    private static boolean updateCheckStarted;
    private Button agreementButton;
    private CheckBox agreementCheckBox;
    private CountDownTimer agreementCountdown;
    private Dialog agreementDialog;
    private boolean agreementWaitFinished;

    public int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    /** Each overlay samples only its active native page, never its own pixels. */
    GlassScene glassScene(){
        if(app==null||app.current==null||!app.current.primary||app.official)return null;
        return app.chatTab?app.chatGlassScene():app.current.key.equals("chat")?null:app.current.view;
    }
    private java.lang.ref.WeakReference<GlassScene> glassDemandPage;
    void syncGlassDemand(){
        GlassScene page=glassScene();
        GlassScene previous=glassDemandPage==null?null:glassDemandPage.get();
        if(previous!=page){
            if(previous!=null)previous.setSamplingDemand(false);
            glassDemandPage=page==null?null:new java.lang.ref.WeakReference<>(page);
        }
        if(page!=null){
            boolean top=app.header.getParent()==page.surface()&&app.header.needsBackdrop();
            page.setSamplingDemand(top||app.tabs.needsBackdrop());
        }
    }
    public void showToast(String s){runOnUiThread(()->{if(!isDestroyed()&&!isFinishing()) Toast.makeText(this,s,Toast.LENGTH_SHORT).show();});}
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        if(saved==null){StartupSheets.begin();updateCheckStarted=false;}
        Armor.boot(this);
        live=new java.lang.ref.WeakReference<>(this);
        AppLog.init(getApplicationContext());
        AppSettings.migrateLegacyUpdatePrompt(this);
        initAccounts();
        brandColor=ThemeColor.getPrimary(this);
        darkMode=AppSettings.isNightMode(this);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        bars(false);
        if(hasAcceptedAgreement()) startNative(); else showAgreementDialog();
    }
    private boolean contentRequestsFullscreen,systemBarsHidden;
    boolean barsHidden(){return systemBarsHidden;}
    @Override public void onWindowFocusChanged(boolean hasFocus){
        super.onWindowFocusChanged(hasFocus);
        if(hasFocus){bars(contentRequestsFullscreen);getWindow().getDecorView().post(()->StartupSheets.drain(this));}
    }
    void bars(boolean fullscreen){
        contentRequestsFullscreen=fullscreen;
        int flags=darkMode?0:8192|(Build.VERSION.SDK_INT>=26?16:0);
        boolean full=fullscreen||AppSettings.fullscreenReading(this);
        systemBarsHidden=full;
        Window window=getWindow();
        // Edge-to-edge: the page draws behind the status bar and the gesture bar.
        // MainActivity lays its own bars out around the reported window insets.
        ReadingSystemBars.edge(window,full,flags);
        window.setStatusBarColor(Color.TRANSPARENT);
        if(Build.VERSION.SDK_INT>=29){
            window.setNavigationBarColor(Color.TRANSPARENT);
            window.setNavigationBarContrastEnforced(false);
            window.setStatusBarContrastEnforced(false);
        }else{
            // Android 7-9: keep the navigation bar opaque and outside the app.
            window.setNavigationBarColor(full?Color.BLACK:darkMode?0xff15171b:Color.WHITE);
        }
        if(app!=null)app.setBarsHidden(full);
    }
    private void startNative(){
        if(switching||isDestroyed()||isFinishing()) return;
        String next=AccountStore.getCurrentId(this);
        if(!next.isEmpty()&&!next.equals(appliedAccountId)){
            switching=true;
            StartupIdentity.forget(this);
            if(app!=null)app.clearPrivatePages();
            else{MineCache.purge(this);new StartThumbs(this).clear();}
            if(app!=null){app.release();app=null;}
            setContentView(new ProgressBar(this));
            AccountStore.apply(this,AccountStore.load(this),next,()->{
                switching=false;
                AccountStore.setAppliedId(this,next);
                appliedAccountId=next;
                startNative();
            });
            return;
        }
        boolean focus=AppSettings.focusMode(this);
        if(app!=null&&app.focusMode!=focus)discardBrowserForFocus();
        if(focus){
            if(app==null)showFocusLanding();
            return;
        }
        focusLanding=null;
        if(app!=null) return;
        app=new NativeApp(this,darkMode,brandColor);
        setContentView(app.root);
        EyeCareOverlay.refresh(this);
        app.start();
        scheduleStartupCheck();
        app.root.postDelayed(this::checkClipboardLink,700);
    }
    private void scheduleStartupCheck(){
        if(updateCheckQueued)return;
        updateCheckQueued=true;
        getWindow().getDecorView().postDelayed(()->{if(!isDestroyed()&&!isFinishing())checkForUpdates();else updateCheckQueued=false;},4500);
    }
    void focusPreferenceChanged(){
        if(!isFinishing()&&!isDestroyed()&&hasAcceptedAgreement())startNative();
    }
    private void discardBrowserForFocus(){
        if(app==null)return;
        resumeWebTimers();
        app.release();app=null;
        bars(false);
    }
    private void showFocusLanding(){
        if(focusLanding==null)focusLanding=new FocusSearchLanding(this,darkMode,brandColor);
        if(focusLanding.getParent()==null){focusLanding.resetCompact();setContentView(focusLanding);EyeCareOverlay.refresh(this);focusLanding.requestApplyInsets();}
    }
    void updateFocusTerm(String term){
        FocusHistory.remember(this,term);
        if(focusLanding!=null&&!term.contentEquals(focusLanding.query.getText())){
            focusLanding.query.setText(term);focusLanding.query.setSelection(focusLanding.query.length());
        }
    }
    void submitFocusSearch(String term){
        if(term.isEmpty()||app!=null||switching||!AppSettings.focusMode(this)||isFinishing()||isDestroyed())return;
        app=new NativeApp(this,darkMode,brandColor);
        setContentView(app.root);EyeCareOverlay.refresh(this);app.startFocusSearch(term);
    }
    void backToFocusSearch(){
        if(!AppSettings.focusMode(this))return;
        discardBrowserForFocus();showFocusLanding();if(focusLanding!=null)focusLanding.resetCompact();
    }
    void leaveFocusMode(){
        if(!AppSettings.focusMode(this)||switching)return;
        AppSettings.setFocusMode(this,false);focusPreferenceChanged();
    }
    @Override public void onBackPressed(){if(app==null&&focusLanding!=null&&focusLanding.closeEditor())return;if(app==null||!app.back())super.onBackPressed();}
    private String lastClipboardLink="";
    // A copied Xiaohongshu share link should offer to open straight in the app.
    private void checkClipboardLink(){
        if(app==null||AppSettings.focusMode(this)||isDestroyed()||isFinishing()||!hasAcceptedAgreement())return;
        try{
            ClipboardManager manager=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            if(manager==null||!manager.hasPrimaryClip())return;
            ClipData clip=manager.getPrimaryClip();
            if(clip==null||clip.getItemCount()==0)return;
            CharSequence chars=clip.getItemAt(0).coerceToText(this);
            String text=chars==null?"":chars.toString();
            if(text.isEmpty()||text.length()>4000)return;
            Matcher matcher=Pattern.compile("https?://[^\\s\\u4e00-\\u9fff，。；、！\"“”<>]+").matcher(text);
            String link=null;
            while(matcher.find()){
                String candidate=matcher.group();
                try{
                    String host=Uri.parse(candidate).getHost();
                    if(host==null)continue;
                    host=host.toLowerCase(Locale.ROOT);
                    if(host.equals("www.xiaohongshu.com")||host.equals("xiaohongshu.com")||host.equals("xhslink.com")||host.endsWith(".xhslink.com")){link=candidate;break;}
                }catch(Exception ignored){}
            }
            if(link==null||link.equals(lastClipboardLink))return;
            lastClipboardLink=link;
            final String shared=link;
            ActionPanel.confirm(this,"打开小红书链接",shared,"打开",()->openClipboardLink(shared));
        }catch(Throwable ignored){}
    }
    private void openClipboardLink(String link){
        String host=Uri.parse(link).getHost();
        boolean shortLink=host!=null&&host.toLowerCase(Locale.ROOT).contains("xhslink.com");
        if(!shortLink){if(app!=null)app.openLink(link);return;}
        showToast("正在解析链接…");
        new Thread(()->{
            final String resolved=resolveRedirect(link);
            runOnUiThread(()->{
                if(app==null||AppSettings.focusMode(this))return;
                if(resolved==null||resolved.isEmpty())showToast("链接解析失败，请检查网络");
                else app.openLink(resolved);
            });
        },"Batared-link").start();
    }
    private String resolveRedirect(String link){
        String current=link;
        for(int i=0;i<6;i++){
            HttpURLConnection connection=null;
            try{
                connection=(HttpURLConnection)new URL(current).openConnection();
                connection.setInstanceFollowRedirects(false);connection.setConnectTimeout(8000);connection.setReadTimeout(8000);
                connection.setRequestProperty("User-Agent",AGENT);
                int code=connection.getResponseCode();
                String location=connection.getHeaderField("Location");
                if(code>=300&&code<400&&location!=null&&!location.isEmpty()){
                    if(location.startsWith("/")){Uri base=Uri.parse(current);location=base.getScheme()+"://"+base.getEncodedAuthority()+location;}
                    current=location;continue;
                }
                return current.contains("xiaohongshu.com")?current:null;
            }catch(Exception e){
                return current.contains("xiaohongshu.com")?current:null;
            }finally{if(connection!=null)connection.disconnect();}
        }
        return current.contains("xiaohongshu.com")?current:null;
    }
    private boolean timersPaused;
    @Override protected void onStop(){
        super.onStop();
        // WebView timers are process-wide. Only stop them when the entire
        // browsing activity is off screen, never when switching tabs.
        if(app!=null&&!timersPaused){app.feedSource.web.pauseTimers();timersPaused=true;}
    }
    private void resumeWebTimers(){
        if(timersPaused&&app!=null){app.feedSource.web.resumeTimers();timersPaused=false;}
    }
    @Override protected void onStart(){
        super.onStart();resumeWebTimers();
    }
    @Override protected void onResume(){
        super.onResume();
        bars(contentRequestsFullscreen);
        Armor.watch(this);
        if(!hasAcceptedAgreement())return;
        if(brandColor!=ThemeColor.getPrimary(this)||darkMode!=AppSettings.isNightMode(this)){recreate();return;}
        startNative();
        if(app!=null)app.resume();
        if(app!=null)app.root.postDelayed(this::checkClipboardLink,650);
        EyeCareOverlay.refresh(this);
    }
    @Override protected void onPause(){
        if(app!=null)app.pause();
        if((app!=null||!AppSettings.focusMode(this))&&!switching && hasAcceptedAgreement() && appliedAccountId!=null)AccountStore.capture(this,AccountStore.load(this),appliedAccountId);
        if(app!=null||!AppSettings.focusMode(this))CookieManager.getInstance().flush();
        super.onPause();
    }
    @Override public void onConfigurationChanged(Configuration config){super.onConfigurationChanged(config);bars(contentRequestsFullscreen);if(app!=null)app.resized();}
    @Override public void onTrimMemory(int level){
        super.onTrimMemory(level);
        if(app!=null&&level>=TRIM_MEMORY_RUNNING_LOW)app.trimProfile();
    }
    @Override protected void onDestroy(){
        resumeWebTimers();
        cancelAgreementCountdown();
        if(agreementDialog!=null)agreementDialog.dismiss();
        if(app!=null)app.release();
        if(fileSelection!=null)fileSelection.onReceiveValue(null);
        downloads.shutdown();
        if(peek()==this){live.clear();StartupSheets.activityGone();}
        super.onDestroy();
    }
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code==1001 && fileSelection!=null){
            fileSelection.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result,data));fileSelection=null;
        }
    }
    static MainActivity peek(){return live==null?null:live.get();}
    boolean clearCachesFromSettings(){
        if(isDestroyed() || isFinishing() || switching || app==null)return false;
        try{
            app.clearCaches();
            return true;
        }catch(RuntimeException e){
            AppLog.e("Settings","清理缓存失败",e);
            return false;
        }
    }
    static boolean currentDarkMode(Context context){return AppSettings.isNightMode(context);}
    static boolean canOpenToolkit(){MainActivity a=peek();return a!=null&&a.app!=null&&a.app.note()!=null;}
    static boolean openToolkitFromSettings(){
        if(!canOpenToolkit())return false;
        MainActivity a=peek();NoteToolkit.show(a,a.app.note(),a.darkMode,a.brandColor);return true;
    }
    void filterComments(String word){app.filterComments(word);}
    void handleShellHome(){app.home();}
    void openNotifications(){app.notifications(0);}
    void reloadShellPage(){app.reload();}
    void scrollToTop(){app.top();}
    void openShellAi(){app.ai();}
    void openShellLive(){app.live();}
    void openLogin(){app.login();}
    void openSettings(){startActivity(new Intent(this,SettingsActivity.class).putExtra("extra_dark_mode",darkMode));}
    static void openSettingsWithAccounts(){MainActivity a=peek();if(a!=null)a.startActivity(new Intent(a,SettingsActivity.class).putExtra("extra_open_accounts",true).putExtra("extra_dark_mode",a.darkMode));}
    void startNativeMediaDownload(String url,String name,String mime){
        String safe=NativeImages.media(url);
        if(safe.isEmpty()){showToast("该媒体暂时不可用");return;}
        String filename=sanitizeDownloadName(name,mime);
        DownloadStore.Item item=DownloadStore.create(filename,mime);
        downloads.execute(()->performHttpDownload(safe,filename,mime,OfficialSource.ORIGIN+"/",AGENT,item));
    }
    void downloadNoteVideo(JSONObject expected){
        JSONObject note=app==null?null:app.note();
        if(expected==null||note==null||!OfficialSource.trusted(note.optString("url"))||
                !note.optString("url").equals(expected.optString("url"))||
                !note.optString("url").equals(app.source.web.getUrl())){
            showToast("笔记已变化，请重新打开笔记工具");return;
        }
        if(!note.optBoolean("isVideo")){showToast("这篇笔记没有视频");return;}
        if(app.current.blocked||note.optBoolean("saveBlocked")){showToast("原文当前不允许保存视频");return;}
        java.util.List<String> candidates=app.current.reader.downloadCandidates();
        if(candidates.isEmpty()){showToast("当前没有可保存的完整视频文件，请稍后重试或切换视频源");return;}
        String name=note.optString("title").trim().replaceAll("[\\p{Cntrl}]"," ");
        if(name.isEmpty())name="Batared";
        if(name.length()>42)name=name.substring(0,42);
        String filename=sanitizeDownloadName(name+"_"+System.currentTimeMillis()+".mp4","video/mp4");
        DownloadStore.Item item=DownloadStore.create(filename,"video/mp4");
        showToast("视频已加入下载管理");
        downloads.execute(()->downloadFiles(candidates,filename,"video/mp4",OfficialSource.ORIGIN+"/",AGENT,item));
    }
    void downloadNoteImagesLikeBall(){
        JSONObject n=app.note(); JSONArray images=n==null?null:n.optJSONArray("images");
        if(images==null||images.length()==0){showToast("本篇还没有可用的图片");return;}
        String stem="Batared_"+System.currentTimeMillis();
        for(int i=0;i<Math.min(30,images.length());i++)startNativeMediaDownload(images.optString(i),stem+"_"+(i+1)+".jpg","image/jpeg");
    }
    /** Saves only the gallery image currently shown, not the whole note album. */
    void downloadCurrentNoteImage(){
        JSONObject n=app==null?null:app.note();
        if(n==null||app.current==null||app.current.reader==null){showToast("请先打开一篇笔记");return;}
        String image=app.current.reader.currentImageUrl();
        if(image.isEmpty()){showToast("当前没有可保存的图片");return;}
        int index=app.current.reader.currentImageIndex()+1;
        String stem="Batared_"+System.currentTimeMillis()+"_"+index;
        startNativeMediaDownload(image,stem+".jpg","image/jpeg");
        showToast("已开始保存第 "+index+" 张图片");
    }
    private void initAccounts() {
        java.util.List<AccountStore.Account> accounts = AccountStore.load(this);
        if (accounts.isEmpty()) {
            AccountStore.Account first = AccountStore.add(this, accounts, "账号 1");
            AccountStore.setCurrentId(this, first.id);
            AccountStore.setAppliedId(this, first.id);
        }
        String cur = AccountStore.getCurrentId(this);
        if (cur == null || cur.isEmpty()) {
            cur = accounts.get(0).id;
            AccountStore.setCurrentId(this, cur);
        }
        /* 以「真正注入过」的账号为准：若上次切号被中断，applied 仍是旧值，
           onResume 会发现 current != applied 并补一次切换 */
        String applied = AccountStore.getAppliedId(this);
        this.appliedAccountId = (applied == null || applied.isEmpty()) ? cur : applied;
        AppLog.i("Account", "init current=" + cur + " applied=" + this.appliedAccountId
                + " total=" + accounts.size());
    }

    boolean canShowStartupSheet(){return hasWindowFocus()&&!isFinishing()&&!isDestroyed()&&hasAcceptedAgreement();}
    private void checkForUpdates() {
        if (updateCheckStarted) {
            return;
        }
        updateCheckStarted = true;
        final Context applicationContext = getApplicationContext();
        final int launch=StartupSheets.generation();
        new Thread(new Runnable() {
            @Override // java.lang.Runnable
            public void run() {
                HttpURLConnection connection = null;
                try {
                    connection = (HttpURLConnection) new URL(MainActivity.UPDATE_URL).openConnection();
                    connection.setConnectTimeout(10000);
                    connection.setReadTimeout(10000);
                    connection.setInstanceFollowRedirects(true);
                    connection.setRequestProperty("User-Agent",
                            "Batared/" + MainActivity.this.getCurrentVersionName());
                    connection.setRequestProperty("Accept", "application/json");
                    int responseCode = connection.getResponseCode();
                    if (responseCode != 200) {
                        AppLog.e("Update", "check failed HTTP " + responseCode, null);
                        return;
                    }
                    String raw;
                    try(BufferedReader r=new BufferedReader(new InputStreamReader(connection.getInputStream(),"UTF-8"))){raw=CommunityInfo.read(r);}
                    CommunityInfo community=CommunityInfo.accept(applicationContext,raw);
                    UpdateConfig config=UpdateConfig.parse(raw);
                    String latestVersion = config.latestVersion;
                    String notice = config.notice;
                    String currentVersionName = MainActivity.this.getCurrentVersionName();
                    /* 2.2.3：must 列表命中当前版本 → 强制更新，绕过所有静音/跳过开关 */
                    final boolean mandatory = config.isMustUpdate(currentVersionName);
                    AppLog.i("Update", "current=" + currentVersionName + " latest="
                            + latestVersion + " noticeLength=" + notice.length()
                            + " must=" + mandatory);
                    boolean hasNewer = !latestVersion.isEmpty()
                            && MainActivity.this.compareVersions(currentVersionName, latestVersion) < 0;
                    boolean showUpdate=mandatory||(hasNewer&&!AppSettings.isUpdatePromptDisabled(applicationContext)
                            &&!latestVersion.equals(AppSettings.getSkippedUpdateVersion(applicationContext)));
                    new Handler(Looper.getMainLooper()).post(()->StartupSheets.offer(launch,community,showUpdate?config:null));
                } catch (Exception e) {
                    AppLog.e("Update", "check exception", e);
                } finally {
                    if (connection != null) {
                        connection.disconnect();
                    }
                }
            }
        }, "Batared-update-check").start();
    }

    public String getCurrentVersionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), BLOB_PREPARING).versionName;
        } catch (Exception e) {
            return "0";
        }
    }

    public int compareVersions(String str, String str2) {
        if (str == null) {
            str = "0";
        }
        if (str2 == null) {
            str2 = "0";
        }
        String[] strArrSplit = str.split("[^0-9]+");
        String[] strArrSplit2 = str2.split("[^0-9]+");
        int iMax = Math.max(strArrSplit.length, strArrSplit2.length);
        for (int i = BLOB_PREPARING; i < iMax; i += BLOB_READY) {
            int versionPart = parseVersionPart(strArrSplit, i);
            int versionPart2 = parseVersionPart(strArrSplit2, i);
            if (versionPart != versionPart2) {
                if (versionPart < versionPart2) {
                    return -1;
                }
                return BLOB_READY;
            }
        }
        return BLOB_PREPARING;
    }

    private int parseVersionPart(String[] strArr, int i) {
        if (i >= strArr.length || strArr[i].isEmpty()) {
            return BLOB_PREPARING;
        }
        try {
            return Integer.parseInt(strArr[i]);
        } catch (Exception e) {
            return BLOB_PREPARING;
        }
    }

    private boolean hasAcceptedAgreement() {
        SharedPreferences sharedPreferences = getSharedPreferences("batared_prefs", BLOB_PREPARING);
        if (sharedPreferences.getBoolean(PREF_AGREEMENT_ACCEPTED, false)) {
            return true;
        }
        if (!getSharedPreferences(LEGACY_PREFS_NAME, BLOB_PREPARING).getBoolean(PREF_AGREEMENT_ACCEPTED, false)) {
            return false;
        }
        sharedPreferences.edit().putBoolean(PREF_AGREEMENT_ACCEPTED, true).apply();
        return true;
    }

    public void cancelAgreementCountdown() {
        if (this.agreementCountdown != null) {
            this.agreementCountdown.cancel();
            this.agreementCountdown = null;
        }
    }

    public void updateAgreementButtonState() {
        if (this.agreementButton == null) {
            return;
        }
        boolean z = this.agreementWaitFinished && this.agreementCheckBox != null && this.agreementCheckBox.isChecked();
        this.agreementButton.setEnabled(z);
        this.agreementButton.setAlpha(z ? 1.0f : 0.45f);
        if (this.agreementWaitFinished) {
            this.agreementButton.setText("同意并继续");
        }
    }

    private void showAgreementDialog() {
        int i;
        cancelAgreementCountdown();
        this.agreementWaitFinished = false;
        this.agreementButton = null;
        this.agreementCheckBox = null;
        final Dialog dialog = new Dialog(this);
        this.agreementDialog = dialog;
        dialog.requestWindowFeature(BLOB_READY);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(false);
        dialog.setOnCancelListener(new DialogInterface.OnCancelListener() {
            @Override
            public void onCancel(DialogInterface dialogInterface) {
                MainActivity.this.cancelAgreementCountdown();
                MainActivity.this.agreementDialog = null;
                MainActivity.this.agreementButton = null;
                MainActivity.this.agreementCheckBox = null;
                MainActivity.this.finish();
            }
        });
        FrameLayout frameLayout = new FrameLayout(this);
        final int surface=darkMode?0xff15171b:Color.WHITE;
        final int ink=darkMode?0xfff4f4f6:0xff202128;
        final int muted=darkMode?0xffb7b8c2:0xff666976;
        final int accent=darkMode?ThemeColor.primaryForDark(brandColor):brandColor;
        frameLayout.setBackgroundColor(surface);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setVerticalScrollBarEnabled(false);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(BLOB_READY);
        linearLayout.setGravity(BLOB_READY);
        linearLayout.setPadding(dp(24), dp(24), dp(24), dp(24));
        scrollView.addView(linearLayout, new FrameLayout.LayoutParams(-1, -2));
        frameLayout.addView(scrollView, new FrameLayout.LayoutParams(-1, -1));
        ImageView imageView = new ImageView(this);
        imageView.setImageResource(R.drawable.ic_launcher);
        linearLayout.addView(imageView, new LinearLayout.LayoutParams(dp(82), dp(82)));
        TextView textView = new TextView(this);
        textView.setText("Batared");
        textView.setTextColor(accent);
        textView.setTextSize(26.0f);
        textView.setGravity(17);
        textView.setTypeface(null, BLOB_READY);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(10);
        linearLayout.addView(textView, layoutParams);
        TextView textView2 = new TextView(this);
        textView2.setText("使用说明与免责声明");
        textView2.setTextColor(ink);
        textView2.setTextSize(16.0f);
        textView2.setGravity(17);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = dp(4);
        layoutParams2.bottomMargin = dp(18);
        linearLayout.addView(textView2, layoutParams2);
        TextView textView3 = new TextView(this);
        textView3.setText(R.string.agreement_text);
        textView3.setTextColor(ink);
        textView3.setTextSize(14.0f);
        textView3.setLineSpacing(dp(4), 1.0f);
        textView3.setPadding(dp(16), dp(16), dp(16), dp(16));
        textView3.setBackground(roundedBackground(darkMode?0xff24262b:0xfff4f5f8, dp(16)));
        linearLayout.addView(textView3, new LinearLayout.LayoutParams(-1, -2));
        TextView textView4 = new TextView(this);
        textView4.setText("查看《Batared 用户许可协议（EULA）》");
        textView4.setTextColor(accent);
        textView4.setTextSize(14.0f);
        textView4.setGravity(17);
        textView4.setTypeface(null, BLOB_READY);
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams3.topMargin = dp(10);
        textView4.setPadding(BLOB_PREPARING, dp(6), BLOB_PREPARING, dp(6));
        textView4.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                EulaDialog.show(MainActivity.this, surface, accent, ink);
            }
        });
        linearLayout.addView(textView4, layoutParams3);
        TextView textView5 = new TextView(this);
        textView5.setText("使用提示：长按底栏的「我的」进入设置");
        textView5.setTextColor(accent);
        textView5.setTextSize(14.0f);
        textView5.setTypeface(null, BLOB_READY);
        textView5.setPadding(BLOB_PREPARING, dp(14), BLOB_PREPARING, BLOB_PREPARING);
        linearLayout.addView(textView5, new LinearLayout.LayoutParams(-1, -2));
        final CheckBox checkBox = new CheckBox(this);
        this.agreementCheckBox = checkBox;
        checkBox.setText("我已阅读并同意上述说明及《用户许可协议》");
        checkBox.setTextColor(ink);
        checkBox.setTextSize(14.0f);
        checkBox.setButtonTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_checked}, new int[BLOB_PREPARING]}, new int[]{accent, muted}));
        checkBox.setPadding(BLOB_PREPARING, dp(14), BLOB_PREPARING, dp(8));
        linearLayout.addView(checkBox, new LinearLayout.LayoutParams(-1, -2));
        Button button = new Button(this);
        this.agreementButton = button;
        button.setText("请阅读 5 秒");
        button.setTextColor(ThemeColor.onPrimary(this.brandColor));
        button.setTextSize(16.0f);
        button.setAllCaps(false);
        button.setEnabled(false);
        button.setAlpha(0.45f);
        button.setBackground(roundedBackground(this.brandColor, dp(24)));
        button.setStateListAnimator(null);
        linearLayout.addView(button, new LinearLayout.LayoutParams(-1, dp(50)));
        Button button2 = new Button(this);
        button2.setText("不同意，退出");
        button2.setTextColor(muted);
        button2.setTextSize(14.0f);
        button2.setAllCaps(false);
        button2.setBackgroundColor(BLOB_PREPARING);
        button2.setStateListAnimator(null);
        LinearLayout.LayoutParams layoutParams4 = new LinearLayout.LayoutParams(-1, dp(46));
        layoutParams4.topMargin = dp(4);
        linearLayout.addView(button2, layoutParams4);
        TextView textView6 = new TextView(this);
        textView6.setText("首次启动需同意，本提示仅显示一次。");
        textView6.setTextColor(muted);
        textView6.setTextSize(12.0f);
        textView6.setGravity(17);
        LinearLayout.LayoutParams layoutParams5 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams5.topMargin = dp(12);
        linearLayout.addView(textView6, layoutParams5);
        checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                MainActivity.this.updateAgreementButtonState();
            }
        });
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (!checkBox.isChecked()) {
                    return;
                }
                MainActivity.this.getSharedPreferences("batared_prefs", MainActivity.BLOB_PREPARING).edit().putBoolean(MainActivity.PREF_AGREEMENT_ACCEPTED, true).apply();
                MainActivity.this.cancelAgreementCountdown();
                MainActivity.this.agreementDialog = null;
                MainActivity.this.agreementButton = null;
                MainActivity.this.agreementCheckBox = null;
                dialog.dismiss();
                MainActivity.this.startNative();

            }
        });
        button2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                MainActivity.this.cancelAgreementCountdown();
                MainActivity.this.agreementDialog = null;
                MainActivity.this.agreementButton = null;
                MainActivity.this.agreementCheckBox = null;
                dialog.dismiss();
                MainActivity.this.finish();
            }
        });
        dialog.setContentView(frameLayout);
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(surface));
            window.setDimAmount(0.0f);
            window.setLayout(-1, -1);
            if (Build.VERSION.SDK_INT < 26) {
                i = 8192;
            } else {
                i = 8208;
            }
            ReadingSystemBars.apply(window,AppSettings.fullscreenReading(this),darkMode?0:i);
            window.setStatusBarColor(surface);
            window.setNavigationBarColor(surface);
        }
        this.agreementCountdown = new CountDownTimer(5000L, 1000L) {
            @Override
            public void onTick(long j) {
                if (MainActivity.this.agreementButton != null) {
                    MainActivity.this.agreementButton.setText("请阅读 " + ((int) Math.ceil(j / 1000.0d)) + " 秒");
                }
            }

            @Override
            public void onFinish() {
                MainActivity.this.agreementWaitFinished = true;
                MainActivity.this.agreementCountdown = null;
                MainActivity.this.updateAgreementButtonState();
            }
        }.start();
    }
    private GradientDrawable roundedBackground(int i, int i2) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(i2);
        return gradientDrawable;
    }
    public void performHttpDownload(String str, String str2, String str3, String str4,
            String str5, DownloadStore.Item item) {
        downloadFiles(java.util.Collections.singletonList(str),str2,str3,str4,str5,item);
    }
    private void downloadFiles(java.util.List<String> urls,String name,String mime,String ref,String agent,DownloadStore.Item item){
        boolean video=mime.startsWith("video/");
        String error="无法获取完整文件，请重试";
        for(String url:urls){
            HttpURLConnection connection=null;DownloadOutput output=null;
            try{
                DownloadStore.update(item,0,-1);
                for(int redirects=0;redirects<=4;redirects++){
                    if(NativeImages.media(url).isEmpty()||!url.startsWith("https://"))throw new IOException();
                    connection=(HttpURLConnection)new URL(url).openConnection();
                    connection.setInstanceFollowRedirects(false);connection.setConnectTimeout(12000);connection.setReadTimeout(30000);
                    connection.setRequestProperty("User-Agent",agent);connection.setRequestProperty("Accept-Encoding","identity");
                    connection.setRequestProperty("Accept",video?"video/*,*/*;q=0.8":"image/*,*/*;q=0.8");
                    if(ref!=null)connection.setRequestProperty("Referer",ref);
                    int code=connection.getResponseCode();
                    if(code==200||code==206)break;
                    if(code>=300&&code<400&&redirects<4&&connection.getHeaderField("Location")!=null){
                        url=new URL(connection.getURL(),connection.getHeaderField("Location")).toString();
                        connection.disconnect();connection=null;continue;
                    }
                    throw new IOException("HTTP "+code);
                }
                long total=connection.getContentLengthLong();
                if(connection.getResponseCode()==206){
                    String range=connection.getHeaderField("Content-Range");
                    if(total<=0||!("bytes 0-"+(total-1)+"/"+total).equalsIgnoreCase(range))throw new IOException();
                }
                String type=String.valueOf(connection.getContentType()).toLowerCase(Locale.ROOT);
                if(type.startsWith("text/")||type.contains("json")||type.contains("mpegurl")||type.contains("dash+xml"))throw new IOException();
                long bytes=0,lastUpdate=0;
                String filename=name,format=mime;
                try(BufferedInputStream input=new BufferedInputStream(connection.getInputStream(),65536)){
                    if(video){
                        byte[] head=new byte[16];input.mark(32);new DataInputStream(input).readFully(head);input.reset();
                        boolean webm=(head[0]&255)==0x1a&&(head[1]&255)==0x45&&(head[2]&255)==0xdf&&(head[3]&255)==0xa3;
                        if(webm){filename=name.substring(0,name.length()-4)+".webm";format="video/webm";}
                        else if(head[4]!='f'||head[5]!='t'||head[6]!='y'||head[7]!='p')throw new IOException();
                        item.name=filename;item.mimeType=format;
                    }
                    output=openDownloadOutput(filename,format);
                    byte[] buffer=new byte[65536];int count;
                    while((count=input.read(buffer))!=-1){
                        output.outputStream.write(buffer,0,count);bytes+=count;
                        long now=SystemClock.elapsedRealtime();
                        if(now-lastUpdate>350){DownloadStore.update(item,bytes,total);lastUpdate=now;}
                    }
                }
                if(bytes<=0||total>=0&&bytes!=total)throw new IOException();
                if(video)checkVideo(output);
                completeDownloadOutput(output);
                DownloadStore.update(item,bytes,bytes);DownloadStore.success(item,output.mediaUri,output.file);
                boolean shared=output.mediaUri!=null;
                output=null;
                Haptics.play(this,Haptics.DONE);
                showToast((shared?"已保存到 Download/Batared/":"已保存，可在下载管理查看 ")+filename);
                return;
            }catch(Exception failure){
                if(output!=null)try{deleteDownloadOutput(output);}catch(Exception ignored){}
                AppLog.i("Download","attempt failed "+failure.getClass().getSimpleName());
                if(failure instanceof SecurityException||failure.getMessage()!=null&&failure.getMessage().contains("ENOSPC")){
                    error="请检查下载目录权限和剩余空间";break;
                }
                if(video)error="没有获取到完整视频，请切换视频源或重新打开笔记";
            }finally{if(connection!=null)connection.disconnect();}
        }
        DownloadStore.failed(item,error);Haptics.play(this,Haptics.FAIL);showToast("下载失败 "+error);
    }
    private void checkVideo(DownloadOutput output) throws IOException{
        output.outputStream.flush();
        android.media.MediaExtractor probe=new android.media.MediaExtractor();
        try{
            if(output.mediaUri!=null)probe.setDataSource(this,output.mediaUri,null);
            else probe.setDataSource(output.file.getAbsolutePath());
            for(int i=0;i<probe.getTrackCount();i++){
                String mime=probe.getTrackFormat(i).getString(android.media.MediaFormat.KEY_MIME);
                if(mime!=null&&mime.startsWith("video/")){
                    probe.selectTrack(i);if(probe.getSampleTime()>=0)return;
                }
            }
            throw new IOException("无法读取视频轨道");
        }finally{probe.release();}
    }

    public DownloadOutput openDownloadOutput(String str, String str2) throws Exception {
        DownloadOutput downloadOutput = new DownloadOutput();
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues contentValues = new ContentValues();
            contentValues.put("_display_name", str);
            contentValues.put("mime_type", str2);
            contentValues.put("relative_path", Environment.DIRECTORY_DOWNLOADS + "/Batared");
            contentValues.put("is_pending", Integer.valueOf(BLOB_READY));
            downloadOutput.mediaUri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues);
            if (downloadOutput.mediaUri == null) {
                throw new IllegalStateException("无法创建下载文件");
            }
            try{downloadOutput.outputStream = getContentResolver().openOutputStream(downloadOutput.mediaUri, "w");}
            catch(Exception e){getContentResolver().delete(downloadOutput.mediaUri,null,null);throw e;}
            if (downloadOutput.outputStream == null) {
                getContentResolver().delete(downloadOutput.mediaUri, null, null);
                throw new IllegalStateException("无法写入下载目录");
            }
        } else {
            File externalStoragePublicDirectory = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            if (externalStoragePublicDirectory == null || checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != 0) {
                externalStoragePublicDirectory = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            }
            if (externalStoragePublicDirectory == null) {
                externalStoragePublicDirectory = getFilesDir();
            }
            if (!externalStoragePublicDirectory.exists() && !externalStoragePublicDirectory.mkdirs()) {
                throw new IllegalStateException("无法创建下载目录");
            }
            downloadOutput.file = new File(externalStoragePublicDirectory, str);
            downloadOutput.outputStream = new FileOutputStream(downloadOutput.file);
        }
        return downloadOutput;
    }

    private void completeDownloadOutput(DownloadOutput downloadOutput) throws Exception {
        downloadOutput.outputStream.flush();
        downloadOutput.outputStream.close();
        if (downloadOutput.mediaUri != null) {
            ContentValues contentValues = new ContentValues();
            contentValues.put("is_pending", Integer.valueOf(BLOB_PREPARING));
            if(getContentResolver().update(downloadOutput.mediaUri,contentValues,null,null)!=1)throw new IOException("写入下载目录失败");
        } else if (downloadOutput.file != null) {
            MediaScannerConnection.scanFile(this, new String[]{downloadOutput.file.getAbsolutePath()}, null, null);
        }
    }

    public void deleteDownloadOutput(DownloadOutput downloadOutput) {
        if (downloadOutput == null) {
            return;
        }
        try {
            downloadOutput.outputStream.close();
        } catch (Exception e) {
        }
        if (downloadOutput.mediaUri != null) {
            getContentResolver().delete(downloadOutput.mediaUri, null, null);
        } else if (downloadOutput.file != null) {
            downloadOutput.file.delete();
        }
    }
    private String sanitizeDownloadName(String str, String str2) {
        String strTrim = str == null ? "" : str.trim();
        if (strTrim.isEmpty() || strTrim.startsWith("downloadfile")) {
            strTrim = "Batared_" + System.currentTimeMillis();
        }
        String strReplaceAll = strTrim.replaceAll("[\\\\/:*?\"<>|]", "_");
        int iLastIndexOf = strReplaceAll.lastIndexOf(46);
        if (iLastIndexOf <= 0 || iLastIndexOf == strReplaceAll.length() - 1) {
            String extensionFromMimeType = MimeTypeMap.getSingleton().getExtensionFromMimeType(str2);
            if (extensionFromMimeType == null || extensionFromMimeType.isEmpty()) {
                extensionFromMimeType = "bin";
            }
            return strReplaceAll + "." + extensionFromMimeType;
        }
        return strReplaceAll;
    }
    static final class DownloadOutput {
        File file;
        Uri mediaUri;
        OutputStream outputStream;

        DownloadOutput() {
        }
    }
}

