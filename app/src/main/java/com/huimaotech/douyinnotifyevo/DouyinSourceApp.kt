/*
 * SPDX-FileCopyrightText: 2026 huimao28 and Douyin Notify Evolution contributors
 * SPDX-License-Identifier: GPL-3.0-only
 */
package com.huimaotech.douyinnotifyevo

/** Supported Douyin (抖音 / 抖音 Play 版 / 抖音极速版) source packages. */
enum class DouyinSourceApp(
    val packageName: String,
    val displayName: String,
    val wireName: String,
    val defaultLauncherClass: String,
) {
    DOUYIN(
        packageName = "com.ss.android.ugc.aweme",
        displayName = "抖音",
        wireName = "dy",
        defaultLauncherClass = "com.ss.android.ugc.aweme.splash.SplashActivity",
    ),
    DOUYIN_MOBILE(
        packageName = "com.ss.android.ugc.aweme.mobile",
        displayName = "抖音",
        wireName = "dymobile",
        defaultLauncherClass = "com.ss.android.ugc.aweme.splash.SplashActivity",
    ),
    DOUYIN_LITE(
        packageName = "com.ss.android.ugc.aweme.lite",
        displayName = "抖音极速版",
        wireName = "dylite",
        defaultLauncherClass = "com.ss.android.ugc.aweme.splash.SplashActivity",
    );

    companion object {
        const val SHORT_CODE = "dy"
        const val PACKAGE_NAME = "com.ss.android.ugc.aweme"
        const val DISPLAY_NAME = "抖音"

        fun fromPackage(packageName: String?): DouyinSourceApp? =
            entries.firstOrNull { it.packageName == packageName }
    }
}
