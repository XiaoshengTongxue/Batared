package com.codex.xhsweb;

/** Spatial, never temporal, sampling budget for the native glass renderer. */
final class GlassRenderPolicy {
    static int scale(float radiusPx){
        // At least 4 samples of radius (6 at stronger levels). Keep small
        // kernels exact, reduce raster/filter area for larger kernels.
        if(radiusPx<8f)return 1;
        if(radiusPx<18f)return 2;
        if(radiusPx<24f)return 3;
        return 4;
    }
    static boolean sample(int strength,int transparency,boolean plainBelow){
        return transparency>0&&(strength>0||!plainBelow);
    }
}