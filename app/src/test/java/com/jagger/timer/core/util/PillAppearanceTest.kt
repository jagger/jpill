// SPDX-License-Identifier: GPL-3.0-or-later
package com.jagger.timer.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PillAppearanceTest {
    @Test fun presetUnitsAreOfferedAsIs() {
        assertEquals(PillAppearance.units, PillAppearance.unitOptions("mg"))
        assertEquals(PillAppearance.units, PillAppearance.unitOptions(""))
    }

    @Test fun catalogUnitOutsidePresetsStillShows() {
        val opts = PillAppearance.unitOptions("g")
        assertTrue("g" in opts)
        assertEquals("other", opts.last())
        assertEquals(PillAppearance.units.size + 1, opts.size)
    }

}
