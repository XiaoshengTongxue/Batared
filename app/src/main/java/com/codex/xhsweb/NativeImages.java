package com.codex.xhsweb;

import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.util.LruCache;
import android.widget.ImageView;
import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.*;
import java.util.regex.Pattern;

/** Decodes off the UI thread. A recycled holder can never receive its previous image. */
final class NativeImages {
    private static final String HOSTS=Armor.recover("eSoF97W5ejcUrQHBvK2SXX3lGyEDZkvj1397tNvwmtlGvRNq/2GdZhTCF/5gML4Z8WN+AJt0WfxatXUnkZIoG92AV6Og8Svb+/UKs4HMtUkKEsj8E7jZwUQ9KX435OQ=",71);
    private static final Pattern MEDIA_HOSTS=Pattern.compile(HOSTS);
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService workers=Executors.newFixedThreadPool(4,r->new Thread(()->{
        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);r.run();
    },"Batared-image"));
    // Only the main thread mutates jobs, bindings and the cache. A worker only
    // needs immutable decode parameters and a cancellation flag.
    private final Map<String,Job> jobs=new HashMap<>();
    private static final class Job {
        final String key,url;
        final int width;
        final boolean animate;
        final Resources resources;
        final WeakHashMap<ImageView,Binding> views=new WeakHashMap<>();
        volatile boolean cancelled;
        boolean cacheable=true;
        Job(String key,String url,int width,boolean animate,Resources resources){
            this.key=key;this.url=url;this.width=width;this.animate=animate;this.resources=resources;
        }
    }
    private static final class Binding {
        final String key;
        final boolean fade;
        final Runnable onReady;
        Binding(String key,boolean fade,Runnable onReady){
            this.key=key;this.fade=fade;this.onReady=onReady;
        }
    }
    private final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>((int)Math.min(48*1024*1024,Runtime.getRuntime().maxMemory()/6)){
        @Override protected int sizeOf(String s,Bitmap b){return b.getAllocationByteCount();}
    };
    private volatile boolean closed;
    static String media(String url){
        if(url==null||url.length()>8192||url.indexOf('\\')>=0)return "";
        if(url.startsWith("//"))url="https:"+url;
        if(url.startsWith("http://"))url="https://"+url.substring(7);
        Uri u=Uri.parse(url);String h=u.getEncodedAuthority();
        if(!"https".equals(u.getScheme())||h==null||!MEDIA_HOSTS.matcher(h).matches())return "";
        return url;
    }
    void load(ImageView target,String raw,int width,boolean animate){load(target,raw,width,animate,true,null);}
    void load(ImageView target,String raw,int width,boolean animate,boolean fade,Runnable onReady){
        load(target,raw,width,animate,fade,onReady,false);
    }
    // For same-author updates only. Recycled rows must clear() when the author
    // changes, or call load(view,url,100,false,false,null) to reset automatically.
    void loadCover(ImageView target,String url,int width,boolean same){
        load(target,url,width,false,!same,null,same);
    }
    void loadAvatar(ImageView target,String url){
        load(target,url,100,false,false,null,true);
    }
    private void load(ImageView target,String raw,int width,boolean animate,boolean fade,Runnable onReady,boolean keep){
        if(closed)return;
        String url=media(raw);
        if(url.isEmpty()){if(!keep)clear(target);return;}
        String key=width+":"+animate+url;
        Object previous=target.getTag();
        if(key.equals(previous)&&target.getDrawable()!=null){
            if(!fade){target.animate().cancel();target.setAlpha(1f);}
            if(onReady!=null)onReady.run();
            return;
        }
        Job job=jobs.get(key);
        if(job==null||!(previous instanceof Binding)||!key.equals(((Binding)previous).key)){
            detach(target,keep);
        }
        Bitmap hit=cache.get(key);
        if(hit!=null){
            target.setTag(key);target.setImageBitmap(hit);
            if(onReady!=null)onReady.run();
            return;
        }
        Binding binding=new Binding(key,fade,onReady);
        target.setTag(binding);
        if(job!=null){
            job.views.put(target,binding);
            return;
        }
        Job created=new Job(key,url,width,animate,target.getResources());
        jobs.put(key,created);
        created.views.put(target,binding);
        workers.execute(()->fetch(created,null));
    }
    private byte[] download(Job job) throws IOException{
        HttpURLConnection conn=(HttpURLConnection)new URL(job.url).openConnection();
        try{
            conn.setConnectTimeout(7000);conn.setReadTimeout(10000);conn.setInstanceFollowRedirects(false);
            conn.setRequestProperty("Referer",OfficialSource.ORIGIN+"/");conn.setRequestProperty("User-Agent",MainActivity.AGENT);
            int limit=job.animate?24000000:6000000;
            if(conn.getResponseCode()!=200||conn.getContentLengthLong()>limit)return null;
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            try(InputStream stream=conn.getInputStream()){
                byte[] buf=new byte[16384];int n;
                while((n=stream.read(buf))!=-1){
                    if(closed||job.cancelled||out.size()+n>limit)return null;
                    out.write(buf,0,n);
                }
            }
            return out.toByteArray();
        }finally{conn.disconnect();}
    }
    private void fetch(Job job,byte[] existing){
        if(closed||job.cancelled)return;
        try{
            byte[] bytes=existing==null?download(job):existing;
            if(closed||job.cancelled)return;
            Drawable decoded=bytes==null?null:decode(job.resources,bytes,job.width,job.animate);
            byte[] extra=decoded!=null&&!(decoded instanceof BitmapDrawable)?bytes:null;
            if(!closed&&!job.cancelled)main.post(()->finish(job,decoded,extra));
        }catch(Exception ignored){
            if(!closed&&!job.cancelled)main.post(()->finish(job,null,null));
        }
    }
    private void finish(Job job,Drawable decoded,byte[] extra){
        if(closed||jobs.get(job.key)!=job)return;
        // Animated drawables have mutable playback state and a single callback.
        // Reuse their downloaded bytes, but decode an independent instance per view.
        if(extra!=null){
            Iterator<ImageView> waiting=job.views.keySet().iterator();
            if(!waiting.hasNext()){jobs.remove(job.key);return;}
            ImageView target=waiting.next();
            Binding binding=job.views.get(target);
            waiting.remove();
            if(waiting.hasNext())workers.execute(()->fetch(job,extra));
            else jobs.remove(job.key);
            show(target,binding,decoded);
            return;
        }
        jobs.remove(job.key);
        if(job.cacheable&&decoded instanceof BitmapDrawable)cache.put(job.key,((BitmapDrawable)decoded).getBitmap());
        for(Map.Entry<ImageView,Binding> entry:job.views.entrySet()){
            show(entry.getKey(),entry.getValue(),decoded);
        }
    }
    private void show(ImageView target,Binding binding,Drawable decoded){
        if(closed||target==null||target.getTag()!=binding)return;
        if(decoded==null){target.setTag(null);return;}
        target.setTag(binding.key);
        if(decoded instanceof BitmapDrawable)target.setImageBitmap(((BitmapDrawable)decoded).getBitmap());
        else target.setImageDrawable(decoded);
        if(decoded instanceof Animatable)((Animatable)decoded).start();
        if(binding.fade){target.setAlpha(.4f);target.animate().alpha(1f).setDuration(155).start();}
        else{target.animate().cancel();target.setAlpha(1f);}
        if(binding.onReady!=null)binding.onReady.run();
    }
    private Drawable decode(Resources resources,byte[] bytes,int width,boolean animate) throws IOException{
        if(Build.VERSION.SDK_INT>=28){
            ImageDecoder.Source src=ImageDecoder.createSource(ByteBuffer.wrap(bytes));
            ImageDecoder.OnHeaderDecodedListener size=(d,info,s)->{
                // 3.0.41：悬浮毛玻璃底栏需要把页面用软件画布重绘后做高斯模糊，
                // 软件画布无法绘制 HARDWARE bitmap，这里统一分配软件位图。
                d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                int w=info.getSize().getWidth(),h=info.getSize().getHeight();
                float scale=Math.min(1f,Math.min((float)width/w,(float)(animate?3600:width*2)/h));
                d.setTargetSize(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)));
            };
            if(animate)return ImageDecoder.decodeDrawable(src,size);
            return new BitmapDrawable(resources,ImageDecoder.decodeBitmap(src,size));
        }
        if(animate&&bytes.length>4&&bytes[0]=='G'&&bytes[1]=='I'&&bytes[2]=='F'){
            Movie movie=Movie.decodeByteArray(bytes,0,bytes.length);
            if(movie!=null)return new Gif(movie);
        }
        BitmapFactory.Options op=new BitmapFactory.Options();op.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(bytes,0,bytes.length,op);op.inJustDecodeBounds=false;op.inSampleSize=1;
        int maxHeight=animate?3600:width*2;
        while(op.outWidth/op.inSampleSize>width*1.6||op.outHeight/op.inSampleSize>maxHeight)op.inSampleSize*=2;
        Bitmap b=BitmapFactory.decodeByteArray(bytes,0,bytes.length,op);
        return b==null?null:new BitmapDrawable(resources,b);
    }
    private static final class Gif extends Drawable implements Animatable{
        final Movie movie; boolean playing;
        Gif(Movie m){movie=m;}
        @Override public void draw(Canvas canvas){
            if(playing)movie.setTime((int)(SystemClock.uptimeMillis()%Math.max(1,movie.duration())));
            canvas.save();canvas.translate(getBounds().left,getBounds().top);canvas.scale((float)getBounds().width()/movie.width(),(float)getBounds().height()/movie.height());movie.draw(canvas,0,0);canvas.restore();
            if(playing)scheduleSelf(this::invalidateSelf,SystemClock.uptimeMillis()+33);
        }
        @Override public int getIntrinsicHeight(){return movie.height();}
        @Override public int getIntrinsicWidth(){return movie.width();}
        @Override public void start(){playing=true;invalidateSelf();}
        @Override public void stop(){playing=false;}
        @Override public boolean isRunning(){return playing;}
        @Override public void setAlpha(int a){}
        @Override public void setColorFilter(ColorFilter f){}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    void clear(ImageView v){detach(v,false);}
    private void detach(ImageView v,boolean keep){
        Object token=v.getTag();
        if(token instanceof Binding){
            Job job=jobs.get(((Binding)token).key);
            if(job!=null&&job.views.remove(v)!=null&&job.views.isEmpty()){
                job.cancelled=true;
                jobs.remove(job.key);
            }
        }
        if(v.getDrawable() instanceof Animatable)((Animatable)v.getDrawable()).stop();
        v.animate().cancel();v.setAlpha(1f);v.setTag(null);
        if(!keep)v.setImageDrawable(null);
    }
    void evictCache(){
        // Visible images stay intact. Older requests may finish displaying but
        // must not repopulate the cache after a user-initiated eviction.
        for(Job job:jobs.values())job.cacheable=false;
        cache.evictAll();
    }
    void release(){
        closed=true;
        for(Job job:jobs.values())job.cancelled=true;
        jobs.clear();workers.shutdownNow();main.removeCallbacksAndMessages(null);cache.evictAll();
    }
}

