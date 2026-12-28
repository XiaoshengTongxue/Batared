const {JSDOM}=require("jsdom"),assert=require("node:assert/strict"),fs=require("node:fs"),path=require("node:path");
const code=fs.readFileSync(process.env.BATARED_ADAPTER||path.join(__dirname,'official-data.source.js'),'utf8');
function setup(html){
  const {window:w}=new JSDOM('<main id="userPageContainer">'+html+'</main>',{url:'https://www.xiaohongshu.com/user/profile/test',runScripts:'outside-only'});
  w.HTMLElement.prototype.getClientRects=function(){return this.closest('[hidden]')?[]:[{}]};
  w.HTMLElement.prototype.scrollIntoView=w.scrollTo=()=>{};
  w.eval(code);
  return {w,d:w.document,get:()=>JSON.parse(JSON.stringify(w.__brData.get("profile",true))),pick:x=>w.__brData.act('profile',x)};
}
{
  const dom=new JSDOM('<main id="userPageContainer"></main>',{url:'https://www.xiaohongshu.com/user/profile/test',runScripts:'outside-only'});
  const w=dom.window,root=w.document.documentElement;root.remove();
  const vm=require('node:vm'),context=dom.getInternalVMContext();
  const script=new vm.Script(code);
  script.runInContext(context);
  assert.equal(w.__brData,undefined);
  w.document.appendChild(root);script.runInContext(context);
  const first=w.__brData;assert.equal(typeof first?.get,"function");
  script.runInContext(context);assert.equal(w.__brData,first);
  w.close();
}
const notes=['笔记','收藏','点赞','浏览记录'];
const bar='<div class="reds-sticky-box user-page-sticky"><div class="reds-sticky"><div class="xhs-user-page-tab-toolbar"><div class="xhs-user-page-primary-tabs"><div class="tabs-inner">'+notes.slice(0,3).map(name=>'<div class="reds-tab-item"><span class="reds-tab-item-name">'+name+'（12）</span></div>').join('')+'</div></div><div class="record-entry"><span>浏览记录</span></div></div></div></div>';
const card=(key,cls='note-item')=>'<div class="'+cls+'"><a class="cover" href="/explore/'+key+'"><img data-src="//example.org/'+key+'.jpg"></a><div class="title">'+key+'</div></div>';
const titles=s=>s.rows.map(r=>r.title);
{
  const mainBar='<div class="reds-sticky"><div class="xhs-user-page-tab-toolbar"><div class="tertiary center">'+
    notes.map((label,i)=>'<div class="reds-tab-item sub-tab-list'+(i?'':' active')+'">'+(i===1?'<svg><title>仅自己可见</title></svg>':'')+'<span class="reds-tab-item-name">'+label+'</span></div>').join('')+
    '</div></div></div>';
  const {w,d,get,pick}=setup(mainBar+'<div class="sub-tab-list"><div class="reds-tab-item">收藏夹</div></div><div class="feeds-container">'+card('original')+'</div>');
  const tabs=[...d.querySelectorAll('.tertiary.center > .reds-tab-item')];
  tabs.forEach((tab,i)=>tab.onclick=()=>{
    tabs.forEach(x=>x.classList.toggle('active',x===tab));
    d.querySelector('.feeds-container').innerHTML=card('result'+i);
  });
  assert.deepEqual(get().tabs,notes);
  for (const i of [1,2,3,0]){
    assert(pick(notes[i]));const data=get();
    assert.equal(data.tab,i);assert.deepEqual(titles(data),['result'+i]);
  }
  w.close();
}
{
  const {w,d,get,pick}=setup(bar+'<div class="feeds-container">'+card('posted')+'</div>');
  const list=d.querySelector('.feeds-container');
  for(const label of d.querySelectorAll('.xhs-user-page-tab-toolbar span'))label.onclick=()=>list.innerHTML=card(label.textContent.split('（')[0]);
  assert.deepEqual(get().tabs,notes);
  for(const title of ['收藏','点赞','浏览记录','笔记']){
    assert(pick(title));const result=get();
    assert.equal(result.tabs[result.tab],title);assert.deepEqual(titles(result),[title]);
    assert.match(result.rows[0].cover,/^https:\/\//);
  }
  w.close();
}
{
  const {w,d,get,pick}=setup(bar+'<div id="userLikedFeeds">'+card('like')+'</div><div id="userCollectedFeeds">'+card('saved','note-card')+'</div><div id="userPostedFeeds">'+card('posted')+'</div><div class="history-list">'+card('yesterday','history-note-item')+'</div><div class="history-list"><a href="/explore/today"><img alt="today" data-lazy-src="https://example.org/a.png"></a></div>');
  assert.deepEqual(titles(get()),['posted']);
  assert(pick("收藏"));assert.deepEqual(titles(get()),["saved"]);
  assert(pick("点赞"));assert.deepEqual(titles(get()),["like"]);
  assert(pick("浏览记录"));assert.deepEqual(titles(get()),['yesterday','today']);
  assert(pick("笔记"));assert.deepEqual(titles(get()),["posted"]);
  w.close();
}
{
  const {w,d,get,pick}=setup(bar+'<div id="results">'+card('post')+'</div>');
  get();assert(pick("收藏"));assert(get().pending);
  d.getElementById('results').innerHTML='<div class="empty-tip">还没有收藏</div>';
  assert.equal(get().empty,'还没有收藏');
  d.body.insertAdjacentHTML('beforeend','<div class="login-modal">login</div>');
  assert(!pick("点赞"));assert(get().blocked);
  w.close();
}
{
  // Sticky title remains selected while the site displays history in a separate layer.
  const {w,d,get,pick}=setup(bar+'<div id="userPostedFeeds">'+card('posted')+'</div>');
  d.querySelector('.reds-tab-item').classList.add('active');
  d.body.insertAdjacentHTML('beforeend','<div role="dialog" class="history-container" hidden><div class="history-list">'+card('past','history-item')+'</div></div>');
  const history=d.querySelector('.history-container');
  assert.deepEqual(titles(get()),['posted']);
  assert(pick('浏览记录'));
  assert(get().pending);
  history.hidden=false;
  const result=get();
  assert.equal(result.tabs[result.tab],'浏览记录');
  assert.deepEqual(titles(result),['past']);
  assert(pick('笔记'));
  assert.deepEqual(titles(get()),['posted']);
  w.close();
}
{
  const {w,d,get,pick}=setup(bar+'<div id="userPostedFeeds">'+card('post')+'</div><div id="userCollectedFeeds" hidden>'+card('collection')+'</div>');
  d.querySelector('.reds-tab-item').classList.add('active');
  assert(pick("收藏"));assert(get().pending);
  d.querySelector('#userPostedFeeds').hidden=true;
  d.querySelector('#userCollectedFeeds').hidden=false;
  assert.deepEqual(titles(get()),["collection"]);
  w.close();
}
{
  const {w,d,get}=setup('<div class="user-info"><div class="data-info"><div class="user-interactions"><div class="clickable">25 关注</div><div class="clickable"><b>1345</b> 粉丝</div><div class="clickable">9783 获赞与收藏</div></div></div><button>关注</button></div>'+bar);
  let fired=[];
  d.querySelectorAll('.clickable,button').forEach((el,i)=>el.onclick=()=>fired.push(i));
  const p=get().person;
  assert.equal(p.followingCount,'25');assert.equal(p.fansCount,'1345');
  const open=(name,path='/user/profile/test')=>w.__brData.act('relation',JSON.stringify({name,path}));
  assert(!open('关注','/user/profile/other'));assert(!open('获赞与收藏'));
  assert(open('关注'));assert(open('粉丝'));assert.deepEqual(fired,[0,1]);
  w.close();
}
console.log('OK direct sub-tab-list buttons, relation counts, nested labels, split history, no active class, named grids, day sections, empty and login');
