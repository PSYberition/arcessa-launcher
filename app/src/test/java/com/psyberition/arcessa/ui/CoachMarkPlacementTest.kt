package com.psyberition.arcessa.ui

import com.psyberition.arcessa.data.HandOrder
import com.psyberition.arcessa.data.TutorialStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoachMarkPlacementTest {
    // A phone-sized area; the popup is 360 x 260, margins 20, gap 12.
    private val w = 400f
    private val h = 800f
    private val pw = 360f
    private val ph = 260f
    private val margin = 20f
    private val gap = 12f
    private val low = 140f

    private val minH = 140f

    private fun place(
        left: Boolean,
        target: TutorialTarget,
        lowHeight: Float = low,
        popupHeight: Float = ph,
        areaHeight: Float = h,
    ) = coachMarkPlacement(left, w, areaHeight, pw, popupHeight, target, lowHeight, margin, gap, minH)

    @Test fun rightHandedSitsInTheBottomRightCorner() {
        for (target in listOf(TutorialTarget.None, TutorialTarget.Top)) {
            val p = place(left = false, target)
            assertEquals(w - margin - pw, p.x, 0f)
            assertEquals(h - margin - ph, p.y, 0f)
            assertFalse(p.aboveTarget)
        }
    }

    @Test fun leftHandedSitsInTheBottomLeftCorner() {
        for (target in listOf(TutorialTarget.None, TutorialTarget.Top)) {
            val p = place(left = true, target)
            assertEquals(margin, p.x, 0f)
            assertEquals(h - margin - ph, p.y, 0f)
            assertFalse(p.aboveTarget)
        }
    }

    @Test fun aLowTargetPutsThePopupJustAboveItOnTheThumbSide() {
        val right = place(left = false, TutorialTarget.Bottom)
        val left = place(left = true, TutorialTarget.Bottom)
        val targetTop = h - low
        assertEquals(targetTop - gap, right.y + ph, 0f)
        assertEquals(targetTop - gap, left.y + ph, 0f)
        assertEquals(w - margin - pw, right.x, 0f)
        assertEquals(margin, left.x, 0f)
        assertTrue(right.aboveTarget && left.aboveTarget)
    }

    @Test fun aTallerLowTargetPushesThePopupFurtherUp() {
        val short = place(left = false, TutorialTarget.Bottom, lowHeight = 100f)
        val tall = place(left = false, TutorialTarget.Bottom, lowHeight = 260f)
        assertEquals(160f, short.y - tall.y, 0f)
    }

    @Test fun aTargetNearTheTopLeavesThePopupAtTheBottom() {
        val p = place(left = false, TutorialTarget.Top)
        assertEquals(h - margin - ph, p.y, 0f)
        // A middle target the bottom popup doesn't reach also leaves it at the bottom.
        val small = place(left = false, TutorialTarget.Middle, popupHeight = 150f)
        assertEquals(h - margin - 150f, small.y, 0f)
    }

    @Test fun aMiddleTargetThePopupWouldCoverMovesItAbove() {
        val p = place(left = true, TutorialTarget.Middle, popupHeight = 245f)
        assertEquals(h / 3f - gap, p.y + 245f, 0f)
        assertEquals(margin, p.x, 0f)
        assertTrue(p.aboveTarget)
    }

    @Test fun aTallPopupWithNoRoomAboveALowTargetShrinksToFitAboveIt() {
        // Large fonts: the popup can't fit above the low controls at full height, so it shrinks to the
        // room above them (its text scrolls) instead of dropping to the bottom and covering them.
        val p = place(left = false, TutorialTarget.Bottom, lowHeight = 600f, popupHeight = 300f)
        val room = h - 600f - gap
        assertEquals(room, p.height, 0f)
        assertEquals(0f, p.y, 0f)
        assertEquals(h - 600f - gap, p.y + p.height, 0f)
        assertTrue(p.aboveTarget)
    }

    @Test fun aLandscapeCardTooTallForALowTargetShrinksAboveItRightHanded() {
        // Phone landscape: about 360dp usable, a 260dp card and low controls of 140dp.
        val lh = 360f
        val p = place(left = false, TutorialTarget.Bottom, areaHeight = lh)
        val targetTop = lh - low
        assertEquals(targetTop - gap, p.height, 0f)
        assertTrue(p.height < ph && p.height >= minH)
        assertTrue(p.y + p.height <= targetTop - gap)
        assertEquals(w - margin - pw, p.x, 0f)
        assertTrue(p.aboveTarget)
    }

    @Test fun aLandscapeCardTooTallForALowTargetShrinksAboveItLeftHanded() {
        val lh = 360f
        val p = place(left = true, TutorialTarget.Bottom, areaHeight = lh)
        val targetTop = lh - low
        assertEquals(targetTop - gap, p.height, 0f)
        assertTrue(p.height < ph && p.height >= minH)
        assertTrue(p.y + p.height <= targetTop - gap)
        assertEquals(margin, p.x, 0f)
        assertTrue(p.aboveTarget)
    }

    @Test fun aLowTargetWithNoRoomForEvenTheMinimumFallsBackToTheBottom() {
        // Only 88dp above the controls, less than the minimum, so covering them is the last resort.
        val p = place(left = false, TutorialTarget.Bottom, lowHeight = 700f)
        assertEquals(h - margin - ph, p.y, 0f)
        assertEquals(ph, p.height, 0f)
        assertFalse(p.aboveTarget)
    }

    @Test fun buttonsPutTheMainButtonNearestTheThumb() {
        // Right-handed: Skip then main, so main is far right. Left-handed: main then Skip.
        assertEquals(listOf("Skip", "Next"), HandOrder.arrange(listOf("Next", "Skip"), leftHanded = false))
        assertEquals(listOf("Next", "Skip"), HandOrder.arrange(listOf("Next", "Skip"), leftHanded = true))
    }

    @Test fun everyStepNamesWhereItsTargetIs() {
        val basics = tutorialSteps(TutorialStore.BASICS)
        assertEquals(TutorialTarget.Middle, basics.single { it.title == "App options" }.target)
        assertTrue(basics.filter { it.title != "App options" }.all { it.target == TutorialTarget.Bottom })
        val tags = tutorialSteps(TutorialStore.TAG_EDITOR)
        assertEquals(TutorialTarget.Middle, tags.single { it.title == "What's in the tag" }.target)
        assertTrue(tags.filter { it.title != "What's in the tag" }.all { it.target == TutorialTarget.Bottom })
    }
}
