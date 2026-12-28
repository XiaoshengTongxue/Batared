// Verify the compiler input/output before the unchanged protection build.
// Run with pinned TypeScript and jsdom/acorn (the existing test environment).
const fs=require('fs'),path=require('path'),assert=require('assert/strict');
const {JSDOM}=require('jsdom'),acorn=require('acorn'),transpile=require('./transpile-legacy.cjs');
const source=fs.readFileSync(path.join(__dirname,'official-data.source.js'),'utf8');
const lower=transpile(source);
assert.throws(()=>acorn.parse(source,{ecmaVersion:2019}),SyntaxError);
acorn.parse(lower,{ecmaVersion:2017});
assert(!source.includes('.flatMap(')&&!source.includes('.toggleAttribute('));
const card=k=>'<section class="note-item"><a class="cover" href="/explore/'+k+'"><img src="https://example.com/'+k+'.jpg"></a><div class="title">'+k+'</div></section>';
function context(js,route,html) {
 const w=new JSDOM(html,{url:'https://www.xiaohongshu.com'+route,runScripts:'outside-only'}).window;
 w.HTMLElement.prototype.getClientRects=function(){return this.closest('[hidden]')?[]:[{}];};
 w.HTMLElement.prototype.scrollIntoView=w.scrollTo=()=>{};
 // Deliberately remove APIs introduced after the syntax target, without changing app semantics.
 w.Array.prototype.flatMap=undefined;
 w.Array.prototype.at=undefined;
 w.String.prototype.replaceAll=undefined;
 w.Object.fromEntries=undefined;
 w.Element.prototype.toggleAttribute=undefined;
 Object.defineProperty(w.document,'readyState',{value:'complete'});
 w.eval(js);
 assert(w.__brData);
 return [w,w.document,w.__brData];
}
function exercise(route,html,fn){
 let modern=context(source,route,html),legacy=context(lower,route,html);
 try {
  let a=fn(...modern),b=fn(...legacy);
  assert.deepEqual(JSON.parse(JSON.stringify(b)),JSON.parse(JSON.stringify(a)),route);
 } finally {modern[0].close();legacy[0].close();}
}
function fetch(api,type){return api.get(type,true);}
exercise('/explore','<div class="feeds-container" id="list">'+card('one')+card('two')+'</div>',(w,d,a)=>{
 const first=fetch(a,'feed');assert.equal(first.rows.length,2);
 d.querySelector('#list').insertAdjacentHTML('beforeend',card('three'));
 const next=fetch(a,'feed');assert.equal(next.rows.length,3);return [first,next];
});
exercise('/user/profile/123','<div class="user-page"><div class="reds-tab-item active">笔记</div><div class="reds-tab-item">收藏 32</div><div class="feeds-container" id="list">'+card('post')+'</div></div>',(w,d,a)=>{
 const tabs=d.querySelectorAll('.reds-tab-item');
 tabs.forEach(el=>el.onclick=()=>{d.querySelector('.reds-tab-item.active').classList.remove('active');el.classList.add('active')});
 const initial=fetch(a,'profile');assert.equal(initial.rows[0].title,'post');
 assert(a.act('profile','收藏'));
 const pending=fetch(a,'profile');assert(pending.pending);assert.equal(pending.rows.length,0);
 d.querySelector('#list').innerHTML=card('collected');const next=fetch(a,'profile');assert.equal(next.rows[0].title,'collected');
 return [initial,pending,next];
});
const notification=name=>'<div class="notification-item"><div class="avatar"></div><span class="name">'+name+'</span></div>';
exercise('/notification','<div class="notification-page"><div class="reds-tab-item active">评论和@</div><div class="reds-tab-item">新增关注</div><div class="reds-tab-item">赞和收藏 99+</div><div id="list">'+notification('old')+'</div></div>',(w,d,a)=>{
 const tabs=d.querySelectorAll('.reds-tab-item');
 tabs.forEach(el=>el.onclick=()=>{d.querySelector('.reds-tab-item.active').classList.remove('active');el.classList.add('active')});
 const initial=fetch(a,'alert');assert(a.act('alert','赞和收藏'));const pending=fetch(a,'alert');assert(pending.pending);
 d.querySelector('#list').innerHTML=notification('new');const next=fetch(a,'alert');assert.equal(next.rows[0].name,'new');return [initial,pending,next];
});
for(const gate of ['login-modal','captcha-container','verify-container']){
 exercise('/explore','<div class="feeds-container">'+card('one')+'</div><div class="'+gate+'">gate</div>',(w,d,a)=>{
  const out=fetch(a,'feed');assert(out.blocked);if(gate!=='login-modal')assert(out.verify);return out;
 });
}
exercise('/chat','<div class="xhs-im-conv-list__empty">暂无消息</div>',(w,d,a)=>{
 a.inbox=true;a.official=true;return [a.chatControl('back'),fetch(a,'chat')];
});
exercise('/explore','<div class="feeds-container">'+card('one')+'</div>',(w,d,a)=>{
 a.official=true;a.dark=true;a.silence();assert(d.documentElement.hasAttribute('dark'));
 a.dark=false;a.silence();assert(!d.documentElement.hasAttribute('dark'));
 return [fetch(a,'feed'),d.documentElement.hasAttribute('dark')];
});
console.log('PASS exact ES2017 parse, modern/legacy snapshots and dynamic actions agree (feed, profile, alerts, login/verify, chat, theme without new APIs)');
