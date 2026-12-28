# Batared 3.0.55 (305) 独立QA：回退3.0.45首页加载机制

## 真实原版来源
- 原版APK：Batared-3.0.45.apk，1,747,972 bytes，SHA256 CFB68FD89D104AC5124CDF93D83DCCF9A20C8B1E3EE39EA98759DF2B0C519104，Android aapt读出versionName=3.0.45/versionCode=295。
- 历史目录存在原45 APK，44与46源码快照，无独立45完整源码压缩包。不能把整套46软件当作45原版。以真实295反汇编验证46保留的首页原逻辑，应用在保留新版UI的305独立工程。
- 45/46 APK assets、资源相同；仅Manifest、DEX、baseline.profile与签名差异。295 DEX SHA BCC693539ACCF50D785C9EBE65A8352AB532334C6B94D9404D6F7DE9291A6909。旧源码46可作为已验证首页关键方法的恢复来源，不代表整个APK等价。
- 真实DEX归一化对照：去掉绝对代码地址及符号池索引，不改变指令、寄存器、符号、常量。OfficialSource 35/35方法完全一致；NativeImages 10/10，PagingFooter/PagingFooter$1 6/6+3/3，PageLayout 3/3。
- Page字段因新版新增UI字段顺移：116项实际同位置、同类型、同用途映射零冲突。requestMore/more/merge/refilter/finishMore/resetPull/beginPull/finishPull/applyColumns/atStart/pullMove等经过字段归一化逐条指令相同。accept 1667指令仅余4差，均Synthetic Runnable分支selector更换（LXc标签），并非首页分页阈值。waitData的15,500ms超时与所有状态重置保留，46的个人缓存默认分类用static字段读代替一次字符串常量解码，非首页逻辑。
- Android Recycler真实旧DEX滚动监听器Lz7;：45与46均循环实际可见child计算最大的adapter position，比较ArrayList.size()-5，满足才调用Page.more。原来末5条触发规则已独立证明。
- 反汇编脚本与详细输出：dex-method-diff.txt、dex-normalized.txt、dex-outer-summary.txt、dex-scroll-summary.txt；只读历史DEX提取文件与真实APK不混入发行。

## 原45实际Android14测试基线
隔离真实Android WebView113，720×1520/320dpi，合成数据，无用户真实账号。网络限制不绕过。
| 项目 | 原45真实观察 |
|---|---|
| 普通三列首屏 | 初始A16，静置不增加请求；真实Recycler逻辑height=1708，实际视口0..1520裁切 |
| 实际滑动 | 真实用户手势到末5条附近发起分页，B16加入原A16→32 |
| 返回顶部下拉 | 真手势主文档1→2，X16替换旧A/B，继续静置不反复请求 |
| 自然异步水合 | 先显示A5，后网页自己自然追加N11→16，无自动首屏遮罩 |
| 独立嵌套容器短页 | 固定5条且内层滚动初始位置0，静置12.8s无自动补页；一次真实手势进旧footer但未触发夹具真实内层IO |
| 双指1→2→3→2→1 | 五条均保持身份，不自动填充；单/双列可滚，第三列确实不可滚，无多余请求 |
| 低赞筛选 | 16低赞全过滤，旧界面提示“内容已被过滤”，旧条件自动发1次页请求，实际迟到B16高赞才展示；过滤未被绕过 |
| 持久缓存 | 所有测试feed-related-disk=[]，没有首页持久清单 |

上述短页极端场景证明原45逻辑本身也可能遇到一页只给5条；305回退的目标是旧行为，不是额外新算法解决官方服务。用户手机原45正常的实际账号与本地测试夹具条件不同，不能冒称登录实机已验。

原始逐项报告与截图：qa300-3.0.45-rollback305normalold45，dom304naturalold45，dom304observerold45，short303switchold45，filter302recoverold45。

## 305候选实测：恢复45加载方式
- unsigned F860C503EEC443E7273545D23B7DE67B5F16E2F6B7384C3FD8954A3D81A19F44（1,743,795字节）；正式同签候选 6E7F6C2219C736D20C7D4160341A9950844A338F9BAD49C284F5741F612062E0（1,764,412字节）。ZIP非签名有效载荷104/104逐项SHA一致，diff=0、extra=0；因此功能实测针对该实际正式包。
- 普通三列同旧45：720×1708逻辑高度，实际屏幕720×1520，A16自然到达即显示，旧初页卡片尺寸/位置一致，静置0请求，第一次真滑动B16追加→32，未引入304自动补页。初轮粗长手势回顶部后进入下拉区域而多次刷新；因此复核精细慢速回滚。
- 精细真实滚回顶部：offset752→627→502→377→262→187→131→92→67→50→4，每次触摸位移最大150px/720ms，32次慢回滚全程主文档计数1、A+B32不被替换。触摸小于touch slop时在4px处停止；旧顶部容差内明确一次670px下拉才主文档1→2、X16替换，静置仍2。开发独立核对整个原45/46 pull起点门控与305等价。（qa300-3.0.55-rollback305precisecandidate305/report.txt）
- 自然五条→16条：305与45相同，先自然显示5张，网页后续数据到达后扩展16，不使用304首屏统一等待遮罩。
- 隔离独立滚动容器短5条：305与45相同，静置12.8s仍5条、没有自动移动、无追加请求；真实手势只进入旧分页Footer。不执行304复杂滚动/紧凑视口。
- 双指真实1→2→3→2→1：五条身份稳定，单双能够滚动，三列5条不可滚，完全还原45不自动补页规则。
- 过滤：同旧45实际1次页请求，由真实B16高赞笔记返回后才显示；等待状态改红薯加载动画，不改变加载规则。明确低赞过滤保留。
- 所有以上运行均无首页持久清单。原始WebView仍执行实际用户操作后的正常分页；恢复的是45加载关键逻辑，而非覆盖新版所有UI。
- 原始对照文件 qa300-3.0.55-rollback305normalcandidate305、rollback305precisecandidate305、dom304naturalcandidate305、dom304observercandidate305、short303switchcandidate305、filter302recovercandidate305。
 
## 最终发行包回归
- 304→305正式原签覆盖两次Success；versionCode304→305，firstInstallTime 11:16:35保持，lastUpdateTime 11:16:37，MainActivity冷启动前台。v2/v3及证书SHA-256均为原签名。
- 测试正式包SHA-256 6E7F6C2219C736D20C7D4160341A9950844A338F9BAD49C284F5741F612062E0；104个非签名有效载荷逐项哈希一致。
- 专注：从真实设置进入居中品牌胶囊（仅搜索、品牌、退出；零编辑框），点击搜索、进入图片笔记沉浸与纯净正文、返回胶囊、退出；普通模式原来的纯净/沉浸偏好仍false。
- 消息：48条真实Android WebView测试数据，最后一条实际点击回执CLICKED-QA-47。聊天两次系统键盘以及首页搜索键盘，底栏正确消失恢复。
- 动态玻璃截图：按真实位置采样，首页/发现/我的100%随动区域变化；消息87.88%/98.61%及94.44%/84.72%；键盘后97.47%/100%。非首页已验证未回归。
- 独立模拟器和合成上游测试，不使用真实用户账号，无法替代实体手机官方线上实测。
