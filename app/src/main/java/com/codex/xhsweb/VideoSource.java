package com.codex.xhsweb;

import java.util.Comparator;

/** A rendition offered by the current note. No URL rewriting or extra network probes. */
final class VideoSource {
    static final String[] SOURCES={"原文优先","笔记多档源优先","兼容优先（H.264）"};
    static final String[] QUALITIES={"自动","流畅 480P","高清 720P","超清 1080P","最高可用画质"};
    private static final int[] LIMITS={0,480,720,1080,Integer.MAX_VALUE};
    static int validSource(int index){return index>=0&&index<SOURCES.length?index:0;}
    static int validQuality(int index){return index>=0&&index<LIMITS.length?index:0;}
    static int target(int quality,int screen,boolean conserve){
        int requested=LIMITS[validQuality(quality)];
        if(requested>0)return requested;
        return conserve||screen<900?720:1080;
    }

    final String url,origin,codec;
    final int pixels,mark; // Short edge in pixels. Mark: 1 present, -1 absent, 0 unspecified.
    final boolean stream,adaptive;

    VideoSource(String url,String origin,String codec,int pixels,int mark,boolean stream){
        this.url=url;this.origin=origin;this.codec=codec;
        this.pixels=pixels>=100&&pixels<=8640?pixels:0;
        this.mark=mark==1||mark==-1?mark:0;
        this.stream=stream;
        int end=url.indexOf('?');
        String path=(end<0?url:url.substring(0,end)).toLowerCase(java.util.Locale.ROOT);
        adaptive=path.endsWith(".m3u8")||path.endsWith(".mpd");
    }
    boolean page(){return "page".equals(origin);}
    private boolean backup(){return "backup".equals(origin);}
    private int sourceRank(int preference){
        if(backup())return 5;
        if(preference==1&&stream)return 0;
        if(preference==2&&"h264".equals(codec))return 0;
        if(page())return 1;
        if("config".equals(origin))return 2;
        return stream?3:4;
    }
    private int codecRank(){
        switch(codec){
            case "h264":return 0;
            case "h265":return 1;
            case "av1":case "vp9":return 3;
            default:return 2;
        }
    }
    private int qualityRank(int target){
        if(target==Integer.MAX_VALUE)return adaptive?-9000:-pixels;
        if(pixels==0)return adaptive?0:10000;
        // Prefer a lower available tier to decoding more pixels than requested.
        return pixels<=target?target-pixels:2000+pixels-target;
    }
    static Comparator<VideoSource> order(int source,int quality,int target){
        // Preserve the site's selected stream in Auto. Explicit resolution wins
        // across sources. A known watermark is a last resort in the default mode.
        Comparator<VideoSource> preference=Comparator.comparingInt(s->s.sourceRank(source));
        Comparator<VideoSource> resolution=Comparator.comparingInt(s->s.qualityRank(target));
        Comparator<VideoSource> marked=Comparator.comparingInt(s->source==0&&s.mark==1?1:0);
        Comparator<VideoSource> primary=quality==0?marked.thenComparing(preference).thenComparing(resolution)
                :resolution.thenComparing(marked).thenComparing(preference);
        return primary.thenComparingInt(s->s.mark)
                .thenComparingInt(VideoSource::codecRank);
    }
    String label(int actual){
        String name=page()?"原文":"config".equals(origin)?"原文备选":backup()?"备用":"笔记";
        int resolution=actual>0?actual:pixels;
        String format="";
        switch(codec){
            case "h264":format="H.264";break;
            case "h265":format="H.265";break;
            case "av1":format="AV1";break;
            case "vp9":format="VP9";break;
        }
        return name+(resolution>0?" · "+resolution+"P":adaptive?" · 自适应":"")
                +(format.isEmpty()?"":" · "+format)+(mark==1?" · 带水印":"");
    }
}
