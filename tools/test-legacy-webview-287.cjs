const assert=require('node:assert/strict');
const fs=require('node:fs'),path=require('node:path');
const {JSDOM}=require('jsdom');
const acorn=require('acorn');
const original=fs.readFileSync(path.join(__dirname,'official-data.source.js'),'utf8');
const code=fs.readFileSync(path.join(__dirname,'../app/src/main/assets/compat-feed.js'),'utf8');
assert.throws(()=>acorn.parse(original,{ecmaVersion:2019}),SyntaxError);
acorn.parse(code,{ecmaVersion:5});
const card=(id,extra='',inside='')=>'<section class="note-item" '+extra+'><a class="cover" href="/explore/'+id+'?xsec_token=fixture"><img src="https://cdn.example/'+id+'.jpg"></a><div class="title">note '+id+'</div><div class="author"><a href="/user/profile/user_'+id+'"><span class="name">person '+id+'</span></a></div><div class="like-wrapper"><span class="count">23</span></div>'+inside+'</section>';
function fixture(html,pathname='/explore',hook) {
 const w=new JSDOM(html,{url:'https://www.xiaohongshu.com'+pathname,runScripts:'outside-only'}).window;
 Object.defineProperty(w.HTMLElement.prototype,'getClientRects',{value:function(){return this.closest('[hidden]')?[]:[{width:200,height:300}];}});
 if(hook)hook(w);
 w.eval(code);
 return w;
}
{
 const w=fixture('<div class="feeds-container">'+card('one')+card('one')+card('two','aria-hidden="true"')+card('three','style="opacity:0"')+'<div class="note-detail-mask">'+card('four')+'</div><div class="recommend-container">'+card('five')+'</div>'+card('six','', '<div class="play-icon">video</div>')+'</div>'+card('outside'));
 const a=w.__brData,d=a.get('feed',true);
 assert.equal(a.compatVersion,1);assert.deepEqual(Array.from(d.rows,r=>r.key),['/explore/one','/explore/six']);
 assert.equal(d.rows[0].url,'https://www.xiaohongshu.com/explore/one?xsec_token=fixture');
 assert.equal(d.rows[0].title,'note one');assert.equal(d.rows[0].likes,'23');assert.equal(d.rows[1].video,true);
 assert.equal(d.rows[0].profile,'https://www.xiaohongshu.com/user/profile/user_one');
 assert.equal(a.get('feed',false),null);assert.equal(a.act('read',''),false);assert.equal(a.act('login',''),false);
 assert.equal(a.act('follow',''),false);assert.equal(a.act('send',''),false);
 assert.equal(a.get('profile',true).adapterError,true);assert.equal(a.get('note',true).unavailable,true);assert.equal(a.get('feed',true).rows.length,2);
 w.close();
}
for(const markup of ['<div class="login-modal">Login</div>','<div class="verify-container">Verify</div>','<div class="captcha-container">Verify</div>']) {
 const w=fixture('<div class="feeds-container">'+card('one')+'</div>'+markup);
 const a=w.__brData,d=a.get('feed',true);
 assert.equal(d.blocked,true);assert.equal(d.rows.length,0);assert.equal(a.act('more','feed'),false);
 assert.equal(a.get('profile',true).blocked,true);w.close();
}
{
 const w=fixture('<div class="feeds-container">'+card('one')+'</div><div class="login-modal" hidden>Not a gate</div>');
 assert.equal(w.__brData.get('feed',true).rows.length,1);w.close();
}
for(const path of ['/login','/captcha','/verify']){
 const w=fixture('<div class="feeds-container">'+card('one')+'</div>',path);
 const d=w.__brData.get('feed',true);assert.equal(d.blocked,true);assert.equal(d.rows.length,0);w.close();
}
{
 const w=fixture('<div class="feeds-container">'+card('one')+'</div>','/notification');
 assert.equal(w.__brData.get('feed',true).adapterError,true);assert.equal(w.__brData.act('more','feed'),false);w.close();
}
{
 const w=fixture('<div class="feeds-container"><section class="note-item"><a href="https://other.example/explore/abc"><img src="https://cdn.example/a.jpg"></a></section></div>');
 assert.equal(w.__brData.get('feed',true).rows.length,0);assert.equal(w.__brData.act('more','feed'),false);w.close();
}
{
 const w=fixture('<div class="feeds-container">'+card('one')+'</div>','/explore',w=>{w.__brData={sentinel:true}});
 assert.equal(w.__brData.sentinel,true);assert.equal(w.__brData.compatVersion,undefined);w.close();
}
{
 const w=fixture('<div class="feeds-container"></div>');
 const a=w.__brData;const first=a.get('feed',true);assert.equal(first.rows.length,0);assert.equal(first.pending,true);
 const now=w.Date.now();w.Date.now=()=>now+10000;Object.defineProperty(w.document,'readyState',{value:'complete'});
 const later=a.get('feed',true);assert.equal(later.pending,undefined);assert.equal(later.adapterError,true);w.close();
}
{
 const w=fixture('<div class="feeds-container">'+card('one')+'</div>');
 let scrolls=0;w.scrollTo=()=>{scrolls++};
 const a=w.__brData;assert.equal(a.act('more','feed'),true);assert.equal(scrolls,1);
 a.official=true;assert.equal(a.act('more','feed'),false);assert.equal(scrolls,1);w.close();
}
console.log('PASS legacy ES5 syntax, visible feed cards, trusted links, dedup, gates, delayed rendering, official adapter preservation and safe unsupported actions');
