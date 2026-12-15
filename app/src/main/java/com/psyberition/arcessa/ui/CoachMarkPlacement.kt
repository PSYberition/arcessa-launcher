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

/**
 * A tutorial popup's place inside its area, in pixels from the area's top-left. [height] is the height the
 * popup should use: its measured height, or less when it has to shrink to stay clear of its target.
 */
data class CoachMarkPlacement(
    val x: Float,
    val y: Float,
    val aboveTarget: Boolean,
    val height: Float = 0f,
    /** True when the popup sits just below its target, so its top edge (not its bottom edge) is pinned. */
    val belowTarget: Boolean = false,
)

/**
 * The one placement rule for every tutorial popup and coach mark.
 * - Across: the popup hugs the thumb side, right for right-handed users and left for left-handed ones.
 * - Down: it sits at the bottom by default. If that spot would cover the element the step explains
 *   (a low target, or a middle one that reaches down), it moves to just above that element, still on
 *   the thumb side. If there isn't room above, it goes just below the element instead.
 * - If neither fits at full height, the popup shrinks to the room above the element (or, failing that,
 *   below it), down to [minHeight], and its text scrolls inside. Only when even [minHeight] won't fit
 *   on either side does it stay at the bottom and cover the element.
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
    /** The shortest the popup may be shrunk to while staying clear of its target. */
    minHeight: Float = 0f,
): CoachMarkPlacement {
    val x = if (leftHanded) margin else (areaWidth - margin - popupWidth).coerceAtLeast(margin)
    fun bottom(height: Float) =
        CoachMarkPlacement(x, (areaHeight - margin - height).coerceAtLeast(0f), aboveTarget = false, height = height)
    fun above(top: Float, height: Float) =
        CoachMarkPlacement(x, (top - height).coerceAtLeast(0f), aboveTarget = true, height = height)
    fun below(top: Float, height: Float) =
        CoachMarkPlacement(x, top, aboveTarget = false, height = height, belowTarget = true)

    val bottomY = (areaHeight - margin - popupHeight).coerceAtLeast(0f)
    val band: Pair<Float, Float>? = when (target) {
        TutorialTarget.None, TutorialTarget.Top -> null
        TutorialTarget.Middle -> areaHeight / 3f to areaHeight * 2f / 3f
        TutorialTarget.Bottom -> (areaHeight - lowTargetHeight).coerceIn(0f, areaHeight) to areaHeight
    }
    if (band == null || bottomY + popupHeight + gap <= band.first || bottomY >= band.second + gap) {
        return bottom(popupHeight)
    }
    val aboveBottom = band.first - gap
    val aboveRoom = aboveBottom.coerceAtLeast(0f)
    val belowTop = band.second + gap
    val belowRoom = (areaHeight - margin - belowTop).coerceAtLeast(0f)
    if (aboveRoom >= popupHeight) return above(aboveBottom, popupHeight)
    if (belowRoom >= popupHeight) return below(belowTop, popupHeight)
    // A popup already shorter than the minimum is never shrunk further.
    val floor = minOf(minHeight, popupHeight)
    if (aboveRoom >= floor && aboveRoom > 0f) return above(aboveBottom, aboveRoom)
    if (belowRoom >= floor && belowRoom > 0f) return below(belowTop, belowRoom)
    return bottom(popupHeight)
}
