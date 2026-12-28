const fs=require('node:fs'),p=require('node:path'),a=require('node:assert/strict'),os=require('node:os'),cp=require('node:child_process');
const root=p.resolve(__dirname,'..'),j=p.join(root,'app/src/main/java/com/codex/xhsweb');
const read=n=>fs.readFileSync(p.join(j,n+'.java'),'utf8').replace(/\r\n/g,'\n'),src=read('NativeApp');
const marker='void stepNotice(int delta){';const i=src.indexOf(marker);a(i>=0);
const method=src.slice(i,src.indexOf('\n        }',i)+10);
const java=`import java.util.*;public class NoticeSwitchTest{
 String[] category={"A","B","C"};boolean closed,official,background;Page current;
 class View{int n;Page page;View(int n,Page page){this.n=n;this.page=page;}boolean isSelected(){return category[n].equals(page.section);}void performClick(){page.section=category[n];page.clicks++;}}
 class Strip{Page page;int count=3;Strip(Page p){page=p;}int getChildCount(){return count;}View getChildAt(int n){return new View(n,page);}}
 class Page{String section="A",kind="alert";int clicks;Strip options=new Strip(this);${method}}
 static void ck(boolean x){if(!x)throw new AssertionError();}
 void run(){Page target=current=new Page();target.stepNotice(-1);ck(target.clicks==0);
 target.stepNotice(1);ck(target.section.equals("B")&&target.clicks==1);target.stepNotice(1);target.stepNotice(1);ck(target.section.equals("C")&&target.clicks==2);
 target.stepNotice(-1);ck(target.section.equals("B"));official=true;target.stepNotice(-1);official=false;background=true;target.stepNotice(1);background=false;closed=true;target.stepNotice(-1);closed=false;
 current=new Page();target.stepNotice(-1);current=target;target.options.count=0;target.stepNotice(-1);ck(target.clicks==3);System.out.println("PASS bounds, correct button, stale page/gates, unmounted strip");}public static void main(String[] args){new NoticeSwitchTest().run();}}`;
const tmp=fs.mkdtempSync(p.join(os.tmpdir(),'notice-tab-'));try{fs.writeFileSync(p.join(tmp,'NoticeSwitchTest.java'),java);cp.execFileSync('javac',['-encoding','UTF-8','NoticeSwitchTest.java'],{cwd:tmp,stdio:'inherit'});cp.execFileSync('java',['-cp',tmp,'NoticeSwitchTest'],{cwd:tmp,stdio:'inherit'});}finally{fs.rmSync(tmp,{recursive:true,force:true});}
a(src.includes('noticeSwipe=new NoticeSwipeSurface(a,()->stepNotice(-1),()->stepNotice(1))'));
a(read('NativeStage').includes('!app.current.noticeSwipe.containsScreenPoint(e.getRawX(),e.getRawY())'));
a(src.includes('if(blocked&&!channelsPage()&&!kind.equals("alert"))'));
const s=fs.readFileSync(p.join(root,'app/src/main/res/values/strings.xml'),'utf8');
a(/name="app_intro">[^<]*官方接口[^<]*网站会话/.test(s));a(/name="agreement_text">[^<]*官方网页会话/.test(s));
console.log('PASS native entry/gesture wiring and scoped settings wording');
