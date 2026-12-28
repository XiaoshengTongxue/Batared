package com.codex.xhsweb;

import java.text.Normalizer;
import java.util.Locale;

/** Compare an explicit search to the loaded route without accepting another keyword. */
final class SearchTerm {
    private SearchTerm(){}
    static String normalized(String value){
        if(value==null)return "";
        // The site's canonical route may normalize full-width characters, case and spacing.
        String text=Normalizer.normalize(value,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        StringBuilder out=new StringBuilder();boolean gap=false;
        for(int i=0;i<text.length();){
            int c=text.codePointAt(i);i+=Character.charCount(c);
            if(Character.isWhitespace(c)||Character.isSpaceChar(c)){gap=out.length()>0;continue;}
            if(gap){out.append(' ');gap=false;}out.appendCodePoint(c);
        }
        return out.toString();
    }
    static boolean equivalent(String requested,String actual){
        String left=normalized(requested);
        return !left.isEmpty()&&left.equals(normalized(actual));
    }
    static boolean matches(String requested,String raw,String decoded){
        return equivalent(requested,raw)||equivalent(requested,decoded);
    }
}
