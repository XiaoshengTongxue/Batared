# 3.0.30（280）通知加载回归

- 从真实入口代码追踪首页铃铛 → MainActivity.openNotifications → NativeApp.notifications → 页面的 waitData。确认原先的系统转圈来自通知共用的非网格分支。
- 新增 `tools/test-notice-loader-280.cjs`：直接编译执行本版页面的 waitData、skeleton、emptyInbox、forgetAlerts、unavailable 方法；用计时器和视图替身验证 10 个场景：首次加载、连续切换两次栏目、工具栏重载、下拉保留原列表、网络错误保留旧通知、空列表重试、确认空态、换账号清除、无内容时手动刷新。另检查首页铃铛入口、访客与验证分支。
- 运行全部 16 个 `tools/test-*.cjs`，以及独立的 FeedRulesTest、PhotoTransformTest、VideoSourceTest、PlaybackPulseTest，全部通过。通知 DOM 测试使用本地样例：切栏时拒绝旧行，等官方返回新栏目后才替换。
- Gradle 离线 `:app:assembleCoexistRelease`、R8 和 lintVital 均成功。代码版本 3.0.30，版本码 280。未在实体手机或真实账号上测量网络耗时。

- 正式签名 APK 在 Android 模拟器 emulator-5580 上从同签名 3.0.29 保留数据覆盖安装成功，冷启动 MainActivity 成功。实际点首页铃铛，依次切换「赞和收藏 → 新增关注 → 评论和@ → 赞和收藏」，四次均从原生无障碍树观察到红薯加载视图的对应栏目文字。未登录、未读取或操作真实通知。
