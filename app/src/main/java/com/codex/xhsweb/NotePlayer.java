package com.codex.xhsweb;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import androidx.media3.common.*;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.datasource.HttpDataSource;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.LoadControl;
import androidx.media3.exoplayer.upstream.DefaultAllocator;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy;
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy;
import java.util.*;
import static android.view.Gravity.*;
import static android.view.View.*;

/** One decoder and one surface, retained across inline and fullscreen layouts. */
final class NotePlayer extends NativeUi implements Player.Listener {
    static final class State {
        long position;
        boolean play=true, muted;
        float speed=1f;
        String preferred="";
        int source=-1,quality=-1;
    }
    private static final class NoteBuffer extends DefaultLoadControl {
        NoteBuffer(){
            super(new DefaultAllocator(true,C.DEFAULT_BUFFER_SEGMENT_SIZE),15000,30000,2500,5000,
                    DEFAULT_TARGET_BUFFER_BYTES,false,0,false);
        }
        @Override public boolean shouldContinueLoading(LoadControl.Parameters params){
            // Keep a short runway for resuming, but don't keep filling the
            // normal forward buffer while reading comments or paused.
            return (params.playWhenReady||params.bufferedDurationUs<8000000L)
                    &&super.shouldContinueLoading(params);
        }
    }
    private static final class MediaRetry extends DefaultLoadErrorHandlingPolicy {
        @Override public long getRetryDelayMsFor(LoadErrorHandlingPolicy.LoadErrorInfo info){
            // Repeating a rejected or expired signed request wastes a radio
            // wake-up. Allow the normal range retries for network interruptions.
            if(info.exception instanceof HttpDataSource.InvalidResponseCodeException){
                int code=((HttpDataSource.InvalidResponseCodeException)info.exception).responseCode;
                if(code==400||code==401||code==403||code==404||code==410)return C.TIME_UNSET;
            }
            return super.getRetryDelayMsFor(info);
        }
    }
    private final NativeReader reader;
    private final State state;
    private final ArrayList<VideoSource> sources=new ArrayList<>();
    private final Set<String> failed=new HashSet<>();
    private final int sourceMode,qualityMode,target;
    private final Comparator<VideoSource> order;
    private VideoSource current,previous;
    private final ExoPlayer engine;
    final FrameLayout view=new FrameLayout(a);
    private View surface;
    private final LinearLayout panel=box(true);
    private final TextView badge=line("内置播放",12,Color.WHITE,false);
    private final TextView clock=line("",12,Color.WHITE,false),rate=line("",14,Color.WHITE,true);
    private final ImageView toggle=button(R.drawable.n_play,"播放",this::toggle);
    private final ImageView sound=button(R.drawable.n_sound,"静音",this::mute);
    private final SeekBar seek=new SeekBar(a);
    private final ProgressBar spinner=new ProgressBar(a);
    private final PlaybackPulse pulse=new PlaybackPulse();
    private final Runnable hide=()->show(false);
    private final Runnable tick=this::update;
    private final Runnable retry=this::next;
    private final Runnable showSpinner=()->spinner.setVisibility(VISIBLE);
    private final Runnable openPending=this::launch;
    private final Runnable leaveScreen=this::suspend;
    private android.app.Dialog speeds,choices;
    private boolean started,released,frame,changing,dragging,fast,retriedStall;
    private boolean pending,outside,autoPaused,useTexture,promoted;
    private int actual,attempts;
    private long displayedSecond=-1,displayedDuration=-1;
    private long preparedAt,readyAt;
    private double ratio;

    NotePlayer(NativeReader reader,State state,List<VideoSource> initial){
        super(reader.a,reader.dark,reader.accent);
        this.reader=reader;this.state=state;
        sourceMode=AppSettings.videoSource(a);qualityMode=AppSettings.videoQuality(a);
        if(state.source!=sourceMode||state.quality!=qualityMode)state.preferred="";
        state.source=sourceMode;state.quality=qualityMode;
        android.util.DisplayMetrics screen=a.getResources().getDisplayMetrics();
        PowerManager power=a.getSystemService(PowerManager.class);
        target=VideoSource.target(qualityMode,Math.min(screen.widthPixels,screen.heightPixels),
                power!=null&&power.isPowerSaveMode());
        order=VideoSource.order(sourceMode,qualityMode,target);
        sources.addAll(initial);sources.sort(order);
        if(awaitPage())reader.app.source.checkSelectedMedia();
        // Only HTTPS URLs supplied by this note. No cookie copying, local-file
        // data source, or changes to the WebView's login and download behavior.
        DefaultHttpDataSource.Factory http=new DefaultHttpDataSource.Factory()
                .setUserAgent(MainActivity.AGENT)
                .setDefaultRequestProperties(Collections.singletonMap("Referer",OfficialSource.ORIGIN+"/"))
                .setConnectTimeoutMs(6000).setReadTimeoutMs(8000);
        engine=new ExoPlayer.Builder(a,new DefaultRenderersFactory(a).setEnableDecoderFallback(true))
                .setLoadControl(new NoteBuffer())
                .setMediaSourceFactory(new DefaultMediaSourceFactory(http)
                        .setLoadErrorHandlingPolicy(new MediaRetry())).build();
        engine.setAudioAttributes(AudioAttributes.DEFAULT,true);
        engine.setHandleAudioBecomingNoisy(true);
        engine.addListener(this);
        useTexture=Build.VERSION.SDK_INT<29;
        attachSurface();
        view.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            fit();reader.resumeFrameCheck();
        });
        spinner.setIndeterminateTintList(ColorStateList.valueOf(Color.WHITE));
        spinner.setVisibility(GONE);view.addView(spinner,frame(dp(28),dp(28),CENTER));
        controls();
    }

    // SurfaceView permits direct composition and frame-rate matching. On older
    // versions keep the existing scrolling and clipping behavior.
    private void attachSurface(){
        if(surface!=null){
            engine.clearVideoSurface();
            view.removeView(surface);
        }
        if(useTexture){
            TextureView texture=new TextureView(a);
            texture.setOpaque(false);surface=texture;
            engine.setVideoTextureView(texture);
        }else{
            SurfaceView direct=new SurfaceView(a);
            if(Build.VERSION.SDK_INT>=34)
                direct.setSurfaceLifecycle(SurfaceView.SURFACE_LIFECYCLE_FOLLOWS_ATTACHMENT);
            surface=direct;engine.setVideoSurfaceView(direct);
        }
        view.addView(surface,0,frame(MATCH,MATCH,CENTER));
        fit();
    }

    private void controls(){
        view.setContentDescription("视频播放控制");
        badge.setShadowLayer(dp(3),0,dp(1),Color.BLACK);
        pad(badge,16,0,12,0);
        click(badge,this::selectSource);
        view.addView(badge,frame(WRAP,dp(60),TOP|START));
        view.setOnClickListener(v->{
            if(!state.play)toggle();
            else show(panel.getVisibility()!=VISIBLE);
        });
        panel.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.TRANSPARENT,0x76000000,0xA6000000}));
        pad(panel,6,5,6,3);
        view.addView(panel,frame(MATCH,WRAP,BOTTOM));
        seek.setMax(1000);seek.setContentDescription("播放进度");
        ColorStateList white=ColorStateList.valueOf(Color.WHITE);
        seek.setProgressTintList(white);seek.setThumbTintList(white);
        seek.setProgressBackgroundTintList(ColorStateList.valueOf(0x60FFFFFF));
        seek.setSecondaryProgressTintList(ColorStateList.valueOf(0x99FFFFFF));
        seek.setEnabled(false);panel.addView(seek,MATCH,dp(36));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar bar){
                dragging=true;view.removeCallbacks(hide);
                bar.getParent().requestDisallowInterceptTouchEvent(true);
            }
            public void onProgressChanged(SeekBar bar,int value,boolean user){
                if(!user||released)return;
                long duration=engine.getDuration();
                if(duration<=0)return;
                long target=duration*value/1000;
                displayTime(target,duration);
                if(!dragging)engine.seekTo(target);
            }
            public void onStopTrackingTouch(SeekBar bar){
                dragging=false;bar.getParent().requestDisallowInterceptTouchEvent(false);
                if(released)return;
                long duration=engine.getDuration();
                if(duration>0)engine.seekTo(duration*bar.getProgress()/1000);
                pulse.reset();show(true);
            }
        });
        LinearLayout row=box(false);panel.addView(row,MATCH,dp(44));
        row.addView(toggle,dp(46),MATCH);
        clock.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));
        row.addView(clock,lp(0,MATCH,1));
        rate.setGravity(CENTER);rate.setContentDescription("播放倍速");
        click(rate,this::selectSpeed);row.addView(rate,dp(60),MATCH);
        pad(sound,11,11,11,11);row.addView(sound,dp(46),MATCH);
        toggle.setColorFilter(Color.WHITE);sound.setColorFilter(Color.WHITE);
        icons();displayTime(state.position,0);
    }

    Set<String> sources(){return failed;}
    String selectedUrl(){return current==null?"":current.url;}
    private VideoSource find(String url){
        for(VideoSource s:sources)if(s.url.equals(url))return s;
        return null;
    }
    void addSources(List<VideoSource> more){
        if(released)return;
        for(VideoSource s:more){
            VideoSource known=find(s.url);
            if(known!=null){
                if(known.page()&&!s.page())continue;
                sources.set(sources.indexOf(known),s);
                if(current==known)current=s;
            }else if(sources.size()<32)sources.add(s);
        }
        sources.sort(order);
        VideoSource best=sources.get(0);
        if(pending&&best.page())launch();
        // On slow devices the observer can finish after prepare() starts.
        // The preferred rendition may replace an unrendered fallback once.
        // Respect a manual choice, a failed source and any visible first frame.
        if(started&&!frame&&!changing&&!promoted&&current!=null&&state.preferred.isEmpty()
                &&!failed.contains(best.url)&&!best.url.equals(current.url)
                &&order.compare(best,current)<0&&(best.page()||qualityMode!=0)){
            promoted=true;current=best;open();
        }
        if(current!=null)badge();
    }
    private boolean awaitPage(){
        return sourceMode==0&&qualityMode==0&&!sources.get(0).page()&&state.preferred.isEmpty();
    }
    void start(){
        if(released)return;
        if(outside){
            outside=false;view.removeCallbacks(leaveScreen);
            if(autoPaused){autoPaused=false;state.play=true;engine.play();}
        }
        if(started||pending)return;
        if(awaitPage()){
            // Give the selected HTML source one render before committing to a
            // fallback. Never interrupt ongoing playback for a late candidate.
            pending=true;
            view.postDelayed(openPending,320);
        }else launch();
    }
    private void launch(){
        view.removeCallbacks(openPending);pending=false;
        if(released||started||outside)return;
        started=true;
        VideoSource pinned=find(state.preferred);
        current=pinned!=null?pinned:sources.get(0);
        open();
    }
    void outOfView(){
        if(released||outside)return;
        outside=true;view.postDelayed(leaveScreen,700);
    }
    private void suspend(){
        if(!released&&outside&&started&&state.play){
            autoPaused=true;engine.pause();pulse.reset();view.setKeepScreenOn(false);
        }
    }
    private void open(){
        changing=false;frame=false;pulse.reset();
        readyAt=0;actual=0;badge();view.setKeepScreenOn(false);
        view.removeCallbacks(showSpinner);spinner.setVisibility(GONE);
        // A stream with only an audio track must never play behind a still image.
        engine.setVolume(0f);
        engine.setMediaItem(MediaItem.fromUri(current.url),state.position);
        TrackSelectionParameters.Builder tracks=engine.getTrackSelectionParameters().buildUpon()
                .clearVideoSizeConstraints().setForceHighestSupportedBitrate(target==Integer.MAX_VALUE);
        if(current.adaptive&&target!=Integer.MAX_VALUE){
            tracks.setViewportSize(target*16/9,target,true);
        }else tracks.clearViewportSizeConstraints();
        engine.setTrackSelectionParameters(tracks.build());
        engine.setPlaybackSpeed(state.speed);
        engine.setPlayWhenReady(state.play&&!autoPaused);
        preparedAt=SystemClock.elapsedRealtime();engine.prepare();show(true);
    }
    private void scheduleRetry(){
        if(released||changing)return;
        changing=true;
        if(frame)state.position=engine.getCurrentPosition();
        engine.setVolume(0f);view.setKeepScreenOn(false);view.removeCallbacks(tick);
        // Avoid changing the playlist from inside a Media3 listener dispatch.
        view.post(retry);
    }
    private void next(){
        if(released)return;
        failed.add(current.url);
        if(state.preferred.equals(current.url))state.preferred="";
        if(previous!=null&&!failed.contains(previous.url)){
            current=previous;previous=null;state.preferred=current.url;
            a.showToast("该视频源无法播放，已切回上一个版本");
            open();return;
        }
        for(VideoSource s:sources){
            if(!failed.contains(s.url)&&attempts<5){
                attempts++;current=s;open();return;
            }
        }
        for(VideoSource s:sources)failed.add(s.url);
        reader.nativeFailed(this);
    }
    @Override public void onPlayerError(PlaybackException error){
        if(released||changing)return;
        AppLog.i("Playback","内置播放器错误 "+error.errorCode);
        scheduleRetry();
    }
    @Override public void onTracksChanged(Tracks tracks){
        // Skip audio-only renditions before opening their audio decoder.
        if(released||changing||tracks.isEmpty())return;
        if(!tracks.isTypeSelected(C.TRACK_TYPE_VIDEO)){scheduleRetry();return;}
        if(!current.adaptive||target==Integer.MAX_VALUE)return;
        // Manifests can contain portrait tracks. Set a ceiling on their real
        // short edge, keeping network adaptation available below it.
        int width=0,height=0;
        for(Tracks.Group group:tracks.getGroups()){
            if(group.getType()!=C.TRACK_TYPE_VIDEO)continue;
            for(int i=0;i<group.length;i++){
                Format f=group.getTrackFormat(i);
                if(!group.isTrackSupported(i)||f.width<=0||f.height<=0||Math.min(f.width,f.height)>target)continue;
                width=Math.max(width,f.width);height=Math.max(height,f.height);
            }
        }
        TrackSelectionParameters params=engine.getTrackSelectionParameters();
        if(width>0&&height>0&&(width!=params.maxVideoWidth||height!=params.maxVideoHeight))
            engine.setTrackSelectionParameters(params.buildUpon().setMaxVideoSize(width,height).build());
    }
    @Override public void onVideoSizeChanged(VideoSize size){
        if(released||changing||size.width<=0||size.height<=0)return;
        actual=Math.min(size.width,size.height);badge();
        ratio=(double)size.width*size.pixelWidthHeightRatio/size.height;
        reader.nativeSize(this,ratio);fit();
    }
    private void fit(){
        int w=view.getWidth(),h=view.getHeight();
        if(released||ratio<=0||w<=0||h<=0)return;
        int width=Math.min(w,(int)Math.round(h*ratio)),height=Math.min(h,(int)Math.round(w/ratio));
        FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)surface.getLayoutParams();
        if(lp.width!=width||lp.height!=height){
            lp.width=width;lp.height=height;surface.setLayoutParams(lp);
        }
    }
    @Override public void onRenderedFirstFrame(){
        if(released||changing||frame)return;
        VideoSize size=engine.getVideoSize();
        if(size.width>0&&size.height>0){actual=Math.min(size.width,size.height);badge();}
        frame=true;previous=null;reader.nativeFrame(this);
        engine.setVolume(state.muted?0f:1f);
        show(true);
    }
    @Override public void onPlaybackStateChanged(int status){
        if(released||changing)return;
        view.removeCallbacks(showSpinner);spinner.setVisibility(GONE);
        if(status==Player.STATE_BUFFERING)view.postDelayed(showSpinner,550);
        if(status==Player.STATE_READY&&readyAt==0)readyAt=SystemClock.elapsedRealtime();
        if(status==Player.STATE_ENDED){
            if(!frame){scheduleRetry();return;}
            state.play=false;icons();show(true);
        }
        refreshProgress();
    }
    @Override public void onPositionDiscontinuity(Player.PositionInfo old,Player.PositionInfo now,int reason){
        if(released||changing)return;
        pulse.reset();refreshProgress();
    }
    @Override public void onPlayWhenReadyChanged(boolean play,int reason){
        if(released||changing||engine.getPlaybackState()==Player.STATE_ENDED)return;
        if(autoPaused&&!play)return;
        state.play=play;icons();show(true);
    }
    @Override public void onIsPlayingChanged(boolean playing){
        if(released||changing)return;
        view.setKeepScreenOn(playing);
        if(playing)show(true);
        else{view.removeCallbacks(hide);refreshProgress();}
    }
    private void refreshProgress(){
        view.removeCallbacks(tick);
        if(started&&!released&&!changing)view.post(tick);
    }
    private void recover(boolean picture){
        if(picture&&!useTexture){
            if(frame)state.position=engine.getCurrentPosition();
            useTexture=true;attachSurface();open();return;
        }
        boolean other=false;
        for(VideoSource s:sources)if(!current.url.equals(s.url)&&!failed.contains(s.url)){other=true;break;}
        if(frame&&!other&&!retriedStall){
            retriedStall=true;state.position=engine.getCurrentPosition();open();
        }else scheduleRetry();
    }
    private void update(){
        if(released||changing)return;
        long now=SystemClock.elapsedRealtime(),position=engine.getCurrentPosition();
        boolean controls=panel.getVisibility()==VISIBLE&&!outside;
        if(controls){
            long duration=engine.getDuration();
            boolean canSeek=duration>0&&engine.isCurrentMediaItemSeekable();
            seek.setEnabled(canSeek);
            if(!dragging){
                if(canSeek){
                    seek.setProgress((int)(position*1000/duration));
                    seek.setSecondaryProgress(engine.getBufferedPercentage()*10);
                }
                displayTime(position,duration);
            }
        }
        if(autoPaused){pulse.reset();return;}
        if(!frame){
            if(readyAt!=0?now-readyAt>=5600:now-preparedAt>=30000){recover(readyAt!=0);return;}
        }else if(!state.play||!engine.getPlayWhenReady()||
                engine.getPlaybackSuppressionReason()!=Player.PLAYBACK_SUPPRESSION_REASON_NONE||
                !(engine.isPlaying()||engine.getPlaybackState()==Player.STATE_BUFFERING)){
            pulse.reset();return;
        }else if(!dragging&&view.isShown()&&!outside){
            androidx.media3.exoplayer.DecoderCounters counters=engine.getVideoDecoderCounters();
            if(counters!=null)counters.ensureUpdated();
            int count=counters!=null?counters.renderedOutputBufferCount:-1;
            PlaybackPulse.Result status=pulse.sample("playing",position/1000d,count,now);
            if(status==PlaybackPulse.Result.MEDIA_STALL||status==PlaybackPulse.Result.PICTURE_STALL&&count>=0){
                AppLog.i("Playback",status==PlaybackPulse.Result.MEDIA_STALL?"播放进度停滞":"视频画面停滞");
                recover(status==PlaybackPulse.Result.PICTURE_STALL);return;
            }
        }else pulse.reset();
        // No timer while paused or ended. Once controls fade, sample only the
        // lightweight frame watchdog. User actions post an immediate UI update.
        view.postDelayed(tick,!frame?550:controls?400:1200);
    }
    private void displayTime(long position,long duration){
        if(displayedSecond==position/1000&&displayedDuration==duration)return;
        displayedSecond=position/1000;displayedDuration=duration;
        String text=format(position)+" / "+(duration>0?format(duration):"--:--");
        if(!text.contentEquals(clock.getText()))clock.setText(text);
    }
    private static String format(long ms){
        long sec=Math.max(0,ms/1000);
        return sec>=3600?String.format(Locale.ROOT,"%d:%02d:%02d",sec/3600,sec/60%60,sec%60)
                :String.format(Locale.ROOT,"%02d:%02d",sec/60,sec%60);
    }
    private void icons(){
        toggle.setImageResource(state.play?R.drawable.n_pause:R.drawable.n_play);
        toggle.setContentDescription(state.play?"暂停":"播放");
        sound.setImageResource(state.muted?R.drawable.n_mute:R.drawable.n_sound);
        sound.setContentDescription(state.muted?"开启声音":"静音");
        rate.setText(state.speed==1f?"倍速":label(state.speed));
    }
    private void show(boolean on){
        view.removeCallbacks(hide);
        if(released)return;
        int visibility=on?VISIBLE:GONE;
        panel.setVisibility(visibility);badge.setVisibility(visibility);reader.expand.setVisibility(visibility);
        refreshProgress();
        if(on&&engine.isPlaying()&&frame&&!dragging&&speeds==null&&choices==null)view.postDelayed(hide,2600);
    }
    private void toggle(){
        if(released||changing)return;
        if(state.play){pause();return;}
        if(engine.getPlaybackState()==Player.STATE_ENDED)engine.seekTo(0);
        state.play=true;engine.play();icons();show(true);
    }
    void pause(){
        if(released)return;
        autoPaused=false;state.play=false;engine.pause();icons();show(true);
    }
    private void mute(){
        if(released)return;
        state.muted=!state.muted;
        engine.setVolume(frame&&!state.muted?1f:0f);icons();show(true);
    }
    private void badge(){
        if(current==null)return;
        int pixels=actual>0?actual:current.pixels;
        String title="内置播放"+(pixels>0?" · "+pixels+"P":"")+(sources.size()>1?"  换源":"");
        if(!title.contentEquals(badge.getText()))badge.setText(title);
        badge.setContentDescription("视频源，"+current.label(actual)+(sources.size()>1?"，点按切换":""));
    }
    private void selectSource(){
        if(released||choices!=null||current==null)return;
        if(sources.size()<2){a.showToast("当前仅提供一个视频源");return;}
        view.removeCallbacks(hide);
        ActionPanel menu=new ActionPanel(a,"画质与播放源","切换后保留播放进度；滑动可查看更多线路");
        choices=menu.dialog;
        ArrayList<VideoSource> options=new ArrayList<>(sources);
        options.sort(Comparator.comparingInt((VideoSource s)->s.pixels==0?0:s.pixels).reversed().thenComparing(order));
        int last=-1;
        for(int i=0;i<options.size();i++){
            VideoSource s=options.get(i);
            if(s.pixels!=last){last=s.pixels;menu.heading(last>0?last+"P":"自动 / 未标注画质");}
            boolean selected=s.url.equals(current.url);
            menu.row(s.label(selected?actual:0),failed.contains(s.url)?"此前播放失败 · 可重试":selected?"当前播放":"线路 "+(i+1),0,selected,true,()->{
                if(!released&&current!=null)choose(s);
            });
        }
        choices.setOnDismissListener(d->{choices=null;show(true);});
        menu.cancel();menu.show();
        // A long rendition list must remain scrollable on small screens.
        int maxHeight=Math.max(dp(100),a.getResources().getDisplayMetrics().heightPixels-dp(220));
        menu.scroll.getLayoutParams().height=Math.min(maxHeight,dp(58)*options.size()+dp(32)*Math.min(options.size(),6));
        menu.scroll.requestLayout();
    }
    private void choose(VideoSource selected){
        if(current.url.equals(selected.url)&&!changing&&!failed.contains(selected.url))return;
        view.removeCallbacks(retry);view.removeCallbacks(tick);
        if(frame){
            previous=current;
            state.position=engine.getPlaybackState()==Player.STATE_ENDED?0:engine.getCurrentPosition();
        }
        failed.remove(selected.url);retriedStall=false;attempts=0;
        current=selected;state.preferred=selected.url;promoted=true;
        open();
    }
    private static String label(float speed){
        return (speed==(int)speed?Integer.toString((int)speed):Float.toString(speed))+"×";
    }
    private void selectSpeed(){
        if(released||speeds!=null)return;
        view.removeCallbacks(hide);
        float[] rates={.5f,.75f,1f,1.25f,1.5f,2f};
        ActionPanel menu=new ActionPanel(a,"播放速度","");
        speeds=menu.dialog;
        for(float speed:rates){
            menu.row(label(speed),"",0,state.speed==speed,true,()->{
                if(!released){state.speed=speed;engine.setPlaybackSpeed(speed);icons();}
            });
        }
        speeds.setOnDismissListener(d->{speeds=null;show(true);});
        menu.cancel();menu.show();
    }
    boolean fast(boolean on){
        if(released||on&&!engine.isPlaying())return false;
        if(fast!=on){fast=on;engine.setPlaybackSpeed(on?2f:state.speed);}
        return true;
    }
    void release(){
        if(released)return;
        released=true;
        view.removeCallbacks(hide);view.removeCallbacks(tick);view.removeCallbacks(retry);view.removeCallbacks(showSpinner);
        view.removeCallbacks(leaveScreen);view.removeCallbacks(openPending);
        view.setKeepScreenOn(false);
        if(speeds!=null)speeds.dismiss();
        if(choices!=null)choices.dismiss();
        if(frame&&!changing)state.position=engine.getPlaybackState()==Player.STATE_ENDED?0:engine.getCurrentPosition();
        engine.removeListener(this);
        engine.release();
    }
}
