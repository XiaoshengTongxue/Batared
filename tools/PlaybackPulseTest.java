package com.codex.xhsweb;
public final class PlaybackPulseTest {
  static void eq(PlaybackPulse.Result a,PlaybackPulse.Result b){if(a!=b)throw new AssertionError(a+" expected "+b);}
  public static void main(String[] args){
    PlaybackPulse p=new PlaybackPulse();
    for(int t=0;t<=9000;t+=1000)eq(p.sample("playing",t/1000.0,t/10,t),PlaybackPulse.Result.QUIET);
    eq(p.sample("paused",9,900,20000),PlaybackPulse.Result.QUIET);
    eq(p.sample("seeking",16,920,30000),PlaybackPulse.Result.QUIET);
    eq(p.sample("ended",16,920,40000),PlaybackPulse.Result.QUIET);
    p.reset();
    for(int t=0;t<6000;t+=1000)eq(p.sample("playing",t/1000.0,1,t),PlaybackPulse.Result.QUIET);
    eq(p.sample("playing",6,1,6000),PlaybackPulse.Result.PICTURE_STALL);
    eq(p.sample("playing",7,2,7000),PlaybackPulse.Result.QUIET);
    p.reset();
    eq(p.sample("playing",5.009,10,0),PlaybackPulse.Result.QUIET);
    eq(p.sample("playing",5.009,10,5999),PlaybackPulse.Result.MEDIA_STALL);
    p.reset();
    // Progress and picture freeze at one second, then a re-prepare resumes.
    eq(p.sample("playing",0,1,0),PlaybackPulse.Result.QUIET);
    eq(p.sample("playing",1,25,1000),PlaybackPulse.Result.QUIET);
    eq(p.sample("playing",1,25,6500),PlaybackPulse.Result.QUIET);
    eq(p.sample("playing",1,25,6600),PlaybackPulse.Result.MEDIA_STALL);
    eq(p.sample("playing",1.4,34,7200),PlaybackPulse.Result.QUIET);
    eq(p.sample("paused",1.4,34,17000),PlaybackPulse.Result.QUIET);
    eq(p.sample("error",5.009,10,6000),PlaybackPulse.Result.ERROR);
    System.out.println("OK advancing past five seconds, explicit pause, seek, end, visual-only stall, total stall, recovery");
  }
}
