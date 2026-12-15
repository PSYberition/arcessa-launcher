package com.psyberition.arcessa.ui

/** Where on the screen the element a tutorial step explains is, which decides where the popup may sit. */
enum class TutorialTarget {
    /** Nothing in particular (a general step): the popup sits in the bottom thumb corner. */
    None,
    /** Something in the upper part of the screen: the popup stays in the bottom thumb corner. */
    Top,
    /** The middle of the screen, such as the app list: bottom corner unless the popup would cover it. */
    Middle,
    /** Something low, such as the search bar, the dock or the tag banner: the popup sits just above it. */
    Bottom,
}

/** A tutorial popup's place inside its area, in pixels from the area's top-left. */
data class CoachMarkPlacement(val x: Float, val y: Float, val aboveTarget: Boolean)

/**
 * The one placement rule for every tutorial popup and coach mark.
 * - Across: the popup hugs the thumb side, right for right-handed users and left for left-handed ones.
 * - Down: it sits at the bottom by default. If that spot would cover the element the step explains
 *   (a low target, or a middle one that reaches down), it moves to just above that element, still on
 *   the thumb side. If there isn't room above, it goes just below the element instead, and if neither
 *   fits it stays at the bottom.
 */
fun coachMarkPlacement(
    leftHanded: Boolean,
    areaWidth: Float,
    areaHeight: Float,
    popupWidth: Float,
    popupHeight: Float,
    target: TutorialTarget,
    /** For [TutorialTarget.Bottom]: the distance from the area's bottom up to the top of the low element. */
    lowTargetHeight: Float,
    margin: Float,
    gap: Float,
): CoachMarkPlacement {
    val x = if (leftHanded) margin else (areaWidth - margin - popupWidth).coerceAtLeast(margin)
    val bottomY = (areaHeight - margin - popupHeight).coerceAtLeast(0f)
    val band: Pair<Float, Float>? = when (target) {
        TutorialTarget.None, TutorialTarget.Top -> null
        TutorialTarget.Middle -> areaHeight / 3f to areaHeight * 2f / 3f
        TutorialTarget.Bottom -> (areaHeight - lowTargetHeight).coerceIn(0f, areaHeight) to areaHeight
    }
    if (band == null || bottomY + popupHeight + gap <= band.first || bottomY >= band.second + gap) {
        return CoachMarkPlacement(x, bottomY, aboveTarget = false)
    }
    val aboveY = band.first - gap - popupHeight
    if (aboveY >= 0f) return CoachMarkPlacement(x, aboveY, aboveTarget = true)
    val belowY = band.second + gap
    if (belowY + popupHeight <= areaHeight - margin) return CoachMarkPlacement(x, belowY, aboveTarget = false)
    return CoachMarkPlacement(x, bottomY, aboveTarget = false)
}
