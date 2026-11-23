package app.tslink.engine

import kotlin.math.ceil

/** How much fits on the car display for an app (hold menu): the short side in dp. */
enum class AppSize(val shortDp: Int) { NORMAL(600), COMPACT(640) }

/**
 * The car display's logical size. It always has the phone's density: some apps
 * (React Native) size themselves with it whatever display they are on. For a
 * tablet layout it then needs more logical pixels than the stream has, and
 * Android scales them down. 600 dp is the narrowest side at which Android
 * treats it as a tablet and lets portrait-locked apps fill it.
 * (docs/superpowers/specs/2026-11-23-app-layout-density-design.md)
 */
object CarSize {
    const val MAX_OVERRIDES = 64
    private val VALID_PKG = Regex("^[A-Za-z0-9_.]{1,128}$")

    /** Logical (w, h) for a [w]x[h] stream: even, same shape, never smaller than the stream. */
    fun logical(w: Int, h: Int, phoneDpi: Int, size: AppSize): Pair<Int, Int> {
        val short = minOf(w, h)
        val needed = ceil(size.shortDp * phoneDpi / 160.0).toInt()
        if (needed <= short) return w to h
        fun up(side: Int) = if (side == short) evenUp(needed.toDouble()) else evenUp(side * needed.toDouble() / short)
        return up(w) to up(h)
    }

    private fun evenUp(v: Double) = ceil(v / 2).toInt() * 2

    /** A coordinate on the stream as a coordinate on the display. */
    fun toLogical(v: Float, stream: Int, logical: Int) = v * logical / stream

    /**
     * The apps that decide the size: one just launched (it isn't visible yet
     * while it starts), else what is visible.
     */
    fun frontPackages(visible: List<String>, launching: String?, launchAgeMs: Long, graceMs: Long): List<String> =
        if (launching != null && launchAgeMs < graceMs) listOf(launching) else visible

    /** Compact if any front app asks for it (a dialog over it mustn't resize it); null: nothing in front. */
    fun sizeFor(front: List<String>, overrides: Map<String, AppSize>): AppSize? = when {
        front.isEmpty() -> null
        front.any { overrides[it] == AppSize.COMPACT } -> AppSize.COMPACT
        else -> AppSize.NORMAL
    }

    /** The page's per-app overrides: valid ones only, capped. */
    fun parseSizes(entries: Iterable<Pair<String, String>>): Map<String, AppSize> {
        val out = LinkedHashMap<String, AppSize>()
        for ((pkg, size) in entries) {
            if (out.size == MAX_OVERRIDES) break
            if (VALID_PKG.matches(pkg) && size == "compact") out[pkg] = AppSize.COMPACT
        }
        return out
    }
}
