/*
 * SPDX-FileCopyrightText: 2026 huimao28 and Douyin Notify Evolution contributors
 * SPDX-License-Identifier: GPL-3.0-only
 */
package com.huimaotech.douyinnotifyevo

import java.nio.charset.StandardCharsets
import java.security.MessageDigest

enum class InteractionKind(val defaultTitle: String) {
    COMMENT_AT("评论和@"),
    LIKE_COLLECT("赞和收藏"),
    FOLLOW("新增粉丝"),
}

/** Pure, Android-free parser for Douyin / Douyin Lite notification payloads. */
sealed class ParsedDouyinNotification {
    abstract val diagnosticName: String

    data class HiddenMessage(val unreadCount: Int = 1) : ParsedDouyinNotification() {
        override val diagnosticName: String = "HiddenMessage"
    }

    data class DirectMessage(
        val sender: String,
        val message: String,
        val unreadCount: Int = 1,
        val explicitCount: Boolean = false,
    ) : ParsedDouyinNotification() {
        override val diagnosticName: String = "DirectMessage"
    }

    data class GroupMessage(
        val groupName: String,
        val sender: String,
        val message: String,
        val unreadCount: Int = 1,
        val explicitCount: Boolean = false,
        val mentionedMe: Boolean = false,
    ) : ParsedDouyinNotification() {
        override val diagnosticName: String = "GroupMessage"
    }

    data class InteractionMessage(
        val kind: InteractionKind,
        val actor: String,
        val content: String,
        val unreadCount: Int = 1,
    ) : ParsedDouyinNotification() {
        override val diagnosticName: String = "InteractionMessage"
    }

    data class PushNotification(
        val title: String,
        val content: String,
    ) : ParsedDouyinNotification() {
        override val diagnosticName: String = "PushNotification"
    }
}

object DouyinNotificationParser {
    private val GENERIC_TITLES = setOf(
        "抖音", "抖音极速版", "Douyin", "私信", "新消息", "消息通知", "聊天消息", "互动消息",
    )

    private val HIDDEN_TEXT = Regex(
        """^(?:你收到了?\s*(\d+)?\s*条?新?(?:私信|消息)|您有\s*(\d+)?\s*条?新?(?:私信|消息)|You have (\d+) new messages?)$""",
        RegexOption.IGNORE_CASE,
    )

    private val LEADING_COUNTER = Regex("""^\[(\d+)(?:条|則| messages?)?]\s*([\s\S]+)$""", RegexOption.IGNORE_CASE)
    private val TITLE_WITH_COUNT = Regex("""^(.+?)\s*[(（](\d+)(?:条新消息|条消息|条未读)?[)）]$""")
    private val MENTION_PREFIX = Regex("""^\[(有人@我|@了我|有人提到了你)]\s*([\s\S]+)$""")

    private val COMMENT_ACTION_PATTERN = Regex(
        """^(?<actor>.+?)\s*(?:评论了你的(?:作品|视频|动态|图文)|回复了你的(?:评论|留言)|在评论中?@了你|在作品中?@了你|提到了你|@了你)(?:[:：\s]+(?<bodyRaw>[\s\S]*))?$"""
    )
    private val COMMENT_TITLES = setOf("评论和@", "收到的评论和@", "评论通知", "新评论", "@我的", "回复我的")

    private val LIKE_COLLECT_ACTION_PATTERN = Regex(
        """^(?<actor>.+?)\s*(?:等\s*\d+\s*人)?(?:赞了你的(?:作品|视频|评论|动态|图文)|收藏了你的(?:作品|视频)|推荐了你的(?:作品|视频)|转发了你的(?:作品|视频)|点赞了你的(?:作品|评论))(?:[:：\s]*(?<bodyRaw>[\s\S]*))?$"""
    )
    private val LIKE_COLLECT_TITLES = setOf("赞和收藏", "收到的赞", "点赞通知", "收藏通知", "赞与收藏")

    private val FOLLOW_ACTION_PATTERN = Regex(
        """^(?<actor>.+?)\s*(?:等\s*\d+\s*人)?(?:开始)?关注了你(?:啦|！|!)?(?:[:：\s]*(?<bodyRaw>[\s\S]*))?$"""
    )
    private val FOLLOW_TITLES = setOf("新增粉丝", "新增关注", "新的粉丝", "新粉丝", "关注通知")

    private val PUSH_TITLES = setOf(
        "热门推荐", "猜你喜欢", "精彩推荐", "精选视频", "每日精选", "为你推荐", "热点推荐",
        "抖音商城", "抖音小店", "活动通知", "官方通知", "系统通知", "好友推荐",
        "直播提醒", "开播提醒", "热门活动", "抖音官方", "发现好物", "金币提醒",
    )
    private val PUSH_CONTENT_KEYWORDS = listOf(
        "正在直播", "开播啦", "开播了", "发布了新作品", "更新了作品", "为你推荐",
        "猜你喜欢", "你可能感兴趣", "限时优惠", "立即领取", "专属优惠券", "点击观看",
        "热门视频", "领红包", "金币", "签到领", "福利来袭",
    )
    private val PUSH_CHANNEL_HINTS = listOf(
        "recommend", "marketing", "promo", "advert", "ad_", "_ad",
        "live", "hot", "discover", "feed", "mall", "shop", "activity", "system",
    )
    private val CHAT_CHANNEL_HINTS = listOf(
        "im", "chat", "dm", "direct", "private", "group", "msg", "message",
    )
    private val INTERACTION_CHANNEL_HINTS = listOf(
        "comment", "like", "collect", "follow", "mention", "interact", "at_me", "digg",
    )

    private val SENDER_COLON_SPACE = Regex("""^([^:：\n]{1,40})(?::\s+|：\s*)([\s\S]+)$""")
    private val UNREAD_DM_PREFIX = Regex("""^(\d+)\s*条未读私信(?:[:：]\s*|\s+)([\s\S]+)$""")
    private val UNREAD_MSG_PREFIX = Regex("""^(\d+)\s*条未读消息(?:[:：]\s*|\s+)([\s\S]+)$""")
    private val DIRECT_ACTION_PREFIX = Regex("""^(?:私信了你|给你发了私信|发来私信)(?:[:：]\s*|\s+)([\s\S]+)$""")
    private val DM_SENT_PHRASE = Regex(
        """^(.+?)\s*(?:给你发了一条(?:私信|消息)|发来一条(?:私信|消息)|私信了你|分享了一个(?:视频|作品|合集)给你|向你发起了聊天)(?:[:：]\s*([\s\S]+))?$"""
    )

    fun parse(
        title: String?,
        content: String?,
        ticker: String? = null,
        sourceChannelId: String? = null,
        isGroupConversationHint: Boolean = false,
        conversationTitleHint: String? = null,
    ): ParsedDouyinNotification? {
        val rawTitle = title?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val rawContent = content?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val cleanTicker = ticker?.trim()?.takeIf { it.isNotEmpty() }
        val channelLower = sourceChannelId?.lowercase().orEmpty()

        HIDDEN_TEXT.matchEntire(rawContent)?.let { m ->
            val count = (m.groupValues[1].ifEmpty { m.groupValues[2].ifEmpty { m.groupValues[3] } })
                .toIntOrNull()?.coerceAtLeast(1) ?: 1
            if (rawTitle in GENERIC_TITLES || rawTitle == "抖音消息") {
                return ParsedDouyinNotification.HiddenMessage(unreadCount = count)
            }
        }

        var body = rawContent
        var unreadCount = 1
        var explicitCount = false
        var explicitDirectMessage = false
        LEADING_COUNTER.matchEntire(body)?.let { m ->
            val count = m.groupValues[1].toIntOrNull() ?: 1
            if (count >= 2) {
                unreadCount = count
                explicitCount = true
                body = m.groupValues[2].trim()
            }
        }
        UNREAD_DM_PREFIX.matchEntire(body)?.let { m ->
            val count = m.groupValues[1].toIntOrNull() ?: 1
            if (count >= 1) {
                unreadCount = count
                explicitCount = count >= 2
                explicitDirectMessage = true
                body = m.groupValues[2].trim()
            }
        }
        UNREAD_MSG_PREFIX.matchEntire(body)?.let { m ->
            val count = m.groupValues[1].toIntOrNull() ?: 1
            if (count >= 1) {
                unreadCount = count
                explicitCount = count >= 2
                body = m.groupValues[2].trim()
            }
        }
        DIRECT_ACTION_PREFIX.matchEntire(body)?.let { m ->
            explicitDirectMessage = true
            body = m.groupValues[1].trim()
        }

        var cleanTitle = rawTitle
        TITLE_WITH_COUNT.matchEntire(cleanTitle)?.let { m ->
            val count = m.groupValues[2].toIntOrNull() ?: 1
            cleanTitle = m.groupValues[1].trim()
            if (!explicitCount && count >= 2) {
                unreadCount = count
                explicitCount = true
            }
        }

        if (!explicitDirectMessage) {
            parseInteraction(cleanTitle, body, channelLower, unreadCount)?.let { return it }

            if (isPushNotification(cleanTitle, body, channelLower)) {
                return ParsedDouyinNotification.PushNotification(
                    title = if (cleanTitle in GENERIC_TITLES) "抖音推荐" else cleanTitle,
                    content = body,
                )
            }
        }

        var mentionedMe = false
        MENTION_PREFIX.matchEntire(body)?.let { m ->
            mentionedMe = true
            body = m.groupValues[2].trim()
        }

        val resolvedGroupTitle = conversationTitleHint?.trim()?.takeIf { it.isNotEmpty() } ?: cleanTitle
        val senderSplit = SENDER_COLON_SPACE.matchEntire(body)

        if (isGroupConversationHint && !explicitDirectMessage && resolvedGroupTitle !in GENERIC_TITLES) {
            val sender = senderSplit?.groupValues?.get(1)?.trim() ?: resolvedGroupTitle
            val msg = senderSplit?.groupValues?.get(2)?.trim() ?: body
            return ParsedDouyinNotification.GroupMessage(
                groupName = resolvedGroupTitle,
                sender = sender,
                message = msg,
                unreadCount = unreadCount,
                explicitCount = explicitCount,
                mentionedMe = mentionedMe,
            )
        }

        if (!explicitDirectMessage && cleanTitle !in GENERIC_TITLES && senderSplit != null) {
            val sender = senderSplit.groupValues[1].trim()
            val msg = senderSplit.groupValues[2].trim()
            if (isPlausibleSender(sender) && sender != cleanTitle) {
                return ParsedDouyinNotification.GroupMessage(
                    groupName = cleanTitle,
                    sender = sender,
                    message = msg,
                    unreadCount = unreadCount,
                    explicitCount = explicitCount,
                    mentionedMe = mentionedMe,
                )
            }
        }

        if (cleanTitle in GENERIC_TITLES) {
            DM_SENT_PHRASE.matchEntire(body)?.let { m ->
                val sender = m.groupValues[1].trim()
                val msg = m.groupValues[2].trim().ifEmpty { body }
                if (sender.isNotEmpty()) {
                    return ParsedDouyinNotification.DirectMessage(
                        sender = sender,
                        message = msg,
                        unreadCount = unreadCount,
                        explicitCount = explicitCount,
                    )
                }
            }
            if (senderSplit != null) {
                val sender = senderSplit.groupValues[1].trim()
                val msg = senderSplit.groupValues[2].trim()
                if (isPlausibleSender(sender)) {
                    return ParsedDouyinNotification.DirectMessage(
                        sender = sender,
                        message = msg,
                        unreadCount = unreadCount,
                        explicitCount = explicitCount,
                    )
                }
            }
            if (cleanTicker != null) {
                SENDER_COLON_SPACE.matchEntire(cleanTicker)?.let { m ->
                    val sender = m.groupValues[1].trim()
                    val msg = m.groupValues[2].trim()
                    if (isPlausibleSender(sender) && sender !in GENERIC_TITLES) {
                        return ParsedDouyinNotification.DirectMessage(
                            sender = sender,
                            message = msg,
                            unreadCount = unreadCount,
                            explicitCount = explicitCount,
                        )
                    }
                }
            }
            return ParsedDouyinNotification.PushNotification(
                title = "抖音推荐",
                content = body,
            )
        }

        return ParsedDouyinNotification.DirectMessage(
            sender = cleanTitle,
            message = body,
            unreadCount = unreadCount,
            explicitCount = explicitCount,
        )
    }

    private fun parseInteraction(
        title: String,
        body: String,
        channelLower: String,
        unreadCount: Int,
    ): ParsedDouyinNotification.InteractionMessage? {
        COMMENT_ACTION_PATTERN.matchEntire(body)?.let { m ->
            val actor = m.groups["actor"]?.value?.trim().orEmpty()
                .ifEmpty { title.takeUnless { it in GENERIC_TITLES || it in COMMENT_TITLES } ?: "抖音用户" }
            return ParsedDouyinNotification.InteractionMessage(InteractionKind.COMMENT_AT, actor, body, unreadCount)
        }
        LIKE_COLLECT_ACTION_PATTERN.matchEntire(body)?.let { m ->
            val actor = m.groups["actor"]?.value?.trim().orEmpty()
                .ifEmpty { title.takeUnless { it in GENERIC_TITLES || it in LIKE_COLLECT_TITLES } ?: "抖音用户" }
            return ParsedDouyinNotification.InteractionMessage(InteractionKind.LIKE_COLLECT, actor, body, unreadCount)
        }
        FOLLOW_ACTION_PATTERN.matchEntire(body)?.let { m ->
            val actor = m.groups["actor"]?.value?.trim().orEmpty()
                .ifEmpty { title.takeUnless { it in GENERIC_TITLES || it in FOLLOW_TITLES } ?: "抖音用户" }
            return ParsedDouyinNotification.InteractionMessage(InteractionKind.FOLLOW, actor, body, unreadCount)
        }

        when {
            title in COMMENT_TITLES || (title.contains("评论") && title.contains("@")) -> {
                val (actor, msg) = extractActorOrFallback(body, InteractionKind.COMMENT_AT.defaultTitle)
                return ParsedDouyinNotification.InteractionMessage(InteractionKind.COMMENT_AT, actor, msg, unreadCount)
            }
            title in LIKE_COLLECT_TITLES -> {
                val (actor, msg) = extractActorOrFallback(body, InteractionKind.LIKE_COLLECT.defaultTitle)
                return ParsedDouyinNotification.InteractionMessage(InteractionKind.LIKE_COLLECT, actor, msg, unreadCount)
            }
            title in FOLLOW_TITLES -> {
                val (actor, msg) = extractActorOrFallback(body, InteractionKind.FOLLOW.defaultTitle)
                return ParsedDouyinNotification.InteractionMessage(InteractionKind.FOLLOW, actor, msg, unreadCount)
            }
            INTERACTION_CHANNEL_HINTS.any { channelLower.contains(it) } -> {
                val kind = when {
                    channelLower.contains("follow") -> InteractionKind.FOLLOW
                    channelLower.contains("like") || channelLower.contains("collect") || channelLower.contains("digg") ->
                        InteractionKind.LIKE_COLLECT
                    else -> InteractionKind.COMMENT_AT
                }
                val actor = title.takeUnless { it in GENERIC_TITLES } ?: kind.defaultTitle
                return ParsedDouyinNotification.InteractionMessage(kind, actor, body, unreadCount)
            }
        }
        return null
    }

    private fun extractActorOrFallback(body: String, fallbackActor: String): Pair<String, String> {
        val match = SENDER_COLON_SPACE.matchEntire(body)
        if (match != null) {
            val actor = match.groupValues[1].trim()
            val msg = match.groupValues[2].trim()
            if (isPlausibleSender(actor)) return actor to msg
        }
        return fallbackActor to body
    }

    private fun isPushNotification(title: String, body: String, channelLower: String): Boolean {
        if (title in PUSH_TITLES) return true
        if (PUSH_CONTENT_KEYWORDS.any { body.contains(it) }) return true
        val looksLikePushChannel = PUSH_CHANNEL_HINTS.any { channelLower.contains(it) }
        val looksLikeChatChannel = CHAT_CHANNEL_HINTS.any { channelLower.contains(it) }
        if (looksLikePushChannel && !looksLikeChatChannel) return true
        return false
    }

    private fun isPlausibleSender(candidate: String): Boolean {
        if (candidate.isBlank() || candidate.length > 36) return false
        val lower = candidate.lowercase()
        if (lower == "http" || lower == "https" || lower == "snssdk1128") return false
        if (candidate.all { it.isDigit() }) return false
        return true
    }

    /**
     * DIRECT and GROUP share one chat namespace so group messages that omit a
     * "sender: body" prefix (for example stickers, images, or consecutive pushes)
     * map to the same notification ID, identity binding, and avatar cache entry
     * as normal group messages from the same group.
     */
    fun identityScope(type: ConversationType): String = when (type) {
        ConversationType.DIRECT, ConversationType.GROUP -> "CHAT"
        else -> type.name
    }

    fun chatConversationKey(sourceApp: DouyinSourceApp, title: String): String =
        "${sourceApp.wireName}:chat:$title"

    /**
     * Once a conversation has been identified as GROUP, a subsequent message without
     * a sender prefix parsed as DIRECT keeps the conversation as GROUP rather than
     * demoting it back to a private chat.
     */
    fun mergeConversationType(
        existing: ConversationType,
        incoming: ConversationType,
    ): ConversationType =
        if (existing == ConversationType.GROUP && incoming == ConversationType.DIRECT) {
            ConversationType.GROUP
        } else {
            incoming
        }

    fun conversationNid(key: String): Int {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(key.toByteArray(StandardCharsets.UTF_8))
        val raw = ((digest[0].toInt() and 0x7F) shl 24) or
            ((digest[1].toInt() and 0xFF) shl 16) or
            ((digest[2].toInt() and 0xFF) shl 8) or
            (digest[3].toInt() and 0xFF)
        return (raw % 1_900_000_000).coerceAtLeast(1000)
    }
}
