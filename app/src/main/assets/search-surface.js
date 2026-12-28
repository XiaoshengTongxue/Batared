/* Search-only observations of the visible official document.
 * This does not modify the feed bridge or request data from a private API.
 * Only a user-submitted query may operate a visible official search form. */
(function(){
 if(window.__brSearchSampler308)return window.__brSearchSampler308;
 var changed=true,lastScan=0,lastOutput='',lastPending=true,lastSize='';
 // A cheap invalidation signal; stable samples do not traverse/reparse the live DOM.
 var mark=function(){changed=true;};
 if(typeof MutationObserver==='function')new MutationObserver(mark).observe(document.documentElement,{subtree:true,childList:true,characterData:true,attributes:true,attributeFilter:['class','style','hidden','aria-hidden','aria-selected','aria-busy','data-state','src','srcset','data-src','data-original','data-lazy-src','href','data-query','data-search-keyword','data-keyword','data-empty','data-no-more']});
 window.addEventListener('resize',mark);window.addEventListener('popstate',mark);window.addEventListener('hashchange',mark);
 document.addEventListener('load',mark,true);document.addEventListener('input',mark,true);document.addEventListener('scroll',mark,true);
 return window.__brSearchSampler308=function(mode, force, term, section){
 'use strict';
 if(location.origin!=='https://www.xiaohongshu.com'||!window.__brData)return mode==='sample'?null:false;
 var bridge=window.__brData;
 var inputs='.search-container input,.search-input-container input,input.search-input,input#search-input,input#searchInput,.search-input input,input[type="search"],input[placeholder*="搜索"],input[aria-label*="搜索"],input[placeholder*="Search"]';
 var scopes='.search-result-container,.search-result-page,.search-page,.search-result-layout,.search-results,.search-results-list,[data-testid="search-results"],[data-search-results]';
 var hidden='[hidden],[inert],[aria-hidden="true"],[data-state="inactive"],.inactive,.hidden,.note-detail-mask,.recommend-container,.side-bar,.sidebar';
 var notePath=/^\/(?:(?:explore|search_result(?:_ai)?|red_video|discovery\/item)\/[^/]+|user\/profile\/[^/]+\/[^/]+)\/?$/;
 var userPath=/^\/user\/profile\/[^/]+\/?$/;
 var resultPath=/^\/search_result(?:_ai)?\/?$/;
 function all(select,root){return Array.prototype.slice.call((root||document).querySelectorAll(select));}
 function one(select,root){return (root||document).querySelector(select);}
 function shown(n){
   if(!n||!n.getClientRects||!n.getClientRects().length||n.closest(hidden))return false;
   var s=getComputedStyle(n);return s.display!=='none'&&s.opacity!=='0'&&s.visibility!=='hidden'&&s.visibility!=='collapse';
 }
 function inPane(n){
   if(!shown(n))return false;
   var r=n.getBoundingClientRect(),clip=n.closest('.reds-tab-pane-list');
   if(!r.width)return true;
   var bounds=clip?clip.getBoundingClientRect():null,left=bounds&&bounds.width?bounds.left:0,right=bounds&&bounds.width?bounds.right:innerWidth;
   return r.right>left&&r.left<right;
 }
 function text(n){return n?String(n.innerText||n.textContent||'').trim().slice(0,500):'';}
 function norm(v){
   var x=String(v||'');try{x=x.normalize('NFKC');}catch(e){}
   return x.toLowerCase().replace(/\s+/g,' ').trim();
 }
 function decoded(v){try{return /%[0-9a-f]{2}/i.test(v)?decodeURIComponent(v):v;}catch(e){return v;}}
 function query(search){
   var p=String(search||'').replace(/^\?/,'').split('&');
   for(var i=0;i<p.length;i++){
     var at=p[i].indexOf('='),k=at<0?p[i]:p[i].slice(0,at);
     if(!/^(keyword|query|q|searchWord)$/.test(k))continue;
     var raw=at<0?'':p[i].slice(at+1).replace(/\+/g,' ');
     try{return decodeURIComponent(raw);}catch(e){return raw;}
   }
   return '';
 }
 function route(){
   var path=location.pathname,kw=query(location.search),hash=String(location.hash||'').replace(/^#!?/,'');
   if((path==='/'||/^\/explore\/?$/.test(path)||resultPath.test(path))&&/^\/search_result(?:_ai)?(?:\/)?(?:\?|$)/.test(hash)){
     var i=hash.indexOf('?');path=i<0?hash:hash.slice(0,i);kw=i<0?kw:query(hash.slice(i+1))||kw;
   }
   return {path:path,keyword:kw};
 }
 function gate(){
   var actual=location.pathname;
   var verify=/\/(?:captcha|verify|verification)(?:\/|$)/i.test(actual)||all('.captcha-container,#captcha-container,.verify-container,[data-testid="captcha"]').some(shown);
   var blocked=verify||/\/(?:login|website-login)(?:\/|$)/i.test(actual)||all('.login-modal,.login-container,.login-mask,[class*="login-modal"]').some(shown);
   var restriction=/^\/website-login\/(?:error|restriction|blocked)(?:\/|$)/.test(actual);
   return {blocked:blocked,verify:verify,restricted:restriction};
 }
 function input(){
   return all(inputs).find(function(n){return shown(n)&&!n.disabled&&!n.readOnly&&!n.closest('.note-item,.note-card,.comment-input,.message-input');})||null;
 }
 function searchButton(field){
   if(!field)return null;
   var scope=field.closest('form,.search-container,.search-input-container,.search-wrapper,.search-box,.search-bar,.search-input,.header-search');
   if(!scope||scope===field)scope=field.parentElement;
   for(var depth=0;scope&&scope!==document.body&&depth<3;depth++,scope=scope.parentElement){
     var button=all('button[type="submit"],.search-icon,.search-btn,.search-button,button[aria-label*="搜索"],[role="button"][aria-label*="搜索"],[class*="search-icon"]',scope).find(function(n){
       return shown(n)&&typeof n.click==='function'&&!n.disabled&&n.getAttribute('aria-disabled')!=='true'&&!n.closest('.note-item,.note-card,.search-history,.search-suggestion');
     });
     if(button)return button;
     if(scope.tagName==='FORM')return null;
   }
   return null;
 }
 function canSubmit(field){return !!field&&(!!searchButton(field)||!!field.closest('form'));}
 function submit(field,value){
   var g=gate(),p=route();
   if(g.blocked||!canSubmit(field)||!String(value||'').trim()||!(resultPath.test(p.path)||p.path==='/'||/^\/explore\/?$/.test(p.path)))return false;
   var setter=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value');
   if(!setter||!setter.set)return false;
   setter.set.call(field,value);
   field.dispatchEvent(new Event('input',{bubbles:true}));field.dispatchEvent(new Event('change',{bubbles:true}));
   var button=searchButton(field),form=field.closest('form');
   if(button){button.click();return true;}
   if(form&&typeof form.requestSubmit==='function'){form.requestSubmit();return true;}
   return false;
 }
 if(mode==='submit'){mark();return submit(input(),term);}
 var now=performance.now(),size=innerWidth+'x'+innerHeight+'|'+location.href;
 // Pending tabs/filters require periodic checks even in an unchanged DOM. A slow
 // page that adds covers via image events or text/style hydration invalidates us.
 if(mode==='sample'&&!force&&!changed&&size===lastSize&&now-lastScan<(lastPending?850:3000))return null;
 lastScan=now;lastSize=size;changed=false;
 var g=gate(),p=route(),field=input(),inputValue=field?String(field.value||'').trim():'';
 var visibleScopes=all(scopes).filter(inPane);
 // There can be one independent results-list per masonry column. Retain all
 // disjoint visible result scopes, but never include the site's side/recommendation panes.
 var roots=visibleScopes.filter(function(n){return !visibleScopes.some(function(parent){return parent!==n&&parent.contains(n);});});
 var explicitScope=roots[0]||null;
 if(!roots.length)roots=[document];
 function scoped(select){var out=[];roots.forEach(function(root){all(select,root).forEach(function(n){if(out.indexOf(n)<0)out.push(n);});});return out;}
 var marker='',markerConflict=false;
 if(explicitScope){
   var marked=visibleScopes.filter(function(n){return n.matches('[data-search-keyword],[data-query],[data-keyword]');});
   marked.forEach(function(n){
     if(!shown(n))return;
     var value=n.getAttribute('data-search-keyword')||n.getAttribute('data-query')||n.getAttribute('data-keyword')||'';
     if(value){if(marker&&norm(marker)!==norm(value))markerConflict=true;else marker=value;}
   });
 }
 function urlOf(a){try{var u=new URL(a.href,location.href);return u.origin===location.origin?u:null;}catch(e){return null;}}
 function realLinks(selector,regex){
   return scoped(selector).filter(function(a){var u=urlOf(a);return inPane(a)&&!a.closest('nav,header,.search-history,.search-suggestion')&&u&&regex.test(u.pathname);});
 }
 var noteLinks=realLinks('a[href*="/explore/"],a[href*="/search_result/"],a[href*="/search_result_ai/"],a[href*="/discovery/item/"],a[href*="/red_video/"],a[href*="/user/profile/"]',notePath);
 // Prefer the actual cover link (including its site-supplied navigation params).
 function distinct(links){var byKey={};links.forEach(function(a){var u=urlOf(a),key=u.pathname.replace(/\/$/,'');var old=byKey[key];if(!old||(!urlOf(old).search&&u.search)||(a.matches('.cover')&&!old.matches('.cover')&&(!!u.search||!urlOf(old).search)))byKey[key]=a;});return Object.keys(byKey).map(function(k){return byKey[k];});}
 noteLinks=distinct(noteLinks);
 var profileLinks=realLinks('a[href*="/user/profile/"]',userPath).filter(function(a){
   return !a.closest('.note-item,.note-card,.search-note-card,[data-note-id],.author,.comment-item,header,.search-history')&&!!a.closest('.user-list,.search-user-list,.users-container,.user-card,.user-item,.search-user-item,.user-result-item,.search-user-card,[data-user-id]');
 });
 profileLinks=distinct(profileLinks);
 var previous=window.__brSearchEvidence||{};
 var currentTerm=norm(p.keyword||inputValue),matchesTerm=norm(term),isUser=section==='用户';
 var pageEnd=!!explicitScope&&scoped('.no-more,.list-end,.end-text,.end-container,[data-no-more="true"]').some(function(n){
   return shown(n)&&!n.closest('.note-item,.note-card,.search-note-card,.user-item')&&/^(?:[—－\s-]*)(?:没有更多(?:了|内容|笔记|结果|用户)?|已经到底了|到底了|全部加载完毕|已加载全部|no more(?: results| items)?|the end)(?:[。！!—－\s-]*)$/i.test(text(n));
 });
 var loading=!!explicitScope&&scoped('[aria-busy="true"],.search-loading,.loading-spinner,.skeleton,.loading').some(shown);
 // This is ordinary UI scrolling/clicking inside the *current* official result
 // list; it never invokes an API, changes a query, or crosses a gate.
 if(mode==='more'){
   function motion(state,max,top){return {state:state,range:max||0,top:top||0};}
   if(g.blocked||markerConflict||!resultPath.test(p.path)||!matchesTerm||
       (currentTerm!==matchesTerm&&norm(decoded(p.keyword))!==matchesTerm)||
       (inputValue&&norm(inputValue)!==matchesTerm)||(marker&&norm(marker)!==matchesTerm))return motion('blocked');
   if(pageEnd)return motion('end');
   if(loading)return motion('busy');
   var links=isUser?profileLinks:noteLinks,nodes=[],scrolling=document.scrollingElement||document.documentElement;
   function candidate(n){if(!n||nodes.indexOf(n)>=0||n.clientHeight<24||n.scrollHeight<=n.clientHeight+1)return;nodes.push(n);}
   links.forEach(function(a){
     for(var n=a.parentElement;n&&n!==document.body;n=n.parentElement){
       if(/auto|scroll|overlay/.test(getComputedStyle(n).overflowY))candidate(n);
     }
   });
   if(explicitScope)roots.forEach(function(n){if(/auto|scroll|overlay/.test(getComputedStyle(n).overflowY))candidate(n);});
   candidate(scrolling);
   // Choose the actual scrollable ancestor containing the most result anchors.
   // A sidebar never becomes a target; prefer the nearer list on a tie.
   nodes.sort(function(a,b){return links.filter(function(x){return b.contains(x);}).length-links.filter(function(x){return a.contains(x);}).length;});
   for(var i=0;i<nodes.length;i++){
     var box=nodes[i],max=box.scrollHeight-box.clientHeight,top=box.scrollTop||0;
     if(max-top<=2)continue;
     var next=Math.min(max,top+Math.max(32,Math.round(box.clientHeight*.90)));
     if(box===scrolling)window.scrollTo(0,next);else box.scrollTop=next;
     mark();
     return motion(next>=max-2?'edge':'step',Math.round(max),Math.round(next));
   }
   if(explicitScope){
     var more=scoped('button,[role="button"],a.load-more,.load-more,.search-load-more,[data-action="load-more"]').find(function(n){
       return shown(n)&&!n.disabled&&n.getAttribute('aria-disabled')!=='true'&&!n.closest('.note-item,.note-card,.search-note-card,.user-item,nav,header')&&
       /^(加载更多(?:笔记|结果|用户)?|查看更多(?:笔记|结果|用户)?|Load more|More results)$/i.test(text(n));
     });
     if(more){more.click();mark();return motion('button');}
   }
   return motion('none');
 }
 var evidence=p.path+'|'+p.keyword+'|'+inputValue+'|'+marker+'|'+noteLinks.map(function(a){return urlOf(a).pathname;}).join(',')+'|'+profileLinks.map(function(a){return urlOf(a).pathname;}).join(',');
 // Force the legacy bridge only for an actual invalidation. Its null result
 // cannot suppress new modern rows whose links stayed the same while images
 // hydrated; read the supplemental cards on every relevant invalidation.
 var data=bridge.get('search',true);
 if(!data)return null;
 previous.evidence=evidence;
 window.__brSearchEvidence=previous;
 function output(data){
   lastPending=!!data.pending||(!data.rows.length&&!data.empty&&!data.blocked);
   data.searchMetrics={scopes:explicitScope?roots.length:0,links:noteLinks.length,users:profileLinks.length,rows:data.rows.length,loading:loading?1:0,end:data.pageEnd?1:0,ms:Math.round(performance.now()-now),vw:innerWidth,vh:innerHeight};
   // A fresh explicit refresh/action may need to finish an empty or unchanged
   // state. Ignore performance-only changes in signatures.
   var sig=JSON.stringify([data.path,data.rawQuery,data.searchInput,data.searchResultKeyword,data.pending,data.searchStale,data.blocked,data.verify,data.searchRestricted,data.pageEnd,data.empty,data.tabs,data.tab,data.filterResult,data.rows]);
   if(!force&&sig===lastOutput)return null;
   lastOutput=sig;return data;
 }
 if(g.blocked){
   data.blocked=true;data.verify=!!g.verify||!!data.verify;data.searchRestricted=!!g.restricted;
   data.rows=[];data.empty='';data.pending=false;return output(data);
 }
 if(data.blocked||data.verify){data.rows=[];return output(data);}
 data.path=p.path;data.rawQuery=p.keyword;data.query=decoded(p.keyword);
 data.searchInput=inputValue;data.searchResultKeyword=marker;data.searchScope=!!explicitScope;
 data.searchReady=canSubmit(field)&&document.readyState!=='loading';
 if(!resultPath.test(p.path)){data.rows=[];return output(data);}

 // On a real search page keep the shared adapter's visible rows, but never admit
 // unrelated recommendations or a stale previous route. New result-card names
 // are read only within an explicit visible search result container.
 var rows=Array.isArray(data.rows)?data.rows:[];
 if(explicitScope)data.pageEnd=pageEnd;
 var tabs=Array.isArray(data.tabs)?data.tabs:[];
 var active=tabs[data.tab]||'';
 var noteOnly=noteLinks.length>0&&!profileLinks.length;
 var userOnly=profileLinks.length>0&&!noteLinks.length;
 if(!tabs.length&&userOnly){data.tabs=['用户'];data.tab=0;active='用户';}
 if(!tabs.length&&noteOnly){data.tabs=['笔记'];data.tab=0;active='笔记';}
 var users=active==='用户'||(!active&&userOnly);
 var allowed={};
 (users?profileLinks:noteLinks).forEach(function(a){var u=urlOf(a);allowed[(users?'user:':'')+u.pathname.replace(/\/$/,'')]=true;});
 if(explicitScope){
   // Even an empty search container is authoritative, not the unrelated
   // recommendation DOM the older broad selector may still have returned.
   rows=rows.filter(function(row){return row&&!!allowed[row.key];});
 }
 rows=rows.filter(function(x){return x&&x.key&&(x.person||x.cover);});
 var switchTarget=String(data.switchTarget||'');
 var selectedSwitch=!!(explicitScope&&switchTarget&&switchTarget===active&&
    (active==='用户'||active==='笔记'));
 // The old bridge may keep reporting pending/sectionUnavailable if its old
 // .note-item selector misses this newer, genuine result list after a tab tap.
 // Require actual current tab selection AND only the matching visible kind.
 var switchRows=selectedSwitch&&(users?profileLinks.length>0&&!noteLinks.length:noteLinks.length>0&&!profileLinks.length);

 function img(n){
   if(!n)return '';
   var style=getComputedStyle(n).backgroundImage||'',background=/^url\(["']?(https?:\/\/[^"')]+)/.exec(style);
   var value=[n.currentSrc,n.getAttribute('data-src'),n.getAttribute('data-original'),n.getAttribute('data-lazy-src'),n.getAttribute('src'),background&&background[1]].find(function(x){return /^https?:\/\//.test(x||'')||/^\/\//.test(x||'');})||'';
   return value.indexOf('//')===0?'https:'+value:value.replace(/^http:/,'https:');
 }
 function pick(s,n){return text(one(s,n));}
 function readNote(a){
   var u=urlOf(a),node=a.closest('.note-item,.note-card,.search-note-card,article,[data-note-id]')||a;
   var c=one('.cover img,.note-cover img,.cover-image img,img:not(.avatar):not(.author-avatar)',node)||one('img',a);
   var cover=img(c)||img(one('.cover,.note-cover,.cover-image',node))||img(a);if(!u||!cover)return null;
   var w=c&&c.naturalWidth||node.offsetWidth,h=c&&c.naturalHeight||node.offsetHeight;
   var authorLink=one('.author a[href*="/user/profile/"],a.author[href*="/user/profile/"]',node);
   return {id:'search:'+u.pathname,key:u.pathname.replace(/\/$/,''),url:u.href,cover:cover,
      title:pick('.footer .title,.title,.note-title,.note-name,[data-note-title]',node)||String(c&&c.alt||''),author:pick('.author .name,.author .username,.author-name,.author .nickname',node),
      avatar:img(one('.author img,.author-avatar',node)),profile:authorLink&&urlOf(authorLink)?urlOf(authorLink).href:'',
      likes:pick('.like-count,.like-wrapper .count,.likes,[data-like-count]',node),
      video:!!one('.play-icon,.video-icon,.video-duration,video,[data-type="video"]',node)||node.getAttribute('data-type')==='video'||u.pathname.indexOf('/red_video/')===0,
      ad:!!one('.ad-tag,.ads-mark,.advertisement',node),ratio:w&&h?Math.max(.66,Math.min(1.8,w/h)):.8};
 }
 function readUser(a){
   var u=urlOf(a),node=a.closest('.user-card,.user-item,.search-user-item,[data-user-id],.user-list > *')||a;
   var name=pick('.user-name,.username,.nickname,.name,[data-user-name]',node)||a.getAttribute('title')||text(a).split('\n')[0];
   var avatar=img(one('.avatar img,img.avatar,.user-avatar img,img',node));if(!u||!name||name.length>80||!avatar)return null;
   return {id:'search-user:'+u.pathname,key:'user:'+u.pathname.replace(/\/$/,''),url:u.href,profile:u.href,person:true,author:name,avatar:avatar,title:pick('.description,.desc,.bio,.user-info',node).slice(0,160)};
 }
 if(explicitScope&&(!data.pending||switchRows)){
   var seen={};rows.forEach(function(x){seen[x.key]=true;});
   (users?profileLinks:noteLinks).forEach(function(a){
      var key=(users?'user:':'')+urlOf(a).pathname.replace(/\/$/,'');
      if(seen[key])return;
      var row=users?readUser(a):readNote(a);
      if(row){seen[key]=true;rows.push(row);}
   });
 }
 rows=rows.filter(function(x){return x&&x.key&&(x.person||x.cover);});
 data.rows=rows;
 if(switchRows&&rows.length&&rows.every(function(row){return !!row.person===users;})){
   data.pending=false;data.sectionUnavailable=false;data.switchTarget='';
 }
 var signature=rows.map(function(x){return x.key;}).join('|');
 var versionKey=norm(p.keyword||inputValue);
 var captures=users?profileLinks:noteLinks;
 if(previous.term&&versionKey&&previous.term!==versionKey&&!previous.waitingTerm){
   previous.waitingTerm=versionKey;previous.oldKeys=previous.keys||'';previous.oldNodes=previous.nodes||[];
 }
 if(previous.waitingTerm&&versionKey!==previous.waitingTerm){previous.waitingTerm=versionKey;}
 var sameNodes=captures.length>0&&captures.every(function(n){return previous.oldNodes&&previous.oldNodes.indexOf(n)>=0;});
 var stale=!!(previous.waitingTerm&&signature&&signature===previous.oldKeys&&sameNodes&&norm(marker)!==versionKey);
 var genuineEmpty=explicitScope&&!noteLinks.length&&!profileLinks.length&&!loading&&scoped('.empty-state,.empty-container,.empty-text,.empty-desc,.empty,.empty-tip,.empty-box,.no-data,.no-result,.no-results,.no-content,.no-notes,[data-empty="true"]').find(function(n){
   return shown(n)&&/暂无|没有|未找到|找不到|无相关|no results|no matches/i.test(text(n))&&!/加载|loading|请稍候/i.test(text(n));
 });
 if(selectedSwitch&&genuineEmpty&&!rows.length){
   data.pending=false;data.sectionUnavailable=false;data.switchTarget='';data.empty=text(genuineEmpty).slice(0,100);
 }
 if(markerConflict||stale||data.pending||p.keyword&&inputValue&&norm(inputValue)!==norm(p.keyword)&&norm(inputValue)!==norm(decoded(p.keyword))||
    marker&&versionKey&&norm(marker)!==versionKey){
    data.searchStale=true;data.pending=true;data.rows=[];data.empty='';return output(data);
 }
 if(signature){previous.term=versionKey;previous.keys=signature;previous.nodes=captures.slice();previous.waitingTerm='';}
 if(!rows.length){
   if(loading){data.pending=true;data.empty='';}
   else if(genuineEmpty){
     data.empty=text(genuineEmpty).slice(0,100);previous.waitingTerm='';previous.term=versionKey;previous.keys='';previous.nodes=[];
   }else if(explicitScope){data.empty='';}

 }
 return output(data);
 };
})()
