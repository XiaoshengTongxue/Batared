// Actual page methods under a deterministic scheduler. No server calls or user data.
const assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path'),os=require('node:os'),cp=require('node:child_process');
const {JSDOM}=require('jsdom');
const base=path.resolve(__dirname,'../app/src/main/java/com/codex/xhsweb');
const read=n=>fs.readFileSync(path.join(base,n+'.java'),'utf8').replace(/\r\n/g,'\n');
const app=read('NativeApp');
function method(name){let a=app.indexOf(name),i=app.indexOf('{',a)+1,q=1;assert(a>=0,name);for(;q;i++){if(app[i]==='{')q++;if(app[i]==='}')q--;}return app.slice(a,i);}
const java=`import java.util.*;import java.util.function.Consumer;
public class MoreHarness{
static class SystemClock{static long now=10000;static long elapsedRealtime(){return now;}}
static class Row{String optString(String k){return "sample";}}
static class JSONObject extends Row{}
static class Footer{boolean visible;boolean requested(){return visible;}void setPending(Object list,boolean b){visible=b;}}
static class Clock{Runnable timer;void postDelayed(Runnable r,int n){timer=r;}}
static class Source{boolean right=true;int n;Consumer<Boolean> delivery;boolean matches(String url){return right;}void action(String op,String k,Consumer<Boolean> c){n++;delivery=c;}}
final Footer pageFooter=new Footer();final Source source=new Source();final Clock main=new Clock();final List<JSONObject> items=new ArrayList<>();
final String kind="feed",url="/explore";final Object list=new Object();MoreHarness current=this;
int epoch=1,moreTicket;boolean complete=true,refreshing,moreEnd,loadingMore,blocked,closed,background,official,grid=true,continueAfterRestore;long lastMore;Set<String> oldListKeys;
void connect(MoreHarness p,boolean force){epoch++;}
${method('void more()')}${method('void requestMore()')}${method('void finishMore()')}
static void ok(boolean v,String s){if(!v)throw new AssertionError(s);}
public static void main(String[] args){MoreHarness p=new MoreHarness();p.items.add(new JSONObject());
p.more();ok(p.source.n==1&&p.loadingMore&&!p.pageFooter.visible,"sent, wait for acceptance");p.more();ok(p.source.n==1,"no repeat");
p.source.delivery.accept(true);ok(p.pageFooter.visible,"visible on accepted official pagination");
Runnable timer=p.main.timer;p.finishMore();ok(!p.pageFooter.visible&&!p.loadingMore,"hide on real rows");
p.more();ok(p.source.n==1,"cooldown");
SystemClock.now+=7000;p.more();Consumer<Boolean> late=p.source.delivery;p.finishMore();late.accept(true);ok(!p.pageFooter.visible,"old callback after navigation");
SystemClock.now+=7000;p.more();p.source.delivery.accept(true);timer.run();ok(p.loadingMore&&p.pageFooter.visible,"previous timeout cannot cancel new request");
p.main.timer.run();ok(!p.pageFooter.visible&&!p.loadingMore,"hard upper bound");
SystemClock.now+=7000;p.more();p.source.delivery.accept(false);ok(!p.pageFooter.visible&&!p.loadingMore,"not accepted -> not visible");
SystemClock.now+=7000;int n=p.source.n;p.moreEnd=true;p.more();p.moreEnd=false;p.refreshing=true;p.more();p.refreshing=false;p.blocked=true;p.more();
p.blocked=false;p.background=true;p.more();p.background=false;p.official=true;p.more();p.official=false;p.closed=true;p.more();
ok(n==p.source.n,"end, pull, gate and lifecycle block duplicate fetch");
p.closed=false;p.source.right=false;p.more();ok(p.continueAfterRestore&&!p.pageFooter.visible&&p.source.n==n,"restore before actual page request");
p.items.clear();p.requestMore();p.source.delivery.accept(true);ok(!p.pageFooter.visible,"no footer over empty state");
System.out.println("OK pagination dispatch / completion / timeout / stale callback / navigation");}}
`;
const temp=fs.mkdtempSync(path.join(os.tmpdir(),'batared-more-'));try{const f=path.join(temp,'MoreHarness.java');fs.writeFileSync(f,java);cp.execFileSync('javac',['-encoding','UTF-8','-d',temp,f],{stdio:'inherit'});cp.execFileSync('java',['-cp',temp,'MoreHarness'],{stdio:'inherit'});}finally{fs.rmSync(temp,{recursive:true,force:true});}
const script=fs.readFileSync(path.join(__dirname,'official-data.source.js'),'utf8');
function sample(content){const w=new JSDOM('<main class="feeds-container">'+content+'</main>',{url:'https://www.xiaohongshu.com/explore',runScripts:'outside-only'}).window;
 w.HTMLElement.prototype.getClientRects=function(){return this.closest('[hidden]')?[]:[{}];};w.eval(script);let x=w.__brData.get('feed',true);w.close();return x.pageEnd===true;}
assert(sample('<div class="end-text">没有更多了</div>'));
assert(!sample('<section class="note-item"><div class="end-text">没有更多了</div></section>'));
assert(!sample('<span>到底了</span>'));assert(!sample('<div class="no-more">正在加载</div>'));
assert(!sample('<div class="no-more" style="display:none">到底了</div>'));
for(const sig of ['void applyColumns()','void animateGrid(Map<String,Rect> old,int version)'])assert(method(sig).includes('if(!(child instanceof Row))continue;'));
assert(!app.includes('(Row)list.getChildViewHolder('));
assert(read('NativeReader').includes('if(!(holder instanceof NativeApp.Row))continue;'));
assert(!read('NativeReader').includes('(NativeApp.Row)previous.list.getChildViewHolder('));
const footer=read('PagingFooter');assert(footer.includes('setFullSpan(true)')&&footer.includes('isComputingLayout()')&&footer.includes('token!=revision'));
assert(app.includes('new ConcatAdapter(adapter,pageFooter)')&&app.includes('if(records.size()>oldCount&&loadingMore)finishMore()'));
assert(app.includes('moreEnd=d.optBoolean("pageEnd")')&&method('void accept(JSONObject d)').includes('d.optBoolean("adapterError")')&&method('void accept(JSONObject d)').includes('sourceProblem('));
assert(method('void sourceProblem(String reason,int code)').includes('finishMore();')&&method('void gate(boolean verify)').includes('finishMore();'));
assert(read('BrandLoading').includes('ValueAnimator.areAnimatorsEnabled()'));
console.log('OK end-marker fixtures and Android footer wiring');
