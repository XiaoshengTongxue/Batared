
from pathlib import Path
import sys
f=Path(sys.argv[1]) if len(sys.argv)>1 else Path(__file__).resolve().with_name('official-data.source.js')
s=f.read_text(encoding='utf-8')
a=s.index("  let relationTarget=")
b=s.index("  function profileActive",a)
s=s[:a]+'''  // Relation sheets have potentially thousands of rows. Discover the panel once,
  // read only one bounded batch at a time, and do no list work on idle polls.
  let relationTarget='',relationPath='',relationRoot=null,relationControls=null;
  let relationNodes=[],relationCursor=0,relationPage=null,relationNeed=true,relationBefore='',relationBeforeNodes=null,relationSwitching=false;
  let relationSeen=new Set(),relationScroll=null,relationVirtual=false,relationMotion=null,relationSeq=0;
  const relationBatch=48;
  const relationLabel=n=>str(n).replace(/\\s+/g,'').replace(/\\d+[万千亿kKwW+,.]*$/,'');
  const relationState=/^(已关注|互相关注|关注|回关|取消关注|相互关注)$/;
  const relationRowSelector='.user-item,.user-card,.user-list-item,.follow-item,.fans-item,.user-info-item,[class*="user-item"],[class*="user-list-item"],[class*="follow-item"],[class*="fans-item"],[class*="list-item"]';
  const relationListSelector='.user-list,.follow-list,.fans-list,[class*="list-body"],[class*="list-content"],[class*="user-list"],[class*="follow-list"],[class*="fans-list"],[class*="virtual"],[class*="Virtual"]';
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
    if(!relationTarget||location.pathname.replace(/\\/$/,'')!==relationPath)return null;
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
    const user=all(profile,row).find(v=>v.origin===location.origin&&/^\\/user\\/profile\\/[^/]+\\/?$/.test(v.pathname));
    const status=all('button,[role=button],span',row).find(v=>relationState.test(v.textContent.trim())&&displayed(v));
    const name=(txt('.user-name,.username,.name,.nickname,.user-nickname,.user-title,[class*="nickname"],[class*="user-name"]',row)||user?.getAttribute('title')||str(user)||str(row).split('\\n').map(v=>v.trim()).find(v=>v&&!relationState.test(v))||'').slice(0,80);
    if(!name||relationState.test(name)||(!avatar&&!user)||(!status&&!row.matches(relationRowSelector)))return null;
    const info=txt('.user-desc,.desc,.bio,.description,.signature,[class*="desc"],[class*="intro"]',row).slice(0,160);
    const key=user?user.pathname.replace(/\\/$/,''):name+'|'+avatar;
    return {key,name,avatar,info,status:status?str(status):'',url:user?.href||''};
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
'''+s[b:]
a=s.index("    if(op==='relation'){")
b=s.index("    if(op==='applyFilters')",a)
s=s[:a]+'''    if(op==='relation'){
      const {path,name}=JSON.parse(arg);
      if(login()||!['关注','粉丝'].includes(name)||!/^\\/user\\/profile\\/[^/]+\\/?$/.test(path)||path.replace(/\\/$/,'')!==location.pathname.replace(/\\/$/,''))return false;
      const entry=relations()[name];if(!entry)return false;
      relationPath=path.replace(/\\/$/,'');relationRoot=relationControls=null;relationBefore='';relationBeforeNodes=null;relationSwitching=false;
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
    if(op==='relationClose'){
      const root=relationPanel();relationReset('');relationSwitching=false;relationBefore='';relationBeforeNodes=null;relationRoot=relationControls=null;
      if(!root)return false;
      const close=all('button,[role=button],svg,[class*="close"],[class*="Close"]',root).find(n=>!n.closest(relationRowSelector)&&(/close|关闭/i.test((n.getAttribute('aria-label')||'')+' '+String(n.className?.baseVal||n.className))||n.textContent.trim()==='×')&&displayed(n));
      return !!close&&click(close);
    }
'''+s[b:]
# A pending relation operation must continue sampling even when the page did
# not mutate (delayed server results, virtual scroll timers). Idle relation
# snapshots never re-read the list nor trigger the heavy generic profile walk.
s=s.replace("if(!dirty&&!force&&!(type==='search'&&filterChange)", "if(!dirty&&!force&&!(type==='relations'&&relationNeed)&&!(type==='search'&&filterChange)",1)
s=s.replace("    dirty=false;refs.clear();",'''    dirty=false;refs.clear();
    if(type==='relations'){
      const blocked=!!login()||/\\/login|\\/captcha/.test(location.pathname);
      const verify=all('.captcha-container,#captcha-container,.verify-container').some(visible)||/captcha|verify/.test(location.pathname);
      const out=blocked||verify?{path:location.pathname,blocked,verify}:relationData();
      const result=JSON.stringify(out);if(!force&&saved===result)return null;saved=result;return out;
    }''',1)
f.write_text(s,encoding='utf-8')
print("relation patch applied")

