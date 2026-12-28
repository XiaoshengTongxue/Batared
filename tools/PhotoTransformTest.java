package com.codex.xhsweb;
public class PhotoTransformTest {
    static void near(float value,float expected){
        if(Math.abs(value-expected)>.02f)throw new AssertionError(value+" instead of "+expected);
    }
    public static void main(String[] args){
        PhotoTransform p=new PhotoTransform();
        p.fit(1000,1000,800,800);
        p.move(380,440,400,460,2f);
        near(p.tx,140);near(p.ty,80);
        near(500+p.tx+(380-500)*p.scale,400);near(500+p.ty+(440-500)*p.scale,460);
        p.move(400,460,425,440,2f);
        near(p.tx,165);near(p.ty,60);
        p.move(425,440,5000,6000,2f);near(p.tx,500);near(p.ty,500);
        p.move(400,400,400,400,.75f);near(p.scale,1);near(p.tx,0);near(p.ty,0);
        p.fit(1000,1000,4000,1000);
        p.move(500,500,450,620,3);near(p.tx,-50);near(p.ty,0);
        p.move(500,500,500,-600,9);near(p.scale,5);near(p.ty,-125);
        p.reset();near(p.scale,1);near(p.tx,0);near(p.ty,0);
        System.out.println("OK moving pinch focus, 1:1 pan, landscape bounds, zoom limits and reset");
    }
}
