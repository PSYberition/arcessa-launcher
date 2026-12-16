package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The scroll-wheel grid size pickers: a plain Auto stop just before the default number (#98, #100), limits, defaults, saved settings. */
class GridWheelsTest {
    private val env = GridEnv(maxColumns = 6, smallestWidthDp = 360, dockRows = 1, dockRowsAuto = false, dockRowsMax = 3, dockFitPerRow = 5)

    private fun card(surface: GridSurface, settings: GridSettings = GridSettings(), e: GridEnv = env) = GridCards.state(surface, settings, e)

    private fun numbers(stops: List<WheelStop>) = stops.map { if (it.readsAuto) "Auto" else it.number.toString() }

    private fun autoStops(stops: List<WheelStop>) = stops.filter { it.readsAuto }.map { it.number }

    /** The value stop [index] of [axis] on [state] picks. */
    private fun pick(state: GridCardState, axis: WheelAxis, index: Int) =
        GridWheels.valueAt(index, GridWheels.autoNumber(state, axis), GridWheels.max(state, axis))

    private fun index(state: GridCardState, axis: WheelAxis) =
        GridWheels.indexOf(GridWheels.value(state, axis), GridWheels.autoNumber(state, axis), GridWheels.max(state, axis))

    // ---- Stops ----

    @Test fun eachWheelRunsFromOneToTheScreensMostWithASeparateAutoStop() {
        val home = card(GridSurface.Home)
        assertEquals(listOf("1", "2", "3", "Auto", "4", "5", "6"), numbers(GridWheels.stops(home, WheelAxis.Columns)))
        assertEquals(listOf("1", "2", "3", "4", "Auto", "5") + (6..GridSize.MAX_HOME_ROWS).map { it.toString() }, numbers(GridWheels.stops(home, WheelAxis.Rows)))
        assertEquals(listOf("Auto", "1", "2", "3"), numbers(GridWheels.stops(card(GridSurface.Dock), WheelAxis.Rows)))
        // A card list has no rows wheel.
        assertTrue(GridWheels.stops(card(GridSurface.Drawer), WheelAxis.Rows).isEmpty())
        assertEquals(listOf("1", "Auto", "2", "3", "4", "5", "6"), numbers(GridWheels.stops(card(GridSurface.Drawer), WheelAxis.Columns)))
    }

    // ---- Auto on the default stop ----

    @Test fun autoIsItsOwnStopJustBeforeTheDefaultNumberOnEachWheel() {
        val home = card(GridSurface.Home)
        assertEquals(listOf(4), autoStops(GridWheels.stops(home, WheelAxis.Columns)))
        assertEquals(listOf(5), autoStops(GridWheels.stops(home, WheelAxis.Rows)))
        assertEquals("Auto", GridWheels.label(GridWheels.defaultStop(home, WheelAxis.Columns)!!))
        assertEquals("Auto", GridWheels.label(GridWheels.defaultStop(home, WheelAxis.Rows)!!))
        assertEquals("3", GridWheels.label(WheelStop(3)))
        // The default number is still on the wheel as itself, right after Auto.
        assertEquals("5", numbers(GridWheels.stops(home, WheelAxis.Rows))[5])
        val bigHome = card(GridSurface.Home, GridSettings(), env.copy(smallestWidthDp = 900, maxColumns = 10))
        assertEquals(listOf(8), autoStops(GridWheels.stops(bigHome, WheelAxis.Columns)))
        assertEquals(listOf(6), autoStops(GridWheels.stops(bigHome, WheelAxis.Rows)))
        // The out-of-box dock: Auto columns (what fits a row, 5 here) and one row.
        val dock = card(GridSurface.Dock)
        assertEquals(5, GridWheels.autoNumber(dock, WheelAxis.Columns))
        assertEquals(listOf("1", "2", "3", "4", "Auto", "5", "6"), numbers(GridWheels.stops(dock, WheelAxis.Columns)))
        assertEquals(listOf(1), autoStops(GridWheels.stops(dock, WheelAxis.Rows)))
        // A list's default is its Auto columns: 2, or 1 on a single-column screen.
        assertEquals(listOf(2), autoStops(GridWheels.stops(card(GridSurface.History), WheelAxis.Columns)))
        assertEquals(listOf(1), autoStops(GridWheels.stops(card(GridSurface.History, GridSettings(), env.copy(autoSingleColumn = true)), WheelAxis.Columns)))
        assertNull(GridWheels.defaultStop(card(GridSurface.History), WheelAxis.Rows))
        // The dock before what fits a row is known: what it draws at now.
        val unmeasured = card(GridSurface.Dock, GridSettings(), env.copy(dockFitPerRow = null, dockShownColumns = 4))
        assertEquals(4, GridWheels.autoNumber(unmeasured, WheelAxis.Columns))
    }

    @Test fun pickingTheAutoStopMeansAutoAndEveryNumberSetsThatNumber() {
        val home = card(GridSurface.Home, GridSettings().with(GridSurface.Home, GridSpec(columns = 6, rows = 2)))
        // Home defaults: 4 columns, 5 rows. Columns: 1 2 3 Auto 4 5 6; rows: 1 2 3 4 Auto 5 6..
        assertNull(pick(home, WheelAxis.Columns, 3))
        assertNull(pick(home, WheelAxis.Rows, 4))
        for (n in 1..6) assertEquals(n, pick(home, WheelAxis.Columns, if (n < 4) n - 1 else n))
        for (n in 1..GridSize.MAX_HOME_ROWS) assertEquals("$n", n, pick(home, WheelAxis.Rows, if (n < 5) n - 1 else n))
        // A list: Auto before 2, and every number is itself.
        val drawer = card(GridSurface.Drawer, GridSettings().with(GridSurface.Drawer, GridSpec(columns = 4)))
        assertNull(pick(drawer, WheelAxis.Columns, 1))
        assertEquals(1, pick(drawer, WheelAxis.Columns, 0))
        assertEquals(2, pick(drawer, WheelAxis.Columns, 2))
        assertEquals(3, pick(drawer, WheelAxis.Columns, 3))
        // The dock: columns Auto before 5, rows Auto before 1.
        val dock = card(GridSurface.Dock)
        assertNull(pick(dock, WheelAxis.Columns, 4))
        assertEquals(5, pick(dock, WheelAxis.Columns, 5))
        assertEquals(1, pick(dock, WheelAxis.Columns, 0))
        assertNull(pick(dock, WheelAxis.Rows, 0))
        assertEquals(1, pick(dock, WheelAxis.Rows, 1))
        assertEquals(2, pick(dock, WheelAxis.Rows, 2))
    }

    @Test fun aSavedAutoSitsOnTheAutoStopAndSavedNumbersOnTheirOwn() {
        for (surface in GridSurface.entries.filter { it.configurable }) {
            val fresh = card(surface)
            assertNull(fresh.columns)
            assertEquals("$surface", GridWheels.autoNumber(fresh, WheelAxis.Columns) - 1, index(fresh, WheelAxis.Columns))
        }
        val home = card(GridSurface.Home)
        assertEquals(4, index(home, WheelAxis.Rows))
        // The dock's rows are 1 unless changed, and Auto only when dock_rows_auto is set.
        assertEquals(1, card(GridSurface.Dock).rows)
        assertEquals(1, index(card(GridSurface.Dock), WheelAxis.Rows))
        val dockAutoRows = card(GridSurface.Dock, GridSettings(), env.copy(dockRowsAuto = true))
        assertNull(dockAutoRows.rows)
        assertEquals(0, index(dockAutoRows, WheelAxis.Rows))
        // Saved numbers, capped for the screen like before; a saved number equal to the default has its own stop.
        val saved = GridSettings()
            .with(GridSurface.Home, GridSpec(columns = 5, rows = 7))
            .with(GridSurface.Dock, GridSpec(columns = 9))
            .with(GridSurface.Drawer, GridSpec(columns = 1))
            .with(GridSurface.History, GridSpec(columns = 2))
        val savedHome = card(GridSurface.Home, saved)
        assertEquals(5, index(savedHome, WheelAxis.Columns))
        assertEquals(7, index(savedHome, WheelAxis.Rows))
        assertEquals(6, card(GridSurface.Dock, saved).columns)
        assertEquals(0, index(card(GridSurface.Drawer, saved), WheelAxis.Columns))
        assertEquals(2, index(card(GridSurface.History, saved), WheelAxis.Columns))
    }

    @Test fun indexAndValueRoundTripForEveryStop() {
        for (max in listOf(1, 3, 6, 10)) {
            for (auto in 1..max) {
                for (n in 1..max) {
                    val i = GridWheels.indexOf(n, auto, max)
                    assertEquals(if (n < auto) n - 1 else n, i)
                    assertEquals(n, GridWheels.valueAt(i, auto, max))
                }
                val a = GridWheels.indexOf(null, auto, max)
                assertEquals(auto - 1, a)
                assertNull(GridWheels.valueAt(a, auto, max))
                // Out of range stays on the wheel.
                assertEquals(max, GridWheels.indexOf(max + 4, auto, max))
                assertEquals(if (auto == 1) 1 else 0, GridWheels.indexOf(-2, auto, max))
                assertNull(GridWheels.valueAt(-3, auto, max).takeIf { a == 0 })
            }
        }
    }

    @Test fun stepsAndTapsStayOnTheWheel() {
        // Stops 0..6 on a wheel of 6 numbers plus Auto.
        assertEquals(3, GridWheels.step(from = 2, up = true, max = 6))
        assertEquals(1, GridWheels.step(from = 2, up = false, max = 6))
        assertEquals(6, GridWheels.step(from = 5, up = true, max = 6))
        assertEquals(6, GridWheels.step(from = 6, up = true, max = 6))
        assertEquals(0, GridWheels.step(from = 0, up = false, max = 6))
        assertEquals(1, GridWheels.step(from = 0, up = true, max = 1))
        assertEquals(1, GridWheels.tap(1, 6))
        assertEquals(6, GridWheels.tap(9, 6))
        assertEquals(0, GridWheels.tap(-1, 6))
    }

    @Test fun theHomeRowsWheelMapsEachStopToItsOwnRowCount() {
        // #100: Auto sat where 5 should be; now 5 is its own stop right after Auto, and 6.. are themselves.
        val home = card(GridSurface.Home)
        val stops = numbers(GridWheels.stops(home, WheelAxis.Rows))
        assertEquals(listOf("4", "Auto", "5", "6", "7", "8"), stops.subList(3, 9))
        assertNull(pick(home, WheelAxis.Rows, 4))
        assertEquals(5, pick(home, WheelAxis.Rows, 5))
        assertEquals(6, pick(home, WheelAxis.Rows, 6))
        assertEquals(8, pick(home, WheelAxis.Rows, 8))
        val eight = card(GridSurface.Home, GridSettings().with(GridSurface.Home, GridSpec(rows = 8)))
        assertEquals(8, eight.rows)
        assertEquals(8, index(eight, WheelAxis.Rows))
        val five = card(GridSurface.Home, GridSettings().with(GridSurface.Home, GridSpec(rows = 5)))
        assertEquals(5, index(five, WheelAxis.Rows))
    }

    @Test fun pickingAStopChangesOnlyThatAxis() {
        val home = card(GridSurface.Home, GridSettings().with(GridSurface.Home, GridSpec(columns = 4, rows = 5)))
        assertEquals(GridSpec(columns = null, rows = 5, labels = true), GridWheels.spec(home, WheelAxis.Columns, null))
        assertEquals(GridSpec(columns = 4, rows = null, labels = true), GridWheels.spec(home, WheelAxis.Rows, null))
        assertEquals(GridSpec(columns = 4, rows = 2, labels = true), GridWheels.spec(home, WheelAxis.Rows, 2))
        // A list never gets rows.
        val drawer = card(GridSurface.Drawer)
        assertNull(GridWheels.spec(drawer, WheelAxis.Rows, 3).rows)
        assertEquals(3, GridWheels.spec(drawer, WheelAxis.Columns, 3).columns)
    }

    @Test fun theShownSizeIsTheChosenNumberOrWhatIsDrawnOnAuto() {
        // The dock on Auto rows drawn as 2 rows, Auto columns drawn as 4.
        val dock = card(GridSurface.Dock, GridSettings(), env.copy(dockRowsAuto = true, dockShownColumns = 4, dockShownRows = 2))
        assertNull(dock.rows)
        assertEquals(2, GridWheels.shown(dock, WheelAxis.Rows, dock.shownRows))
        assertEquals(4, GridWheels.shown(dock, WheelAxis.Columns, dock.shownColumns))
        // Not measured yet: what Auto means (what fits a row, the Auto rows max).
        val unmeasured = card(GridSurface.Dock, GridSettings(), env.copy(dockRowsAuto = true))
        assertEquals(5, GridWheels.shown(unmeasured, WheelAxis.Columns, unmeasured.shownColumns))
        assertEquals(3, GridWheels.shown(unmeasured, WheelAxis.Rows, unmeasured.shownRows))
        // A chosen number is what is shown.
        val fixed = card(GridSurface.Dock, GridSettings().with(GridSurface.Dock, GridSpec(columns = 3)), env.copy(dockRows = 2, dockShownRows = 1))
        assertEquals(3, GridWheels.shown(fixed, WheelAxis.Columns, fixed.shownColumns))
        assertEquals(2, GridWheels.shown(fixed, WheelAxis.Rows, fixed.shownRows))
        // Home on Auto takes the measured grid; a list on Auto is one or two columns.
        val home = card(GridSurface.Home, GridSettings(), env.copy(homeShownColumns = 4, homeShownRows = 6))
        assertEquals(4, GridWheels.shown(home, WheelAxis.Columns, home.shownColumns))
        assertEquals(6, GridWheels.shown(home, WheelAxis.Rows, home.shownRows))
        val drawer = card(GridSurface.Drawer, GridSettings(), env.copy(autoSingleColumn = true))
        assertEquals(1, GridWheels.shown(drawer, WheelAxis.Columns, drawer.shownColumns))
    }

    // ---- Clamping per screen ----

    @Test fun wheelsStopAtEachScreensLimits() {
        val tablet = env.copy(maxColumns = 8)
        assertEquals(9, GridWheels.stops(card(GridSurface.Home, GridSettings(), tablet), WheelAxis.Columns).size)
        val large = env.copy(maxColumns = 10)
        assertEquals(11, GridWheels.stops(card(GridSurface.Drawer, GridSettings(), large), WheelAxis.Columns).size)
        // A short screen allows the dock fewer rows.
        assertEquals(listOf("Auto", "1", "2"), numbers(GridWheels.stops(card(GridSurface.Dock, GridSettings(), env.copy(dockRowsMax = 2)), WheelAxis.Rows)))
        assertEquals(listOf("Auto", "1"), numbers(GridWheels.stops(card(GridSurface.Dock, GridSettings(), env.copy(dockRowsMax = 1)), WheelAxis.Rows)))
        assertEquals(listOf(1), autoStops(GridWheels.stops(card(GridSurface.Dock, GridSettings(), env.copy(dockRowsMax = 1)), WheelAxis.Rows)))
        // Picks past the end are clamped.
        val home = card(GridSurface.Home)
        assertEquals(6, GridWheels.spec(home, WheelAxis.Columns, 99).columns)
        assertEquals(1, GridWheels.spec(home, WheelAxis.Columns, 0).columns)
        assertEquals(GridSize.MAX_HOME_ROWS, GridWheels.spec(home, WheelAxis.Rows, 99).rows)
        assertEquals(3, GridWheels.spec(card(GridSurface.Dock), WheelAxis.Rows, 7).rows)
        // A default past the screen's most is clamped onto the wheel.
        val narrow = card(GridSurface.Home, GridSettings(), env.copy(maxColumns = 3))
        assertEquals(3, GridWheels.autoNumber(narrow, WheelAxis.Columns))
        assertFalse(GridWheels.stops(narrow, WheelAxis.Columns).none { it.readsAuto })
    }
}
