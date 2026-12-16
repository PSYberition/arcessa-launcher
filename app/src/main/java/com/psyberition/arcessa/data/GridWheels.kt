package com.psyberition.arcessa.data

/** Which axis of a grid size a wheel sets. */
enum class WheelAxis { Columns, Rows }

/** One stop of a grid size wheel: Auto, or a fixed [number] of columns or rows. */
data class WheelStop(val number: Int?) {
    val isAuto: Boolean get() = number == null

    companion object {
        val Auto = WheelStop(null)
    }
}

/**
 * The rules of the scroll-wheel grid size pickers, kept free of Compose so they can be tested.
 * A wheel's stops are Auto first, then 1 up to the screen's maximum for that axis, in that order.
 * Stop index 0 is Auto and stop index n is the number n.
 *
 * Leaving Auto: moving off the Auto stop toward the numbers lands on what that axis shows right now
 * (the drawn size), and further moves count on from there, so picking a number from Auto starts at
 * the shown value (the intent of [GridPicker.dockAutoOff]). Tapping a visible number picks that number.
 */
object GridWheels {
    /** The stops of the wheel for [axis] on [state], or an empty list when the axis can't be chosen (a list's rows). */
    fun stops(state: GridCardState, axis: WheelAxis): List<WheelStop> {
        val max = when (axis) {
            WheelAxis.Columns -> state.maxColumns
            WheelAxis.Rows -> if (state.rowsChoosable) state.maxRows else 0
        }
        if (max < 1) return emptyList()
        return listOf(WheelStop.Auto) + (1..max).map { WheelStop(it) }
    }

    /** The stop index of [value] (null = Auto) on a wheel that goes up to [max]. */
    fun indexOf(value: Int?, max: Int): Int = value?.coerceIn(1, max.coerceAtLeast(1)) ?: 0

    /** The value of stop [index] on a wheel that goes up to [max]. */
    fun valueAt(index: Int, max: Int): Int? = if (index <= 0) null else index.coerceAtMost(max.coerceAtLeast(1))

    /** The saved value of [axis] on [state]: null = Auto. */
    fun value(state: GridCardState, axis: WheelAxis): Int? = when (axis) {
        WheelAxis.Columns -> state.columns
        WheelAxis.Rows -> state.rows
    }

    /**
     * What [axis] of [state] draws at right now: the chosen number, or on Auto the size on screen
     * ([shown], when known), else what Auto means for the card, else the default, else 1. Clamped to the axis.
     */
    fun shown(state: GridCardState, axis: WheelAxis, shown: Int?): Int {
        val chosen = value(state, axis)
        val auto = when (axis) {
            WheelAxis.Columns -> state.autoColumns
            WheelAxis.Rows -> state.autoRows
        }
        val default = when (axis) {
            WheelAxis.Columns -> state.defaultColumns
            WheelAxis.Rows -> state.defaultRows
        }
        val max = max(state, axis)
        return (chosen ?: shown ?: auto ?: default ?: 1).coerceIn(1, max.coerceAtLeast(1))
    }

    /**
     * Where one step off Auto on [axis] of [state] lands. When the card's label for that axis reads
     * "Auto (N)" ([GridPicker.columnsLabel]: the dock's and the lists' columns, N = [GridCardState.autoColumns]),
     * it is that N, from the same source as the label, never the drawn slot count (a one-row Auto dock draws
     * one slot per favorite, which can be more than fit a row). Otherwise it is what the axis draws at now
     * (see [shown]): Home's Auto has no N, and the dock's Auto rows read "Auto (up to N)", a maximum, so
     * leaving them keeps the rows on screen.
     */
    fun leaveAuto(state: GridCardState, axis: WheelAxis): Int {
        if (axis == WheelAxis.Columns && state.columns == null && state.autoColumns != null) {
            return state.autoColumns.coerceIn(1, max(state, axis))
        }
        return shown(state, axis, if (axis == WheelAxis.Columns) state.shownColumns else state.shownRows)
    }

    /** The highest number on the wheel for [axis]. */
    fun max(state: GridCardState, axis: WheelAxis): Int = when (axis) {
        WheelAxis.Columns -> state.maxColumns.coerceAtLeast(1)
        WheelAxis.Rows -> if (state.rowsChoosable) state.maxRows.coerceAtLeast(1) else 1
    }

    /**
     * The stop the wheel settles on after it was centred on [from] and the scroll ended on stop [landed],
     * both as stop indices. From the Auto stop, landing [k] stops toward the numbers gives
     * [shownWhenAuto] + k - 1 (clamped), so one stop lands on what is shown. Otherwise [landed] as is.
     */
    fun settle(from: Int, landed: Int, shownWhenAuto: Int, max: Int): Int {
        val m = max.coerceAtLeast(1)
        val target = landed.coerceIn(0, m)
        if (from != 0 || target == 0) return target
        val shown = shownWhenAuto.coerceIn(1, m)
        return (shown + target - 1).coerceAtMost(m)
    }

    /**
     * The stop index after one step from stop [from] (the value the wheel shows), [up] toward higher
     * numbers. From Auto, a step up goes to [shownWhenAuto]; a step down stays on Auto. Below 1 is Auto.
     */
    fun step(from: Int, up: Boolean, shownWhenAuto: Int, max: Int): Int {
        val m = max.coerceAtLeast(1)
        val f = from.coerceIn(0, m)
        return when {
            f == 0 && up -> shownWhenAuto.coerceIn(1, m)
            f == 0 -> 0
            up -> (f + 1).coerceAtMost(m)
            else -> f - 1
        }
    }

    /** The stop index a tap on stop [tapped] picks: the tapped stop itself. */
    fun tap(tapped: Int, max: Int): Int = tapped.coerceIn(0, max.coerceAtLeast(1))

    /**
     * The stop ringed as the default on the wheel for [axis]: Auto when a fresh install has that axis on
     * Auto (the dock's and the lists' columns), otherwise the default number. Null when there is none.
     */
    fun defaultStop(state: GridCardState, axis: WheelAxis): WheelStop? = when (axis) {
        WheelAxis.Columns -> when {
            state.surface == GridSurface.Dock || state.surface.isCardList -> WheelStop.Auto
            state.defaultColumns != null -> WheelStop(state.defaultColumns)
            else -> null
        }
        WheelAxis.Rows -> if (state.rowsChoosable) state.defaultRows?.let { WheelStop(it) } else null
    }

    /** The card's spec after the wheel for [axis] picks [value] (null = Auto); the other axis is unchanged. */
    fun spec(state: GridCardState, axis: WheelAxis, value: Int?): GridSpec = when (axis) {
        WheelAxis.Columns -> state.spec(columns = value?.coerceIn(1, max(state, axis)))
        WheelAxis.Rows -> if (state.rowsChoosable) state.spec(rows = value?.coerceIn(1, max(state, axis))) else state.spec()
    }

    /** What a stop is called: "Auto", or the number. */
    fun label(stop: WheelStop): String = stop.number?.toString() ?: "Auto"
}
