// Source invariants: visual/interaction correctness is also tested on the signed APK.
const assert=require('node:assert/strict'), fs=require('node:fs'), path=require('node:path');
const src=fs.readFileSync(path.join(__dirname,'../app/src/main/java/com/codex/xhsweb/NativeApp.java'),'utf8');
const cut=(start,end)=>{const a=src.indexOf(start),b=src.indexOf(end,a+1);assert(a>=0&&b>a);return src.slice(a,b)};
const loader=cut('private void paintChatShell','private void chatProgress');
assert.match(loader,/new BrandLoading\(a,paper,accent,muted,"正在打开消息"\)/);
assert.doesNotMatch(loader,/new ProgressBar\s*\(/);
const progress=cut('private void chatProgress','private void chatIssue');
assert.match(progress,/chatCover instanceof FrameLayout/);
assert.match(progress,/shield\.getTag\(\) instanceof String/);
assert.match(progress,/\+\+chatProbeEpoch/);
assert.match(progress,/ticket!=chatProbeEpoch/);
assert.match(progress,/if\(visible\)\{hideChatCover\(\);return;\}/);
const open=cut('void openChatTab','private int chatProbeEpoch');
assert.match(open,/!source\.inboxPainted\(\)\)chatProgress\(\)/);
assert.match(open,/focusMode\|\|official\|\|closed/);
console.log("PASS original branded loader, retained cover, single callback epoch, painted inbox reuse, focus gating");
