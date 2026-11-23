package app.tslink.engine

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

    /** From the file names in an app's APKs. */
    fun isReactNative(entries: Iterable<String>) = entries.any { it == JS_BUNDLE || NATIVE_LIB.matches(it) }

    fun wantsPhone(mode: LayoutMode, reactNative: Boolean) = when (mode) {
        LayoutMode.PHONE -> true
        LayoutMode.TABLET -> false
        LayoutMode.AUTO -> reactNative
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
            paths.flatMap { path -> ZipFile(path).use { zip -> zip.entries().asSequence().map { it.name }.toList() } }
        }
    } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
        null
    }
}

/** React Native detection, read once per app version (listing an APK takes a few ms). */
class ReactNativeCache(private val read: (String) -> Pair<Long, () -> List<String>>?) {
    private val known = HashMap<String, Pair<Long, Boolean>>()

    fun isReactNative(pkg: String): Boolean {
        val (version, entries) = read(pkg) ?: return false
        known[pkg]?.takeIf { it.first == version }?.let { return it.second }
        val found = try {
            AppLayout.isReactNative(entries())
        } catch (_: java.io.IOException) {
            false
        }
        known[pkg] = version to found
        return found
    }
}
