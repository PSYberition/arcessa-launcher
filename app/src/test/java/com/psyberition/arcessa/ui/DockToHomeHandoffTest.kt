package com.psyberition.arcessa.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.IntSize
import com.psyberition.arcessa.data.DeviceSetting
import kotlinx.coroutines.CoroutineScope
import kotlin.coroutines.EmptyCoroutineContext
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A dock favorite dragged onto the Home grid (#62 review). Home is a laid-out 2 x 2 free grid of empty slots;
 * the dragged favorite isn't on Home, so it trails past the grid in the shown keys until its slot is laid out.
 */
class DockToHomeHandoffTest {
    private val haptics = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
    }

    /** Window coordinates of a box at ([x], [y]) of [w] x [h]; the window and the root are the same here. */
    private class FakeCoords(val x: Float, val y: Float, val w: Int, val h: Int) : LayoutCoordinates {
        override val size: IntSize get() = IntSize(w, h)
        override val providedAlignmentLines: Set<AlignmentLine> get() = emptySet()
        override val parentLayoutCoordinates: LayoutCoordinates? get() = null
        override val parentCoordinates: LayoutCoordinates? get() = null
        override val isAttached: Boolean get() = true
        override fun windowToLocal(relativeToWindow: Offset): Offset = relativeToWindow - Offset(x, y)
        override fun localToWindow(relativeToLocal: Offset): Offset = relativeToLocal + Offset(x, y)
        override fun localToRoot(relativeToLocal: Offset): Offset = relativeToLocal + Offset(x, y)
        override fun localPositionOf(sourceCoordinates: LayoutCoordinates, relativeToSource: Offset): Offset {
            val source = sourceCoordinates as FakeCoords
            return Offset(source.x - x, source.y - y) + relativeToSource
        }
        override fun localBoundingBoxOf(sourceCoordinates: LayoutCoordinates, clipBounds: Boolean): Rect = Rect.Zero
        override fun get(alignmentLine: AlignmentLine): Int = AlignmentLine.Unspecified
    }

    private val empty = listOf("\u0000slot:0", "\u0000slot:1", "\u0000slot:2", "\u0000slot:3")
    private var sent: List<String?>? = null

    /** Home's grid, laid out at the top of the window: 2 x 2 cells of 100 px. */
    private fun home(): ReorderState<String> {
        val s = ReorderState<String>(CoroutineScope(EmptyCoroutineContext), haptics, 48f)
        s.update(empty, true, haptics, 48f, { keys -> sent = keys }, {}, {}, {})
        s.free = FreeSlots(isEmpty = { it.startsWith('\u0000') }, newEmpty = { "\u0000gap" })
        s.allowSingle = true
        s.reportContainer(FakeCoords(0f, 0f, 200, 200))
        // Slot 0 is the bottom-left cell, as on the thumb's side; which cell is which doesn't matter here.
        s.reportSlot(0, FakeCoords(0f, 100f, 100, 100))
        s.reportSlot(1, FakeCoords(100f, 100f, 100, 100))
        s.reportSlot(2, FakeCoords(0f, 0f, 100, 100))
        s.reportSlot(3, FakeCoords(100f, 0f, 100, 100))
        return s
    }

    private fun source(home: ReorderState<String>) = HomeDragSource(keyOf = { it.key }, canStart = { true }).also { it.attach(home) }

    @Test fun aNewItemFindsItsHomeCellInTheEventThatStartsTheDrag() {
        val s = home()
        // The same window point a search result would pass: the middle of slot 3.
        assertEquals(true, s.beginExternal("contacts", Offset(150f, 50f)))
        assertEquals(3, s.landingSlot())
        assertEquals(false, s.isDraggingOutside)
    }

    @Test fun dockDragOverAHomeCellShowsTheTargetThere() {
        val s = home()
        val source = source(s)
        // First reported from the dock, below Home.
        source.dockDragMoved(item("contacts"), Offset(50f, 400f))
        source.dockDragMoved(item("contacts"), Offset(150f, 50f))
        assertEquals(true, source.dockDragOverHome())
        assertEquals(3, s.landingSlot())
    }

    @Test fun dockDropOnAHomeCellCommitsThereAndIsNotRolledBack() {
        val s = home()
        val source = source(s)
        source.dockDragMoved(item("contacts"), Offset(50f, 400f))
        source.dockDragMoved(item("contacts"), Offset(150f, 50f))
        assertEquals(true, source.dockDragEnded(cancel = false))
        assertEquals(listOf(empty[0], empty[1], empty[2], "devset:contacts"), sent)
        assertEquals(false, s.isExternalDrag)
    }

    @Test fun dockReleaseAwayFromHomeLeavesHomeAsItWas() {
        val s = home()
        val source = source(s)
        source.dockDragMoved(item("contacts"), Offset(150f, 50f))
        source.dockDragMoved(item("contacts"), Offset(50f, 400f))
        assertEquals(false, source.dockDragOverHome())
        assertEquals(false, source.dockDragEnded(cancel = false))
        assertEquals(null, sent)
    }

    @Test fun cancelledDockDragOverAHomeCellLeavesHomeAsItWas() {
        val s = home()
        val source = source(s)
        source.dockDragMoved(item("contacts"), Offset(150f, 50f))
        assertEquals(false, source.dockDragEnded(cancel = true))
        assertEquals(null, sent)
    }

    private fun item(key: String): HomeItem = DeviceSettingItem(DeviceSetting(key, key, emptyList()))
}
