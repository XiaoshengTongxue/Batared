package com.codex.xhsweb;

import java.util.Arrays;

public final class VideoSourceTest {
    private static VideoSource pick(int source,int quality,VideoSource... rows){
        Arrays.sort(rows,VideoSource.order(source,quality,VideoSource.target(quality,1080,false)));
        return rows[0];
    }
    private static void check(boolean yes,String message){
        if(!yes)throw new AssertionError(message);
    }
    public static void main(String[] args){
        VideoSource web=new VideoSource("actual.mp4","page","h265",720,0,false);
        VideoSource unknown=new VideoSource("page.mp4","page","",0,0,false);
        VideoSource low=new VideoSource("low.mp4","stream","h264",480,0,true);
        VideoSource hd=new VideoSource("middle.mp4","stream","h264",720,0,true);
        VideoSource high=new VideoSource("high.mp4","stream","h265",1080,-1,true);
        VideoSource uhd=new VideoSource("large.mp4","stream","av1",2160,0,true);
        VideoSource marked=new VideoSource("marked.mp4","page","h264",1080,1,false);
        VideoSource adaptive=new VideoSource("page.m3u8?sig=abc","page","",0,0,false);
        check(pick(0,0,hd,web,high)==web,"original preferred, no codec assumption");
        check(pick(0,0,marked,high)==high,"known watermark last");
        check(pick(0,3,marked,high)==high,"avoid known watermark at the same quality");
        check(pick(0,0,unknown,high)==unknown,"unknown page resolution");
        check(pick(1,0,web,low,uhd,high)==high,"structured variants and automatic cap");
        check(pick(2,0,web,high,hd)==hd,"compatibility");
        check(pick(0,1,web,hd,low)==low,"480p");
        check(pick(0,2,low,web,hd)==web,"page wins same resolution");
        check(pick(0,2,unknown,high,hd)==hd,"720p");
        check(pick(0,3,web,low,high)==high,"1080p");
        check(pick(0,4,web,high,uhd)==uhd,"highest");
        check(pick(0,2,high,low)==low,"prefer lower when absent");
        check(pick(0,1,uhd,high)==high,"only higher available");
        check(pick(0,1,adaptive,high)==adaptive,"adaptive with query");
        check(VideoSource.target(0,1440,true)==720&&VideoSource.target(0,720,false)==720,
                "power saver and small screens");
        check(VideoSource.validSource(42)==0&&VideoSource.validQuality(-1)==0,"invalid preferences");
        System.out.println("OK source, quality, adaptive, fallback and power-saver selection");
    }
}
