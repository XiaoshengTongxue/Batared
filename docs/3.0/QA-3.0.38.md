# Batared 3.0.38 验收
- 从桌面已发布的 3.0.37（287）源码压缩包解压至独立目录开发，源工程和远程仓库均未写入。
- Windows 上按公开 URL 和应用相同 User-Agent 读取现有 Gitee JSON，返回 HTTP 200。字段 Announcement 当前为空，QQ group = 1125410973，Developer = Xiaoshengtongxue，bilibili 为 b23.tv 分享短链，cool 为 www.coolapk.com 的 HTTP 用户主页，客户端升级到 HTTPS。
- 新增 30 项真实 Android 运行时断言，实际生产类/Android JSON：非空、空、变化与新会话公告；已见公告去重、QQ/作者、短链接、协议主机路径检查、无效输入等。`tools/test-community-android.ps1` 可复现。
- 独立构建 com.batared 3.0.38（288）成功，未签名中间文件 SHA-256：4B0BA247CE56F32A6E4B67E0E16F29B32913C4177DB245A85BFF78AFC3C8D0A4。

- 正式签名 APK SHA-256 04937d1c56cf5698ff27cdcc16dd549a8e778173c864dc56386b7b77a21ba869。Android 模拟器覆盖安装成功，从冷启动主界面进入「我的 → 设置」：显示 3.0.38 (288)、GitHub 项目、关于作者和来自联网配置的 QQ 群号 1125410973。点击关于作者进入独立原生页，实际显示 Xiaoshengtongxue 及哔哩哔哩/酷安图标与入口。
- 模拟器未安装哔哩哔哩或酷安，点酷安直接交给 Chrome，系统实际收到 https://www.coolapk.com/u/3473725。装有第三方 App 的实际唤起、实体手机渲染未测；线上公告为空，非空公告仅验证本地测试样例，未修改线上配置。工具箱设置的 40 项偏好及迁移回归通过。
