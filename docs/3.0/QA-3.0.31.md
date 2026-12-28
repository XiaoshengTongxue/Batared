# Batared 3.0.31（281）分页验证

1. 运行全部 17 个 `tools/test-*.cjs` 及 FeedRulesTest、PhotoTransformTest、VideoSourceTest、PlaybackPulseTest。原有通知、个人页缓存、官方回复、下拉刷新和播放入口回归通过。
2. 新增测试通过 JVM 编译执行实际 Page.more / requestMore / finishMore，覆盖真实分发被接受后显示、重复触发、数据到达、超时和过期回调、账号验证、手动下拉刷新、切页以及无可显示卡片。官方 DOM 测试拒绝把卡片内文、隐藏文案及“正在加载”误判为到底。
3. Android 模拟器 emulator-5580：使用独立无网络权限的 `com.batared.qa.footer281` 测试包，加载合成卡片并用真实触摸下滑，绘制组件和 RecyclerView 均来自正式源码。单列及双列均观察到全宽可见页脚在底栏上方；追加 4 张卡片后重新检查，提示收起、原先的 32 行未被清空。页脚可见时执行正式版的 applyColumns / animateGrid，2→3→2 列完成，没有把非内容页脚强转为卡片。
4. 全项目检查列表持有者转换，包含 NativeReader 的笔记收起出口，跳过非卡片行。只有按位置在 RowAdapter 自身绑定时才读取内容列表。
5. 正式账号的线上分页耗时和不同手机的手感未实测，不将本地模拟数据当作账号真实内容。

6. 终版正式签名 APK 的 SHA-256 为 7913d4aacc3065884831d38fe68abcdc762d606aae3641652ec5d6826fb7743e。Android 模拟器保留数据覆盖安装成功，MainActivity 冷启动返回 Status: ok，系统包信息为 com.batared 3.0.31（281）。
