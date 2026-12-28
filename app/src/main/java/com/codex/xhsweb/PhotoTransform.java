package com.codex.xhsweb;

/** Viewport coordinates remain unchanged as the fitted image moves beneath the fingers. */
final class PhotoTransform {
    float scale=1,tx,ty;
    private float halfW,halfH,photoW,photoH;
    void fit(int width,int height,int imageWidth,int imageHeight){
        if(width<=0||height<=0||imageWidth<=0||imageHeight<=0)return;
        float fit=Math.min((float)width/imageWidth,(float)height/imageHeight);
        halfW=width*.5f;halfH=height*.5f;
        photoW=imageWidth*fit*.5f;photoH=imageHeight*fit*.5f;
        clamp();
    }
    void move(float previousX,float previousY,float x,float y,float next){
        float target=Math.max(1,Math.min(5,next));
        float ratio=target/scale;
        tx=x-halfW-(previousX-halfW-tx)*ratio;
        ty=y-halfH-(previousY-halfH-ty)*ratio;
        scale=target;clamp();
    }
    private void clamp(){
        float maxX=Math.max(0,photoW*scale-halfW);
        float maxY=Math.max(0,photoH*scale-halfH);
        tx=Math.max(-maxX,Math.min(maxX,tx));
        ty=Math.max(-maxY,Math.min(maxY,ty));
    }
    void reset(){scale=1;tx=ty=0;}
}
