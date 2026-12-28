# 3.0.29 (279) 验证记录

- Gradle 离线 assembleCoexistRelease 成功，lintVital、R8 与资源压缩均完成。正式签名 APK 在已有相同证书的 Android 模拟器上保留数据覆盖安装成功，并成功冷启动 MainActivity。
- 运行全部 15 个 tools/test-*.cjs，含实际页面脚本的匿名会话列表、空态、登录、验证、延迟挂载、错误路由和站点底栏处理。旧的下拉刷新、官方回复交接、分页、播放、搜索、详情和 IM 适配回归通过。
- 独立运行 FeedRulesTest、PhotoTransformTest、VideoSourceTest、PlaybackPulseTest，四组通过。
- tools/test-profile-cache-emulator.ps1 在 Android 模拟器上编译并执行实际 MineCache.java（使用合成数据及独立目录）。验证四栏目内存命中、正确账号冷启动读取、无身份不可读取、TTL 边界判定、36 行上限、清除私有字段与 URL 查询串、换号和退出后的磁盘及排队写入清理。没有把真实账号或私聊内容用作夹具。
- 未用实体手机或真实账号测量网络首帧耗时，首次进入消息、站点登录和风控响应仍取决于网络与官方页面。README 中的缓存期限并非首屏速度承诺。
