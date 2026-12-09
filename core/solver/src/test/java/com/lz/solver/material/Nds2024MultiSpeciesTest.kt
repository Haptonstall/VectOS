package com.lz.solver.material

import com.lz.solver.material.Nds2024MultiSpecies.Member
import com.lz.solver.material.Nds2024MultiSpecies.Selection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * NDS 2024 Table 4G (multi-species and country grademarked dimension lumber) selection and adjustment factors. Expected values
 * are read from the printed 2024 Supplement pages (Table 4G rows, footnotes and Adjustment Factors page), not from the code
 * under test.
 */
class Nds2024MultiSpeciesTest {

    private val austrian = "As-N Spr-Sc P (I) AUS ROM UKR"
    private val germany = "AS/NSPR/SCOTP(I)AUS/GER"
    private val dfdfn = "DF/DF-N"
    private val dfhf = "D Fir-L-HF"

    private fun blocks(block: () -> Unit): String {
        try { block() } catch (e: CodeDataBlockedException) { return e.message ?: "" }
        fail("expected CodeDataBlockedException"); return ""
    }

    private fun r(label: String, grade: String, t: Double, w: Double, wet: Boolean = false, flat: Boolean = false,
                  rep: Boolean = false, germanyOk: Boolean = false, agency: String? = null) =
        Nds2024MultiSpecies.resolve(Selection(label, grade, agency, germanyOk), Member(t, w, flat, rep), wet)

    private fun vals(x: Nds2024MultiSpecies.Resolved) =
        listOf(x.fb, x.ft, x.fv, x.fcPerp, x.fc, x.e, x.eMin, x.specificGravity)

    private fun cf(x: Nds2024MultiSpecies.Resolved) = listOf(x.cfFb, x.cfFt, x.cfFc)

    @Test
    fun `rows are read as printed`() {
        // As-N Spr-Sc P (I) AUS ROM UKR, PLIB, G 0.38
        assertEquals(listOf(1250.0, 575.0, 100.0, 260.0, 1200.0, 1_500_000.0, 550_000.0, 0.38), vals(r(austrian, "Select Structural", 2.0, 4.0)))
        assertEquals(listOf(725.0, 325.0, 100.0, 260.0, 950.0, 1_200_000.0, 440_000.0, 0.38), vals(r(austrian, "No. 2", 2.0, 4.0)))
        assertEquals(listOf(425.0, 200.0, 100.0, 260.0, 550.0, 1_100_000.0, 400_000.0, 0.38), vals(r(austrian, "No.3", 2.0, 4.0)))
        assertEquals(listOf(475.0, 200.0, 100.0, 260.0, 1000.0, 1_000_000.0, 370_000.0, 0.38), vals(r(austrian, "Standard", 2.0, 4.0)))
        assertEquals(listOf(225.0, 100.0, 100.0, 260.0, 650.0, 1_000_000.0, 370_000.0, 0.38), vals(r(austrian, "Utility", 2.0, 4.0)))
        // AS-Sc P (I) AUS (G 0.43), label matched ignoring case and spaces
        assertEquals(listOf(1300.0, 600.0, 135.0, 260.0, 1200.0, 1_700_000.0, 620_000.0, 0.43), vals(r("as-sc p (i) aus", "Select Structural", 2.0, 4.0)))
        // DF/DF-N group with No. 1 & Btr (G 0.49)
        assertEquals(listOf(1350.0, 825.0, 180.0, 625.0, 1700.0, 1_900_000.0, 690_000.0, 0.49), vals(r(dfdfn, "Select Structural", 2.0, 4.0)))
        assertEquals(listOf(1150.0, 750.0, 180.0, 625.0, 1550.0, 1_800_000.0, 660_000.0, 0.49), vals(r(dfdfn, "No. 1 & Btr", 2.0, 4.0)))
        assertEquals(listOf(850.0, 500.0, 180.0, 625.0, 1350.0, 1_600_000.0, 580_000.0, 0.49), vals(r(dfdfn, "No. 2", 2.0, 4.0)))
        assertEquals(listOf(250.0, 150.0, 180.0, 625.0, 900.0, 1_300_000.0, 470_000.0, 0.49), vals(r(dfdfn, "Utility", 2.0, 4.0)))
        // D Fir-L-HF (G 0.43)
        assertEquals(listOf(500.0, 300.0, 150.0, 405.0, 725.0, 1_200_000.0, 440_000.0, 0.43), vals(r(dfhf, "No. 3", 2.0, 4.0)))
    }

    @Test
    fun `labels agency and grade selection`() {
        // several stampings share one set of values
        assertEquals(vals(r("DF/DF-N", "No. 1", 2.0, 4.0)), vals(r("DF-L/DF-L(N)", "No. 1", 2.0, 4.0)))
        assertEquals(vals(r("DF/DF-N", "No. 1", 2.0, 4.0)), vals(r("DF-L/DF(N)", "No. 1", 2.0, 4.0)))
        // the agency, when given, must be one the stamping falls under
        r("DF/DF-N", "No. 1", 2.0, 4.0, agency = "TP")
        assertTrue(blocks { r("DF/DF-N", "No. 1", 2.0, 4.0, agency = "PLIB") }.contains("TP"))
        r(austrian, "No. 1", 2.0, 4.0, agency = "PLIB")
        blocks { r("NOT A LABEL", "No. 1", 2.0, 4.0) }
        // "No. 1 & Btr" exists only in the groups that print it
        assertTrue(blocks { r(austrian, "No. 1 & Btr", 2.0, 4.0) }.contains("No. 1 & Btr"))
        blocks { r(dfdfn, "Select", 2.0, 4.0) }
        // the only labels that collide ignoring case and spaces are the SPF/SPF-S (TP) and SPF/SPF-s (NLGA) pair, in one value group
        val all = Nds2024Table4G.groups.flatMap { g -> g.stampings.map { g to it } }
        val byKey = all.groupBy { it.second.label.filter { c -> !c.isWhitespace() }.lowercase() }.filter { it.value.size > 1 }
        assertEquals(setOf("spf/spf-s"), byKey.keys)
        assertEquals(1, byKey.getValue("spf/spf-s").map { it.first }.distinct().size)
        // so both spellings, with or without the agency, give the same values
        val a = vals(r("SPF/SPF-S", "No. 2", 2.0, 4.0))
        assertEquals(a, vals(r("SPF/SPF-s", "No. 2", 2.0, 4.0)))
        assertEquals(a, vals(r("spf/spf-s", "No. 2", 2.0, 4.0, agency = "NLGA")))
        assertEquals("NLGA", r("SPF/SPF-s", "No. 2", 2.0, 4.0, agency = "NLGA").stamping.gradingRulesAgencies[0])
        assertEquals("TP", r("SPF/SPF-S", "No. 2", 2.0, 4.0, agency = "TP").stamping.gradingRulesAgencies[0])
    }

    @Test
    fun `footnote 5 Scots Pine from Germany needs the origin confirmed`() {
        assertTrue(blocks { r(germany, "Select Structural", 2.0, 4.0) }.contains("Baden-Wurttemburg"))
        // printed AS/NSPR/SCOTP(I)AUS/GER, TP, G 0.42: Select Structural 1200/550/135/260/1200/1.6M/580k
        val x = r(germany, "Select Structural", 2.0, 4.0, germanyOk = true)
        assertEquals(listOf(1200.0, 550.0, 135.0, 260.0, 1200.0, 1_600_000.0, 580_000.0, 0.42), vals(x))
        assertEquals(listOf(225.0, 100.0, 135.0, 260.0, 625.0, 900_000.0, 330_000.0, 0.42), vals(r(germany, "Utility", 2.0, 4.0, germanyOk = true)))
        // every group carrying footnote 5 blocks without it; the others do not
        for (g in Nds2024Table4G.groups) {
            val label = g.stampings[0].label
            val agency = g.stampings[0].gradingRulesAgencies[0]
            val call = { Nds2024MultiSpecies.resolve(Selection(label, "No. 2", agency), Member(2.0, 4.0), false) }
            if (5 in g.footnotes) assertTrue(label, blocks { call() }.contains("footnote 5")) else call()
        }
    }

    @Test
    fun `size factors including No 1 and Btr`() {
        val fb23 = mapOf(4.0 to 1.5, 5.0 to 1.4, 6.0 to 1.3, 8.0 to 1.2, 10.0 to 1.1, 12.0 to 1.0, 14.0 to 0.9, 16.0 to 0.9)
        val fb4 = mapOf(4.0 to 1.5, 5.0 to 1.4, 6.0 to 1.3, 8.0 to 1.3, 10.0 to 1.2, 12.0 to 1.1, 14.0 to 1.0)
        val ft = mapOf(4.0 to 1.5, 5.0 to 1.4, 6.0 to 1.3, 8.0 to 1.2, 10.0 to 1.1, 12.0 to 1.0, 14.0 to 0.9, 16.0 to 0.9)
        val fc = mapOf(4.0 to 1.15, 5.0 to 1.1, 6.0 to 1.1, 8.0 to 1.05, 10.0 to 1.0, 12.0 to 1.0, 14.0 to 0.9, 16.0 to 0.9)
        for ((w, v) in fb23) assertEquals("Fb 2x$w", v, r(dfdfn, "No. 2", 2.0, w).cfFb, 0.0)
        for ((w, v) in fb23) assertEquals("Fb 3x$w", v, r(dfdfn, "No. 1 & Btr", 3.0, w).cfFb, 0.0)
        for ((w, v) in fb4) assertEquals("Fb 4x$w", v, r(dfdfn, "No. 1 & Btr", 4.0, w).cfFb, 0.0)
        for ((w, v) in ft) assertEquals("Ft 2x$w", v, r(dfdfn, "No. 1", 2.0, w).cfFt, 0.0)
        for ((w, v) in fc) assertEquals("Fc 2x$w", v, r(dfdfn, "No. 3", 2.0, w).cfFc, 0.0)
        assertEquals(listOf(1.5, 1.5, 1.15), cf(r(dfdfn, "Select Structural", 3.0, 2.0)))
        blocks { r(dfdfn, "No. 2", 2.0, 7.0) }
        blocks { r(dfdfn, "No. 2", 2.0, 15.0) }
        blocks { r(dfdfn, "No. 2", 5.0, 8.0) }       // thickness other than 2", 3", 4"
    }

    @Test
    fun `Stud Construction Standard and Utility`() {
        assertEquals(listOf(1.1, 1.1, 1.05), cf(r(dfdfn, "Stud", 2.0, 4.0)))
        assertEquals(listOf(1.0, 1.0, 1.0), cf(r(dfdfn, "Stud", 2.0, 5.0)))
        assertEquals(listOf(1.0, 1.0, 1.0), cf(r(dfdfn, "Stud", 2.0, 6.0)))
        // Stud 8" and wider: No. 3 values (475/300/180/625/775) and No. 3 size factors (2x8: 1.2 / 1.2 / 1.05)
        val s8 = r(dfdfn, "Stud", 2.0, 8.0)
        assertTrue(s8.studUsedNo3)
        assertEquals(listOf(475.0, 300.0, 180.0, 625.0, 775.0), listOf(s8.fb, s8.ft, s8.fv, s8.fcPerp, s8.fc))
        assertEquals(listOf(1.2, 1.2, 1.05), cf(s8))
        assertFalse(r(dfdfn, "Stud", 2.0, 6.0).studUsedNo3)
        assertEquals(listOf(1.0, 1.0, 1.0), cf(r(dfdfn, "Construction", 2.0, 4.0)))
        assertEquals(listOf(1.0, 1.0, 1.0), cf(r(dfdfn, "Standard", 4.0, 4.0)))
        blocks { r(dfdfn, "Construction", 2.0, 6.0) }     // size cell "2" - 4" wide"
        blocks { r(dfdfn, "Standard", 2.0, 5.0) }
        assertEquals(listOf(1.0, 1.0, 1.0), cf(r(dfdfn, "Utility", 4.0, 4.0)))
        assertEquals(listOf(0.4, 0.4, 0.6), cf(r(dfdfn, "Utility", 2.0, 3.0)))
        assertEquals(listOf(0.4, 0.4, 0.6), cf(r(dfdfn, "Utility", 3.0, 2.0)))
        blocks { r(dfdfn, "Utility", 4.0, 3.0) }         // no Fb value printed for 4" thickness
        blocks { r(dfdfn, "Utility", 2.0, 6.0) }
    }

    @Test
    fun `flat use repetitive and wet service`() {
        val thin = mapOf(4.0 to 1.1, 5.0 to 1.1, 6.0 to 1.15, 8.0 to 1.15, 10.0 to 1.2, 12.0 to 1.2, 14.0 to 1.2)
        val thick = mapOf(4.0 to 1.0, 5.0 to 1.05, 6.0 to 1.05, 8.0 to 1.05, 10.0 to 1.1, 12.0 to 1.1)
        for ((w, v) in thin) assertEquals("2x$w", v, Nds2024MultiSpecies.flatUseCfu(2.0, w), 0.0)
        for ((w, v) in thick) assertEquals("4x$w", v, Nds2024MultiSpecies.flatUseCfu(4.0, w), 0.0)
        assertEquals(1.0, Nds2024MultiSpecies.flatUseCfu(3.0, 3.0), 0.0)
        blocks { Nds2024MultiSpecies.flatUseCfu(4.0, 3.0) }
        blocks { Nds2024MultiSpecies.flatUseCfu(2.0, 7.0) }
        assertEquals(1.0, r(dfdfn, "No. 2", 2.0, 6.0).cfuFb, 0.0)
        assertEquals(1.15, r(dfdfn, "No. 2", 2.0, 6.0, flat = true).cfuFb, 0.0)
        assertEquals(1.15, r(dfdfn, "No. 2", 2.0, 6.0, rep = true).crFb, 0.0)
        assertEquals(1.0, r(dfdfn, "No. 2", 2.0, 6.0).crFb, 0.0)

        val dry = r(dfdfn, "Select Structural", 2.0, 4.0).wetService
        assertEquals(listOf(1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0), listOf(dry.fb, dry.ft, dry.fv, dry.fcPerp, dry.fc, dry.e, dry.eMin))
        // Select Structural 2x4: Fb 1,350 x 1.5 = 2,025 > 1,150 -> 0.85 ; Fc 1,700 x 1.15 > 750 -> 0.8
        val a = r(dfdfn, "Select Structural", 2.0, 4.0, wet = true).wetService
        assertEquals(listOf(0.85, 1.0, 0.97, 0.67, 0.8, 0.9, 0.9), listOf(a.fb, a.ft, a.fv, a.fcPerp, a.fc, a.e, a.eMin))
        // the Fb test uses (Fb)(CF): No. 2 Fb 850 <= 1,150 but 850 x 1.5 = 1,275 > 1,150 -> 0.85 ; 2x12: 850 x 1.0 -> 1.0
        assertEquals(0.85, r(dfdfn, "No. 2", 2.0, 4.0, wet = true).wetService.fb, 0.0)
        assertEquals(1.0, r(dfdfn, "No. 2", 2.0, 12.0, wet = true).wetService.fb, 0.0)
        // the Fc test uses (Fc)(CF): D Fir-L-HF No. 3 Fc 725 <= 750 but 725 x 1.15 (2x4) = 833.75 > 750 -> 0.8 ; 2x12: 725 -> 1.0
        assertEquals(0.8, r(dfhf, "No. 3", 2.0, 4.0, wet = true).wetService.fc, 0.0)
        assertEquals(1.0, r(dfhf, "No. 3", 2.0, 12.0, wet = true).wetService.fc, 0.0)
        // Utility 2x3: Fb 250 x 0.4, Fc 900 x 0.6 = 540 <= 750 -> both 1.0
        val u = r(dfdfn, "Utility", 2.0, 3.0, wet = true).wetService
        assertEquals(listOf(1.0, 1.0), listOf(u.fb, u.fc))
    }
}
