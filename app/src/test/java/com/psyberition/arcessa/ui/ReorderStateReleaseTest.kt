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
}
