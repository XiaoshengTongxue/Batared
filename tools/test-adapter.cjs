// Run with Node 20+ and jsdom 26 installed alongside this script.
const {JSDOM}=require('jsdom');
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const source=fs.readFileSync(path.join(__dirname,'official-data.source.js'),'utf8');
function setup(route,html){
  const dom=new JSDOM(html,{url:'https://www.xiaohongshu.com'+route,runScripts:'outside-only'});
  const w=dom.window;
  w.HTMLElement.prototype.getClientRects=function(){return this.closest('[hidden]')?[]:[{}]};
  w.HTMLElement.prototype.scrollIntoView=w.scrollTo=()=>{};
  w.eval(source);
  return [w,w.document,w.__brData,type=>JSON.parse(JSON.stringify(w.__brData.get(type,true)))];
}
function card(k){return '<section class="note-item"><a class="cover" href="/explore/'+k+'"><img src="https://example.com/'+k+'.jpg"></a><div class="title">'+k+'</div></section>'}
function select(d,sel){for(const el of d.querySelectorAll(sel))el.onclick=()=>{d.querySelector(sel+'.active')?.classList.remove('active');el.classList.add('active')}}
{
  const [w,d,api,get]=setup('/user/profile/123','<div class="user-page"><div class="reds-tab-item active">笔记</div><div class="reds-tab-item">点赞 5</div><div class="reds-tab-item">收藏 32</div><div class="feeds-container" hidden>'+card('hidden')+'</div><div class="feeds-container" id="list">'+card('post')+'</div></div>'+card('outside'));
  select(d,'.reds-tab-item');
  assert.deepEqual(get('profile').rows.map(x=>x.title),['post']);
  for(const title of ['收藏','点赞','笔记']){
    assert(api.act('profile',title));
    const state=get('profile');
    assert.equal(state.tabs[state.tab],title);
    assert(state.pending);assert(!state.rows.length);
    d.querySelector('#list').innerHTML=card(title);
    assert.deepEqual(get('profile').rows.map(x=>x.title),[title]);
  }
  w.close();
}
{
  const entry=name=>'<div class="notification-item"><div class="avatar"></div><span class="name">'+name+'</span></div>';
  const [w,d,api,get]=setup('/notification','<div class="notification-page"><div class="reds-tab-item active">评论和@</div><div class="notification-item-placeholder"></div><div class="reds-tab-item">新增关注</div><div class="reds-tab-item">赞和收藏 99+</div><div id="list">'+entry('old')+'</div></div>');
  select(d,'.reds-tab-item');
  assert(api.act('alert','赞和收藏'));assert(get('alert').pending);
  d.querySelector('#list').innerHTML=entry('new');
  assert.equal(get('alert').rows[0].name,'new');
  assert.equal(get('alert').tab,2);w.close();
}
{
  const [w,d,api,get]=setup('/explore','<div class="channel-container"><div class="channel active" id="a">推荐</div><div class="channel" id="b">穿搭</div><div class="channel">美食</div></div><main>'+card('old')+'</main>');
  select(d,'.channel');
  assert(api.act('channel','美食'));assert(get('feed').pending);
  d.querySelector('main').innerHTML=card('food');
  const state=get('feed');assert.equal(state.channels[state.index],'美食');assert.equal(state.rows[0].title,'food');w.close();
}
{
  const c=(user,child='')=>'<div class="comment-item"><div class="author">'+user+'</div><div class="content">'+user+' text</div><div class="like-wrapper"><span class="count">8</span></div><button class="reply">回复</button>'+child+'</div>';
  const [w,d,api,get]=setup('/explore/n','<div id="noteContainer"><div class="swiper-slide" data-swiper-slide-index="2"><img data-src="https://example.com/third"></div><div class="comments-container"><div class="parent-comment">'+c('A')+'<div class="reply-container">'+c('B')+'<div class="show-more">展开 2 条回复</div></div></div>'+c('C',c('D'))+'</div></div>');
  w.__INITIAL_STATE__={note:{noteDetailMap:{n:{note:{type:'normal',imageList:[{urlDefault:'https://example.com/first'},{url:'https://example.com/second'}]}}}}};
  const heart=d.querySelector('.like-wrapper');
  heart.classList.add('like-active');heart.insertAdjacentHTML('beforeend','<svg><use href="#like_b"></use></svg>');
  const note=get('note').note;
  assert.equal(note.comments[0].liked,false);
  heart.querySelector('use').setAttribute('href','#liked');
  assert.equal(get('note').note.comments[0].liked,true);
  assert.equal(note.images.length,3);
  assert.deepEqual(note.comments.map(x=>[x.user,...x.replies.map(r=>r.user)]),[['A','B'],['C','D']]);
  const target=note.comments[0].replies[0],arg=JSON.stringify({...target,url:note.url});
  let hits=0;
  for(const node of d.querySelectorAll('.reply-container .like-wrapper,.reply-container .reply,.show-more'))node.onclick=()=>hits++;
  assert(api.act('commentLike',arg));assert(api.act('replyTo',arg));
  assert(api.act('expandReplies',JSON.stringify({...note.comments[0],url:note.url})));
  assert.equal(hits,3);
  d.querySelector('.reply-container .content').textContent='different';
  assert.equal(api.act('commentLike',arg),false);
  assert.equal(api.act('replyTo',arg),false);
  assert.equal(hits,3);w.close();
}
{
  const [w,d,api,get]=setup('/explore/n','<div id="noteContainer"><video src="https://example.com/playing.mp4"></video></div>');
  w.__INITIAL_STATE__={note:{noteDetailMap:{n:{note:{type:'video',video:{media:{stream:{h264:[{masterUrl:'https://example.com/fallback.mp4'}]}}}}}}}};
  assert.equal(get('note').note.video,'https://example.com/playing.mp4');
  assert(get('note').note.playerSource);w.close();
}
{
  const [w,d,api]=setup('/chat','<div class="xhs-im-container"></div>');
  api.inbox=true;api.dark=true;api.silence();
  assert(d.documentElement.classList.contains('__br_chat'));
  assert(d.documentElement.classList.contains('__br_dark'));
  api.dark=false;api.silence();assert(!d.documentElement.classList.contains('__br_dark'));
  api.inbox=false;
  w.close();
}
{
  const [w,d,api,get]=setup('/explore/n',`<div class="note-container">
    <div class="comments-container">
      <div class="comment-item"><div class="author"><img class="avatar" src="https://example.org/reader.jpg"><span class="name">Reader</span></div>
        <div class="comment-image-list"><img src="https://example.org/first.jpg"><img src="https://example.org/second.jpg"></div>
        <div class="reply-container"><div class="reply-item"><div class="author"><span class="name">Creator</span><span class="author-tag">作者</span></div>
          <div class="content">Reply<img class="emoji" src="https://example.org/emoji.png"></div>
          <div class="comment-img"><img data-src="https://example.org/child.jpg"></div>
        </div></div>
      </div>
    </div>
    <div class="note-content"><span class="declaration">作者声明</span></div>
  </div>`);
  const note=get('note').note;
  assert.equal(note.avatar,'');
  assert.equal(note.author,'');
  assert.equal(note.declaration,'作者声明');
  assert.equal(note.comments.length,1);
  assert.deepEqual(note.comments[0].photos,['https://example.org/first.jpg','https://example.org/second.jpg']);
  assert.deepEqual(note.comments[0].replies[0].photos,['https://example.org/child.jpg']);
  assert(note.comments[0].replies[0].creator);
  d.querySelector('.note-container').insertAdjacentHTML('beforeend','<div class="author"><a href="/user/profile/a"><img src="https://example.org/owner.jpg"><span class="username">Owner</span></a></div>');
  const ready=get('note').note;
  assert.equal(ready.avatar,'https://example.org/owner.jpg');
  assert.equal(ready.author,'Owner');
  assert.equal(ready.profile,'https://www.xiaohongshu.com/user/profile/a');
  w.close();
}
console.log('OK profile / alerts / channels / album / replies / author / comment photos / targets / video / chat');
