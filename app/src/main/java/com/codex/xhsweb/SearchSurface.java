package com.codex.xhsweb;

import android.content.Context;
import android.net.Uri;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/** An additive observer for search only. Feed uses its byte-identical 295 bridge. */
final class SearchSurface {
    private static String script;
    private SearchSurface(){}
    private static String script(Context context){
        if(script!=null)return script;
        try(InputStream in=context.getAssets().open("search-surface.js");ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[4096];for(int n;(n=in.read(b))>0;)out.write(b,0,n);
            script=out.toString("UTF-8");
        }catch(Exception ignored){script="";}
        return script;
    }
    static String sample(Context context,boolean force,boolean install){
        String s=install?script(context):"";
        if(!s.isEmpty())return s+"('sample',"+force+",'','')";
        return "(typeof window.__brSearchSampler308==='function'?window.__brSearchSampler308('sample',"+force+",'',''):window.__brData.get('search',"+force+"))";
    }
    static String more(Context context,String term,String section){
        return "(typeof window.__brSearchSampler308==='function'?window.__brSearchSampler308('more',false,"+JSONObject.quote(term)+","+JSONObject.quote(section)+"):null)";
    }
    static String submit(Context context,String term){
        String s=script(context);
        return s.isEmpty()?"window.__brData.act('search',"+JSONObject.quote(term)+")":s+"('submit',false,"+JSONObject.quote(term)+")";
    }
    static Uri effective(Uri u){
        String h=u.getEncodedFragment(),path=u.getPath();
        if(h==null)return u;
        if(h.startsWith("!"))h=h.substring(1);
        if(path==null||(!path.equals("/")&&!path.matches("/explore/?")&&!OfficialSource.searchPath(path)))return u;
        if(!h.matches("/search_result(_ai)?/?(?:\\?.*)?"))return u;
        return Uri.parse(OfficialSource.ORIGIN+h);
    }
    static String keyword(Uri u){
        for(String name:new String[]{"keyword","query","q","searchWord"}){
            String term;
            try{term=u.getQueryParameter(name);}catch(RuntimeException e){return "";}
            if(term!=null&&!term.isEmpty())return term;
        }
        return "";
    }
}
