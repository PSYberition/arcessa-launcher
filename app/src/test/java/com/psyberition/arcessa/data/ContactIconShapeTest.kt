package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ContactIconShapeTest {
    @Test fun contactsTakeTheAppIconShapeUnderEverySetting() {
        for (shape in IconShape.entries) {
            for (force in listOf(false, true)) {
                for (coloredCards in listOf(false, true)) {
                    for (large in listOf(false, true)) {
                        val style = IconStyle(large = large, shape = shape, force = force, coloredCards = coloredCards)
                        assertEquals("shape=$shape force=$force coloredCards=$coloredCards large=$large", shape, contactMaskShape(style))
                    }
                }
            }
        }
    }

    @Test fun theDefaultStyleKeepsTheSystemShape() {
        assertEquals(IconShape.System, contactMaskShape(IconStyle()))
    }

    @Test fun changingOnlyTheShapeChangesTheContactShape() {
        val base = IconStyle(shape = IconShape.Circle)
        assertEquals(IconShape.Circle, contactMaskShape(base))
        assertEquals(IconShape.Teardrop, contactMaskShape(base.copy(shape = IconShape.Teardrop)))
        assertEquals(IconShape.Squircle, contactMaskShape(base.copy(shape = IconShape.Squircle, force = true)))
    }
}
