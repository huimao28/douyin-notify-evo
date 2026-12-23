# v1.0.2

## 修复抖音 `ch=push` 渠道消息被误判为推荐推送

- **修复私信与群聊被默认忽略的问题**：抖音 Play 版（41.4.0）等客户端将包括私信在内的推送统一投递在 `push` 渠道上；此前解析器因渠道提示词包含 `push` 而将全部该渠道消息误判为 `PushNotification`（`skippedPush`）。现已移除泛化关键词 `push` 与 `video`，仅保留推荐/营销/直播等明确渠道特征。
- **提升显式私信前缀优先级**：拆分为 `N条未读私信:`（强制归为私信，不再被互动或推送关键词劫持）与 `N条未读消息:`（保留群聊发送者识别），并扩展通用标题下的 `私信了你` 匹配。
- **诊断日志输出可读类型**：为 `ParsedDouyinNotification` 新增不受 R8 混淆影响的 `diagnosticName`，解决 Release 版诊断报告中 `parsed=f5` 不可读的问题。
- **优化快速重复消息计入**：当显式未读数高于当前记录时，不再在 1.5 秒去重窗口内丢弃相同内容消息（例如连续发送两个 `[表情]`）。
- **设置文案修正**：渠道分组标题更新为「抖音 / Play 版 / 极速版」，并将「热门笔记」修正为「热门视频」。

---

# v1.0.1

## 包名迁移与抖音 Play 版（`aweme.mobile`）支持

- **包名规范化**：应用包名与命名空间统一调整为 `com.huimaotech.douyinnotifyevo`（由于包名变更，升级前请先卸载旧包名 `com.huimao.douyinnotifyevo` 版本）。
- **新增抖音 Play 版支持**：监听源、清单可见性与点击跳转兜底新增 `com.ss.android.ugc.aweme.mobile`，并在诊断中心展示检测状态与版本。
- **修复私信前缀误判**：修复 `N条未读私信: ...` 与 `私信了你: ...` 等抖音私信文案被误判为群聊消息的问题，准确提取未读计数与正文内容。

---

# v1.0.0

## 首个版本：免 ROOT 独立版抖音（Douyin）通知进化

- **双源支持与四渠道精细管理**：同时支持抖音（`com.ss.android.ugc.aweme`）与抖音极速版（`com.ss.android.ugc.aweme.lite`），自动识别私信消息、群聊消息、评论与互动（评论/回复/@我/赞和收藏/新增粉丝）以及推荐与直播推送；推荐与直播推送默认忽略（可开关）。
- **前台点击中转直达**：内置 `NotificationClickTrampolineActivity`，在 Android 14+ 上以 `MODE_BACKGROUND_ACTIVITY_START_ALLOWED` 转发抖音原通知入口，并在广播型入口未自动拉起前台时自动打开对应抖音应用直达会话。
- **多源头像提取与圆形头像兼容**：支持从 `getLargeIcon()`、`EXTRA_LARGE_ICON` / `EXTRA_LARGE_ICON_BIG`、`MessagingStyle` / `Person` 及自定义 `RemoteViews` 提取头像，按不可逆哈希缓存并默认裁剪为透明圆形。
- **防吞通知与稳定会话**：先校验通知权限并成功发布进化通知，再取消原通知；3 参数 `onNotificationRemoved` 防止监听取消回调误删。
- **完整生态能力**：统一折叠（≥ 3 个活跃会话）、Android Auto `CarConnection` 与可选模拟动作、Room + Keystore AES-GCM 本地加密消息记录（默认关闭）、BYOK 多 Provider 流式 AI 助手、隐私安全诊断中心（后台线程导出/预览/复制与滚动预览）以及 Material 3 Expressive 3 Tab UI（已内置底栏 IME 稳定性修复）。
