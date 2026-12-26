package com.huimaotech.douyinnotifyevo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ShortcutTargetCoreTest {
    private val usable = ShortcutTargetCore.LauncherAccess(
        exported = true,
        activityEnabled = true,
        applicationEnabled = true,
        permission = null,
    )

    private val unexported = usable.copy(exported = false)
    private val permissionGated = usable.copy(permission = "com.ss.android.ugc.aweme.PRIVATE")

    @Test
    fun selectResolvedActivityPrefersDedicatedDeepLinkHandlerOverSplash() {
        val pkg = DouyinSourceApp.DOUYIN_MOBILE.packageName
        val splash = DouyinSourceApp.DOUYIN_MOBILE.defaultLauncherClass
        val deepLink = "com.ss.android.ugc.aweme.deeplink.DeepLinkActivityV2"

        val selected = ShortcutTargetCore.selectResolvedActivity(
            candidates = listOf(
                ShortcutTargetCore.ResolvedActivityCandidate(pkg, splash, usable),
                ShortcutTargetCore.ResolvedActivityCandidate(pkg, "com.ss.android.ugc.aweme.PrivateHandler", unexported),
                ShortcutTargetCore.ResolvedActivityCandidate(pkg, deepLink, usable),
            ),
            expectedPackage = pkg,
            launcherClassName = splash,
        )

        assertNotNull(selected)
        assertEquals(deepLink, selected?.className)
    }

    @Test
    fun selectResolvedActivityRejectsForeignAndUnusableActivities() {
        val pkg = DouyinSourceApp.DOUYIN_MOBILE.packageName
        val selected = ShortcutTargetCore.selectResolvedActivity(
            candidates = listOf(
                ShortcutTargetCore.ResolvedActivityCandidate("com.other.app", "com.other.DeepLink", usable),
                ShortcutTargetCore.ResolvedActivityCandidate(pkg, "com.ss.Private", unexported),
                ShortcutTargetCore.ResolvedActivityCandidate(pkg, "com.ss.Perm", permissionGated),
            ),
            expectedPackage = pkg,
            launcherClassName = DouyinSourceApp.DOUYIN_MOBILE.defaultLauncherClass,
        )
        assertNull(selected)
    }

    @Test
    fun extractRouteCanonicalizesDeepLinkRouteKeyWhileKeepingFullDataUri() {
        val uriA = "snssdk2329://im/chat?conversation_id=0:1:98765&msg_id=10001&gd_label=push"
        val uriB = "snssdk2329://im/chat?conversation_id=0:1:98765&msg_id=10002&gd_label=push"

        val routeA = ShortcutTargetCore.extractRoute(
            rawExtras = mapOf("from_notification" to true, "msg_id" to 10001L),
            sourcePackage = DouyinSourceApp.DOUYIN_MOBILE.packageName,
            targetClass = "com.ss.android.ugc.aweme.deeplink.DeepLinkActivityV2",
            action = "android.intent.action.VIEW",
            dataUri = uriA,
        )
        val routeB = ShortcutTargetCore.extractRoute(
            rawExtras = mapOf("from_notification" to true, "msg_id" to 10002L),
            sourcePackage = DouyinSourceApp.DOUYIN_MOBILE.packageName,
            targetClass = "com.ss.android.ugc.aweme.deeplink.DeepLinkActivityV2",
            action = "android.intent.action.VIEW",
            dataUri = uriB,
        )

        assertNotNull(routeA)
        assertNotNull(routeB)
        assertEquals(routeA?.routeKey, routeB?.routeKey)
        assertEquals("snssdk2329://im/chat?conversation_id=0:1:98765", routeA?.routeKey)
        assertEquals(uriA, routeA?.dataUri)
        assertEquals(uriB, routeB?.dataUri)
    }

    @Test
    fun restorableRouteRejectsLegacyV1AndAcceptsV2() {
        val legacy = ShortcutTargetCore.OwnShortcut(
            id = "conv_abc",
            componentPackage = DouyinSourceApp.DOUYIN_MOBILE.packageName,
            componentClass = DouyinSourceApp.DOUYIN_MOBILE.defaultLauncherClass,
            action = "android.intent.action.VIEW",
            dataUri = "snssdk2329://im/chat?conversation_id=0:1:98765",
            extras = mapOf(ShortcutTargetCore.EXTRA_ROUTE_VERSION to 1),
        )
        assertNull(ShortcutTargetCore.restorableRoute("conv_abc", listOf(legacy)))

        val upgraded = legacy.copy(
            componentClass = "com.ss.android.ugc.aweme.deeplink.DeepLinkActivityV2",
            extras = mapOf(ShortcutTargetCore.EXTRA_ROUTE_VERSION to ShortcutTargetCore.ROUTE_VERSION),
        )
        val restored = ShortcutTargetCore.restorableRoute("conv_abc", listOf(upgraded))
        assertNotNull(restored)
        assertEquals("com.ss.android.ugc.aweme.deeplink.DeepLinkActivityV2", restored?.targetClass)
    }
}
