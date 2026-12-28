package com.codex.xhsweb;

public final class GlassRenderPolicyTest {
    private static int cases;
    private static void check(boolean ok,String message){cases++;if(!ok)throw new AssertionError(message);}
    private static long pixels(int w,int h,float radius,boolean old){
        int pad=(int)Math.ceil(radius*1.7f),n=old?(radius>=4?2:1):GlassRenderPolicy.scale(radius);
        return (long)((w+pad*2+n-1)/n)*((h+pad*2+n-1)/n);
    }
    public static void main(String[] args){
        for(int strength=0;strength<=30;strength++){
            for(int transparency=0;transparency<=100;transparency++){
                check(GlassRenderPolicy.sample(strength,transparency,true)==(strength>0&&transparency>0),"plain source");
                check(GlassRenderPolicy.sample(strength,transparency,false)==(transparency>0),"selected source underlaid by tinted bar");
            }
        }
        int previous=1;
        for(int quarter=0;quarter<=600;quarter++){
            float radius=quarter*.25f;
            int scale=GlassRenderPolicy.scale(radius);
            check(scale>=previous&&scale<=4,"non-monotonic sample scale");
            check(radius<8?scale==1:radius/scale>=4,"blur undersampled");
            previous=scale;
        }
        for(float density:new float[]{1,1.5f,2,2.75f,3,4}){
            float radius=16*density;
            int width=(int)(332*density),height=(int)(62*density);
            long old=pixels(width,height,radius,true),now=pixels(width,height,radius,false);
            check(now<=old,"default filter raster increased");
            if(density>=1.5)check(now<old*.27,"strong blur should render <=27% previous pixels");
            System.out.printf(java.util.Locale.US,"density %.2f: %d -> %d padded filter pixels (%.1f%%)%n",density,old,now,100.0*now/old);
        }
        System.out.println(cases+" spatial-budget/style assertions passed; not a GPU FPS measurement.");
    }
}