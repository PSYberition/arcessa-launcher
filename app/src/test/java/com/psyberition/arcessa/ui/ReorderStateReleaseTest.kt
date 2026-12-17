package com.psyberition.arcessa.ui

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.psyberition.arcessa.data.Reorder
import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.CoroutineScope
import kotlin.coroutines.EmptyCoroutineContext
import org.junit.Assert.assertEquals
import org.junit.Test

/** The release path of [ReorderState.drop], which resets its drag flags before acting on the release. */
class ReorderStateReleaseTest {
    private val haptics = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
    }

    /**
     * Holds every frame, so a settle animation started by [ReorderState.drop] stays in progress while the test
     * looks at it. Running frames straight away let the settle (which starts at no offset here, with no layout)
     * finish on another thread before the assertion, which made the settling checks a race.
     */
    private object TestFrameClock : MonotonicFrameClock {
        override suspend fun <R> withFrameNanos(onFrame: (frameTimeNanos: Long) -> R): R =
            kotlinx.coroutines.suspendCancellableCoroutine { }
    }

    private fun state(): ReorderState<String> =
        ReorderState<String>(CoroutineScope(EmptyCoroutineContext + TestFrameClock), haptics, 48f).also {
            it.update(listOf("a", "b", "c"), true, haptics, 48f, {}, {}, {}, {})
        }

    @Test fun releaseOutsideAListThatKeepsTheSlotSettlesBack() {
        val s = state()
        s.liftForTest("a", outside = true)
        s.drop()
        assertEquals(Reorder.Release.SETTLE_BACK, s.lastRelease)
        assertEquals("a", s.settlingKeyForTest)
    }

    @Test fun cancelledDragSettlesBack() {
        val s = state()
        s.liftForTest("a", outside = false)
        s.drop(cancel = true)
        assertEquals(Reorder.Release.SETTLE_BACK, s.lastRelease)
        assertEquals("a", s.settlingKeyForTest)
    }

    @Test fun dropInsideSnapsWithoutSettling() {
        val s = state()
        s.liftForTest("a", outside = false)
        s.drop()
        assertEquals(Reorder.Release.SNAP, s.lastRelease)
        assertEquals(null, s.settlingKeyForTest)
    }

    @Test fun releaseOutsideAListThatRemovesOnDropRemoves() {
        val s = state()
        var removed: String? = null
        s.onDropOutside = { removed = it }
        s.liftForTest("a", outside = true)
        s.drop()
        assertEquals(Reorder.Release.REMOVE, s.lastRelease)
        assertEquals("a", removed)
    }

    @Test fun releaseTakenByHomeLeavesTheDockSlotEmptyWithoutSettling() {
        val s = state()
        s.free = FreeSlots(isEmpty = { it.startsWith("#") }, newEmpty = { "#gap" })
        s.update(listOf("a", "b", "c"), true, haptics, 48f, {}, {}, {}, {})
        s.onDragReleased = { true }
        s.liftForTest("b", outside = true)
        s.drop()
        assertEquals(listOf("a", "#gap", "c"), s.shownKeys)
        assertEquals(null, s.settlingKeyForTest)
    }

    @Test fun releaseNotTakenOutsideSettlesBackAsBefore() {
        val s = state()
        s.onDragReleased = { false }
        s.liftForTest("a", outside = true)
        s.drop()
        assertEquals(Reorder.Release.SETTLE_BACK, s.lastRelease)
        assertEquals("a", s.settlingKeyForTest)
    }

    @Test fun cancelledDragIsOfferedToHomeAsCancelled() {
        val s = state()
        var asked: Boolean? = null
        s.onDragReleased = { cancel -> asked = cancel; false }
        s.liftForTest("a", outside = true)
        s.drop(cancel = true)
        assertEquals(true, asked)
        assertEquals("a", s.settlingKeyForTest)
    }

    @Test fun freeDropOnAnEmptySlotShowsTheTargetBeforeTheStoreCatchesUp() {
        // #58 review: a dock icon dropped on an empty slot must never be drawn back in its old slot.
        val empty = "\u0000dock:3"
        val before = listOf("gallery", "contacts", "camera", empty)
        var sent: List<String>? = null
        val s = ReorderState<String>(CoroutineScope(EmptyCoroutineContext + TestFrameClock), haptics, 48f)
        fun caller(keys: List<String>) = s.update(keys, true, haptics, 48f, { sent = it }, {}, {}, {})
        caller(before)
        s.free = FreeSlots(isEmpty = { it.startsWith('\u0000') }, newEmpty = { "\u0000gap" })
        s.liftFreeForTest("gallery", target = 3)
        s.drop()
        // Right after release, before the store has emitted anything: the shown order already has the
        // drop (here the empty slot and Gallery swapped), and the dropped key snaps into place.
        assertEquals(listOf(empty, "contacts", "camera", "gallery"), sent)
        assertEquals(listOf(empty, "contacts", "camera", "gallery"), s.shownKeys)
        assertEquals(true, s.snapsIntoPlace("gallery"))
        // A recomposition with the old list (the store not updated yet) keeps the dropped order.
        caller(before)
        assertEquals(listOf(empty, "contacts", "camera", "gallery"), s.shownKeys)
        // The store catches up: the same order, with its own key for the empty slot.
        caller(listOf("\u0000dock:0", "contacts", "camera", "gallery"))
        assertEquals(listOf("\u0000dock:0", "contacts", "camera", "gallery"), s.shownKeys)
    }

    @Test fun aJustDroppedSlotIsDrawnInItsLaidOutSlotInThatSameFrame() {
        // The frame that first lays the dropped icon out in its target slot: its ease still holds the
        // old slot's position, which used to be drawn for that frame (the icon flashed back).
        val oldSlot = androidx.compose.ui.unit.IntOffset(0, 0)
        val targetSlot = androidx.compose.ui.unit.IntOffset(300, 0)
        assertEquals(androidx.compose.ui.unit.IntOffset.Zero, Reorder.placementShift(snap = true, ready = true, animated = oldSlot, target = targetSlot))
        // Other slots still ease from where they were.
        assertEquals(oldSlot - targetSlot, Reorder.placementShift(snap = false, ready = true, animated = oldSlot, target = targetSlot))
        assertEquals(androidx.compose.ui.unit.IntOffset.Zero, Reorder.placementShift(snap = false, ready = false, animated = oldSlot, target = targetSlot))
    }

    @Test fun freeDropOntoAFolderGoesInAndLeavesItsSlotEmpty() {
        // #143: an app let go over a folder goes into it; nothing swaps.
        var sent: List<String>? = null
        var into: Pair<String, String>? = null
        val s = ReorderState<String>(CoroutineScope(EmptyCoroutineContext + TestFrameClock), haptics, 48f)
        s.update(listOf("app", "folder:games", "other"), true, haptics, 48f, { sent = it }, {}, {}, {})
        s.free = FreeSlots(isEmpty = { it.startsWith('\u0000') }, newEmpty = { "\u0000gap" })
        s.canDropOnto = { _, onto -> onto.startsWith("folder:") }
        s.onDropOnto = { dragged, onto -> into = dragged to onto }
        s.liftFreeForTest("app", target = 1)
        s.drop()
        assertEquals("app" to "folder:games", into)
        assertEquals(listOf("\u0000gap", "folder:games", "other"), sent)
    }

    @Test fun freeDropOntoAnItemThatTakesNothingStillSwaps() {
        var sent: List<String>? = null
        var into: Pair<String, String>? = null
        val s = ReorderState<String>(CoroutineScope(EmptyCoroutineContext + TestFrameClock), haptics, 48f)
        s.update(listOf("app", "folder:games", "other"), true, haptics, 48f, { sent = it }, {}, {}, {})
        s.free = FreeSlots(isEmpty = { it.startsWith('\u0000') }, newEmpty = { "\u0000gap" })
        s.canDropOnto = { _, onto -> onto.startsWith("folder:") }
        s.onDropOnto = { dragged, onto -> into = dragged to onto }
        s.liftFreeForTest("app", target = 2)
        s.drop()
        assertEquals(null, into)
        assertEquals(listOf("other", "folder:games", "app"), sent)
    }

    @Test fun cancelledDropOverAFolderPutsNothingIn() {
        var into: Pair<String, String>? = null
        val s = ReorderState<String>(CoroutineScope(EmptyCoroutineContext + TestFrameClock), haptics, 48f)
        s.update(listOf("app", "folder:games"), true, haptics, 48f, {}, {}, {}, {})
        s.free = FreeSlots(isEmpty = { it.startsWith('\u0000') }, newEmpty = { "\u0000gap" })
        s.canDropOnto = { _, onto -> onto.startsWith("folder:") }
        s.onDropOnto = { dragged, onto -> into = dragged to onto }
        s.liftFreeForTest("app", target = 1)
        s.drop(cancel = true)
        assertEquals(null, into)
    }

    @Test fun quickDropOfAnAppOntoAnotherAppSwapsAndMakesNoFolder() {
        // #143 review: without a dwell over the center, an app dropped on another app swaps, and nothing goes into it.
        var sent: List<String>? = null
        var into: Pair<String, String>? = null
        val s = ReorderState<String>(CoroutineScope(EmptyCoroutineContext + TestFrameClock), haptics, 48f)
        s.update(listOf("app", "other", "third"), true, haptics, 48f, { sent = it }, {}, {}, {})
        s.free = FreeSlots(isEmpty = { it.startsWith('\u0000') }, newEmpty = { "\u0000gap" })
        s.canDropOnto = { dragged, onto -> !dragged.startsWith("contact") && !onto.startsWith("folder") || onto.startsWith("folder") }
        s.dropOntoNeedsDwell = { onto -> !onto.startsWith("folder") }
        s.onDropOnto = { dragged, onto -> into = dragged to onto }
        s.liftFreeForTest("app", target = 1)
        s.drop()
        assertEquals(null, into)
        assertEquals(listOf("other", "app", "third"), sent)
        assertEquals(null, s.folderPreviewSlot)
    }
}
