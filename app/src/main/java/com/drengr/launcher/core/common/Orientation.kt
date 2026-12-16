package com.drengr.launcher.core.common

import android.app.Activity
import android.content.pm.ActivityInfo
import com.drengr.launcher.core.designsystem.LauncherLayout

/** Only tablet-sized screens (including unfolded foldables) rotate; phones stay in portrait. */
fun orientationFor(smallestWidthDp: Int): Int =
    if (smallestWidthDp >= LauncherLayout.MEDIUM_WIDTH) ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

/**
 * Call when the activity is created and when its configuration changes. The manifest already
 * starts activities in portrait, so phones held sideways never show a landscape frame first.
 */
fun Activity.applyOrientationPolicy() {
    val wanted = orientationFor(resources.configuration.smallestScreenWidthDp)
    if (requestedOrientation != wanted) requestedOrientation = wanted
}
