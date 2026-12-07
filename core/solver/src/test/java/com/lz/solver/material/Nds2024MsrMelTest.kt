package com.lz.solver.material

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * NDS 2024 Table 4C (MSR / MEL) resolution. Expected values are read from the printed 2024 Supplement pages
 * (Table 4C and its footnote 2 / 3 / Adjustment Factors page), not from the code under test.
 */
class Nds2024MsrMelTest {

    private fun blocks(block: () -> Unit): String {
        try { block() } catch (e: CodeDataBlockedException) { return e.message ?: "" }
        fail("expected CodeDataBlockedException"); return ""
    }

    private fun d(designation: String, agency: String, species: String, stampedE: Int? = null, stampedEmin: Int? = null,
                  stampedFt: Int? = null, g055: Boolean = false) =
        Nds2024MsrMel.design(Nds2024MsrMel.Input(designation, agency, species, stampedE, stampedEmin, stampedFt, g055))

    @Test
    fun `designations printed twice for different agencies resolve by agency`() {
        // 1450f-1.3E: NELMA/NLGA/PLIB/WWPA Ft 800 Fc 1,625; SPIB Ft 825 Fc 1,600
        assertEquals(800.0, d("1450f-1.3E", "NELMA", "Spruce-Pine-Fir (S)").ft, 0.0)
        assertEquals(1625.0, d("1450f-1.3E", "WWPA", "Hem-Fir").fc, 0.0)
        assertEquals(825.0, d("1450f-1.3E", "SPIB", "Southern Pine").ft, 0.0)
        assertEquals(1600.0, d("1450f-1.3E", "SPIB", "Southern Pine").fc, 0.0)
        // 1650f-1.6E: SPIB Ft 1,020, PLIB Ft 1,175
        assertEquals(1020.0, d("1650f-1.6E", "SPIB", "Southern Pine").ft, 0.0)
        assertEquals(1175.0, d("1650f-1.6E", "PLIB", "Hem-Fir").ft, 0.0)
    }

    @Test
    fun `designations printed twice for the same agency need the stamped Ft`() {
        for ((des, fts) in listOf("1950f-1.9E" to (900 to 1375), "2250f-2.0E" to (1600 to 1750), "2500f-2.2E" to (1750 to 1925))) {
            val sp = if (des == "2500f-2.2E") "Hem-Fir" else "Douglas Fir-Larch"
            assertTrue(blocks { d(des, "PLIB", sp) }.contains("grade stamp"))
            assertEquals(fts.first.toDouble(), d(des, "PLIB", sp, stampedFt = fts.first).ft, 0.0)
            assertEquals(fts.second.toDouble(), d(des, "PLIB", sp, stampedFt = fts.second).ft, 0.0)
            // footnote 3: a stamped Ft that matches neither printed row is used as stamped (Fb, Fc, E, Emin do not differ)
            assertEquals(1000.0, d(des, "PLIB", sp, stampedFt = 1000).ft, 0.0)
        }
        // 1950f-1.9E PLIB: Fb 1,950, Fc 1,825, E 1,900,000, Emin 970,000
        val r = d("1950f-1.9E", "PLIB", "Douglas Fir-Larch", stampedFt = 1375)
        assertEquals(listOf(1950.0, 1825.0, 1900000.0, 970000.0), listOf(r.fb, r.fc, r.e, r.eMin))
    }

    @Test
    fun `full row plus footnote 2 species values`() {
        // 2250f-1.9E NLGA: 2,250 / 1,750 / 1,925 / 1,900,000 / 970,000. Douglas Fir-Larch (N), 1.2 to 1.9: G 0.49, Fv 180, Fc-perp 625
        val r = d("2250f-1.9E", "NLGA", "Douglas Fir-Larch (N)")
        assertEquals(listOf(2250.0, 1750.0, 1925.0, 1900000.0, 970000.0, 180.0, 625.0, 0.49),
            listOf(r.fb, r.ft, r.fc, r.e, r.eMin, r.fv, r.fcPerp, r.specificGravity))
        // M-24 NLGA (MEL): 2,700 / 1,800 / 2,100 / 1,900,000 / 890,000; Spruce-Pine-Fir, 1.8 to 1.9 NLGA: G 0.46, Fv 160, Fc-perp 525
        val m = d("M-24", "NLGA", "Spruce-Pine-Fir")
        assertEquals(listOf(2700.0, 1800.0, 2100.0, 1900000.0, 890000.0, 160.0, 525.0, 0.46),
            listOf(m.fb, m.ft, m.fc, m.e, m.eMin, m.fv, m.fcPerp, m.specificGravity))
    }

    @Test
    fun `species rows depend on the agency and on E`() {
        // 2100f-1.8E (E 1.8) with Spruce-Pine-Fir (S): PLIB/WWPA 1.8 to 1.9 -> 0.46 / 160 / 555; NELMA 1.2 to 1.9 -> 0.42 / 150 / 465
        assertEquals(listOf(0.46, 160.0, 555.0), d("2100f-1.8E", "PLIB", "Spruce-Pine-Fir (S)").let { listOf(it.specificGravity, it.fv, it.fcPerp) })
        assertEquals(listOf(0.42, 150.0, 465.0), d("2100f-1.8E", "NELMA", "Spruce-Pine-Fir (S)").let { listOf(it.specificGravity, it.fv, it.fcPerp) })
        // 900f-1.0E (E 1.0), Hem-Fir 1.0 to 1.5 WWPA -> 0.43 / 150 / 405
        assertEquals(listOf(0.43, 150.0, 405.0), d("900f-1.0E", "WWPA", "Hem-Fir").let { listOf(it.specificGravity, it.fv, it.fcPerp) })
        // 1800f-1.6E (E 1.6), Hem-Fir 1.6 WWPA -> 0.44 / 155 / 510
        assertEquals(listOf(0.44, 155.0, 510.0), d("1800f-1.6E", "WWPA", "Hem-Fir").let { listOf(it.specificGravity, it.fv, it.fcPerp) })
    }

    @Test
    fun `Southern Pine 1_8E asterisk row`() {
        // printed Southern Pine 1.8*: G 0.57, Fv 190, Fc-perp 805; stamped G 0.55: Fv 175, Fc-perp 565
        val printed = d("2100f-1.8E", "SPIB", "Southern Pine")
        assertEquals(listOf(0.57, 190.0, 805.0), listOf(printed.specificGravity, printed.fv, printed.fcPerp))
        val stamped = d("2100f-1.8E", "SPIB", "Southern Pine", g055 = true)
        assertEquals(listOf(0.55, 175.0, 565.0), listOf(stamped.specificGravity, stamped.fv, stamped.fcPerp))
        // 1.7E is "1.0 to 1.7": G 0.55, Fv 175, Fc-perp 565; the G = 0.55 exception is not printed for it
        assertEquals(175.0, d("1950f-1.7E", "SPIB", "Southern Pine").fv, 0.0)
        blocks { d("1950f-1.7E", "SPIB", "Southern Pine", g055 = true) }
    }

    @Test
    fun `stamped E replaces the table E and needs a stamped Emin`() {
        // 1800f-1.6E NLGA, stamp says E 1.7: Emin is not printed for that, so it must be supplied
        assertTrue(blocks { d("1800f-1.6E", "NLGA", "Douglas Fir-Larch (N)", stampedE = 1_700_000) }.contains("Emin"))
        val r = d("1800f-1.6E", "NLGA", "Douglas Fir-Larch (N)", stampedE = 1_700_000, stampedEmin = 860_000)
        assertEquals(1_700_000.0, r.e, 0.0)
        assertEquals(860_000.0, r.eMin, 0.0)
        assertEquals(1750.0, r.fc, 0.0)        // Fc stays the Table 4C value for that Fb
        assertEquals(1800.0, r.fb, 0.0)
        // the species row follows the stamped E: Douglas Fir-Larch (N) 1.2 to 1.9 either way, so use 2.0 to see it move
        val hi = d("1800f-1.6E", "NLGA", "Douglas Fir-Larch (N)", stampedE = 2_000_000, stampedEmin = 1_020_000)
        assertEquals(listOf(0.53, 180.0, 715.0), listOf(hi.specificGravity, hi.fv, hi.fcPerp))
        // a stamped Ft replaces the table Ft
        assertEquals(1200.0, d("1800f-1.6E", "NLGA", "Douglas Fir-Larch (N)", stampedFt = 1200).ft, 0.0)
        // an E that is not a tenth of a million cannot be placed in the footnote 2 table
        blocks { d("1800f-1.6E", "NLGA", "Douglas Fir-Larch (N)", stampedE = 1_650_000, stampedEmin = 840_000) }
    }

    @Test
    fun `unprinted combinations are blocked`() {
        blocks { d("9999f-9.9E", "NLGA", "Hem-Fir") }                  // no such grade
        blocks { d("900f-1.4E", "NLGA", "Hem-Fir") }                   // 900f-1.4E is printed for PLIB only
        blocks { d("900f-1.0E", "WWPA", "Birch") }                     // species not in footnote 2
        blocks { d("900f-1.0E", "NELMA", "Hem-Fir") }                  // Hem-Fir footnote 2 prints PLIB, WWPA only
        // Englemann Spruce-Lodgepole Pine is printed "1.0 and higher" and "1.5 and higher" for WWPA: E >= 1.5 is ambiguous
        val low = d("1200f-1.2E", "WWPA", "Englemann Spruce- Lodgepole Pine")
        assertEquals(listOf(0.38, 135.0, 335.0), listOf(low.specificGravity, low.fv, low.fcPerp))
        assertTrue(blocks { d("1650f-1.5E", "WWPA", "Englemann Spruce- Lodgepole Pine") }.contains("more than one row"))
    }

    @Test
    fun `flat use factor is the 2 inch thickness column only`() {
        val expected = mapOf(2.0 to 1.0, 3.0 to 1.0, 4.0 to 1.1, 5.0 to 1.1, 6.0 to 1.15, 8.0 to 1.15, 10.0 to 1.2, 12.0 to 1.2, 14.0 to 1.2)
        for ((w, v) in expected) assertEquals("width $w", v, Nds2024MsrMel.flatUseCfu(2.0, w), 0.0)
        blocks { Nds2024MsrMel.flatUseCfu(4.0, 6.0) }   // no 4" thickness column in Table 4C
        blocks { Nds2024MsrMel.flatUseCfu(2.0, 7.0) }   // not a printed nominal width
    }

    @Test
    fun `repetitive member factor is 1_15 only when the user marks it and the member is 2 to 4 inches thick`() {
        assertEquals(1.15, Nds2024MsrMel.repetitiveMemberCr(2.0, true), 0.0)
        assertEquals(1.15, Nds2024MsrMel.repetitiveMemberCr(4.0, true), 0.0)
        assertEquals(1.0, Nds2024MsrMel.repetitiveMemberCr(2.0, false), 0.0)
        assertEquals(1.0, Nds2024MsrMel.repetitiveMemberCr(6.0, true), 0.0)
    }

    @Test
    fun `wet service thresholds have no size factor`() {
        // Fb <= 1,150 -> 1.0 ; Fc <= 750 -> 1.0 ; others fixed
        val a = Nds2024MsrMel.wetService(1100.0, 1500.0)    // M-6 Fb 1,100 psi (Fc 1,300)
        assertEquals(listOf(1.0, 1.0, 0.97, 0.67, 0.8, 0.9, 0.9), listOf(a.fb, a.ft, a.fv, a.fcPerp, a.fc, a.e, a.eMin))
        assertEquals(1.0, Nds2024MsrMel.wetService(1150.0, 1050.0).fb, 0.0)
        assertEquals(0.85, Nds2024MsrMel.wetService(1200.0, 1400.0).fb, 0.0)
        assertEquals(0.85, Nds2024MsrMel.wetService(1151.0, 1400.0).fb, 0.0)
        assertEquals(1.0, Nds2024MsrMel.wetService(2000.0, 750.0).fc, 0.0)
        assertEquals(0.8, Nds2024MsrMel.wetService(2000.0, 751.0).fc, 0.0)
    }
}
