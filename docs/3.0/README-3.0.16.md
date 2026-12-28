# Batared 3.0.16（266）

继续 3.0.15（265）。应用 ID 为 com.batared；新源码和 APK 不覆盖旧项目目录。

## 视频画面
- 让实际网页播放器的视图位于原生缩略图前面；播放控件仍在前景。
- 只有原网页播放器出现提交给合成器的视频帧，才撤掉标准 XG 播放器启动图。没有修改原有水印、权限页、播放地址、登录状态或媒体源规则。
- 保留点击原文继续的入口，并保留内联、全屏及原来的播放手势。

## 本地构建
- 用 JDK 17、Android SDK 35。在项目根目录运行 PowerShell：`.\gradlew.bat --offline :app:assembleCoexistRelease`。
- 修改原网页适配器后先运行 `npm ci --prefix tools --ignore-scripts` 和 `node tools/obfuscate-js.mjs`。本源码含发行版的 p.bin。
- 要覆盖原安装，放入和原包相同的授权签名配置。源码不附签名私钥、账号或虚拟机。