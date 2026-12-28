
const {JSDOM}=require('jsdom'),assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path');
const src=fs.readFileSync(process.env.BATARED_ADAPTER||path.join(__dirname,'official-data.source.js'),'utf8');
function setup() {
 const w=new JSDOM('<div id="noteContainer"><div class="comments-container"><div data-comment-id="one" class="comment-item"><span class="author">Alice</span><span class="content">Original</span><button class="reply">回复</button></div><div data-comment-id="other" class="comment-item"><span class="author">Bob</span><span class="content">Other text</span><button class="reply">回复</button></div></div><div class="engage-bar"><textarea placeholder="说点什么"></textarea><button>发送</button></div></div>',{url:'https://www.xiaohongshu.com/explore/n',runScripts:'outside-only'}).window;
 w.HTMLElement.prototype.getClientRects=function(){return this.closest('[hidden]')?[]:[{}]};w.HTMLElement.prototype.scrollIntoView=()=>{};
 w.eval(src);
 return {w,d:w.document,api:w.__brData};
}
function req(x,token){return {...x.api.get('note',true).note.comments[0],url:x.w.location.href,body:'Native reply',token};}
{
 const x=setup(),{w,d,api}=x;let clicks=0,posts=0,inputEvents=0;
 let p=req(x,'a');const original=d.querySelector('[data-comment-id=one] .reply');
 original.onclick=()=>{clicks++};
 // Native clicked "Send"; official mount is delayed. Polling must not post
 // in the ordinary top-level comment composer.
 assert(api.act('commentReply',JSON.stringify(p)));assert.equal(clicks,1);
 assert.equal(api.replyStatus('a').phase,'prepare');
 // Recreate target DOM with a new transient ref; stable comment key resolves it.
 const old=d.querySelector('[data-comment-id=one]');old.outerHTML=old.outerHTML;
 api.get('note',true);
 d.querySelector('.engage-bar').innerHTML='<div class="comment-editor"><div class="input-wrapper"><div contenteditable="true"><p data-placeholder="回复 @Alice…"></p></div></div><button disabled>发送</button></div>';
 const editor=d.querySelector('[contenteditable]'),send=d.querySelector('.comment-editor button');
 editor.addEventListener('input',()=>inputEvents++);
 send.onclick=()=>posts++;
 assert.equal(api.replyStatus('a').phase,'filled');assert.equal(editor.textContent,'Native reply');assert.equal(inputEvents,1);assert.equal(posts,0);
 assert.equal(api.replyStatus('a').phase,'filled');assert.equal(posts,0);
 send.disabled=false;
 assert.equal(api.replyStatus('a').phase,'clicked');assert.equal(posts,1);
 assert.equal(api.replyStatus('a').phase,'clicked');assert.equal(posts,1);
 assert(api.act('commentReply',JSON.stringify(p)));assert.equal(clicks,1);
 assert.equal(api.replyStatus('a').phase,'clicked');assert.equal(posts,1);w.close();
}
{
 const x=setup(),{w,d,api}=x;let posts=0;
 d.querySelector('.engage-bar button').onclick=()=>posts++;
 const p=req(x,'b');d.querySelector('.reply').onclick=()=>{d.querySelector('textarea').placeholder='回复 Alice2';};
 assert(api.act('commentReply',JSON.stringify(p)));assert.equal(api.replyStatus('b').phase,'prepare');assert.equal(posts,0);
 d.querySelector('textarea').placeholder='回复 Bob';
 assert.equal(api.replyStatus('b').phase,'prepare');assert.equal(posts,0);
 d.querySelector('textarea').placeholder='回复 Alice';
 assert.equal(api.replyStatus('b').phase,'filled');
 d.querySelector('textarea').placeholder='回复 Bob';assert.equal(api.replyStatus('b').phase,'filled');assert.equal(posts,0);
 assert(api.replyCancel('b'));assert.equal(api.replyStatus('b').phase,'cancelled');assert.equal(posts,0);w.close();
}
{
 const x=setup(),{w,d,api}=x;
 const p=req(x,'c');d.querySelector('textarea').value='已有草稿';d.querySelector('.reply').onclick=()=>d.querySelector('textarea').placeholder='回复 Alice';
 assert(api.act('commentReply',JSON.stringify(p)));const st=api.replyStatus('c');assert.equal(st.phase,'failed');assert.equal(st.reason,'draft');assert.equal(d.querySelector('textarea').value,'已有草稿');w.close();
}
{
 const x=setup(),{w,d,api}=x;const p=req(x,'d');let posts=0;
 d.querySelector('.engage-bar button').onclick=()=>posts++;
 d.querySelector('textarea').placeholder='回复 Alice'; // stale target predates click
 assert(api.act('commentReply',JSON.stringify(p)));assert.equal(api.replyStatus('d').phase,'prepare');assert.equal(posts,0);
 w.history.pushState({},'','/explore/other');assert.equal(api.replyStatus('d').phase,'failed');assert.equal(posts,0);
 w.close();
}
{
 const x=setup(),{w,d,api}=x;let posts=0;
 const payload=req(x,'chip');d.querySelector('.reply').onclick=()=>{d.querySelector('.engage-bar').innerHTML='<div class="comment-editor"><span class="reply-user">@Alice</span><div class="ProseMirror" contenteditable="true"><p><br></p></div><button>发送</button></div>';d.querySelector('.comment-editor button').onclick=()=>posts++};
 assert(api.act('commentReply',JSON.stringify(payload)));assert.equal(api.replyStatus('chip').phase,'filled');
 assert.equal(d.querySelector('.ProseMirror p').textContent,'Native reply');
 d.querySelector('.reply-user').remove();assert.equal(api.replyStatus('chip').phase,'clicked');assert.equal(posts,1);w.close();
}
{
 const x=setup(),{w,d,api}=x;let posts=0;
 const p=req(x,'generic');d.querySelector('.reply').onclick=()=>d.querySelector('textarea').placeholder='回复';
 assert(api.act('commentReply',JSON.stringify(p)));assert.equal(api.replyStatus('generic').phase,'prepare');assert.equal(posts,0);w.close();
}
console.log('PASS native reply transaction: delayed mount, rerendered stable id, contenteditable, disabled send, exact target, draft, stale target, cancellation, no duplicate');

