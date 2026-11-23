package app.tslink.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLayoutTest {
    @Test fun findsReactNativeInAnApk() {
        assertTrue(AppLayout.isReactNative(listOf("classes.dex", "lib/arm64-v8a/libreactnative.so")))
        assertTrue(AppLayout.isReactNative(listOf("lib/armeabi-v7a/libreactnativejni.so")))
        assertTrue(AppLayout.isReactNative(listOf("assets/index.android.bundle")))
    }

    @Test fun otherAppsAreNot() {
        assertFalse(AppLayout.isReactNative(listOf("classes.dex", "lib/arm64-v8a/libflutter.so", "lib/arm64-v8a/libapp.so")))
        assertFalse(AppLayout.isReactNative(listOf("assets/notes/libreactnative.so.txt", "res/index.android.bundle.png")))
        assertFalse(AppLayout.isReactNative(emptyList()))
    }

    @Test fun modeDecides() {
        assertTrue(AppLayout.wantsPhone(LayoutMode.AUTO, reactNative = true))
        assertFalse(AppLayout.wantsPhone(LayoutMode.AUTO, reactNative = false))
        assertTrue(AppLayout.wantsPhone(LayoutMode.PHONE, reactNative = false))
        assertFalse(AppLayout.wantsPhone(LayoutMode.TABLET, reactNative = true))
    }

    @Test fun overridesFromThePageAreChecked() {
        val m = AppLayout.parseModes(
            listOf("com.iternio.abrpapp" to "tablet", "ua.upg" to "phone", "bad name;" to "phone", "a.b" to "auto", "c.d" to "on"),
        )
        assertEquals(mapOf("com.iternio.abrpapp" to LayoutMode.TABLET, "ua.upg" to LayoutMode.PHONE), m)
    }

    @Test fun overridesAreCapped() {
        val many = (0 until 500).map { "com.app.a$it" to "phone" }
        assertEquals(AppLayout.MAX_OVERRIDES, AppLayout.parseModes(many).size)
    }

    @Test fun detectionIsCachedPerVersion() {
        var version = 1L
        var reads = 0
        val rn = ReactNativeCache { _ -> version to { reads++; listOf("lib/arm64-v8a/libreactnative.so") } }
        assertTrue(rn.isReactNative("a.b"))
        assertTrue(rn.isReactNative("a.b"))
        assertEquals(1, reads)
        version = 2
        assertTrue(rn.isReactNative("a.b"))
        assertEquals(2, reads)
    }

    @Test fun anUnreadableAppIsNotReactNative() {
        assertFalse(ReactNativeCache { _ -> null }.isReactNative("a.b"))
    }
}
