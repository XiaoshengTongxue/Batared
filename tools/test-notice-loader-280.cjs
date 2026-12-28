// Compile actual NativeApp.Page methods against tiny, deterministic view and clock substitutes.
const fs=require('node:fs'), path=require('node:path'), os=require('node:os'), assert=require('node:assert/strict'), cp=require('node:child_process');
const dir=path.resolve(__dirname,'../app/src/main/java/com/codex/xhsweb');
const text=n=>fs.readFileSync(path.join(dir,n+'.java'),'utf8').replace(/\r\n/g,'\n');
const app=text('NativeApp');
function body(signature){const start=app.indexOf(signature);assert.notEqual(start,-1,signature);const open=app.indexOf('{',start);let n=1,i=open+1;
 for(;i<app.length&&n;i++){if(app[i]==='{')n++;else if(app[i]==='}')n--;}return app.slice(start,i);}
assert(text('ShellHeader').includes('press(bell,host::openNotifications)'));
assert(text('MainActivity').includes('void openNotifications(){app.notifications(0);}'));
assert(body('void notifications(int idx)').includes('p.section=category[idx];p.renderOptions(category,idx);push(p);'));
assert(body('void renderOptions(String[] labels,int selected)').includes('resetPull();clear();replace=true;'));
assert(body('void gate(boolean verify)').includes('clear();clearProfile();'));
assert(body('void accept(JSONObject d)').includes('||kind.equals("alert"))&&d.optBoolean("guest")'));
assert(body('private void clearPrivatePages()').includes('for(Page stacked:stack)stacked.forgetAlerts()'));
const methods=['void waitData()','void skeleton()','void forgetAlerts()','void unavailable()'].map(body).join('\n');
const src=`import java.util.*; public class NativeApp {
 final NativeApp outer=this;
 void reload(){}
 static final Object a=null;static final int paper=0,accent=1,muted=2,MATCH=-1;
 boolean closed=false,official=false;
 static class View{String name;View(String n){name=n;}void bringToFront(){}}
 static class BrandLoading extends View{BrandLoading(Object a,int p,int c,int m,String l){super(l);}void setLabel(String n){name=n;}}
 static class Box{void addView(View v,int w,int h){}}
 static class Clock{void removeCallbacks(Runnable r){} void postDelayed(Runnable r,int t){}}
 static class Reader{void problem(String s,boolean gate){}}
 Page current;
 class Page {
 String kind="alert",key="alerts",title="通知",channel="",section="赞和收藏",pendingEmpty="";
 boolean requested,videoFallback,blocked,complete,refreshing,replace,grid,applyingFilters,minePreview;
 int epoch,attempts; Reader reader; final Clock main=new Clock();final Runnable timeout=()->{};
 final List<String> items=new ArrayList<>();View hint,pullHint=new View("");Box content=new Box();
 boolean moreEnd;void finishMore(){}void removeHint(){hint=null;}void clear(){items.clear();}void restoreMine(){}
 void pullFailed(String why){removeHint();complete=true;replace=false;}
 void status(String t,String sub,String b,Runnable f){hint=new View(t+"|"+b);complete=true;}
 ${body('final Runnable emptyInbox=()->')};
 ${methods}
 }
 static void ok(boolean v,String m){if(!v)throw new AssertionError(m);}
 public static void main(String[] a){NativeApp app=new NativeApp();Page p=app.new Page();app.current=p;
 p.waitData();ok(p.hint instanceof BrandLoading && p.hint.name.equals("正在加载赞和收藏"),"cold entry");
 View first=p.hint; p.section="新增关注";p.waitData();ok(p.hint==first&&p.hint.name.equals("正在加载新增关注"),"switch before data");
 p.section="评论和@";p.waitData();ok(p.hint==first&&p.hint.name.equals("正在加载评论和@"),"rapid switch label");
 p.items.add("one");p.replace=true;p.waitData();ok(p.hint==null&&p.items.size()==1,"manual reload keeps rows");
 p.refreshing=true;p.waitData();ok(p.hint==null&&p.items.size()==1,"pull with existing rows");
 p.unavailable();ok(p.hint==null&&p.complete&&p.items.size()==1,"transient failure preserves rows");
 p.refreshing=false;p.clear();p.waitData();p.unavailable();ok(!(p.hint instanceof BrandLoading)&&p.hint.name.endsWith("重新加载"),"empty failure is actionable");
 p.waitData();ok(p.hint instanceof BrandLoading,"retry shows brand");p.pendingEmpty="还没有通知";p.emptyInbox.run();ok(p.hint.name.equals("还没有通知|刷新"),"confirmed official empty");
 p.waitData();p.items.add("private");p.forgetAlerts();ok(p.items.isEmpty()&&p.hint instanceof BrandLoading,"account clear");
 p.refreshing=true;p.waitData();ok(p.hint instanceof BrandLoading,"empty pull shows brand");
 System.out.println("OK 10 actual notification lifecycle scenarios and native entry/guard contracts");}
}`;
const tmp=fs.mkdtempSync(path.join(os.tmpdir(),'batared-notice-'));
try{const f=path.join(tmp,'NativeApp.java');fs.writeFileSync(f,src);cp.execFileSync('javac',['-encoding','UTF-8','-d',tmp,f],{stdio:'inherit'});cp.execFileSync('java',['-cp',tmp,'NativeApp'],{stdio:'inherit'});}
finally{fs.rmSync(tmp,{recursive:true,force:true});}
