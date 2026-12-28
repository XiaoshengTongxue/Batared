package com.codex.xhsweb;

/** A tab switch never counts as the first half of a refresh. Defer only a single
 * reselect so a deliberate double-tap doesn't also scroll the old content. */
final class TabRetap {
    enum Result { SWITCH, ARM, REFRESH }
    private String armed;
    private long at;
    private int revision;
    void reset(){armed=null;revision++;}
    int revision(){return revision;}
    Result tap(String tab,boolean selected,long time,long window){
        if(!selected){reset();return Result.SWITCH;}
        if(tab.equals(armed)&&time>=at&&time-at<=window){
            reset();return Result.REFRESH;
        }
        revision++;armed=tab;at=time;return Result.ARM;
    }
    boolean takeSingle(int ticket){
        if(ticket!=revision||armed==null)return false;
        reset();return true;
    }
}
