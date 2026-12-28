package com.codex.xhsweb;

import java.util.regex.*;

final class FeedRules {
    static final String[] TYPES={"全部","只看图文","只看视频"};
    private static final Pattern COUNT=Pattern.compile("^(?:已点赞|已赞|点赞数?|获赞|赞)?[：:]?(\\d+(?:\\.\\d+)?)([千kK万wW亿]?)\\+?(?:个?赞|点赞|人点赞)?$");
    private static final Pattern SPACES=Pattern.compile("[\\s\\p{Z}\\u200B\\uFEFF]+");
    static long likes(String value){
        if(value==null)return -1;
        String text=SPACES.matcher(value).replaceAll("").replace(",","").replace("，","");
        if(text.equals("赞")||text.equals("点赞"))return 0;
        Matcher match=COUNT.matcher(text);
        if(!match.matches())return -1;
        String unit=match.group(2);
        long multiple=unit.isEmpty()?1:"千kK".contains(unit)?1000:"万wW".contains(unit)?10000:100000000;
        return Math.round(Double.parseDouble(match.group(1))*multiple);
    }
    static boolean allow(int type,boolean video,int min,String display){
        if(type==1&&video||type==2&&!video)return false;
        // Wait for a real count. The next page update can admit a hydrated card.
        return min<=0||likes(display)>=min;
    }
    static int pinch(float start,float distance,int minChange){
        if(start<=0||Math.abs(start-distance)<Math.max(minChange,start*.20f))return 0;
        return distance<start?3:2;
    }
}
