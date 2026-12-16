package com.psyberition.arcessa.data

/** Which axis of a grid size a wheel sets. */
enum class WheelAxis { Columns, Rows }

/**
 * One stop of a grid size wheel: a fixed [number] of columns or rows. The default number stands for Auto
 * and [readsAuto] is true for it, so it is drawn as "Auto".
 */
data class WheelStop(val number: Int, val readsAuto: Boolean = false)

/**
 * The rules of the scroll-wheel grid size pickers, kept free of Compose so they can be tested.
 * A wheel's stops are the numbers 1 up to the screen's maximum for that axis, in that order: there is no
 * separate Auto stop. Stop index i is the number i + 1.
 *
 * Auto lives on the default number: the circled default stop reads "Auto", picking it means Auto (saved
 * as no value), and picking any other number sets that number. A saved Auto therefore sits on the default
 * stop. A saved number equal to the default sits on the same stop; it stays as saved until the wheel is
 * used, and picking that stop then makes it Auto.
 */
object GridWheels {
    /**
     * The number that reads "Auto" on the wheel for [axis] of [state]: the default number, clamped to the
     * wheel. When the default has no number (the dock's Auto columns before the screen is measured), it is
     * what that axis draws at now.
     */
    fun autoNumber(state: GridCardState, axis: WheelAxis): Int {
        val max = max(state, axis)
        val default = when (axis) {
            WheelAxis.Columns -> state.defaultColumns
            WheelAxis.Rows -> state.defaultRows
        } ?: shown(state, axis, if (axis == WheelAxis.Columns) state.shownColumns else state.shownRows)
        return default.coerceIn(1, max)
    }

    /** The stops of the wheel for [axis] on [state], or an empty list when the axis can't be chosen (a list's rows). */
    fun stops(state: GridCardState, axis: WheelAxis): List<WheelStop> {
        val max = when (axis) {
            WheelAxis.Columns -> state.maxColumns
            WheelAxis.Rows -> if (state.rowsChoosable) state.maxRows else 0
        }
        if (max < 1) return emptyList()
        val auto = autoNumber(state, axis)
        return (1..max).map { WheelStop(it, readsAuto = it == auto) }
    }

    /** The stop index of [value] (null = Auto) on a wheel that goes up to [max] and reads Auto on [autoNumber]. */
    fun indexOf(value: Int?, autoNumber: Int, max: Int): Int = (value ?: autoNumber).coerceIn(1, max.coerceAtLeast(1)) - 1

    /** The value picked by stop [index]: null (Auto) for the [autoNumber] stop, otherwise the stop's number. */
    fun valueAt(index: Int, autoNumber: Int, max: Int): Int? {
        val n = (index + 1).coerceIn(1, max.coerceAtLeast(1))
        return if (n == autoNumber) null else n
    }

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

    /** The highest number on the wheel for [axis]. */
    fun max(state: GridCardState, axis: WheelAxis): Int = when (axis) {
        WheelAxis.Columns -> state.maxColumns.coerceAtLeast(1)
        WheelAxis.Rows -> if (state.rowsChoosable) state.maxRows.coerceAtLeast(1) else 1
    }

    /** The stop index after one step from stop [from], [up] toward higher numbers; stops at the ends. */
    fun step(from: Int, up: Boolean, max: Int): Int {
        val last = max.coerceAtLeast(1) - 1
        val f = from.coerceIn(0, last)
        return if (up) (f + 1).coerceAtMost(last) else (f - 1).coerceAtLeast(0)
    }

    /** The stop index a tap on stop [tapped] picks: the tapped stop itself. */
    fun tap(tapped: Int, max: Int): Int = tapped.coerceIn(0, max.coerceAtLeast(1) - 1)

    /** The stop ringed as the default on the wheel for [axis], which reads "Auto"; null when the axis has no wheel. */
    fun defaultStop(state: GridCardState, axis: WheelAxis): WheelStop? =
        stops(state, axis).firstOrNull { it.readsAuto }

    /** The card's spec after the wheel for [axis] picks [value] (null = Auto); the other axis is unchanged. */
    fun spec(state: GridCardState, axis: WheelAxis, value: Int?): GridSpec = when (axis) {
        WheelAxis.Columns -> state.spec(columns = value?.coerceIn(1, max(state, axis)))
        WheelAxis.Rows -> if (state.rowsChoosable) state.spec(rows = value?.coerceIn(1, max(state, axis))) else state.spec()
    }

    /** What a stop is called: "Auto" for the default stop, otherwise its number. */
    fun label(stop: WheelStop): String = if (stop.readsAuto) "Auto" else stop.number.toString()
}
