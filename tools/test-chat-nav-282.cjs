// Isolated IM fixtures. No cookies, private account data, or network calls.
const {JSDOM}=require('jsdom');
const assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path');
const source=fs.readFileSync(path.join(__dirname,'official-data.source.js'),'utf8');
const fixture=content=>{
  const w=new JSDOM(content,{url:'https://www.xiaohongshu.com/chat',runScripts:'outside-only'}).window;
  Object.defineProperty(w.HTMLElement.prototype,'getClientRects',{value:function(){
    return this.closest('[hidden]')?[]:[{top:0,bottom:30}];
  }});
  let reloads=0;
  w.__fixtureReload=()=>{reloads++};
  // jsdom cannot navigate. Substitute a spy for real document reloads only.
  w.eval(source.replaceAll('location.reload();','window.__fixtureReload();'));
  Object.assign(w.__brData,{inbox:true,official:true});
  return {w,d:w.document,act:op=>w.__brData.chatControl(op),reloads:()=>reloads,close:()=>w.close()};
};
const list='<section class="xhs-im-conv-list"><div class="xhs-im-conv-item">test</div></section>';
const thread=(extra='',draft='',body='')=>'<section class="xhs-im-chat-window"><div class="xhs-im-chat-window__header"><span class="xhs-im-chat-window__header-name">test</span>'+extra+'</div>'+body+'<div class="xhs-im-input-bar"><div class="xhs-im-input-bar-editor" contenteditable="true">'+draft+'</div></div></section>';

{
 const f=fixture(list);
 assert.equal(f.act('back'),'root'); assert.equal(f.reloads(),0);
 assert.equal(f.act('refresh'),'reload'); assert.equal(f.reloads(),1);
 f.w.__brData.official=false;
 assert.equal(f.act('refresh'),'unavailable');assert.equal(f.reloads(),1);
 f.close();
}
{
 const f=fixture(list+thread('<button title="返回列表">A</button><button title="刷新消息">B</button>','draft'));
 let backs=0,refreshes=0;
 f.d.querySelector('[title="返回列表"]').onclick=()=>{backs++;f.d.querySelector('.xhs-im-chat-window').remove()};
 f.d.querySelector('[title="刷新消息"]').onclick=()=>refreshes++;
 assert.equal(f.act('refresh'),'refresh');assert.equal(refreshes,1);
 assert.equal(f.d.querySelector('[contenteditable]').textContent,'draft');
 assert.equal(f.reloads(),0);
 assert.equal(f.act('back'),'back');assert.equal(backs,1);
 assert.equal(f.act('back'),'root');assert.equal(f.reloads(),0);
 f.close();
}
{
 const f=fixture(thread('','draft','<div class="xhs-im-msg-list"><button title="刷新消息">misleading</button></div>'));
 let clicked=0;f.d.querySelector('button').onclick=()=>clicked++;
 assert.equal(f.act('refresh'),'retain');assert.equal(clicked,0);
 assert.equal(f.act('back'),'retain');assert.equal(f.reloads(),0);
 f.close();
}
{
 const f=fixture(thread('',''));
 assert.equal(f.act('refresh'),'retain');assert.equal(f.reloads(),0);
 assert.equal(f.act('back'),'reload');assert.equal(f.reloads(),1);
 f.close();
}
{
 const f=fixture(thread('','<img alt="attachment">'));
 assert.equal(f.act('back'),'retain');assert.equal(f.reloads(),0);
 f.close();
}
{
 const f=fixture('<section class="xhs-im-chat-window"><header></header></section>');
 assert.equal(f.act('refresh'),'unavailable');assert.equal(f.act('back'),'unavailable');assert.equal(f.reloads(),0);
 f.close();
}
{
 const f=fixture(list+thread('<button title="刷新消息">1</button><button title="刷新消息">2</button>'));
 assert.equal(f.act('refresh'),'retain');assert.equal(f.reloads(),0);
 f.close();
}
{
 const f=fixture('<section class="xhs-im-conv-list"><div class="xhs-im-conv-item xhs-im-conv-item--active">test</div></section>');
 assert.equal(f.act('refresh'),'unavailable');assert.equal(f.reloads(),0);
 f.close();
}
{
 const f=fixture(list+'<div class="login-modal">登录</div>');
 assert.equal(f.act('refresh'),'unavailable');assert.equal(f.act('back'),'unavailable');
 f.close();
}
{
 const f=fixture('<div class="xhs-im-conv-list__empty">暂无消息</div>');
 assert.equal(f.act('back'),'root');assert.equal(f.act('refresh'),'reload');assert.equal(f.reloads(),1);
 f.close();
}
{
 const f=fixture(list+'<section class="im-chat-window"><div class="im-chat-history">unknown thread</div></section>');
 assert.equal(f.act('back'),'unavailable');assert.equal(f.act('refresh'),'unavailable');assert.equal(f.reloads(),0);
 f.close();
}
{
 const f=fixture(list+'<section class="im-chat-window"><div class="im-chat-window__header"><div class="im-chat-window__header-name">test</div><button title="返回列表">A</button></div><div class="chat-input"><textarea>draft</textarea></div></section>');
 let backs=0;f.d.querySelector('button').onclick=()=>backs++;
 assert.equal(f.act('refresh'),'retain');assert.equal(f.reloads(),0);
 assert.equal(f.act('back'),'back');assert.equal(backs,1);
 f.close();
}
{
 const f=fixture(list+'<div class="xhs-im-msg-list">loading thread</div>');
 assert.equal(f.act('refresh'),'unavailable');assert.equal(f.reloads(),0);
 f.close();
}
{
 const f=fixture('<div class="empty-state">暂无数据</div>');
 assert.equal(f.act('refresh'),'unavailable');assert.equal(f.reloads(),0);
 f.close();
}
console.log('OK inbox root/thread refresh and back: fourteen local controls/state fixtures');
