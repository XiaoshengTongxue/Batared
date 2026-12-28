const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const {JSDOM}=require('jsdom');
const code=fs.readFileSync(process.env.BATARED_ADAPTER||path.join(__dirname,'official-data.source.js'),'utf8');
const setup=(url,html)=>{
  const {window:w}=new JSDOM(html,{url:'https://www.xiaohongshu.com'+url,runScripts:'outside-only'});
  const d=w.document;
  w.HTMLElement.prototype.getClientRects=function(){return this.closest('[hidden]')?[]:[{}]};
  w.HTMLElement.prototype.scrollIntoView=w.scrollTo=()=>{};
  const tabs=d.querySelectorAll('button[role=tab]');
  for(const el of tabs)el.onclick=()=>tabs.forEach(n=>{
    n.setAttribute('aria-selected',String(n===el));
    d.getElementById(n.getAttribute('aria-controls')).hidden=n!==el;
  });
  w.eval(code);
  return {d,w,get:t=>JSON.parse(JSON.stringify(w.__brData.get(t,true))),act:w.__brData.act};
};
const card=(name,video=false)=>'<section class="note-item"><a class="cover" href="/explore/'+name+'"><img src="https://example.org/a">'+(video?'<div class="video-duration">00:10</div>':'')+'</a><div class="title">'+name+'</div><a class="author" href="/user/profile/unrelated">Other</a></section>';
const tabs=names=>names.map((name,i)=>'<button role="tab" aria-selected="'+!i+'" aria-controls="p'+i+'">'+name+'</button>').join('');
const panels=contents=>contents.map((content,i)=>'<div role="tabpanel" id="p'+i+'" '+(i?'hidden':'')+'>'+content+'</div>').join('');
{
  const user='<div class="user-item"><a href="/user/profile/film"><img src="https://example.org/1"></a><a class="name" href="/user/profile/film">影视飓风</a><div>粉丝・279.5万</div></div>';
  const bad='<div class="user-item"><a href="https://example.org/user/profile/film">粉丝</a></div>';
  const term='影视飓风';
  const {d,w,get,act}=setup('/search_result_ai?keyword='+encodeURIComponent(encodeURIComponent(term)),
    '<div id="global"><div class="search-tabs">'+tabs(['笔记','用户'])+'</div>'+
    '<div class="filter-panel"><div class="filter-group">排序依据<button class="active">综合</button><button>最新</button></div></div>'+
    panels([card('N1',true)+card('N2'),user+bad+card('suggestion')])+'</div>');
  const notes=get('search');
  assert.equal(notes.query,term);assert.deepEqual(notes.tabs,['笔记','用户']);assert.deepEqual(notes.rows.map(n=>n.video),[true,false]);
  assert(act('searchTab','用户'));
  const state=get('search');assert.equal(state.tab,1);assert.equal(state.rows.length,1);
  assert.equal(state.rows[0].author,term);assert.match(state.rows[0].profile,/\/film$/);assert.match(state.rows[0].title,/279/);
  assert(act('searchTab','笔记'));assert.equal(get('search').rows.length,2);
  const opts=w.__brData.filters();assert.equal(opts.length,2);assert(opts[0].selected);
  d.querySelector('.filter-group button:last-child').onclick=()=>d.querySelector('#p0').innerHTML=card('newest');
  assert(act('searchFilter',JSON.stringify(opts[1])));assert.equal(get('search').rows[0].title,'newest');
  assert(!act('searchFilter','{"name":"关注"}'));w.close();
}
{
  const names=['笔记','收藏','点赞','浏览记录'];
  const {w,get,act}=setup('/user/profile/me','<div class="bottom-menu"><a href="/user/profile/me">我</a></div>'+
    '<div id="userPageContainer"><div class="user-info"><span class="user-name">My name</span></div>'+
    '<div class="reds-sticky-box user-page-sticky"><div class="reds-sticky"><div class="xhs-user-page-tab-toolbar">'+tabs(names)+'</div></div></div>'+
    panels(names.map((n,i)=>card('c'+i)))+'</div>');
  const start=get('profile');assert.deepEqual(start.tabs,names);assert.match(start.user,/profile\/me/);assert.equal(start.person.name,'My name');
  for(const i of [3,1,2,0]){assert(act('profile',names[i]));const data=get('profile');assert.equal(data.tab,i);assert.deepEqual(data.rows.map(r=>r.title),['c'+i]);}
  w.close();
}
{
  const entry=i=>'<div class="parent-comment" data-comment-id="k'+i+'"><div class="comment-item"><div class="author">A</div><div class="content"><span class="note-text">one</span><span class="note-text">two</span></div></div><div class="reply-container"><button class="show-more">展开更多回复</button></div></div>';
  const {w,d,get,act}=setup('/explore/n','<div class="comments-container"><button>加载更多</button></div><div class="note-detail-mask"><div id="noteContainer"><div class="note-scroller" style="overflow-y:auto"><div class="comments-container">'+entry(1)+'</div></div></div></div>');
  const box=d.querySelector('.note-scroller'),list=box.firstChild;
  Object.defineProperty(box,'clientHeight',{value:100});Object.defineProperty(box,'scrollHeight',{value:700});
  let hits=0;d.querySelectorAll('button').forEach(b=>b.onclick=()=>hits++);
  box.onscroll=()=>list.innerHTML=entry(2)+'<div class="end-container">没有更多评论了</div>';
  const row=get('note').note.comments[0];assert.equal(row.key,'k1');assert.equal(row.content,'onetwo');
  assert(act('more','note'));assert.equal(box.scrollTop,700);assert.equal(hits,0);
  const next=get('note').note;assert.equal(next.comments[0].key,'k2');assert(next.commentsEnd);
  assert(!act('more','note'));w.close();
}
{
  const {w,get}=setup('/explore/v','<div id="noteContainer"><video src="blob:local"></video></div>');
  const note={type:'video',video:{media:{stream:{h264:[{masterUrl:'https://sns-video-bd.xhscdn.com/one.mp4'}]}}}};
  w.__INITIAL_STATE__={note:{noteDetailMap:{v:{note}}}};
  assert.equal(get('note').note.video,'');assert.equal(get('note').note.playback.length,1);
  note.allowDownload=false;assert(get('note').note.saveBlocked);note.video.drm=true;assert.equal(get('note').note.playback.length,0);
  w.close();
}
console.log('OK search tabs, filters, profiles, scoped modal pagination, full text and file restrictions');
