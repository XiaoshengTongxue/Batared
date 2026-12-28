# Batared 3.0.38（288）
- 设置 → 使用与支持：点「GitHub 项目」可打开 https://github.com/XiaoshengTongxue/Batared 。
- 「官方 QQ 群」读取远程配置的 QQ group；点击时使用显示的群号。首次未取得配置时沿用内置号码；成功的联系人信息缓存在本地。
- 「关于作者」为单独的原生页面，Developer 显示作者名。点击「哔哩哔哩」或「酷安」优先交给对应 App，未安装则打开可用的 HTTPS 浏览器；未配置或无效链接不会跳转。
- 启动沿用原来的更新配置，只请求一次。Announcement 有文字时才显示可关闭的原生公告，支持夜间模式、长文滚动和文字选择。当前远程公告为空时不弹。更新与公告分开，更新优先；切后台/旋转不会叠出多层。离线不会重复弹过时公告。
- 远程配置只读；这是客户端改动，无需修改仓库或发布新的 JSON。
## 构建
JDK 17、Android SDK 35，运行 `gradlew.bat :app:assembleCoexistRelease -PbataredUnsigned`；签名密钥不包含在源码内。
