package com.codex.xhsweb;
import java.net.URI;
import java.util.Locale;
/** A remote document supplies data, not navigation commands. */
final class CommunityLinks {
 private CommunityLinks(){}
 static String canonical(String platform,String candidate){
  if(candidate==null||candidate.length()>2048)return "";
  String value=candidate.trim();
  if("github".equals(platform))return CommunityInfo.GITHUB_URL.equals(value)?value:"";
  boolean bili="bilibili".equals(platform),cool="cool".equals(platform);
  if(!bili&&!cool)return "";
  try{URI u=new URI(value);String scheme=u.getScheme(),host=u.getHost(),path=u.getRawPath();
   if(scheme==null||host==null||u.getRawUserInfo()!=null||u.getPort()!=-1||path==null)return "";
   scheme=scheme.toLowerCase(Locale.ROOT);host=host.toLowerCase(Locale.ROOT);
   if(!scheme.equals("https")&&!scheme.equals("http"))return "";
   if(bili&&host.equals("b23.tv")&&path.matches("/[A-Za-z0-9]{3,32}/?"))return "https://b23.tv"+path;
   if(bili&&host.equals("space.bilibili.com")&&path.matches("/[0-9]{1,22}/?"))return "https://space.bilibili.com"+path;
   if(bili&&host.equals("m.bilibili.com")&&path.matches("/space/[0-9]{1,22}/?"))return "https://space.bilibili.com"+path.substring(6);
   if(cool&&(host.equals("www.coolapk.com")||host.equals("coolapk.com"))&&path.matches("/u/[A-Za-z0-9_-]{1,80}/?"))return "https://www.coolapk.com"+path;
  }catch(Exception invalid){}
  return "";
 }
}
