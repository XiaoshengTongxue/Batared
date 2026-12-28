# Batared 3.0.19（269）

包名为 `com.batared`，基于 3.0.18（268）更新。

## 笔记视频

- 笔记里只显示内置 Media3 播放器。轻点视频可看到左上方「内置播放」，控件会自动收起。只有主动点顶部「原文」才打开网页。
- 支持从列表点开后才返回的播放地址。按当前笔记核对网页数据和播放器提供的地址。遇到 blob 时，也会检查打开这条笔记后加载的媒体请求，排除历史记录、评论、音频和不确定的地址。
- 暂时没有播放地址时会重新读取笔记。列表弹层仍未提供可用地址时，应用会用原来带参数的笔记链接重新加载一次，保留原有登录和验证要求。
- 首帧出现后默认有声，媒体音量跟随系统。横竖屏、全屏和返回保持同一个内置播放器。停在一帧或持续缓冲时会尝试其他可用地址，只有单个地址时尝试从原进度恢复。无法继续时在视频下方显示重试入口。
- 视频播放与保存操作独立。只记录播放异常类别和播放器错误码，播放诊断不写入账号、媒体地址或请求头。

## 构建和回归

使用 JDK 17、Android SDK 35 和 Gradle 8.11.1。项目已包含构建需要的 `p.bin`，没有私钥、登录凭据或测试视频。自构建包若要覆盖安装，需使用相同的签名配置。

```powershell
.\gradlew.bat :app:assembleCoexistRelease
```

如修改网页适配器，使用 Node.js 22 在项目根目录重新生成资源并测试。测试覆盖了首页跳转、延迟加载、网页临时地址、音频过滤、登录限制和错配笔记。还可单独运行播放状态测试。

```powershell
npm ci --prefix tools --ignore-scripts
npm install --prefix tools --no-save --package-lock=false --ignore-scripts jsdom@26.1.0
node tools/obfuscate-js.mjs
Get-ChildItem tools\test-*.cjs | ForEach-Object { node $_.FullName }
javac -encoding UTF-8 -d build\pulse app\src\main\java\com\codex\xhsweb\PlaybackPulse.java tools\PlaybackPulseTest.java
java -cp build\pulse com.codex.xhsweb.PlaybackPulseTest
```
