# 3.0.36 通知横滑手势 Android 设备回归

2026-12-21，本地 Android 模拟器 emulator-5580。测试应用 com.batared.qa.notice286 是隔离的 debug fixture，无 INTERNET 权限，没有真实账号、通知或服务接口，不会修改正式客户端或其数据。测试用的是正式源码中的 NoticeSwipeSurface.java，并通过 Android Activity 的真实 View 层触摸事件分发（MotionEvent），断言类别选择及真实子控件点击/取消、ScrollView 位移，而不是仅模拟手势识别函数。Fixture 的合成通知列表、三种类别、头像和正文是隔离测试数据。共 12 项均通过：

1. 左滑可点击通知正文：切至下一类别，未打开主页，子控件收到 CANCEL。
2. 右滑嵌套可点击头像：切回上一类别，未打开主页，头像收到 CANCEL。
3. 首类别右滑边界：类别不变，不触发主页。
4. 横滑后反向回到出发点：类别不变，不触发主页。
5. ACTION_CANCEL：不改变类别，不触发主页。
6. 双指手势：不改变类别，不触发主页。
7. 真正轻触头像：恰好一次点击。
8. 真正轻触通知正文：恰好一次点击。
9. 无点击目标的空白区域横滑：切至下一类别。
10. 第二次横滑：切至第三类别。
11. 末类别边界横滑：不切换，也不触发主页。
12. 竖滑：实际 ScrollView 位移增加，不切类别、不触发主页。

实际 logcat 结果：RESULT PASS 12 assertions（23:37:29）。隔离 Fixture 已 force-stop；未读取真实账号，未测试在线通知获取/内容/实际账号的个人主页跳转。正式应用的通知入口、官方数据及切栏集成应另以正式构建和现有回归覆盖。

复跑：在有 Android SDK/JDK17 的 Windows 本地工程，启用测试模拟器后执行
```powershell
.\tools\test-notice-swipe-emulator.ps1 -Serial emulator-5580
```
脚本只接受 emulator-* 设备，生成独立 debug APK，输出每项 PASS 或明确失败。可以加 -BuildOnly 单独构建 fixture。
