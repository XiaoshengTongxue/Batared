package com.codex.xhsweb;

import android.content.Context;
import android.os.SystemClock;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Locale;

/** Local bounded search-only diagnostic. No keywords, URLs, IDs, account data,
 * cookies, content, IP addresses or absolute timestamps. Export is user initiated. */
final class SearchDiagnostics {
    private static final ArrayDeque<String> lines=new ArrayDeque<>();
    private static final long start=SystemClock.elapsedRealtime();
    static synchronized void event(String type,int a,int b,int c,int d){
        if(!type.matches("start|snapshot|layout|more|motion|complete|retry|end|error|oversize|stop|timing"))return;
        if(lines.size()>=160)lines.removeFirst();
        lines.addLast(String.format(Locale.ROOT,"+%d %s %d %d %d %d",SystemClock.elapsedRealtime()-start,type,a,b,c,d));
    }
    static synchronized File export(Context c)throws IOException{
        File file=File.createTempFile("Batared-log-", ".txt",c.getCacheDir());
        try(Writer out=new OutputStreamWriter(new FileOutputStream(file),StandardCharsets.UTF_8)){
            out.write("Batared 3.0.58 search diagnostic (numeric only)\n");
            out.write("start: focus / width / height / section(0 notes,1 users)\n");
            out.write("snapshot: available DOM links / accepted rows / scopes / scan ms\n");
            out.write("layout: visible cards / records / viewport px / scrollable\n");
            out.write("more: automatic / records / visible / round; motion: state / range / top / step\n");
            out.write("motion states: 0 unavailable,1 step,2 edge,3 button,4 busy,5 end,6 blocked\n");
            out.write("complete: records / visible / elapsed ms / auto rounds; retry/end/error: reason / records / visible / round\n");
            for(String line:lines){out.write(line);out.write('\n');}
        }
        return file;
    }
    private SearchDiagnostics(){}
}
