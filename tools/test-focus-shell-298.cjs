'use strict';
// Source-level contract checks, not Android UI, network, account, or rendering tests.
const assert=require('node:assert/strict'),fs=require('node:fs'),path=require('node:path');
const read=n=>fs.readFileSync(path.join(__dirname,'../app/src/main/java/com/codex/xhsweb',n+'.java'),'utf8').replace(/\r\n/g,'\n');
const a=read('MainActivity'),n=read('NativeApp'),s=read('SettingsActivity'),p=read('AppSettings'),v=read('FocusSearchLanding'),u=read('StartupSheets');
const part=(src,from,to)=>{const i=src.indexOf(from),j=src.indexOf(to,i+from.length);assert.ok(i>=0&&j>i,from);return src.slice(i,j);};
function check(name,run){run();console.log('ok '+name);}
check('explicit opt-in; shared preference defaults to normal',()=>{
    assert.match(p,/getBoolean\("focus_search_only",false\)/);
    assert.match(p,/putBoolean\("focus_search_only",enabled\)\.apply/);
    const cfg=part(s,'addSwitchRow(interactionCard, "专注模式"','addSwitchRow(interactionCard, "触感反馈"');
    assert.match(cfg,/setFocusMode\(this,enabled\)[\s\S]*?focusPreferenceChanged\(\)[\s\S]*?finish\(\)/);
});
check('local focus route wins before browser construction; identity flow remains separate',()=>{
    const normal=part(a,'boolean focus=AppSettings.focusMode(this);','void focusPreferenceChanged()');
    assert.ok(normal.indexOf('if(focus){')<normal.indexOf('app=new NativeApp('));
    const branch=part(normal,'if(focus){','focusLanding=null;');
    assert.match(branch,/showFocusLanding\(\)/);assert.match(branch,/return;/);assert.doesNotMatch(branch,/new NativeApp|clearPrivate|navigate|\.home\(/);
    assert.doesNotMatch(v,/new WebView|SharedPreferences|source\.navigate|\.openSite\(/);
});
check('keyboard, large font, dark palette, safe area and return button',()=>{
    for(const fragment of ['IME_ACTION_SEARCH','KEYCODE_ENTER','KEYCODE_NUMPAD_ENTER','setMinHeight','setFillViewport(true)','displayCutout()','Type.ime()','setAccessibilityHeading','TYPE_CLASS_TEXT','返回普通模式','ui.ink','a.leaveFocusMode()'])assert.ok(v.includes(fragment),fragment);
    assert.doesNotMatch(v,/TYPE_TEXT_FLAG_NO_SUGGESTIONS/);
});
check('empty search is local, explicit nonempty query uses real search URL',()=>{
    assert.ok(v.indexOf('if(term.isEmpty())')<v.indexOf('a.submitFocusSearch(term)'));
    assert.match(a,/app\.startFocusSearch\(term\)/); assert.match(n,/tabs\.setVisibility\(GONE\);search\(term\)/);
    assert.match(n,/appendQueryParameter\("keyword",term\)/);
});
check('results, user profiles and notes only; no unrelated tabs, warmup or website',()=>{
    const guard=part(n,'private boolean focusDestination(Page page)','private void systemInsets(');
    for(const name of ['results','author','detail'])assert.ok(guard.includes('"'+name+'"'));
    assert.doesNotMatch(guard,/"home"|"discover"|"chat"|"mine"/);assert.match(n,/if\(!focusDestination\(p\)\)return/);
    assert.match(n,/void switchTab\(String key\)\{\s*if\(focusMode\)return/);
    assert.match(n,/void openChatTab\(\)\{\s*if\(focusMode\|\|/);
    assert.match(n,/focusMode\|\|!stack\.isEmpty\(\)\)\{tabs\.setVisibility\(GONE\)/);
    assert.match(n,/private boolean mayWarm\(\)\{\s*return !focusMode/);
    assert.match(n,/if\(official\|\|closed\|\|\(focusMode&&!login\)\)return/);
});
check('Back and successful login cannot fall through to normal homepage',()=>{
    assert.match(n,/if\(focusMode\)\{a\.backToFocusSearch\(\);return true;\}/);
    const auth=part(n,'if(loginFinished&&focusMode){','if(loginFinished){');
    assert.match(auth,/connect\(current,true\);return;/);assert.doesNotMatch(auth,/home\(\)|navigate\(HOME\)/);
});
check('no optional startup or clipboard sheet in focus; mandatory and consent stay available',()=>{
    assert.match(u,/if\(AppSettings\.focusMode\(a\)\)\{\s*notices\.take\(\);/);
    assert.match(u,/!nextUpdate\.isMustUpdate\(a\.getCurrentVersionName\(\)\)/);
    assert.match(a,/if\(hasAcceptedAgreement\(\)\) startNative\(\); else showAgreementDialog\(\);/);
    assert.match(a,/checkClipboardLink\(\)\{\s*if\(app==null\|\|AppSettings\.focusMode\(this\)/);
});
check('restore normal is explicit: no clearing user, cookie, or disk cache',()=>{
    const drop=part(a,'private void discardBrowserForFocus(){','private void showFocusLanding(){');
    const exit=part(a,'void leaveFocusMode(){','@Override public void onBackPressed()');
    assert.doesNotMatch(drop+exit,/clearPrivatePages|clearCache|purge|delete|AccountStore|removeAllCookies/);
    assert.match(exit,/setFocusMode\(this,false\);focusPreferenceChanged\(\)/);
});
