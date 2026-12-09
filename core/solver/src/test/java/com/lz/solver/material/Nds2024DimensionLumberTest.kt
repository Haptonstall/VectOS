package com.lz.solver.material

import com.lz.solver.material.Nds2024DimensionLumber.Member
import com.lz.solver.material.Nds2024DimensionLumber.Selection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * NDS 2024 Tables 4A and 4B resolution for any printed species. Expected values are read from the printed 2024 Supplement
 * pages (Table 4A / 4B rows, footnotes and Adjustment Factors pages) or worked by hand, not taken from the code under test.
 */
class Nds2024DimensionLumberTest {

    private fun blocks(block: () -> Unit): String {
        try { block() } catch (e: CodeDataBlockedException) { return e.message ?: "" }
        fail("expected CodeDataBlockedException"); return ""
    }

    private fun r(species: String, grade: String, t: Double, w: Double, wet: Boolean = false, flat: Boolean = false,
                  rep: Boolean = false, opt: Boolean = false, agency: String? = null) =
        Nds2024DimensionLumber.resolve(Selection(species, grade, agency), Member(t, w, flat, rep, opt), wet)

    private fun vals(x: Nds2024DimensionLumber.Resolved) = listOf(x.fb, x.ft, x.fv, x.fcPerp, x.fc, x.e, x.eMin, x.specificGravity)

    private fun cf(x: Nds2024DimensionLumber.Resolved) = listOf(x.cfFb, x.cfFt, x.cfFc)

    // ---- Table 4A

    @Test
    fun `Table 4A rows for species the app does not offer`() {
        assertEquals(listOf(1150.0, 625.0, 165.0, 525.0, 1000.0, 1_400_000.0, 510_000.0, 0.47), vals(r("Alaska Cedar", "Select Structural", 2.0, 4.0)))
        assertEquals(listOf(1200.0, 650.0, 160.0, 615.0, 1200.0, 1_400_000.0, 510_000.0, 0.47), vals(r("BALDCYPRESS", "Select Structural", 2.0, 4.0)))
        // printed Hem-Fir (PLIB, WWPA) and Spruce-Pine-Fir (NLGA)
        assertEquals(listOf(1100.0, 725.0, 150.0, 405.0, 1350.0, 1_500_000.0, 550_000.0, 0.43), vals(r("Hem-Fir", "No. 1 & Btr", 2.0, 4.0)))
        assertEquals(listOf(500.0, 300.0, 150.0, 405.0, 725.0, 1_200_000.0, 440_000.0, 0.43), vals(r("hem-fir", "No.3", 2.0, 4.0)))
        assertEquals(listOf(250.0, 150.0, 150.0, 405.0, 850.0, 1_100_000.0, 400_000.0, 0.43), vals(r("Hem-Fir", "Utility", 2.0, 4.0)))
        assertEquals("4A", r("Alaska Cedar", "No. 2", 2.0, 4.0).table)
        // "(North)" and "(South)" blocks are their own species
        assertEquals(1300.0, r("Spruce-Pine-Fir (South)", "Select Structural", 2.0, 4.0).fb, 0.0)
        assertEquals(1300.0, r("HEM-FIR (NORTH)", "Select Structural", 2.0, 4.0).fb, 0.0)
        assertTrue(blocks { r("Birch", "No. 2", 2.0, 4.0) }.contains("no species"))
    }

    @Test
    fun `combined No 1 No 2 grade and No 1 and Btr`() {
        // Spruce-Pine-Fir prints one grade "No. 1/ No. 2": 875/450/135/425/1,150/1.4M/510k
        for (g in listOf("No. 1", "No. 2", "No. 1/ No. 2")) {
            val x = r("Spruce-Pine-Fir", g, 2.0, 4.0)
            assertEquals(g, listOf(875.0, 450.0, 135.0, 425.0, 1150.0, 1_400_000.0, 510_000.0, 0.42), vals(x))
            assertEquals("No. 1/ No. 2", x.gradeUsed)
        }
        assertTrue(r("Spruce-Pine-Fir", "No. 1", 2.0, 4.0).notes.isNotEmpty())
        // a block that prints No. 1 and No. 2 separately has no combined grade
        assertEquals(850.0, r("Hem-Fir", "No. 2", 2.0, 4.0).fb, 0.0)
        assertTrue(r("Hem-Fir", "No. 2", 2.0, 4.0).notes.isEmpty())
        // No. 1 & Btr only where printed
        blocks { r("Alaska Cedar", "No. 1 & Btr", 2.0, 4.0) }
        blocks { r("Spruce-Pine-Fir", "Select", 2.0, 4.0) }
        // Stud is printed for Spruce-Pine-Fir: 675/350/135/425/725
        assertEquals(listOf(675.0, 350.0, 135.0, 425.0, 725.0), r("Spruce-Pine-Fir", "Stud", 2.0, 4.0).let { listOf(it.fb, it.ft, it.fv, it.fcPerp, it.fc) })
    }

    @Test
    fun `Table 4A size cells, Stud and agency`() {
        // Stud 8" and wider: No. 3 values (500/300/150/405/725) and No. 3 size factors (2x8: 1.2 / 1.2 / 1.05)
        val s8 = r("Hem-Fir", "Stud", 2.0, 8.0)
        assertEquals("No. 3", s8.gradeUsed)
        assertEquals(listOf(500.0, 300.0, 150.0, 405.0, 725.0), listOf(s8.fb, s8.ft, s8.fv, s8.fcPerp, s8.fc))
        assertEquals(listOf(1.2, 1.2, 1.05), cf(s8))
        assertEquals("Stud", r("Hem-Fir", "Stud", 2.0, 6.0).gradeUsed)
        // Construction, Standard and Utility only for 2" - 4" wide members
        blocks { r("Hem-Fir", "Utility", 2.0, 6.0) }
        blocks { r("Hem-Fir", "Standard", 2.0, 5.0) }
        // agency, when given, must be printed for the block
        r("Hem-Fir", "No. 2", 2.0, 4.0, agency = "WWPA")
        assertTrue(blocks { r("Hem-Fir", "No. 2", 2.0, 4.0, agency = "NLGA") }.contains("PLIB"))
        blocks { r("Hem-Fir", "No. 2", 5.0, 4.0) }       // thickness
    }

    @Test
    fun `Table 4A factors`() {
        val x = r("Hem-Fir", "Select Structural", 4.0, 10.0, flat = true, rep = true)
        assertEquals(listOf(1.2, 1.1, 1.0), cf(x))          // 4" thick, 10" wide: Fb 1.2, Ft 1.1, Fc 1.0
        assertEquals(1.1, x.cfuFb, 0.0)                      // thickness 4", width 10"
        assertEquals(1.15, x.crFb, 0.0)
        assertEquals(1.0, r("Hem-Fir", "Select Structural", 2.0, 10.0).crFb, 0.0)
        assertEquals(1.0, r("Hem-Fir", "Select Structural", 2.0, 10.0).cfuFb, 0.0)
        // wet service: the Fb test is (Fb)(CF) and the Fc test is (Fc)(CF)
        // Alaska Cedar No. 2 2x4: Fb 800 x 1.5 = 1,200 > 1,150 -> 0.85 ; Fc 750 x 1.15 = 862.5 > 750 -> 0.8
        val w = r("Alaska Cedar", "No. 2", 2.0, 4.0, wet = true).wetService
        assertEquals(listOf(0.85, 1.0, 0.97, 0.67, 0.8, 0.9, 0.9), listOf(w.fb, w.ft, w.fv, w.fcPerp, w.fc, w.e, w.eMin))
        // 2x12: 800 x 1.0 <= 1,150 -> 1.0 ; 750 x 1.0 <= 750 -> 1.0
        val w12 = r("Alaska Cedar", "No. 2", 2.0, 12.0, wet = true).wetService
        assertEquals(listOf(1.0, 1.0), listOf(w12.fb, w12.fc))
        val dry = r("Alaska Cedar", "No. 2", 2.0, 4.0).wetService
        assertEquals(listOf(1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0), listOf(dry.fb, dry.ft, dry.fv, dry.fcPerp, dry.fc, dry.e, dry.eMin))
    }

    // ---- Table 4B

    @Test
    fun `Table 4B width rows and grade names`() {
        // Mixed Southern Pine, printed: 12" wide Select Structural 1400/825/175/565/1550/1.6M/580k ; No.2 750/450/... ; 10" wide No.2 800/475/175/565/1300
        assertEquals(listOf(1400.0, 825.0, 175.0, 565.0, 1550.0, 1_600_000.0, 580_000.0, 0.51), vals(r("Mixed Southern Pine", "Select Structural", 2.0, 12.0)))
        assertEquals(listOf(800.0, 475.0, 175.0, 565.0, 1300.0, 1_400_000.0, 510_000.0, 0.51), vals(r("MIXED SOUTHERN PINE", "No. 2", 2.0, 10.0)))
        assertEquals(listOf(2050.0, 1200.0, 175.0, 565.0, 1800.0, 1_600_000.0, 580_000.0, 0.51), vals(r("Mixed Southern Pine", "Select Structural", 3.0, 3.0)))
        assertEquals(listOf(1850.0, 1100.0, 175.0, 565.0, 1700.0, 1_600_000.0, 580_000.0, 0.51), vals(r("Mixed Southern Pine", "Select Structural", 2.0, 5.0)))
        assertEquals(1850.0, r("Mixed Southern Pine", "Select Structural", 2.0, 6.0).fb, 0.0)
        assertEquals(1750.0, r("Mixed Southern Pine", "Select Structural", 2.0, 8.0).fb, 0.0)
        // No.3 and Stud
        for (g in listOf("No. 3", "Stud", "No.3 and Stud")) assertEquals(g, 450.0, r("Mixed Southern Pine", g, 2.0, 12.0).fb, 0.0)
        assertEquals("No.3 and Stud", r("Mixed Southern Pine", "Stud", 2.0, 12.0).gradeUsed)
        // Southern Pine has Dense and Non-Dense grades; Mixed Southern Pine does not
        assertEquals("4B", r("Southern Pine", "Dense Select Structural", 2.0, 4.0).table)
        blocks { r("Mixed Southern Pine", "Dense Select Structural", 2.0, 4.0) }
        blocks { r("Southern Pine", "Dense Structural 86", 2.0, 4.0) }       // no 2024 Table 4B row
        // not printed widths
        blocks { r("Mixed Southern Pine", "No. 2", 2.0, 7.0) }
        blocks { r("Mixed Southern Pine", "No. 2", 2.0, 9.0) }
        blocks { r("Mixed Southern Pine", "No. 2", 2.0, 15.0) }
        // agency
        r("Mixed Southern Pine", "No. 2", 2.0, 4.0, agency = "SPIB")
        blocks { r("Mixed Southern Pine", "No. 2", 2.0, 4.0, agency = "NLGA") }
    }

    @Test
    fun `Table 4B Construction Standard Utility`() {
        // Mixed Southern Pine Construction (4" wide) 875/500/175/565/1600/1.3M/470k
        assertEquals(listOf(875.0, 500.0, 175.0, 565.0, 1600.0, 1_300_000.0, 470_000.0, 0.51), vals(r("Mixed Southern Pine", "Construction", 2.0, 4.0)))
        assertEquals(875.0, r("Mixed Southern Pine", "Construction", 2.0, 3.0).fb, 0.0)
        blocks { r("Mixed Southern Pine", "Construction", 2.0, 6.0) }
        blocks { r("Mixed Southern Pine", "Utility", 2.0, 8.0) }
    }

    @Test
    fun `Table 4B size factors`() {
        // tabulated values already include size: no CF
        val x = r("Mixed Southern Pine", "No. 2", 2.0, 10.0)
        assertEquals(listOf(1.0, 1.0, 1.0), cf(x))
        // wider than 12": the 12" wide values times 0.9 on Fb, Ft and Fc
        val w = r("Mixed Southern Pine", "No. 2", 2.0, 14.0)
        assertEquals(750.0, w.fb, 0.0)                 // 12" wide No.2: 750/450/175/565/1250
        assertEquals(listOf(0.9, 0.9, 0.9), cf(w))
        assertEquals(listOf(0.9, 0.9, 0.9), cf(r("Mixed Southern Pine", "No. 2", 3.0, 16.0)))
        // optional CF 1.1 on Fb for 4" thick 8"-12" wide lumber, only when asked
        assertEquals(listOf(1.1, 1.0, 1.0), cf(r("Mixed Southern Pine", "No. 2", 4.0, 8.0, opt = true)))
        assertEquals(listOf(1.0, 1.0, 1.0), cf(r("Mixed Southern Pine", "No. 2", 4.0, 8.0)))
        blocks { r("Mixed Southern Pine", "No. 2", 2.0, 8.0, opt = true) }       // 2" thick
        blocks { r("Mixed Southern Pine", "No. 2", 4.0, 6.0, opt = true) }       // narrower than 8"
        blocks { r("Mixed Southern Pine", "No. 2", 4.0, 14.0, opt = true) }      // combined with 0.9 is not settled
    }

    @Test
    fun `Table 4B wet service tests`() {
        // No.2 2"-4" Mixed Southern Pine: Fb 1,100, Fc 1,450. (Fb)(CF) 1,100 <= 1,150 -> 1.0 ; Fc 1,450 > 750 -> 0.8
        val a = r("Mixed Southern Pine", "No.2", 2.0, 4.0, wet = true).wetService
        assertEquals(listOf(1.0, 0.8), listOf(a.fb, a.fc))
        // 12" wide No.3 and Stud Fb 450, Fc 725 <= 750 -> both 1.0
        val b = r("Mixed Southern Pine", "No.3 and Stud", 2.0, 12.0, wet = true).wetService
        assertEquals(listOf(1.0, 1.0), listOf(b.fb, b.fc))
        // 14" wide No.3 and Stud: the Fc test uses the tabulated Fc (725), not 725 x 0.9
        assertEquals(1.0, r("Mixed Southern Pine", "No.3 and Stud", 2.0, 14.0, wet = true).wetService.fc, 0.0)
        // Select Structural 2x4: Fb 2,050 > 1,150 -> 0.85
        assertEquals(0.85, r("Mixed Southern Pine", "Select Structural", 2.0, 4.0, wet = true).wetService.fb, 0.0)
        // the Fb test includes the optional 1.1: printed 8" wide No.3 and Stud Fb 525 x 1.1 = 577.5 <= 1,150 -> 1.0
        assertEquals(1.0, r("Mixed Southern Pine", "No.3 and Stud", 4.0, 8.0, wet = true, opt = true).wetService.fb, 0.0)
    }

    @Test
    fun `Spruce Pine is derived from Mixed Southern Pine`() {
        // 2"-4" Select Structural: 1550/925/170/410/1400/1.3M/480k (hand worked), no specific gravity
        val x = r("Spruce Pine", "Select Structural", 2.0, 4.0)
        assertEquals(listOf(1550.0, 925.0, 170.0, 410.0, 1400.0, 1_300_000.0, 480_000.0), listOf(x.fb, x.ft, x.fv, x.fcPerp, x.fc, x.e, x.eMin))
        assertNull(x.specificGravity)
        assertEquals("4B", x.table)
        assertEquals("SPRUCE PINE", x.species)
        assertTrue(x.notes.any { it.contains("Spruce Pine") })
        // 5"-6" wide No.1 (1300/750/175/565/1550/1.5M/550k): 1000/575/170/410/1200/1.2M/450k
        assertEquals(listOf(1000.0, 575.0, 170.0, 410.0, 1200.0, 1_200_000.0, 450_000.0),
            r("Spruce Pine", "No.1", 2.0, 6.0).let { listOf(it.fb, it.ft, it.fv, it.fcPerp, it.fc, it.e, it.eMin) })
        // wet service: Fb 1,550 > 1,150 -> 0.85 ; Fc 1,400 > 750 -> 0.8 ; No.3 and Stud 2"-4" Fb 500 -> 1.0, Fc 650 -> 1.0
        val w = r("Spruce Pine", "Select Structural", 2.0, 4.0, wet = true).wetService
        assertEquals(listOf(0.85, 0.8), listOf(w.fb, w.fc))
        val w2 = r("Spruce Pine", "Stud", 2.0, 4.0, wet = true).wetService
        assertEquals(listOf(1.0, 1.0), listOf(w2.fb, w2.fc))
        blocks { r("Spruce Pine", "Dense Select Structural", 2.0, 4.0) }
    }
}
