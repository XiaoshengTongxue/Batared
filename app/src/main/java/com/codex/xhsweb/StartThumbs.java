package com.codex.xhsweb;
import android.content.Context;
import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Migration cleanup only; 295 ordinary NativeImages handles current images. */
final class StartThumbs {
    private static final ExecutorService CLEAN=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Batared-old-home-thumbs-cleanup");t.setDaemon(true);return t;});
    final File dir,legacy;
    StartThumbs(Context c){File root=c.getCacheDir();dir=new File(root,"startup-home-thumbs-v299");legacy=new File(root,"startup-thumbs-v297");}
    private static void removeContents(File folder){if(!folder.isDirectory())return;File[] files=folder.listFiles();if(files!=null)for(File f:files)if(f.isFile())f.delete();}
    void migrateLegacy(){removeContents(dir);removeContents(legacy);}
    void clear(){CLEAN.execute(this::migrateLegacy);}
}
