package com.lz.solver.material

import com.lz.solver.material.Nds2024NonNorthAmerican.Member
import com.lz.solver.material.Nds2024NonNorthAmerican.Selection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * NDS 2024 Table 4F (non-North American dimension lumber) selection and adjustment factors. Expected values are read from
 * the printed 2024 Supplement pages (Table 4F rows, footnotes and Adjustment Factors page), not from the code under test.
 */
class Nds2024NonNorthAmericanTest {

    private val austrian = "AUSTRIAN SPRUCE - Austria & The Czech Republic"
    private val larch = "DOUGLAS FIR/EUROPEAN LARCH - Austria, The Czech Republic, & Bavaria"

    private fun blocks(block: () -> Unit): String {
        try { block() } catch (e: CodeDataBlockedException) { return e.message ?: "" }
        fail("expected CodeDataBlockedException"); return ""
    }

    private fun r(species: String, grade: String, t: Double, w: Double, wet: Boolean = false, flat: Boolean = false,
                  rep: Boolean = false, germanyOk: Boolean = false) =
        Nds2024NonNorthAmerican.resolve(Selection(species, grade, germanyOk), Member(t, w, flat, rep), wet)

    private fun vals(x: Nds2024NonNorthAmerican.Resolved) =
        listOf(x.fb, x.ft, x.fv, x.fcPerp, x.fc, x.e, x.eMin, x.specificGravity)

    private fun cf(x: Nds2024NonNorthAmerican.Resolved) = listOf(x.cfFb, x.cfFt, x.cfFc)

    @Test
    fun `rows are read as printed`() {
        assertEquals(listOf(1500.0, 675.0, 175.0, 260.0, 1250.0, 1_700_000.0, 620_000.0, 0.43), vals(r(austrian, "Select Structural", 2.0, 4.0)))
        assertEquals(listOf(525.0, 225.0, 175.0, 260.0, 625.0, 1_300_000.0, 470_000.0, 0.43), vals(r(austrian, "No. 3", 2.0, 4.0)))
        assertEquals(listOf(525.0, 225.0, 175.0, 260.0, 625.0, 1_300_000.0, 470_000.0, 0.43), vals(r(austrian, "No.3", 2.0, 4.0)))
        assertEquals(listOf(725.0, 325.0, 175.0, 260.0, 675.0, 1_300_000.0, 470_000.0, 0.43), vals(r(austrian, "Stud", 2.0, 4.0)))
        assertEquals(listOf(1050.0, 475.0, 175.0, 260.0, 1300.0, 1_400_000.0, 510_000.0, 0.43), vals(r(austrian, "Construction", 2.0, 4.0)))
        assertEquals(listOf(275.0, 125.0, 175.0, 260.0, 725.0, 1_200_000.0, 440_000.0, 0.43), vals(r(austrian, "Utility", 2.0, 4.0)))
        // another block: Douglas Fir - France & Germany
        assertEquals(listOf(1500.0, 675.0, 205.0, 540.0, 1250.0, 1_900_000.0, 690_000.0, 0.48),
            vals(r("DOUGLAS FIR - France & Germany", "Select Structural", 2.0, 4.0)))
        assertEquals(listOf(475.0, 225.0, 205.0, 540.0, 600.0, 1_300_000.0, 470_000.0, 0.48),
            vals(r("douglas fir - france & germany", "No. 3", 2.0, 4.0)))
    }

    @Test
    fun `size factors for the Select Structural to No 3 grades`() {
        // Printed Size Factors CF: Fb (2" and 3" thick / 4" thick), Ft, Fc
        val fb23 = mapOf(4.0 to 1.5, 5.0 to 1.4, 6.0 to 1.3, 8.0 to 1.2, 10.0 to 1.1, 12.0 to 1.0, 14.0 to 0.9, 16.0 to 0.9)
        val fb4 = mapOf(4.0 to 1.5, 5.0 to 1.4, 6.0 to 1.3, 8.0 to 1.3, 10.0 to 1.2, 12.0 to 1.1, 14.0 to 1.0)
        val ft = mapOf(4.0 to 1.5, 5.0 to 1.4, 6.0 to 1.3, 8.0 to 1.2, 10.0 to 1.1, 12.0 to 1.0, 14.0 to 0.9, 16.0 to 0.9)
        val fc = mapOf(4.0 to 1.15, 5.0 to 1.1, 6.0 to 1.1, 8.0 to 1.05, 10.0 to 1.0, 12.0 to 1.0, 14.0 to 0.9, 16.0 to 0.9)
        for ((w, v) in fb23) assertEquals("Fb 2x$w", v, r(austrian, "No. 2", 2.0, w).cfFb, 0.0)
        for ((w, v) in fb23) assertEquals("Fb 3x$w", v, r(austrian, "No. 1", 3.0, w).cfFb, 0.0)
        for ((w, v) in fb4) assertEquals("Fb 4x$w", v, r(austrian, "Select Structural", 4.0, w).cfFb, 0.0)
        for ((w, v) in ft) assertEquals("Ft 2x$w", v, r(austrian, "No. 2", 2.0, w).cfFt, 0.0)
        for ((w, v) in fc) assertEquals("Fc 2x$w", v, r(austrian, "No. 2", 2.0, w).cfFc, 0.0)
        assertEquals(listOf(1.5, 1.5, 1.15), cf(r(austrian, "Select Structural", 2.0, 2.0)))   // 2", 3" and 4" widths
        assertEquals(listOf(1.5, 1.5, 1.15), cf(r(austrian, "Select Structural", 2.0, 3.0)))
        // not printed widths
        blocks { r(austrian, "No. 2", 2.0, 7.0) }
        blocks { r(austrian, "No. 2", 2.0, 9.0) }
        blocks { r(austrian, "No. 2", 2.0, 15.0) }
        blocks { r(austrian, "No. 2", 5.0, 8.0) }       // thickness other than 2", 3", 4"
    }

    @Test
    fun `Stud Construction Standard and Utility size factors`() {
        // Stud: 2", 3", 4" widths 1.1 / 1.1 / 1.05 ; 5" and 6" 1.0
        assertEquals(listOf(1.1, 1.1, 1.05), cf(r(austrian, "Stud", 2.0, 4.0)))
        assertEquals(listOf(1.1, 1.1, 1.05), cf(r(austrian, "Stud", 3.0, 3.0)))
        assertEquals(listOf(1.0, 1.0, 1.0), cf(r(austrian, "Stud", 2.0, 5.0)))
        assertEquals(listOf(1.0, 1.0, 1.0), cf(r(austrian, "Stud", 2.0, 6.0)))
        // Stud 8" and wider: No. 3 values and No. 3 size factors (2x8: 1.2 / 1.2 / 1.05)
        val s8 = r(austrian, "Stud", 2.0, 8.0)
        assertTrue(s8.studUsedNo3)
        assertEquals(listOf(525.0, 225.0, 175.0, 260.0, 625.0), listOf(s8.fb, s8.ft, s8.fv, s8.fcPerp, s8.fc))
        assertEquals(listOf(1.2, 1.2, 1.05), cf(s8))
        assertFalse(r(austrian, "Stud", 2.0, 6.0).studUsedNo3)
        // Construction and Standard: 1.0 for 2", 3", 4" widths; wider is outside the printed "2" - 4" wide" size cell
        assertEquals(listOf(1.0, 1.0, 1.0), cf(r(austrian, "Construction", 2.0, 4.0)))
        assertEquals(listOf(1.0, 1.0, 1.0), cf(r(austrian, "Standard", 4.0, 4.0)))
        blocks { r(austrian, "Construction", 2.0, 6.0) }
        blocks { r(austrian, "Standard", 2.0, 5.0) }
        // Utility: 4" wide 1.0 ; 2" and 3" wide 0.4 / 0.4 / 0.6 (no 4" thick Fb value printed)
        assertEquals(listOf(1.0, 1.0, 1.0), cf(r(austrian, "Utility", 2.0, 4.0)))
        assertEquals(listOf(1.0, 1.0, 1.0), cf(r(austrian, "Utility", 4.0, 4.0)))
        assertEquals(listOf(0.4, 0.4, 0.6), cf(r(austrian, "Utility", 2.0, 3.0)))
        assertEquals(listOf(0.4, 0.4, 0.6), cf(r(austrian, "Utility", 3.0, 2.0)))
        blocks { r(austrian, "Utility", 4.0, 3.0) }
        blocks { r(austrian, "Utility", 2.0, 6.0) }
    }

    @Test
    fun `footnote 2 Douglas Fir and European Larch is 2x4 only with no size factor`() {
        val x = r(larch, "Select Structural", 2.0, 4.0)
        assertEquals(listOf(1900.0, 850.0, 195.0, 440.0, 1400.0, 1_800_000.0, 660_000.0, 0.48), vals(x))
        assertEquals(listOf(1.0, 1.0, 1.0), cf(x))
        assertEquals(1000.0, r(larch, "Construction", 2.0, 4.0).fb, 0.0)
        assertTrue(blocks { r(larch, "Select Structural", 2.0, 6.0) }.contains("2x4"))
        blocks { r(larch, "Select Structural", 3.0, 4.0) }
        blocks { r(larch, "No. 2", 4.0, 4.0) }
        blocks { r(larch, "Stud", 2.0, 3.0) }
    }

    @Test
    fun `footnote 4 Scots Pine Germany needs the origin confirmed`() {
        val germany = Nds2024Table4F.rows.first { 4 in it.footnotes }.species
        assertTrue(blocks { r(germany, "Select Structural", 2.0, 4.0) }.contains("Baden-Wurttemburg"))
        val x = r(germany, "Select Structural", 2.0, 4.0, germanyOk = true)
        assertEquals(germany, x.row.species)
        // other Scots Pine blocks carry no such footnote
        val finland = Nds2024Table4F.rows.first { it.species.startsWith("SCOTS PINE - Finland") }.species
        r(finland, "Select Structural", 2.0, 4.0)
    }

    @Test
    fun `flat use factors`() {
        // thickness 2" and 3" / 4"
        val thin = mapOf(4.0 to 1.1, 5.0 to 1.1, 6.0 to 1.15, 8.0 to 1.15, 10.0 to 1.2, 12.0 to 1.2, 14.0 to 1.2)
        val thick = mapOf(4.0 to 1.0, 5.0 to 1.05, 6.0 to 1.05, 8.0 to 1.05, 10.0 to 1.1, 12.0 to 1.1)
        for ((w, v) in thin) assertEquals("2x$w", v, Nds2024NonNorthAmerican.flatUseCfu(2.0, w), 0.0)
        for ((w, v) in thin) assertEquals("3x$w", v, Nds2024NonNorthAmerican.flatUseCfu(3.0, w), 0.0)
        for ((w, v) in thick) assertEquals("4x$w", v, Nds2024NonNorthAmerican.flatUseCfu(4.0, w), 0.0)
        assertEquals(1.0, Nds2024NonNorthAmerican.flatUseCfu(2.0, 2.0), 0.0)
        assertEquals(1.0, Nds2024NonNorthAmerican.flatUseCfu(3.0, 3.0), 0.0)
        blocks { Nds2024NonNorthAmerican.flatUseCfu(4.0, 3.0) }      // "—" in the 4" thickness column
        blocks { Nds2024NonNorthAmerican.flatUseCfu(2.0, 7.0) }
        // used in a resolve: only when flatwise
        assertEquals(1.0, r(austrian, "No. 2", 2.0, 6.0).cfuFb, 0.0)
        assertEquals(1.15, r(austrian, "No. 2", 2.0, 6.0, flat = true).cfuFb, 0.0)
    }

    @Test
    fun `repetitive member factor is the user's input`() {
        assertEquals(1.15, r(austrian, "No. 2", 2.0, 6.0, rep = true).crFb, 0.0)
        assertEquals(1.0, r(austrian, "No. 2", 2.0, 6.0, rep = false).crFb, 0.0)
    }

    @Test
    fun `wet service factors and the size-factor thresholds`() {
        val dry = r(austrian, "Select Structural", 2.0, 4.0).wetService
        assertEquals(listOf(1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0), listOf(dry.fb, dry.ft, dry.fv, dry.fcPerp, dry.fc, dry.e, dry.eMin))
        // Select Structural 2x4: Fb 1,500 x 1.5 = 2,250 > 1,150 -> 0.85 ; Fc 1,250 x 1.15 = 1,437.5 > 750 -> 0.8
        val a = r(austrian, "Select Structural", 2.0, 4.0, wet = true).wetService
        assertEquals(listOf(0.85, 1.0, 0.97, 0.67, 0.8, 0.9, 0.9), listOf(a.fb, a.ft, a.fv, a.fcPerp, a.fc, a.e, a.eMin))
        // Stud 2x4: Fb 725 x 1.1 = 797.5 <= 1,150 -> 1.0 ; Fc 675 x 1.05 = 708.75 <= 750 -> 1.0
        val b = r(austrian, "Stud", 2.0, 4.0, wet = true).wetService
        assertEquals(listOf(1.0, 1.0), listOf(b.fb, b.fc))
        // No. 3 2x4: Fb 525 x 1.5 = 787.5 -> 1.0 ; Fc 625 x 1.15 = 718.75 -> 1.0
        val c = r(austrian, "No. 3", 2.0, 4.0, wet = true).wetService
        assertEquals(listOf(1.0, 1.0), listOf(c.fb, c.fc))
        // Construction 2x4: Fb 1,050 x 1.0 <= 1,150 -> 1.0 ; Fc 1,300 x 1.0 > 750 -> 0.8
        val d = r(austrian, "Construction", 2.0, 4.0, wet = true).wetService
        assertEquals(listOf(1.0, 0.8), listOf(d.fb, d.fc))
        // Utility 2x3: Fb 275 x 0.4 = 110 -> 1.0 ; Fc 725 x 0.6 = 435 -> 1.0
        val e = r(austrian, "Utility", 2.0, 3.0, wet = true).wetService
        assertEquals(listOf(1.0, 1.0), listOf(e.fb, e.fc))
        // Select Structural 2x14: Fb 1,500 x 0.9 = 1,350 > 1,150 -> 0.85
        assertEquals(0.85, r(austrian, "Select Structural", 2.0, 14.0, wet = true).wetService.fb, 0.0)
        // No. 1 2x12: 1,000 x 1.0 <= 1,150 -> 1.0
        assertEquals(1.0, r(austrian, "No. 1", 2.0, 12.0, wet = true).wetService.fb, 0.0)
        // the test uses (Fb)(CF), not Fb alone: No. 1 Fb 1,000 <= 1,150 but 1,000 x 1.5 (2x4) = 1,500 > 1,150 -> 0.85
        assertEquals(0.85, r(austrian, "No. 1", 2.0, 4.0, wet = true).wetService.fb, 0.0)
    }

    @Test
    fun `unprinted selections are blocked`() {
        blocks { r("BIRCH - Nowhere", "Select Structural", 2.0, 4.0) }
        blocks { r(austrian, "Select", 2.0, 4.0) }
        blocks { r(austrian, "No.1 & Btr", 2.0, 4.0) }
    }
}
