package com.lz.solver.material

import com.lz.solver.material.Nds2024Decking.Member
import com.lz.solver.material.Nds2024Decking.Selection
import com.lz.solver.material.Nds2024Decking.Surfacing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * NDS 2024 Table 4E (decking) selection and adjustment factors. Expected values are read from the printed 2024
 * Supplement pages (Table 4E rows and Adjustment Factors page) and NDS 4.2.5.2 / 4.3.6.4, not from the code under test.
 */
class Nds2024DeckingTest {

    private fun blocks(block: () -> Unit): String {
        try { block() } catch (e: CodeDataBlockedException) { return e.message ?: "" }
        fail("expected CodeDataBlockedException"); return ""
    }

    private fun m(t: Double, w: Double, rep: Boolean, wide: Boolean = true) = Member(t, w, wide, rep)
    private fun vals(r: Nds2024Decking.Resolved) = listOf(r.fb, r.e, r.eMin, r.specificGravity)

    @Test
    fun `single and repetitive Fb columns, with Cr already included`() {
        // Coast Sitka Spruce (NLGA) Select 2"-4" thick: Fb 1,250, (Fb)(Cr) 1,450, Fc-perp 455, E 1,700,000, Emin 620,000, G 0.43
        val s = Selection("Coast Sitka Spruce", "Select")
        val single = Nds2024Decking.resolve(s, m(4.0, 6.0, rep = false), wetService = false)
        val rep = Nds2024Decking.resolve(s, m(4.0, 6.0, rep = true), wetService = false)
        assertEquals(listOf(1250.0, 1_700_000.0, 620_000.0, 0.43), vals(single))
        assertEquals(listOf(1450.0, 1_700_000.0, 620_000.0, 0.43), vals(rep))
        assertEquals(455.0, single.fcPerp!!, 0.0)
        // Douglas Fir-Larch: PLIB prints "Select Dex" (6"-8" wide), WWPA prints "Selected" (4"-12" wide), same values
        assertEquals(listOf(2000.0, 1_800_000.0, 660_000.0, 0.50),
            vals(Nds2024Decking.resolve(Selection("Douglas Fir-Larch, Douglas Fir, Western Larch", "Select Dex"), m(4.0, 6.0, true), false)))
        assertEquals(625.0, Nds2024Decking.resolve(Selection("Douglas Fir-Larch, Douglas Fir, Western Larch", "Selected", "WWPA"), m(4.0, 10.0, true), false).fcPerp!!, 0.0)
        // Spruce-Pine-Fir (South), one block for NELMA and WWPA: Commercial 950 / 1,100 / 335 / 1,200,000 / 440,000
        val spfs = Selection("Spruce-Pine-Fir (South)", "Commercial")
        assertEquals(listOf(950.0, 1_200_000.0, 440_000.0, 0.36), vals(Nds2024Decking.resolve(spfs, m(4.0, 8.0, false), false)))
        assertEquals(1100.0, Nds2024Decking.resolve(spfs, m(4.0, 8.0, true), false).fb, 0.0)
        assertEquals(335.0, Nds2024Decking.resolve(Selection("Spruce-Pine-Fir (South)", "Commercial", "NELMA"), m(4.0, 8.0, true), false).fcPerp!!, 0.0)
    }

    @Test
    fun `printed dashes are never filled`() {
        // Balsam Fir Select: single Fb and Fc-perp are dashes; (Fb)(Cr) 1,650; E 1,500,000; Emin 550,000
        val s = Selection("Balsam Fir", "Select")
        assertTrue(blocks { Nds2024Decking.resolve(s, m(4.0, 6.0, rep = false), false) }.contains("single member"))
        val r = Nds2024Decking.resolve(s, m(4.0, 6.0, rep = true), false)
        assertEquals(1650.0, r.fb, 0.0)
        assertNull(r.fcPerp)
        // Redwood Select: single 1,450, (Fb)(Cr) 1,700, Fc-perp dash
        val rw = Nds2024Decking.resolve(Selection("Redwood", "Select"), m(2.0, 6.0, rep = false), false)
        assertEquals(1450.0, rw.fb, 0.0)
        assertNull(rw.fcPerp)
    }

    @Test
    fun `size factor applies to Fb for 2 and 3 inch decking except Redwood`() {
        val s = Selection("Coast Sitka Spruce", "Select")
        assertEquals(1.10, Nds2024Decking.resolve(s, m(2.0, 6.0, true), false).sizeFactorFb, 0.0)
        assertEquals(1.04, Nds2024Decking.resolve(s, m(3.0, 6.0, true), false).sizeFactorFb, 0.0)
        assertEquals(1.0, Nds2024Decking.resolve(s, m(4.0, 6.0, true), false).sizeFactorFb, 0.0)
        // Redwood prints its own 2" thick values: no size factor
        assertEquals(1.0, Nds2024Decking.resolve(Selection("Redwood", "Commercial"), m(2.0, 8.0, true), false).sizeFactorFb, 0.0)
        // a thickness with no printed size factor
        blocks { Nds2024Decking.resolve(s, m(2.5, 6.0, true), false) }
    }

    @Test
    fun `Redwood blocks have their own size cells`() {
        // Deck Heart 2" thick 4" wide: 400 / 450 / Fc-perp 420 / E 900,000 / Emin 330,000 / G 0.37
        val dh = Nds2024Decking.resolve(Selection("Redwood", "Deck Heart"), m(2.0, 4.0, false), false)
        assertEquals(listOf(400.0, 900_000.0, 330_000.0, 0.37), vals(dh))
        assertEquals(420.0, dh.fcPerp!!, 0.0)
        assertEquals(800.0, Nds2024Decking.resolve(Selection("Redwood", "Deck Common"), m(2.0, 6.0, true), false).fb, 0.0)
        blocks { Nds2024Decking.resolve(Selection("Redwood", "Deck Heart"), m(2.0, 6.0, false), false) }   // 4" wide only
        blocks { Nds2024Decking.resolve(Selection("Redwood", "Select"), m(2.0, 4.0, false), false) }        // 6" & wider
        blocks { Nds2024Decking.resolve(Selection("Redwood", "Select"), m(3.0, 6.0, false), false) }        // 2" thick only
    }

    @Test
    fun `member must lie inside the printed size cell`() {
        val pl = Selection("Hem-Fir", "Select Dex")            // PLIB: 2"-4" thick, 6"-8" wide
        Nds2024Decking.resolve(pl, m(3.0, 8.0, true), false)
        blocks { Nds2024Decking.resolve(pl, m(3.0, 10.0, true), false) }
        blocks { Nds2024Decking.resolve(pl, m(3.0, 4.0, true), false) }
        blocks { Nds2024Decking.resolve(pl, m(5.0, 6.0, true), false) }
        // 4" & wider
        Nds2024Decking.resolve(Selection("Hem-Fir (North)", "Commercial"), m(2.0, 14.0, true), false)
        blocks { Nds2024Decking.resolve(Selection("Hem-Fir (North)", "Commercial"), m(2.0, 3.0, true), false) }
    }

    @Test
    fun `load must be on the wide face`() {
        assertTrue(blocks { Nds2024Decking.resolve(Selection("Hem-Fir (North)", "Select"), m(2.0, 6.0, true, wide = false), false) }.contains("wide face"))
    }

    @Test
    fun `wet service factors and the 1150 psi threshold`() {
        val s = Selection("Coast Sitka Spruce", "Commercial")      // single 1,050, repetitive 1,200, Fc-perp 455 (Commercial 4" & wider)
        fun cm(t: Double, rep: Boolean) = Nds2024Decking.resolve(s, m(t, 6.0, rep), true).wetService
        // 2": 1,050 x 1.10 = 1,155 > 1,150 -> 0.85 ; 3": 1,050 x 1.04 = 1,092 -> 1.0 ; 4": 1,050 -> 1.0
        assertEquals(0.85, cm(2.0, false).fb, 0.0)
        assertEquals(1.0, cm(3.0, false).fb, 0.0)
        assertEquals(1.0, cm(4.0, false).fb, 0.0)
        // repetitive, 3": 1,200 x 1.04 = 1,248 > 1,150 -> 0.85
        assertEquals(0.85, cm(3.0, true).fb, 0.0)
        val w = cm(4.0, true)
        assertEquals(listOf(0.67, 0.9, 0.9), listOf(w.fcPerp, w.e, w.eMin))
        // dry service takes no CM
        val d = Nds2024Decking.resolve(s, m(2.0, 6.0, true), false).wetService
        assertEquals(listOf(1.0, 1.0, 1.0, 1.0), listOf(d.fb, d.fcPerp, d.e, d.eMin))
    }

    @Test
    fun `Southern Pine surfaced dry and green blocks`() {
        val dry = Selection("Southern Pine", "Select", surfacing = Surfacing.SURFACED_DRY)
        val green = Selection("Southern Pine", "Select", surfacing = Surfacing.SURFACED_GREEN)
        assertTrue(blocks { Nds2024Decking.resolve(Selection("Southern Pine", "Select"), m(4.0, 6.0, true), false) }.contains("surfaced"))
        // surfaced dry Select: 1,400 / 1,650 / Fc-perp 565 / E 1,600,000 / Emin 580,000 / G 0.55
        val d = Nds2024Decking.resolve(dry, m(2.0, 6.0, true), false)
        assertEquals(listOf(1650.0, 1_600_000.0, 580_000.0, 0.55), vals(d))
        assertEquals(565.0, d.fcPerp!!, 0.0)
        assertEquals(1.10, d.sizeFactorFb, 0.0)
        // surfaced green Select 2-1/2"-4" thick: 1,150 / 1,300 / 375 / 1,400,000 / 510,000
        val g = Nds2024Decking.resolve(green, m(3.0, 6.0, false), true)
        assertEquals(listOf(1150.0, 1_400_000.0, 510_000.0, 0.55), vals(g))
        assertEquals(375.0, g.fcPerp!!, 0.0)
        assertEquals(listOf(1.0, 1.0, 1.0, 1.0), listOf(g.wetService.fb, g.wetService.fcPerp, g.wetService.e, g.wetService.eMin))
        // wet service on surfaced dry: use the surfaced green block, no CM
        val w = Nds2024Decking.resolve(dry, m(4.0, 6.0, true), true)
        assertTrue(w.usedSurfacedGreenForWetService)
        assertEquals(listOf(1300.0, 1_400_000.0, 510_000.0, 0.55), vals(w))
        assertEquals(375.0, w.fcPerp!!, 0.0)
        assertEquals(listOf(1.0, 1.0, 1.0, 1.0), listOf(w.wetService.fb, w.wetService.fcPerp, w.wetService.e, w.wetService.eMin))
        // 2" thick surfaced dry in wet service: no surfaced green value is printed for 2" thick
        assertTrue(blocks { Nds2024Decking.resolve(dry, m(2.0, 6.0, true), true) }.contains("2-1/2"))
        // a surfacing note on any other species is not printed
        blocks { Nds2024Decking.resolve(Selection("Hem-Fir (North)", "Select", surfacing = Surfacing.SURFACED_DRY), m(2.0, 6.0, true), false) }
    }

    @Test
    fun `unprinted selections are blocked`() {
        blocks { Nds2024Decking.resolve(Selection("Birch", "Select"), m(2.0, 6.0, true), false) }
        blocks { Nds2024Decking.resolve(Selection("Hem-Fir", "Stud"), m(2.0, 6.0, true), false) }
        // Hem-Fir "Select Dex" is PLIB only
        blocks { Nds2024Decking.resolve(Selection("Hem-Fir", "Select Dex", "WWPA"), m(2.0, 6.0, true), false) }
    }
}
