package com.lz.solver.material

import com.lz.solver.material.Nds2024CombinedSpecies.Component
import com.lz.solver.material.Nds2024CombinedSpecies.Values
import com.lz.solver.material.Nds2024Decking.Member as DeckMember
import com.lz.solver.material.Nds2024Decking.Selection as DeckSel
import com.lz.solver.material.Nds2024NonNorthAmerican.Member as NnaMember
import com.lz.solver.material.Nds2024NonNorthAmerican.Selection as NnaSel
import com.lz.solver.material.Nds2024Timbers.SizeClass
import com.lz.solver.material.Nds2024Timbers.Selection as TimberSel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * The combined-species rule (lowest value of each property, Table 4A fn 3, 4B fn 4, 4D fn 3, 4E fn 2, 4F fn 3). Expected
 * values are the per-property minima of the printed 2024 Supplement rows, worked by hand.
 */
class Nds2024CombinedSpeciesTest {

    private fun blocks(block: () -> Unit): String {
        try { block() } catch (e: CodeDataBlockedException) { return e.message ?: "" }
        fail("expected CodeDataBlockedException"); return ""
    }

    private fun v(c: Nds2024CombinedSpecies.Combined) = c.values.let { listOf(it.fb, it.ft, it.fv, it.fcPerp, it.fc, it.e, it.eMin, it.specificGravity) }

    private val ac = "ALASKA CEDAR"
    private val ah = "ALASKA HEMLOCK"
    private val ayc = "ALASKA YELLOW CEDAR"

    @Test
    fun `Table 4A takes the lowest of each property independently`() {
        // Select Structural printed: AC 1,150/625/165/525/1,000/1.4M/510k/.47  AH 1,300/825/185/440/1,200/1.7M/620k/.46
        //                            AYC 1,350/800/225/510/1,200/1.5M/550k/.46
        val c = Nds2024CombinedSpecies.combine(listOf(
            Nds2024CombinedSpecies.from4A(ac, "Select Structural"), Nds2024CombinedSpecies.from4A(ah, "Select Structural"),
            Nds2024CombinedSpecies.from4A(ayc, "Select Structural")))
        assertEquals(listOf(1150.0, 625.0, 165.0, 440.0, 1000.0, 1_400_000.0, 510_000.0, 0.46), v(c))
        assertEquals(ac, c.governing["fb"])
        assertEquals(ah, c.governing["fcPerp"])          // the lowest Fc-perp comes from a different species than the lowest Fb
        assertEquals(ah, c.governing["specificGravity"]) // AH and AYC tie at 0.46: the first listed governs
        // No. 2: AC 800/425/165/525/750/1.2M/440k  AH 825/475/185/440/1,050/1.5M/550k  AYC 800/450/225/510/1,000/1.3M/470k
        val c2 = Nds2024CombinedSpecies.combine(listOf(
            Nds2024CombinedSpecies.from4A(ac, "No. 2"), Nds2024CombinedSpecies.from4A(ah, "No. 2"), Nds2024CombinedSpecies.from4A(ayc, "No. 2")))
        assertEquals(listOf(800.0, 425.0, 165.0, 440.0, 750.0, 1_200_000.0, 440_000.0, 0.46), v(c2))
        // two species: AH and AYC Select Structural
        val c3 = Nds2024CombinedSpecies.combine(listOf(
            Nds2024CombinedSpecies.from4A(ah, "Select Structural"), Nds2024CombinedSpecies.from4A(ayc, "Select Structural")))
        assertEquals(listOf(1300.0, 800.0, 185.0, 440.0, 1200.0, 1_500_000.0, 550_000.0, 0.46), v(c3))
        assertEquals(ayc, c3.governing["ft"])
        assertEquals(ayc, c3.governing["e"])
    }

    @Test
    fun `combination needs two distinct species on a common basis`() {
        val a = Nds2024CombinedSpecies.from4A(ac, "Select Structural")
        assertTrue(blocks { Nds2024CombinedSpecies.combine(listOf(a)) }.contains("at least two"))
        assertTrue(blocks { Nds2024CombinedSpecies.combine(listOf(a, a)) }.contains("distinct"))
        // different grades are not a combination of species
        assertTrue(blocks { Nds2024CombinedSpecies.combine(listOf(a, Nds2024CombinedSpecies.from4A(ah, "No. 2"))) }.contains("common basis"))
        // different tables
        assertTrue(blocks {
            Nds2024CombinedSpecies.combine(listOf(a, Nds2024CombinedSpecies.from4B("SOUTHERN PINE", "Select Structural", "2\" - 4\" wide")))
        }.contains("common basis"))
        blocks { Nds2024CombinedSpecies.from4A("BIRCH", "Select Structural") }
    }

    @Test
    fun `a dash is never replaced by the lowest of the other values`() {
        val a = Component("A", Values(fb = 1000.0, ft = 500.0, e = 1_500_000.0), "t")
        val b = Component("B", Values(fb = 900.0, ft = null, e = 1_600_000.0), "t")
        val c = Nds2024CombinedSpecies.combine(listOf(a, b))
        assertEquals(900.0, c.values.fb!!, 0.0)
        assertNull(c.values.ft)
        assertEquals(1_500_000.0, c.values.e!!, 0.0)
        assertNull(c.values.fv)                    // neither prints it
        assertEquals(setOf("fb", "e"), c.governing.keys)
    }

    @Test
    fun `Table 4B Southern Pine with Mixed Southern Pine`() {
        // 2"-4" wide Select Structural: SP 2,350/1,650/175/565/1,900/1.8M/660k/.55  MSP 2,050/1,200/175/565/1,800/1.6M/580k/.51
        val c = Nds2024CombinedSpecies.combine(listOf(
            Nds2024CombinedSpecies.from4B("SOUTHERN PINE", "Select Structural", "2\" - 4\" wide"),
            Nds2024CombinedSpecies.from4B("MIXED SOUTHERN PINE", "Select Structural", "2\" - 4\" wide")))
        assertEquals(listOf(2050.0, 1200.0, 175.0, 565.0, 1800.0, 1_600_000.0, 580_000.0, 0.51), v(c))
        assertEquals("SOUTHERN PINE", c.governing["fv"])    // equal values: the first listed
        // different width classifications are different tabulated rows
        assertTrue(blocks {
            Nds2024CombinedSpecies.combine(listOf(
                Nds2024CombinedSpecies.from4B("SOUTHERN PINE", "Select Structural", "2\" - 4\" wide"),
                Nds2024CombinedSpecies.from4B("MIXED SOUTHERN PINE", "Select Structural", "5\" - 6\" wide")))
        }.contains("common basis"))
    }

    @Test
    fun `Table 4D timbers`() {
        // Beams and Stringers No.1: AC 1,150/475/155/525/775/1.2M/440k/.47  Hem-Fir(N) 1,000/500/135/405/750/1.3M/470k/.46
        //                           SPF 900/450/125/425/625/1.3M/470k/.42
        fun b(sp: String) = Nds2024CombinedSpecies.from4D(TimberSel(sp, "No.1", SizeClass.BEAMS_AND_STRINGERS))
        val c = Nds2024CombinedSpecies.combine(listOf(b("Alaska Cedar"), b("Hem-Fir (North)"), b("Spruce-Pine-Fir")))
        assertEquals(listOf(900.0, 450.0, 125.0, 405.0, 625.0, 1_200_000.0, 440_000.0, 0.42), v(c))
        assertEquals("SPRUCE-PINE-FIR", c.governing["fb"])
        assertEquals("HEM-FIR (NORTH)", c.governing["fcPerp"])
        assertEquals("ALASKA CEDAR", c.governing["e"])
        // Southern Pine with Mixed Southern Pine (both wet service values, 5x5 and larger), No.2:
        // SP 850/550/165/375/525/1.2M/440k/.55  MSP 850/550/165/375/525/1.0M/370k/.51
        val sp = Nds2024CombinedSpecies.from4D(TimberSel("Southern Pine", "No. 2", SizeClass.FIVE_BY_FIVE_AND_LARGER))
        val msp = Nds2024CombinedSpecies.from4D(TimberSel("Mixed Southern Pine", "No.2", SizeClass.FIVE_BY_FIVE_AND_LARGER))
        assertEquals(listOf(850.0, 550.0, 165.0, 375.0, 525.0, 1_000_000.0, 370_000.0, 0.51), v(Nds2024CombinedSpecies.combine(listOf(sp, msp))))
        // Southern Pine is printed as wet service values, Baldcypress is not: same grade and size class, different basis
        assertTrue(blocks {
            Nds2024CombinedSpecies.combine(listOf(
                Nds2024CombinedSpecies.from4D(TimberSel("Baldcypress", "No.1", SizeClass.FIVE_BY_FIVE_AND_LARGER)),
                Nds2024CombinedSpecies.from4D(TimberSel("Southern Pine", "No. 1", SizeClass.FIVE_BY_FIVE_AND_LARGER))))
        }.contains("common basis"))
        // wet service printed values with dry values, or different size classifications, are not combined
        assertTrue(blocks { Nds2024CombinedSpecies.combine(listOf(sp, b("Alaska Cedar"))) }.contains("common basis"))
        assertTrue(blocks {
            Nds2024CombinedSpecies.combine(listOf(b("Alaska Cedar"),
                Nds2024CombinedSpecies.from4D(TimberSel("Alaska Cedar", "No.1", SizeClass.POSTS_AND_TIMBERS))))
        }.contains("distinct"))
        blocks {
            Nds2024CombinedSpecies.combine(listOf(b("Alaska Cedar"),
                Nds2024CombinedSpecies.from4D(TimberSel("Hem-Fir (North)", "No.1", SizeClass.POSTS_AND_TIMBERS))))
        }
    }

    @Test
    fun `Table 4E decking`() {
        val m = DeckMember(4.0, 6.0, true, true)     // 4" thick, 6" wide, wide face, repetitive
        fun d(sp: String) = Nds2024CombinedSpecies.from4E(DeckSel(sp, "Select"), m, false)
        // Select (Fb)(Cr), Fc-perp, E, Emin, G: Coast Sitka Spruce 1,450/455/1.7M/620k/.43  Hem-Fir (North) 1,500/405/1.5M/550k/.46
        val c = Nds2024CombinedSpecies.combine(listOf(d("Coast Sitka Spruce"), d("Hem-Fir (North)")))
        assertEquals(listOf(1450.0, null, null, 405.0, null, 1_500_000.0, 550_000.0, 0.43), v(c))
        assertEquals("HEM-FIR (NORTH)", c.governing["e"])
        // Balsam Fir prints no Fc-perp (a dash): the combination has none either
        val bal = Nds2024CombinedSpecies.combine(listOf(d("Balsam Fir"), d("Coast Sitka Spruce")))
        assertNull(bal.values.fcPerp)
        assertEquals(1450.0, bal.values.fb!!, 0.0)      // Balsam Fir (Fb)(Cr) 1,650 vs Coast Sitka Spruce 1,450
        assertEquals(0.36, bal.values.specificGravity!!, 0.0)
        // Redwood takes no size factor, the others do: not combined at 2" thick
        val m2 = DeckMember(2.0, 6.0, true, true)
        assertTrue(blocks {
            Nds2024CombinedSpecies.combine(listOf(
                Nds2024CombinedSpecies.from4E(DeckSel("Redwood", "Select"), m2, false),
                Nds2024CombinedSpecies.from4E(DeckSel("Coast Sitka Spruce", "Select"), m2, false)))
        }.contains("common basis"))
    }

    @Test
    fun `Table 4F non-North-American lumber`() {
        val m = NnaMember(2.0, 4.0)
        fun f(sp: String) = Nds2024CombinedSpecies.from4F(NnaSel(sp, "Select Structural"), m, false)
        // Select Structural: Norway Spruce Finland 1,350/600/125/220/1,200/1.5M/550k/.42  Norway Spruce Sweden 1,250/550/170/285/1,200/1.6M/580k/.42
        //                    Scots Pine Finland 1,300/600/150/210/1,200/1.5M/550k/.48
        val c = Nds2024CombinedSpecies.combine(listOf(f("NORWAY SPRUCE - Finland"), f("NORWAY SPRUCE - Sweden"), f("SCOTS PINE - Finland")))
        assertEquals(listOf(1250.0, 550.0, 125.0, 210.0, 1200.0, 1_500_000.0, 550_000.0, 0.42), v(c))
        assertEquals("NORWAY SPRUCE - Sweden", c.governing["fb"])
        assertEquals("SCOTS PINE - Finland", c.governing["fcPerp"])
        // footnote 2 (2x4 only, no size factor) is a different basis from the other blocks
        assertTrue(blocks {
            Nds2024CombinedSpecies.combine(listOf(
                f("AUSTRIAN SPRUCE - Austria & The Czech Republic"),
                f("DOUGLAS FIR/EUROPEAN LARCH - Austria, The Czech Republic, & Bavaria")))
        }.contains("common basis"))
        // the 4F resolver's own blocks still apply (Scots Pine - Germany needs the origin confirmed)
        blocks { f(Nds2024Table4F.rows.first { 4 in it.footnotes }.species) }
    }
}
