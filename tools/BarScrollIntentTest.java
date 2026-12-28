package com.codex.xhsweb;
public final class BarScrollIntentTest {
    static int n;
    static void check(boolean cond,String message){n++; if(!cond)throw new AssertionError(message);}
    static int feed(BarScrollIntent s,int dy,boolean hidden){return s.step(dy,hidden,true,true,50,34);}
    public static void main(String[] ignored){
        BarScrollIntent s=new BarScrollIntent();
        for(boolean hidden:new boolean[]{false,true}){
            s.reset();for(int i=0;i<400;i++)check(feed(s,(i&1)==0?3:-3,hidden)==0,"in-place oscillation changed chrome");
        }
        s.reset();for(int i=0;i<49;i++)check(feed(s,1,false)==0,"premature hide");
        check(feed(s,1,false)==-1,"one-pixel drag never hid bars");
        for(int i=0;i<33;i++)check(feed(s,-1,true)==0,"premature show");
        check(feed(s,-1,true)==1,"one-pixel return never showed bars");
        s.reset();check(feed(s,45,false)==0,"hide too early");
        check(feed(s,-22,false)==0 &&feed(s,25,false)==0,"noise counted twice");
        check(feed(s,2,false)==-1,"net displacement was lost");
        s.reset();check(s.step(-1,true,false,true,50,34)==1,"top endpoint must show");
        check(s.step(400,false,true,false,50,34)==0,"bottom endpoint should not hide");
        check(s.step(0,false,false,false,50,34)==0,"short list hid");
        s.reset();check(feed(s,32,false)==0,"cross-gesture setup");s.reset();
        check(feed(s,32,false)==0,"cross-gesture leak");
        s.reset();check(feed(s,Integer.MAX_VALUE,false)==-1,"huge fling overflowed");
        check(feed(s,Integer.MIN_VALUE,true)==1,"reverse fling overflowed");
        System.out.println(n+" assertions passed (oscillations in both states, hysteresis, endpoints, gesture reset, fling).");
    }
}