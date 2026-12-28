# 3.0.37 旧 WebView 适配（完整适配器与 ES5 应急兜底）

## 已证实的兼容问题

原有 tools/official-data.source.js 含 202 个可选链符号 (?.) 和 6 个空值合并符号 (??)，未改造时 Acorn 用 ecmaVersion:2019 解析会抛出 SyntaxError。原脚本另有一次 Array.flatMap 和一次 Element.toggleAttribute（旧内核可能不支持）。Android 10 系统版本不等于固定 WebView/Chromium 版本；上述证据不能推断用户实体设备确切内核或根因。

## 完整适配器

固定 TypeScript 5.8.3 和 Acorn 8.15.0，使用 transpileModule 将原始 JS 转成 ES2017，原始适配逻辑保持。仅将 flatMap 展平改成顺序 push、toggleAttribute 改为 set/removeAttribute，避免旧 API 不存在时出错。现有 tools/obfuscate-js.mjs 在原有 obfuscator 输入前进行转译，并在混淆前和混淆后（原有外层包装后的 JS、封装前）各执行一次 Acorn ECMA2017 parse，不通过则不生成资产。原来的混淆配置、保护与封装格式不变。未读取或解密任何旧 p.bin。

实际产物 app/src/main/assets/p.bin 123617 字节，本次 SHA-256：CCB77F1F4FDE910CF3357FAD490ADDD07F2F3FDD9D49D3A0BE279007D367BEA2。日志：ES2017 parse passed before and after existing obfuscation；源 118393 字符 → 标准生成器输出 348792 字节 → 封装 123617 字节。保护流程使用随机 IV，复跑产生不同字节哈希属于正常，该哈希只指此次构建。

## 极老引擎应急 reader

新增 app/src/main/assets/compat-feed.js，纯 ES5 语法。仅在宿主确认同一文档标准适配器不可运行且旧引擎确证不支持时加载；拒绝覆盖已有 window.__brData。不替代完整 ES2017 适配器的正常启动。

只从官方 https://www.xiaohongshu.com/explore 当前渲染的已公开笔记列表读链接/图片/标题/作者/点赞数字，排除隐藏区域、模态/推荐区域和非本域笔记链接，去重，不读取隐藏状态、Cookie 或账号标识，不伪造缺少的内容。遇到可见登录或验证，阻断列表和操作；没有已渲染卡片先等待（6.5 秒），文档确已完成且未取得内容则明确 adapterError。其他类型返回不支持；笔记返回 unavailable，交原有“查看原文”方式。分页仅由已有宿主接口 more 触发普通滚动，不新增网络请求，不提供登录、关注、私信、点赞、评论等动作。操作系统或 WebView 若连正常官网自身脚本都无法运行，不会凭空恢复网络数据。

## 构建及测试复现

常规开发环境安装锁定的 tools 依赖后，运行 node tools/obfuscate-js.mjs。在本机使用已经单独安装的依赖可明确指定：

```powershell
$env:TYPESCRIPT_DIR=Join-Path (Get-Location) 'build-tools-ts\node_modules\typescript'
$env:OBFUSCATOR_DIR='D:\codex\2026-12-17\ui-android-webview-thread-01a27eef-3a67\work\dep263\node_modules'
$env:NODE_PATH=$env:OBFUSCATOR_DIR
node tools/obfuscate-js.mjs
node tools/test-transpile-287.cjs
node tools/run-transpiled-fixtures-287.cjs
node tools/test-legacy-webview-287.cjs
```

build-tools-ts 本机临时依赖目录不随源码分发；源码 tools/package.json 与锁文件提供正式编译器依赖。离线 JS 测试还需要现有已安装的 jsdom 测试环境。

- 完整 ES2017 源码 parser 检查通过。动态比对现代/转译结果：相同 feed 卡片与动态追加、个人页切栏、通知切栏和 pending/旧结果阻断、登录/验证、消息空态、深浅颜色切换。在去除 flatMap、String.replaceAll、Array.at、Object.fromEntries、toggleAttribute 的模拟运行时均能运行；精确快照等同。PASS exact ES2017 parse, modern/legacy snapshots and dynamic actions agree。
- 11 个既有离线 DOM 功能测试改用实际完整转译输出后均通过：adapter、chat、chat-nav、discovery、filters、profile、sections、relations、reply-276、reply-277、official-reply-278。包含关注/粉丝 1345 合成行的 29 页分页、评论指定对象验证/不自动提交、原有官网回复交接等。
- ES5 reader：Acorn ecmaVersion:5 parse 通过。jsdom fixtures 验证正确可见卡片、真实链接、去重、隐藏行/非列表行排除、登录/验证码/验证路径和操作阻断、延迟 DOM/未知错误、仅 feed 路径、风险动作不支持、已有完整适配器不被覆盖、普通分页滚动。PASS legacy ES5 syntax, visible feed cards, trusted links, dedup, gates, delayed rendering, official adapter preservation and safe unsupported actions。

以上均是编译和离线 DOM 测试，不使用真实账号/在线内容，也并非用户实体 Android 10 WebView 测试；官方站点实际能否正常渲染、网络环境、应用正式安装后的完整交互需另验。
