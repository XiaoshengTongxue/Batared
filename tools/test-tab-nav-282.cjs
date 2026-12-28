// Exercise the same click route as the bottom view, not an imitation of the gesture recognizer.
const fs=require('fs'),path=require('path'),os=require('os'),cp=require('child_process'),assert=require('assert/strict');
const javaDir=path.join(__dirname,'../app/src/main/java/com/codex/xhsweb');
const read=n=>fs.readFileSync(path.join(javaDir,n+'.java'),'utf8').replace(/\r\n/g,'\n');
const source=read('NativeApp');
function method(name){
 let a=source.indexOf(name);assert(a>=0,name);let p=source.indexOf('{',a)+1,depth=1;
 for(;depth;p++){if(source[p]==='{')depth++;if(source[p]==='}')depth--;}
 return source.slice(a,p);
}
const harness=`package com.codex.xhsweb;
import java.util.*;
public class NavHarness {
 static class Haptics{static int TAP=1;static void play(Object a,int op){}}
 static class SystemClock{static long t;static long uptimeMillis(){return t;}static long elapsedRealtime(){return t;}}
 static class ViewConfiguration{static long getDoubleTapTimeout(){return 300;}}
 static class Clock{List<Runnable> tasks=new ArrayList<>();void postDelayed(Runnable r,long ms){tasks.add(r);}
  void drain(){List<Runnable> tmp=new ArrayList<>(tasks);tasks.clear();for(Runnable r:tmp)r.run();}}
 final TabRetap tabTap=new TabRetap();final Clock main=new Clock();final Object a=new Object();final Stack<Page> stack=new Stack<>();
 class Page{boolean primary=true,refreshing,sending,complete;String key,section;Object pullHint=new Object();long nextTabReload;
  Page(String name){key=name;section="saved-selection";}void beginPull(){refreshing=true;pulls++;}void finishMore(){finishMore++;}}
 Page current=new Page("home");boolean closed,official,background,chatTab;int chats,pulls,tops,switches,shows,loads,finishMore;
 void switchTab(String k){switches++;tabTap.reset();current=new Page(k);chatTab=k.equals("chat");}
 void bottom(boolean on){shows++;}void top(){tops++;}void refreshChatTab(){chats++;}void reload(){loads++;}
 ${method('private boolean isCurrentTab(')}
 ${method('private void onBottomTap(')}
 ${method('private void refreshSelectedTab(')}
 void tap(String tab,int time){SystemClock.t=time;onBottomTap(tab);}
 static void ck(boolean b,String m){if(!b)throw new AssertionError(m);}
 void run(){
  tap("home",100);ck(tops==0&&pulls==0,"defer single without delaying switch");main.drain();ck(tops==1,"single returns to top");
  tap("discover",1000);tap("discover",1050);main.drain();ck(switches==1&&pulls==0&&tops==2,"switch cannot arm refresh");
  tap("discover",2000);tap("discover",2200);main.drain();ck(pulls==1&&tops==2&&current.section.equals("saved-selection"),"double refreshes active channel without single/top");
  tap("discover",2300);tap("discover",2400);main.drain();ck(pulls==1&&finishMore==1,"coalesces when pull is already outstanding");
  current.refreshing=false;tap("discover",3000);tap("mine",3040);main.drain();ck(tops==2&&pulls==1,"stale single cannot move another page");
  tap("mine",4000);tap("mine",4350);main.drain();ck(tops==3&&pulls==1,"out-of-window taps aren't a refresh");
  tap("mine",5000);tap("mine",5100);main.drain();ck(pulls==2&&current.section.equals("saved-selection"),"profile selection survives");
  tap("chat",6000);tap("chat",6100);tap("chat",6200);main.drain();ck(chats==1&&tops==3&&shows==0,"chat double dispatch");
  tap("chat",7000);main.drain();ck(shows==1&&switches==3&&loads==0,"chat single does not navigate root");
  tap("ai",8000);current.pullHint=null;tap("ai",8100);tap("ai",8200);tap("ai",8300);tap("ai",8400);ck(loads==1,"optional assistant reload is single flight");
  current.complete=true;current.sending=true;refreshSelectedTab();ck(loads==1,"no reload during send");
  tap("home",10000);tap("home",10100);tap("home",10300);main.drain();ck(pulls==3,"home routes to shared fresh pull");
  current.refreshing=false;tap("home",11000);background=true;main.drain();ck(tops==3,"background cancels pending interaction");
  background=false;official=true;tap("mine",12000);ck(current.key.equals("home"),"official overlay ignores tap");
  official=false;stack.push(current);tap("mine",12100);main.drain();ck(current.key.equals("home"),"drill-down cannot use background tabs");
  System.out.println("PASS bottom taps: switch, confirmed single, double, stale/timeout, all tab dispatch, in-flight and overlays");
 }
 public static void main(String[] args){new NavHarness().run();}
}`;
const dir=fs.mkdtempSync(path.join(os.tmpdir(),'br-tabs-'));
try{
 fs.writeFileSync(path.join(dir,'NavHarness.java'),harness);
 fs.writeFileSync(path.join(dir,'TabRetap.java'),read('TabRetap'));
 const exe=n=>path.join(process.env.JAVA_HOME||'D:/dev-tools/jdk-17.0.2','bin',n+'.exe');
 cp.execFileSync(exe('javac'),['-encoding','UTF-8','-d',dir,'NavHarness.java','TabRetap.java'],{cwd:dir,stdio:'inherit'});
 cp.execFileSync(exe('java'),['-cp',dir,'com.codex.xhsweb.NavHarness'],{cwd:dir,stdio:'inherit'});
}finally{fs.rmSync(dir,{recursive:true,force:true});}
assert(source.includes('click(cell,()->onBottomTap(key));'));
assert(!source.includes('void shortcuts()')&&!source.includes('))shortcuts();'));
assert(/!key\.equals\("mine"\)\&\&!key\.equals\("discover"\)\&\&\(grid\|\|kind\.equals\("alert"\)\|\|kind\.equals\("ai"\)\)/.test(method('void buildHeader()')));
assert(method('void buildHeader()').includes('MainActivity::openSettingsWithAccounts'));
assert(read('SettingsActivity').includes('DownloadManagerActivity.class'));
assert(read('ShellHeader').includes('bell.setContentDescription("通知")'));
assert(method('void beginPull()').includes('pullBefore.addAll(homeSeenKeys)'));
console.log('PASS targeted UI removals; settings download, account switch, notification and unrelated site entries remain.');
// Keep old JS completions from firing feedback over a newly selected tab/overlay or account.
const chatHarness=`import java.util.*;import java.util.function.Consumer;
public class ChatCommandHarness{
 class Host{int toasts; void showToast(String t){toasts++;}}
 class OfficialSource{boolean isReady=true;int commands;Consumer<String> done;boolean ready(){return isReady;}
 void chatControl(String name,Consumer<String> cb){commands++;done=cb;}}
 class Queue{Runnable timeout;void postDelayed(Runnable r,long delay){timeout=r;}}
 final Host a=new Host();final Queue main=new Queue();OfficialSource source=new OfficialSource(),inboxSource=source;
 boolean chatTab=true,official,closed,background,chatCommandBusy;int chatCommandTicket;Object chatCover;
 ${method('private void cancelChatCommand()')}
 ${method('void chatBack()')}
 ${method('void refreshChatTab()')}
 ${method('private void runChatCommand(')}
 void ck(boolean b){if(!b)throw new AssertionError();}
 void run(){
  chatBack();Consumer<String> old=source.done;Runnable stale=main.timeout;refreshChatTab();ck(source.commands==1&&chatCommandBusy);
  cancelChatCommand();refreshChatTab();stale.run();old.accept("retain");
  ck(source.commands==2&&chatCommandBusy&&a.toasts==0);
  source.done.accept("retain");ck(a.toasts==1);main.timeout.run();ck(!chatCommandBusy);
  chatCover=new Object();chatBack();ck(source.commands==2);chatCover=null;
  background=true;chatBack();background=false;source.isReady=false;refreshChatTab();source.isReady=true;
  ck(source.commands==2);refreshChatTab();ck(source.commands==3);
  chatTab=false;source.done.accept("retain");ck(a.toasts==1);
  System.out.println("PASS actual Java inbox command guard: pending coalescing, stale completion, timeout ownership, cover/background/exit");
 }
 public static void main(String[] args){new ChatCommandHarness().run();}
}`;
const tmp=fs.mkdtempSync(path.join(os.tmpdir(),'br-chatcmd-'));
try{
 fs.writeFileSync(path.join(tmp,'ChatCommandHarness.java'),chatHarness);
 const exe=n=>path.join(process.env.JAVA_HOME||'D:/dev-tools/jdk-17.0.2','bin',n+'.exe');
 cp.execFileSync(exe('javac'),['-encoding','UTF-8','ChatCommandHarness.java'],{cwd:tmp,stdio:'inherit'});
 cp.execFileSync(exe('java'),['-cp',tmp,'ChatCommandHarness'],{cwd:tmp,stdio:'inherit'});
}finally{fs.rmSync(tmp,{recursive:true,force:true});}
