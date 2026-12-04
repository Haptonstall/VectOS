package com.lz.solver.material

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * NDS 2024 Supplement Table 4G source data. The structural checks guard the extraction; the spot checks are groups
 * read by eye from the printed table (not from the extraction code).
 */
class Nds2024Table4GTest {

    private val t = Nds2024Table4G
    private val grades8 = listOf("Select Structural", "No. 1", "No. 2", "No. 3", "Stud", "Construction", "Standard", "Utility")
    private val grades9 = listOf("Select Structural", "No. 1 & Btr", "No. 1", "No. 2", "No. 3", "Stud", "Construction", "Standard", "Utility")

    @Test
    fun `the table has the printed shape`() {
        assertEquals(47, t.groups.size)
        assertEquals(63, t.stampings.size)
        assertEquals(380, t.groups.sumOf { it.rows.size })
        assertEquals(4, t.groups.count { it.rows.size == 9 })
        for ((i, g) in t.groups.withIndex()) {
            val id = "group $i ${g.stampings.first().label}"
            assertEquals(id, if (g.rows.size == 9) grades9 else grades8, g.rows.map { it.grade })
            // size cells: Select Structural .. Stud are "2" & wider", Construction, Standard, Utility "2" - 4" wide"
            assertEquals(id, listOf("2\" & wider"), g.rows.takeWhile { it.grade != "Construction" }.map { it.sizeClassification }.distinct())
            assertEquals(id, listOf("2\" - 4\" wide"), g.rows.dropWhile { it.grade != "Construction" }.map { it.sizeClassification }.distinct())
            assertTrue(id, g.stampings.all { it.label.isNotBlank() && it.description.isNotBlank() && it.gradingRulesAgencies.isNotEmpty() })
            assertTrue(id, g.note.startsWith("Tabulated des") && "minimum values for" in g.note && " in Table 4" in g.note)   // printed typos kept: "desing", "values for from the"
            assertTrue(id, !g.note.contains("  "))
        }
        // the four groups with a No. 1 & Btr row
        assertEquals(setOf("DF-L/DF-L(N)", "D Fir-L-HF", "WH-S Fir"), t.groups.filter { it.rows.size == 9 }.flatMap { it.stampings }.map { it.label }.filter { it in setOf("DF-L/DF-L(N)", "D Fir-L-HF", "WH-S Fir") }.toSet())
        assertEquals(setOf("PLIB", "TP", "WWPA", "NLGA", "SPIB", "NELMA").containsAll(t.stampings.flatMap { it.first.gradingRulesAgencies }.toSet()), true)
    }

    @Test
    fun `every row is internally consistent`() {
        for (g in t.groups) {
            val id = g.stampings.first().label
            assertEquals(id, 1, g.rows.map { it.fv }.toSet().size)
            assertEquals(id, 1, g.rows.map { it.fcPerp }.toSet().size)
            assertTrue(id, g.specificGravity in 0.30..0.60)
            for (r in g.rows) {
                assertTrue("$id ${r.grade}", r.eMin < r.e && r.eMin > 0.2 && r.e in 0.8..2.5)
                assertTrue("$id ${r.grade}", r.fb > 0 && r.ft > 0 && r.fc > 0 && r.fv > 0)
            }
        }
        // footnote 5 (Scots Pine from Germany) is printed only on stampings that name Germany
        for (g in t.groups.filter { 5 in it.footnotes }) assertTrue(g.stampings.first().label, g.stampings.any { "GER" in it.label || "GERMANY" in it.description })
        assertEquals(18, t.groups.count { 5 in it.footnotes })
    }

    private fun vals(r: Nds2024Table4G.Row) = listOf(r.fb, r.ft, r.fv, r.fcPerp, r.fc)

    private fun row(g: Nds2024Table4G.Group, grade: String) = g.rows.first { it.grade == grade }

    @Test
    fun `groups read from the printed pages`() {
        val a = t.find("As-N Spr-Sc P (I) AUS ROM UKR")!!
        assertEquals(listOf("PLIB"), a.stampings.single().gradingRulesAgencies)
        assertEquals(0.38, a.specificGravity, 0.0)
        assertEquals(listOf(1250, 575, 100, 260, 1200), vals(row(a, "Select Structural")))
        assertEquals(listOf(1.5, 0.55), listOf(row(a, "Select Structural").e, row(a, "Select Structural").eMin))
        assertEquals(listOf(850, 375, 100, 260, 1200), vals(row(a, "Construction")))
        assertEquals(listOf(225, 100, 100, 260, 650), vals(row(a, "Utility")))
        assertEquals(listOf(1.0, 0.37), listOf(row(a, "Utility").e, row(a, "Utility").eMin))
        assertTrue(a.note.contains("NORWAY SPRUCE from ROMANIA & UKRAINE"))

        val b = t.find("AS/NSPR/SCOTP(I)AUS/GER")!!
        assertEquals(listOf("TP"), b.stampings.single().gradingRulesAgencies)
        assertEquals(listOf(5), b.footnotes)
        assertEquals(0.42, b.specificGravity, 0.0)
        assertEquals(listOf(1200, 550, 135, 260, 1200), vals(row(b, "Select Structural")))
        assertEquals(listOf(0.9, 0.33), listOf(row(b, "Utility").e, row(b, "Utility").eMin))

        // three stampings share one set of values and one agency cell spans two agencies
        val c = t.find("DF-L/DF-L(N)")!!
        assertEquals(listOf("DF/DF-N", "DF-L/DF-L(N)", "DF-L/DF(N)"), c.stampings.map { it.label })
        assertEquals(listOf(listOf("TP"), listOf("PLIB", "WWPA"), listOf("PLIB")), c.stampings.map { it.gradingRulesAgencies })
        assertEquals(0.49, c.specificGravity, 0.0)
        assertEquals(listOf(1350, 825, 180, 625, 1700), vals(row(c, "Select Structural")))
        assertEquals(listOf(1.9, 0.69), listOf(row(c, "Select Structural").e, row(c, "Select Structural").eMin))
        assertEquals(listOf(1150, 750, 180, 625, 1550), vals(row(c, "No. 1 & Btr")))
        assertEquals(listOf(850, 500, 180, 625, 1350), vals(row(c, "No. 2")))
        assertEquals(listOf(250, 150, 180, 625, 900), vals(row(c, "Utility")))

        // one agency cell (PLIB) spans two stampings
        val d = t.find("D Fir-L-HF")!!
        assertEquals(listOf("D Fir-L-HF", "DF-HF"), d.stampings.map { it.label })
        assertTrue(d.stampings.all { it.gradingRulesAgencies == listOf("PLIB") })
        assertEquals(0.43, d.specificGravity, 0.0)
        assertEquals(listOf(1400, 925, 150, 405, 1500), vals(row(d, "Select Structural")))
        assertEquals(listOf(1100, 725, 150, 405, 1350), vals(row(d, "No. 1 & Btr")))
        assertEquals(listOf(250, 150, 150, 405, 850), vals(row(d, "Utility")))
        assertTrue(d.note.endsWith("DOUGLAS FIR-LARCH; HEM-FIR"))

        val e = t.find("DF-HF-SPF")!!
        assertEquals(listOf(1250, 700, 135, 405, 1400), vals(row(e, "Select Structural")))
        assertEquals(0.42, e.specificGravity, 0.0)

        // four stampings sharing one value set (Norway Spruce & Scots Pine from the Baltic states)
        val f = t.find("N Spr-Sc P(I) EST")!!
        assertEquals(listOf("N Spr-Sc P(I) EST", "N Spr-Sc P(I) LAT", "N Spr-Sc P(I) LTH", "NSPR/SCOTP(I)LAT/LTH"), f.stampings.map { it.label })
        assertEquals(listOf("PLIB", "PLIB", "PLIB", "TP"), f.stampings.map { it.gradingRulesAgencies.single() })
        assertEquals(listOf(1150, 525, 130, 430, 1150), vals(row(f, "Select Structural")))
        assertEquals(0.42, f.specificGravity, 0.0)

        // five stampings, the third with a small superscript letter on its label
        val g = t.find("SPF/SPF-S")!!
        assertEquals(5, g.stampings.size)
        assertEquals(listOf("TP", "PLIB", "WWPA", "NLGA", "NLGA"), g.stampings.map { it.gradingRulesAgencies.single() })
        assertEquals(listOf("s"), g.stampings[2].superscripts)
        assertEquals(0.36, g.specificGravity, 0.0)
        assertEquals(listOf(1250, 575, 135, 335, 1200), vals(row(g, "Select Structural")))
        assertEquals(listOf(225, 100, 135, 335, 675), vals(row(g, "Utility")))
        assertEquals(listOf(0.9, 0.33), listOf(row(g, "Utility").e, row(g, "Utility").eMin))

        val h = t.find("SYP/WEST WOODS/NORTH SPECIES")!!
        assertEquals(0.35, h.specificGravity, 0.0)
        assertEquals(listOf(900, 400, 110, 335, 1050), vals(row(h, "Select Structural")))
        assertEquals(listOf(700, 325, 110, 335, 1050), vals(row(h, "Construction")))
        assertEquals(listOf(0.8, 0.29), listOf(row(h, "Utility").e, row(h, "Utility").eMin))
        assertTrue(h.note.endsWith("SOUTHERN PINE; WESTERN WOODS; NORTHERN SPECIES"))

        val i = t.find("WH-S Fir")!!
        assertEquals(listOf(975, 625, 150, 405, 1350), vals(row(i, "No. 1")))
        assertEquals(listOf(500, 300, 150, 405, 725), vals(row(i, "No. 3")))
        assertEquals(1_200_000, row(i, "No. 3").ePsi)
        assertEquals(440_000, row(i, "No. 3").eMinPsi)

        val j = t.find("NSPR/SCOTP(I)EST/FIN/GER/LIT/ROM/SW/UKR")!!
        assertEquals(0.38, j.specificGravity, 0.0)
        assertEquals(listOf(200, 75, 100, 210, 600), vals(row(j, "Utility")))
        assertEquals(listOf(5), j.footnotes)
    }
}
