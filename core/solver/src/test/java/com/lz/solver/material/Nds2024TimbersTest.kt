package com.lz.solver.material

import com.lz.solver.material.Nds2024Timbers.SizeClass
import com.lz.solver.material.Nds2024Timbers.Selection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * NDS 2024 Table 4D (timbers) selection and adjustment factors. Expected values are read from the printed 2024
 * Supplement pages (Table 4D rows and Adjustment Factors page), or hand-calculated, not taken from the code under test.
 */
class Nds2024TimbersTest {

    private val bs = SizeClass.BEAMS_AND_STRINGERS
    private val pt = SizeClass.POSTS_AND_TIMBERS
    private val big = SizeClass.FIVE_BY_FIVE_AND_LARGER

    private fun blocks(block: () -> Unit): String {
        try { block() } catch (e: CodeDataBlockedException) { return e.message ?: "" }
        fail("expected CodeDataBlockedException"); return ""
    }

    private fun v(s: Selection) = Nds2024Timbers.design(s).let {
        listOf(it.fb, it.ft, it.fv, it.fcPerp, it.fc, it.e, it.eMin, it.specificGravity)
    }

    @Test
    fun `rows are read as printed`() {
        // Alaska Cedar (PLIB), Beams and Stringers / Posts and Timbers
        assertEquals(listOf(1400.0, 675.0, 155.0, 525.0, 925.0, 1_200_000.0, 440_000.0, 0.47),
            v(Selection("Alaska Cedar", "Select Structural", bs)))
        assertEquals(listOf(625.0, 350.0, 155.0, 525.0, 600.0, 1_000_000.0, 370_000.0, 0.47),
            v(Selection("ALASKA CEDAR", "No.2", pt)))
        // Spruce-Pine-Fir (NLGA) B&S No.1
        assertEquals(listOf(900.0, 450.0, 125.0, 425.0, 625.0, 1_300_000.0, 470_000.0, 0.42),
            v(Selection("SPRUCE-PINE-FIR", "No.1", bs)))
        // Southern Pine (SPIB, wet service) 5x5 and larger: Dense Select Structural and No. 2
        assertEquals(listOf(1750.0, 1200.0, 165.0, 440.0, 1100.0, 1_600_000.0, 580_000.0, 0.55),
            v(Selection("Southern Pine", "Dense Select Structural", big)))
        assertEquals(listOf(850.0, 550.0, 165.0, 375.0, 525.0, 1_200_000.0, 440_000.0, 0.55),
            v(Selection("Southern Pine", "No. 2", big)))
        // Mixed Southern Pine No.1
        assertEquals(listOf(1350.0, 900.0, 165.0, 375.0, 800.0, 1_300_000.0, 470_000.0, 0.51),
            v(Selection("Mixed Southern Pine", "No.1", big)))
    }

    @Test
    fun `grade spelling and dense grades`() {
        // Douglas Fir-Larch is printed "No. 1" (with a space) while most species print "No.1"; both spellings find the row
        val a = v(Selection("Douglas Fir-Larch, Douglas Fir, Western Larch", "No.1", bs, "WWPA"))
        val b = v(Selection("Douglas Fir-Larch, Douglas Fir, Western Larch", "No. 1", bs, "WWPA"))
        assertEquals(b, a)
        assertEquals(listOf(1350.0, 675.0, 170.0, 625.0, 925.0, 1_600_000.0, 580_000.0, 0.50), a)
        // WWPA Dense No. 1 B&S is a different grade from No. 1
        assertEquals(listOf(1550.0, 775.0, 170.0, 730.0, 1100.0, 1_700_000.0, 620_000.0, 0.50),
            v(Selection("Douglas Fir-Larch, Douglas Fir, Western Larch", "Dense No. 1", bs, "WWPA")))
        // "No. 2 Dense" B&S, WWPA only
        assertEquals(1000.0, Nds2024Timbers.design(Selection("Douglas Fir-Larch, Douglas Fir, Western Larch", "No. 2 Dense", bs, "WWPA")).fb, 0.0)
        // the Southern Pine 86/72/65 grades are printed in Table 4D
        assertEquals(2100.0, Nds2024Timbers.design(Selection("Southern Pine", "Dense Select Structural 86", big)).fb, 0.0)
        assertEquals(1050.0, Nds2024Timbers.design(Selection("Southern Pine", "Dense Select Structural 65", big)).ft, 0.0)
    }

    @Test
    fun `species printed as separate agency row sets need the agency`() {
        val sitka = { agency: String? -> Selection("Sitka Spruce", "No.2", bs, agency) }
        assertTrue(blocks { Nds2024Timbers.design(sitka(null)) }.contains("agency"))
        // Sitka Spruce No.2 B&S: PLIB E 1,000,000 / Emin 370,000; WWPA E 1,100,000 / Emin 400,000
        assertEquals(listOf(1_000_000.0, 370_000.0), Nds2024Timbers.design(sitka("PLIB")).let { listOf(it.e, it.eMin) })
        assertEquals(listOf(1_100_000.0, 400_000.0), Nds2024Timbers.design(sitka("WWPA")).let { listOf(it.e, it.eMin) })
        // single-agency species: agency optional, but a wrong agency is blocked
        assertEquals(0.47, Nds2024Timbers.design(Selection("Alaska Cedar", "No.1", bs, "PLIB")).specificGravity, 0.0)
        blocks { Nds2024Timbers.design(Selection("Alaska Cedar", "No.1", bs, "WWPA")) }
        // Douglas Fir-Larch: "No. 2 Dense" is printed in the WWPA row set only; PLIB prints No. 2 but no No. 2 Dense
        blocks { Nds2024Timbers.design(Selection("Douglas Fir-Larch, Douglas Fir, Western Larch", "No. 2 Dense", bs, "PLIB")) }
        assertEquals(875.0, Nds2024Timbers.design(Selection("Douglas Fir-Larch, Douglas Fir, Western Larch", "No. 2", bs, "PLIB")).fb, 0.0)
    }

    @Test
    fun `unprinted selections are blocked`() {
        blocks { Nds2024Timbers.design(Selection("Birch", "No.1", bs)) }                     // species not in Table 4D
        blocks { Nds2024Timbers.design(Selection("Alaska Cedar", "Stud", bs)) }              // grade not printed
        blocks { Nds2024Timbers.design(Selection("Alaska Cedar", "No.1", big)) }             // wrong size classification
        blocks { Nds2024Timbers.design(Selection("Southern Pine", "No. 1", bs)) }            // Southern Pine only as 5x5 and larger
    }

    @Test
    fun `size factor applies to Fb above 12 inches deep`() {
        // (12/d)^(1/9), hand calculated: d = 14: 0.98302 ; 16: 0.96854 ; 24: 0.92587
        assertEquals(0.98302, Nds2024Timbers.sizeFactorFb(14.0), 5e-6)
        assertEquals(0.96854, Nds2024Timbers.sizeFactorFb(16.0), 5e-6)
        assertEquals(0.92587, Nds2024Timbers.sizeFactorFb(24.0), 5e-6)
        assertEquals(1.0, Nds2024Timbers.sizeFactorFb(12.0), 0.0)
        assertEquals(1.0, Nds2024Timbers.sizeFactorFb(10.0), 0.0)
    }

    @Test
    fun `classification from dimensions follows NDS 4_1_3_3 and 4_1_3_4`() {
        // Posts and Timbers: width not more than 2" greater than thickness; Beams and Stringers: more than 2"
        assertEquals(pt, Nds2024Timbers.classify(5.0, 5.0))
        assertEquals(pt, Nds2024Timbers.classify(5.0, 7.0))     // 7 - 5 = 2, not more than 2
        assertEquals(bs, Nds2024Timbers.classify(5.0, 8.0))
        assertEquals(pt, Nds2024Timbers.classify(6.0, 8.0))
        assertEquals(bs, Nds2024Timbers.classify(6.0, 10.0))
        assertEquals(pt, Nds2024Timbers.classify(8.0, 6.0))     // either order
        assertEquals(bs, Nds2024Timbers.classify(16.0, 8.0))
        assertEquals(pt, Nds2024Timbers.classify(12.0, 12.0))
        blocks { Nds2024Timbers.classify(4.0, 12.0) }           // thinner than 5" nominal is not timber
        // species printed as "5x5 and Larger" are not split; others follow the dimensions
        assertEquals(big, Nds2024Timbers.sizeClassFor("Southern Pine", 6.0, 12.0))
        assertEquals(big, Nds2024Timbers.sizeClassFor("Baldcypress", 5.0, 5.0))
        assertEquals(bs, Nds2024Timbers.sizeClassFor("Alaska Cedar", 6.0, 12.0))
        assertEquals(pt, Nds2024Timbers.sizeClassFor("Alaska Cedar", 6.0, 8.0))
        blocks { Nds2024Timbers.sizeClassFor("Southern Pine", 4.0, 12.0) }
        blocks { Nds2024Timbers.sizeClassFor("Birch", 6.0, 8.0) }
    }

    @Test
    fun `flat use factors by grade for Beams and Stringers only`() {
        fun cfu(grade: String, species: String = "Alaska Cedar", c: SizeClass = bs) =
            Nds2024Timbers.flatUse(Selection(species, grade, c)).let { listOf(it.fb, it.eAndEMin, it.other) }
        assertEquals(listOf(0.86, 1.0, 1.0), cfu("Select Structural"))
        assertEquals(listOf(0.74, 0.90, 1.0), cfu("No.1"))
        assertEquals(listOf(1.0, 1.0, 1.0), cfu("No.2"))
        // "No. 1" spelling of Douglas Fir-Larch B&S
        assertEquals(listOf(0.74, 0.90, 1.0),
            Nds2024Timbers.flatUse(Selection("Douglas Fir-Larch, Douglas Fir, Western Larch", "No. 1", bs, "PLIB")).let { listOf(it.fb, it.eAndEMin, it.other) })
        // not printed for Posts and Timbers, 5x5 and Larger, or the Dense grades
        blocks { cfu("No.1", c = pt) }
        blocks { cfu("No.1", species = "Baldcypress", c = big) }
        blocks { cfu("No. 1", species = "Southern Pine", c = big) }
        blocks { Nds2024Timbers.flatUse(Selection("Douglas Fir-Larch, Douglas Fir, Western Larch", "Dense No. 1", bs, "WWPA")) }
    }

    @Test
    fun `wet service factors`() {
        val dry = Nds2024Timbers.wetService(Selection("Alaska Cedar", "No.1", bs))
        assertEquals(listOf(1.0, 1.0, 1.0, 0.67, 0.91, 1.0, 1.0), listOf(dry.fb, dry.ft, dry.fv, dry.fcPerp, dry.fc, dry.e, dry.eMin))
        // Southern Pine and Mixed Southern Pine: no further adjustment, including Fc-perp and Fc
        for (s in listOf(Selection("Southern Pine", "No. 1", big), Selection("Mixed Southern Pine", "No.2", big))) {
            val w = Nds2024Timbers.wetService(s)
            assertEquals(listOf(1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0), listOf(w.fb, w.ft, w.fv, w.fcPerp, w.fc, w.e, w.eMin))
            assertTrue(Nds2024Timbers.design(s).wetServiceValues)
        }
        assertFalse(Nds2024Timbers.design(Selection("Baldcypress", "No.1", big)).wetServiceValues)
        val bc = Nds2024Timbers.wetService(Selection("Baldcypress", "No.1", big))
        assertEquals(0.67, bc.fcPerp, 0.0)
        assertEquals(0.91, bc.fc, 0.0)
    }
}
