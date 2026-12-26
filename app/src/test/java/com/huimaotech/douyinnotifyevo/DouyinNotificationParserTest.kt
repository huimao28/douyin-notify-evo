/*
 * SPDX-FileCopyrightText: 2026 huimao28 and Douyin Notify Evolution contributors
 * SPDX-License-Identifier: GPL-3.0-only
 */
package com.huimaotech.douyinnotifyevo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DouyinNotificationParserTest {

    @Test
    fun parsesStandardDirectMessage() {
        val parsed = DouyinNotificationParser.parse(
            title = "小美",
            content = "这个视频太好笑了哈哈",
        )
        assertTrue(parsed is ParsedDouyinNotification.DirectMessage)
        val dm = parsed as ParsedDouyinNotification.DirectMessage
        assertEquals("小美", dm.sender)
        assertEquals("这个视频太好笑了哈哈", dm.message)
    }

    @Test
    fun parsesDirectMessageWithSharePhraseUnderGenericTitle() {
        val parsed = DouyinNotificationParser.parse(
            title = "抖音",
            content = "阿星 分享了一个视频给你",
        )
        assertTrue(parsed is ParsedDouyinNotification.DirectMessage)
        val dm = parsed as ParsedDouyinNotification.DirectMessage
        assertEquals("阿星", dm.sender)
    }

    @Test
    fun parsesGroupMessageWithMentionAndCount() {
        val parsed = DouyinNotificationParser.parse(
            title = "周末约饭群(4条新消息)",
            content = "[有人@我] 林林：晚上七点见",
        )
        assertTrue(parsed is ParsedDouyinNotification.GroupMessage)
        val grp = parsed as ParsedDouyinNotification.GroupMessage
        assertEquals("周末约饭群", grp.groupName)
        assertEquals("林林", grp.sender)
        assertEquals("晚上七点见", grp.message)
        assertEquals(4, grp.unreadCount)
        assertTrue(grp.mentionedMe)
    }

    @Test
    fun parsesCommentLikeAndFollowInteractions() {
        val comment = DouyinNotificationParser.parse(
            title = "抖音",
            content = "摄影师小张 评论了你的作品：运镜太丝滑了",
        ) as ParsedDouyinNotification.InteractionMessage
        assertEquals(InteractionKind.COMMENT_AT, comment.kind)
        assertEquals("摄影师小张", comment.actor)

        val like = DouyinNotificationParser.parse(
            title = "赞和收藏",
            content = "橘猫 等5人赞了你的作品",
        ) as ParsedDouyinNotification.InteractionMessage
        assertEquals(InteractionKind.LIKE_COLLECT, like.kind)
        assertEquals("橘猫", like.actor)

        val follow = DouyinNotificationParser.parse(
            title = "新增粉丝",
            content = "旅行日记 关注了你",
        ) as ParsedDouyinNotification.InteractionMessage
        assertEquals(InteractionKind.FOLLOW, follow.kind)
        assertEquals("旅行日记", follow.actor)
    }

    @Test
    fun parsesLiveAndVideoRecommendationsAsPush() {
        assertTrue(
            DouyinNotificationParser.parse("直播提醒", "某某主播 正在直播中，快来围观")
                is ParsedDouyinNotification.PushNotification
        )
        assertTrue(
            DouyinNotificationParser.parse("抖音", "某某博主 发布了新作品，快来看看")
                is ParsedDouyinNotification.PushNotification
        )
        assertTrue(
            DouyinNotificationParser.parse("热点", "今日热门", sourceChannelId = "dy_recommend_push")
                is ParsedDouyinNotification.PushNotification
        )
    }

    @Test
    fun parsesHiddenPrivacyNotification() {
        val parsed = DouyinNotificationParser.parse("抖音", "你收到了3条新消息")
        assertTrue(parsed is ParsedDouyinNotification.HiddenMessage)
        assertEquals(3, (parsed as ParsedDouyinNotification.HiddenMessage).unreadCount)
    }

    @Test
    fun parsesDirectMessageUnreadAndActionPrefixesWithoutMisclassifyingAsGroup() {
        val unread = DouyinNotificationParser.parse(
            title = "阿淼",
            content = "2条未读私信: [表情]",
        )
        assertTrue(unread is ParsedDouyinNotification.DirectMessage)
        val dmUnread = unread as ParsedDouyinNotification.DirectMessage
        assertEquals("阿淼", dmUnread.sender)
        assertEquals("[表情]", dmUnread.message)
        assertEquals(2, dmUnread.unreadCount)
        assertTrue(dmUnread.explicitCount)

        val action = DouyinNotificationParser.parse(
            title = "阿淼",
            content = "私信了你: [表情]",
        )
        assertTrue(action is ParsedDouyinNotification.DirectMessage)
        val dmAction = action as ParsedDouyinNotification.DirectMessage
        assertEquals("阿淼", dmAction.sender)
        assertEquals("[表情]", dmAction.message)
        assertEquals(1, dmAction.unreadCount)
    }

    @Test
    fun doesNotClassifyDouyinGenericPushChannelMessagesAsPromoPush() {
        val unread = DouyinNotificationParser.parse(
            title = "阿淼",
            content = "2条未读私信: [表情]",
            sourceChannelId = "push",
        )
        assertTrue(unread is ParsedDouyinNotification.DirectMessage)
        val dmUnread = unread as ParsedDouyinNotification.DirectMessage
        assertEquals("阿淼", dmUnread.sender)
        assertEquals("[表情]", dmUnread.message)
        assertEquals(2, dmUnread.unreadCount)
        assertTrue(dmUnread.explicitCount)
        assertEquals("DirectMessage", dmUnread.diagnosticName)

        val action = DouyinNotificationParser.parse(
            title = "阿淼",
            content = "私信了你: [表情]",
            sourceChannelId = "push",
        )
        assertTrue(action is ParsedDouyinNotification.DirectMessage)
        val dmAction = action as ParsedDouyinNotification.DirectMessage
        assertEquals("阿淼", dmAction.sender)
        assertEquals("[表情]", dmAction.message)
        assertEquals(1, dmAction.unreadCount)
        assertEquals(false, dmAction.explicitCount)

        val plainDm = DouyinNotificationParser.parse(
            title = "阿淼",
            content = "你好呀",
            sourceChannelId = "push",
        )
        assertTrue(plainDm is ParsedDouyinNotification.DirectMessage)
        val dmPlain = plainDm as ParsedDouyinNotification.DirectMessage
        assertEquals("阿淼", dmPlain.sender)
        assertEquals("你好呀", dmPlain.message)

        val keywordDm = DouyinNotificationParser.parse(
            title = "阿淼",
            content = "私信了你: 快来领红包",
            sourceChannelId = "push",
        )
        assertTrue(keywordDm is ParsedDouyinNotification.DirectMessage)
        val dmKeyword = keywordDm as ParsedDouyinNotification.DirectMessage
        assertEquals("阿淼", dmKeyword.sender)
        assertEquals("快来领红包", dmKeyword.message)

        val group = DouyinNotificationParser.parse(
            title = "周末群",
            content = "2条未读消息: 林林: 晚上见",
            sourceChannelId = "push",
        )
        assertTrue(group is ParsedDouyinNotification.GroupMessage)
        val grp = group as ParsedDouyinNotification.GroupMessage
        assertEquals("周末群", grp.groupName)
        assertEquals("林林", grp.sender)
        assertEquals("晚上见", grp.message)
        assertEquals(2, grp.unreadCount)
        assertTrue(grp.explicitCount)

        val livePush = DouyinNotificationParser.parse(
            title = "直播提醒",
            content = "某某主播 正在直播",
            sourceChannelId = "push",
        )
        assertTrue(livePush is ParsedDouyinNotification.PushNotification)
        assertEquals("PushNotification", livePush!!.diagnosticName)
    }

    @Test
    fun supportsDouyinMobileAndLitePackages() {
        assertEquals(DouyinSourceApp.DOUYIN, DouyinSourceApp.fromPackage("com.ss.android.ugc.aweme"))
        assertEquals(DouyinSourceApp.DOUYIN_MOBILE, DouyinSourceApp.fromPackage("com.ss.android.ugc.aweme.mobile"))
        assertEquals(DouyinSourceApp.DOUYIN_LITE, DouyinSourceApp.fromPackage("com.ss.android.ugc.aweme.lite"))
        assertNull(DouyinSourceApp.fromPackage("com.other.app"))
    }

    @Test
    fun routesFourChannelsAndExtractsShortcutRoute() {
        assertEquals(DouyinChannelPolicy.CHANNEL_DIRECT, DouyinChannelPolicy.parentChannelFor(ConversationType.DIRECT))
        assertEquals(DouyinChannelPolicy.CHANNEL_GROUP, DouyinChannelPolicy.parentChannelFor(ConversationType.GROUP))
        assertEquals(DouyinChannelPolicy.CHANNEL_INTERACTION, DouyinChannelPolicy.parentChannelFor(ConversationType.INTERACTION))
        assertEquals(DouyinChannelPolicy.CHANNEL_PUSH, DouyinChannelPolicy.parentChannelFor(ConversationType.PUSH))

        val route = ShortcutTargetCore.extractRoute(
            rawExtras = mapOf("sec_uid" to "MS4wLjAB_test"),
            dataUri = "snssdk1128://chat/detail",
        )
        assertNotNull(route)
        assertEquals("sec_uid=MS4wLjAB_test", route!!.routeKey)
        assertNotEquals(
            DouyinNotificationParser.conversationNid("dy:dm:a"),
            DouyinNotificationParser.conversationNid("dy:dm:b"),
        )
    }

    @Test
    fun unifiesDirectAndGroupChatIdentityAndKeepsGroupSticky() {
        val groupMsg = DouyinNotificationParser.parse(
            title = "ORFC拉力赛事群",
            content = "Archetype: 为什么我的 Steam 搜不出游戏?",
        ) as ParsedDouyinNotification.GroupMessage
        val bareMsg = DouyinNotificationParser.parse(
            title = "ORFC拉力赛事群",
            content = "谢谢啦",
        ) as ParsedDouyinNotification.DirectMessage

        val groupKey = DouyinNotificationParser.chatConversationKey(DouyinSourceApp.DOUYIN, groupMsg.groupName)
        val bareKey = DouyinNotificationParser.chatConversationKey(DouyinSourceApp.DOUYIN, bareMsg.sender)
        assertEquals(groupKey, bareKey)
        assertEquals(
            DouyinNotificationParser.conversationNid(groupKey),
            DouyinNotificationParser.conversationNid(bareKey),
        )
        assertEquals(
            DouyinNotificationParser.identityScope(ConversationType.DIRECT),
            DouyinNotificationParser.identityScope(ConversationType.GROUP),
        )
        assertNotEquals(
            DouyinNotificationParser.identityScope(ConversationType.GROUP),
            DouyinNotificationParser.identityScope(ConversationType.INTERACTION),
        )
        assertEquals(
            ConversationType.GROUP,
            DouyinNotificationParser.mergeConversationType(ConversationType.GROUP, ConversationType.DIRECT),
        )
        assertEquals(
            ConversationType.GROUP,
            DouyinNotificationParser.mergeConversationType(ConversationType.DIRECT, ConversationType.GROUP),
        )
        assertEquals(
            ConversationType.DIRECT,
            DouyinNotificationParser.mergeConversationType(ConversationType.UNKNOWN, ConversationType.DIRECT),
        )
    }
}
