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

    @Test fun aStartingAppCountsOverWhatIsStillVisible() {
        assertEquals(listOf("b"), AppLayout.frontPackages(listOf("a"), "b", 1000, 5000))
        assertEquals(listOf("a"), AppLayout.frontPackages(listOf("a"), "b", 5000, 5000))
        assertEquals(listOf("b"), AppLayout.frontPackages(emptyList(), "b", 1000, 5000))
        assertEquals(listOf("a", "c"), AppLayout.frontPackages(listOf("a", "c"), null, 0, 5000))
        assertEquals(emptyList<String>(), AppLayout.frontPackages(emptyList(), null, 0, 5000))
    }

    @Test fun aDialogOverAPhoneLayoutAppKeepsIt() {
        val rn = setOf("rn.app")
        assertEquals(true, AppLayout.anyWantsPhone(listOf("dialog.app", "rn.app")) { it in rn })
        assertEquals(false, AppLayout.anyWantsPhone(listOf("dialog.app")) { it in rn })
        assertEquals("nothing in front: leave it", null, AppLayout.anyWantsPhone(emptyList()) { it in rn })
        assertEquals("still being read: leave it", null, AppLayout.anyWantsPhone(listOf("slow.app")) { null })
        assertEquals("one known is enough", true, AppLayout.anyWantsPhone(listOf("slow.app", "rn.app")) { if (it == "rn.app") true else null })
    }

    @Test fun aBrokenApkCountsAsNotReactNativeOnce() {
        var reads = 0
        val rn = ReactNativeCache { _ -> 1L to { reads++; throw IllegalArgumentException("bad zip name") } }
        assertFalse(rn.isReactNative("a.b"))
        assertFalse(rn.isReactNative("a.b"))
        assertEquals(1, reads)
    }

    @Test fun aFailedLookupCountsAsNot() {
        assertFalse(ReactNativeCache { _ -> throw SecurityException("no") }.isReactNative("a.b"))
    }

    @Test fun aPermissionDialogGetsTheRoomyLayout() {
        val dialog = "com.google.android.permissioncontroller"
        assertTrue(AppLayout.isPermissionDialog(dialog))
        assertTrue(AppLayout.isPermissionDialog("com.android.permissioncontroller"))
        assertFalse(AppLayout.isPermissionDialog("com.iternio.abrpapp"))
        // Over the app that asked, and even while that app is still "launching".
        assertEquals(listOf(dialog), AppLayout.frontPackages(listOf("rn.app", dialog), "rn.app", 1000, 5000))
        assertEquals(listOf(dialog), AppLayout.frontPackages(listOf(dialog), null, 0, 5000))
    }

    @Test fun theDialogInsideAnAppsTaskCounts() {
        val dialog = "com.google.android.permissioncontroller"
        assertEquals(dialog, AppLayout.taskPackage(base = "rn.app", top = dialog))
        assertEquals("rn.app", AppLayout.taskPackage(base = "rn.app", top = "other.app"))
        assertEquals("rn.app", AppLayout.taskPackage(base = "rn.app", top = null))
        assertEquals(dialog, AppLayout.taskPackage(base = null, top = dialog))
        assertEquals(null, AppLayout.taskPackage(base = null, top = "other.app"))
    }
}
