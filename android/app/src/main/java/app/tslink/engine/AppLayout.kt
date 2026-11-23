package app.tslink.engine

import android.content.pm.PackageManager
import java.util.zip.ZipFile

enum class LayoutMode { AUTO, PHONE, TABLET }

/**
 * Which density an app needs on the car display. React Native apps size
 * themselves with the phone's density whatever display they are on: at the
 * car's they fill part of the area or cut off their text, so they get the
 * phone's. (docs/superpowers/specs/2026-11-23-app-layout-density-design.md)
 */
object AppLayout {
    const val MAX_OVERRIDES = 64
    private val VALID_PKG = Regex("^[A-Za-z0-9_.]{1,128}$")
    private val NATIVE_LIB = Regex("^lib/[^/]+/libreactnative(jni)?\\.so$")
    private const val JS_BUNDLE = "assets/index.android.bundle"
    private val PERMISSION_DIALOGS = setOf("com.google.android.permissioncontroller", "com.android.permissioncontroller")
    /** Per APK: more than any real app has. */
    private const val MAX_ENTRIES = 200_000

    /** From the file names in an app's APKs. */
    fun isReactNative(entries: Iterable<String>) = entries.any { it == JS_BUNDLE || NATIVE_LIB.matches(it) }

    fun wantsPhone(mode: LayoutMode, reactNative: Boolean) = when (mode) {
        LayoutMode.PHONE -> true
        LayoutMode.TABLET -> false
        LayoutMode.AUTO -> reactNative
    }

    /**
     * The apps that decide the density: a permission dialog first (at phone
     * density its buttons don't fit the car display's height), then one just
     * launched (it isn't visible yet while it starts), else what is visible.
     */
    fun frontPackages(visible: List<String>, launching: String?, launchAgeMs: Long, graceMs: Long): List<String> {
        visible.firstOrNull(::isPermissionDialog)?.let { return listOf(it) }
        return if (launching != null && launchAgeMs < graceMs) listOf(launching) else visible
    }

    fun isPermissionDialog(pkg: String) = pkg in PERMISSION_DIALOGS

    /** What a task counts as: its base app, unless a permission dialog is on top of it. */
    fun taskPackage(base: String?, top: String?): String? = top?.takeIf(::isPermissionDialog) ?: base

    /**
     * Phone layout if any front app wants it (a dialog from another app over it
     * mustn't reconfigure it), null to leave the display as it is: nothing in
     * front, or an app still being read.
     */
    fun anyWantsPhone(front: List<String>, wants: (String) -> Boolean?): Boolean? {
        var unknown = front.isEmpty()
        for (pkg in front) when (wants(pkg)) {
            true -> return true
            null -> unknown = true
            false -> Unit
        }
        return if (unknown) null else false
    }

    /** The page's per-app overrides: valid ones only, capped. */
    fun parseModes(entries: Iterable<Pair<String, String>>): Map<String, LayoutMode> {
        val out = LinkedHashMap<String, LayoutMode>()
        for ((pkg, mode) in entries) {
            if (out.size == MAX_OVERRIDES) break
            if (!VALID_PKG.matches(pkg)) continue
            out[pkg] = when (mode) {
                "phone" -> LayoutMode.PHONE
                "tablet" -> LayoutMode.TABLET
                else -> continue
            }
        }
        return out
    }

    /** An installed app's version and a reader for the file names in its APKs; null if unreadable. */
    fun installed(pkg: String): Pair<Long, () -> List<String>>? = try {
        val info = Shell.context.packageManager.getPackageInfo(pkg, 0)
        val app = info.applicationInfo
        val paths = listOfNotNull(app?.sourceDir) + app?.splitSourceDirs.orEmpty()
        info.lastUpdateTime to {
            paths.flatMap { path -> ZipFile(path).use { zip -> zip.entries().asSequence().take(MAX_ENTRIES).map { it.name }.toList() } }
        }
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }
}

/** React Native detection, read once per app version (listing an APK takes a few ms). */
class ReactNativeCache(private val read: (String) -> Pair<Long, () -> List<String>>?) {
    private val known = HashMap<String, Pair<Long, Boolean>>()

    fun isReactNative(pkg: String): Boolean {
        val (version, entries) = try {
            read(pkg)
        } catch (_: Exception) {
            null
        } ?: return false
        known[pkg]?.takeIf { it.first == version }?.let { return it.second }
        // Any failure on a broken APK (also out of memory): not React Native, and not read again.
        val found = try {
            AppLayout.isReactNative(entries())
        } catch (_: Throwable) {
            false
        }
        known[pkg] = version to found
        return found
    }
}
