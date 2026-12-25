# 抖音通知进化（独立版 / DNE）

免 ROOT、不依赖 Nevolution 主应用的抖音（`com.ss.android.ugc.aweme` / `com.ss.android.ugc.aweme.mobile`）与抖音极速版（`com.ss.android.ugc.aweme.lite`）通知增强工具。本应用通过 `NotificationListenerService` 监听抖音通知，按私信、群聊、评论与互动、推荐与直播推送分渠道处理，并以现代 `MessagingStyle` 重发，同时集成前台点击跳转中转、多源头像提取与圆形头像缓存、统一折叠、本地加密消息记录、BYOK 多 Provider 流式 AI 助手、隐私安全诊断与 Android Auto 会话展示。

## 工作原理

1. 监听抖音（`com.ss.android.ugc.aweme` / `com.ss.android.ugc.aweme.mobile`）与抖音极速版（`com.ss.android.ugc.aweme.lite`）通知，自动跳过上传、播放、下载等常驻及进度类通知。
2. 独立解析抖音通知格式：
   - **私信消息（`evo_dy_direct`）**：单聊私信，支持 `[N条]` 计数剥离与 `MessagingStyle` 会话聚合。
   - **群聊消息（`evo_dy_group`）**：群聊消息，识别发送者与 `[有人@我]` 标记。
   - **评论与互动（`evo_dy_interaction`）**：评论/回复、`@我`、赞和收藏、新增粉丝（默认开启，可开关）。
   - **推荐与直播推送（`evo_dy_push`）**：视频推荐、开播提醒、商城与活动营销推送（**默认忽略不进化**，可在设置中开启并归入低优先级渠道）。
3. 先校验通知权限并成功发布进化版通知，再取消原通知；点击通知经由无历史前台跳转页转发原入口并在需要时自动拉起抖音直达对应页面。

## 匿名使用统计与隐私

可在「设置 → 隐私与本地记录」中随时关闭「匿名使用统计」，关闭后完全不上报。开启时仅通过独立转发接口上报本地随机生成的 UUID（`client_id`）及白名单字段（`app_id`、`app_version`、`android_version`、`device_brand`、`feature`、`engagement_time_msec`、`session_id`），事件仅限 `app_open`、`notification_processed`（按 6 小时节流）、`feature_used`、`app_update`；绝不收集任何通知标题或正文、联系人、账号、设备硬件标识、IP 或 UA。

## 构建与测试

- 本地：Android Studio（`minSdk 26`、`compileSdk 36`、`targetSdk 35`、Java 17、Gradle 8.11.1）。
- 单元测试与调试构建：`gradle testDebugUnitTest assembleDebug`。
- CI：`.github/workflows/android.yml` 自动运行单元测试并构建 debug APK；`.github/workflows/release.yml` 在推送 `v*` 标签后使用 Secrets 签名发布 Release APK。

## 许可证

本项目自有代码以 **GNU General Public License v3.0 only (`GPL-3.0-only`)** 发布，详见 [LICENSE](LICENSE)、[NOTICE](NOTICE) 与 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。抖音图标/商标素材仅用于兼容识别，不按 GPL 授权，权利归相关权利人；本项目与抖音无隶属、授权或背书关系。
