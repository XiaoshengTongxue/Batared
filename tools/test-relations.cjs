const {JSDOM}=require('jsdom'),assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path');
const w=new JSDOM('<main id="userPageContainer"><div class="user-info"><div class="user-interactions"><button id="f">25 关注</button><button id="g">1345 粉丝</button><span>9783 获赞与收藏</span></div><div class="user-name">Test user</div></div><div class="feeds-container"><a href="/user/profile/not-list"><img src="https://example.org/other.png"></a></div></main><div role="dialog" hidden id="sheet"><div class="tab-bar"><button role="tab" aria-selected="true" id="t1">关注</button><button role="tab" aria-selected="false" id="t2">粉丝</button><button aria-label="关闭" id="close">×</button></div><input placeholder="搜索已关注的人"><div class="user-list" id="list"></div></div>',{url:'https://www.xiaohongshu.com/user/profile/test',runScripts:'outside-only'}).window;
w.HTMLElement.prototype.getClientRects=function(){return this.closest('[hidden]')?[]:[{}]};
w.HTMLElement.prototype.scrollIntoView=w.scrollTo=()=>{};
w.getComputedStyle=n=>({visibility:n.closest('[hidden]')?'hidden':'visible',display:n.closest('[hidden]')?'none':'block',overflowY:n.style.overflowY,backgroundImage:'none'});
w.eval(fs.readFileSync(process.env.BATARED_RELATION_ADAPTER||path.join(__dirname,'official-data.source.js'),'utf8'));
const d=w.document,api=w.__brData,rows=()=>JSON.parse(JSON.stringify(api.get('relations',true))),open=name=>api.act('relation',JSON.stringify({path:'/user/profile/test',name}));
const person=(id,name,status)=>'<div class="user-list-item"><a href="/user/profile/'+id+'"><img src="https://example.org/'+id+'.jpg"><span class="nickname">'+name+'</span></a><span class="desc">介绍</span><button>'+status+'</button></div>';
function tab(fans){d.querySelector('#t1').setAttribute('aria-selected',String(!fans));d.querySelector('#t2').setAttribute('aria-selected',String(fans));d.querySelector('#list').innerHTML=fans?person('b','粉丝乙','回关'):person('a','关注甲','已关注')+person('c','关注丙','互相关注');}
for(const [id,fans] of [['f',false],['g',true],['t1',false],['t2',true]])d.getElementById(id).onclick=()=>{d.querySelector('#sheet').hidden=false;tab(fans);};
d.querySelector('#close').onclick=()=>d.querySelector('#sheet').hidden=true;
const profileData=api.get('profile',true).person;
assert.equal(profileData.followingCount,'25');assert.equal(profileData.fansCount,'1345');assert.equal(profileData.receivedCount,'9783');
assert(rows().pending);assert(!open('获赞与收藏'));
assert(open('关注'));let a=rows();assert(!a.pending);assert.equal(a.relation,'关注');assert.deepEqual(a.rows.map(x=>x.name),['关注甲','关注丙']);assert.equal(a.rows[0].info,'介绍');assert.equal(a.rows[1].status,'互相关注');
assert(api.act('relationTab','粉丝'));a=rows();assert.equal(a.relation,'粉丝');assert.equal(a.rows[0].name,'粉丝乙');assert.equal(a.rows[0].status,'回关');assert.equal(a.rows[0].url,'https://www.xiaohongshu.com/user/profile/b');
assert(api.act('relationTab','关注'));assert.equal(rows().rows.length,2);
assert(api.act('relationClose',''));assert(d.querySelector('#sheet').hidden);assert(rows().pending);
assert(open('粉丝'));assert.equal(rows().rows[0].name,'粉丝乙');
// Use the genuine app entry points; verify 1345 users without O(N) parsing on
// every idle poll by measuring relation row style/visibility inspections.
let reads=0,style=w.getComputedStyle;w.getComputedStyle=n=>{if(n.matches('.user-list-item'))reads++;return style(n)};
d.querySelector('#list').innerHTML=Array.from({length:1345},(_,i)=>person('fan'+i,'粉丝'+i,'回关')).join('');
assert(api.act('relationMore','粉丝'));
const seen=new Set(),started=Date.now();
let part=rows(),pages=0;
for(;;){
  assert(part.rows.length<=48);
  for(const r of part.rows)seen.add(r.key);
  const old=reads;
  for(let j=0;j<5;j++)rows();
  assert.equal(reads,old,'idle polls must not re-read row styles');
  pages++;if(!part.buffered)break;
  assert(api.act('relationMore','粉丝'));part=rows();assert(pages<35);
}
assert.equal(seen.size,1345,'large lists must not stop at 500');
assert(reads<1345*3,'rows parsed only once; no full-list rescans');
assert(!rows().buffered);
console.log('PASS 1345 users in '+pages+' bounded pages, '+(Date.now()-started)+'ms; row style reads '+reads);
// Mark a tab active before its asynchronous rows update: stale rows must
// not be accepted, even after the previous timeout threshold.
d.getElementById('t1').onclick=()=>{
  d.getElementById('t1').setAttribute('aria-selected','true');
  d.getElementById('t2').setAttribute('aria-selected','false');
};
assert(api.act('relationTab','关注'));assert(rows().pending);assert(!rows().rows.length);
d.querySelector('#list').innerHTML=person('fresh','新关注','已关注');
assert(!rows().pending);assert.equal(rows().rows[0].name,'新关注');
// Test the actual scroll operation on a lazily hydrated virtual list.
assert(api.act('relationClose',''));assert(open('粉丝'));
const list=d.querySelector('#list');list.classList.add('virtual-list');list.style.overflowY='auto';
Object.defineProperties(list,{clientHeight:{value:400},scrollHeight:{value:1900}});
list.innerHTML=person('first','第一批','回关');
let advanced=0;list.addEventListener('scroll',()=>{advanced++;list.innerHTML=person('next','第二批','回关');});
assert.equal(rows().rows[0].name,'第一批');assert(api.act('relationMore','粉丝'));
assert(advanced>0);assert.equal(rows().rows[0].name,'第二批');
// A genuinely empty UI placeholder can be superseded by late server rows.
assert(api.act('relationClose',''));assert(open('粉丝'));
list.innerHTML='<div class="empty-state">暂无粉丝</div>';
assert(rows().end);assert.equal(rows().rows.length,0);
list.innerHTML=person('late','迟到数据','回关');
assert.equal(rows().rows[0].name,'迟到数据');
d.body.insertAdjacentHTML('beforeend','<div class="login-modal">登录</div>');assert(!api.act('relationTab','关注'));assert(rows().blocked);
w.close();console.log('PASS relation sheet: counts, rows/status, tabs, close, login guard, no unrelated feed rows');

const java=name=>fs.readFileSync(path.join(__dirname,'../app/src/main/java/com/codex/xhsweb',name+'.java'),'utf8');
assert.match(java('ShellHeader'),/round\(filtered\?ThemeColor.softColor\(accent,dark\):Color.TRANSPARENT,18\)/);
assert.match(java('NativeApp'),/statistic\(counts,"获赞与收藏",liked,null\)/);
assert.match(java('NativeApp'),/new NativeRelations\(NativeApp.this,this,name\).show\(\)/);
assert.match(java('NativeRelations'),/new Dialog\(a\)/);
assert.match(java('NativeRelations'),/source.bind\("relations",this::receive\)/);
assert.doesNotMatch(java('NativeRelations'),/app.present\(/);
assert.match(java('NativeRelations'),/notifyItemRangeInserted/);
assert.match(java('NativeRelations'),/setHasStableIds\(true\)/);
assert.match(java('NativeRelations'),/onViewRecycled/);
console.log('PASS native relationship entry, uniform statistics and neutral All filter');
