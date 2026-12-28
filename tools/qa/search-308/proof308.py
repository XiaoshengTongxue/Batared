from pathlib import Path
r=Path(__file__).resolve().parents[1]/'source'/'Batared-3.0.57'
j=r/'app/src/main/java/com/codex/xhsweb'
def read(p): return p.read_text(encoding='utf-8')
def put(p,s): p.parent.mkdir(parents=True,exist_ok=True); p.write_text(s,encoding='utf-8',newline='\n')
def rep(s,x,y):
 assert s.count(x)==1,(x[:110],s.count(x))
 return s.replace(x,y)

import zipfile,hashlib,difflib,re
q=Path(__file__).resolve().parent
prev=q.parent.parent/'Batared-3.0.57-307/Batared-3.0.57-307-source.zip'
with zipfile.ZipFile(prev) as z:
 old={n.partition('/')[2]:z.read(n) for n in z.namelist() if not n.endswith('/')}
 for n in ['app/src/main/assets/p.bin','app/src/main/assets/compat-feed.js','tools/official-data.source.js','app/src/main/java/com/codex/xhsweb/FocusSearchLanding.java','app/src/main/java/com/codex/xhsweb/NativeReader.java','app/src/main/java/com/codex/xhsweb/GlassBar.java','app/src/main/java/com/codex/xhsweb/PagingFooter.java']:
  assert old[n]==(r/n).read_bytes(),n
 n='app/src/main/java/com/codex/xhsweb/NativeApp.java'
 before=old[n].decode();after=read(r/n)
 def between(s,a,b):
  x=s.index(a);return s[x:s.index(b,x)]
 for a,b in [('void refilterHome(){','void showHomeFilteredEmpty(){'),('void beginPull(){','void cancelGesture(){'),('void requestFreshMore(){','View topBar;'),('void requestMore(){','void stop(){'),('void fillFiltered','boolean matches(')]:
  if a not in before: continue
  assert between(before,a,b)==between(after,a,b),(a,b)
 # Verify old scroll threshold remains exactly. Search-only callbacks are additions.
 needle='if(max>=items.size()-5&&(key.equals("home")||v.getScrollState()!=RecyclerView.SCROLL_STATE_IDLE))more();'
 assert needle in before and needle in after
 n='app/src/main/java/com/codex/xhsweb/OfficialSource.java'
 before=old[n].decode();after=read(r/n)
 for a,b in [('void reloadFeed(String address){','private void restoreCacheMode(){'),('void navigate(String url){','void reloadFeed(String address){'),('private static boolean usable(JSONObject data){','private Runnable liveStarted;')]:
  assert between(before,a,b)==between(after,a,b),a
 changed=[n for n,v in old.items() if (r/n).read_bytes()!=v]
 print('prior project entries',len(old),'changed',len(changed))
 print('\n'.join(changed))
 print('verified unchanged homepage rollback methods, p.bin, compat-feed, original glass/IME/focus, note reader, paging footer')
