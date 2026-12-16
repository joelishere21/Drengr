package com.drengr.launcher.core.common

import android.content.pm.ActivityInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class OrientationTest {
    @Test fun phonesStayPortrait() {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, orientationFor(360))
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, orientationFor(599))
    }

    @Test fun tabletsRotate() = assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, orientationFor(600))
}
