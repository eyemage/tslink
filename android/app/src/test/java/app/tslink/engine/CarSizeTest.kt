package app.tslink.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CarSizeTest {
    @Test fun normalIsTabletWidthAtThePhonesDensity() {
        // The car's 1072x918 pane on a 360 dpi phone: 600 dp on the short side.
        assertEquals(1578 to 1350, CarSize.logical(1072, 918, 360, AppSize.NORMAL))
    }

    @Test fun compactHasMoreRoom() {
        assertEquals(1682 to 1440, CarSize.logical(1072, 918, 360, AppSize.COMPACT))
    }

    @Test fun portraitPanesScaleTheSame() {
        assertEquals(1350 to 1578, CarSize.logical(918, 1072, 360, AppSize.NORMAL))
    }

    @Test fun aPaneAlreadyBigEnoughIsNotShrunk() {
        assertEquals(1680 to 1370, CarSize.logical(1680, 1370, 360, AppSize.NORMAL))
    }

    @Test fun otherPhoneDensities() {
        assertEquals(1402 to 1200, CarSize.logical(1072, 918, 320, AppSize.NORMAL))
        assertEquals(2102 to 1800, CarSize.logical(1072, 918, 480, AppSize.NORMAL))
    }

    @Test fun touchFollowsTheLogicalSize() {
        assertEquals(789f, CarSize.toLogical(536f, 1072, 1578), 0.01f)
        assertEquals(0f, CarSize.toLogical(0f, 1072, 1578), 0.01f)
        assertEquals("the last pixel, not past it", 1349f, CarSize.toLogical(918f, 918, 1350), 0.01f)
        assertEquals(0f, CarSize.toLogical(-5f, 1072, 1578), 0.01f)
        assertEquals(1577f, CarSize.toLogical(1e39f, 1072, 1578), 0.01f)
        assertEquals(0f, CarSize.toLogical(Float.NaN, 1072, 1578), 0.01f)
    }

    @Test fun overridesFromThePageAreChecked() {
        val m = CarSize.parseSizes(listOf("ua.upg" to "compact", "bad name;" to "compact", "a.b" to "normal", "c.d" to "phone"))
        assertEquals(mapOf("ua.upg" to AppSize.COMPACT), m)
    }

    @Test fun overridesAreCapped() {
        assertEquals(CarSize.MAX_OVERRIDES, CarSize.parseSizes((0 until 500).map { "com.app.a$it" to "compact" }).size)
    }

    @Test fun aStartingAppCountsOverWhatIsStillVisible() {
        assertEquals(listOf("b"), CarSize.frontPackages(listOf("a"), "b", 1000, 5000))
        assertEquals(listOf("a"), CarSize.frontPackages(listOf("a"), "b", 5000, 5000))
        assertEquals(listOf("b"), CarSize.frontPackages(emptyList(), "b", 1000, 5000))
        assertEquals(listOf("a", "c"), CarSize.frontPackages(listOf("a", "c"), null, 0, 5000))
    }

    @Test fun sizeOfWhatIsInFront() {
        val compact = mapOf("c.app" to AppSize.COMPACT)
        assertEquals(AppSize.NORMAL, CarSize.sizeFor(listOf("n.app"), compact))
        assertEquals(AppSize.COMPACT, CarSize.sizeFor(listOf("c.app"), compact))
        assertEquals("a dialog over it doesn't resize it", AppSize.COMPACT, CarSize.sizeFor(listOf("dialog.app", "c.app"), compact))
        assertNull("nothing in front: leave it", CarSize.sizeFor(emptyList(), compact))
    }

    @Test fun smallPanesStayWithinWhatAndroidAccepts() {
        // Android clamps a forced size to 3x the display's longest side.
        assertEquals(1200 to 1200, CarSize.logical(400, 400, 360, AppSize.NORMAL))
        assertEquals(960 to 720, CarSize.logical(320, 240, 360, AppSize.NORMAL))
    }

    @Test fun veryWidePanesAreCappedKeepingTheirShape() {
        assertEquals(4096 to 818, CarSize.logical(2000, 400, 360, AppSize.NORMAL))
    }

    @Test fun sizeChangesAreSpacedOut() {
        assertEquals(true, CarSize.mayChange(lastChange = null, now = 5))
        assertEquals(false, CarSize.mayChange(lastChange = 1000, now = 1000 + CarSize.MIN_CHANGE_MS - 1))
        assertEquals(true, CarSize.mayChange(lastChange = 1000, now = 1000 + CarSize.MIN_CHANGE_MS))
    }
}
