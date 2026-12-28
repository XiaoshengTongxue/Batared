# Batared 3.0.18（268）

包名为 `com.batared`，基于 3.0.17（267）修改。

## 视频播放

- 视频笔记优先使用 AndroidX Media3 ExoPlayer。内置播放器直接在笔记正文上方展示，播放时控件自动收起，轻点画面重新显示。
- 首帧到达后移除封面并按系统媒体音量播放。右下角可静音，切换全屏和刷新评论时保留选择。不会更改系统音量。
- 左下角暂停或继续，拖动进度条定位。点「倍速」选择播放速度，长按画面右侧临时切换到 2 倍速，松开恢复。右上角切换全屏。
- 若遇到纯音频、解码失败、无首帧或画面持续停滞，会尝试当前笔记的其他可用播放地址。网页专用视频仍可使用原网页播放器，取消 Android 默认灰色大播放图。无法播放时可在视频下方重试或点顶部「原文」。
- 仅使用当前笔记页面提供的地址。登录和验证仍在原站完成，不复制登录凭据。未修改下载、直播、账号或图文阅读功能。

## 本地构建

JDK 17、Android SDK 35、Gradle 8.11.1。运行 `.\gradlew.bat :app:assembleCoexistRelease`。已有依赖缓存时可以加 `--offline`。

源码包含发布版使用的 `app/src/main/assets/p.bin`。更新网页脚本时，在项目根目录运行以下命令。

```powershell
npm ci --prefix tools --ignore-scripts
node tools/obfuscate-js.mjs
```

运行网页回归测试还需要 jsdom 26。可以使用 Node.js 22 安装测试依赖后运行。

```powershell
npm install --prefix tools --no-save --package-lock=false --ignore-scripts jsdom@26.1.0
Get-ChildItem tools\test-*.cjs | ForEach-Object { node $_.FullName }
javac -encoding UTF-8 -d build\pulse app\src\main\java\com\codex\xhsweb\PlaybackPulse.java tools\PlaybackPulseTest.java
java -cp build\pulse com.codex.xhsweb.PlaybackPulseTest
```

覆盖安装需要相同签名。源码包不包含私钥、个人账号、设备配置或测试视频。
