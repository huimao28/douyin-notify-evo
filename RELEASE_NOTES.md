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
