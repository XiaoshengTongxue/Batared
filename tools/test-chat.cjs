// Local WebView adapter fixtures. Run with Node 20+ and jsdom 26.
const {JSDOM}=require('jsdom');
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const source=fs.readFileSync(path.join(__dirname,'official-data.source.js'),'utf8');
const tick=()=>new Promise(resolve=>setImmediate(resolve));

async function testChat(){
  const {window:w}=new JSDOM(`
    <style>
      .side-bar,.bottom-menu{display:block}
      .chat-item__time,.chat-item__pure,.xhs-im-input-bar-editor,.xhs-im-input-bar-action-btn{color:black}
      .xhs-im-input-bar-action-btn-active{color:red}
      .chat-item__bubble--image{background:transparent}
      html[dark] .chat-item__bubble--me{background:#4790f5}
      .login input{color:green;background:white}
    </style>
    <nav class="side-bar"></nav><nav class="bottom-menu"></nav>
    <section class="xhs-im-chat-window">
      <div class="chat-item__time">12:30</div>
      <div class="xhs-im-msg-list__time-divider">12:45</div>
      <div class="chat-item__pure">系统提示</div>
      <div class="chat-item__bubble chat-item__bubble--me">消息</div>
      <div class="chat-item__bubble chat-item__bubble--image"><img></div>
      <div class="xhs-im-input-bar">
        <div class="xhs-im-input-bar-editor" contenteditable="true" data-placeholder="发消息..."></div>
        <button class="xhs-im-input-bar-action-btn"><svg></svg></button>
        <button class="xhs-im-input-bar-action-btn xhs-im-input-bar-action-btn-active"></button>
      </div>
    </section>
    <form class="login"><input></form>`,
    {url:'https://www.xiaohongshu.com/chat',runScripts:'outside-only'});
  const d=w.document,root=d.documentElement,style=sel=>w.getComputedStyle(d.querySelector(sel));
  w.localStorage.setItem('theme','light');
  w.eval(source);
  const api=w.__brData;
  const set=opts=>{Object.assign(api,opts);api.silence()};
  set({inbox:true,dark:true});
  assert(root.hasAttribute('dark'));
  assert.equal(style('.bottom-menu').display,'none');
  assert.equal(style('.chat-item__bubble--me').backgroundColor,'rgb(71, 144, 245)');
  assert.equal(style('.chat-item__bubble--image').backgroundColor,'rgba(0, 0, 0, 0)');
  for(const sel of ['.chat-item__time','.xhs-im-msg-list__time-divider','.chat-item__pure']){
    assert.equal(style(sel).color,'rgb(180, 185, 198)',sel);
  }
  assert.equal(style('.xhs-im-input-bar-editor').color,'rgb(244, 245, 247)');
  assert.equal(style('.xhs-im-input-bar-action-btn').color,'rgb(220, 224, 235)');
  assert.equal(style('.xhs-im-input-bar-action-btn-active').color,'rgb(255, 0, 0)');
  assert.equal(style('.login input').color,'rgb(0, 128, 0)');
  assert.equal(style('.login input').backgroundColor,'rgb(255, 255, 255)');
  const darkSheet=d.getElementById('__br_dark');
  // jsdom does not paint pseudo-elements. Inspect the parsed placeholder rules.
  for(const sel of ['.xhs-im-input-bar-editor:empty::before','textarea::placeholder']){
    assert([...darkSheet.sheet.cssRules].some(r=>r.selectorText.includes(sel)&&r.style.color==='#b4b9c6'));
  }
  root.removeAttribute('dark');
  await tick();
  assert(root.hasAttribute('dark'),'restore shell theme after site hydration');
  assert.equal(d.getElementById('__br_dark'),darkSheet);
  set({fullSite:true,official:true,inbox:false});
  assert(root.hasAttribute('dark'));
  assert.equal(style('.side-bar').display,'block');
  assert.equal(style('.bottom-menu').display,'block');
  assert.equal(d.querySelector('#__br_chrome,#__br_chat'),null);
  set({fullSite:false,dark:false});
  assert.equal(style('.side-bar').display,'none');
  assert.equal(d.getElementById('__br_dark'),null);
  assert.equal(style('.chat-item__time').color,'rgb(0, 0, 0)');
  root.setAttribute('dark','');
  await tick();
  assert(!root.hasAttribute('dark'));
  set({dark:true});
  set({official:false});
  assert(!root.hasAttribute('dark'),'restore original light site');
  root.setAttribute('dark','saved');
  set({official:true,dark:false});
  assert(!root.hasAttribute('dark'));
  set({official:false});
  await tick();
  assert.equal(root.getAttribute('dark'),'saved');
  assert.equal(w.localStorage.getItem('theme'),'light');
  assert.equal(w.localStorage.length,1);
  assert.equal(d.cookie,'');
  w.close();

  const live=new JSDOM('<div id="live-layout"></div>',{
    url:'https://www.xiaohongshu.com/livestream/room',runScripts:'outside-only'
  }).window;
  live.eval(source);
  const fit=live.document.getElementById('__br_live_fit').sheet;
  Object.assign(live.__brData,{official:true,fullSite:true});
  live.__brData.silence();
  assert.equal(fit.disabled,true,'restore original live navigation and comments in full site');
  live.__brData.fullSite=false;
  live.__brData.silence();
  assert.equal(fit.disabled,false,'restore native live player layout');
  live.__brData.official=false;
  live.close();
  console.log('OK IM contrast / native palette / theme restore / full site');
}
testChat().catch(e=>{console.error(e);process.exitCode=1});
