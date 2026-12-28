const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict'),{JSDOM}=require('jsdom');
const dir=path.join(__dirname,'../app/src/main/java/com/codex/xhsweb');
const read=n=>fs.readFileSync(path.join(dir,n+'.java'),'utf8').replace(/\r\n/g,'\n');
const native=read('NativeApp'),official=read('OfficialSource'),loader=read('BrandLoading');
const probe=JSON.parse(read('InboxFirstFrame').match(/static final String PROBE=("(?:\\.|[^"\\])*");/)[1]);
function fixture(body,opts={}){
 const win=new JSDOM(body,{url:'https://www.xiaohongshu.com/'+(opts.path||'chat'),runScripts:'outside-only'}).window;
 win.HTMLElement.prototype.getClientRects=function(){return this.closest('[hidden]')?[]:[1]};
 win.HTMLElement.prototype.getBoundingClientRect=function(){return this.closest('[hidden]')?{width:0,height:0}:{width:100,height:30}};
 if(opts.full)win.__brData={fullSite:true};
 return {win,ready:()=>win.eval(probe)};
}
const cases=[
 ['<nav class="bottom-menu">消息</nav>',false],['<main>消息</main>',false],
 ['<main><div hidden class="xhs-im-conv-item">未显示</div></main>',false],
 ['<div class="xhs-im-conv-list__empty">没有消息</div>',true],
 ['<div class="xhs-im-conv-item"></div><nav class="bottom-nav">导航</nav>',true],
 ['<main><div role="listitem"><span>系统通知</span></div></main>',true],
 ['<div class="xhs-im-chat-window">会话</div>',true],
 ['<div class="verify-container">验证</div>',true,{path:'verify'}],
 ['<div class="login-container">登录</div>',true,{path:'login'}],
 ['<div class="xhs-im-chat-window">会话</div>',false,{full:true}],
 ['<main><li>笔记</li></main>',false,{path:'explore'}]];
for(const [html,expect,opts] of cases){
 const f=fixture(html,opts);assert.equal(f.ready(),expect,html);
 if(expect&&html.includes('bottom-nav'))assert.equal(f.win.getComputedStyle(f.win.document.querySelector('.bottom-nav')).display,'none');
 f.win.close();
}
const j=fixture('<div id="app"><nav class="bottom-nav">消息</nav></div>');
assert.equal(j.ready(),false);j.win.document.getElementById('app').insertAdjacentHTML('beforeend','<div class="xhs-im-conv-item"></div>');
assert.equal(j.ready(),true);assert.equal(j.ready(),true);assert.equal(j.win.document.querySelectorAll('#__br_inbox_early').length,1);j.win.close();
// Guards at the actual Android navigation boundaries; the JVM cache test executes its IO separately.
assert(native.includes('hint=new BrandLoading(a,paper,accent,muted,'));
assert(!native.includes('new View(a);block.setBackground('));assert(!native.includes('postDelayed(showLoadingLabel'));
assert(loader.includes('areAnimatorsEnabled()')&&loader.includes('!isShown()')&&loader.includes('onDetachedFromWindow(){stop()'));
assert(native.includes('inbox().navigate(ORIGIN+"/chat");'));assert(native.includes('keys.contains("chat")&&!mineCache.owner().isEmpty()'));
assert(native.includes('source.present(true);')&&native.includes('if(!source.inboxPainted())chatProgress();'));
assert(official.includes('final String PROBE')===false&&official.includes('String check=InboxFirstFrame.PROBE;'));
assert(official.includes('paintedInbox==document')&&official.includes('doc!=document||fullSite')&&official.includes('postVisualStateCallback'));
assert(native.includes('if(from.minePreview){a.showToast(')&&native.includes('if(login){loginTicket++;mineCache.clear();}'));
assert(native.includes('if(closed||background||official||current!=this||epoch!=ticket||blocked||complete'));
assert(native.includes('!scope.equals(mineCache.owner())||!scope.equals(profileScope(accountUrl))'));
assert(native.includes('slot.equals(AccountStore.getAppliedId(a))')&&native.includes('void clearCaches(){\n        clearPrivatePages();'));
console.log('OK 12 live DOM first-frame fixtures plus native cold/warm, visual state, profile scope and loader lifecycle guards');
