"""Offline: the two native EULA entries, only requested text edits, and shipped redistribution notices."""
from pathlib import Path
from hashlib import sha256
base=Path(__file__).resolve().parents[1]
app=base/'app/src/main'
java=app/'java/com/codex/xhsweb'
text=(app/'res/raw/eula.txt').read_text(encoding='utf-8-sig')
clause=next(line for line in text.splitlines() if line.startswith('3. 项目中按 Apache License 2.0'))
assert all(s in clause for s in ('前款','分享','修改','再分发','安装包','包括商业使用','NOTICE','第三方'))
assert text.count('最后更新日期：2026 年 12 月 22 日')==1
other='\n'.join(s for s in text.splitlines() if s!=clause and not s.startswith('最后更新日期：'))
assert sha256(other.encode()).hexdigest()=='47d0128d267daed10a39e1e67d24f4c4a1c84edda26537628d14c7e27cbf2314'
for screen in ('MainActivity','SettingsActivity'):assert 'EulaDialog.show(' in (java/(screen+'.java')).read_text(encoding='utf-8-sig')
assert 'R.raw.eula' in (java/'EulaDialog.java').read_text(encoding='utf-8-sig')
for name in ('LICENSE','NOTICE.md'):
 assert (base/name).read_bytes()==(app/'assets/licenses'/name).read_bytes()
print('PASS both EULA routes, updated third term/date, unchanged other clauses and identical bundled legal files')