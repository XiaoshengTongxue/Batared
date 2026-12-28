
const fs=require('fs'),assert=require('assert'),os=require('os'),path=require('path'),cp=require('child_process');
const app=fs.readFileSync(path.join(__dirname,'../app/src/main/java/com/codex/xhsweb/NativeApp.java'),'utf8');
const source=fs.readFileSync(path.join(__dirname,'../app/src/main/java/com/codex/xhsweb/OfficialSource.java'),'utf8');
// Compile the actual Java methods from the Android page, replacing only platform/UI
// dependencies with a tiny deterministic event queue. Exercising production lifecycle
// bodies catches mid-drag completion, delayed dispatch, callback coalescing and stale timers.
function body(name){
  const start=app.indexOf(name);assert(start>=0,name);const brace=app.indexOf('{',start);
  let depth=0;
  for(let i=brace;i<app.length;i++){
    if(app[i]==='{')depth++;
    if(app[i]==='}')depth--;
    if(i>brace&&depth===0)return app.slice(start,i+1);
  }
  throw Error(name);
}
const methods=['void pullEnd(MotionEvent e)','void beginPull()','void cancelGesture()','void resetPull()','void drainQueuedPull()','void scheduleFreshRows(long delay)','void finishPull(){','void finishPull(String result)','void pullFailed(String reason)','void requestFreshMore()'].map(body).join('\n');
const startAgain=body('final Runnable startAgain=()->')+';';
const java='import java.util.*; import java.util.function.*;\npublic class RefreshHarness {\n'
 + 'static class MotionEvent {static final int ACTION_UP=1,ACTION_CANCEL=3;final int action;final float amount;MotionEvent(int a,float n){action=a;amount=n;}int getActionMasked(){return action;}}\n'
 + 'static class Box {float alpha;float translation;String text="";Box animate(){return this;}Box translationY(float x){translation=x;return this;}Box setDuration(int n){return this;}Box setInterpolator(Object o){return this;}void start(){}void cancel(){}Box alpha(float x){alpha=x;return this;}void setAlpha(float x){alpha=x;}void setTranslationY(float x){translation=x;}void setText(String x){text=x;}void bringToFront(){}}\n'
 + 'static class Queue {LinkedHashMap<Runnable,Long> work=new LinkedHashMap<>();void removeCallbacks(Runnable r){work.remove(r);}void postDelayed(Runnable r,long t){work.put(r,t);}void run(Runnable r){Runnable saved=work.keySet().stream().filter(x->x==r).findFirst().orElse(null);if(saved!=null){work.remove(saved);saved.run();}} }\n'
 + 'static class SystemClock {static long elapsedRealtime(){return 100;}} static class AppLog {static void i(String a,String b){} } static class Haptics {static final int TAP=0;static void play(Object a,int t){}}\n'
 + 'final Object a=new Object(),EASE=new Object(); final Queue main=new Queue(); final Box list=new Box(),pullHint=new Box(); final Runnable timeout=()->{},fillFiltered=()->{}; final Set<String> pullBefore=new HashSet<>(),suppressedRefreshKeys=new HashSet<>();final LinkedHashSet<String> homeSeenKeys=new LinkedHashSet<>();final Map<String,Object> records=new LinkedHashMap<>();final List<Object> items=new ArrayList<>();final String key="home",kind="feed"; RefreshHarness current=this;boolean refreshing,queuedPull,pullCandidate,pullActive,pinching,closed,official,background,blocked,gestureCanceled,freshMoreScheduled,loadingMore,continueAfterRestore,replace,complete;float pullTravel;int pullRound,pullMore,loads,nextCalls;long pullAt,lastMore;boolean prepared;int preparedReads;boolean takeRefreshBatch(){if(!prepared)return false;preparedReads++;return true;}void reload(){loads++;}int dp(int v){return v;}void bottom(boolean b){}void removeHint(){}void pullMove(MotionEvent e){pullTravel=e.amount;} final Source source=new Source();class Source{void action(String op,String arg,Consumer<Boolean> cb){nextCalls++;cb.accept(true);}}'
 + 'final Runnable searchForFreshRows=this::requestFreshMore;\n'+startAgain+'\n'+methods
 + '\n void check(boolean b,String s){if(!b)throw new AssertionError(s);}'
 + 'void up(float n){pullCandidate=pullActive=true;pullEnd(new MotionEvent(MotionEvent.ACTION_UP,n));}'
 + 'void test(){records.put("n1",new Object()); homeSeenKeys.add("oldSeen");'
 + 'up(70);check(loads==1&&refreshing&&pullBefore.contains("oldSeen"),"first explicitly starts one request and remembers seen IDs");'
 + 'up(70);check(loads==1&&queuedPull,"double pull coalesces");'
 + 'pullCandidate=pullActive=true;pullTravel=45;finishPull("received");check(pullCandidate&&pullActive&&!refreshing&&queuedPull,"completion during another drag preserves active touch");'
 + 'main.run(startAgain);check(loads==1,"do not start queued while dragging");'
 + 'pullEnd(new MotionEvent(MotionEvent.ACTION_UP,65));check(loads==2&&refreshing&&!queuedPull,"release starts precisely one follow-up");'
 + 'up(70);finishPull("received");main.run(startAgain);check(loads==3&&refreshing,"queued follow-up starts after previous completes");'
 + 'scheduleFreshRows(400);scheduleFreshRows(400);check(freshMoreScheduled,"identical sample queues just one next page");main.run(searchForFreshRows);check(nextCalls==1&&freshMoreScheduled,"one actual next-page action");'
 + 'pullFailed("no new");check(!refreshing&&complete&&records.containsKey("n1"),"no-result does not erase stored cards");'
 + 'main.run(searchForFreshRows);check(nextCalls==1,"no post-failure pagination");'
 + 'up(70);up(70);resetPull();main.run(startAgain);check(loads==4&&!refreshing&&!queuedPull,"page exit cancels queue");'
 + 'prepared=true;up(70);check(preparedReads==1&&loads==4&&refreshing&&records.containsKey("n1"),"durable prepared batch fast path does not reload or clear the old cards");'
 + 'up(70);check(preparedReads==1&&queuedPull,"double refresh while staged disk read pending coalesces");'
 + 'pullFailed("staged read unavailable");prepared=false;resetPull();check(records.containsKey("n1"),"failed or unavailable prepared batch preserves previous content");'
 + 'System.out.println("PASS actual Java pull methods: 4 starts, double gesture queued, response during drag, next-page action, failure preserve, exit cancellation, staged read fast path and failure preservation");}'
 + 'public static void main(String[] a){new RefreshHarness().test();}}';
const testRoot=path.resolve(__dirname,'../app/build');fs.mkdirSync(testRoot,{recursive:true});const temp=fs.mkdtempSync(path.join(testRoot,'batared-pull-test-'));
try{
  fs.writeFileSync(path.join(temp,'RefreshHarness.java'),java);
  const jdk=process.env.JAVA_HOME||'D:/dev-tools/jdk-17.0.2';
  cp.execFileSync(path.join(jdk,'bin','javac.exe'),['-encoding','UTF-8','RefreshHarness.java'],{cwd:temp,stdio:'inherit'});
  cp.execFileSync(path.join(jdk,'bin','java.exe'),['-cp',temp,'RefreshHarness'],{cwd:temp,stdio:'inherit'});
}finally{if(path.dirname(path.resolve(temp))!==testRoot)throw Error('unexpected test path');fs.rmSync(temp,{recursive:true,force:true});}
assert.match(source,/setCacheMode\(WebSettings.LOAD_NO_CACHE\)/);
assert.match(source,/origin==previousOrigin/);
assert.match(source,/if\(doc!=document\|\|disposed\)return/);
assert.match(app,/if\(fresh.length\(\)==0\)\{[\s\S]*?if\(pullMore==0\)scheduleFreshRows\(400\);\s*return;/);
assert.match(app,/suppressedRefreshKeys.addAll\(pullBefore\);[^\n]*rows=fresh/);
assert.match(app,/homeSeenKeys.size\(\)>900/);
assert.match(app,/DiffUtil.calculateDiff/);
assert.match(app,/nextLoading\|\|nextHeld/);
assert.match(app,/if\(refreshing\|\|rows.length\(\)==0\)return/);
console.log('PASS source navigation/cache and genuine feed result acceptance, staged isolation, stable list update guards');
