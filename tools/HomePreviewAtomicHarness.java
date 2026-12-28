package com.codex.xhsweb;

import android.content.ContextWrapper;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;
import org.json.*;

/** Android app_process fixture. Uses actual release cache APIs and synthetic JPEGs, not real account data. */
public final class HomePreviewAtomicHarness {
    static final String A="synthetic-slot|actor-A|fingerprint-A",B="synthetic-slot|actor-B|fingerprint-B";
    static final String SECTION=MineCache.home(0),FILTER="type0:fixture";
    static File root,current,next;
    static MineCache cache,cold,wrong;
    static StartThumbs thumbs;
    static JSONArray batch;
    static Handler ui;
    static int passed;
    static int initialHits,coldHits,wrongHits,expiredHits;
    interface Step {void go() throws Exception;}
    static void run(Step s){try{s.go();}catch(Throwable t){t.printStackTrace();System.exit(1);}}
    static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);passed++;}
    static ContextWrapper context(){return new ContextWrapper(null){@Override public File getCacheDir(){return root;}};}
    static JSONObject row(String id)throws JSONException{return new JSONObject().put("key","/explore/"+id).put("title","synthetic-"+id)
            .put("cover","https://example.invalid/"+id+".jpg?token=PRIVATE_TEST_TOKEN").put("ratio",.8)
            .put("unknown","PRIVATE_TEST_FIELD");}
    static String thumb(JSONObject row){return MineCache.hash(row.optString("cover"));}
    static Bitmap image(int n){
        Bitmap b=Bitmap.createBitmap(91,127,Bitmap.Config.ARGB_8888);
        b.eraseColor(Color.rgb(37+n*19,91+n*13,167-n*11));return b;
    }
    static void writeFile(File f,byte[] b)throws IOException{
        if(f.getParentFile()!=null)f.getParentFile().mkdirs();
        try(FileOutputStream s=new FileOutputStream(f)){s.write(b);}
    }
    static byte[] readFile(File f)throws IOException{
        try(FileInputStream s=new FileInputStream(f);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=s.read(b))!=-1)out.write(b,0,n);return out.toByteArray();}
    }
    static JSONObject manifest(File f)throws Exception{return new JSONObject(new String(readFile(f),StandardCharsets.UTF_8));}
    static void seedThumb(JSONObject row,int i){
        Bitmap b=image(i);try{check(thumbs.write(A,thumb(row),StartThumbs.revision(),b),"synthetic JPEG write "+i);}finally{b.recycle();}
    }
    static JSONObject diskRow(JSONObject r)throws JSONException{return new JSONObject().put("key",r.optString("key"))
            .put("title",r.optString("title")).put("cover",r.optString("cover").split("\\?")[0]).put("coverThumb",thumb(r)).put("ratio",.8);}
    static void legacyJpeg(JSONObject r,int i)throws Exception{
        File dir=new File(root,"startup-thumbs-v297");
        File f=new File(dir,MineCache.hash(A+"|"+thumb(r))+".jpg");dir.mkdirs();
        Bitmap b=image(i);try(FileOutputStream s=new FileOutputStream(f)){check(b.compress(Bitmap.CompressFormat.JPEG,74,s),"legacy JPEG write");}finally{b.recycle();}
    }
    static void begin()throws Exception{
        root.mkdirs();current=new File(root,"feed-preview-v297-0.json");next=new File(root,"feed-next-v298-0.json");
        JSONObject old=row("legacy-visible"),privateRow=row("private-legacy");
        legacyJpeg(old,0);legacyJpeg(privateRow,7);
        JSONObject oldData=new JSONObject().put("owner",A).put("at",System.currentTimeMillis())
                .put("filter",FILTER).put("rows",new JSONArray().put(diskRow(old))).put("person",new JSONObject());
        JSONObject privateData=new JSONObject().put("owner",A).put("at",System.currentTimeMillis())
                .put("rows",new JSONArray().put(diskRow(privateRow)));
        writeFile(current,oldData.toString().getBytes(StandardCharsets.UTF_8));
        writeFile(new File(root,"profile-preview-v279.json"),privateData.toString().getBytes(StandardCharsets.UTF_8));
        writeFile(new File(root,"discover-preview-v298-1234567890abcdef1234.json"),privateData.toString().getBytes(StandardCharsets.UTF_8));
        thumbs=new StartThumbs(context());cache=new MineCache(context());cache.identify(A);
        cache.fetch(A,SECTION,e->run(()->{initialHits++;check(e.cards.length()==1,"old fully painted manifest survives migration");}));
        // IO FIFO callback barrier, no arbitrary sleeps to decide whether a hit occurred.
        cache.peekNext(SECTION,FILTER,e->run(()->{
            check(e==null&&initialHits==1,"verified cold migration only");
            check(thumbs.verified(A,thumb(old),StartThumbs.revision()),"home cover migrated");
            check(!thumbs.file(A,thumb(privateRow)).exists(),"private legacy thumbnail not carried forward");
            check(!new File(root,"profile-preview-v279.json").exists(),"old private profile metadata erased");
            check(!new File(root,"discover-preview-v298-1234567890abcdef1234.json").exists(),"old discovery metadata erased");
            check(!thumbs.file(B,thumb(old)).exists(),"scope-separated filenames");
            batch=new JSONArray();for(int i=0;i<MineCache.MIN_NEXT;i++){JSONObject r=row("new"+i);batch.put(r);if(i<MineCache.MIN_NEXT-1)seedThumb(r,i+1);}
            cache.stage(SECTION,FILTER,Collections.singleton("/explore/legacy-visible"),batch,ok->run(()->{
                check(!ok&&!next.exists(),"missing cover cannot publish metadata-only batch");
                check(manifest(current).getJSONArray("rows").getJSONObject(0).getString("key").equals("/explore/legacy-visible"),"missing staged image leaves visible manifest untouched");
                seedThumb(batch.getJSONObject(batch.length()-1),batch.length());
                stageGood();
            }));
        }));
    }
    static void stageGood(){
        cache.stage(SECTION,FILTER,Collections.singleton("/explore/legacy-visible"),batch,ok->run(()->{
            check(ok&&next.exists(),"all real covers publish ready marker");
            JSONObject staged=manifest(next);
            check(staged.getJSONArray("rows").length()==batch.length(),"complete stage count");
            check(!staged.toString().contains("PRIVATE_TEST_TOKEN")&&!staged.toString().contains("PRIVATE_TEST_FIELD"),"disk token and unknown fields stripped");
            cache.takeNext(SECTION,"wrong-filter",Collections.emptySet(),e->run(()->{
                check(e==null&&next.exists(),"filter mismatch not consumed");
                cache.takeNext(SECTION,FILTER,Collections.singleton(batch.getJSONObject(0).getString("key")),none->run(()->{
                    check(none==null&&next.exists(),"too few unseen rows not consumed");corruptOne();
                }));
            }));
        }));
    }
    static void corruptOne()throws Exception{
        JSONObject bad=batch.getJSONObject(1);
        writeFile(thumbs.file(A,thumb(bad)),new byte[]{1,2,3,4,5,6});
        check(!thumbs.verified(A,thumb(bad),StartThumbs.revision()),"broken JPEG rejected by real decoder");
        cache.takeNext(SECTION,FILTER,Collections.emptySet(),e->run(()->{
            check(e==null&&next.exists(),"missing/corrupt photo between stage and consume not promoted");
            check(manifest(current).getJSONArray("rows").getJSONObject(0).getString("key").equals("/explore/legacy-visible"),"old visible rows retained");
            seedThumb(bad,2);take();
        }));
    }
    static void take(){
        cache.takeNext(SECTION,FILTER,Collections.emptySet(),e->run(()->{
            check(e!=null&&e.cards.length()==batch.length()&&!next.exists(),"atomic consume valid ready batch");
            check(manifest(current).getBoolean("promoted"),"visible manifest marks exact promotion");
            for(int i=0;i<e.cards.length();i++){
                JSONObject expected=batch.getJSONObject(i),persist=manifest(current).getJSONArray("rows").getJSONObject(i);
                check(persist.getString("key").equals(expected.getString("key")),"visible ID/order retained");
                byte[] bytes=thumbs.read(A,persist.getString("coverThumb"),StartThumbs.revision());
                Bitmap b=BitmapFactory.decodeByteArray(bytes,0,bytes.length);
                check(b!=null&&b.getWidth()>0&&b.getHeight()>0,"visible row has real decoded cover");
                int pixel=b.getPixel(b.getWidth()/2,b.getHeight()/2);b.recycle();
                Bitmap original=image(i+1);int want=original.getPixel(0,0);original.recycle();
                check(Math.abs(Color.red(pixel)-Color.red(want))<=8&&Math.abs(Color.green(pixel)-Color.green(want))<=8&&Math.abs(Color.blue(pixel)-Color.blue(want))<=8,"decoded cached cover is correct original synthetic color");
            }
            cache.close();cold=new MineCache(context());cold.identify(A);
            cold.fetch(A,SECTION,entry->run(()->{
                coldHits++;check(entry.promoted&&entry.cards.length()==batch.length(),"cold read restores last promoted batch");
                check(thumbs.verifiedBatch(A,entry.cards,StartThumbs.revision()),"actual cold covers all verified");
            }));
            cold.peekNext(SECTION,FILTER,none->run(()->{
                check(none==null&&coldHits==1,"cold restart cannot consume same next twice");
                wrong=new MineCache(context());wrong.identify(B);wrong.fetch(B,SECTION,entry->wrongHits++);
                wrong.peekNext(SECTION,FILTER,miss->run(()->{
                    check(miss==null&&wrongHits==0,"wrong account cannot read old manifest");
                    wrong.close();expire();
                }));
            }));
        }));
    }
    static void expire()throws Exception{
        JSONObject expired=manifest(current).put("at",System.currentTimeMillis()-25*3600000L);
        writeFile(current,expired.toString().getBytes(StandardCharsets.UTF_8));
        cold.fetch(A,SECTION,e->expiredHits++);
        cold.peekNext(SECTION,FILTER,none->run(()->{
            check(none==null&&expiredHits==0,"past TTL manifest ignored");
            int lease=StartThumbs.revision();thumbs.clear();
            Bitmap b=image(0);try{check(!thumbs.write(A,thumb(batch.getJSONObject(0)),lease,b),"late old encoder rejected");}
            finally{b.recycle();}
            cold.clear();cold.close();
            System.out.println("PASS "+passed+" actual Android cache API assertions: migration, privacy, JPEG verification, atomic promotion, corruption, filter/seen identity, cold repeat, scope and TTL.");
            System.exit(0);
        }));
    }
    public static void main(String[] args){
        Looper.prepareMainLooper();ui=new Handler(Looper.getMainLooper());root=new File(args[0]);
        ui.postDelayed(()->{throw new AssertionError("asynchronous fixture timed out");},30000);
        ui.post(()->run(HomePreviewAtomicHarness::begin));Looper.loop();
    }
}