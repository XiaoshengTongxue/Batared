const {JSDOM}=require('jsdom'),assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path');
const src=fs.readFileSync(path.join(__dirname,'official-data.source.js'),'utf8');
const body='不要吵架，运气也是实力的一部分，请友好评论！！！';
function fixture(duplicate=false){
 const item=(id,user,text)=>'<div data-comment-id="'+id+'" class="comment-item"><span class="author"><span class="name">'+user+'</span></span><div class="content">'+text+'</div><button class="reply">回复</button></div>';
 const w=new JSDOM('<div id="noteContainer"><div class="comments-container">'+item('one','Momo',body)+(duplicate?item('two','Momo',body):item('two','Other','Other reply'))+'</div><div class="engage-bar"><textarea placeholder="说点什么"></textarea><button>发送</button></div></div><div id="portal"></div>',{url:'https://www.xiaohongshu.com/explore/n',runScripts:'outside-only'}).window;
 w.HTMLElement.prototype.getClientRects=function(){return this.closest('[hidden]')?[]:[{}]};w.HTMLElement.prototype.scrollIntoView=()=>{};
 w.eval(src);const d=w.document,api=w.__brData,c=api.get('note',true).note.comments[0];
 const req={...c,url:w.location.href,body:'测试原生回复',token:'T'};
 return {w,d,api,req};
}
function panel(d,quote,where='portal',combined=false){
 const root=where==='portal'?d.querySelector('#portal'):d.querySelector('.engage-bar');
 root.innerHTML='<div class="actual-comment-popup"><div class="preview">'+(combined?'<div>回复 Momo<br>'+quote+'</div>':'<div>回复 Momo</div><div>'+quote+'</div>')+'</div><div class="input-shell"><div contenteditable="" role="textbox"></div><span>😀</span></div><div class="bar"><button disabled>发送</button><button>取消</button></div></div>';
 return root.querySelector('.actual-comment-popup');
}
for(const [where,combined] of [['portal',false],['inside',false],['portal',true]]){
 const {w,d,api,req}=fixture();let posts=0,topPosts=0;
 d.querySelector('.engage-bar button').onclick=()=>topPosts++;
 d.querySelector('.reply').onclick=()=>{};
 assert(api.act('commentReply',JSON.stringify(req)));
 assert.equal(api.replyStatus('T').phase,'prepare');
 const box=panel(d,body,where,combined),editor=box.querySelector('[contenteditable]'),send=box.querySelector('button');
 send.onclick=()=>posts++;
 assert.equal(api.replyStatus('T').phase,'filled',where+' combined='+combined);
 assert.equal(editor.textContent,req.body);assert.equal(posts,0);
 assert.equal(api.replyStatus('T').phase,'filled');send.disabled=false;
 assert.equal(api.replyStatus('T').phase,'clicked');assert.equal(posts,1);assert.equal(topPosts,0);
 assert.equal(api.replyStatus('T').phase,'clicked');assert.equal(posts,1);w.close();
}
{
 const {w,d,api,req}=fixture();let posts=0;
 assert(api.act('commentReply',JSON.stringify(req)));
 const box=panel(d,'另一条评论');box.querySelector('button').disabled=false;box.querySelector('button').onclick=()=>posts++;
 assert.equal(api.replyStatus('T').phase,'prepare');assert.equal(posts,0);
 assert(api.replyCancel('T'));w.close();
}
{
 const {w,d,api,req}=fixture(true);let posts=0;
 assert(api.act('commentReply',JSON.stringify(req)));
 const box=panel(d,body);box.querySelector('button').disabled=false;box.querySelector('button').onclick=()=>posts++;
 assert.equal(api.replyStatus('T').phase,'prepare','same author and body on distinct comments cannot be assumed');
 assert.equal(posts,0);w.close();
}
{
 const {w,d,api,req}=fixture();
 const box=panel(d,body);let clicked=0;box.querySelector('button').disabled=false;box.querySelector('button').onclick=()=>clicked++;
 assert(api.act('commentReply',JSON.stringify(req)));assert.equal(api.replyStatus('T').phase,'filled');
 box.querySelector('.preview').innerHTML='<div>回复 Other</div><div>'+body+'</div>';
 assert.equal(api.replyStatus('T').phase,'filled');assert.equal(clicked,0);w.close();
}
{
 const {w,d,api,req}=fixture();let posts=0;
 assert(api.act('commentReply',JSON.stringify(req)));
 const box=panel(d,'另一条评论','inside');box.querySelector('.preview div').className='reply-target';
 box.querySelector('button').disabled=false;box.querySelector('button').onclick=()=>posts++;
 assert.equal(api.replyStatus('T').phase,'prepare','name alone cannot override mismatched quote within note');
 assert.equal(posts,0);w.close();
}
console.log('PASS screenshot-matched quoted reply composer: portal, nested, combined text, wrong quote, duplicate identity, changed target, no top-level or duplicate submit');
