// Actual injected expressions + source lifecycle boundary checks; local only.
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict'),vm=require('node:vm');
const source=fs.readFileSync(path.join(__dirname,'../app/src/main/java/com/codex/xhsweb/OfficialSource.java'),'utf8');
const proof=JSON.parse(source.match(/String proofTail=("(?:\\.|[^"\\])*");/)[1]);
assert(!proof.includes('?.')&&!proof.includes('??'));
const native={get(){},act(){},silence(){}};
let v=vm.runInNewContext(proof,{window:{__brData:native,performance:{timing:{navigationStart:1001}}}});
assert.equal(v.ok,true);assert.equal(v.origin,1001);assert.equal(v.compat,false);
v=vm.runInNewContext(proof,{window:{__brData:{...native,compatVersion:1},performance:{timeOrigin:1002}}});
assert.equal(v.ok,true);assert.equal(v.origin,1002);assert.equal(v.compat,true);
v=vm.runInNewContext(proof,{window:{__brData:{get(){}}}});
assert.equal(v.ok,false);assert.equal(v.origin,0);
const probe=JSON.parse(source.match(/web\.evaluateJavascript\(("(?:\\.|[^"\\])*"),r->\{\s*if\(doc!=document\|\|disposed\|\|!loadError\.isEmpty\(\)\)return;\s*probing=false/)[1]);
assert.equal(vm.runInNewContext(probe,{}),'supported');
assert.equal(vm.runInNewContext(probe,{Function:function(){throw new SyntaxError('syntax')}}),'legacy');
assert.equal(vm.runInNewContext(probe,{Function:function(){throw new EvalError('CSP')}}),'unknown');
assert.match(source,/if\(!r\.isForMainFrame\(\)\|\|!currentMain/);
assert.match(source,/if\(!r\.isForMainFrame\(\)\|\|disposed\|\|!currentMain/);
assert.match(source,/handler\.cancel\(\)/);assert.doesNotMatch(source,/handler\.proceed\(/);
assert.match(source,/code==WebViewClient\.ERROR_FAILED_SSL_HANDSHAKE\?"tls":"network"/);
assert.match(source,/if\(installAttempts>=5\)/);
assert.match(source,/if\(doc!=document\|\|!legacySyntax\|\|fallbackTried/);
assert.match(source,/main\.postDelayed\(loadDeadline,13000\)/);
assert.match(source,/if\(ticket!=document\|\|disposed\|\|usableSnapshot\|\|!loadError\.isEmpty\(\)\)return/);
assert.match(source,/if\(g==generation&&d==document\)deliverDiagnostic/);
assert.match(source,/if\(httpStatus!=0&&!usableSnapshot\)return/);
assert.match(source,/if\(usable\(data\)\|\|httpStatus==0&&data\.optBoolean\("unavailable"\)\)goodSnapshot/);
for(const log of source.matchAll(/AppLog\.i\("OfficialLoad",(.+?)\);/g)){
 assert.doesNotMatch(log[1],/url|address|cookie|user|error\.getDescription|statusText|receiver|JSONObject/i);
}
console.log('PASS ES-old proof tail, syntax/CSP distinction, main-frame filters, TLS fail closed, bounded legacy fallback, document/generation/snapshot guards and redacted log fields');
