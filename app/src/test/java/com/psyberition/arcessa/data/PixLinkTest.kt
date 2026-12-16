package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** The Icon pack dialog's "Try Pix Material Expressive" link. */
class PixLinkTest {
    @Test fun thePixLinkIsThePlayStoreListingOfPixMaterialExpressiveIcons() {
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.pashapuma.pix.material.you.iconpack",
            IconPacks.PIX_MATERIAL_EXPRESSIVE_URL,
        )
    }
}
