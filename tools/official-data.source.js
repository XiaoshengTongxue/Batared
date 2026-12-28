/* Display data from the currently open official document. No styles or view tree. */
(() => {
  if (location.origin !== 'https://www.xiaohongshu.com') return;
  if (window.__brData || !document.documentElement) return;
  const q=(s,p=document)=>p?.querySelector(s), all=(s,p=document)=>Array.from(p?.querySelectorAll(s)||[]);
  const str=n=>(n?.innerText||n?.textContent||'').trim().slice(0,12000);
  const txt=(s,p)=>str(q(s,p));
  const src=n=>[n?.currentSrc,n?.src,n?.dataset?.src,n?.dataset?.original].find(x=>/^https?:\/\//.test(x))||'';
  const img=(s,p)=>src(q(s,p));
  const link=(s,p)=>q(s,p)?.href||'';
  const visible=n=>!!n?.getClientRects().length&&getComputedStyle(n).visibility!=='hidden';
  const state=()=>window.__INITIAL_STATE__||{};
  const modal=()=>all('.note-detail-mask').filter(visible).pop();
  const profile='a[href*="/user/profile/"]';
  // Only the profile header's own follow control. Searching the whole document picked
  // up unrelated "关注" labels (sidebar/channel strip/stats), so the tap did nothing.
  function followBtn(){
    const score=n=>{
      let s=0;const cls=String(n.className||'');
      if(n.tagName==='BUTTON')s+=6;
      if(n.getAttribute('role')==='button')s+=3;
      if(/follow|关注/i.test(cls))s+=4;
      if(/reds-button|button/i.test(cls))s+=2;
      if(n.closest('.user-actions,.user-buttons,.user-info-buttons,.user-info__buttons'))s+=3;
      return s;
    };
    const scopes=[q('.user-page .user-info'),q('.user-page .user'),q('.user-info'),q('.user-page'),document];
    for(const scope of scopes){
      if(!scope)continue;
      const hits=all('button,[role=button],.reds-button,[class*="follow"],[class*="Follow"],[class*="button"],[class*="Button"]',scope).filter(n=>{
        if(!visible(n))return false;
        if(n.closest('.user-interactions,.data-info,.user-stats,.user-tabs,.reds-tab-item,.side-bar,.channel-container,.note-item,.xhs-relation-item,.xhs-relation-panel,.reds-modal,[role=dialog]'))return false;
        const t=str(n).replace(/\s+/g,' ').trim();
        return t.length<=24&&/^(?:[+＋]\s*)?(关注|已关注|回关|互相关注|关注作者|Follow|Following)$/.test(t);
      });
      if(hits.length)return hits.sort((a,b)=>score(b)-score(a))[0];
    }
    return null;
  }
  function confirmUnfollow(){
    const text=n=>str(n).replace(/\s+/g,' ').trim();
    const scopes=all('.d-popover,.reds-popover,.popover,.modal,[role=dialog],[role=menu],[class*="popover"],[class*="Popover"],[class*="modal"],[class*="Modal"],[class*="dropdown"],[class*="Dropdown"],[class*="confirm"],[class*="Confirm"]').filter(visible);
    for(const scope of scopes){
      const opt=all('button,[role=button],.reds-button,li,a,div,span',scope)
        .filter(n=>visible(n)&&/^(取消关注|不再关注|确认取消关注|确认|确定|Unfollow|Confirm)$/.test(text(n)))
        .sort((a,b)=>text(a).length-text(b).length)[0];
      if(opt)return click(opt);
    }
    const direct=all('button,[role=button],.reds-button,li,[class*="menu"] [class*="item"]')
      .find(n=>visible(n)&&/^(取消关注|不再关注)$/.test(text(n)));
    return direct?click(direct):false;
  }
  const cards='section.note-item,.feeds-container .note-item,.search-result-container .note-item,.search-page .note-item,.note-item[data-index]';
  function noteAnchor(n){
    // Some cards include a bare SEO permalink before the actual interactive link.
    const links=(n?.matches?.('a[href]')?[n]:all('a[href]',n)).filter(a=>a.origin===location.origin&&/^\/(?:user\/profile\/[^/]+\/[^/]+|(?:explore|search_result(?:_ai)?|red_video|discovery\/item)\/[^/]+)\/?$/.test(a.pathname));
    return links.find(a=>a.matches('.cover')&&a.search)||links.find(a=>a.search)||links.find(a=>a.matches('.cover'))||links[0];
  }
  const background=n=>{if(!n)return '';const m=getComputedStyle(n).backgroundImage.match(/^url\(["']?(https?:\/\/[^"')]+)/);return m?.[1]||''};
  const login=()=>[...all('.login-modal,.login-container,.login-mask,[class*="login-modal"],.captcha-container,#captcha-container,.verify-container')].find(visible);
  let previousThread=null; let saved='',dirty=true,refs=new Map(),serial=0,ids=new WeakMap();
  function ref(n){if(!n)return '';if(!ids.has(n))ids.set(n,String(++serial));let id=ids.get(n);refs.set(id,n);return id}
  const hiddenControl='[hidden],[inert],[aria-hidden=true],.hidden,.note-detail-mask';
  const hiddenSection=hiddenControl+',[data-state=inactive],.inactive';
  const displayed=n=>!!n&&!n.closest(hiddenControl)&&visible(n)&&getComputedStyle(n).display!=='none';
  const marked=n=>n?.getAttribute('aria-selected')==='true'||n?.getAttribute('aria-current')==='page'||n?.getAttribute('data-state')==='active'||/(^|[\s_-])(active|selected|checked|current)($|[\s_-])/.test(String(n?.className));
  const active=n=>marked(n)||marked(q('.channel-content,.reds-tab-item-name,.tab-name',n));
  const profileLists={
    '笔记':'#userPostedFeeds,#userNotesFeeds,[data-tab="posted"],[data-tab="notes"]',
    '收藏':'#userCollectedFeeds,#userCollectFeeds,#userCollectedNotes,.user-collect-feeds,[data-tab="collect"],[data-tab="collected"],[data-tab="favorites"]',
    '点赞':'#userLikedFeeds,#userLikeFeeds,#userLikedNotes,.user-like-feeds,[data-tab="likes"],[data-tab="liked"],[data-tab="like"]',
    '浏览记录':'#userHistoryFeeds,#userViewedFeeds,#userBrowseFeeds,.history-list,.browse-history,.history-container,[data-tab="history"],[data-tab="recent"]'
  };
  const profileBars='.xhs-user-page-tab-toolbar,.xhs-user-page-primary-tabs,.user-page-sticky,.user-tabs,.user-page-tabs,[role=tablist]';
  const profileTab='.reds-tab-item,[role=tab],.tab-item,.user-tab,.xhs-user-page-tab,.reds-tab,.tab,button,a';
  const profileExclude='.side-bar,.note-item,.bottom-menu,.sub-tab-list,.xhs-user-page-sub-bar,.user-interactions,.user-stats,.engage-bar,.recommend-container,.collection-item,.note-detail-mask';
  let profileChoice='',profileOwner='';
  function relations(){
    const root=q('#userPageContainer .user-interactions,.user-page .user-interactions,.user-info .user-interactions,.user-page-container .user-stats');
    const result={};
    if(!root)return result;
    for(const el of all('.clickable,a,button,[role=button]',root)){
      if(!displayed(el)||el.matches(':disabled,[aria-disabled=true]'))continue;
      const m=str(el).replace(/\s+/g,'').match(/^(?:([\d,.]+[kKwW万千亿]?\+?)(关注|粉丝)|(关注|粉丝)([\d,.]+[kKwW万千亿]?\+?))$/);
      if(m)result[m[2]||m[3]]={node:el,count:m[1]||m[4]};
    }
    return result;
  }
  // Relation sheets have potentially thousands of rows. Discover the panel once,
  // read only one bounded batch at a time, and do no list work on idle polls.
  let relationTarget='',relationPath='',relationRoot=null,relationControls=null;
  let relationNodes=[],relationCursor=0,relationPage=null,relationNeed=true,relationBefore='',relationBeforeNodes=null,relationSwitching=false;
  let relationSeen=new Set(),relationScroll=null,relationVirtual=false,relationMotion=null,relationSeq=0;
  const relationBatch=48;
  const relationLabel=n=>str(n).replace(/\s+/g,'').replace(/\d+[万千亿kKwW+,.]*$/,'');
  const relationState=/^(已关注|互相关注|关注|回关|取消关注|相互关注)$/;
  const relationRowSelector='.xhs-relation-item,.user-item,.user-card,.user-list-item,.follow-item,.fans-item,.user-info-item,[class*="user-item"],[class*="user-list-item"],[class*="follow-item"],[class*="fans-item"],[class*="relation-item"],[class*="list-item"]';
  const relationListSelector='.xhs-following-scroll,.xhs-following-list,.xhs-relation-list,.user-list,.follow-list,.fans-list,[class*="list-body"],[class*="list-content"],[class*="user-list"],[class*="follow-list"],[class*="fans-list"],[class*="following-scroll"],[class*="following-list"],[class*="virtual"],[class*="Virtual"]';
  function relationTabs(root){
    if(root===relationRoot&&relationControls?.every(n=>n?.isConnected&&root.contains(n)))return relationControls;
    // In real portal headers these controls are semantic tabs or descendants
    // named tab. Never perform innerText on arbitrary row/container elements.
    const selectors=['[role=tab],.reds-tab-item,.tab-item,[class*="tab-item"],[class*="tab-name"],[class*="tab-bar"] button,[class*="tabs"] button','button,[role=button],span,div'];
    let result=[];
    for(const selector of selectors){
      const names=new Map();
      for(const n of root.querySelectorAll(selector)){
        if(n.closest(relationRowSelector)||n.children.length>2||n.textContent.trim().length>18)continue;
        const name=relationLabel(n);if(!['关注','粉丝'].includes(name)||names.has(name)||!displayed(n))continue;
        names.set(name,n);
        if(names.size===2)break;
      }
      result=['关注','粉丝'].map(name=>names.get(name));
      if(result.every(Boolean))break;
    }
    return result;
  }
  function relationPanel(){
    if(!relationTarget||location.pathname.replace(/\/$/,'')!==relationPath)return null;
    if(relationRoot?.isConnected&&displayed(relationRoot))return relationRoot;
    const panels=all('[role=dialog],.modal,.drawer,[class*="modal"],[class*="Modal"],[class*="dialog"],[class*="Dialog"],[class*="drawer"],[class*="Drawer"],[class*="follow-panel"],[class*="user-follow"],[class*="user-relation"]').filter(displayed);
    const choose=roots=>{
      for(const n of roots){
        if(n.matches('#userPageContainer,.user-page,.user-page-container')||!q('img,input,[class*="empty"],[class*="list-body"],[class*="list-content"],'+relationListSelector,n))continue;
        const tabs=relationTabs(n);if(tabs.every(Boolean)){relationRoot=n;relationControls=tabs;return n;}
      }
      return null;
    };
    // Prefer actual dialogs; fallback only once for unlabelled sheet portals.
    const known=choose(panels.sort((x,y)=>x.contains(y)?1:y.contains(x)?-1:0));if(known)return known;
    for(const label of document.querySelectorAll('[role=tab],.reds-tab-item,[class*="tab"],button,span')){
      if(label.closest(relationRowSelector)||label.children.length>2||label.textContent.trim().length>18||relationLabel(label)!=='粉丝'||!displayed(label))continue;
      let root=label.parentElement;
      for(let i=0;root&&root!==document.body&&i<6;i++,root=root.parentElement){
        if(!q('input,[class*="close"],[class*="Close"],[aria-label="关闭"]',root))continue;
        if(choose([root]))return root;
      }
    }
    return null;
  }
  function relationCandidates(root){
    const list=all(relationListSelector,root).find(n=>!n.closest(relationRowSelector)&&q(relationRowSelector,n)&&displayed(n))||root;
    let rows=all(relationRowSelector,list).filter(n=>!n.parentElement?.closest(relationRowSelector));
    if(rows.length)return rows;
    // Legacy rows without a row class: inspect each profile anchor/avatar's
    // nearest compact ancestor only, never a whole scrolling container.
    const nodes=new Set();
    for(const child of list.querySelectorAll(profile+',img,[class*="avatar"]')){
      let n=child.parentElement;
      for(let depth=0;n&&n!==list&&depth<4;depth++,n=n.parentElement){
        if(n.childElementCount>8||n.textContent.length>300)break;
        if(q('img,[class*="avatar"]',n)&&Array.from(n.querySelectorAll('button,[role=button],span')).some(v=>v.childElementCount===0&&relationState.test(v.textContent.trim()))){nodes.add(n);break;}
      }
    }
    return [...nodes];
  }
  function relationRow(row,root){
    if(!row?.isConnected||!root.contains(row)||!displayed(row))return null;
    const avatar=img('.avatar img,img.avatar,.user-avatar img,img',row)||background(q('.avatar,.user-avatar,[class*="avatar"]',row));
    const user=all(profile,row).find(v=>v.origin===location.origin&&/^\/user\/profile\/[^/]+\/?$/.test(v.pathname));
    const status=all('button,[role=button],span',row).find(v=>relationState.test(v.textContent.trim())&&displayed(v));
    const name=(txt('.xhs-relation-name,.user-name,.username,.name,.nickname,.user-nickname,.user-title,[class*="nickname"],[class*="user-name"]',row)||user?.getAttribute('title')||str(user)||str(row).split('\n').map(v=>v.trim()).find(v=>v&&!relationState.test(v))||'').slice(0,80);
    if(!name||relationState.test(name)||(!avatar&&!user)||(!status&&!row.matches(relationRowSelector)))return null;
    const info=txt('.user-desc,.desc,.bio,.description,.signature,[class*="desc"],[class*="intro"]',row).slice(0,160);
    const key=user?user.pathname.replace(/\/$/,''):name+'|'+avatar;
    return {key,name,avatar,info,status:status?str(status):'',url:user?.href||''};
  }
  // Avatar centre inside the hidden page's viewport. Scrolls the row into view first:
  // the native sheet and the underlying page keep independent scroll offsets, so a
  // row visible in the sheet may be recycled or off-screen in the WebView.
  function relationAvatarPoint(row){
    const target=q('.xhs-relation-avatar-img,.avatar img,.user-avatar img,img',row)||row;
    if(!target||!displayed(target))return '';
    try{target.scrollIntoView({block:'center',inline:'nearest',behavior:'instant'});}catch(e){try{target.scrollIntoView();}catch(e2){}}
    const r=target.getBoundingClientRect();
    const x=r.left+r.width/2,y=r.top+r.height/2;
    if(!(r.width>0&&r.height>0)||x<2||y<2||x>innerWidth-2||y>innerHeight-2)return '';
    return Math.round(x)+','+Math.round(y);
  }
  function relationFindTap(root,key){
    for(const row of relationCandidates(root)){
      const data=relationRow(row,root);
      if(data&&data.key===key)return relationAvatarPoint(row);
    }
    return '';
  }
  function relationTap(arg){
    if(login()||!arg)return '';
    const root=relationPanel();if(!root)return '';
    return relationFindTap(root,arg);
  }
  // Host-driven search for a row that is not currently rendered (virtual lists
  // recycle off-screen rows). dir='top' rewinds the page; dir='down' advances one
  // screen after checking the current one. Returns avatar coords or '' / 'end'.
  function relationSeek(arg,dir){
    if(login()||!arg)return '';
    const root=relationPanel();if(!root)return '';
    const hit=relationFindTap(root,arg);if(hit)return hit;
    const fresh=relationCandidates(root);
    let box=relationScroll;
    if(!box?.isConnected||!root.contains(box)){
      box=null;
      for(let n=fresh[0]?.parentElement;n&&root.contains(n);n=n.parentElement){
        if(n.clientHeight>0&&n.scrollHeight>n.clientHeight+2&&/(auto|scroll|overlay)/.test(getComputedStyle(n).overflowY)){box=n;break;}
      }
      relationScroll=box;
    }
    if(!box)return '';
    if(dir==='top'){box.scrollTop=0;box.dispatchEvent(new Event('scroll',{bubbles:false}));return '';}
    const max=Math.max(0,box.scrollHeight-box.clientHeight);
    if(box.scrollTop>=max-2)return 'end';
    box.scrollTop=Math.min(max,box.scrollTop+Math.max(160,Math.round(box.clientHeight*.72)));
    box.dispatchEvent(new Event('scroll',{bubbles:false}));
    return '';
  }
  // Light boundary check for tab switches; not a serialization of every row.
  function relationBoundary(root,nodes){
    const key=n=>q(profile,n)?.pathname||q('img',n)?.src||n?.textContent?.trim().slice(0,80)||'';
    return nodes.length+'|'+key(nodes[0])+'|'+key(nodes[nodes.length-1]);
  }
  function relationReset(name){
    relationTarget=name;relationNodes=[];relationCursor=0;relationPage=null;relationNeed=true;
    relationSeen.clear();relationScroll=null;relationVirtual=false;relationMotion=null;
  }
  function relationFlags(root){
    const empty=str(all('.empty-container,.empty-state,.no-data,.empty-text,.empty-desc,.empty-box,.no-content,.empty-tip,.private-tip',root).find(n=>!n.closest(relationRowSelector)&&displayed(n))).slice(0,100);
    const end=all('.no-more,.list-end,.end-text,[class*=no-more],[class*=list-end]',root).some(n=>displayed(n)&&/没有更多|没有了|到底了|全部加载/.test(str(n)));
    const loading=all('[aria-busy=true],.loading,.loading-spinner,[class*="list-loading"],[class*="loading-more"]',root).some(displayed);
    return {empty,end,loading};
  }
  function relationData(){
    if(!relationNeed&&relationPage&&relationRoot?.isConnected){
      // An official empty placeholder may precede late list hydration.
      if(!relationSeen.size&&relationPage.empty&&q(relationRowSelector,relationRoot)){relationNeed=true;relationNodes=[];relationCursor=0;}
      else return relationPage;
    }
    if(!relationRoot?.isConnected){relationNeed=true;relationRoot=relationControls=null;relationNodes=[];relationCursor=0;}
    const pending={relation:relationTarget,pending:true,rows:[],empty:'',end:false,buffered:false};
    const root=relationPanel();if(!root)return pending;
    const tabs=relationTabs(root),index=tabs.findIndex(v=>profileActive(v)||(relationLabel(v.parentElement)===relationLabel(v)&&profileActive(v.parentElement)));
    const actual=index<0?'':['关注','粉丝'][index];
    if(actual&&actual!==relationTarget)return pending;
    let nodes=relationNodes;
    // Query candidates only when starting/advancing a page or awaiting real
    // list growth, not whenever an unrelated image mutates elsewhere.
    if(!nodes.length||relationCursor>=nodes.length||relationSwitching||relationMotion){
      const fresh=relationCandidates(root);
      const flags=relationFlags(root);
      if(relationSwitching){
        const same=relationBoundary(root,fresh)===relationBefore;
        const replaced=fresh.length>0&&relationBeforeNodes?.length>0&&fresh[0]!==relationBeforeNodes[0]&&fresh[fresh.length-1]!==relationBeforeNodes[1];
        // Never accept the previous list merely because a timeout expired or
        // the tab's active indicator changed before the AJAX request finished.
        if(same&&!replaced&&!flags.empty)return pending;
        if(!fresh.length&&flags.loading)return pending;
        relationSwitching=false;relationBefore='';relationBeforeNodes=null;relationCursor=0;
      }
      if(relationMotion){
        const old=relationMotion,now=relationBoundary(root,fresh);
        // A virtual list reuses nodes; do not consume the same window or
        // report an end while the official loading sentinel is still active.
        if(now===old.boundary&&!flags.end&&!flags.empty){
          if(flags.loading||performance.now()-old.at<1400)return pending;
          relationMotion=null;
          relationPage={...pending,pending:false,retry:true,rows:[],empty:'',seq:++relationSeq};
          relationNeed=false;return relationPage;
        }
        relationCursor=relationVirtual?0:(fresh.length>=nodes.length&&fresh[0]===nodes[0]&&fresh[nodes.length-1]===nodes[nodes.length-1]?nodes.length:0);
        relationMotion=null;
      }else if(!nodes.length||fresh[0]!==nodes[0]||fresh[relationCursor-1]!==nodes[relationCursor-1])relationCursor=0;
      nodes=relationNodes=fresh;
      if(!nodes.length){
        if(flags.empty&&!flags.loading){relationNeed=false;return relationPage={...pending,pending:false,empty:flags.empty,end:true,seq:++relationSeq};}
        return pending;
      }
    }
    const batch=[];let visited=0;
    // Bound row reads per sample, even if official DOM duplicates or replaces
    // old rows. Subsequent sampling drains remaining rows without a UI freeze.
    while(relationCursor<nodes.length&&batch.length<relationBatch&&visited<relationBatch*2){
      const row=relationRow(nodes[relationCursor++],root);visited++;
      if(row&&!relationSeen.has(row.key)){relationSeen.add(row.key);batch.push(row);}
    }
    if(!batch.length&&relationCursor<nodes.length)return pending;
    const flags=relationFlags(root),buffered=relationCursor<nodes.length;
    if(!batch.length&&!relationSeen.size&&!flags.empty&&!flags.end){relationNodes=[];relationCursor=0;return pending;}
    relationPage={...pending,pending:false,rows:batch,empty:!relationSeen.size?flags.empty:'',end:!buffered&&!flags.loading&&(flags.end||!!flags.empty&&!relationSeen.size),buffered,retry:!batch.length&&!buffered&&!flags.end&&!flags.empty,seq:++relationSeq};
    relationNeed=false;
    return relationPage;
  }
  function relationMore(root){
    if(relationNeed)return true;
    if(relationCursor<relationNodes.length){relationNeed=true;relationPage=null;dirty=true;return true;}
    // Official DOM may have appended rows without a scroll gesture.
    const fresh=relationCandidates(root);
    if(fresh.length>relationNodes.length&&fresh[0]===relationNodes[0]&&fresh[relationNodes.length-1]===relationNodes[relationNodes.length-1]){
      relationCursor=relationNodes.length;relationNodes=fresh;relationNeed=true;relationPage=null;dirty=true;return true;
    }
    // Official lazy-list implementations may replace the whole loaded window.
    // Treat replacement as a new snapshot and dedupe through the seen keys.
    if(fresh.length&&(fresh[0]!==relationNodes[0]||fresh[fresh.length-1]!==relationNodes[relationNodes.length-1])){
      relationCursor=0;relationNodes=fresh;relationNeed=true;relationPage=null;dirty=true;return true;
    }
    const first=fresh[0];
    let box=relationScroll;
    if(!box?.isConnected||!root.contains(box)){
      // Find the real scroll ancestor of a user row. Avoid walking every
      // descendant or selecting an unrelated modal/scroller.
      box=null;
      for(let n=first?.parentElement;n&&root.contains(n);n=n.parentElement){
        if(n.clientHeight>0&&n.scrollHeight>n.clientHeight+2&&/(auto|scroll|overlay)/.test(getComputedStyle(n).overflowY)){box=n;break;}
      }
      relationScroll=box;
    }
    const more=all('button,[role=button],[class*=load-more],[class*=loadMore]',root).find(n=>!n.closest(relationRowSelector)&&/^(加载更多|查看更多|点击加载|更多)$/.test(n.textContent.trim())&&displayed(n));
    if(!box&&!more)return false;
    relationMotion={boundary:relationBoundary(root,fresh),at:performance.now()};
    relationNeed=true;relationPage=null;
    if(more){click(more);dirty=true;return true;}
    const old=box.scrollTop,max=Math.max(0,box.scrollHeight-box.clientHeight);
    relationVirtual=!!(box.closest('[class*=virtual],[class*=Virtual]')||q('[class*=virtual],[class*=Virtual]',box))||box.scrollHeight>Math.max(box.clientHeight*2,fresh.length*160);
    box.scrollTop=!relationVirtual||old>=max-2?max:Math.min(max,old+Math.max(64,Math.floor(box.clientHeight*.82)));
    box.dispatchEvent(new Event('scroll',{bubbles:false}));dirty=true;return true;
  }
  function profileActive(el){
    return active(el)||el?.getAttribute('aria-pressed')==='true'||el?.dataset.active==='true'||
      !!q('.active,.selected,[aria-selected=true],[data-active=true],.is-active,.is-selected',el);
  }
  function profileLabel(el){
    const label=txt('.reds-tab-item-name,.tab-name,.tab-title',el)||el.getAttribute('aria-label')||str(el);
    const cleaned=label.replace(/仅自己可见|仅自己可查看|私密|🔒|\s/g,'');
    return profileName(cleaned.replace(/^(笔记|收藏|点赞|浏览记录)\1$/,'$1'));
  }
  function profileTabs(root){
    // In the narrow layout the buttons themselves carry sub-tab-list. A
    // separate sub-tab-list *container* still belongs to the nested tabs.
    for(const strip of all('.xhs-user-page-tab-toolbar > .tertiary.center,.xhs-user-page-tab-toolbar > .tertiary',root)){
      if(!displayed(strip)||strip.closest('.note-item,.note-detail-mask,.recommend-container'))continue;
      const main=Array.from(strip.children).filter(el=>el.matches('.reds-tab-item')&&displayed(el)&&profileLabel(el));
      if(main.length>=2&&main.some(el=>el.classList.contains('sub-tab-list'))&&main.some(el=>profileLabel(el)==='笔记'))return main;
    }
    const byTitle=new Map();
    const bars=all(profileBars,root).filter(n=>displayed(n)&&!n.closest(profileExclude)&&/笔记|作品|收藏|点赞|浏览记录/.test(str(n)));
    const scopes=bars.length?bars.filter(n=>!bars.some(parent=>parent!==n&&parent.contains(n))):[root];
    for(const scope of scopes){
      const inside=scope!==root;
      for(const label of all(inside?'span,button,a,li,div,[role=tab],label,p':profileTab,scope)){
        if(label.closest(profileExclude)||!displayed(label)||label.textContent.trim().length>38)continue;
        // A tab strip may contain the same label selector as an individual button.
        // Bind the smallest matching label to its own clickable ancestor only.
        const name=profileName(str(label)||label.getAttribute('aria-label')||'');
        if(!name)continue;
        const owner=label.closest(profileTab);
        const el=owner&&scope.contains(owner)&&profileName(str(owner)||owner.getAttribute('aria-label')||'')===name?owner:label;
        if(el.matches(':disabled,[aria-disabled=true]'))continue;
        const rank=(el.matches('[role=tab],.reds-tab-item')?12:0)+(el.matches('a,button,.tab-item')?6:0)+
          (el.closest('.xhs-user-page-tab-toolbar')?5:0)+(el.closest('.xhs-user-page-primary-tabs')?4:0)+
          (el.hasAttribute('aria-controls')?4:0)+(profileActive(el)?3:0)+(el.children.length===0?1:0);
        const old=byTitle.get(name);
        if(!old||rank>old.rank)byTitle.set(name,{el,rank});
      }
    }
    return [...byTitle.values()].map(entry=>entry.el);
  }
  function title(n){
    const label=q('.channel-content,.channel-name',n)||n;
    return str(Array.from(label.childNodes).find(t=>t.nodeType===3&&str(t))||label).replace(/为你推荐更多精彩.*$/,'').trim().slice(0,18);
  }
  function channels(){
    // Keep one bound strip. A sticky clone can retain a stale active marker.
    const byTitle=new Map();
    for(const strip of all('.channel-container,.xhs-red-channel-container')){
      if(!displayed(strip))continue;
      const nodes=all('.channel,[role=tab]',strip).filter(n=>displayed(n)&&title(n));
      const score=(nodes.some(n=>n.id)?4:0)+(nodes.some(active)?2:0);
      for(const n of nodes){
        const label=title(n),rank=score+(n.id?1:0);
        if(!byTitle.has(label)||byTitle.get(label).rank<rank)byTitle.set(label,{n,rank});
      }
    }
    return [...byTitle.values()].map(x=>x.n);
  }
  function cardLikes(n){
    const exact=n.getAttribute('data-like-count')||q('[data-like-count]',n)?.getAttribute('data-like-count');
    if(exact&&/^\d+$/.test(exact))return exact;
    const count=q('.like-wrapper .count,.like-count,.like-num,.like-lottie .count,.like-wrapper .like-text,.like-wrapper [class*="count"]',n);
    const widget=q('.like-wrapper,.like-btn,.like-button,[aria-label*="点赞"]',n);
    return str(count)||widget?.getAttribute('data-count')||str(widget)||widget?.getAttribute('aria-label')||'';
  }
  function card(n){
    if(!n||!visible(n)||n.style.display==='none')return;
    const candidate=noteAnchor(n),c=q('.cover,.note-cover,.cover-image,.history-cover',n)||candidate,a=q('a.cover',n)||candidate||c,i=c?.matches('img')?c:q('img',c)||q('img:not(.avatar):not(.author-avatar)',n),w=n.offsetWidth,h=parseInt(c?.style.height)||c?.offsetHeight;
    const url=candidate?.href||'',cover=src(i)||mediaUrl(i?.dataset?.src||i?.dataset?.original||i?.dataset?.lazySrc||i?.getAttribute('data-lazy-src'))||background(c);
    if(!c||(!url&&!cover)||n.style.display==='none')return;
    const label=txt('.footer .title,.title,.note-title,.note-name',n)||i?.alt||'';
    // A title often arrives after the first render. The link stays stable
    // while titles, cover URLs and tracking parameters change.
    const key=candidate?.pathname?.replace(/\/$/,'')||cover+'|'+label.slice(0,40);
    return {id:ref(a),key,url,cover,title:label,author:txt('.author .name,.author .username,.author-wrapper .name',n),avatar:img('.author-avatar,.author img',n),profile:link('.author '+profile+',a.author',n)||all(profile,n).find(x=>/^\/user\/profile\/[^/]+\/?$/.test(x.pathname))?.href||'',likes:cardLikes(n),video:!!q('.play-icon,.video-icon,.video-play-icon,.video-duration,[data-type="video"],video,use[href*="play"],use[href*="video"]',n)||n.dataset.type==='video'||candidate?.pathname?.startsWith('/red_video/')===true,ad:!!q('.ad-tag,.ads-mark,.advertisement',n),ratio:Math.max(.66,Math.min(1.8,w/h))||.8};
  }
  function mediaUrl(u){
    u=String(u||'').trim();
    if(!u)return '';
    if(u.startsWith('//'))u='https:'+u;
    else if(u.startsWith('http://'))u='https://'+u.slice(7);
    return /^https:\/\//.test(u)?u:'';
  }
  const commentSel='.comment-item,.reply-item,.sub-comment-item,.comment-reply-item,.comment-list-item,div[data-comment-id]:not(.parent-comment):not(.comment-thread):not(.comment-group)';
  const replySel='.reply-container,.replies,.sub-comments,.reply-list,.sub-comment-list,.comment-replies';
  const own=(x,selector)=>all(selector,x).find(n=>n.closest(commentSel)===x);
  function commentData(x){
    const word=sel=>str(own(x,sel)),like=own(x,'.like-wrapper,.like-btn,.like-button,[aria-label="点赞"]');
    const icon=q('use',like);
    const body=own(x,'.content,.comment-content,.comment-text,.comment-body,.note-text');
    let content=str(body);
    if(body&&q('img[alt],img[title]',body)){
      const copy=body.cloneNode(true);
      for(const el of all('img[alt],img[title]',copy))el.replaceWith(el.alt||el.title||'');
      for(const br of all('br',copy))br.replaceWith('\n');
      content=str(copy);
    }
    const photos=[];
    for(const el of all('img',x)){
      if(el.closest(commentSel)!==x||el.closest('.author,.avatar,.author-avatar,.emoji,.emoticon,.user-tag,.badge,.user-info,.like-wrapper')||
         /avatar|emoji|emoticon|sticker|icon|badge/i.test(el.className))continue;
      if(!el.closest('.comment-image,.comment-images,.image-container,.image-list,.img-list,.picture-list,.comment-img,.comment-picture,.comment-pic,.comment-image-list')&&
         !(el.width>=45&&el.height>=45))continue;
      const u=mediaUrl(el.dataset.src||el.dataset.original||src(el));
      if(u&&!photos.includes(u))photos.push(u);
      if(photos.length===9)break;
    }
    return {id:ref(x),key:x.dataset.commentId||x.id.replace(/^comment-/,''),user:word('.author .name,.author .username,.author a')||word('.author'),
      photos,creator:word('.author .tag,.author .author-tag,.author .author-label,.author .tag-author')==='作者',
      avatar:src(own(x,'img.avatar,.avatar img,.author-avatar')),content,
      // "like-active" is also used for an enabled, unselected heart (#like_b).
      likes:txt('.count',like)||str(like),liked:!!like&&(like.matches('.liked,.is-liked,.selected,[aria-pressed="true"]')||!!q('.liked,.is-liked',like)||/#(?:liked(?:[_-].*)?|like[_-](?:filled|selected|red))$/i.test(icon?.getAttribute('xlink:href')||icon?.getAttribute('href')||'')),
      date:word('.date,.time,.publish-time'),profile:own(x,profile)?.href||'',replies:[]};
  }
  function readComments(n){
    const rows=[],parents=new Map(),byId=new Map(),blocks=new Map();
    // The site's reply-container is often the next sibling of the top comment.
    const entries=all(commentSel,n).filter(x=>visible(x)&&x.closest('.comments-container,.comments-el,.comment-list,.parent-comment,.comments-list,.comments-wrapper,.comments,.comment-thread,.comment-container'));
    for(const x of entries){
      const parent=x.parentElement?.closest(commentSel),group=x.closest('.parent-comment,.comment-thread,.comment-group');
      const sub=x.closest(replySel);
      let root=parents.get(parent)||blocks.get(group);
      if(!root&&sub){
        const previous=sub.previousElementSibling;
        root=parents.get(previous)||parents.get(q(commentSel,previous));
      }
      const anchor=x.dataset.parentId||x.dataset.rootId;
      if(anchor)root=byId.get(anchor)||root;
      const row=commentData(x);
      if(!row.key&&group&&!sub&&!parent)row.key=group.dataset.commentId||group.id.replace(/^comment-/,'');
      if(!row.key)row.key=JSON.stringify([row.profile||row.user,row.content,row.date,row.photos[0]]);
      if(!row.content&&!row.photos.length)continue;
      if(root&&(parent||sub||anchor||x.matches('.reply-item,.sub-comment-item,.comment-reply-item,.comment-item-sub'))){
        parents.set(x,root);root.replies.push(row);
      }else{
        rows.push(row);parents.set(x,row);
        if(group)blocks.set(group,row);
        const key=x.dataset.commentId||x.id.replace(/^comment-/,'');
        if(key)byId.set(key,row);
      }
    }
    const buttons=all('.show-more,.show-more-replies,.more-replies,.expand-replies,.reply-more,.more-reply,.show-more-reply,.load-more-replies,.reply-container .more,.reply-container [class*="expand"],.reply-container [class*="more"],.reply-container button',n);
    for(const b of buttons){
      if(!visible(b)||b.closest('.comment-menu,.content')||!/^(?:展开|更多|查看|加载).{0,16}(?:回复|评论)/.test(str(b)))continue;
      const group=b.closest('.parent-comment,.comment-thread,.comment-group');
      const root=blocks.get(group)||parents.get(b.closest(commentSel))||parents.get(b.closest(replySel)?.previousElementSibling);
      if(root){root.more=ref(b);root.moreLabel=str(b).slice(0,26);}
    }
    return rows;
  }
  const commentArea='.comments-container,.comments-el,.comments-wrapper,.comment-list,.comments-list,.comments,.comment-container';
  function commentsEnd(n){
    return all('.end-container,.end-text,.no-more,.comments-end,.list-end,.no-more-text,.empty-comments,.comment-end,.empty',n)
      .some(x=>visible(x)&&x.closest(commentArea)&&!x.closest(commentSel+','+replySel)&&(/没有更多|到底了|全部评论已|暂无评论|还没有评论|^[-—\s]*THE END/i.test(str(x))||x.matches('.no-more,.comments-end,.empty-comments')));
  }
  function nextComments(){
    const n=noteRoot();
    if(!n||login()||commentsEnd(n))return false;
    const more=all('.load-more,.show-more,.more-comments,.load-more-comments,button,[role=button]',n)
      .find(x=>visible(x)&&x.closest(commentArea)&&!x.closest(commentSel+','+replySel+',.parent-comment')&&/^(加载|展开|查看更多|点击加载|更多)(更多)?(评论)?$/.test(str(x)));
    if(more)return click(more);
    const list=all(commentArea,n).filter(visible).pop()||all('.note-scroller,.interaction-container',n).find(visible);
    if(!list)return false;
    let target;
    for(let x=list;x&&x!==document.body&&!x.matches('.note-detail-mask');x=x.parentElement){
      if(x.scrollHeight>x.clientHeight+1&&/(auto|scroll|overlay)/.test(getComputedStyle(x).overflowY)){target=x;break;}
    }
    if(!target)target=all('.note-scroller,.comments-scroller,.interaction-container',n).find(visible);
    if(!target&&!modal())target=document.scrollingElement;
    target=target||list;
    target.scrollTop=target.scrollHeight;
    (target===document.scrollingElement?window:target).dispatchEvent(new Event('scroll'));
    dirty=true;return true;
  }
  // 动图 (live photo) images keep a short mp4 motion clip next to the still
  // thumbnail in imageList[].stream. Expose it per image so the native reader
  // can play the motion instead of showing only the static WebP poster.
  function liveStream(x){
    if(!x)return '';
    if(!(x.livePhoto||x.live_photo||x.livePhoto===1))return '';
    const stream=x.stream||x.streams;if(!stream||typeof stream!=='object')return '';
    const queues=Array.isArray(stream)?stream:Object.keys(stream).map(k=>stream[k]);
    for(const queue of queues){
      const rows=Array.isArray(queue)?queue:(queue&&typeof queue==='object'?[queue]:[]);
      for(const row of rows){const url=mediaAddress(row?.masterUrl||row?.master_url||row?.url);if(url)return url;}
      if(queue&&typeof queue==='object'&&!Array.isArray(queue)){
        const url=mediaAddress(queue.masterUrl||queue.master_url||queue.url);if(url)return url;
      }
    }
    return '';
  }
  function livePhotos(item,photos){
    const list=Array.isArray(item?.imageList)?item.imageList:Array.isArray(item?.image_list)?item.image_list:[];
    const out=new Array(photos.length);
    for(let i=0;i<photos.length;i++)out[i]=liveStream(list[i]);
    return out;
  }
  function pictures(n,item){
    const list=Array.isArray(item.imageList)?item.imageList:Array.isArray(item.image_list)?item.image_list:[];
    const slides=all('.swiper-slide',n).filter(x=>!x.closest('.comments-container,.recommend-container')&&(!x.classList.contains('swiper-slide-duplicate')||x.hasAttribute('data-swiper-slide-index')));
    const urls=[];
    for(const [idx,el] of slides.entries()){
      const index=Number(el.dataset.swiperSlideIndex??idx);
      if(!Number.isInteger(index)||index<0||index>199)continue;
      const im=q('img',el);
      const url=[im?.dataset?.src,im?.dataset?.original,im?.getAttribute('data-lazy-src'),src(im),background(el)].map(mediaUrl).find(Boolean);
      if(url&&!urls[index])urls[index]=url;
    }
    for(const [index,x] of list.entries()){
      const info=x?.infoList||x?.info_list||[];
      const url=mediaUrl(x?.urlDefault||x?.url_default||info.find(i=>(i.imageScene||i.image_scene)==='WB_DFT')?.url||x?.url||x?.urlPre||x?.url_pre);
      if(url)urls[index]=url;
    }
    return urls;
  }
  function noteRoot(){return q('#noteContainer,.note-container',modal()||document)}
  function noteVideo(n){
    if(!n)return null;
    const videos=all('video',n).filter(v=>{
      const other=v.closest('.comments-container,.comments-el,.comments-wrapper,.recommend-container,.note-item');
      return !v.closest('[hidden]')&&(!other||other===n||!n.contains(other));
    });
    return videos.find(v=>v.closest('.xgplayer,.player-el,.player-container,.video-player-media,.media-container'))||videos[0]||null;
  }
  // In a feed, opening a note is often a history change with a blob: video.
  // Associate requests with that click, never with the previous page or card.
  const installedPath=location.pathname;
  let selection=null;
  function resetSelection(){
    if(selection?.observer)selection.observer.disconnect();
    selection=null;
  }
  function mediaAddress(raw){
    if(typeof raw!=='string')return '';
    const url=mediaUrl(raw);
    if(!url||url.length>8192||url.includes('\\'))return '';
    try{
      const u=new URL(url);
      return !u.username&&!u.password&&!u.port&&/(^|\.)(xhscdn\.(com|net)|xiaohongshu\.com|xhsimg\.com)$/i.test(u.hostname)?url:'';
    }catch(_){return '';}
  }
  function observeRequest(s,e){
    if(e.startTime>s.since+20000){s.observer?.disconnect();return;}
    if(selection!==s||e.startTime<s.since||
       !/^(video|fetch|xmlhttprequest|other)$/i.test(e.initiatorType||''))return;
    const url=mediaAddress(e.name);
    if(!url)return;
    const u=new URL(url),path=u.pathname;
    if(!/^sns-video[\w-]*\.xhscdn\.(com|net)$/i.test(u.hostname)||
       !/\.(mp4|webm|mpd|m3u8)$/i.test(path)||
       /audio|_a\d+\.|(?:^|[\/._-])(?:chunk|seg(?:ment)?|init|preview|sprite|thumb)[_-]?\d*(?:[\/._-]|$)/i.test(path))return;
    // A range retry or a refreshed query on the same file is one candidate.
    // Don't guess between unrelated preloads, comments and recommendations.
    if(s.files.size>=2||s.files.get(path)===url)return;
    s.files.set(path,url);dirty=true;
  }
  function selectNote(id,since){
    resetSelection();
    const s=selection={id,since,files:new Map()};
    try{
      if(typeof PerformanceObserver==='function'){
        s.observer=new PerformanceObserver(list=>{
          for(const e of list.getEntries())observeRequest(s,e);
        });
        s.observer.observe({entryTypes:['resource']});
      }
      for(const e of performance.getEntriesByType?.('resource')||[])observeRequest(s,e);
    }catch(_){}
    return s;
  }
  // Android can see a long Range request before the browser publishes a
  // completed resource timing entry. Only the selected page can offer it.
  function mediaHint(id,url){
    if(!id||window.__brData.official||id!==location.pathname.split('/').filter(Boolean).pop()||login())return;
    const s=selection?.id===id?selection:selectNote(id,performance.now());
    observeRequest(s,{name:url,startTime:performance.now(),initiatorType:'video'});
  }
  function currentItem(id){
    // The server snapshot stays unchanged on SPA navigation. Prefer the
    // hydrated store when the site provides it, using only the current ID.
    const live=q('#app')?.__vue_app__?.config?.globalProperties?.$pinia?.state?.value?.note;
    for(const store of [live,state().note]){
      const map=store?.noteDetailMap||store?.note_detail_map;
      const entry=map?.[id]||map?._rawValue?.[id]||map?.value?.[id];
      const item=entry?.note||entry?.noteCard||entry?.note_card||entry;
      if(item)return item;
    }
    return {};
  }
  function noteStreams(id,item,video){
    const key=item.noteId||item.note_id||item.id;
    const data=item.video;
    if(!id||(key&&String(key)!==id)||video?.mediaKeys||data?.drm||data?.media?.drm)return [];
    const s=selection?.id===id?selection:selectNote(id,location.pathname===installedPath?0:performance.now());
    const urls=new Map(),backups=[],excluded=new Set();
    function dimensions(t){
      const w=Number(t.width||t.videoWidth||t.video_width),h=Number(t.height||t.videoHeight||t.video_height);
      if(w>0&&h>0)return Math.min(w,h);
      for(const label of [t.quality,t.qualityType,t.quality_type,t.definition,t.resolution,t.name]){
        const match=String(label||'').match(/(?:^|\D)(240|360|480|540|720|1080|1440|2160|4320)p?(?!\d)/i);
        if(match)return Number(match[1]);
      }
      return 0;
    }
    function format(t,hint){
      const name=String(hint||t.videoCodec||t.video_codec||t.codec||t.codecs||'').toLowerCase();
      return /avc|h\.?264/.test(name)?'h264':/hevc|hev1|hvc1|h\.?265/.test(name)?'h265':
        /av01|av1/.test(name)?'av1':/vp0?9/.test(name)?'vp9':'';
    }
    function watermark(t){
      const flag=t.hasWatermark??t.has_watermark??t.watermark??t.waterMark;
      return flag===true||flag===1||flag==='1'?1:flag===false||flag===0||flag==='0'?-1:0;
    }
    function add(raw,origin,t={},hint=''){
      const url=mediaAddress(raw);
      if(!url||excluded.has(url)||/audio|_a\d+\.|(?:^|[\/._-])(?:chunk|seg(?:ment)?|init|preview|sprite|thumb)[_-]?\d*(?:[\/._-]|$)/i.test(new URL(url).pathname))return;
      const existing=urls.get(url);
      if(!existing&&urls.size>=32)return;
      const row=existing||{url,origin,codec:'',pixels:0,mark:0,stream:false};
      if(origin==='page'||row.origin==='backup')row.origin=origin;
      if(origin==='stream')row.stream=true;
      row.codec=row.codec||format(t,hint);
      row.pixels=row.pixels||dimensions(t);
      const flag=watermark(t);
      if(flag===1||!row.mark)row.mark=flag;
      urls.set(url,row);
    }
    function track(t,origin,hint=''){
      if(!t)return;
      if(typeof t==='string'){add(t,origin,{},hint);return;}
      const primary=t.masterUrl||t.master_url||t.url||t.src;
      const mirrors=t.backupUrls||t.backup_urls;
      if(t.drm||t.audioOnly||t.audio_only||/^audio/i.test(t.mimeType||t.type||'')){
        for(const raw of [primary,...(Array.isArray(mirrors)?mirrors:[])]){
          const url=mediaAddress(raw);if(url){excluded.add(url);urls.delete(url);}
        }
        return;
      }
      add(primary,origin,t,hint);
      if(Array.isArray(mirrors))for(const raw of mirrors.slice(0,2))backups.push([raw,t,hint]);
    }
    function list(values,origin,hint){
      if(Array.isArray(values)){for(const t of values.slice(0,32))track(t,origin,hint);}
      else track(values,origin,hint);
    }
    // Collect the exact selected media URL before the variants from the note.
    // Keep signed queries intact. Codec and resolution are not watermark flags.
    if(video){
      add(video.currentSrc,'page',{width:video.videoWidth,height:video.videoHeight});
      add(video.src,mediaAddress(video.currentSrc)?'config':'page');
      add(video.dataset.src,'config');
      const host=video.closest('.xgplayer,.player-el,.video-player-media');
      const player=video.player||host?.player;
      if(player){
        list(player.curDefinition,'page');
        list(player.currentSrc,'page');
        list(player.config?.url,'config');
        list(player.config?.definition?.list,'config');
      }
      for(const source of all('source',video))track(source,'config');
    }
    const streams=data?.media?.stream||data?.stream;
    if(Array.isArray(streams))list(streams,'stream');
    else for(const name of ['h264','avc','h265','hevc','av1','vp9','hls','dash'])list(streams?.[name],'stream',name);
    list(data?.url,'direct');list(data?.media?.url,'direct');list(data?.masterUrl||data?.master_url,'direct');
    list(item.videoUrl||item.video_url,'direct');
    for(const [raw,t,hint] of backups)add(raw,'backup',t,hint);
    // A single blob request may identify which structured rendition the page
    // selected. Never promote an unrelated preload over known note URLs.
    if(video&&s.files.size===1&&all('video',noteRoot()).length===1&&
       (!video.currentSrc||video.currentSrc.startsWith('blob:'))){
      const [path,raw]=s.files.entries().next().value;
      const match=urls.get(raw)||Array.from(urls.values()).find(x=>new URL(x.url).pathname===path);
      if(match||(!urls.size&&!excluded.size)){
        add(raw,'page');
        if(match&&urls.has(raw))Object.assign(urls.get(raw),{codec:match.codec,pixels:match.pixels,mark:match.mark});
      }
    }
    if(!urls.size&&!excluded.size&&location.pathname===installedPath){
      for(const tag of all('meta[property="og:video"],meta[property="og:video:url"],meta[property="og:video:secure_url"]'))add(tag.content,'direct');
    }
    return [...urls.values()];
  }
  function detail(n,blocked){
    const video=noteVideo(n);
    const id=location.pathname.split('/').filter(Boolean).pop();
    const item=currentItem(id);
    const photos=pictures(n,item);
    const lives=livePhotos(item,photos);
    // Keep the optional save action tied to this exact HTML player.
    const clip=video?(mediaUrl(video.currentSrc)||mediaUrl(video.src)||mediaUrl(q('source',video)?.src)):'';
    const playerSource=!!clip;
    const comments=readComments(n);
    // A comment can be mounted before the author header during hydration.
    // Never use a reply's avatar/name as a transient note author.
    const header=all('.author-wrapper,.author,.note-author',n).find(el=>
      !el.closest(commentSel+',.comments-container,.comments-el,.comments-wrapper,.recommend-container'));
    const pressed=(s,re)=>{const a=q('.engage-bar '+s,n);return !!a&&(re.test(q('use',a)?.getAttribute('xlink:href')||q('use',a)?.getAttribute('href')||'')||!!q('.active,.liked,.collected',a))};
    const isVideo=item.type==='video'||(item.type!=='normal'&&(!!video||!!item.video?.media?.stream||(!photos.some(Boolean)&&!!q('.video-player-media',n))));
    const playback=isVideo&&!blocked?noteStreams(id,item,video):[];
    const permissions=[item,item.video,item.shareInfo,item.share_info,item.shareInfo?.function,item.share_info?.function];
    const saveBlocked=blocked||!!video?.mediaKeys||!!video?.controlsList?.contains?.('nodownload')||
      permissions.some(p=>p&&(p.disableDownload||p.disable_download||p.forbidDownload||p.forbid_download||
        p.allowDownload===false||p.allow_download===false||p.canDownload===false||p.can_download===false));
    return {url:location.href,saveBlocked,playerSource,title:txt('#detail-title,.note-content .title',n)||item.title||'',desc:txt('#detail-desc,.note-content .desc',n)||item.desc||'',date:txt('.note-content .date',n),time:item.time||0,
      declaration:txt('.note-content .author-declaration,.note-content .author-statement,.note-content .declaration,.note-content .statement,.note-content .declaration-text',n).slice(0,160),
      author:header&&txt('.username,.name',header)||item.user?.nickname||'',
      avatar:header&&img('img.avatar,.avatar img,img',header)||item.user?.avatar||'',
      profile:header&&(header.matches(profile)?header.href:link(profile,header))||'',
      commentsEnd:commentsEnd(n),playback,playerInstance:video?ref(video):'',
      images:isVideo?[]:photos,lives:isVideo?[]:lives,video:clip,playerReady:!!video&&!video.error,playerError:!!video?.error,isVideo,likes:txt('.engage-bar .like-wrapper .count',n),collect:txt('.engage-bar .collect-wrapper .count',n),count:txt('.engage-bar .chat-wrapper .count',n),liked:pressed('.like-wrapper',/liked|filled/),collected:pressed('.collect-wrapper',/collected|filled/),comments,tags:(item.tagList||[]).map(t=>t.name).filter(Boolean)};
  }
  const groups={profile:'#userPageContainer,.user-page,.user-page-container,.user-layout',search:'.search-result-page,.search-page,.search-result-layout,#global',alert:'.notification-page,.notification-container,.notification-layout'};
  function profileName(label){
    const text=label.replace(/[\s·：:]/g,'').replace(/[(（]?\d+(?:\.\d+)?[万千wW+]*[）)]?$/,'');
    if(/^(笔记|发布|我的笔记|作品)$/.test(text))return '笔记';
    if(/^(点赞|赞过|喜欢|我的点赞|点赞笔记|我赞过的|赞过的笔记)$/.test(text))return '点赞';
    if(/^(收藏|我的收藏|收藏笔记|收藏的笔记)$/.test(text))return '收藏';
    if(/^(浏览记录|浏览历史|历史记录|足迹)$/.test(text))return '浏览记录';
    return /^(专辑|合集|收藏夹|瞬间|直播回放|动态)$/.test(text)?text:'';
  }
  function tabTitle(type,node){
    if(type==='profile')return profileLabel(node);
    const text=(txt('.reds-tab-item-name,.tab-title,.tab-name,.label',node)||str(node)).replace(/[\s·：:]/g,'').replace(/[（(]?\d+(\.\d+)?[万千wW+]*[）)]?$/,'');
    if(type==='search')return text==='全部'?'笔记':/^(笔记|用户)$/.test(text)?text:'';
    if(/^(赞和收藏|点赞和收藏|赞与收藏|点赞与收藏|赞和收录)$/.test(text))return '赞和收藏';
    if(/^(评论和@|评论和提及|评论与@|评论及@|评论和@我|评论和＠)$/.test(text))return '评论和@';
    if(/^(新增关注|新关注|新增粉丝)$/.test(text))return '新增关注';
    return '';
  }
  function tabs(type){
    const root=all(groups[type]).find(displayed)||document;
    if(type==='profile')return profileTabs(root);
    const bar=
      type==='search'?all('.search-tabs,.search-tab-list,.search-type,.search-type-list,.search-result-tabs,.search-tab-container,.search-layout__tabs,.search-tabs-container,.search-tab-wrapper,.reds-tabs-list,.reds-tab-list,.tabs,.tab-wrapper,.type-list,.channel-container,[role=tablist]',root).find(x=>displayed(x)&&str(x).includes('用户')&&/笔记|全部/.test(str(x))):null;
    const result=new Map();
    const common='.reds-tab-item,.tab-item,[role=tab],.user-tabs > .tab,.notification-tabs > .tab,.tabs-list > .tab';
    const selector=common+(bar?',.tab,.item,.reds-tab,button,a,li,div,span':type==='search'?',.search-tab,.search-type-item,.search-type__item,.search-tab-item,.type-item,.channel,.tab,.tabs > div,button,a[href*="search_result"]':'');
    for(const el of all(selector,bar||root)){
      if(bar&&el.parentElement?.closest(common)&&!el.matches(common))continue;
      if(!displayed(el)||el.closest('.side-bar,.note-item,.bottom-menu,.sub-tab-list,.xhs-user-page-sub-bar'))continue;
      const name=tabTitle(type,el);
      if(name&&(!result.has(name)||(!active(result.get(name))&&active(el))))result.set(name,el);
    }
    if(type==='search'&&(!result.has('用户')||!result.has('笔记'))){
      // Keep the fallback scoped to a single row containing both search modes.
      for(const item of all('div,li,span',root)){
        if(item.childElementCount||item.textContent.trim()!=='用户'||!displayed(item)||item.closest('.note-item,.side-bar,.user-item,.user-card,nav'))continue;
        let row=item.parentElement;
        for(let depth=0;row&&depth<4;depth++,row=row.parentElement){
          if(row.textContent.length>100)break;
          if(!/笔记|全部/.test(row.textContent))continue;
          for(const choice of all('a,button,li,div,span',row)){
            if(!displayed(choice))continue;
            const label=tabTitle('search',choice);
            if(/^(笔记|用户)$/.test(label)&&(!result.has(label)||active(choice)))result.set(label,choice);
          }
          break;
        }
        if(result.has('用户'))break;
      }
    }
    return [...result.values()];
  }
  function people(root){
    const result=new Map();
    for(const a of all(profile,root)){
      if(a.origin!==location.origin||!/^\/user\/profile\/[^/]+\/?$/.test(a.pathname)||!displayed(a)||
         a.closest(hiddenSection+',.note-item,.side-bar,.sidebar,.bottom-menu,.recommend-container,.user-page,.comment-item,header,nav'))continue;
      const row=a.closest('.user-item,.user-card,.user-info-item,.user-list-item,.user-result-item,.search-user-item,.search-user-card,.user-list > *,[class*="user-list__item"]')||a.closest('.user-container,.user-info')||a.parentElement;
      if(!row||!inPane(row))continue;
      const avatar=img('.avatar img,img.avatar,.user-avatar img,img',row)||background(q('.avatar,.user-avatar',row));
      const name=txt('.user-name,.username,.name,.nickname,.user-nickname,.user-title,.user-name-text,.title,[class*="nickname"],[class*="user-name"]',row)||a.getAttribute('title')||str(a).split('\n')[0];
      const info=str(row).split('\n').map(t=>t.trim()).filter(t=>t&&t!==name&&!/^(已关注|关注|回关|私信)$/.test(t)).join('  ');
      if(!name||name.length>80||(!avatar&&!/粉丝|小红书号|笔记[・：:]/.test(info)))continue;
      const key='user:'+a.pathname.replace(/\/$/,'');
      if(!result.has(key))result.set(key,{id:ref(a),key,url:a.href,profile:a.href,person:true,avatar,author:name,title:info.slice(0,160)});
    }
    return [...result.values()];
  }
  function searchTabs(){
    const section=sectionOf('search');
    return section.name==='用户'?people(section.root):sectionRows(section.root,'search');
  }
  const filterGroups={
    '排序依据':['综合','最新','最多点赞','最多评论','最多收藏'],
    '笔记类型':['不限','视频','图文'],
    '发布时间':['不限','一天内','一周内','半年内'],
    '搜索范围':['不限','已看过','未看过','已关注']
  };
  const filterMenu='.filter-panel,.filter-container,.filters-wrapper,.filter-dropdown,.filter-content,.search-filter,.filters,.filter-list,[class*="filter-panel"],.sort-container';
  const filterTitle=/^(排序依据|排序方式|笔记类型|发布时间|搜索范围)/;
  function filterOptions(){
    const options=new Map(),lists=all(filterMenu).filter(displayed);
    for(const menu of lists.filter(n=>!lists.some(p=>p!==n&&p.contains(n)))){
      for(const n of all('button,li,span,div,[role=option],label',menu)){
        if(n.closest('.note-item,.user-item,.side-bar,:disabled,[aria-disabled=true]')||!displayed(n))continue;
        const raw=str(n).replace(/\s+/g,'');
        if(!raw||raw.length>10||Array.from(n.children).some(x=>displayed(x)&&str(x).replace(/\s+/g,'')===raw))continue;
        // The site can render two copies of the same label inside a single option.
        let name=raw.replace(/^(.+)\1$/,'$1').replace('以内','内');
        if(name==='全部')name='不限';
        if(!Object.values(filterGroups).some(values=>values.includes(name)))continue;
        let label='',selected=false,node=n;
        for(let el=n;el&&menu.contains(el);el=el.parentElement){
          const text=str(el).replace(/\s+/g,'');
          const match=text.match(filterTitle);
          if(match){label=match[0].replace('排序方式','排序依据');break;}
          if(el!==n&&text!==raw&&text!==raw+raw)continue;
          selected=selected||active(el)||el.getAttribute('aria-checked')==='true'||el.dataset.selected==='true';
          if(el.matches('button,li,[role=option],.filter-item,.filter-option'))node=el;
        }
        if(!label){
          const groups=Object.keys(filterGroups).filter(key=>filterGroups[key].includes(name));
          if(groups.length===1)label=groups[0];
        }
        if(!filterGroups[label]?.includes(name))continue;
        const key=label+'/'+name;
        if(!options.has(key)||selected)options.set(key,{name,label,node,selected});
      }
    }
    return [...options.values()];
  }
  function showFilters(){
    if(login()||!/^\/search_result(?:_ai)?\/?$/.test(location.pathname))return false;
    if(filterOptions().length)return true;
    const control=all('.filter-btn,.filter-icon,.filter-trigger,.filter-button,.filter,.search-filter,button,span,div')
      .find(n=>displayed(n)&&!n.closest('.note-item,.user-item,.filter-panel')&&
        (n.textContent.trim()==='筛选'||n.matches('.filter,.filter-btn,.filter-trigger')&&str(n).trim().startsWith('筛选')));
    if(!control)return false;
    for(const evt of ['mouseover','mouseenter'])control.dispatchEvent(new MouseEvent(evt,{bubbles:true,view:window}));
    if(!filterOptions().length)click(q('.filter-btn,.filter-trigger,.filter-button',control)||control);
    return true;
  }
  let filterJob=null;
  function applyFilters(arg){
    if(login()||!/^\/search_result(?:_ai)?\/?$/.test(location.pathname))return false;
    const request=JSON.parse(arg),keys=Object.keys(filterGroups);
    if(!keys.every(k=>filterGroups[k].includes(request[k])))return false;
    const query=()=>new URL(location.href).searchParams.get('keyword');
    const job=filterJob={term:query(),values:{},failed:[],running:true};
    const old=searchTabs().map(row=>row.key+'#'+row.title).join('|');
    let index=0,tries=0;
    function next(){
      if(filterJob!==job)return;
      if(login()||!/^\/search_result(?:_ai)?\/?$/.test(location.pathname)||job.term!==query()){
        job.failed.push(...keys.slice(index));index=keys.length;
      }
      if(index===keys.length){
        job.running=false;dirty=true;
        if(job.changed)filterChange={old,includeTitle:true,at:performance.now()};
        return;
      }
      const label=keys[index],name=request[label],initial=filterGroups[label][0];
      const previous=request.previous?.[label]||initial;
      if(previous===initial&&name===initial){index++;next();return;}
      let opts=filterOptions().filter(o=>o.label===label);
      if(!opts.length&&!tries)showFilters();
      if(!opts.length)opts=filterOptions().filter(o=>o.label===label);
      const option=opts.find(o=>o.name===name);
      if(!option&&tries++<5){setTimeout(next,100);return;}
      tries=0;index++;
      const active=opts.find(o=>o.selected)?.name||previous;
      if(name===active&&option){job.values[label]=name;next();return;}
      if(!option||!click(option.node)){job.failed.push(label);job.values[label]=active;next();return;}
      job.changed=true;job.values[label]=name;
      setTimeout(next,230);
    }
    filterChange=null;dirty=true;next();return true;
  }
  const entrySelector='.notification-page .container,.notification-page .notification-item,.notification-item,.notification-container .interaction-item';
  // A title, the query string and even the route to the same note can change
  // during hydration. Only the note id identifies the list across these paints.
  function rowKey(row,type){
    if(type==='alert')return [row.name,row.preview,row.body,row.url,row.cover].join('|');
    if(type==='live')return row.key;
    return row.url?new URL(row.url).pathname.split('/').filter(Boolean).pop():row.cover||row.key;
  }
  let switchState=null,filterChange=null;
  function beginSwitch(type,name,section,rows){
    if(switchState?.type===type&&switchState.name===name)return;
    const prior=switchState?.type===type?switchState:null;
    const before=new Map(rows.map(r=>[rowKey(r,type),r.id]));
    // Going straight back to the previously rendered tab may reuse every node.
    const returning=prior?.previous===name?prior.origin:null;
    if(prior&&!returning)for(const [key,id] of prior.before)if(!before.has(key))before.set(key,id);
    switchState={type,name,before,previous:prior?.previous||section.name,origin:prior?.origin||before,
      returning,root:section.root,empty:str(sectionEmpty(section.root)),at:performance.now()};
  }
  function emptyNode(){return all('.empty-container,.empty-state,.no-data,.empty-text,.empty-desc,.error-page .desc,.user-page .empty,.notification-page .empty').find(visible)}
  const sectionEmpty=root=>all('.empty-container,.empty-state,.no-data,.empty-text,.empty-desc,.empty,.error-page .desc,.empty-box,.no-content,.empty-tip,.no-notes,.user-page-empty,.private-tip,.history-empty',root).find(el=>displayed(el)&&!el.closest('.note-item,.recommend-container'));
  function settle(type,out,section){
    const change=switchState;
    if(!change||change.type!==type)return;
    const keys=out.rows.map(r=>rowKey(r,type));
    const bound=section.bound&&section.root!==change.root;
    const old=keys.filter(k=>change.before.has(k));
    const restored=change.returning&&keys.every(k=>change.returning.has(k));
    // A partially patched shared grid can contain the new first card followed
    // by the old tail. Don't let the native pagination cache ingest that tail.
    const retained=keys.some((key,i)=>change.before.has(key)&&change.before.get(key)===out.rows[i].id);
    const replaced=keys.length>old.length&&old.length<change.before.size;
    const recreated=type==='profile'&&!retained&&keys.length===old.length&&keys.length===change.before.size;
    const fresh=keys.length&&(restored||!old.length||(!retained&&(bound||replaced))||recreated);
    const empty=!keys.length&&out.empty&&(bound||restored||out.empty!==change.empty);
    if(type==='profile'&&(fresh||empty)&&section.name!==change.name&&profileChoice===change.name&&
       !section.list.some(profileActive)&&section.names.includes(change.name)){
      section.name=change.name;out.tab=section.names.indexOf(change.name);
    }
    if(section.name!==change.name||(!fresh&&!empty)){
      // An empty render pass followed by the same old cards isn't a new list.
      // Stop polling on timeout, but keep the guard for any late DOM mutation.
      change.expired=performance.now()-change.at>=4000;
      out.pending=!change.expired;out.sectionUnavailable=change.expired;out.switchTarget=change.name;
      out.rows=[];out.empty='';return;
    }
    switchState=null;
  }
  function inPane(el){
    if(!displayed(el)||el.closest(hiddenSection)||getComputedStyle(el).opacity==='0')return false;
    // The site's flex tab strip leaves the other panes rendered off screen.
    // Never clip vertically: scrolling still needs the rows below the fold.
    const r=el.getBoundingClientRect();
    if(!r.width)return true;
    const clip=el.closest('.reds-tab-pane-list')?.getBoundingClientRect();
    const left=clip?.width?clip.left:0,right=clip?.width?clip.right:innerWidth;
    return r.right>left&&r.left<right;
  }
  function visibleProfileLists(name,root){
    const selector=profileLists[name];
    if(!selector)return [];
    const visible=el=>!el.closest(profileBars+','+profileExclude)&&inPane(el);
    const inPage=all(selector,root).filter(visible);
    // Some releases mount the history drawer next to the profile. Only use
    // that layer after the corresponding button was explicitly selected.
    if(name==='浏览记录'&&profileChoice===name&&root!==document&&!inPage.length){
      return all(selector).filter(el=>!root.contains(el)&&el.closest('[role=dialog],.history-container,.browse-history,#userHistoryFeeds')&&visible(el));
    }
    return inPage;
  }
  function sectionOf(type){
    const list=groups[type]?tabs(type):channels();
    let index=list.findIndex(type==='profile'?profileActive:active);
    if(type==='profile'){
      const owner=location.pathname.split('/').slice(0,4).join('/');
      if(owner!==profileOwner){profileChoice='';profileOwner=owner;}
      if(index<0&&profileChoice)index=list.findIndex(n=>tabTitle(type,n)===profileChoice);
    }
    if(index<0&&list.length===1)index=0;
    if(index<0&&list.length&&['search','profile'].includes(type)){
      const fallback=type==='search'&&q('.user-list,.search-user-list,.users-container')&&!q(cards)?'用户':'笔记';
      index=list.findIndex(n=>tabTitle(type,n)===fallback);
    }
    const selected=list[index];
    const names=list.map(n=>groups[type]?tabTitle(type,n):title(n));
    const root=groups[type]?all(groups[type]).find(displayed)||document:
      selected?.closest('.feeds-page,.xhs-red-feeds-page')||document;
    let chosenLists;
    if(type==='profile'&&profileChoice&&names.includes(profileChoice)&&names[index]!==profileChoice){
      // A sticky toolbar may retain the previous selection. Require evidence
      // of a visible, named destination before overriding an active marker.
      const target=visibleProfileLists(profileChoice,root);
      if(target.length&&(profileChoice==='浏览记录'||!visibleProfileLists(names[index],root).length)){
        index=names.indexOf(profileChoice);chosenLists=target;
      }
    }
    const section={list,index,names,name:names[index],root};
    const bind=el=>({...section,bound:true,root:inPane(el)?el:null});
    const controls=list[index]?.getAttribute('aria-controls');
    if(controls&&document.getElementById(controls))return bind(document.getElementById(controls));
    if(type==='profile'&&profileLists[section.name]){
      const shown=chosenLists||visibleProfileLists(section.name,root);
      if(shown.length===1)return bind(shown[0]);
      if(shown.length>1){
        const parent=shown.find(p=>shown.every(el=>p.contains(el)));
        if(parent)return bind(parent);
        return {...section,bound:true,root,parts:shown};
      }
    }
    if(type==='live')return section;
    const paneSelector='[role=tabpanel],.reds-tab-pane,.tab-pane,.tab-panel,.tab-content-item,.reds-tab-pane-list > *'+
      (type==='profile'?',.xhs-user-page-tab-panel,.xhs-user-page-tab-pane,.reds-tabs-pane,.user-tab-panel,.user-page-tab-content > [data-tab]':'');
    const panes=all(paneSelector,root)
      .filter(n=>!n.closest('.note-item,.recommend-container,.note-detail-mask')&&!n.parentElement.closest(paneSelector));
    // Some versions keep a separate grid for each tab without tabpanel roles.
    const explicit=panes.length>0;
    if(!explicit){
      for(const selector of ['.feeds-tab-container','.feeds-container','.note-list']){
        const grids=all(selector,root).filter(n=>!n.closest('.recommend-container,.note-detail-mask'));
        if(grids.length>1){panes.push(...grids);break;}
      }
    }
    if(!panes.length)return section;
    const linked=panes.find(p=>list[index]?.id&&p.getAttribute('aria-labelledby')===list[index].id||
      section.name&&(p.dataset.tab===section.name||p.getAttribute('aria-label')===section.name));
    if(linked)return bind(linked);
    const shown=panes.filter(inPane),current=shown.filter(marked);
    if(type==='profile'&&shown.length===1&&(panes.length>1||!explicit))return bind(shown[0]);
    if(current.length===1)return bind(current[0]);
    if(!explicit&&shown.length===1)return {...section,root:shown[0]};
    if(index>=0&&list.length===panes.length&&panes.length>1)return bind(panes[index]);
    if(shown.length===1)return {...section,root:shown[0]};
    if(type==='profile'&&index>=0&&shown.length>1){
      // History can add several day groups. Keep them together and ignore hidden sibling grids.
      if(!explicit&&section.name==='浏览记录'&&shown.every(el=>el.closest('.history-list,.history-container,.browse-history,.history-page')))return section;
      const match=shown.find(el=>el.dataset.tab===section.name);
      if(match)return bind(match);
    }
    return {...section,root:null};
  }
  function sectionRows(root,type){
    const exclude=type==='profile'?hiddenSection+',.recommend-container':hiddenSection;
    if(type!=='profile')return all(cards,root).filter(n=>!n.closest(exclude)).map(card).filter(Boolean);
    if(!root)return [];
    const nodes=all('.note-item,.note-card,.history-item,.history-note,.history-note-item,.collect-note-item,.xhs-note-card,[data-note-id]',root);
    const rows=new Map();
    for(const node of nodes){
      if(node.closest(exclude)||!inPane(node)||q('.note-item,.history-note-item',node))continue;
      const row=card(node);
      if(row?.key)rows.set(row.key,row);
    }
    // Some history/favourites layouts use a plain link with an image, without .note-item.
    for(const anchor of all('a[href*="/explore/"],a[href*="/discovery/item/"],a[href*="/user/profile/"],a[href*="/red_video/"]',root)){
      if(!q('img',anchor)||anchor.closest(exclude+',.note-item,.note-card,.user-info,.user-actions,nav,header')||!inPane(anchor))continue;
      const row=card(anchor);
      if(row?.url&&!rows.has(row.key))rows.set(row.key,row);
    }
    return [...rows.values()];
  }
  function profileRows(section){
    if(!section.parts)return sectionRows(section.root,'profile');
    const rows=new Map();
    for(const group of section.parts)for(const row of sectionRows(group,'profile'))rows.set(row.key,row);
    return [...rows.values()];
  }
  function alerts(root){
    const entries=all(entrySelector,root).filter(x=>displayed(x)&&q('.interaction-hint,.main,.avatar',x));
    return entries.filter(x=>!entries.some(y=>y!==x&&x.contains(y))).map(x=>message(x,true)).filter(Boolean);
  }
  const chatSelector='.xhs-im-conv-item,.conversation-item,.chat-list-item,.session-item,.contact-item,.chat-list > .chat-item,.conversation-list > .item,.chat-list > .item';
  const recipientSelector='.xhs-im-chat-window__header-name,.chat-header .name,.chat-title,.chat-window .nickname,.conversation-header .name,.chat-header .user-name';
  const contactName=n=>txt('.xhs-im-conv-item__name,.name,.nickname,.user-name,.username,.title,.contact-name,.session-name',n)||str(n).split('\n')[0];
  function message(n,alert){
    const parts=str(n).split('\n').filter(Boolean),name=contactName(n);
    if(!name)return;
    const action=alert?(noteAnchor(n)||q('.interaction-content,.note-image,.note-cover',n)||n):n;
    return {id:ref(action),key:ref(n),contact:alert?"":name,name,avatar:img('.avatar img,img.avatar,img',n),preview:txt('.xhs-im-conv-item__summary-text,.xhs-im-conv-item__summary,.last-message,.msg-content,.last-msg,.summary,.message-text,.interaction-hint',n)||parts.slice(1,3).join(' '),body:alert?txt('.comment-content,.interaction-content,.content',n):'',date:txt('.xhs-im-conv-item__time,.time,.date,.timestamp',n),badge:txt('.xhs-im-conv-item__badge,.unread-count,.badge,.reds-badge',n),url:noteAnchor(n)?.href||'',profile:link(profile,n),cover:img('.note-cover img,.note-image img,img.note-image',n)};
  }
  const liveCards='.live-item,.xhs-live-note-item,.live-card,.live-room-card,.live-item-container';
  const liveLink='a[href*="/livestream/"],a[href*="/live/"]';
  function live(n){
    const a=n.closest(liveLink)||q(liveLink,n)||q('a.cover',n)||n;
    const art=q('.cover,.xhs-live-note-item-cover,[class*="room-cover"]',n)||n;
    const cover=img('img',art)||src(art)||background(art)||img('img',n),url=a.href||'';
    if(!cover&&!url)return;
    return {key:(a.pathname||cover),id:ref(a),url,cover,title:txt('.title,.room-title,[class*=title]',n)||str(n).split('\n')[0],avatar:img('img.author-avatar,.author img,.living-avatar img',n),author:txt('.name,.nickname,[class*=name]',n),likes:txt('.count,.watch-count',n),ratio:.84,live:true};
  }
  function rooms(){
    const nodes=new Set(all(liveCards+','+liveLink).map(n=>n.closest(liveCards)||n));
    return Array.from(nodes).map(live).filter(Boolean);
  }
  function channelRows(out,rows,section){
    out.channels=section.names;out.index=section.index;
    out.rows=rows;
    if(/^\/red_video(?:\/|$)/.test(location.pathname)&&!rows.length&&all('video').some(displayed))out.redVideo=true;
  }
  // Embedded message commands are atomic against the current document. We do not
  // reload a thread or recover it by nickname (different people can share one).
  const chatEditor='.xhs-im-input-bar-editor[contenteditable=true],.xhs-im-input-bar-editor textarea,.chat-input textarea,.chat-input [contenteditable=true],.input-area textarea,.input-area [contenteditable=true]';
  function chatControl(command){
    const api=window.__brData;
    if(!api?.inbox||!api.official||api.fullSite||!/^\/(chat|im|message)(\/|$)/.test(location.pathname)||login())return 'unavailable';
    const wins=all('.xhs-im-chat-window,.im-chat-window').filter(displayed);
    const list=all('.xhs-im-conv-list,.conversation-list,.chat-list,.session-list,.im-conversation-list').find(displayed);
    // The site's exact conversation-empty markers also appear without a list wrapper.
    // Generic .empty-state is not evidence of an empty inbox.
    const empty=all('.xhs-im-conv-list__empty,.xhs-im-conv-list_empty-text').some(displayed);
    if(wins.length>1)return 'unavailable';
    const win=wins[0];
    const editor=win&&all(chatEditor,win).find(displayed);
    const recipient=win&&all(recipientSelector+',.im-chat-window__header-name',win).find(displayed);
    const thread=!!win&&!!(editor||recipient);
    if(!thread){
      // Alternate or partly hydrated chat layouts can expose a list while a thread
      // is open. Do not interpret an unknown window, visible composer, message
      // list, or selected conversation as authorization to reload.
      if(win||all('.xhs-im-msg-list,.im-msg-list,.message-list,.xhs-im-input-bar,.chat-input,.chat-footer,.input-area,'+chatEditor).some(displayed))return 'unavailable';
      const rows=all(chatSelector+',.im-conversation-item,[data-conversation-id]',list||document);
      if((!list&&!empty)||!/^\/(chat|im|message)\/?$/.test(location.pathname)||rows.some(n=>displayed(n)&&marked(n)))return 'unavailable';
      if(command==='back')return 'root';
      if(command==='refresh'){
        location.reload();
        return 'reload';
      }
      return 'unavailable';
    }
    const header=all('.xhs-im-chat-window__header,.im-chat-window__header,.chat-header,.conversation-header',win).find(displayed);
    const controls=all('button,[role=button],[aria-label],[title],[class*="back"],[class*="Back"]',header||win).filter(n=>{
      if(!displayed(n)||n.matches(':disabled,[aria-disabled=true]'))return false;
      if(!header){
        const box=win.getBoundingClientRect(),r=n.getBoundingClientRect();
        if(r.top>box.top+100||r.bottom<box.top-4)return false;
      }
      if(n.closest('.xhs-im-msg-list,.im-msg-list,.message-list,.xhs-im-input-bar,.chat-input,.input-area'))return false;
      return true;
    });
    const label=n=>([n.getAttribute('aria-label'),n.getAttribute('title'),str(n)].filter(Boolean).map(v=>v.trim()));
    const press=n=>{
      if(!n?.isConnected)return false;
      if(typeof n.click==='function')return click(n);
      n.dispatchEvent(new MouseEvent('click',{bubbles:true,cancelable:true}));dirty=true;return true;
    };
    if(command==='refresh'){
      // Only use an explicitly exposed refresh control in the conversation header.
      const hits=controls.filter(n=>label(n).some(v=>/^(刷新|刷新消息|重新加载消息|重新加载|refresh|reload)$/i.test(v)));
      const unique=hits.filter(n=>!hits.some(other=>other!==n&&other.contains(n)));
      return unique.length===1&&press(unique[0])?'refresh':'retain';
    }
    if(command==='back'){
      const control=controls.find(n=>{
        const cls=String(n.className?.baseVal||n.className||'');
        return /(?:^|[\s_-])back(?:$|[\s_-])/i.test(cls)||label(n).some(v=>/^(返回|返回列表|返回会话列表|back)$/i.test(v));
      });
      if(control&&press(control))return 'back';
      // No official back button. Avoid losing a draft, pending media or IM state when
      // there is no reliable way to leave this specific thread.
      if(!editor||!recipient||!str(recipient)||!/^\/chat\/?$/.test(location.pathname))return 'retain';
      const hasDraft=String(editor.value||editor.innerText||editor.textContent||'').trim()||
        q('img,video,audio,iframe,canvas,[data-attachment]',editor)||
        all('input[type=file]',win).some(n=>n.files?.length)||
        all('[class*="preview"],[class*="attachment"]',win).some(n=>displayed(n)&&n.closest('.xhs-im-input-bar,.chat-input,.input-area'));
      if(hasDraft)return 'retain';
      location.reload();
      return 'reload';
    }
    return 'unavailable';
  }
  function conversationItem(x){
    const bubble=q('.chat-item__bubble,.bubble,.content,.text,.message-content',x);
    const cover=img('.chat-item__bubble--image img,.image-message img,.msg-image img',x);
    const mine=!!q('.chat-item__bubble--me,.chat-item__body--right,.chat-item__content--right',x)||/self|right|mine|send/.test(x.className+' '+x.parentElement?.className);
    return {key:ref(x),body:str(bubble)||txt('.chat-item__pure',x)||(cover?'':str(x)),mine,avatar:img('img.chat-item__avatar-img,img.avatar,.avatar img',x),cover};
  }
  function get(type,force){
    if(!dirty&&!force&&!(type==='relations'&&relationNeed)&&!(type==='search'&&filterChange)&&(!switchState||switchState.type!==type||switchState.expired))return null;
    dirty=false;refs.clear();
    if(type==='relations'){
      const blocked=!!login()||/\/login|\/captcha/.test(location.pathname);
      const verify=all('.captcha-container,#captcha-container,.verify-container').some(visible)||/captcha|verify/.test(location.pathname);
      const out=blocked||verify?{path:location.pathname,blocked,verify}:relationData();
      const result=JSON.stringify(out);if(!force&&saved===result)return null;saved=result;return out;
    }
    const account=state().user?.userInfo||state().user?.user_info||state().user?.currentUser||{};
    const me=account._rawValue||account.value||account,uid=me.userId||me.user_id||me.id||'';
    const user=link('.side-bar '+profile+',.sidebar '+profile+',.side-bar-component '+profile+',.bottom-menu '+profile+',.bottom-menu-ai '+profile+',.bottom-bar '+profile+',nav a[href*="/user/profile/"][aria-label="我"]')||(/^[a-z0-9]{12,40}$/i.test(uid)?location.origin+'/user/profile/'+uid:'');
    const out={path:location.pathname,user:me.guest?'':user,blocked:!!login()||/\/login|\/captcha/.test(location.pathname),verify:all('.captcha-container,#captcha-container,.verify-container').some(visible)||/captcha|verify/.test(location.pathname),empty:str(emptyNode()).slice(0,100)};
    out.ready=document.readyState!=='loading';
    out.guest=me.guest===true||!!all('.side-bar .login-btn,.side-bar-component.login-btn').find(visible);
    const section=groups[type]||type==='feed'||type==='live'?sectionOf(type):null;
    if(type==='chat'||type==='alert'){
      // Empty IM markup can mount while the site's login decision is still pending.
      out.accountReady=!out.guest&&!!(out.user||me.guest===false&&uid);
    }
    if(type==='search'){
      out.query=new URL(location.href).searchParams.get('keyword')||'';
      out.rawQuery=out.query;
      if(/%[0-9a-f]{2}/i.test(out.query))try{out.query=decodeURIComponent(out.query)}catch(_){}
      out.searchReady=!!q('input.search-input,input#search-input')&&document.readyState!=='loading';
    }
    if(type==='relations')Object.assign(out,relationData());
    else if(type==='note'){
      const n=noteRoot();
      if(n)out.note=detail(n,out.blocked||out.verify);
      else if(!out.blocked&&(/\/(?:404|error)(?:\/|$)/.test(location.pathname)||/This Page Isn.t Available Right Now|该笔记暂时无法浏览|笔记无法展示|笔记已被删除|请打开小红书App扫码查看/i.test(document.body?.innerText?.slice(0,900)||'')))out.unavailable=true;
    }else if(type==='chat'||type==='alert'){
      if(type==='alert')out.rows=alerts(section.root);
      else{
        const entries=all(chatSelector).filter(visible);
        out.rows=entries.filter(x=>!entries.some(child=>child!==x&&x.contains(child))).map(x=>message(x,false)).filter(Boolean);
        out.empty=txt('.xhs-im-conv-list__empty,.xhs-im-conv-list_empty-text').slice(0,100)||out.empty;
      }
    }else if(type==='conversation'||type==='ai'){
      out.recipient=txt(recipientSelector);
      const bubbles=all('.xhs-im-msg-list .chat-item,.xhs-im-chat-window .chat-item');
      out.rows=(bubbles.length?bubbles:all('.message-item,.msg-item,.chat-message,.message-list .message,.bubble-item,.ai-chat-message,.chat-message-item')).filter(visible).map(conversationItem).filter(x=>x.body||x.cover);
    }else if(type==='live'){
      channelRows(out,rooms(),section);
    }else{
      const root=type==='search'?(all('.search-result-container,.search-result-page,.search-page').find(x=>q(cards,x))||document):document;
      const found=type==='profile'?profileRows(section):type==='search'&&section.name==='用户'?people(section.root):section?sectionRows(section.root,type):all(cards,root).map(card).filter(Boolean);
      // Accept rendered results even when the site uses a search-result path variant.
      // Only wait while still on an unrelated page with nothing rendered yet.
      const waiting=type==='search'&&!found.length&&!/^\/search_result/.test(location.pathname);
      const rows=waiting?[]:found;
      if(waiting)out.rows=[];
      else if(type==='feed')channelRows(out,rows,section);else out.rows=rows;
      if(type==='profile'){
        const p=q('#userPageContainer .user-info,#userPageContainer .user,.user-page .user,.user-page .user-info')||q('#userPageContainer,.user-page,.user-page-container');
        if(p){
          const fb=followBtn(),lists=relations();
          out.person={receivedCount:txt('.user-interactions,.user-stats',p).replace(/\s+/g,' ').match(/([\d,.]+[万千亿wWkK]?\+?)\s*获赞与收藏/)?.[1]||'',followingCount:lists['关注']?.count||'',fansCount:lists['粉丝']?.count||'',name:txt('.user-name,.username,.nickname',p),avatar:img('.avatar img,.user-image img,img.avatar,img',p),about:txt('.user-desc,.desc,.bio',p),identity:txt('.user-redId,.user-red-id,.user-id,.user-ip',p),stats:txt('.user-interactions,.data-info,.user-stats',p).replace(/\s+/g,'  '),follow:fb?str(fb):'',following:!!fb&&/^(已关注|互相关注|Following)$/.test(str(fb))};
        }
      }
    }
    if(section){
      if(groups[type]){out.tabs=section.names;out.tab=section.index;}
      out.empty=str(sectionEmpty(section.root)).slice(0,100);
      settle(type,out,section);
      if(type==='search'&&filterJob){
        if(filterJob.running){out.pending=true;out.rows=[];out.empty='';}
        else out.filterResult={values:filterJob.values,failed:filterJob.failed};
      }
      if(type==='search'&&filterChange){
        const signature=out.rows.map(row=>filterChange.includeTitle?row.key+'#'+row.title:row.key).join('|');
        if(section.name==='用户'||signature&&signature!==filterChange.old||out.empty||performance.now()-filterChange.at>2500)filterChange=null;
        else {out.rows=[];out.pending=true;}
      }
    }
    if(!out.pending&&!out.blocked&&!out.verify&&['feed','profile','search','live','alert','chat'].includes(type)){
      const scope=section?.root||document;
      out.pageEnd=all('.no-more,.list-end,.end-text,.end-container,[data-no-more="true"]',scope).some(n=>
        displayed(n)&&!n.closest('.note-item,.notification-item,.comment-item,.reds-tab-item')&&
        /^(?:[—－\s-]*)(?:没有更多(?:了|内容|笔记|通知|结果)?|已经到底了|到底了|全部加载完毕|已加载全部|no more(?: results| items)?|the end)(?:[。！!—－\s-]*)$/i.test(str(n)));
    }
    const result=JSON.stringify(out);if(!force&&saved===result)return null;saved=result;return out;
  }
  function click(n){if(!n?.isConnected)return false;n.click();dirty=true;return true}

  // A reply is a transaction driven by the native composer. The prepare step
  // clicks the exact official row once; polling advances only while the reader
  // is still open. Never retry a submit click automatically.
  let replyJob=null;
  const replyNorm=v=>String(v||'').replace(/[\u200b-\u200f\ufeff]/g,'').trim();
  const quoteNorm=v=>replyNorm(v).normalize('NFKC').replace(/\s+/g,'');
  const replyMatches=(row,req)=>row&&replyNorm(row.user)===replyNorm(req.user)&&replyNorm(row.content)===replyNorm(req.content)&&(!req.profile||row.profile===req.profile);
  function locateReply(note,req){
    if(!note||!req.user)return null;
    // Re-read stable comment data; transient refs are cleared by every snapshot.
    const rows=readComments(note),flat=[];
    for(const row of rows){flat.push(row);for(const reply of row.replies)flat.push(reply);}
    const exact=flat.filter(row=>replyMatches(row,req)&&(req.key?row.key===req.key:row.id===req.id));
    if(exact.length!==1)return null;
    const node=refs.get(exact[0].id);
    return node?.isConnected&&note.contains(node)?{node,row:exact[0],uniqueQuote:flat.filter(row=>replyMatches(row,req)).length===1,root:rows.find(row=>row===exact[0]||row.replies.includes(exact[0]))}:null;
  }
  function replyControl(node){
    return own(node,'.reply.icon-container,.reply-btn,.reply-button,.reply-wrapper,.reply,[aria-label="回复"]')||
      all('button,span,[role=button],.interact-item',node).find(v=>v.closest(commentSel)===node&&visible(v)&&str(v)==='回复');
  }
  const replyEditors='textarea,input[type=text],input:not([type]),[contenteditable]:not([contenteditable=false])';
  const replyInputScope='.engage-bar,.interactions-footer,.comment-input,.comment-input-container,.comment-editor,.comment-composer,.input-box,.input-container,.reply-input,.reply-editor,.input-wrapper,.comment-publish,[class*="comment-input"],[class*="commentInput"],[class*="reply-input"],[class*="replyInput"],[class*="comment-composer"],[class*="commentComposer"]';
  const replyTargetSelector='.reply-to,.reply-user,.reply-target,.replying-to,.reply-name,.reply-recipient,[data-reply-to],[data-reply-id],[data-comment-id-target]';
  function editorText(editor){return replyNorm(editor.value??editor.innerText??editor.textContent);}
  const explicitReply=v=>/^(?:回复|reply(?:\s+to)?)(?:\s|[:：@])/i.test(replyNorm(v))||/^回复/.test(replyNorm(v));
  function replyName(v){
    return replyNorm(v).replace(/^(?:回复|reply(?:\s+to)?)\s*[:：]?\s*@?/i,'').replace(/[.…。:：\s]+$/g,'').trim();
  }
  function editorScopes(editor,note){
    const candidates=[];let n=editor;
    for(let i=0;n&&n!==note&&n!==document.body&&n!==document.documentElement&&i<10;i++,n=n.parentElement){
      if(n!==editor&&(n.matches(commentSel)||n.matches('.comments-container,.comment-list,.comments-wrapper,.comments-el,.note-detail-mask,.note-container,#noteContainer')))break;
      candidates.push(n);
    }
    return candidates;
  }
  function submitControl(scope){
    return all('button,[role=button],.submit,.send-btn,.submit-btn,[class*=send-button],[class*=sendButton],[class*=submit-button],[class*=submitButton],div,span',scope).find(n=>{
      if(!visible(n)||n.closest('[hidden],[aria-hidden=true]')||n.matches('div,span')&&q('button,[role=button]',n))return false;
      const label=replyNorm(n.getAttribute('aria-label')||n.getAttribute('title')||str(n));
      return /^(发送|发布|回复|send|post|reply)$/i.test(label)&&!n.matches('.reply,.reply-btn,.reply-button')&&!n.closest(commentSel)&&!n.closest(replyEditors)&&(!n.matches('div,span')||n.childElementCount<=1);
    });
  }
  function composerQuote(editor,note,req){
    const wanted=quoteNorm(req.content),name=quoteNorm(req.user);
    // The actual mobile official panel displays a two-line quoted reply preview
    // ABOVE the blank editor, not in its placeholder. Scope it to the smallest
    // ancestor containing this editor, a Send button and a cancel control.
    for(const scope of editorScopes(editor,note)){
      if(scope===editor||scope.childElementCount>30)continue;
      const send=submitControl(scope);
      const cancel=all('button,[role=button],.cancel,[class*=cancel],[class*=Cancel],div,span',scope)
        .find(n=>visible(n)&&!n.closest(replyEditors)&&n.childElementCount<=1&&/^(取消|cancel)$/i.test(replyNorm(n.getAttribute('aria-label')||str(n))));
      if(!send||!cancel||q(commentSel,scope)||all(replyEditors,scope).filter(e=>visible(e)&&!e.parentElement?.closest(replyEditors)).length!==1)continue;
      const nodes=all('div,span,p,label,header,section,strong,b,[role=heading]',scope);
      if(nodes.length>200)continue;
      const before=nodes.filter(n=>!n.contains(editor)&&!editor.contains(n)&&!n.closest(commentSel)&&
        (n.compareDocumentPosition(editor)&Node.DOCUMENT_POSITION_FOLLOWING)&&visible(n));
      const heading=before.filter(n=>{
        const label=str(n);return label.length<=160&&explicitReply(label)&&quoteNorm(replyName(label))===name;
      });
      // The header and the original-comment excerpt may be siblings or share
      // a wrapper. Require the selected original text as well as the name.
      const combined=!!wanted&&before.some(n=>{const t=quoteNorm(str(n));return t==='回复'+name+wanted||t==='回复@'+name+wanted||t==='回复'+name+':'+wanted;});
      const content=!!wanted&&before.some(n=>quoteNorm(str(n))===wanted);
      if(combined||heading.length&&content)return {kind:'quote',scope,send};
      if(wanted&&before.some(n=>quoteNorm(str(n))===wanted)&&before.some(n=>explicitReply(str(n))&&str(n).length<160)&&!heading.length)
        return {kind:'wrong',scope,send};
      // A separate matching header plus nonmatching quoted text is not a
      // name-only placeholder. Refuse rather than reply to another comment.
      if(wanted&&heading.length&&before.some(n=>{
        if(heading.some(h=>n===h||n.contains(h)||h.contains(n)))return false;
        const t=quoteNorm(str(n));return t.length>2&&!explicitReply(str(n))&&!/^(发送|发布|取消|说点什么[.…]*|评论|表情)$/.test(t)&&!n.matches('button,[role=button]');
      }))return {kind:'wrong',scope,send};
    }
    return null;
  }
  // When the website supplies a stable target comment identifier in its own
  // component, it is stronger evidence than a visual nickname alone. Only
  // inspect the reply composer or its local component ancestors, never global
  // application state or unrelated private information.
  function localTargetProof(editor,note,req){
    if(!req.key)return 'none';
    const keys=['replyComment','replyToComment','replyTarget','targetComment','replyTo','replyCommentId','targetCommentId','replyToCommentId','replyToId','commentIdTarget'];
    const ids=new Set();
    const add=v=>{
      for(let i=0;v&&typeof v==='object'&&i<2&&('value' in v)&&!('id' in v)&&!('commentId' in v);i++){try{v=v.value}catch(e){return;}}
      if(typeof v==='string'&&v)ids.add(v);
      else if(v&&typeof v==='object'){
        for(const k of ['commentId','comment_id','id','targetCommentId','replyCommentId'])if(typeof v[k]==='string'&&v[k]){ids.add(v[k]);break;}
      }
    };
    const seen=new Set();
    for(const el of editorScopes(editor,note)){
      let comp=el.__vueParentComponent;
      for(let depth=0;comp&&depth<3&&!seen.has(comp);depth++,comp=comp.parent){
        seen.add(comp);
        try{for(const obj of [comp.props,comp.setupState,comp.data])if(obj)for(const k of keys)if(Object.prototype.hasOwnProperty.call(obj,k)){const val=obj[k];if(typeof val==='string'&&!/Id$/.test(k)&&val!==req.key)continue;add(val);}}catch(e){}
      }
    }
    return ids.size?(ids.size===1&&ids.has(req.key)?'id':'wrong'):'none';
  }
  function replyProof(editor,note,req){
    const scopes=editorScopes(editor,note);
    const quote=composerQuote(editor,note,req);
    if(quote?.kind==='wrong')return 'wrong';
    // The actual quote is visually stronger than nearby component data, which
    // can also hold a root-thread ID rather than the selected child reply.
    if(quote?.kind==='quote')return 'quote';
    const local=localTargetProof(editor,note,req);
    if(local==='wrong')return 'wrong';
    if(local==='id')return 'id';
    const labels=[],ids=[];
    for(const el of scopes){
      // Do not take text from the entire comment thread: only real composer
      // placeholder elements and explicit recipient indicators.
      const markers=[el,...all('[placeholder],[data-placeholder],[aria-placeholder],[data-v-placeholder],[data-placeholder-text],.placeholder,.input-placeholder,.reply-placeholder,'+replyTargetSelector,el)];
      for(const m of markers){
        if(m.closest('[hidden],[aria-hidden=true]')||(!visible(m)&&m!==editor&&!editor.contains(m)))continue;
        if(m!==editor&&m.matches(replyEditors))continue;
        if(m!==editor&&m.closest(replyEditors)&&m.closest(replyEditors)!==editor)continue;
        for(const attr of ['placeholder','data-placeholder','aria-placeholder','aria-label','data-v-placeholder','data-placeholder-text']){
          const v=m.getAttribute(attr);if(v&&explicitReply(v))labels.push(v);
        }
        if(m.matches('.placeholder,.input-placeholder,'+replyTargetSelector)&&explicitReply(str(m)))labels.push(str(m));
        else if(m.matches('.reply-user,.reply-name,.reply-recipient,.reply-target,.replying-to')&&str(m))labels.push('回复 '+str(m));
        for(const attr of ['data-reply-to','data-reply-id','data-comment-id-target']){
          const id=m.getAttribute(attr);if(id)ids.push(id);
        }
      }
      if(el.matches(replyInputScope)&&submitControl(el))break;
    }
    if(ids.length&&req.key&&ids.every(id=>id===req.key))return 'id';
    if(ids.length&&req.key&&ids.some(id=>id!==req.key))return 'wrong';
    const names=labels.map(replyName).map(quoteNorm).filter(Boolean);
    return names.length?(names.every(name=>name===quoteNorm(req.user))?'name':'wrong'):'none';
  }
  function candidatesForReply(note,req,known,writer=null,stats=null){
    const candidates=[];
    const inNote=all(replyEditors,note);
    const portal=all(replyEditors,document).filter(e=>!note.contains(e)&&!e.closest('header,nav,.side-bar,.search-container,[role=search]'));
    const list=[...new Set([...inNote,...portal])];
    if(stats){stats.inNote=inNote.length;stats.outside=portal.length;stats.editors=0;stats.quoted=0;stats.named=0;stats.exact=0;stats.wrong=0;stats.sends=0;}
    for(const editor of list){
      if(!visible(editor)||editor.closest('[hidden],[aria-hidden=true]')||editor.disabled||editor.readOnly)continue;
      if(editor.parentElement?.closest(replyEditors))continue;
      const row=editor.closest(commentSel);
      if(row&&row!==known?.node)continue;
      if(stats)stats.editors++;
      const scopes=editorScopes(editor,note),quote=composerQuote(editor,note,req);
      let proof=replyProof(editor,note,req);
      // An editor mounted inside precisely the selected comment row is bound
      // to that row, but only if it is a named reply editor and has its own send.
      if(proof==='none'&&row===known?.node&&scopes.some(n=>n.matches('.reply-input,.reply-editor,[class*="reply-input"],[class*="replyEditor"]')&&submitControl(n)))proof='row';
      if(stats){if(proof==='quote')stats.quoted++;else if(proof==='name')stats.named++;else if(proof==='id'||proof==='row')stats.exact++;else if(proof==='wrong')stats.wrong++;}
      const outside=!note.contains(editor);
      if(outside&&proof!=='quote'&&proof!=='id'&&!(editor===writer&&proof==='none'))continue;
      if(!['name','id','quote','row'].includes(proof)&&!(editor===writer&&proof==='none'))continue;
      let submit=quote?.kind==='quote'?quote.send:null;
      for(const scope of scopes){if(submit)break;submit=submitControl(scope);}
      if(stats&&submit)stats.sends++;
      candidates.push({editor,submit,proof});
    }
    return candidates;
  }
  function writeReply(editor,body){
    editor.focus();
    if(editor.matches('textarea,input')){
      const proto=editor.tagName==='TEXTAREA'?HTMLTextAreaElement.prototype:HTMLInputElement.prototype;
      Object.getOwnPropertyDescriptor(proto,'value').set.call(editor,body);
    }else{
      // ProseMirror/Vue/React editors need a bubbling input event after the
      // DOM text has changed. Keep the content plain text and never use HTML.
      const paragraph=editor.children.length===1&&editor.firstElementChild.matches('p')?editor.firstElementChild:null;
      let inserted=false;
      if(body&&typeof document.execCommand==='function'&&document.activeElement===editor){
        try{const selection=window.getSelection(),range=document.createRange();range.selectNodeContents(paragraph||editor);selection.removeAllRanges();selection.addRange(range);document.execCommand('insertText',false,body);inserted=editorText(editor)===replyNorm(body);}catch(e){}
      }
      if(!inserted){if(paragraph)paragraph.textContent=body;else editor.textContent=body;}else{dirty=true;return;}
    }
    try{editor.dispatchEvent(new InputEvent('input',{bubbles:true,composed:true,inputType:'insertText',data:body}));}
    catch(e){editor.dispatchEvent(new Event('input',{bubbles:true}));}
    dirty=true;
  }
  function replyStart(req){
    if(!req.token||!req.body||req.url!==location.href||login())return false;
    if(replyJob&&replyJob.req.token===req.token)return true;
    if(replyJob&&['prepare','filled'].includes(replyJob.phase))return false;
    const note=noteRoot(),known=locateReply(note,req);
    if(!known)return false;
    const ctl=replyControl(known.node);
    if(!ctl||!visible(ctl))return false;
    // Reject ambiguous names (same name on two otherwise different comments)
    // if the official composer was already targeting that name. A newly opened
    // composer or stable exact id is acceptable proof.
    const existing=candidatesForReply(note,req,known);
    const prior=replyJob&&replyJob.req.url===req.url&&replyJob.req.key===req.key&&replyJob.req.user===req.user?replyJob.writer:null;
    replyJob={req,phase:'prepare',note,deadline:performance.now()+11000,
      before:existing.filter(c=>c.editor!==prior).map(c=>c.editor),
      writer:null,clicked:false,reason:'',diag:{inNote:0,outside:0,editors:0,quoted:0,named:0,exact:0,wrong:0,sends:0}};
    known.node.scrollIntoView?.({block:'center'});
    if(!click(ctl)){replyJob=null;return false;}
    return true;
  }
  function replyStatus(token){
    const job=replyJob;
    if(!job||job.req.token!==token)return {phase:'unknown'};
    if(job.clicked||job.phase==='failed'||job.phase==='cancelled')return {phase:job.phase,reason:job.reason};
    const req=job.req,note=noteRoot();
    function fail(reason){
      job.phase='failed';job.reason=reason;
      // Clear only the exact native-owned draft in its still-proven composer;
      // never clear an existing user's draft or an unproven recipient.
      if(job.writer&&job.writer.isConnected&&note===job.note&&location.href===req.url&&replyProof(job.writer,note,req)!=='wrong'&&editorText(job.writer)===replyNorm(req.body)){
        writeReply(job.writer,'');
      }
      return {phase:job.phase,reason,diag:job.diag};
    }
    if(location.href!==req.url||note!==job.note||login())return fail('context');
    if(performance.now()>job.deadline)return fail(job.phase==='prepare'?'recipient':'send');
    const known=locateReply(note,req);
    if(!known)return {phase:job.phase};
    const options=candidatesForReply(note,req,known,job.writer,job.diag).filter(c=>{
      if(c.proof==='id'||c.proof==='row'||c.proof==='quote'&&known.uniqueQuote)return true;
      if(c.proof==='quote'&&!known.uniqueQuote)return false;
      // A marker that already existed before the exact row was clicked is not
      // enough to determine which same-named commenter was selected.
      return !job.before.includes(c.editor)||c.editor===job.writer;
    });
    if(options.length!==1)return {phase:job.phase,diag:job.diag};
    const {editor,submit}=options[0];
    if(job.phase==='prepare'){
      if(editorText(editor))return fail('draft');
      job.writer=editor;writeReply(editor,req.body);job.phase='filled';
      return {phase:job.phase,diag:job.diag};
    }
    if(job.writer!==editor||editorText(editor)!==replyNorm(req.body))return {phase:job.phase};
    if(!submit||submit.disabled||submit.getAttribute('aria-disabled')==='true'||submit.matches('.disabled,.is-disabled'))return {phase:job.phase};
    // Verify recipient, current note, exact row and entered text again; this
    // is the sole external submit. Never click twice, even if reply is slow.
    job.clicked=true;job.phase='clicked';click(submit);
    return {phase:job.phase};
  }
  function replyCancel(token){
    if(!replyJob||replyJob.req.token!==token||replyJob.clicked)return false;
    const job=replyJob,note=noteRoot();
    if(job.writer?.isConnected&&note===job.note&&location.href===job.req.url&&replyProof(job.writer,note,job.req)!=='wrong'&&editorText(job.writer)===replyNorm(job.req.body))writeReply(job.writer,'');
    job.phase='cancelled';return true;
  }

  function act(op,arg){
    if(op==='read'){
      const {id,key,grid,name}=JSON.parse(arg);
      let target=refs.get(id);
      // A restored feed may reuse its DOM nodes or give them new IDs. Bind by content key.
      if(grid){
        const userPage=location.pathname.startsWith('/user/profile/');
        const userSection=userPage?sectionOf('profile'):null;
        const root=userPage?userSection.root:
          /^\/(?:explore|red_video)\/?$/.test(location.pathname)?sectionOf('feed').root:document;
        if(!root)return false;
        if(!target||!root.contains(target)||target.closest(hiddenSection)||card(target.closest('.note-item'))?.key!==key){
          const match=(userPage?profileRows(userSection):sectionRows(root,'feed')).find(x=>x.key===key);
          target=match&&refs.get(match.id);
        }
      }
      // Conversations are the fragile case: refs are cleared and renumbered on every
      // poll, so the id carried by the tapped row is often stale by the time act()
      // runs. Recover the row by its contact name captured in the row snapshot.
      if(!grid&&name&&(!target?.isConnected||!target.matches(chatSelector)||contactName(target)!==name)){
        target=all(chatSelector).find(x=>contactName(x)===name);
      }
      if(!target?.isConnected)return false;
      if(name&&(!target.matches(chatSelector)||contactName(target)!==name))return false;
      if(target.matches(chatSelector))previousThread=target;
      else{
        const link=noteAnchor(target.closest('.note-item'))||target.closest('a[href]');
        const selected=link?.pathname?.split('/').filter(Boolean).pop();
        if(selected)selectNote(selected,performance.now());
      }
      return click(target);
    }
    if(op==='relation'){
      const {path,name}=JSON.parse(arg);
      if(login()||!['关注','粉丝'].includes(name)||!/^\/user\/profile\/[^/]+\/?$/.test(path)||path.replace(/\/$/,'')!==location.pathname.replace(/\/$/,''))return false;
      const entry=relations()[name];if(!entry)return false;
      relationPath=path.replace(/\/$/,'');relationRoot=relationControls=null;relationBefore='';relationBeforeNodes=null;relationSwitching=false;
      relationReset(name);return click(entry.node);
    }
    if(op==='relationTab'){
      if(login()||!['关注','粉丝'].includes(arg))return false;
      const root=relationPanel();if(!root)return false;
      if(arg===relationTarget)return true;
      const tab=relationTabs(root)[arg==='关注'?0:1];if(!tab)return false;
      const previous=relationCandidates(root);relationBefore=relationBoundary(root,previous);relationBeforeNodes=[previous[0],previous[previous.length-1]];relationSwitching=true;
      relationReset(arg);return click(tab);
    }
    if(op==='relationMore'){
      if(login())return false;
      const root=relationPanel();if(!root||arg!==relationTarget)return false;
      return relationMore(root);
    }
    if(op==='relationOpen'){
      // Newer relation sheets render plain rows without a profile anchor. Click the
      // official row's avatar so the site's own handler navigates to that user.
      if(login()||!arg)return false;
      const root=relationPanel();if(!root)return false;
      for(const row of relationCandidates(root)){
        const data=relationRow(row,root);
        if(data&&data.key===arg){
          const target=q('.xhs-relation-avatar-img,.avatar img,.user-avatar img,img',row)||row;
          return !!relationAvatarPoint(row)&&click(target);
        }
      }
      return false;
    }
    if(op==='relationClose'){
      const root=relationPanel();relationReset('');relationSwitching=false;relationBefore='';relationBeforeNodes=null;relationRoot=relationControls=null;
      if(!root)return false;
      const close=all('button,[role=button],svg,[class*="close"],[class*="Close"]',root).find(n=>!n.closest(relationRowSelector)&&(/close|关闭/i.test((n.getAttribute('aria-label')||'')+' '+String(n.className?.baseVal||n.className))||n.textContent.trim()==='×')&&displayed(n));
      return !!close&&click(close);
    }
    if(op==='applyFilters')return applyFilters(arg);
    if(op==='showFilters')return showFilters();
    if(op==='searchFilter'){
      if(login()||!/^\/search_result(?:_ai)?\/?$/.test(location.pathname))return false;
      const choice=JSON.parse(arg),entry=filterOptions().find(o=>o.name===choice.name&&o.label===choice.label);
      if(!entry)return false;
      filterChange={old:searchTabs().map(row=>row.key).join('|'),at:performance.now()};
      return click(entry.node);
    }
    if(op==='searchTab'){op='search';if(filterJob?.running)filterJob=null;filterChange=null;}
    else if(op==='search'){
      const input=q('input.search-input,input#search-input,#search-input,#searchInput,.search-input input,input[placeholder*="搜索"]');
      const button=q('.search-container .search-icon,.search-icon,.search-btn,[class*="search-icon"],button[type="submit"]');
      if(!input||!button||login()||!arg.trim())return false;
      Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set.call(input,arg);
      input.dispatchEvent(new Event('input',{bubbles:true}));
      requestAnimationFrame(()=>{if(input.isConnected&&input.value===arg&&!login())click(button)});
      return true;
    }
    if(op==='stillList')return location.pathname===arg&&!modal()&&!q('#noteContainer,.note-container')&&!login();
    if(op==='room'){
      const item=rooms().find(x=>x.key===arg);return !!item&&click(refs.get(item.id));
    }
    if(op==='channel'){
      const type=location.pathname.startsWith('/livelist')?'live':'feed',section=sectionOf(type);
      const el=section.list[section.names.indexOf(arg)];if(!el)return false;
      if(section.name===arg){
        if(switchState?.type===type&&switchState.name!==arg)switchState=null;
        return true;
      }
      beginSwitch(type,arg,section,type==='live'?rooms():sectionRows(section.root));
      el.scrollIntoView({block:'nearest',inline:'center',behavior:'instant'});
      window.scrollTo(0,0);return click(q('.channel-content',el)||el);
    }
    if(groups[op]){
      const section=sectionOf(op),el=section.list[section.names.indexOf(arg)];
      if(!el||login())return false;
      const retry=op==='profile'&&switchState?.type==='profile'&&switchState.name===arg&&switchState.expired;
      if(section.name===arg&&!retry){
        if(switchState?.type===op&&switchState.name!==arg)switchState=null;
        return true;
      }
      beginSwitch(op,arg,section,op==='search'?searchTabs():op==='profile'?profileRows(section):alerts(section.root));
      if(op==='profile'){
        profileChoice=arg;
        if(retry){switchState.at=performance.now();switchState.expired=false;}
        const child=all('.reds-tab-item-name,.tab-name,.tab-title,span,.label',el).find(n=>displayed(n)&&profileName(str(n))===arg);
        const target=retry?el:child||el;
        target.scrollIntoView?.({block:'nearest',inline:'nearest'});
        const ok=click(target);
        if(ok)window.scrollTo(0,0);
        return ok;
      }
      return click(el);
    }
    if(op==='replyTo'){
      const target=JSON.parse(arg),note=noteRoot();
      if(!note||location.href!==target.url||login())return false;
      // This is only the visible original reply composer, never submission.
      // Stable row lookup survives the native-to-original redraw of the page.
      const known=locateReply(note,target);
      if(!known)return false;
      const control=replyControl(known.node);if(!control||!visible(control))return false;
      known.node.scrollIntoView?.({block:'center'});return click(control);
    }
    if(op==='commentLike'||op==='expandReplies'){
      const target=JSON.parse(arg),x=refs.get(target.id),note=q('#noteContainer,.note-container',modal()||document);
      if(!x?.isConnected||!note?.contains(x)||location.href!==target.url||login())return false;
      const now=commentData(x);
      if(now.user!==target.user||now.content!==target.content)return false;
      if(op==='commentLike'){
        if(now.liked!==target.liked)return false;
        return click(own(x,'.like-wrapper,.like-btn,.like-button,[aria-label="点赞"]'));
      }
      if(op==='expandReplies'){
        const row=readComments(note).find(row=>row.id===target.id);
        return !!row?.more&&row.more===target.more&&click(refs.get(row.more));
      }
      return false;
    }
    if(op==='back'){const button=q('.close-box,.close-circle',modal());if(button)return click(button);if(modal()){history.back();return true}return false}
    if(op==='chatBack')return chatControl('back')==='back';

    if(op==='login'){if(login()||location.pathname.startsWith('/login')||/verify|captcha/.test(location.pathname))return true;return click(all('button,.login-btn,.login-button,.reds-button').find(n=>visible(n)&&str(n)==='登录'))}
    if(op==='like'||op==='collect'){
      const note=q('#noteContainer,.note-container',modal()||document);
      if(!arg||arg!==location.href||!note||login())return false;
      return click(q('.engage-bar .'+op+'-wrapper',note));
    }
    if(op==='follow'||op==='unfollow'){
      // arg is the expected profile path; act only on the matching user page.
      if(arg&&arg!==location.pathname.replace(/\/$/,''))return false;
      if(login())return false;
      const fb=followBtn();
      if(!fb)return false;
      const label=str(fb).replace(/\s+/g,' ').trim();
      const following=/^(已关注|互相关注|Following)$/.test(label);
      if(fb.disabled||fb.getAttribute('aria-disabled')==='true')return false;
      // Some builds bind pointer/mouse handlers instead of a plain click listener.
      const r=fb.getBoundingClientRect(),x=r.left+r.width/2,y=r.top+r.height/2,opt={bubbles:true,cancelable:true,clientX:x,clientY:y,view:window};
      try{
        if(window.PointerEvent)fb.dispatchEvent(new PointerEvent('pointerdown',Object.assign({pointerId:1,pointerType:'mouse',isPrimary:true},opt)));
        fb.dispatchEvent(new MouseEvent('mousedown',opt));
        if(window.PointerEvent)fb.dispatchEvent(new PointerEvent('pointerup',Object.assign({pointerId:1,pointerType:'mouse',isPrimary:true},opt)));
        fb.dispatchEvent(new MouseEvent('mouseup',opt));
      }catch(e){}
      const done=click(fb);
      // Unfollowing often opens a popover or confirmation dialog after the tap.
      if(done&&following){setTimeout(confirmUnfollow,180);setTimeout(confirmUnfollow,520);setTimeout(confirmUnfollow,980);}
      return done;
    }
    if(op==='more'){
      if(arg==='note')return nextComments();
      const root=groups[arg]||arg==='feed'?sectionOf(arg).root:document;
      const selector=arg==='chat'?'.xhs-im-conv-list__scroll,.conversation-list,.chat-list,.session-list':arg==='alert'?'.notification-page':'.feeds-container,#exploreFeeds,.xhs-live-list-container,.user-list,.search-user-list,.users-container';
      const list=root?.matches?.(selector)?root:all(selector,root).find(displayed)||(root!==document?root:null);
      let box=list;while(box&&box!==document.body&&(box.scrollHeight<=box.clientHeight+1||!/(auto|scroll)/.test(getComputedStyle(box).overflowY)))box=box.parentElement;
      if(box&&box!==document.body)box.scrollTop=box.scrollHeight;else window.scrollTo(0,document.documentElement.scrollHeight);
      dirty=true;return true;
    }
    if(op==='comment'||op==='commentReply'){
      const req=JSON.parse(arg),{url,body}=req;
      if(op==='commentReply'&&req.token)return replyStart(req);
      if(login()||!body||url!==location.href)return false;
      const note=q('#noteContainer,.note-container',modal()||document);
      const box=q('.engage-bar,.interactions-footer,.comment-input',note);
      const editor=q('[contenteditable=true],textarea',box);
      if(!editor||str(editor)||editor.value)return false;
      const replyProof=()=>{
        const labels=[editor.getAttribute('placeholder'),editor.getAttribute('data-placeholder'),editor.getAttribute('aria-label'),editor.parentElement?.getAttribute('data-placeholder'),str(q('.reply-to,.reply-user,.reply-target,.replying-to',box))].filter(Boolean);
        const label=labels.join(' ');
        const target=refs.get(req.id),now=target?.isConnected&&note.contains(target)?commentData(target):null;
        if(op==='commentReply')return !!now&&now.user===req.user&&now.content===req.content&&!!req.user&&labels.some(v=>v.trim().replace(/^(回复|reply(?: to)?)\s*[:：]?\s*@?/i,'').trim()===req.user.trim()&&/^(回复|reply)/i.test(v.trim()));
        return !q('.reply-to,.reply-user,.reply-target,.replying-to',box)&&!/回复|reply/i.test(label);
      };
      if(!replyProof())return false;
      editor.focus();
      if(editor.isContentEditable)editor.textContent=body;
      else Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype,'value').set.call(editor,body);
      editor.dispatchEvent(new Event('input',{bubbles:true}));
      requestAnimationFrame(()=>{
        const submit=all('button,.submit,.send-btn',box).find(n=>visible(n)&&/^(发送|发布)$/.test(str(n)));
        if(submit&&!submit.disabled&&!login()&&location.href===url&&editor.isConnected&&replyProof()&&(editor.value||str(editor)).trim()===body)submit.click();
      });
      return true;
    }
    if(op==='send'){
      const req=JSON.parse(arg);arg=req.body;
      if(!req.ai){
        const recipient=txt(recipientSelector);
        if(previousThread?.matches('.xhs-im-conv-item')&&!previousThread.classList.contains('xhs-im-conv-item--active'))return false;
        if(!previousThread?.isConnected||contactName(previousThread)!==req.to||!recipient||recipient!==req.to||!location.pathname.startsWith('/chat'))return false;
      }else if(!location.pathname.startsWith('/ai_chat'))return false;
      const editor=all('.xhs-im-input-bar-editor[contenteditable=true],.xhs-im-input-bar-editor textarea,.chat-container textarea, .chat-input textarea, .input-area textarea, .chat-input [contenteditable=true],.input-area [contenteditable=true],.ai-chat-welcome textarea,.xhs-ai-chat-page textarea').find(visible);
      if(!editor||!arg.trim())return false;
      const box=editor.closest('.xhs-im-input-bar,.input-area,.chat-input,.chat-footer,.input-container,.chat-input-area,.ai-chat-input')||editor.parentElement.parentElement;
      const send=all('.send-btn,button,.send-button,[class*=send-icon]',box).find(n=>visible(n)&&(/send/.test(n.className)||str(n)==='发送'));
      if(!send||str(editor)||editor.value)return false;
      editor.focus();if(editor.isContentEditable)editor.textContent=arg;else Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype,'value').set.call(editor,arg);
      editor.dispatchEvent(new Event('input',{bubbles:true}));
      const expected=location.href,thread=previousThread;
      requestAnimationFrame(()=>{
        const match=req.ai||(thread===previousThread&&thread?.isConnected&&contactName(thread)===req.to&&(!thread.matches('.xhs-im-conv-item')||thread.classList.contains('xhs-im-conv-item--active'))&&txt(recipientSelector)===req.to);
        if(match&&!login()&&location.href===expected&&send.isConnected&&!send.disabled&&visible(send)&&(editor.value||str(editor)).trim()===arg)send.click();
      });return true;
    }
    return false;
  }
  // The live room is laid out as a wide desktop flex row (min-width:400px player plus
  // 20px gutters), so on a phone viewport it overflows and gets clipped. Flatten it to
  // one full-bleed player once this document is the live page.
  (function fitLive(){
    if(!/(^|\/)(livestream|live)(\/|$)/.test(location.pathname))return;
    if(document.getElementById('__br_live_fit'))return;
    const style=document.createElement('style');style.id='__br_live_fit';
    style.textContent=`
      html,body{width:100%!important;height:100%!important;overflow:hidden!important;background:#080d14!important}
      #live-layout{width:100vw!important;height:100vh!important;overflow:hidden!important}
      #live-layout .main-container{padding:0!important;gap:0!important;width:100vw!important;height:100vh!important;max-width:none!important}
      #live-layout .main-player{min-width:0!important;width:100%!important;max-width:none!important;height:100%!important;flex:1 1 100%!important;border-radius:0!important}
      #live-layout .main-comment{display:none!important}
      #live-layout .main-player video{width:100%!important;height:100%!important;max-width:none!important;object-fit:contain!important}
      #live-layout .back-icon{display:none!important}
      #live-layout .room-sdk-skeleton{padding:0!important}
      #live-layout .sdk-skeleton-player{min-width:0!important;min-height:0!important;border-radius:0!important}
    `;
    (document.head||document.documentElement).appendChild(style);
  })();
  // Embedded views have native navigation. Full-site views retain the site's own layout.
  function chrome(){
    if(!window.document||!document.documentElement)return;
    const br=window.__brData||{};
    const on=!!br.official||!!br.inbox||!!br.fullSite,embedded=on&&!br.fullSite,dark=on&&!!br.dark;
    const chat=embedded&&(/^\/(chat|im|message)(\/|$)/.test(location.pathname)||!!q('.xhs-im-container,.xhs-im-page,.xhs-im-conv-list,.xhs-im-chat-window'));
    // The site uses :root[dark] for its own palette, including IM bubbles and SVGs.
    // Apply the shell theme only for the embedded view, leaving site preferences intact.
    const root=document.documentElement;
    if(on){
      if(chrome.savedDark===undefined)chrome.savedDark=root.getAttribute('dark');
      if(dark!==root.hasAttribute('dark')){if(dark)root.setAttribute('dark','');else root.removeAttribute('dark');}
    }else if(chrome.savedDark!==undefined){
      if(chrome.savedDark===null)root.removeAttribute('dark');
      else root.setAttribute('dark',chrome.savedDark);
      delete chrome.savedDark;
    }
    const key=(br.fullSite?'full':embedded?'embedded':'off')+(dark?'1':'0')+(chat?'1':'0');
    if(chrome.key===key&&(!embedded||document.getElementById('__br_chrome'))&&(!chat||document.getElementById('__br_chat'))&&(!dark||document.getElementById('__br_dark')))return;
    chrome.key=key;
    const liveFit=document.getElementById('__br_live_fit');
    if(liveFit?.sheet)liveFit.sheet.disabled=!!br.fullSite;
    if(root.classList){root.classList.toggle('__br_official',embedded);root.classList.toggle('__br_dark',dark);root.classList.toggle('__br_chat',chat);}
    const ensure=(id,css,active)=>{
      let st=document.getElementById(id);
      if(!active){if(st&&st.parentNode)st.parentNode.removeChild(st);return;}
      if(!st){st=document.createElement('style');st.id=id;(document.head||root).appendChild(st);}
      if(st.textContent!==css)st.textContent=css;
    };
    ensure('__br_chrome',`
      .bottom-menu,.bottom-menu-ai,.side-bar,.channel-list>.bottom-channel,.mobile-bottom-menu,.bottom-nav{display:none!important;visibility:hidden!important}
      body,.main-container,.main-content{padding-bottom:0!important}
    `,embedded);
    ensure('__br_chat',`
      html.__br_chat,html.__br_chat body{margin:0!important;padding:0!important;overflow-x:hidden!important;height:100%!important;min-height:0!important}
      html.__br_chat :is(.bottom-menu,.bottom-menu-ai,.mobile-bottom-menu,.bottom-nav,.bottom-navigation,.side-bar,.safe-area-bottom,.bottom-placeholder,.footer-placeholder,.bottom-menu-placeholder,.tab-bar-placeholder){display:none!important}
      html.__br_chat :is(#app,#global,.main-container,.main-content,.chat-container,.xhs-im-container,.xhs-im-page,.message-page,.chat-page,.im-container,.im-page){
        height:100%!important;max-height:100%!important;min-height:0!important;box-sizing:border-box!important;margin-bottom:0!important;padding-bottom:0!important;bottom:0!important;
      }
      html.__br_chat :is(.xhs-im-chat-window,.xhs-im-conv-list){min-height:0!important;height:100%!important;max-height:100%!important;bottom:0!important;box-sizing:border-box!important}
      html.__br_chat :is(.xhs-im-input-bar,.input-bar,.chat-footer){margin-bottom:0!important;bottom:0!important;padding-bottom:6px!important}
      html.__br_chat :is(.xhs-im-msg-list,.xhs-im-conv-list__scroll){min-height:0!important;overflow-y:auto!important;overscroll-behavior:contain}
      html.__br_chat .header-container,html.__br_chat #global .header-container,html.__br_chat .global-header,html.__br_chat .site-header,html.__br_chat .top-header{display:none!important}
      html.__br_chat #global,html.__br_chat .main-container,html.__br_chat .main-content,html.__br_chat .chat-container,html.__br_chat .xhs-im-container,html.__br_chat .xhs-im-page,html.__br_chat .xhs-im-conv-list,html.__br_chat .xhs-im-conv-list__scroll{padding-top:0!important;margin-top:0!important}
    `,chat);
    ensure('__br_dark',`
      html.__br_dark[dark]{color-scheme:dark}
      html.__br_dark.__br_chat[dark] :is(.xhs-im-container,.xhs-im-page,.xhs-im-chat-window,.xhs-im-conv-list,.xhs-im-msg-list,.xhs-im-input-bar){
        --description:#b4b9c6;--placeholder:#b4b9c6;
      }
      html.__br_dark.__br_chat[dark] :is(.chat-item__time,.chat-item__pure,.xhs-im-msg-list__time-divider,.xhs-im-conv-item__time,.xhs-im-conv-item__summary-text,.xhs-im-input-bar-quote-inline){
        color:#b4b9c6!important;
      }
      html.__br_dark.__br_chat[dark] :is(.xhs-im-input-bar-editor,.xhs-im-input-bar textarea,.xhs-im-conv-list__search-input){
        color:#f4f5f7!important;caret-color:var(--primary,#ff4864);
      }
      html.__br_dark.__br_chat[dark] .xhs-im-input-bar-editor:empty::before,
      html.__br_dark.__br_chat[dark] .xhs-im-input-bar textarea::placeholder,
      html.__br_dark.__br_chat[dark] .xhs-im-conv-list__search-input::placeholder{color:#b4b9c6!important;opacity:1}
      html.__br_dark.__br_chat[dark] .xhs-im-input-bar-action-btn:not(.xhs-im-input-bar-action-btn-active):not(:disabled),
      html.__br_dark.__br_chat[dark] .xhs-im-input-bar-quote-cancel{color:#dce0eb!important}
    `,dark);
  }
  // Only an explicit "original page" or live room uses the site's controls.
  // No WebView player is mounted in the native note, even on decoder errors.
  function silence(){
    chrome();
    if(window.__brData?.official){resetSelection();return;}
    document.querySelectorAll('video,audio').forEach(v=>{if(!v.paused)v.pause()});
  }
  window.__brData={mediaHint,relationTap,relationSeek,filters:()=>filterOptions().map(({name,label,selected})=>({name,label,selected})),get:(type,force)=>{
    chrome();
    if(type!=='note'&&selection)resetSelection();
    try{return get(type,force)}catch(e){dirty=true;return {adapterError:true,path:location.pathname}}
  },act,replyStatus,replyCancel,official:false,dark:false,silence,chatControl,inThread:()=>{const w=q('.xhs-im-chat-window');return !!w&&visible(w)}};
  // Hand top-level chat profile links to the host before the SPA replaces the thread.
  window.addEventListener('click',e=>{
    const api=window.__brData;
    if(!api?.inbox||!api.official||api.fullSite||!/^\/(chat|im|message)(\/|$)/.test(location.pathname))return;
    const a=e.target?.closest?.(profile);
    if(a?.origin!==location.origin||!/^\/user\/profile\/[\w-]+\/?$/.test(a.pathname))return;
    e.preventDefault();e.stopImmediatePropagation();location.assign(a.href);
  },true);
  document.addEventListener('play',silence,true);silence();
  // The web app can reapply its own stored theme after hydration.
  new MutationObserver(chrome).observe(document.documentElement,{attributes:true,attributeFilter:['dark']});
  for(const event of ['loadedmetadata','error'])document.addEventListener(event,e=>{
    if(e.target?.tagName==='VIDEO')dirty=true;
  },true);
  new MutationObserver(()=>{
    dirty=true;
    if(window.__brData?.official||window.__brData?.inbox)chrome();
  }).observe(document.documentElement,{subtree:true,childList:true,characterData:true,attributes:true,attributeFilter:['class','id','hidden','src','href','data-active','aria-current','aria-pressed','aria-selected','aria-hidden','data-state','data-src','data-count','data-like-count','xlink:href']});
  document.addEventListener('load',()=>{dirty=true},true);
})();

