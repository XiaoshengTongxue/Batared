# Batared

让浏览回归纯粹 —— 第三方小红书 Android 客户端（非官方，与小红书无任何关联）。1.x – 2.x 是用 Android WebView 封装网页的轻量外壳；**3.0 起界面改为原生重写**（原生设置、工具箱、导航与动画），网页内容层继续由 WebView 承载。

> 根目录源码为 1.x–2.x 外壳时代的 2.1.9 基线；原生重写后的版本（3.0.0 – 3.0.58）以源码包 + 安装包归档在 [`versions/`](versions/)，最新版为 [`3.0.58`](versions/3.0.58/)。

在线主页（GitHub Pages）：**https://xiaoshengtongxue.github.io/Batared/** —— 特色功能、实机图册、版本更新与直接下载，站点源文件在 `gh-pages` 分支。

纯 Java 实现，**零第三方依赖**（无 Compose / Kotlin / OkHttp / Coil / Media3），整个 app 模块只有一个 `app/build.gradle` 和十七个 Java 文件。

> Batared 是第三方网页封装应用，与小红书官方无关。应用本身不提供内容、账号或交易服务，也不绕过官方的登录、付费、权限与地区限制。

## 特性

- **悬浮球保存**：笔记里的视频与图集一键落地到本地，支持原生地址嗅探、`blob:` 流转存与分片（`m4s`）合并；取不到地址时自动原地重试嗅探，不再静默失败。消息页有独立的通知悬浮球。
- **笔记工具**：长按悬浮球可复制正文、导出图片、「全部原图」批量下载——与原图下载共用同一套 DOM 抓取逻辑，排除评论头像。
- **多账号**：本地保存多份登录态并一键切换，不额外上传任何凭据。
- **触感反馈**：按下、成功、失败三种震动节奏（API 26+ 走 `VibrationEffect`，24/25 走旧接口），可在设置里关闭。
- **主题色注入**：顶栏、状态栏、底栏与网页笔记背景同色，覆盖 `header.mask-paper` 的毛玻璃，深浅色跟随网页，不会回流出 `#FAFAFA`。
- **胶囊底栏导航**：首页 / 点点（AI 对话）/ 直播 / 消息 / 我，详情页自动隐藏底栏。
- **护眼模式**：可调透明度的暖色遮罩。
- **设置页**：悬浮球、震动反馈、主题色、日志查看、检查更新、项目支持。
- **其他**：下载管理器、EULA 首次启动确认、按版本号的更新提示。

## 构建

环境要求：JDK 17、Android SDK Platform 34、Gradle 8.11.1（wrapper 已内置，无需单独安装）。

```bash
git clone https://github.com/XiaoshengTongxue/Batared.git
cd Batared

# 调试包
./gradlew assembleStandardDebug
# 产物：app/build/outputs/apk/standard/debug/app-standard-debug.apk
```

两个 product flavor：

| Flavor | applicationId | 说明 |
|---|---|---|
| `standard` | `com.batared` | 默认包名，与正式发行版一致，可直接覆盖升级 |
| `coexist` | `com.batared.coexist` | 与 `standard` 并存安装，方便对比调试 |

### 签名（可选）

`app/build.gradle` 会读取根目录的 `keystore.properties`，文件不存在时 release 自动回落到 debug 签名：

```properties
keystore.file=/absolute/path/to/release.jks
keystore.password=******
keystore.alias=batared
keystore.key.password=******
```

`keystore.properties` 与 `*.jks` 已在 `.gitignore` 中忽略，请勿提交。

## 目录结构

```
app/src/main/
├── java/com/batared/
│   ├── MainActivity.java           WebView 主体、页面注入、下载嗅探、悬浮球与通知球
│   ├── SettingsActivity.java       设置页
│   ├── DownloadManagerActivity.java 下载管理器
│   ├── DownloadStore.java          下载记录存储
│   ├── NoteToolkit.java            笔记工具（复制正文 / 导出图片 / 全部原图）
│   ├── NoteLinkPreview.java        笔记链接预览卡片
│   ├── AccountStore.java           多账号本地存储
│   ├── AppSettings.java            偏好项与迁移
│   ├── AppLog.java                 文件日志
│   ├── Haptics.java                震动节奏
│   ├── ThemeColor.java             主题色
│   ├── EyeCareOverlay.java         护眼遮罩
│   ├── UpdateConfig.java / UpdatePrompt.java 版本更新
│   ├── EulaDialog.java             用户协议
│   ├── FireworksOverlayView.java   启动动效
│   └── LogFileProvider.java        日志文件导出
├── assets/
│   ├── batared_boost.js            启动加速与页面接管
│   ├── batared_download_guard.js   下载与 blob 兜底脚本
│   ├── batared_note_probe.js       笔记页探测
│   ├── batared_glass.css           顶栏 / 底栏样式覆盖
│   ├── batared_brand_sweep.js      Logo 扫光
│   └── batared_logo_tint.js        Logo 着色
└── res/                            图标、主题色、EULA 文案、网络安全配置
```

仓库根目录另有三部分内容：

- `versions/<版本号>/`：各关键版本的源码快照与安装包（下文版本归档表）
- `extras/Batared-feedback-source.zip`：独立的用户反馈社区 Web 源码（前端 + Worker + D1）
- `extras/Batared-website-feature-edition-source.zip`：在线主页的站点源码（已发布到 `gh-pages`）
- `docs/`：早期版本的说明归档（当前仅 1.6.6 基线说明）

## 版本归档

根目录是可编译的 **2.1.9（versionCode 231）** 基线源码，其后每个发展阶段的关键版本以「源码快照 + 安装包」存放在 [`versions/`](versions/)，共 27 个版本 / 57 个文件 / 约 69 MB。逐版变更见 [README-Batared.md](README-Batared.md) 与 [VERSION.txt](VERSION.txt)。

| 版本 | Build | 源码 | 安装包 | 说明 |
| --- | --- | --- | --- | --- |
| [1.6.4](versions/1.6.4/) | — | — | ✅ | 最早留存的版本 |
| [1.8.1](versions/1.8.1/) | — | — | ✅ | 1.x 最终版 |
| [2.0](versions/2.0/) | 200 | ✅ | ✅ | 2.0 系列起点，含 base134 变体 |
| [2.0.10](versions/2.0.10/) | 211 | ✅ | ✅ | 仓库开源初始提交对应的版本 |
| [2.0.20](versions/2.0.20/) | 221 | ✅ | ✅ | 2.0 系列最终版 |
| [2.1.9](versions/2.1.9/) | 231 | ✅ | ✅ | 与根目录源码同版；首个带 Release 的公开发布 |
| [2.1.10](versions/2.1.10/) | 235 | ✅ | ✅ | 2.1 系列最终版 |
| [2.2.9](versions/2.2.9/) | 242 | ✅ | ✅ | 2.2 系列最终版，修复个人主页笔记链接 300017 |
| [2.3.2](versions/2.3.2/) | 245 | ✅ | ✅ | 公开推广版，含 startup-immersive 变体 |
| [2.6.0](versions/2.6.0/) | 249 | ✅ | ✅ | 2.x 最终版 |
| [3.0.0](versions/3.0.0/) | 250 | — | ✅ | 3.0 原生重写首版 |
| [3.0.16](versions/3.0.16/) | 266 | ✅ | ✅ | 视频问题修复完成后的稳定点 |
| [3.0.28](versions/3.0.28/) | 278 | ✅ | ✅ | 改用官方回复面板、转为 release-signed 签名发布的节点 |
| [3.0.33](versions/3.0.33/) | 283 | ✅ | ✅ | 建立版本归档、开源仓库同步的节点 |
| [3.0.39](versions/3.0.39/) | 289 | ✅ | ✅ | GitHub 项目入口、项目鸣谢原生列表、全屏模式 |
| [3.0.47](versions/3.0.47/) | 297 | ✅ | ✅ | 顶栏底栏实时跟随滚动显隐、首屏离线缓存、笔记工具顺序调整 |
| [3.0.48](versions/3.0.48/) | 298 | ✅ | ✅ | 首页后台预取、专注模式（仅本地搜索框）引入 |
| [3.0.49](versions/3.0.49/) | 299 | ✅ | ✅ | 预取封面校验、发现页与「我的」不再跨启动快照、专注搜索栏统一 |
| [3.0.50](versions/3.0.50/) | 300 | ✅ | ✅ | 触底批次快照、专注模式原生顶栏、消息页悬浮底栏覆盖 |
| [3.0.51](versions/3.0.51/) | 301 | ✅ | ✅ | 移除首页缓存与预取、专注首页玻璃胶囊、输入法显示时隐藏底栏 |
| [3.0.52](versions/3.0.52/) | 302 | ✅ | ✅ | 消息入口动效回归、底栏共用常驻覆盖层与真实玻璃采样 |
| [3.0.53](versions/3.0.53/) | 303 | ✅ | ✅ | 三列首屏内容不足时按真实布局测量自动补页 |
| [3.0.54](versions/3.0.54/) | 304 | ✅ | ✅ | `feed-motion.js` 修复真实滚动节点定位、新增首页分页诊断 |
| [3.0.55](versions/3.0.55/) | 305 | ✅ | ✅ | 按用户要求恢复 3.0.45 首页加载逻辑，移除批次缓存与预取 |
| [3.0.56](versions/3.0.56/) | 306 | ✅ | ✅ | 专注首页主题/最近搜索、修复 SPA 哈希搜索被拒与结果串号 |
| [3.0.57](versions/3.0.57/) | 307 | ✅ | ✅ | 专注首页底面与胶囊阴影修复、输入法二次裁切修复 |
| [3.0.58](versions/3.0.58/) | 308 | ✅ | ✅ | **最新版**：多列搜索结果合并、搜索续页与封面后到兜底、我的简介淡入 |

- 3.0.40 – 3.0.46 的完整安装包与源码未留存，故不在归档内；相邻版本 README 中对其行为有文字说明。

- 1.6.4、1.8.1、3.0.0 只有安装包，原目录未留存对应源码快照。
- 3.0 系列起引入原生加固层（`libbatared.so`），源码包内保留出厂构建时的工程命名空间与预编译原生库，直接在该包目录内构建即得与发行版一致的产物。
- 每个版本包内自带当版的 `VERSION.txt`、`README-<版本>.md`、`QA-<版本>.md` 变更与自查记录。
- 未归档的中间小版本、被回退的问题版本不在此仓库内；如需追溯见各版本包内的变更记录。

## 免责声明

1. 本项目仅为网页容器，登录、浏览、搜索、点赞、收藏、评论、发布等功能均由对应网页提供，受其服务条款、账号规则和地区限制约束。
2. 不绕过官方登录、付费、权限或地区限制，也不保证网页改版后所有功能仍可用。
3. 不收集、不上传账号密码；登录状态与 Cookie 保存在本机 WebView 中。
4. 请勿将本应用用于侵权、自动化爬取、恶意操作或其他违法活动。
5. 网页内容、商标及品牌归原权利人所有，本项目与小红书官方无任何关联。

## 支持

- 项目赞助：精锐的豹勇士
- 技术支持：吉姆

## License

[Apache License 2.0](LICENSE)

- 可自由商用、闭源、修改、再分发，无需付费。
- 分发时需保留版权声明与协议副本，并标注你修改过哪些文件；若仓库内带有 `NOTICE.md`，需一并向接收者提供。
- 含显式专利授权与专利报复条款：贡献者授予实施本软件所必需的专利许可；若你以专利侵权起诉本项目，该专利许可即刻终止。
- 不授予「Batared」名称与图标的商标使用权。

> 本仓库自 2026-12-20 起采用 Apache-2.0。此前按 MIT 发布的历史版本（含 `v2.1.9` 及更早提交）依旧为 MIT。

