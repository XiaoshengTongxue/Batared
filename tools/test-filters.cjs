const fs=require('fs'),path=require('path'),assert=require('node:assert/strict'),{JSDOM}=require('jsdom');
const code=fs.readFileSync(process.env.BATARED_ADAPTER||path.join(__dirname,'official-data.source.js'),'utf8');
const groups={
  '排序依据':['综合','最新','最多点赞','最多评论','最多收藏'],
  '笔记类型':['不限','视频','图文'],
  '发布时间':['不限','一天内','一周内','半年内'],
  '搜索范围':['不限','已看过','未看过','已关注']
};
const card=(id,n)=>'<section class="note-item"><a class="cover" href="/explore/'+id+'"><img src="https://example.org/a"></a><span class="like-wrapper"><span class="count">'+n+'</span></span></section>';
const markup='<div id="global"><div class="search-tabs"><div class="tab active">全部</div><div class="tab">图文</div><div class="tab">视频</div><div class="tab">用户</div></div>'+
  '<div class="filter"><span class="filter-btn">筛选</span><div class="filter-panel" hidden><div class="filter-container"><div class="filters-wrapper">'+
  Object.entries(groups).map(([k,v])=>'<div class="group"><div>'+k+'</div><div>'+v.map((n,i)=>'<div class="filter-item'+(i?'':' active')+'"><span>'+n+'</span><span>'+n+'</span></div>').join('')+'</div></div>').join('')+
  '</div></div></div></div><div class="results">'+card('before','9')+card('exact','未知').replace('class="note-item"','data-like-count="125" class="note-item"')+'</div></div>';
for(const url of ['/search_result','/search_result_ai']){
  const {window:w}=new JSDOM(markup,{url:'https://www.xiaohongshu.com'+url+'?keyword=qa',runScripts:'outside-only'});
  const d=w.document,events=[],later=[];
  w.HTMLElement.prototype.getClientRects=function(){return this.closest('[hidden]')?[]:[{}]};
  w.eval(code);
  w.setTimeout=fn=>later.push(fn);
  const api=w.__brData,get=()=>JSON.parse(JSON.stringify(api.get('search',true)));
  const menu=d.querySelector('.filter-panel');
  d.querySelector('.filter-btn').onclick=()=>menu.hidden=false;
  d.querySelectorAll('.filter-item').forEach(btn=>btn.onclick=()=>{
    for(const el of btn.parentElement.children)el.classList.toggle('active',btn===el);
    events.push(btn.firstChild.textContent);
    d.querySelector('.results').innerHTML=card('new'+events.length,'32');
    menu.hidden=true;
  });
  const first=get();
  assert.deepEqual(first.tabs,['笔记','用户']);assert.equal(first.tab,0);
  assert.deepEqual(first.rows.map(r=>r.likes),['9','125']);
  assert(api.act('showFilters',''));const choices=JSON.parse(JSON.stringify(api.filters()));
  assert.equal(choices.length,16);
  assert.deepEqual(choices.filter(x=>x.name==='不限').map(x=>x.label),['笔记类型','发布时间','搜索范围']);
  const run=selection=>{
    assert(api.act('applyFilters',JSON.stringify(selection)));
    assert(get().pending);
    while(later.length)later.shift()();
    const result=get();assert.deepEqual(result.filterResult.failed,[]);assert.equal(result.rows[0].likes,'32');
  };
  const selected={排序依据:'最多评论',笔记类型:'图文',发布时间:'一周内',搜索范围:'已关注'};
  run(selected);assert.deepEqual(events,Object.values(selected));
  const reset={排序依据:'综合',笔记类型:'不限',发布时间:'不限',搜索范围:'不限'};
  run({...reset,previous:selected});assert.deepEqual(events.slice(4),Object.values(reset));
  assert(!api.act('applyFilters',JSON.stringify({...reset,搜索范围:'未知'})));
  w.close();
}
console.log('OK both search routes, 16 filters, duplicates, nested options, sequential changes, reset, exact likes');
