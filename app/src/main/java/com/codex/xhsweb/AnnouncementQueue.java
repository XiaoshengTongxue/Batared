package com.codex.xhsweb;
import java.util.HashSet;
final class AnnouncementQueue {
 private final HashSet<String> seen=new HashSet<>(); private String next="";
 void reset(){seen.clear();next="";}
 void offer(String s){next=s==null?"":s.trim();}
 String take(){String s=next;next="";return s.isEmpty()||!seen.add(s)?"":s;}
}
