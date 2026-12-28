package com.codex.xhsweb;

import android.content.Context;
import android.net.Uri;
import android.os.*;
import android.util.AtomicFile;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** 301: account-scoped cover identity and narrow migration cleanup. No note-list storage or cache API. */
final class MineCache {
    static final String POSTED="笔记";
    static final int MAX_BATCH=12, MIN_NEXT=4;
    private static final long HOUR=3600000L;
    private static final ExecutorService IO=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Batared-legacy-preview-cleanup");t.setDaemon(true);return t;});
    private final File cacheDir;
    private final StartThumbs thumbs;
    private String owner="";
    private static void purgePrivatePreviews(File dir){
        new AtomicFile(new File(dir,"profile-preview-v279.json")).delete();
        File[] files=dir.listFiles();if(files!=null)for(File f:files)if(f.isFile()&&f.getName().startsWith("discover-preview-v298-"))f.delete();
    }
    private static void purgeFeedManifests(File dir){
        for(int i=0;i<3;i++){new AtomicFile(new File(dir,"feed-tail-v300-"+i+".json")).delete();new AtomicFile(new File(dir,"feed-preview-v297-"+i+".json")).delete();new AtomicFile(new File(dir,"feed-next-v298-"+i+".json")).delete();}
    }
    static void purge(Context context){File dir=context.getCacheDir();IO.execute(()->{purgePrivatePreviews(dir);purgeFeedManifests(dir);});}
    MineCache(Context c){cacheDir=c.getCacheDir();thumbs=new StartThumbs(c);
        IO.execute(()->{purgePrivatePreviews(cacheDir);purgeFeedManifests(cacheDir);thumbs.migrateLegacy();});
    }
    static boolean valid(long now,long saved,long ttl){return saved>0&&now>=saved&&now-saved<ttl;}
    void clear(){owner="";IO.execute(()->{purgePrivatePreviews(cacheDir);purgeFeedManifests(cacheDir);});}
    void close(){}
    String owner(){return owner;}
    void identify(String scope){if(scope.isEmpty()||scope.equals(owner))return;if(!owner.isEmpty())clear();owner=scope;}
    static String hash(String text){
        try{byte[] bytes=java.security.MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder b=new StringBuilder(64);for(byte x:bytes)b.append(Character.forDigit((x>>4)&15,16)).append(Character.forDigit(x&15,16));return b.toString();
        }catch(java.security.NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
    }
    static boolean validKey(String key){return key.matches("/(?:explore|discovery/item|red_video)/[A-Za-z0-9_-]{1,120}");}
}
