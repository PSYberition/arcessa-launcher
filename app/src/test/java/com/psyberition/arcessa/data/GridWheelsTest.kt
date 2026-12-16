package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The scroll-wheel grid size pickers: stops, Auto mapping, leaving Auto at the shown size, limits, defaults, saved settings. */
class GridWheelsTest {
    private val env = GridEnv(maxColumns = 6, smallestWidthDp = 360, dockRows = 1, dockRowsAuto = false, dockRowsMax = 3, dockFitPerRow = 5)

    private fun card(surface: GridSurface, settings: GridSettings = GridSettings(), e: GridEnv = env) = GridCards.state(surface, settings, e)

    private fun numbers(stops: List<WheelStop>) = stops.map { it.number }

    // ---- Wheel value <-> Auto mapping ----

    @Test fun eachWheelStartsWithAutoThenOneUpToTheScreensMost() {
        val home = card(GridSurface.Home)
        assertEquals(listOf(null, 1, 2, 3, 4, 5, 6), numbers(GridWheels.stops(home, WheelAxis.Columns)))
        assertEquals(listOf(null) + (1..GridSize.MAX_HOME_ROWS).toList(), numbers(GridWheels.stops(home, WheelAxis.Rows)))
        val dock = card(GridSurface.Dock)
        assertEquals(listOf(null, 1, 2, 3), numbers(GridWheels.stops(dock, WheelAxis.Rows)))
        // A card list has no rows wheel.
        assertTrue(GridWheels.stops(card(GridSurface.Drawer), WheelAxis.Rows).isEmpty())
        assertEquals(listOf(null, 1, 2, 3, 4, 5, 6), numbers(GridWheels.stops(card(GridSurface.Drawer), WheelAxis.Columns)))
    }

    @Test fun autoIsStopZeroAndNumbersAreTheirOwnStop() {
        for (max in listOf(1, 3, 6, 10)) {
            assertEquals(0, GridWheels.indexOf(null, max))
            assertNull(GridWheels.valueAt(0, max))
            assertNull(GridWheels.valueAt(-3, max))
            for (n in 1..max) {
                assertEquals(n, GridWheels.indexOf(n, max))
                assertEquals(n, GridWheels.valueAt(n, max))
            }
            // Out of range values stay on the wheel.
            assertEquals(max, GridWheels.indexOf(max + 4, max))
            assertEquals(max, GridWheels.valueAt(max + 4, max))
        }
        assertEquals("Auto", GridWheels.label(WheelStop.Auto))
        assertEquals("4", GridWheels.label(WheelStop(4)))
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

    @Test fun scrollingBackToTheAutoStopAndUndoBothGiveAuto() {
        // Landing on stop 0 is Auto, wherever the scroll began.
        for (from in 0..6) assertEquals(0, GridWheels.settle(from, 0, shownWhenAuto = 4, max = 6))
        // Undo puts back the saved Auto, which is stop 0 again.
        val home = card(GridSurface.Home)
        assertNull(home.columns)
        assertEquals(0, GridWheels.indexOf(home.columns, home.maxColumns))
    }

    // ---- Auto -> number starts at the shown value ----

    @Test fun leavingAutoLandsOnTheShownSize() {
        // Auto rows drawn as 2 (the Auto max is 3): one stop toward the numbers lands on 2, not 1 or 3.
        assertEquals(2, GridWheels.settle(from = 0, landed = 1, shownWhenAuto = 2, max = 3))
        assertEquals(3, GridWheels.settle(from = 0, landed = 2, shownWhenAuto = 2, max = 3))
        assertEquals(3, GridWheels.settle(from = 0, landed = 3, shownWhenAuto = 2, max = 3))
        // Auto columns drawn as 3: one stop lands on 3.
        assertEquals(3, GridWheels.settle(0, 1, shownWhenAuto = 3, max = 6))
        assertEquals(4, GridWheels.settle(0, 2, shownWhenAuto = 3, max = 6))
        assertEquals(6, GridWheels.settle(0, 6, shownWhenAuto = 3, max = 6))
        // From a number, the stop landed on is the number picked.
        assertEquals(1, GridWheels.settle(from = 4, landed = 1, shownWhenAuto = 3, max = 6))
        assertEquals(5, GridWheels.settle(from = 2, landed = 5, shownWhenAuto = 3, max = 6))
    }

    @Test fun stepsFromAutoGoToTheShownSizeAndBackToAutoBelowOne() {
        assertEquals(2, GridWheels.step(from = 0, up = true, shownWhenAuto = 2, max = 3))
        assertEquals(0, GridWheels.step(from = 0, up = false, shownWhenAuto = 2, max = 3))
        assertEquals(3, GridWheels.step(from = 2, up = true, shownWhenAuto = 2, max = 3))
        assertEquals(3, GridWheels.step(from = 3, up = true, shownWhenAuto = 2, max = 3))
        assertEquals(1, GridWheels.step(from = 2, up = false, shownWhenAuto = 2, max = 3))
        assertEquals(0, GridWheels.step(from = 1, up = false, shownWhenAuto = 2, max = 3))
    }

    @Test fun aTapPicksTheTappedStopItself() {
        assertEquals(1, GridWheels.tap(1, 6))
        assertEquals(0, GridWheels.tap(0, 6))
        assertEquals(6, GridWheels.tap(9, 6))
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
        assertEquals(listOf(null, 1, 2), numbers(GridWheels.stops(card(GridSurface.Dock, GridSettings(), env.copy(dockRowsMax = 2)), WheelAxis.Rows)))
        assertEquals(listOf(null, 1), numbers(GridWheels.stops(card(GridSurface.Dock, GridSettings(), env.copy(dockRowsMax = 1)), WheelAxis.Rows)))
        // Picks past the end are clamped.
        val home = card(GridSurface.Home)
        assertEquals(6, GridWheels.spec(home, WheelAxis.Columns, 99).columns)
        assertEquals(1, GridWheels.spec(home, WheelAxis.Columns, 0).columns)
        assertEquals(GridSize.MAX_HOME_ROWS, GridWheels.spec(home, WheelAxis.Rows, 99).rows)
        assertEquals(3, GridWheels.spec(card(GridSurface.Dock), WheelAxis.Rows, 7).rows)
    }

    // ---- Defaults ----

    @Test fun theDefaultStopIsRingedOnEachWheel() {
        val home = card(GridSurface.Home)
        assertEquals(WheelStop(4), GridWheels.defaultStop(home, WheelAxis.Columns))
        assertEquals(WheelStop(5), GridWheels.defaultStop(home, WheelAxis.Rows))
        val bigHome = card(GridSurface.Home, GridSettings(), env.copy(smallestWidthDp = 900, maxColumns = 10))
        assertEquals(WheelStop(8), GridWheels.defaultStop(bigHome, WheelAxis.Columns))
        assertEquals(WheelStop(6), GridWheels.defaultStop(bigHome, WheelAxis.Rows))
        // The out-of-box dock: Auto columns and one row.
        val dock = card(GridSurface.Dock, GridSettings().with(GridSurface.Dock, GridSpec(columns = 2)))
        assertEquals(WheelStop.Auto, GridWheels.defaultStop(dock, WheelAxis.Columns))
        assertEquals(WheelStop(1), GridWheels.defaultStop(dock, WheelAxis.Rows))
        // A list's default is Auto columns.
        assertEquals(WheelStop.Auto, GridWheels.defaultStop(card(GridSurface.History), WheelAxis.Columns))
        assertNull(GridWheels.defaultStop(card(GridSurface.History), WheelAxis.Rows))
    }

    // ---- Migration: saved settings read the same as before ----

    @Test fun savedAutoFlagsAndSizesShowOnTheWheelsUnchanged() {
        // Never set: Auto on every axis, as on a fresh install.
        for (surface in GridSurface.entries.filter { it.configurable }) {
            val fresh = card(surface)
            assertNull(fresh.columns)
            assertEquals(0, GridWheels.indexOf(fresh.columns, fresh.maxColumns))
            if (fresh.rowsChoosable && surface == GridSurface.Home) assertEquals(0, GridWheels.indexOf(fresh.rows, fresh.maxRows))
        }
        // The dock's rows are 1 unless changed, and Auto only when dock_rows_auto is set.
        assertEquals(1, card(GridSurface.Dock).rows)
        assertNull(card(GridSurface.Dock, GridSettings(), env.copy(dockRowsAuto = true)).rows)
        // Saved numbers sit on their own stops, capped for the screen like before.
        val saved = GridSettings()
            .with(GridSurface.Home, GridSpec(columns = 5, rows = 7))
            .with(GridSurface.Dock, GridSpec(columns = 9))
            .with(GridSurface.Drawer, GridSpec(columns = 1))
        val home = card(GridSurface.Home, saved)
        assertEquals(5, GridWheels.indexOf(home.columns, home.maxColumns))
        assertEquals(7, GridWheels.indexOf(home.rows, home.maxRows))
        val dock = card(GridSurface.Dock, saved, env.copy(dockRows = 2))
        assertEquals(6, dock.columns)
        assertEquals(6, GridWheels.indexOf(dock.columns, dock.maxColumns))
        assertEquals(2, GridWheels.indexOf(dock.rows, dock.maxRows))
        assertEquals(1, card(GridSurface.Drawer, saved).columns)
    }

    // ---- One step off Auto lands on the N of the card's "Auto (N)" label (#58 review) ----

    @Test fun oneStepOffAutoLandsOnTheNumberTheAutoLabelShows() {
        fun landed(state: GridCardState, axis: WheelAxis) =
            GridWheels.valueAt(GridWheels.settle(0, 1, GridWheels.leaveAuto(state, axis), GridWheels.max(state, axis)), GridWheels.max(state, axis))
        fun labelN(label: String) = Regex("\\d+").find(label)!!.value.toInt()

        // The dock, Auto columns, one row, 8 favorites drawn: the drawn slots are 8, but the label says "Auto (5)".
        val dock = card(GridSurface.Dock, GridSettings(), env.copy(dockRows = 1, dockShownColumns = 8, dockShownRows = 1))
        assertEquals("Auto (5)", GridPicker.columnsLabel(dock))
        assertEquals(labelN(GridPicker.columnsLabel(dock)), landed(dock, WheelAxis.Columns))
        assertEquals(5, landed(dock, WheelAxis.Columns))
        // Not measured yet, or drawn as what fits: still 5.
        assertEquals(5, landed(card(GridSurface.Dock), WheelAxis.Columns))

        // The dock's Auto rows read "Auto (up to 3)", a maximum: one step off keeps the 2 rows on screen.
        val dockRows = card(GridSurface.Dock, GridSettings(), env.copy(dockRowsAuto = true, dockShownColumns = 4, dockShownRows = 2))
        assertEquals("Auto (up to 3)", GridPicker.rowsLabel(dockRows))
        assertEquals(2, landed(dockRows, WheelAxis.Rows))

        // Home's Auto has no N: one step off keeps what the home grid draws.
        val home = card(GridSurface.Home, GridSettings(), env.copy(homeShownColumns = 4, homeShownRows = 6))
        assertEquals("Auto", GridPicker.columnsLabel(home))
        assertEquals(4, landed(home, WheelAxis.Columns))
        assertEquals(6, landed(home, WheelAxis.Rows))
        // Not measured: the default size.
        assertEquals(4, landed(card(GridSurface.Home), WheelAxis.Columns))
        assertEquals(5, landed(card(GridSurface.Home), WheelAxis.Rows))

        // A list's "Auto (2)" / "Auto (1)" is where its wheel lands too.
        val drawer = card(GridSurface.Drawer)
        assertEquals(labelN(GridPicker.columnsLabel(drawer)), landed(drawer, WheelAxis.Columns))
    }
}
