package com.codex.xhsweb;
public class FeedRulesTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        String[] labels={"1,234","1.2万","2千","8.9K","4w+","1亿","10+","赞","", "无数据"};
        long[] counts={1234,12000,2000,8900,40000,100000000,10,0,-1,-1};
        for(int i=0;i<labels.length;i++)check(FeedRules.likes(labels[i])==counts[i]);
        check(FeedRules.allow(0,true,100,"100"));
        check(!FeedRules.allow(2,true,100,"99"));
        check(!FeedRules.allow(1,false,100,""));
        check(!FeedRules.allow(0,true,100,"未知"));
        check(FeedRules.allow(0,false,0,""));
        check(FeedRules.likes("点赞 9")==9);
        check(FeedRules.likes("点赞数：1.2 万")==12000);
        check(FeedRules.likes("12\u00a0345 个赞")==12345);
        check(!FeedRules.allow(0,false,100,"已点赞 9"));
        check(FeedRules.allow(2,true,10000,"1万+"));
        check(!FeedRules.allow(1,true,0,"1000"));
        check(!FeedRules.allow(2,false,0,""));
        check(FeedRules.pinch(200,132,26)==3);
        check(FeedRules.pinch(200,250,26)==2);
        check(FeedRules.pinch(200,173,26)==0);
        check(FeedRules.pinch(43,66,26)==0);
        System.out.println("OK counts, filters and pinch direction/thresholds");
    }
}
