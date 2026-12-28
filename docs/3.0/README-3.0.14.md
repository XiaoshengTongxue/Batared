# Batared 3.0.14（264）

基于停在 264 的原源码，在另开的目录完成正式构建。正式包名为 com.batared。不包含临时演示页面、测试专用启动参数、账户数据或签名密钥。

- 首页可选三列，设置里增加缓存清理；清理不应重置首页列数。
- 笔记使用官方原文播放器；保留清晰度、倍速、全屏和分享入口。
- 私聊跟随深色配色；个人页发布、收藏、点赞标签分开识别，发现页切换时校验新旧内容。
- 本地四组测试针对模拟网页，不代表用真实账号验证了私信、登录或线上视频。

使用 JDK 17、Android SDK 35 和仓库的 Gradle Wrapper：
gradlew.bat --offline :app:assembleCoexistRelease

如果修改了 tools/official-data.source.js，先用 tools/obfuscate-js.mjs 重新生成 app/src/main/assets/p.bin，再构建。构建机器的签名与旧版相同时才能覆盖安装，本源码不携带签名文件。