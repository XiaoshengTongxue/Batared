package com.codex.xhsweb;
import android.content.ContextWrapper;
import android.os.Handler;
import android.os.Looper;
import android.util.AtomicFile;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** Runs with app_process on a disposable Android emulator; synthetic accounts/data only. */
public final class MineCacheHarness {
    static MineCache m,cold;
    static File dir,file;
    static Handler ui;
    static final String A="slot1|accountA",B="slot2|accountB";
    static boolean diskHit, cross,deleted; static final Set<String> restored=new HashSet<>();
    static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
    static JSONArray rows;static JSONObject person;static List<JSONObject> cards;
    static void run(Runnable r){try{r.run();}catch(Throwable t){t.printStackTrace();System.exit(1);}}
    static void later(Runnable r){ui.postDelayed(()->run(r),160);}
    static ContextWrapper context(){return new ContextWrapper(null){public File getCacheDir(){return dir;}};}
    static void begin(){
      m=new MineCache(context());m.identify(A);long now=System.currentTimeMillis();
      check(!MineCache.valid(now,now+1,3000)&&!MineCache.valid(now,now-3000,3000)&&MineCache.valid(now,now-2999,3000),"TTL boundaries");
      try{
        person=new JSONObject().put("name","fixture").put("unknown","MUST_NOT_SAVE").put("avatar","https://example.org/a.png?session=secret");
        cards=new ArrayList<>();for(int i=0;i<55;i++)cards.add(new JSONObject().put("key","/explore/n"+i).put("title","card"+i).put("cover","https://example.org/image.jpg?token=secret").put("url","https://www.xiaohongshu.com/explore/n"+i+"?xsec_token=secret").put("unknown","MUST_NOT_SAVE"));
      }catch(Exception e){throw new RuntimeException(e);}
      m.save(A,"笔记",person,cards);m.save(A,"收藏",person,cards);m.save(A,"点赞",person,cards);m.save(A,"浏览记录",person,cards);m.save(A,"消息",person,cards);
      for(String section:new String[]{"笔记","收藏","点赞","浏览记录"}){
        boolean[] hit={false};m.fetch(A,section,e->{hit[0]=true;check(e.cards.length()==36,"bounded");});
        check(hit[0],"warm tab "+section);
      }
      m.fetch(A,"消息",e->{throw new AssertionError("stored inbox");});m.fetch(B,"笔记",e->{throw new AssertionError("wrong owner");});
      for(int type=0;type<3;type++){
        List<JSONObject> mode=new ArrayList<>();
        try{mode.add(new JSONObject(cards.get(type).toString()).put("title","mode "+type).put("video",type==2));}
        catch(Exception e){throw new RuntimeException(e);}
        m.save(A,MineCache.home(type),new JSONObject(),mode);
      }
      exerciseThumbs();
      waitForFile(0);
    }
    static void exerciseThumbs(){
      StartThumbs t=new StartThumbs(context());String k=MineCache.hash("https://example.org/cover?q=private");
      android.graphics.Bitmap bm=android.graphics.Bitmap.createBitmap(700,510,android.graphics.Bitmap.Config.ARGB_8888); bm.eraseColor(0xff197c7f);
      int lease=StartThumbs.revision();t.write(A,k,lease,bm);byte[] jpg=t.read(A,k,lease);check(jpg!=null,"JPEG saved");
      android.graphics.Bitmap b=android.graphics.BitmapFactory.decodeByteArray(jpg,0,jpg.length);check(b.getWidth()<=384&&jpg.length<=180*1024,"bounded still");
      check(t.read(B,k,lease)==null&&t.file(A,"not-a-key")==null,"no cross-account thumbnail");t.clear();
      t.write(A,k,lease,bm);check(t.read(A,k,StartThumbs.revision())==null,"late encoder cannot repopulate after clear");bm.recycle();b.recycle();
    }
    static void waitForFile(int tries){
      if(!file.isFile()||!new File(dir,"feed-preview-v297-2.json").isFile()){check(tries<50,"disk timeout");later(()->waitForFile(tries+1));return;}
      try{
        String payload=new String(new AtomicFile(file).readFully(),StandardCharsets.UTF_8);
        check(!payload.contains("MUST_NOT_SAVE")&&!payload.contains("secret")&&!payload.contains("xsec_token"),"redaction");
        JSONObject j=new JSONObject(payload);
        check(j.getJSONArray("rows").length()==36&&j.getString("owner").equals(A),"disk payload");
      }catch(Exception e){throw new RuntimeException(e);}
      for(int type=0;type<3;type++)try{
        JSONObject j=new JSONObject(new String(new AtomicFile(new File(dir,"feed-preview-v297-"+type+".json")).readFully(),StandardCharsets.UTF_8));
        JSONObject first=j.getJSONArray("rows").getJSONObject(0);
        check(first.getString("title").equals("mode "+type)&&first.getBoolean("video")==(type==2),"correct mode");
        check(!first.has("id")&&!first.getString("cover").contains("?")&&first.getString("coverThumb").equals(MineCache.hash("https://example.org/image.jpg?token=secret")),"offline thumb token-free key");
      }catch(Exception e){throw new RuntimeException(e);}
      m.close();cold=new MineCache(context());cold.fetch(A,"笔记",e->{throw new AssertionError("unverified identity");});
      cold.identify(A);
      cold.fetch(A,"收藏",e->{throw new AssertionError("persisted saved/favorites");});
      cold.fetch(A,"笔记",e->{diskHit=true;check(e.cards.length()==36,"cold restore");});
      for(int type=0;type<3;type++){final int x=type;cold.fetch(A,MineCache.home(type),e->{
         check(e.cards.optJSONObject(0).optString("title").equals("mode "+x),"mode isolated on cold fetch");restored.add(""+x);});}
      // Typical onCreate/onResume pair while the first read is in flight.
      cold.fetch(A,MineCache.home(0),e->restored.add("duplicate"));
      waitForHit(0);
    }
    static void exerciseNext(){
       try{
          List<JSONObject> old=new ArrayList<>();JSONArray next=new JSONArray();
          for(int i=0;i<8;i++){
              JSONObject card=new JSONObject().put("key","/explore/next"+i).put("cover","https://example.org/cover"+i+".jpg?q=private").put("title","B"+i);
              next.put(card);
          }
          cold.stage(MineCache.home(0),"filter-A",Arrays.asList("/explore/n0"),next);
          cold.peekNext(MineCache.home(0),"filter-B",entry->{check(entry==null,"changed keywords/ads signature cannot consume");});
          cold.takeNext(MineCache.home(1),"filter-A",Collections.emptySet(),entry->{check(entry==null,"wrong feed type");});
          cold.takeNext(MineCache.home(0),"filter-A",new HashSet<>(Arrays.asList("/explore/next0","/explore/next1")),entry->{
             check(entry!=null&&entry.cards.length()==6&&entry.cards.optJSONObject(0).optString("title").equals("B2")&&entry.past.contains("/explore/n0"),"ordering and duplicate exclusion");
             File nextFile=new File(dir,"feed-next-v298-0.json");check(!nextFile.exists(),"consumed exactly once");
             try{
                String json=new String(new AtomicFile(new File(dir,"feed-preview-v297-0.json")).readFully(),StandardCharsets.UTF_8);
                check(json.contains("B2")&&!json.contains("B0")&&!json.contains("private")&&new JSONObject(json).optBoolean("promoted"),"atomically promoted redacted feed");
             }catch(Exception e){throw new RuntimeException(e);}
             cold.takeNext(MineCache.home(0),"filter-A",Collections.emptySet(),second->{
                check(second==null,"second consume empty");
                // stage in the outgoing process, force cold owner verified; no duplicate
                // known rows can satisfy a batch after the app restarts.
                cold.stage(MineCache.home(2),"filter-C",Collections.emptySet(),next);
                cold.close();cold=new MineCache(context());cold.identify(A);
                cold.takeNext(MineCache.home(2),"filter-C",Collections.emptySet(),reopened->{
                    check(reopened!=null&&reopened.cards.length()==8,"pending feed survives process recreation");
                    ArrayList<JSONObject> discover=new ArrayList<>();discover.add(next.optJSONObject(0));
                    cold.save(A,MineCache.discover("推荐"),new JSONObject(),discover);
                    cold.save(A,MineCache.discover("旅行"),new JSONObject(),Arrays.asList(next.optJSONObject(1)));
                    cold.fetch(A,MineCache.discover("推荐"),e->check("B0".equals(e.cards.optJSONObject(0).optString("title")),"discover category scoped"));
                    cold.fetch(A,MineCache.discover("旅行"),e->check("B1".equals(e.cards.optJSONObject(0).optString("title")),"discover second category scoped"));
                    finishScoping();
                });
             });
          });
       }catch(Exception e){throw new RuntimeException(e);}
    }
    static void waitForHit(int tries){
      if(!diskHit||restored.size()!=4){check(tries<50,"asynchronous read timeout");later(()->waitForHit(tries+1));return;}
      exerciseNext();
    }
    static void finishScoping(){
      cold.identify(B);cold.fetch(A,"笔记",e->cross=true);cold.fetch(B,"笔记",e->cross=true);
      later(()->{check(!cross&&!file.exists()&&!new File(dir,"feed-preview-v297-0.json").exists()&&!new File(dir,"feed-preview-v297-2.json").exists(),"switch purge");cold.save(B,"笔记",person,cards);cold.clear();
        later(()->{check(cold.owner().isEmpty()&&!file.exists(),"logout after queued write");
           cold.fetch(B,"笔记",e->{throw new AssertionError("post logout");});cold.close();
           System.out.println("PASS 298 next-feed staging: scope/filter rejection, deduplicated order, atomic promotion, consume once, restart survival, discover isolation; startup previews: three feed modes, asynchronous double-read across lifecycle, signed URL stripped + exact JPEG key, offline JPEG dimensions/size, owner mismatch, stale encoder blocked,  4 warm sections, cold restore after confirmed identity, 36-row bounds, TTL, no private query/unknown fields, no stored inbox or private tabs, switch/logout with queued IO");System.exit(0);});
      });
    }
    public static void main(String[] args){Looper.prepareMainLooper();ui=new Handler(Looper.getMainLooper());dir=new File(args[0]);dir.mkdirs();file=new File(dir,"profile-preview-v279.json");
      ui.post(()->run(MineCacheHarness::begin));Looper.loop();}
}