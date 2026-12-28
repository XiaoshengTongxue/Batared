/* Legacy WebView: a deliberately small public-feed reader. Does not replace the
 * main adapter on modern engines. Reads only rendered cards; no app state, network
 * requests, account identifiers, hidden payloads, login actions or CAPTCHA handling. */
(function () {
  'use strict';
  if (!window.document || !document.documentElement ||
      location.origin !== 'https://www.xiaohongshu.com' || window.__brData) return;
  var boot = Date.now(), last = '', sequence = 0;
  var roots = '.feeds-container,.feed-container,.explore-container';
  var cards = 'section.note-item,.note-item[data-index],.feeds-container .note-item,.feed-container .note-item';
  var login = '.login-modal,.login-container,.login-mask,[class*="login-modal"]';
  var verify = '.captcha-container,#captcha-container,.verify-container,[class*="captcha-modal"],[class*="verify-modal"]';
  var omitted = '[hidden],[aria-hidden="true"],[inert],.hidden,.inactive,[data-state="inactive"],.note-detail-mask,.note-detail,.recommend-container,.comment-item';
  function each(selector, root) {
    if (!root) root = document;
    return Array.prototype.slice.call(root.querySelectorAll(selector));
  }
  function first(selector, root) { return (root || document).querySelector(selector); }
  function matches(n,s) {
    if (!n || n.nodeType !== 1) return false;
    var f=n.matches || n.webkitMatchesSelector || n.msMatchesSelector;
    return !!f && f.call(n,s);
  }
  function rendered(n, restricted) {
    if (!n || !n.getClientRects().length) return false;
    for (var p=n; p && p.nodeType===1; p=p.parentElement) {
      if (restricted && matches(p,omitted)) return false;
      if (!restricted && matches(p,'[hidden],[aria-hidden="true"],.hidden')) return false;
      var cs=getComputedStyle(p);
      if(cs && (cs.display==='none'||cs.visibility==='hidden'||cs.visibility==='collapse'||cs.opacity==='0')) return false;
    }
    return true;
  }
  function anyRendered(selector, restricted) {
    return each(selector).some(function(n){return rendered(n,restricted);});
  }
  function text(n) {
    if (!rendered(n,true)) return '';
    return (n.innerText || n.textContent || '').trim().slice(0,500);
  }
  function field(selector, root) {
    var nodes=each(selector,root);
    for(var i=0;i<nodes.length;i++) {var s=text(nodes[i]);if(s)return s;}
    return '';
  }
  function feedPath() { return /^\/explore\/?$/.test(location.pathname); }
  function gates() {
    var v=/\/(?:captcha|verify)(?:\/|$)/i.test(location.pathname)||anyRendered(verify,false);
    var b=v||/\/(?:login|signin)(?:\/|$)/i.test(location.pathname)||anyRendered(login,false);
    return {blocked:b,verify:v,guest:anyRendered('.side-bar .login-btn,.side-bar-component.login-btn',false)};
  }
  function image(n) {
    if(!rendered(n,true))return '';
    // Do not consult hidden lazy-load data-* fields or infer missing CDN addresses.
    var s=n.currentSrc || n.src || '';
    return /^https:\/\//i.test(s)?s:'';
  }
  function renderedLink(n, pattern) {
    return n && rendered(n,true) && n.origin===location.origin && pattern.test(n.pathname);
  }
  function row(n) {
    if(!rendered(n,true))return null;
    var ls=each('a[href]',n).filter(function(a) {
      return renderedLink(a,/^\/(?:explore|discovery\/item|red_video|search_result(?:_ai)?)\/[A-Za-z0-9_-]+\/?$/);
    });
    if(!ls.length)return null;
    var a=ls.filter(function(x){return matches(x,'.cover')&&x.search;})[0]||
      ls.filter(function(x){return matches(x,'.cover');})[0]||ls[0];
    var img=each('img',a).filter(function(x){return !!image(x);})[0];
    if(!img)img=each('.cover img,.note-cover img,.cover-image img,img.cover,img.note-cover',n).filter(function(x){return !!image(x);})[0];
    var cover=image(img), title=field('.footer .title,.title,.note-title,.note-name',n);
    if(!title&&img&&rendered(img,true))title=(img.alt||'').trim().slice(0,500);
    // An empty skeleton is not a note.
    if(!title&&!cover)return null;
    var avatar=each('.author-avatar,.author img',n).filter(function(x){return !!image(x);})[0];
    var profile=each('a[href*="/user/profile/"]',n).filter(function(x){
      return renderedLink(x,/^\/user\/profile\/[A-Za-z0-9_-]+\/?$/);
    })[0];
    var box=img&&img.getBoundingClientRect(), ratio=box&&box.height>0?Math.max(.66,Math.min(1.8,box.width/box.height)):.8;
    var video=anyWithin('.play-icon,.video-icon,.video-play-icon,.video-duration,[data-type="video"],video',n)||
      /^\/red_video\//.test(a.pathname)||n.getAttribute('data-type')==='video';
    return {id:'compat-'+(++sequence),key:a.pathname.replace(/\/$/,''),url:a.href,
      title:title,cover:cover,author:field('.author .name,.author .username,.author-wrapper .name',n),
      avatar:image(avatar),profile:profile?profile.href:'',
      likes:field('.like-wrapper .count,.like-count,.like-num,.like-wrapper .like-text',n),
      video:video,ad:anyWithin('.ad-tag,.ads-mark,.advertisement',n),ratio:ratio};
  }
  function anyWithin(selector,n) {
    return each(selector,n).some(function(x){return rendered(x,true);});
  }
  function feed() {
    var seen=Object.create(null), out=[], containers=each(roots).filter(function(n){return rendered(n,true);});
    // Scope solely to a rendered feed; avoid unrelated recommendations or profile grids.
    containers.forEach(function(root) {
      each(cards,root).forEach(function(card) {
        var data=row(card);
        if(data&&!seen[data.key]) {seen[data.key]=true;out.push(data);}
      });
    });
    return out;
  }
  function finish(out,force) {
    var sig=JSON.stringify(out);
    if(!force&&sig===last)return null;
    last=sig;return out;
  }
  function get(type,force) {
    try {
      var g=gates(),out={path:location.pathname,ready:document.readyState!=='loading',blocked:g.blocked,verify:g.verify,guest:g.guest,compatVersion:1,rows:[]};
      if(g.blocked||g.verify)return finish(out,force);
      if(type==='note') {out.unavailable=true;return finish(out,force);}
      if(type!=='feed'||!feedPath()) {out.adapterError=true;return finish(out,force);}
      sequence=0;out.rows=feed();
      if(!out.rows.length) {
        // Hydration and delayed DOM may still arrive. Never substitute historical or fabricated rows.
        if(!out.ready||Date.now()-boot<6500)out.pending=true;
        else out.adapterError=true;
      }
      return finish(out,force);
    } catch(e) {
      return {path:location.pathname,adapterError:true,compatVersion:1};
    }
  }
  function act(op,arg) {
    if(op!=='more'||arg!=='feed'||!feedPath()||api.official)return false;
    var g=gates();
    if(g.blocked||g.verify||!feed().length)return false;
    var containers=each(roots).filter(function(n){return rendered(n,true);});
    if(!containers.length)return false;
    // Ordinary scroll of the official document, when the native list asks for pagination.
    var n=containers[0];
    for(var p=n;p && p!==document.body;p=p.parentElement) {
      var s=getComputedStyle(p);
      if(p.scrollHeight>p.clientHeight+2 && /auto|scroll/.test(s.overflowY)) {
        p.scrollTop=p.scrollHeight;return true;
      }
    }
    window.scrollTo(0,Math.max(document.body.scrollHeight,document.documentElement.scrollHeight));
    return true;
  }
  function silence() {
    if(api.official)return;
    each('video,audio').forEach(function(v){if(!v.paused&&typeof v.pause==='function')try{v.pause();}catch(e){}});
  }
  function no(){return false;}
  var api={compatVersion:1,official:false,dark:false,fullSite:false,inbox:false,get:get,act:act,
    silence:silence,mediaHint:no,chatControl:function(){return 'unavailable';},inThread:no,
    filters:function(){return [];},replyCancel:no,replyStatus:function(){return {status:'unavailable'};}};
  window.__brData=api;
  document.addEventListener('play',silence,true);
  silence();
}());
