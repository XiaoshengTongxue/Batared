package com.codex.xhsweb;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import java.util.ArrayList;
import java.util.List;

/** At most six locally submitted terms, isolated by the app's local account slot.
 * No recommendations, network requests, note cache or cross-account sharing. */
final class FocusHistory {
    private static final int LIMIT=6;
    private FocusHistory(){}
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("focus-recent-v306",Context.MODE_PRIVATE);}
    private static String slot(Context c){
        String id=AccountStore.getCurrentId(c);
        return "slot_"+MineCache.hash(id==null||id.isEmpty()?"local-default":id);
    }
    static List<String> read(Context c){
        List<String> terms=new ArrayList<>();
        try{
            JSONArray list=new JSONArray(prefs(c).getString(slot(c),"[]"));
            for(int i=0;i<list.length()&&terms.size()<LIMIT;i++){
                String term=list.optString(i,"").trim();
                if(!term.isEmpty()&&term.length()<=256&&!contains(terms,term))terms.add(term);
            }
        }catch(Exception ignored){}
        return terms;
    }
    private static boolean contains(List<String> terms,String value){
        for(String term:terms)if(SearchTerm.equivalent(term,value))return true;
        return false;
    }
    static void remember(Context c,String value){
        if(value==null)return;
        String term=value.trim();
        if(term.isEmpty()||term.length()>256)return;
        List<String> next=new ArrayList<>();next.add(term);
        for(String old:read(c))if(!contains(next,old)&&next.size()<LIMIT)next.add(old);
        save(c,next);
    }
    static void remove(Context c,String term){
        List<String> next=read(c);next.removeIf(value->SearchTerm.equivalent(term,value));save(c,next);
    }
    private static void save(Context c,List<String> terms){
        JSONArray list=new JSONArray();for(String term:terms)list.put(term);
        prefs(c).edit().putString(slot(c),list.toString()).apply();
    }
    static void clear(Context c){prefs(c).edit().remove(slot(c)).apply();}
}
