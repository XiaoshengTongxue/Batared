// Run with Node and jsdom. All data is local, including the simulated clock.
const {JSDOM}=require('jsdom');
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const source=fs.readFileSync(path.join(__dirname,'official-data.source.js'),'utf8');
function setup(route,html){
  const {window:w}=new JSDOM(html,{url:'https://www.xiaohongshu.com'+route,runScripts:'outside-only'});
  const d=w.document;
  let time=0;
  w.performance.now=()=>time;
  w.HTMLElement.prototype.getClientRects=function(){
    return this.closest('[hidden]')?[]:[{}];
  };
  w.HTMLElement.prototype.scrollIntoView=w.scrollTo=()=>{};
  w.eval(source);
  const get=(type='profile')=>JSON.parse(JSON.stringify(w.__brData.get(type,true)));
  return {w,d,api:w.__brData,get,tick:ms=>time+=ms};
}
const card=id=>'<section class="note-item"><a class="cover" href="/explore/'+id+'"><img src="https://example.org/'+id+'.jpg"></a><div class="title">'+id+'</div></section>';
const grid=id=>'<div class="feeds-container">'+card(id)+'</div>';
const primary='<div class="xhs-user-page-primary-tabs"><div class="reds-tab-item active">笔记</div><div class="reds-tab-item">收藏 15</div><div class="reds-tab-item">点赞</div></div>';
const profile=content=>'<div class="user-page">'+primary+content+'</div>';
const titles=state=>state.rows.map(row=>row.title);
function bind(d,selector='.xhs-user-page-primary-tabs .reds-tab-item'){
  const nodes=d.querySelectorAll(selector);
  for(const node of nodes)node.onclick=()=>nodes.forEach(n=>n.classList.toggle('active',node===n));
}
{
  // The site keeps previous tabs mounted inside a horizontal scroll container.
  const panes=[grid('notes'),grid('savedA')+grid('savedB'),grid('liked')];
  const list='<div class="reds-tab-pane-list">'+panes.map(content=>'<div class="tab-content-item">'+content+'</div>').join('')+'</div>';
  const nested='<div class="sub-tab-list"><div class="reds-tab-item active">笔记</div><div class="reds-tab-item">收藏夹</div></div>';
  const {w,d,get,api}=setup('/user/profile/me',profile(nested+list+grid('other')));
  bind(d);
  const nodes=d.querySelectorAll('.tab-content-item');
  let left=0;
  nodes.forEach((el,i)=>el.getBoundingClientRect=()=>({left:i*400-left,right:i*400-left+400,width:400}));
  d.querySelector('.reds-tab-pane-list').getBoundingClientRect=()=>({left:0,right:400,width:400});
  assert.deepEqual(get().tabs,['笔记','收藏','点赞']);
  assert.deepEqual(titles(get()),['notes']);
  assert(api.act('profile','收藏'));
  assert(get().pending);
  left=400;
  assert.deepEqual(titles(get()),['savedA','savedB']);
  assert(api.act('profile','点赞'));
  left=800;
  assert.deepEqual(titles(get()),['liked']);
  w.close();
}
{
  // Explicit controls override the DOM order, also for empty and identical lists.
  const tabs='<button role="tab" aria-controls="a" class="active">笔记</button><button role="tab" aria-controls="b">收藏</button><button role="tab" aria-controls="c">点赞</button>';
  const panels='<div id="c" role="tabpanel"><span class="empty">还没有点赞</span></div><div id="b" role="tabpanel">'+grid('same')+'</div><div id="a" role="tabpanel">'+grid('same')+'</div>';
  const {w,d,get,api}=setup('/user/profile/me','<main class="user-page">'+tabs+panels+'</main>');
  bind(d,'[role=tab]');
  assert.equal(get().empty,'');
  assert(api.act('profile','收藏'));
  const row=get().rows[0];
  assert.equal(row.title,'same');
  let clicked='';
  for(const el of d.querySelectorAll('a'))el.onclick=e=>{e.preventDefault();clicked=el.closest('[role=tabpanel]').id;};
  assert(api.act('read',JSON.stringify({grid:true,key:row.key,id:'stale'})));
  assert.equal(clicked,'b');
  assert(api.act('profile','点赞'));
  assert.equal(get().empty,'还没有点赞');
  assert.deepEqual(titles(get()),[]);
  w.close();
}
{
  // Reused DOM. Title hydration, tracking changes and a temporary blank must
  // never turn the author's own notes into a newly selected collection.
  const {w,d,api,get,tick}=setup('/user/profile/me',profile(grid('post')));
  bind(d);
  assert(api.act('profile','收藏'));
  const note=d.querySelector('.note-item');
  note.hidden=true;
  assert(get().pending);
  note.hidden=false;
  note.querySelector('a').href='/user/profile/me/post?referrer=test';
  note.querySelector('.title').textContent='renamed';
  assert(get().pending);
  d.querySelector('.feeds-container').insertAdjacentHTML('beforeend',card('nextOldPage'));
  tick(4100);
  const expired=get();
  assert(expired.sectionUnavailable);
  assert(!expired.pending);
  assert.deepEqual(titles(expired),[]);
  note.nextElementSibling.remove();
  note.querySelector('a').href='/explore/saved';
  note.querySelector('.title').textContent='saved';
  assert.deepEqual(titles(get()),['saved']);
  w.close();
}
{
  // Rapid repeated actions can arrive before a slow list update.
  const {w,d,api,get}=setup('/user/profile/me',profile(grid('post')));
  bind(d);
  assert(api.act('profile','收藏'));
  assert(api.act('profile','点赞'));
  assert(get().pending);
  assert(api.act('profile','笔记'));
  assert.deepEqual(titles(get()),['post']);
  assert(api.act('profile','收藏'));
  d.querySelector('.feeds-container').innerHTML=card('saved');
  assert(api.act('profile','笔记'));
  assert(get().pending);
  d.querySelector('.feeds-container').innerHTML=card('post');
  assert.deepEqual(titles(get()),['post']);
  w.close();
}
{
  const {w,d,api,get}=setup('/user/profile/me',profile('<div class="feeds-container">'+card('first')+card('last')+'</div>'));
  bind(d);
  d.querySelectorAll('.reds-tab-item')[1].setAttribute('data-state','inactive');
  assert(api.act('profile','收藏'));
  d.querySelector('.note-item').outerHTML=card('saved1');
  assert(get().pending);
  d.querySelectorAll('.note-item')[1].outerHTML=card('saved2');
  assert.deepEqual(titles(get()),['saved1','saved2']);
  w.close();
}
{
  const clone='<div class="channel-container"><div class="channel active">推荐</div><div class="channel">美食</div></div>';
  const bar='<div class="xhs-red-channel-container"><div class="channel" id="a"><span class="channel-content active">推荐</span></div><div class="channel" id="b"><span class="channel-content">美食</span></div></div>';
  const {w,d,api,get}=setup('/explore',clone+'<main class="xhs-red-feeds-page">'+bar+'<div aria-hidden="true">'+grid('stale')+'</div>'+grid('rec')+'</main>');
  bind(d,'.channel-content');
  assert.deepEqual(titles(get('feed')),['rec']);
  assert(api.act('channel','美食'));
  assert.equal(get('feed').index,1);
  assert(get('feed').pending);
  d.querySelector('main > .feeds-container').innerHTML=card('food');
  assert.deepEqual(titles(get('feed')),['food']);
  w.close();
}
{
  const {w,get}=setup('/red_video/123','<main><video></video></main>');
  assert(get('feed').redVideo);
  w.close();
}
console.log('OK primary profile tabs / overlapping panels / empty states / stale rows / rapid switches / nested channels / RED');
