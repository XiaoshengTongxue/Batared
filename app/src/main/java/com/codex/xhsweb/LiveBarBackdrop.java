package com.codex.xhsweb;

import android.graphics.*;
import android.os.Build;
import android.view.View;

/**
 * Draw the active page from THIS frame, not a delayed screenshot. On API 31+ a
 * pill references the same live child display list as the page. Only its small
 * padded sampling area is rasterised/filtered; no window readback or CPU blur.
 * On older releases downsample the clipped source immediately, in reusable
 * strip buffers. Capture never includes the header or navigation being painted.
 */
final class LiveBarBackdrop {
    private final Paint tint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint filter=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Path shape=new Path();
    private final RectF sampleRect=new RectF();
    private final int[] pageXY=new int[2], barXY=new int[2];
    private Gpu gpu;
    private Bitmap small;
    private Canvas smallCanvas;
    private final RectF publishedArea=new RectF(),softwareArea=new RectF();
    private boolean published,publishedGpu;
    private float publishedRadius;

    void draw(Canvas out,MainActivity host,View bar,float l,float t,float r,float b,
              int strength,int transparency,boolean night){
        draw(out,host,bar,l,t,r,b,strength,transparency,night,true,null);
    }
    void draw(Canvas out,MainActivity host,View bar,float l,float t,float r,float b,
              int strength,int transparency,boolean night,boolean plainBelow,LiveBarBackdrop shared){
        published=false;
        if (r<=l || b<=t) return;
        GlassScene page=host.glassScene();
        View surface=page==null?null:page.surface();
        float round=(b-t)/2f;
        sampleRect.set(l,t,r,b);
        shape.rewind(); shape.addRoundRect(sampleRect,round,round,Path.Direction.CW);
        int save=out.save();
        out.clipPath(shape);
        if (GlassRenderPolicy.sample(strength,transparency,plainBelow)
                && surface!=null&&surface.getWidth()>0&&surface.getHeight()>0
                &&(!(bar instanceof GlassBar)||bar.getParent()==surface)) {
            surface.getLocationInWindow(pageXY); bar.getLocationInWindow(barXY);
            int dx=barXY[0]-pageXY[0], dy=barXY[1]-pageXY[1];
            int x=(int)Math.floor(l),y=(int)Math.floor(t);
            int w=(int)Math.ceil(r)-x,h=(int)Math.ceil(b)-y;
            float radius=strength*bar.getResources().getDisplayMetrics().density;
            boolean reusable=shared!=null&&shared.published&&shared.publishedRadius==radius&&
                    shared.publishedArea.contains(sampleRect);
            int blend=surface.getAlpha()<.999f?out.saveLayerAlpha(l,t,r,b,Math.round(surface.getAlpha()*255f)):-1;
            if(reusable){
                // The base and pill can use one untinted filtered strip when
                // strengths match. Tint the pill separately after clipping.
                if(shared.publishedGpu&&Build.VERSION.SDK_INT>=31&&out.isHardwareAccelerated()){
                    shared.gpu.drawPrepared(out);
                }else if(!shared.publishedGpu&&shared.small!=null){
                    out.drawBitmap(shared.small,null,shared.softwareArea,filter);
                }
            } else if (Build.VERSION.SDK_INT>=31 && out.isHardwareAccelerated() && page.hasScene()) {
                if (gpu==null) gpu=new Gpu();
                gpu.draw(out,page,x,y,w,h,dx,dy,radius);
                published=true;publishedGpu=true;
            } else if (Build.VERSION.SDK_INT<31 || !out.isHardwareAccelerated()) {
                // Both the parent canvas and the capture may be software in a
                // screenshot. Call the unpinned body, never recurse into bars.
                int factor=radius==0?2:Math.max(2,Math.min(30,Math.round(radius*.85f)));
                int pad=(int)Math.ceil(radius*1.7f);
                int sampleW=w+pad*2,sampleH=h+pad*2;
                int sw=Math.max(1,(sampleW+factor-1)/factor),sh=Math.max(1,(sampleH+factor-1)/factor);
                if(small==null||small.getWidth()!=sw||small.getHeight()!=sh){
                    small=Bitmap.createBitmap(sw,sh,Bitmap.Config.ARGB_8888);smallCanvas=new Canvas(small);
                }
                small.eraseColor(Color.TRANSPARENT);
                int k=smallCanvas.save();
                try {
                    smallCanvas.scale((float)sw/sampleW,(float)sh/sampleH);
                    smallCanvas.translate(-dx-x+pad,-dy-y+pad);
                    page.paintSoftwareBody(smallCanvas);
                    softwareArea.set(x-pad,y-pad,x+w+pad,y+h+pad);
                    out.drawBitmap(small,null,softwareArea,filter);
                    published=true;publishedGpu=false;
                } catch (RuntimeException unsupportedDrawable) {
                    // Some third-party drawables require a hardware canvas. Leave
                    // the genuine live pixels beneath the tint; never reuse stale pixels.
                } finally { smallCanvas.restoreToCount(k); }
            }
            if(blend>=0)out.restoreToCount(blend);
            if(blend<0&&published){publishedArea.set(sampleRect);publishedRadius=radius;}
            else if(blend>=0)published=false;
        }
        int alpha=Math.round((100-transparency)*2.55f);
        if(alpha>0){tint.setColor((alpha<<24)|(night?0x1A1C22:0xFFFFFF));out.drawRect(l,t,r,b,tint);}
        out.restoreToCount(save);
    }
    void release(){ published=false;if(Build.VERSION.SDK_INT>=31 && gpu!=null)gpu.release();gpu=null;small=null;smallCanvas=null; }

    @android.annotation.TargetApi(31)
    private static final class Gpu {
        private final RenderNode area=new RenderNode("Batared glass strip");
        private RenderNode source;
        private int lastX,lastY,lastW,lastH,drawX,drawY,drawScale=1;
        private float lastRadius=-1;
        private int lastPaper;
        void draw(Canvas out,GlassScene page,int x,int y,int w,int h,int dx,int dy,float radius){
            RenderNode scene=(RenderNode)page.sceneNode();
            int scale=GlassRenderPolicy.scale(radius);
            int pad=(int)Math.ceil(radius*1.7f);
            int left=dx+x-pad,top=dy+y-pad;
            int sw=(w+pad*2+scale-1)/scale, sh=(h+pad*2+scale-1)/scale;
            int paper=page.paperArgb();
            if(radius!=lastRadius||paper!=lastPaper||scene!=source||lastX!=left||lastY!=top
                    ||sw!=lastW||sh!=lastH||!area.hasDisplayList()){
                area.setPosition(0,0,sw,sh);
                if(radius!=lastRadius){
                    area.setRenderEffect(radius>0?RenderEffect.createBlurEffect(radius/scale,radius/scale,Shader.TileMode.CLAMP):null);
                }
                RecordingCanvas c=area.beginRecording(sw,sh);
                try {
                    c.scale(1f/scale,1f/scale);c.translate(-left,-top);
                    page.paintPageBackground(c);c.drawRenderNode(scene);
                } finally {area.endRecording();}
                source=scene;lastX=left;lastY=top;lastW=sw;lastH=sh;lastRadius=radius;lastPaper=paper;
            }
            drawX=x-pad;drawY=y-pad;drawScale=scale;
            drawPrepared(out);
        }
        void drawPrepared(Canvas out){
            int s=out.save();out.translate(drawX,drawY);out.scale(drawScale,drawScale);
            out.drawRenderNode(area);out.restoreToCount(s);
        }
        void release(){area.discardDisplayList();source=null;}
    }
}