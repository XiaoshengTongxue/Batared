package com.codex.xhsweb;
final class CommunityRegressionHarness {
    private static int cases;
    private static void yes(boolean value,String about){
        cases++;if(!value)throw new AssertionError(about);
    }
    private static void eq(String actual,String expected,String about){
         yes(expected.equals(actual),about+" (expected "+expected+" got "+actual+")");
    }
    static void run(){
        cases=0;
        String actual="{\"Announcement\":\"\",\"QQ group\":\"1125410973\",\"Developer\":\"Xiaoshengtongxue\",\"bilibili\":\"https://b23.tv/JTdVpK6\",\"cool\":\"http://www.coolapk.com/u/3473725\"}";
        CommunityInfo c=CommunityInfo.parse(actual);
        yes(c!=null,"Public config should parse");
        eq(c.announcement,"","Empty announcement ignored");
        eq(c.qq,"1125410973","QQ numeric text");
        eq(c.developer,"Xiaoshengtongxue","Developer");
        eq(c.bilibili,"https://b23.tv/JTdVpK6","Bilibili short link");
        eq(c.cool,"https://www.coolapk.com/u/3473725","Coolapk upgraded to HTTPS");
        yes(CommunityInfo.parse("not JSON")==null,"Malformed non-JSON");
        yes(CommunityInfo.parse("{\"unrecognized\":\"ignored\"}")==null,"Unrecognized configuration");
        CommunityInfo n=CommunityInfo.parse("{\"Announcement\":\"  \\n \",\"Developer\":\"  \",\"QQ group\":\"bad&data\",\"bilibili\":\"file:///sdcard/demo\",\"cool\":\"https://example.com/u/7\"}");
        yes(n!=null,"Recognized fields can be blank");
        eq(n.announcement,"","Whitespace notice");
        eq(n.developer,"","Blank name");
        eq(n.qq,"","Malformed QQ");
        eq(n.bilibili,"","Local file disallowed");
        eq(n.cool,"","Unrelated host disallowed");
        CommunityInfo names=CommunityInfo.parse("{\"thanks\":\"精锐的豹勇士 吉姆 秋明 谷雨\",}");
        yes(names!=null&&names.hasThanks,"Actual deployed thanks with trailing comma");
        yes(names.thanks.equals(java.util.Arrays.asList("精锐的豹勇士","吉姆","秋明","谷雨")),"Actual four names; order retained");
        CommunityInfo array=CommunityInfo.parse("{\"thanks\":[\"One Name\",\"小圣同学\",\"小圣同学\",\"\",null,5,],}");
        yes(array!=null&&array.hasThanks,"JSONArray with trailing comma supported");
        yes(array.thanks.equals(java.util.Arrays.asList("One Name","小圣同学")),"Array names preserve whitespace, duplicates removed");
        CommunityInfo delimiters=CommunityInfo.parse("{\"thanks\":\"秋明，谷雨、秋明; 吉姆\\n小圣同学\"}");
        yes(delimiters.thanks.equals(java.util.Arrays.asList("秋明","谷雨","吉姆","小圣同学")),"Common delimiters and newlines");
        CommunityInfo literal=CommunityInfo.parse("{\"thanks\":[\"Name,}\",\"Comma,]\",\"Quote\\\" here\"],\"Announcement\":\"keep,}\",}");
        yes(literal!=null&&literal.thanks.get(0).equals("Name,}")&&literal.thanks.get(1).equals("Comma,]")&&literal.announcement.equals("keep,}"),"Trailing comma cleanup preserves quoted contents");
        CommunityInfo blank=CommunityInfo.parse("{\"thanks\":\" \u3000 \"}");
        yes(blank.hasThanks&&blank.thanks.isEmpty(),"Explicit empty configured list");
        yes(!CommunityInfo.parse("{\"Developer\":\"Test\"}").hasThanks,"Old cache missing names differs from empty list");
        yes(!CommunityInfo.parse("{\"thanks\":123}").hasThanks,"Non-list invalid type");
        org.json.JSONArray largeArray=new org.json.JSONArray();
        for(int i=0;i<1000;i++){largeArray.put("Member"+i);if(i%4==0)largeArray.put("Member"+i);}
        CommunityInfo thousand=CommunityInfo.parse("{\"thanks\":"+largeArray+"}");
        yes(thousand!=null&&thousand.hasThanks,"1000-member list parses");
        yes(thousand.thanks.size()==1000,"1000 members deduped");
        boolean ordered=true;for(int i=0;i<1000;i++)ordered&=thousand.thanks.get(i).equals("Member"+i);
        yes(ordered,"All 1000 names preserve source order");
        org.json.JSONArray overCapacity=new org.json.JSONArray();
        for(int i=0;i<5001;i++){overCapacity.put("Person"+i);if(i%10==0)overCapacity.put("Person"+i);}
        CommunityInfo bounded=CommunityInfo.parse("{\"thanks\":"+overCapacity+"}");
        yes(bounded!=null,"5001-member input accepted");
        yes(bounded.thanks.size()==5000,"Bounded to 5000 unique members");
        boolean boundsOrdered=true;for(int i=0;i<5000;i++)boundsOrdered&=bounded.thanks.get(i).equals("Person"+i);
        yes(boundsOrdered,"All first 5000 members preserve order despite duplicates");
        yes(!bounded.thanks.contains("Person5000"),"Excess member not admitted");
        StringBuilder plain=new StringBuilder();for(int i=0;i<5001;i++){plain.append("Name").append(i).append(' ');}
        CommunityInfo boundedPlain=CommunityInfo.parse("{\"thanks\":\""+plain+"\"}");
        yes(boundedPlain!=null&&boundedPlain.thanks.size()==5000,"Large plain text names bounded to 5000");
        yes(boundedPlain.thanks.get(0).equals("Name0")&&boundedPlain.thanks.get(4999).equals("Name4999"),"Large text source order retained");
        String[] urls={"javascript:alert(1)","https://bilibili.com.evil.test/","https://b23.tv@evil.test/home","https://evil.test@b23.tv/home","https://evil.test/coolapk.com","intent://b23.tv/#Intent;end","//b23.tv/abc","https://b23.tv:8081/x"};
        for(String u:urls)eq(CommunityLinks.canonical("bilibili",u),"","Disallowed link "+u);
        eq(CommunityLinks.canonical("cool","http://www.coolapk.com/u/3473725"),"https://www.coolapk.com/u/3473725","Coolapk HTTP upgraded");
        eq(CommunityLinks.canonical("bilibili","https://b23.tv/JTdVpK6"),"https://b23.tv/JTdVpK6","Bilibili official redirect");
        AnnouncementQueue queue=new AnnouncementQueue();queue.reset();queue.offer("");eq(queue.take(),"","No empty announcement");
        queue.offer("first announcement");eq(queue.take(),"first announcement","Announcement shown");
        queue.offer("first announcement");eq(queue.take(),"","No duplicate during one process");
        queue.offer("changed announcement");eq(queue.take(),"changed announcement","Changed announcement");
        eq(queue.take(),"","Take removes pending");
        queue.reset();queue.offer("first announcement");eq(queue.take(),"first announcement","New launch shows announcement");
        System.out.println("PASS: "+cases+" actual CommunityInfo/CommunityLinks/AnnouncementQueue assertions");
    }
    public static void main(String[] args){run();}
}
