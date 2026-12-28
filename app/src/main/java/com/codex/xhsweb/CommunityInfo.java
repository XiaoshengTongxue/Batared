package com.codex.xhsweb;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.widget.Toast;
import org.json.JSONObject;
import org.json.JSONArray;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Collections;
import org.json.JSONTokener;
import java.io.IOException;
import java.io.Reader;
final class CommunityInfo {
 static final String GITHUB_URL="https://github.com/XiaoshengTongxue/Batared";
 static final String SNAPSHOT="community_snapshot";
 final String developer,qq,bilibili,cool,announcement;
 final boolean hasThanks;
 final List<String> thanks;
 private CommunityInfo(String author,String group,String b,String c,String notice,boolean hasNames,List<String> names){developer=author;qq=group;bilibili=b;cool=c;announcement=notice;hasThanks=hasNames;thanks=Collections.unmodifiableList(new ArrayList<>(names));}
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("batared_community",Context.MODE_PRIVATE);}
 private static String field(JSONObject j,String key,int max){
  Object obj=j.opt(key);
  if(!(obj instanceof String)&&!("QQ group".equals(key)&&obj instanceof Number))return "";
  return clean(String.valueOf(obj),max);
 }
 private static String clean(String value,int max){
  String v=value.replace("\r\n","\n").replace('\r','\n')
   .replaceAll("[\\p{Cntrl}&&[^\\n\\t]]","").replaceAll("[\\u202A-\\u202E\\u2066-\\u2069]","").trim();
  if(v.length()>max){int cut=max;if(Character.isHighSurrogate(v.charAt(cut-1)))cut--;v=v.substring(0,cut);}
  return v.matches("[\\s\\p{Z}\\u200B\\uFEFF]*")?"":v;
 }
 /** The live configuration currently contains a trailing comma before the final brace.
  * Remove trailing separators only outside quoted strings; do not rewrite announcement text. */
 private static String allowTrailingCommas(String raw){
  StringBuilder out=new StringBuilder(raw.length());boolean quoted=false,escape=false;
  for(int i=0;i<raw.length();i++){
   char c=raw.charAt(i);
   if(quoted){out.append(c);if(escape)escape=false;else if(c=='\\')escape=true;else if(c=='"')quoted=false;continue;}
   if(c=='"'){quoted=true;out.append(c);continue;}
   if(c==','){int next=i+1;while(next<raw.length()&&Character.isWhitespace(raw.charAt(next)))next++;
    if(next<raw.length()&&(raw.charAt(next)=='}'||raw.charAt(next)==']'))continue;}
   out.append(c);
  }
  return out.toString();
 }
 private static List<String> names(Object obj){
  LinkedHashSet<String> result=new LinkedHashSet<>();
  if(obj instanceof String){
   String text=clean((String)obj,131072);
   for(String part:text.split("[\\s\\p{Z}、,，;；]+"))addName(result,part);
  }else if(obj instanceof JSONArray){
   JSONArray arr=(JSONArray)obj;for(int i=0;i<arr.length()&&result.size()<5000;i++){Object item=arr.opt(i);if(item instanceof String)addName(result,(String)item);}
  }
  return new ArrayList<>(result);
 }
 private static void addName(LinkedHashSet<String> result,String value){
  if(result.size()>=5000)return;String name=clean(value,100).replace('\n',' ').replace('\t',' ').trim();if(!name.isEmpty())result.add(name);
 }
 static CommunityInfo parse(String raw){
  if(raw==null||raw.length()>131072)return null;
  try{JSONTokener tokens=new JSONTokener(allowTrailingCommas(raw));Object obj=tokens.nextValue();
   if(!(obj instanceof JSONObject)||tokens.nextClean()!=0)return null;JSONObject j=(JSONObject)obj;
   if(!j.has("latestVer")&&!j.has("Announcement")&&!j.has("QQ group")&&!j.has("Developer")&&!j.has("bilibili")&&!j.has("cool")&&!j.has("thanks"))return null;
   String q=field(j,"QQ group",24);
   return new CommunityInfo(field(j,"Developer",80),q.matches("[1-9][0-9]{4,11}")?q:"",
    CommunityLinks.canonical("bilibili",field(j,"bilibili",2048)),CommunityLinks.canonical("cool",field(j,"cool",2048)),field(j,"Announcement",8192),j.opt("thanks") instanceof String||j.opt("thanks") instanceof JSONArray,names(j.opt("thanks")));
  }catch(Exception invalid){return null;}
 }
 static String read(Reader reader)throws IOException{char[] chunk=new char[2048];int n;StringBuilder out=new StringBuilder();
  while((n=reader.read(chunk))!=-1){if(out.length()+n>131072)throw new IOException("configuration too large");out.append(chunk,0,n);}return out.toString();}
 static CommunityInfo load(Context c){CommunityInfo v=parse(prefs(c).getString(SNAPSHOT,""));return v==null?new CommunityInfo("","","","","",false,Collections.emptyList()):v;}
 /** Cache contact data only; never pop a stale announcement after a failed fetch. */
 static CommunityInfo accept(Context c,String raw){CommunityInfo v=parse(raw);if(v==null)return null;
  try{JSONObject j=new JSONObject().put("Developer",v.developer).put("QQ group",v.qq).put("bilibili",v.bilibili).put("cool",v.cool);
   if(v.hasThanks)j.put("thanks",new JSONArray(v.thanks));
   SharedPreferences p=prefs(c);String encoded=j.toString();if(!encoded.equals(p.getString(SNAPSHOT,"")))p.edit().putString(SNAPSHOT,encoded).apply();
  }catch(Exception ignored){}return v;
 }
 private static boolean launch(Context c,Uri uri,String pkg){
  try{Intent i=new Intent(Intent.ACTION_VIEW,uri);if(pkg!=null)i.setPackage(pkg);if(!(c instanceof Activity))i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);c.startActivity(i);return true;}
  catch(android.content.ActivityNotFoundException|SecurityException e){return false;}
 }
 static void open(Context c,String platform,String target){
  String safe=CommunityLinks.canonical(platform,target);if(safe.isEmpty()){Toast.makeText(c,"暂未提供有效链接",Toast.LENGTH_SHORT).show();return;}Uri web=Uri.parse(safe);
  if("cool".equals(platform)){
   if(launch(c,new Uri.Builder().scheme("coolmarket").authority("u").appendPath(web.getLastPathSegment()).build(),"com.coolapk.market"))return;
   if(launch(c,web,"com.coolapk.market"))return;
  }else if("bilibili".equals(platform)){
   if("space.bilibili.com".equals(web.getHost())&&launch(c,new Uri.Builder().scheme("bilibili").authority("space").appendPath(web.getLastPathSegment()).build(),"tv.danmaku.bili"))return;
   if(launch(c,web,"tv.danmaku.bili"))return;
  }
  if(!launch(c,web,null))Toast.makeText(c,"没有可打开链接的应用",Toast.LENGTH_SHORT).show();
 }
}
