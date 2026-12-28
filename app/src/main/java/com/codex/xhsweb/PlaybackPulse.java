package com.codex.xhsweb;

// A visible, active playback session only. No URLs, account details or video IDs.
final class PlaybackPulse {
    enum Result { QUIET, MEDIA_STALL, PICTURE_STALL, ERROR }
    private long timeAt=-1, frameAt=-1;
    private double lastTime;
    private int lastFrame;
    void reset(){timeAt=frameAt=-1;lastTime=0;lastFrame=0;}
    Result sample(String phase,double time,int frame,long now) {
        if("error".equals(phase)){reset();return Result.ERROR;}
        // A manual pause, a completed video or a seek is not a stall.
        if(!"playing".equals(phase)){reset();return Result.QUIET;}
        if(timeAt<0||Math.abs(time-lastTime)>.05){timeAt=now;lastTime=time;}
        if(frameAt<0||frame!=lastFrame){frameAt=now;lastFrame=frame;}
        // Require a sustained dwell time, never just an individual buffering event.
        if(now-timeAt>=5600)return Result.MEDIA_STALL;
        if(now-frameAt>=5600)return Result.PICTURE_STALL;
        return Result.QUIET;
    }
}
