# Batared 3.0.20（270）

包名为 `com.batared`，基于 3.0.19（269）。内置 Media3 仍负责笔记视频。只在主动点「原文」时打开网页。

## 视频源与画质

长按底栏「我的」进入设置，在「浏览设置」里分别调整「视频源」和「视频画质」。偏好保存在本机。

| 项目 | 选择和效果 |
| --- | --- |
| 原文优先（默认） | 优先使用原文播放器选中的地址。默认自动模式下，明确标记带水印的片源排在其他版本之后。 |
| 笔记多档源优先 | 优先使用当前笔记列出的多档视频流。 |
| 兼容优先（H.264） | 在提供 H.264 版本时优先使用，适合其他格式解码不顺畅的设备。 |
| 自动（默认） | 优先匹配视频源。同类可选档位按屏幕短边和系统省电状态选择，通常以 1080P 为目标。省电模式或小屏以 720P 为目标。 |
| 流畅 480P、高清 720P、超清 1080P | 先匹配画质，同档按视频源选择。缺档时优先使用低一档的可用版本。若只有更高的档位，会选最接近的一档。 |
| 最高可用画质 | 优先选择提供的高分辨率版本。网络、片源和设备解码能力会影响实际画质。 |

轻点播放画面，左上角会显示实际分辨率的短边。出现「换源」时可以临时选择这条笔记的其他版本，保留进度、暂停状态、音量开关和倍速。切换失败会尝试恢复原来的版本。手动换源不改全局设置。

不同地址可能提供相同的视频。作者嵌入画面的标识和平台已压入视频的水印仍会保留。应用仅使用当前笔记可用的地址，保留登录和验证要求。播放选择不改变保存视频的地址。

## 功耗与流畅性

- Android 10 及以上优先使用 SurfaceView，降低画面合成负担。较早系统使用 TextureView。全屏时原地调整大小，保留解码器。部分画面停滞场景会切换到兼容的显示方式。
- 暂停和播完后停止定时刷新进度。控件隐藏时仅低频检查播放和画面是否前进。轻点可立即更新进度。
- 向下阅读时，视频完全离开屏幕约 0.7 秒后暂停。滚回时只恢复原本正在播放的视频。手动暂停会保留。
- 正常播放时前向缓冲目标为 15 至 30 秒。暂停时缓冲达到约 8 秒后不再主动继续填充，保留已下载的数据。页面离开后释放播放器。
- 减少稳定页面的重复读取和隐藏网页的渲染。互动时恢复快速刷新。消息页首次打开时加载，切走后保留会话界面。主界面完全不可见时暂停网页计时器。
- 对失效的 HTTP 400、401、403、404、410 地址尽快尝试其他可用版本。临时网络故障仍可重试。

## 构建

使用 JDK 17、Android SDK 35 和 Gradle 8.11.1。源码包含打包后的 `p.bin`，不包含签名私钥、账号凭据、构建缓存或测试视频。重新构建时，覆盖安装需要匹配现有应用的签名。

```powershell
.\gradlew.bat :app:assembleCoexistRelease
```

如需修改网页适配器，在项目根目录使用 Node.js 22 重新生成资源并测试。

```powershell
npm ci --prefix tools --ignore-scripts
npm install --prefix tools --no-save --package-lock=false --ignore-scripts jsdom@26.1.0
node tools/obfuscate-js.mjs
Get-ChildItem tools\test-*.cjs | ForEach-Object { node $_.FullName }
$src = "app\src\main\java\com\codex\xhsweb"
javac -encoding UTF-8 -d build\checks "$src\PlaybackPulse.java" "$src\VideoSource.java" tools\PlaybackPulseTest.java tools\VideoSourceTest.java
java -cp build\checks com.codex.xhsweb.PlaybackPulseTest
java -cp build\checks com.codex.xhsweb.VideoSourceTest
```
