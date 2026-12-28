package com.codex.xhsweb;

import android.content.Context;
import android.content.SharedPreferences;
import android.webkit.CookieManager;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** An applied slot alone does not identify its user after signing in/out inside the website.
 * Bind last confirmed account to the currently presented local session. Never persist a cookie. */
final class StartupIdentity {
    static final String GUEST="@guest";
    final SharedPreferences prefs;
    final Context app;
    String slot="", fingerprint="", actor="";
    StartupIdentity(Context context){
        app=context;prefs=context.getSharedPreferences("startup-identity-v297",0);
        refresh();
        prefs.edit().clear().apply();
    }
    static boolean valid(String value){return value!=null&&(GUEST.equals(value)||value.matches("[A-Za-z0-9_-]{1,100}"));}
    static String fingerprint(String slot,String cookies){
        if(cookies==null||slot.isEmpty())return "";
        for(String pair:cookies.split(";")){int eq=pair.indexOf('=');if(eq<0)continue;
            if(!"web_session".equals(pair.substring(0,eq).trim()))continue;
            String session=pair.substring(eq+1).trim();if(!session.isEmpty())return MineCache.hash("batared-preview|"+slot+"|"+session);
        }return "";
    }
    void refresh(){
        String current=AccountStore.getCurrentId(app);
        slot=current!=null&&current.equals(AccountStore.getAppliedId(app))?current:"";
        try{fingerprint=fingerprint(slot,CookieManager.getInstance().getCookie(OfficialSource.ORIGIN));}
        catch(RuntimeException ignored){slot="";fingerprint="";}
    }
    String scope(String id){return slot.isEmpty()||!valid(id)?"":slot+"|"+id+"|"+fingerprint;}
    void confirm(String verified){
        if(!valid(verified)||slot.isEmpty())return;
        if(verified.equals(actor))return;
        refresh();if(slot.isEmpty())return; actor=verified;
        // Runtime observation only. Never persist a future home bootstrap.
    }
    void clear(){actor="";prefs.edit().clear().apply();}
    static void forget(Context context){context.getSharedPreferences("startup-identity-v297",0).edit().clear().apply();}
}
