# 参与贡献

感谢愿意帮忙改进 Batared！提 Issue 或 PR 之前请先读一下这份说明。

## 提 Issue

请使用仓库自带的模板（[Bug 反馈](.github/ISSUE_TEMPLATE/bug_report.yml) / [功能建议](.github/ISSUE_TEMPLATE/feature_request.yml)），并尽量提供：

- 应用版本号（设置 → 关于应用，例如 `3.0.58 (308)`）与 Android 版本、机型、WebView 版本
- 复现步骤、实际现象、期望现象
- 相关截图或从「设置 → 运行日志」导出的日志（日志不含账号密码，但请自行检查后再贴出）

以下内容不在本项目范围内，请勿提 Issue 或 PR：

- 绕过官方登录、验证码、付费或地区限制
- 去水印、批量爬取、自动化操作等可能侵犯第三方权益的功能
- 要求内置账号、私信或笔记内容缓存

## 提 PR

1. Fork 本仓库，从 `main` 新建分支。
2. 修改前先说明要解决的问题；跨度较大的改动建议先开 Issue 讨论。
3. 遵循现有代码风格：纯 Java、无新增第三方框架；确需新增依赖请在 PR 中说明理由与体积影响。
4. 提交前至少确认本地可以编译：

   ```bash
   ./gradlew :app:assembleCoexistRelease -PbataredUnsigned
   ```

5. PR 描述里写清：改了什么、为什么改、怎么验证的（真机 / 模拟器截图或日志）。
6. 不要提交签名密钥、`keystore.properties`、`*.jks`、个人账号 Cookie 或设备信息。

## 开发须知

- 根目录 `app/` 即最新发行版源码；历史版本在 `versions/`，以「源码快照 + 安装包」归档。
- 工程命名空间为 `com.codex.xhsweb`，正式安装 ID 为 `com.batared`（`coexist` flavor）。
- `app/src/main/jniLibs/<abi>/libbatared.so` 为预编译原生库，JNI 符号与 `com.codex.xhsweb.Vault` 绑定；改包名需先用 NDK 重新编译 `app/src/main/cpp/vault.c`（见 `tools/build-native.sh`）。
- `app/src/main/assets/p.bin`、`compat-feed.js`、`search-surface.js` 为网页端注入脚本，`tools/` 下有相关测试夹具与构建辅助脚本。
- 构建环境：JDK 17、Android SDK 35、Gradle 8.11.1（wrapper 已内置）。

## 许可

向本仓库提交的贡献将按 [Apache License 2.0](LICENSE) 授权。提交 PR 即表示你同意按该协议发布你的改动。