# Batared 3.0.22（272）

本版基于 3.0.21（271），应用包名为 `com.batared`。安装更新需要与设备上的版本使用同一签名。长按底栏「我的」打开设置。

## 首页和工具箱

- 顶栏的「全部」「只看图文」「只看视频」使用带箭头的筛选按钮。点击可查看当前选择。筛选只影响首页推荐，退出后保留。
- 在首页双指向外张开减少一列，捏合增加一列，一次手势切换一级。也可从「工具箱 → 首页列数」或「设置 → 浏览设置 → 首页列数」选择单列、双列或三列。沿用原有双列或三列偏好。
- 列数变化时，尽量保留第一条可见笔记的位置，给可见卡片添加 230 毫秒的移动和缩放过渡。系统关闭动画时直接排版。
- 首页工具箱和笔记工具可分别编辑。勾选要显示的工具，用右侧箭头调整顺序，再点「保存」。窄屏和大字体下首页工具箱自动减少每行工具数。
- 「设置 → 运行日志」支持保存 TXT 和分享副本。应用内选择面板跟随主题，文件位置及分享对象由 Android 系统选择器处理。日志可能包含使用信息，分享前请检查。
- 搜索筛选、剪贴板确认、低赞阈值、播放速度和单条视频换源等面板跟随主题。首次启动说明和许可协议适配深色模式。

## 个人页与图文阅读

- 修复部分 WebView 在文档根节点创建前运行适配器，重试又发生重复声明的问题。重试只针对当前文档，次数有限。
- 「我的」识别嵌套的收藏、点赞入口、分开的浏览记录、不同列表容器以及按日期分组的记录。切换后等待目标内容，避免沿用上一个栏目的列表。登录失效时提示登录，加载超时可以重试。
- 栏目和数据来自当前账号有权限查看的官方页面。模拟页面的回归测试覆盖多种布局，未使用真实登录账号验证全部线上变体。
- 图文笔记双指缩放以两指中点为中心，最大放大到 5 倍。放开一指后，余下手指可以继续拖动。图片边界按实际显示尺寸限制。双击放大或还原，放大时按返回先还原图片。

## 构建和测试

需要 JDK 17、Android SDK 35、Gradle 8.11.1 和 Node.js 22。源码不含签名私钥。已有网页资源位于 `app/src/main/assets/p.bin`，修改网页适配器后需要重新生成。

在工程根目录执行以下 PowerShell 命令安装工具依赖、运行脚本回归并生成资源。

```powershell
npm ci --prefix tools
npm install --no-save --package-lock=false --prefix tools jsdom@26
Get-ChildItem tools/test-*.cjs | ForEach-Object { node $_.FullName }
node tools/obfuscate-js.mjs
```

独立 Java 测试包含图片手势、筛选和列数手势、视频播放状态和视频选源。

```powershell
$src = "app/src/main/java/com/codex/xhsweb"
New-Item -ItemType Directory -Force build/checks | Out-Null
foreach ($name in "PhotoTransform","FeedRules","PlaybackPulse","VideoSource") {
    javac -encoding UTF-8 -d build/checks "$src/$name.java" "tools/${name}Test.java"
    java -cp build/checks "com.codex.xhsweb.${name}Test"
}
.\gradlew.bat :app:assembleCoexistRelease
```
