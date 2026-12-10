package com.lz.solver.material

import com.lz.solver.material.Nds2024Catalog.Hints
import com.lz.solver.material.Nds2024Catalog.Input
import com.lz.solver.material.Nds2024Catalog.Member
import com.lz.solver.material.Nds2024Catalog.Options
import com.lz.solver.material.Nds2024Catalog.Table
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * The NDS 2024 sawn-lumber catalog. Entry counts are the counts of the printed tables (35 Table 4A species blocks, Southern
 * Pine, Mixed Southern Pine and derived Spruce Pine in Table 4B, 71 distinct MSR/MEL designations in Table 4C (76 printed rows,
 * five designations printed twice), 39 timber species, 29 decking species, 18 non-North-American species and country blocks, 63
 * grademark stampings). Values are read from the printed 2024 Supplement pages, not from the code under test.
 */
class Nds2024CatalogTest {

    private fun blocks(block: () -> Unit): String {
        try { block() } catch (e: CodeDataBlockedException) { return e.message ?: "" }
        fail("expected CodeDataBlockedException"); return ""
    }

    private fun res(id: String, grade: String, t: Double, w: Double, wide: Boolean = false, rep: Boolean = false,
                    wet: Boolean = false, o: Options = Options(), depth: Double? = null) =
        Nds2024Catalog.resolve(id, grade, Member(t, w, wide, rep, depth), wet, o)

    private fun v(x: Nds2024Catalog.Resolved) = listOf(x.fb, x.ft, x.fv, x.fcPerp, x.fc, x.e, x.eMin, x.specificGravity)

    @Test
    fun `entry counts follow the printed tables`() {
        assertEquals(35, Nds2024Catalog.entries(Table.T4A).size)
        assertEquals(listOf("4B|SOUTHERN PINE", "4B|MIXED SOUTHERN PINE", "4B|SPRUCE PINE"), Nds2024Catalog.entries(Table.T4B).map { it.id })
        assertEquals(71, Nds2024Catalog.entries(Table.T4C).size)
        assertEquals(39, Nds2024Catalog.entries(Table.T4D).size)
        assertEquals(29, Nds2024Catalog.entries(Table.T4E).size)
        assertEquals(18, Nds2024Catalog.entries(Table.T4F).size)
        assertEquals(63, Nds2024Catalog.entries(Table.T4G).size)
        assertEquals(258, Nds2024Catalog.entries.size)
        assertEquals(Nds2024Catalog.entries.size, Nds2024Catalog.entries.map { it.id }.distinct().size)
        for (e in Nds2024Catalog.entries) {
            assertEquals(e, Nds2024Catalog.entry(e.id))
            assertTrue(e.id, e.id.startsWith(e.table.name.removePrefix("T") + "|"))
            assertTrue(e.id, e.grades.isNotEmpty())
            assertTrue(e.id, e.hints.isNotEmpty())
        }
        assertNull(Nds2024Catalog.entry("4A|NOT A SPECIES"))
        assertEquals(11, Nds2024Catalog.msrSpeciesChoices.size)
    }

    @Test
    fun `required inputs`() {
        fun needs(t: Table) = Nds2024Catalog.entries(t).filter { it.inputs.isNotEmpty() }
        assertTrue(needs(Table.T4A).isEmpty())
        assertTrue(needs(Table.T4B).isEmpty())
        // MSR/MEL: agency and footnote 2 species always; the stamped Ft for the three designations printed twice for PLIB
        assertTrue(Nds2024Catalog.entries(Table.T4C).all { it.inputs.containsAll(setOf(Input.AGENCY, Input.MSR_SPECIES)) })
        assertEquals(setOf("4C|1950f-1.9E", "4C|2250f-2.0E", "4C|2500f-2.2E"),
            Nds2024Catalog.entries(Table.T4C).filter { Input.STAMPED_FT in it.inputs }.map { it.id }.toSet())
        // timbers: only Douglas Fir-Larch and Sitka Spruce have separate PLIB and WWPA row sets
        assertEquals(setOf("4D|DOUGLAS FIR-LARCH, DOUGLAS FIR, WESTERN LARCH", "4D|SITKA SPRUCE"), needs(Table.T4D).map { it.id }.toSet())
        // decking: Southern Pine needs the surfacing
        assertEquals(listOf("4E|SOUTHERN PINE"), needs(Table.T4E).map { it.id })
        assertEquals(setOf(Input.SURFACING), needs(Table.T4E)[0].inputs)
        // Scots Pine from Germany (Table 4F) and the grademark groups carrying footnote 5
        assertEquals(listOf("4F|SCOTS PINE - Germany"), needs(Table.T4F).map { it.id })
        assertEquals(setOf(Input.GERMANY_ORIGIN), needs(Table.T4G).flatMap { it.inputs }.toSet())
        // the stampings whose group carries the printed footnote 5 marker (18 of the 63)
        assertEquals(18, needs(Table.T4G).size)
        assertEquals(needs(Table.T4G).map { it.name }.toSet(),
            Nds2024Table4G.groups.filter { 5 in it.footnotes }.flatMap { g -> g.stampings.map { it.label } }.toSet())
        // printed observation: this stamping names Scots Pine from Germany but its group has no footnote 5 marker on page 80
        val unmarked = Nds2024Catalog.entry("4G|Sc P (I) EST FIN GER LTH SW")!!
        assertTrue(unmarked.description!!.contains("GERMANY"))
        assertTrue(unmarked.inputs.isEmpty())
    }

    @Test
    fun `hints`() {
        assertTrue(Hints.REPETITIVE in Nds2024Catalog.entry("4A|ALASKA CEDAR")!!.hints)
        assertTrue(Hints.COMBINED_GRADE in Nds2024Catalog.entry("4A|SPRUCE-PINE-FIR")!!.hints)
        assertFalse(Hints.COMBINED_GRADE in Nds2024Catalog.entry("4A|ALASKA CEDAR")!!.hints)
        assertTrue(Hints.SPRUCE_PINE in Nds2024Catalog.entry("4B|SPRUCE PINE")!!.hints)
        assertTrue(Hints.SP_NO_DENSE_STRUCTURAL in Nds2024Catalog.entry("4B|SOUTHERN PINE")!!.hints)
        assertTrue(Hints.OPTIONAL_SP_CF in Nds2024Catalog.entry("4B|MIXED SOUTHERN PINE")!!.hints)
        assertTrue(Hints.MSR_SPECIES in Nds2024Catalog.entry("4C|M-24")!!.hints)
        assertTrue(Hints.MSR_TWICE in Nds2024Catalog.entry("4C|2250f-2.0E")!!.hints)
        assertFalse(Hints.MSR_TWICE in Nds2024Catalog.entry("4C|M-24")!!.hints)
        assertTrue(Hints.GREEN_DRESSED in Nds2024Catalog.entry("4D|ALASKA CEDAR")!!.hints)
        assertTrue(Hints.DECKING_FACE in Nds2024Catalog.entry("4E|REDWOOD")!!.hints)
        assertTrue(Hints.SP_DECKING in Nds2024Catalog.entry("4E|SOUTHERN PINE")!!.hints)
        assertTrue(Hints.GERMANY in Nds2024Catalog.entry("4F|SCOTS PINE - Germany")!!.hints)
        assertTrue(Nds2024Catalog.entries(Table.T4F).filter { e -> Nds2024Table4F.rows.any { it.species == e.name && 2 in it.footnotes } }
            .all { Hints.TWO_BY_FOUR in it.hints })
        assertTrue(Hints.COMBINED in Nds2024Catalog.entry("4G|DF/DF-N")!!.hints)
    }

    @Test
    fun `every entry can be resolved for some grade and member`() {
        for (e in Nds2024Catalog.entries) {
            val members = when (e.table) {
                Table.T4D -> listOf(6.0 to 12.0, 6.0 to 8.0, 8.0 to 8.0, 5.0 to 5.0, 12.0 to 12.0, 8.0 to 16.0)
                Table.T4E -> listOf(2.0 to 6.0, 3.0 to 6.0, 4.0 to 6.0, 4.0 to 8.0, 2.0 to 4.0, 3.0 to 8.0)
                else -> listOf(2.0 to 4.0, 2.0 to 6.0, 4.0 to 4.0, 3.0 to 6.0)
            }
            val agencies = if (Input.AGENCY in e.inputs) e.agencies else listOf<String?>(null)
            val species = if (Input.MSR_SPECIES in e.inputs) Nds2024Catalog.msrSpeciesChoices else listOf<String?>(null)
            var ok = false
            loop@ for (g in e.grades) for ((t, w) in members) for (a in agencies) for (s in species) {
                try {
                    val o = Options(
                        agency = a, msrSpecies = s, originOutsideExcludedGermanStates = true,
                        surfacing = if (Input.SURFACING in e.inputs) Nds2024Decking.Surfacing.SURFACED_DRY else null,
                        stampedFt = if (Input.STAMPED_FT in e.inputs) 1000 else null
                    )
                    val x = Nds2024Catalog.resolve(e.id, g, Member(t, w, e.table == Table.T4E, e.table == Table.T4E), false, o)
                    assertEquals(e.id, x.entryId)
                    assertEquals(e.table, x.table)
                    ok = true; break@loop
                } catch (x: CodeDataBlockedException) { }
            }
            assertTrue("no grade of ${e.id} resolves for any tried member", ok)
        }
    }

    @Test
    fun `Tables 4A and 4B`() {
        val a = res("4A|ALASKA CEDAR", "Select Structural", 2.0, 4.0)
        assertEquals(listOf(1150.0, 625.0, 165.0, 525.0, 1000.0, 1_400_000.0, 510_000.0, 0.47), v(a))
        assertEquals(listOf(1.5, 1.5, 1.15), listOf(a.cfFb, a.cfFt, a.cfFc))
        assertEquals(Table.T4A, a.table)
        // combined grade request on Spruce-Pine-Fir, printed 875/450/135/425/1,150
        val s = res("4A|SPRUCE-PINE-FIR", "No. 1/ No. 2", 2.0, 4.0)
        assertEquals(875.0, s.fb!!, 0.0)
        assertEquals(875.0, res("4A|SPRUCE-PINE-FIR", "No. 2", 2.0, 4.0).fb!!, 0.0)
        // Spruce Pine derived (hand worked): 1550/925/170/410/1400/1.3M/480k, no specific gravity
        val sp = res("4B|SPRUCE PINE", "Select Structural", 2.0, 4.0)
        assertEquals(listOf(1550.0, 925.0, 170.0, 410.0, 1400.0, 1_300_000.0, 480_000.0), listOf(sp.fb, sp.ft, sp.fv, sp.fcPerp, sp.fc, sp.e, sp.eMin))
        assertNull(sp.specificGravity)
        assertEquals(Nds2024Catalog.entry("4B|MIXED SOUTHERN PINE")!!.grades, Nds2024Catalog.entry("4B|SPRUCE PINE")!!.grades)
        // Mixed Southern Pine 12" wide Select Structural, printed 1400/825/175/565/1550/1.6M/580k
        assertEquals(1400.0, res("4B|MIXED SOUTHERN PINE", "Select Structural", 2.0, 12.0).fb!!, 0.0)
        // option, Cr and flat use flow through
        val x = res("4B|MIXED SOUTHERN PINE", "No.2", 4.0, 8.0, wide = true, rep = true, o = Options(applyOptionalSouthernPineSizeFactor = true))
        assertEquals(listOf(1.1, 1.15, 1.05), listOf(x.cfFb, x.crFb, x.cfuFb))     // 4" thick, 8" wide: Cfu 1.05
        // grade not offered by the entry
        assertTrue(blocks { res("4A|ALASKA CEDAR", "Dense Structural 86", 2.0, 4.0) }.contains("no grade"))
        blocks { res("4A|NOT A SPECIES", "No. 2", 2.0, 4.0) }
    }

    @Test
    fun `Table 4C MSR and MEL`() {
        val o = Options(agency = "NLGA", msrSpecies = "Douglas Fir-Larch (N)")
        // 2250f-1.9E: 2,250 / 1,750 / 1,925 / 1,900,000 / 970,000 ; Douglas Fir-Larch (N), E 1.9: G 0.49, Fv 180, Fc-perp 625
        val x = res("4C|2250f-1.9E", "2250f-1.9E", 2.0, 4.0, o = o)
        assertEquals(listOf(2250.0, 1750.0, 180.0, 625.0, 1925.0, 1_900_000.0, 970_000.0, 0.49), v(x))
        assertEquals(listOf(1.0, 1.0, 1.0), listOf(x.cfFb, x.cfFt, x.cfFc))
        assertTrue(blocks { res("4C|2250f-1.9E", "2250f-1.9E", 2.0, 4.0, o = Options(msrSpecies = "Hem-Fir")) }.contains("agency"))
        assertTrue(blocks { res("4C|2250f-1.9E", "2250f-1.9E", 2.0, 4.0, o = Options(agency = "NLGA")) }.contains("species"))
        blocks { res("4C|2250f-1.9E", "2250f-1.9E", 4.0, 4.0, o = o) }            // 2" and less in thickness only
        // flat use (thickness 2" column) and Cr
        val f = res("4C|2250f-1.9E", "2250f-1.9E", 2.0, 6.0, wide = true, rep = true, o = o)
        assertEquals(listOf(1.15, 1.15), listOf(f.cfuFb, f.crFb))
        // wet service: Fb 2,250 > 1,150 -> 0.85, Fc 1,925 > 750 -> 0.8
        val w = res("4C|2250f-1.9E", "2250f-1.9E", 2.0, 4.0, wet = true, o = o).wetService
        assertEquals(listOf(0.85, 0.8), listOf(w.fb, w.fc))
        // 2250f-2.0E is printed twice for PLIB: the stamped Ft decides
        val dup = Options(agency = "PLIB", msrSpecies = "Douglas Fir-Larch")
        assertTrue(blocks { res("4C|2250f-2.0E", "2250f-2.0E", 2.0, 4.0, o = dup) }.contains("grade stamp"))
        assertEquals(1750.0, res("4C|2250f-2.0E", "2250f-2.0E", 2.0, 4.0, o = dup.copy(stampedFt = 1750)).ft!!, 0.0)
        assertEquals(1600.0, res("4C|2250f-2.0E", "2250f-2.0E", 2.0, 4.0, o = dup.copy(stampedFt = 1600)).ft!!, 0.0)
    }

    @Test
    fun `Table 4D timbers orientation size factor and flat use`() {
        // Alaska Cedar (PLIB) Select Structural, Beams and Stringers: 1400/675/155/525/925/1.2M/440k/.47
        val id = "4D|ALASKA CEDAR"
        val a = res(id, "Select Structural", 6.0, 12.0)
        assertEquals(listOf(1400.0, 675.0, 155.0, 525.0, 925.0, 1_200_000.0, 440_000.0, 0.47), v(a))
        assertEquals(1.0, a.cfFb, 0.0)                                              // 12" deep: no size factor
        // edgewise 6x16: d = 16 -> (12/16)^(1/9) = 0.96854 (hand calculation) ; bending depth override
        assertEquals(0.96854, res(id, "Select Structural", 6.0, 16.0).cfFb, 5e-6)
        assertEquals(1.0, res(id, "Select Structural", 6.0, 16.0, depth = 12.0).cfFb, 0.0)
        // wide-face loading of a Beam and Stringer: d = the 6" thickness, Cfu Fb 0.86 and E 1.0 (Select Structural)
        val flat = res(id, "Select Structural", 6.0, 16.0, wide = true)
        assertEquals(listOf(1.0, 0.86, 1.0), listOf(flat.cfFb, flat.cfuFb, flat.cfuEAndEMin))
        // No.1: Fb 0.74, E and Emin 0.90 ; No.2: none
        assertEquals(listOf(0.74, 0.90), res(id, "No.1", 6.0, 16.0, wide = true).let { listOf(it.cfuFb, it.cfuEAndEMin) })
        assertEquals(listOf(1.0, 1.0), res(id, "No.2", 6.0, 16.0, wide = true).let { listOf(it.cfuFb, it.cfuEAndEMin) })
        // Posts and Timbers (8x8) load either face: no flat use factor
        assertEquals(1.0, res(id, "No.1", 8.0, 8.0, wide = true).cfuFb, 0.0)
        // wet service: Fc-perp 0.67, Fc 0.91
        val w = res(id, "No.1", 6.0, 12.0, wet = true).wetService
        assertEquals(listOf(1.0, 0.67, 0.91), listOf(w.fb, w.fcPerp, w.fc))
        assertEquals(listOf(1.0, 1.0, 1.0), res(id, "No.1", 6.0, 12.0).wetService.let { listOf(it.fb, it.fcPerp, it.fc) })   // dry service
        assertTrue(res(id, "No.1", 6.0, 12.0, rep = true).notes.any { it.contains("Cr") })
        // agency for the two species printed per agency; Dense grades and 5x5-and-larger rows block flat use
        val df = "4D|DOUGLAS FIR-LARCH, DOUGLAS FIR, WESTERN LARCH"
        assertTrue(blocks { res(df, "No. 1", 6.0, 12.0) }.contains("agency"))
        assertEquals(1350.0, res(df, "No. 1", 6.0, 12.0, o = Options(agency = "WWPA")).fb!!, 0.0)
        blocks { res(df, "Dense No. 1", 6.0, 12.0, wide = true, o = Options(agency = "WWPA")) }
        blocks { res("4D|SOUTHERN PINE", "No. 1", 6.0, 12.0, wide = true) }
        // Southern Pine, 5x5 and larger, wet service values: no further factor
        val sp = res("4D|SOUTHERN PINE", "No. 2", 6.0, 12.0, wet = true)
        assertEquals(listOf(850.0, 550.0, 165.0, 375.0, 525.0), listOf(sp.fb, sp.ft, sp.fv, sp.fcPerp, sp.fc).map { it!! })
        assertEquals(listOf(1.0, 1.0, 1.0), listOf(sp.wetService.fcPerp, sp.wetService.fc, sp.wetService.fb))
        blocks { res(id, "No.1", 4.0, 12.0) }                                       // 4" thick is not timber
    }

    @Test
    fun `Table 4E decking`() {
        // Coast Sitka Spruce Select, 4" thick, wide face, repetitive: (Fb)(Cr) 1,450, Fc-perp 455, E 1.7M, Emin 620k, G 0.43
        val x = res("4E|COAST SITKA SPRUCE", "Select", 4.0, 6.0, wide = true, rep = true)
        assertEquals(1450.0, x.fb!!, 0.0)
        assertEquals(455.0, x.fcPerp!!, 0.0)
        assertEquals(listOf(1_700_000.0, 620_000.0, 0.43), listOf(x.e, x.eMin, x.specificGravity))
        assertNull(x.ft); assertNull(x.fv); assertNull(x.fc)                          // not printed for decking
        assertEquals(listOf(1.0, 1.0), listOf(x.crFb, x.cfuFb))                       // Cr is inside the column
        assertEquals(1.10, res("4E|COAST SITKA SPRUCE", "Select", 2.0, 6.0, wide = true, rep = true).cfFb, 0.0)
        // edgewise loading is not decking use
        assertTrue(blocks { res("4E|COAST SITKA SPRUCE", "Select", 4.0, 6.0, wide = false, rep = true) }.contains("wide face"))
        // dashes stay null: Balsam Fir Fc-perp
        assertNull(res("4E|BALSAM FIR", "Select", 4.0, 6.0, wide = true, rep = true).fcPerp)
        blocks { res("4E|BALSAM FIR", "Select", 4.0, 6.0, wide = true, rep = false) }   // no single member Fb
        // Southern Pine: surfacing needed, wet service switches surfaced dry to the green block
        assertTrue(blocks { res("4E|SOUTHERN PINE", "Select", 4.0, 6.0, wide = true, rep = true) }.contains("surfaced"))
        val dry = Options(surfacing = Nds2024Decking.Surfacing.SURFACED_DRY)
        val wet = res("4E|SOUTHERN PINE", "Select", 4.0, 6.0, wide = true, rep = true, wet = true, o = dry)
        assertEquals(1300.0, wet.fb!!, 0.0)                                           // surfaced green Select (Fb)(Cr)
        assertTrue(wet.notes.any { it.contains("surfaced green") })
        // wet service factors map across: Hem-Fir (North) Select, 4" thick: Fc-perp 0.67, E and Emin 0.9, Ft/Fv/Fc none
        val h = res("4E|HEM-FIR (NORTH)", "Select", 4.0, 6.0, wide = true, rep = true, wet = true).wetService
        assertEquals(listOf(0.67, 0.9, 0.9), listOf(h.fcPerp, h.e, h.eMin))
    }

    @Test
    fun `Tables 4F and 4G`() {
        // 4F Austrian Spruce Select Structural 2x4: 1500/675/175/260/1250/1.7M/620k/.43 ; CF 1.5/1.5/1.15
        val a = res("4F|AUSTRIAN SPRUCE - Austria & The Czech Republic", "Select Structural", 2.0, 4.0)
        assertEquals(listOf(1500.0, 675.0, 175.0, 260.0, 1250.0, 1_700_000.0, 620_000.0, 0.43), v(a))
        assertEquals(listOf(1.5, 1.5, 1.15), listOf(a.cfFb, a.cfFt, a.cfFc))
        // footnote 4: Scots Pine from Germany needs the origin confirmed
        assertTrue(blocks { res("4F|SCOTS PINE - Germany", "Select Structural", 2.0, 4.0) }.contains("Baden-Wurttemburg"))
        res("4F|SCOTS PINE - Germany", "Select Structural", 2.0, 4.0, o = Options(originOutsideExcludedGermanStates = true))
        // 4G DF/DF-N No. 1 & Btr (TP): 1,150/750/180/625/1,550/1.8M/660k/.49
        val g = res("4G|DF/DF-N", "No. 1 & Btr", 2.0, 4.0)
        assertEquals(listOf(1150.0, 750.0, 180.0, 625.0, 1550.0, 1_800_000.0, 660_000.0, 0.49), v(g))
        assertEquals(1.5, g.cfFb, 0.0)
        assertEquals(Table.T4G, g.table)
        // Stud 8" wide: No. 3 values and the note
        assertTrue(res("4G|DF/DF-N", "Stud", 2.0, 8.0).notes.isNotEmpty())
        // Cr and flat use through the catalog
        val f = res("4G|DF/DF-N", "No. 2", 2.0, 6.0, wide = true, rep = true)
        assertEquals(listOf(1.15, 1.15), listOf(f.cfuFb, f.crFb))
        // both SPF/SPF-S spellings are distinct entries with the same values
        assertEquals(v(res("4G|SPF/SPF-S", "No. 2", 2.0, 4.0)), v(res("4G|SPF/SPF-s", "No. 2", 2.0, 4.0)))
    }
}
