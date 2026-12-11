package com.lz.solver.material

import com.lz.solver.material.Nds2024Glulam.Input
import com.lz.solver.material.Nds2024Glulam.Layup
import com.lz.solver.material.Nds2024Glulam.Member
import com.lz.solver.material.Nds2024Glulam.Options
import com.lz.solver.material.Nds2024Glulam.SwSpecies
import com.lz.solver.material.Nds2024Glulam.Table
import com.lz.solver.material.Nds2024Glulam.Use
import com.lz.solver.material.Nds2024Glulam.Wane
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * NDS 2024 structural glued laminated timber (Tables 5A to 5D). Row values are read from the printed 2024 Supplement pages;
 * factors are hand calculated from the printed Adjustment Factors pages (CV values worked independently).
 */
class Nds2024GlulamTest {

    private fun blocks(block: () -> Unit): String {
        try { block() } catch (e: CodeDataBlockedException) { return e.message ?: "" }
        fail("expected CodeDataBlockedException"); return ""
    }

    private val bendX = Use.BENDING_PERPENDICULAR_TO_WIDE_FACES
    private val axial = Use.AXIAL_OR_PARALLEL_TO_WIDE_FACES

    private fun bend(id: String, n: Int = 8, b: Double = 5.125, d: Double = 24.0, span: Double? = null, o: Options = Options()) =
        Nds2024Glulam.resolve(id, Member(b, d, n, bendX, span), o)

    private fun ax(id: String, n: Int = 3, b: Double = 5.125, d: Double = 12.0, o: Options = Options()) =
        Nds2024Glulam.resolve(id, Member(b, d, n, axial), o)

    @Test
    fun `entries`() {
        assertEquals(7, Nds2024Glulam.entries(Table.T5A).size)
        assertEquals(56, Nds2024Glulam.entries(Table.T5A_EXPANDED).size)
        assertEquals(30, Nds2024Glulam.entries(Table.T5B).size)
        assertEquals(21, Nds2024Glulam.entries(Table.T5C).size)
        assertEquals(37, Nds2024Glulam.entries(Table.T5D).size)
        assertEquals(151, Nds2024Glulam.entries.size)
        assertEquals(151, Nds2024Glulam.entries.map { it.id }.distinct().size)
        for (e in Nds2024Glulam.entries) assertEquals(e, Nds2024Glulam.entry(e.id))
        // required inputs
        assertEquals(setOf(Input.SOUTHERN_PINE), Nds2024Glulam.entry("5A|16F-1.3E")!!.inputs)
        assertEquals(setOf(Input.SOUTHERN_PINE, Input.WANE), Nds2024Glulam.entry("5A|20F-1.5E")!!.inputs)
        assertTrue(Nds2024Glulam.entry("5A|28F-2.1E")!!.inputs.isEmpty())   // printed as Southern Pine
        assertEquals(setOf(Input.WANE), Nds2024Glulam.entry("5AX|24F-V4 SP/SP")!!.inputs)
        assertEquals(setOf(Input.SW_SPECIES), Nds2024Glulam.entry("5B|22")!!.inputs)
        assertEquals(listOf("5B|22"), Nds2024Glulam.entries(Table.T5B).filter { Input.SW_SPECIES in it.inputs }.map { it.id })
        assertTrue(Nds2024Glulam.entries(Table.T5C).all { !it.softwood })
        assertNull(Nds2024Glulam.entry("5A|99F"))
    }

    @Test
    fun `optional choices offered per entry`() {
        val o = Nds2024Glulam.Option.values().toSet()
        // basic stress classes: balanced layup for all; the Southern Pine shear and fastener G options on 24F-1.8E and 26F-1.9E; 30F width
        for (e in Nds2024Glulam.entries(Table.T5A)) assertTrue(e.id, Nds2024Glulam.Option.BALANCED_LAYUP in e.options)
        assertEquals(setOf(Nds2024Glulam.Option.BALANCED_LAYUP, Nds2024Glulam.Option.SOUTHERN_PINE_SHEAR_INCREASE, Nds2024Glulam.Option.SOUTHERN_PINE_FASTENER_G055),
            Nds2024Glulam.entry("5A|24F-1.8E")!!.options)
        assertEquals(setOf("5A|24F-1.8E", "5A|26F-1.9E"),
            Nds2024Glulam.entries(Table.T5A).filter { Nds2024Glulam.Option.SOUTHERN_PINE_SHEAR_INCREASE in it.options }.map { it.id }.toSet())
        assertEquals(setOf(Nds2024Glulam.Option.BALANCED_LAYUP), Nds2024Glulam.entry("5A|16F-1.3E")!!.options)
        assertTrue(Nds2024Glulam.Option.MANUFACTURER_QUALIFIED_WIDER_THAN_6_IN in Nds2024Glulam.entry("5A|30F-2.1E")!!.options)
        assertFalse(Nds2024Glulam.Option.MANUFACTURER_QUALIFIED_WIDER_THAN_6_IN in Nds2024Glulam.entry("5A|28F-2.1E")!!.options)
        // expanded: the 30F combinations carry the width option, nothing else
        for (e in Nds2024Glulam.entries(Table.T5A_EXPANDED)) {
            val is30F = e.name.startsWith("30F")
            assertEquals(e.id, if (is30F) setOf(Nds2024Glulam.Option.MANUFACTURER_QUALIFIED_WIDER_THAN_6_IN) else emptySet<Nds2024Glulam.Option>(), e.options)
        }
        for (t in listOf(Table.T5B, Table.T5C, Table.T5D)) for (e in Nds2024Glulam.entries(t)) assertTrue(e.id, e.options.isEmpty())
        // the offered options are exactly the ones that resolve; the others block
        val sp = Options(southernPine = true)
        bend("5A|24F-1.8E", o = sp.copy(southernPineShearIncrease = true))
        blocks { bend("5A|16F-1.3E", o = sp.copy(southernPineShearIncrease = true)) }
        assertTrue(o.size == 4)
    }

    @Test
    fun `every entry resolves for a suitable member`() {
        for (e in Nds2024Glulam.entries) {
            val o = Options(southernPine = false, wane = Wane.NONE, swSpecies = emptySet(), manufacturerQualifiedWiderThan6In = true)
            val x = when (e.table) {
                Table.T5A, Table.T5A_EXPANDED, Table.T5C -> bend(e.id, o = o)
                else -> ax(e.id, n = 2, o = o)
            }
            assertEquals(e.id, x.entryId)
            assertTrue(e.id, x.fbxPos > 0 && x.fc > 0 && x.fvx > 0 && x.fvy > 0 && x.ex > 0 && x.exMin > 0)
            assertEquals(e.id, if (e.softwood && e.southernPine == true) 20 else 10, x.cvExponent.let { if (e.table == Table.T5A && e.southernPine == null) 10 else it })
        }
    }

    @Test
    fun `table choice follows lamination count and use`() {
        assertTrue(blocks { bend("5A|24F-1.8E", n = 3, o = Options(southernPine = false)) }.contains("5B"))
        assertTrue(blocks { Nds2024Glulam.resolve("5A|24F-1.8E", Member(5.125, 24.0, 8, axial), Options(southernPine = false)) }.contains("5B"))
        assertTrue(blocks { bend("5C|12F-V1", n = 3) }.contains("5D"))
        // Tables 5B and 5D: not for 4 or more laminations in bending perpendicular to the wide faces
        assertTrue(blocks { bend("5B|1", n = 4) }.contains("5A"))
        assertTrue(blocks { bend("5D|H1", n = 6) }.contains("5C"))
        ax("5B|1", n = 8)                                   // axial members of any lamination count
        Nds2024Glulam.resolve("5B|1", Member(5.125, 12.0, 3, bendX), Options())   // 3 laminations in bending
        blocks { ax("5B|1", n = 1) }
        blocks { Nds2024Glulam.resolve("9X|nothing", Member(5.125, 12.0, 4, bendX)) }
    }

    @Test
    fun `Table 5A stress class values`() {
        // printed 24F-1.8E: 2400 1450 650 265 1.9 1.8 0.95 | 1450 560 230 1.7 1.6 0.85 | 1100 1600 0.50
        val x = bend("5A|24F-1.8E", o = Options(southernPine = false))
        assertEquals(listOf(2400.0, 1450.0, 650.0, 265.0, 1450.0, 560.0, 230.0, 1100.0, 1600.0, 0.50),
            listOf(x.fbxPos, x.fbxNeg, x.fcPerpXTensionFace, x.fvx, x.fby, x.fcPerpY, x.fvy, x.ft, x.fc, x.gTopBottomFace))
        assertEquals(listOf(1_900_000.0, 1_800_000.0, 950_000.0, 1_700_000.0, 1_600_000.0, 850_000.0),
            listOf(x.exTrue, x.ex, x.exMin, x.eyTrue, x.ey, x.eyMin))
        assertEquals(10, x.cvExponent)
        assertEquals(20, bend("5A|24F-1.8E", o = Options(southernPine = true)).cvExponent)
        assertEquals(20, bend("5A|30F-2.1E", o = Options(manufacturerQualifiedWiderThan6In = true)).cvExponent)
        assertTrue(blocks { bend("5A|24F-1.8E") }.contains("Southern Pine"))
        // 28F-2.1E printed as Southern Pine: Ex min 1.09 in the basic table
        assertEquals(1_090_000.0, bend("5A|28F-2.1E", n = 10).exMin, 0.0)
    }

    @Test
    fun `volume factor`() {
        // (21/L)^(1/x) (12/d)^(1/x) (5.125/b)^(1/x) <= 1.0, hand calculated
        assertEquals(0.93760, Nds2024Glulam.volumeFactor(10, 20.0, 24.0, 5.125), 5e-6)
        assertEquals(0.96830, Nds2024Glulam.volumeFactor(20, 20.0, 24.0, 5.125), 5e-6)
        assertEquals(0.79629, Nds2024Glulam.volumeFactor(10, 40.0, 36.0, 8.75), 5e-6)
        assertEquals(0.89235, Nds2024Glulam.volumeFactor(20, 40.0, 36.0, 8.75), 5e-6)
        assertEquals(0.94869, Nds2024Glulam.volumeFactor(10, 18.0, 18.0, 6.75), 5e-6)
        assertEquals(1.0, Nds2024Glulam.volumeFactor(10, 10.0, 12.0, 5.125), 0.0)
        // b is capped at 10.75": a 12.25" wide member uses 10.75 (30 ft, 30 in deep: 0.81761)
        assertEquals(0.81761, Nds2024Glulam.volumeFactor(10, 30.0, 30.0, 12.25), 5e-6)
        assertEquals(Nds2024Glulam.volumeFactor(10, 30.0, 30.0, 10.75), Nds2024Glulam.volumeFactor(10, 30.0, 30.0, 12.25), 0.0)
        // through resolve
        val x = bend("5A|16F-1.3E", b = 12.25, d = 30.0, span = 30.0, o = Options(southernPine = false))
        assertEquals(0.81761, x.volumeFactor!!, 5e-6)
        assertEquals(10.75, x.bForVolumeFactorIn, 0.0)
        assertTrue(x.notes.any { it.contains("capped") })
        assertNull(bend("5A|16F-1.3E", o = Options(southernPine = false)).volumeFactor)          // no span given
        assertNull(ax("5B|1").volumeFactor)
        assertEquals(0.96830, bend("5A|24F-1.8E", d = 24.0, span = 20.0, o = Options(southernPine = true)).volumeFactor!!, 5e-6)
        // hardwood: x is always 10
        assertEquals(10, bend("5C|12F-V1").cvExponent)
    }

    @Test
    fun `flat use and wet service`() {
        val table = mapOf(10.75 to 1.01, 10.5 to 1.01, 8.75 to 1.04, 8.5 to 1.04, 6.75 to 1.07, 5.125 to 1.10, 5.0 to 1.10, 3.125 to 1.16, 3.0 to 1.16, 2.5 to 1.19, 12.0 to 1.0, 14.25 to 1.0)
        for ((b, v) in table) assertEquals("b=$b", v, Nds2024Glulam.flatUseFactor(b)!!, 0.0)
        assertNull(Nds2024Glulam.flatUseFactor(11.5))      // under 12" and not printed
        assertNull(Nds2024Glulam.flatUseFactor(4.0))
        assertEquals(1.10, bend("5C|12F-V1", b = 5.125).cfuFby!!, 0.0)
        assertNull(bend("5C|12F-V1", b = 11.5).cfuFby)
        val w = bend("5C|12F-V1", o = Options(wetService = true)).wetService
        assertEquals(listOf(0.8, 0.8, 0.875, 0.53, 0.73, 0.833), listOf(w.fb, w.ft, w.fv, w.fcPerp, w.fc, w.eAndEMin))
        val d = bend("5C|12F-V1").wetService
        assertEquals(listOf(1.0, 1.0, 1.0, 1.0, 1.0, 1.0), listOf(d.fb, d.ft, d.fv, d.fcPerp, d.fc, d.eAndEMin))
    }

    @Test
    fun `shear factors Cvr and multiple piece laminations`() {
        val sp = Options(southernPine = false)
        assertEquals(listOf(1.0, 1.0), bend("5A|16F-1.3E", o = sp).let { listOf(it.fvxFactor, it.fvyFactor) })
        assertEquals(listOf(0.72, 0.72), bend("5A|16F-1.3E", o = sp.copy(cvrCondition = true)).let { listOf(it.fvxFactor, it.fvyFactor) })
        val mp = sp.copy(layup = Layup.MULTI_PIECE_NOT_EDGE_BONDED)
        for (n in listOf(5, 7, 9)) assertEquals("n=$n", 0.4, bend("5A|16F-1.3E", n = n, o = mp).fvyFactor, 1e-12)
        for (n in listOf(4, 6, 8, 10)) assertEquals("n=$n", 0.5, bend("5A|16F-1.3E", n = n, o = mp).fvyFactor, 1e-12)
        assertEquals(0.4, bend("5A|16F-1.3E", n = 5, o = mp).fvxFactor, 1e-12)                       // tables 5A/5C: both shears (flagged)
        // cumulative with Cvr: 0.72 x 0.4 = 0.288
        assertEquals(0.288, bend("5C|12F-V1", n = 7, o = mp.copy(cvrCondition = true)).fvyFactor, 1e-12)
        // 5B/5D print it for Fvy only
        val x = ax("5B|1", n = 5, o = mp)
        assertEquals(listOf(1.0, 0.4), listOf(x.fvxFactor, x.fvyFactor))
        // 2 laminations 0.84 and 3 laminations 0.95 on Fvy, cumulative with the others
        assertEquals(0.84, ax("5B|1", n = 2).fvyFactor, 1e-12)
        assertEquals(0.95, ax("5D|H1", n = 3).fvyFactor, 1e-12)
        assertEquals(1.0, ax("5B|1", n = 4).fvyFactor, 1e-12)
        assertEquals(0.84 * 0.72 * 0.5, ax("5B|1", n = 2, o = Options(cvrCondition = true, layup = Layup.MULTI_PIECE_NOT_EDGE_BONDED)).fvyFactor, 1e-12)
    }

    @Test
    fun `Southern Pine options`() {
        // wane (basic footnote 6): required only for Southern Pine on the marked classes
        val id = "5A|20F-1.5E"
        bend(id, o = Options(southernPine = false))                                              // not Southern Pine: no wane question
        assertTrue(blocks { bend(id, o = Options(southernPine = true)) }.contains("wane"))
        assertEquals(1.0, bend(id, o = Options(southernPine = true, wane = Wane.NONE)).fvxFactor, 0.0)
        assertEquals(0.83, bend(id, o = Options(southernPine = true, wane = Wane.ONE_SIDE)).fvxFactor, 1e-12)
        assertEquals(0.67, bend(id, o = Options(southernPine = true, wane = Wane.BOTH_SIDES)).fvxFactor, 1e-12)
        assertEquals(0.67 * 0.72, bend(id, o = Options(southernPine = true, wane = Wane.BOTH_SIDES, cvrCondition = true)).fvxFactor, 1e-12)
        assertEquals(1.0, bend(id, o = Options(southernPine = true, wane = Wane.BOTH_SIDES)).fvyFactor, 0.0)      // Fvx only
        // expanded 24F-V4 SP/SP: printed gTop 0.55, gSide 0.43, wane marker
        val e = Options(wane = Wane.ONE_SIDE)
        val x = bend("5AX|24F-V4 SP/SP", o = e)
        assertEquals(listOf(2400.0, 1650.0, 740.0, 650.0, 210.0, 0.55, 0.43), listOf(x.fbxPos, x.fbxNeg, x.fcPerpXTensionFace, x.fcPerpXCompressionFace, x.fvx, x.gTopBottomFace, x.gSideFace))
        assertEquals(0.83, x.fvxFactor, 1e-12)
        assertEquals(20, x.cvExponent)
        assertTrue(blocks { bend("5AX|24F-V4 SP/SP") }.contains("wane"))
        // shear increase to 300/260: marked Southern Pine classes only, opt in
        val up = bend("5A|24F-1.8E", o = Options(southernPine = true, southernPineShearIncrease = true))
        assertEquals(listOf(300.0, 260.0), listOf(up.fvx, up.fvy))
        assertEquals(listOf(265.0, 230.0), bend("5A|24F-1.8E", o = Options(southernPine = true)).let { listOf(it.fvx, it.fvy) })
        blocks { bend("5A|24F-1.8E", o = Options(southernPine = false, southernPineShearIncrease = true)) }
        blocks { bend("5A|16F-1.3E", o = Options(southernPine = true, southernPineShearIncrease = true)) }
        // fastener specific gravity 0.55
        val g = bend("5A|24F-1.8E", o = Options(southernPine = true, southernPineFastenerG055 = true))
        assertEquals(listOf(0.55, 0.55), listOf(g.gTopBottomFace, g.gSideFace))
        blocks { bend("5A|16F-1.3E", o = Options(southernPine = true, southernPineFastenerG055 = true)) }
        assertEquals(0.50, bend("5A|24F-1.8E", o = Options(southernPine = true)).gTopBottomFace, 0.0)
    }

    @Test
    fun `balanced layup and the Fbx minus increase`() {
        // 24F-1.8E: Fbx+ 2,400, Fbx- 1,450; balanced layup sets Fbx- = Fbx+; the 1,850/1,950 increase is not applied
        val x = bend("5A|24F-1.8E", o = Options(southernPine = false))
        assertEquals(1450.0, x.fbxNeg, 0.0)
        assertEquals(2400.0, bend("5A|24F-1.8E", o = Options(southernPine = false, balancedLayup = true)).fbxNeg, 0.0)
        blocks { bend("5AX|24F-V4 DF/DF", o = Options(balancedLayup = true)) }
        assertTrue(Nds2024Glulam.entry("5A|24F-1.8E")!!.hints.contains(Nds2024Glulam.Hints.FBX_NEG_INCREASE))
    }

    @Test
    fun `more than 15 laminations and the Ex min decision`() {
        // basic 28F-2.1E: printed Ex true 2.2, Ex 2.1, Ex min 1.09
        val a = bend("5A|28F-2.1E", n = 15)
        assertEquals(listOf(2_200_000.0, 2_100_000.0, 1_090_000.0), listOf(a.exTrue, a.ex, a.exMin))
        val b = bend("5A|28F-2.1E", n = 16)
        assertEquals(listOf(2_100_000.0, 2_000_000.0, 1_060_000.0), listOf(b.exTrue, b.ex, b.exMin))
        assertEquals(listOf(2_100_000.0, 2_000_000.0, 1_060_000.0), bend("5A|30F-2.1E", n = 20, o = Options(manufacturerQualifiedWiderThan6In = true)).let { listOf(it.exTrue, it.ex, it.exMin) })
        // classes without the marker do not change
        assertEquals(2_000_000.0, bend("5A|26F-1.9E", n = 20, o = Options(southernPine = false)).exTrue!!, 0.0)
        // expanded 28F-E1 SP/SP prints Ex min 1.11; the standing decision uses 1.09, and more than 15 laminations 1.06 (Ex 2.0; Ex true kept)
        val c = bend("5AX|28F-E1 SP/SP", n = 15)
        assertEquals(listOf(2_200_000.0, 2_100_000.0, 1_090_000.0), listOf(c.exTrue, c.ex, c.exMin))
        assertTrue(c.notes.any { it.contains("1.09") })
        val d = bend("5AX|28F-E1 SP/SP", n = 16)
        assertEquals(listOf(2_200_000.0, 2_000_000.0, 1_060_000.0), listOf(d.exTrue, d.ex, d.exMin))
        // other expanded combinations keep their printed values (24F-V4 DF/DF Ex min 0.95)
        assertEquals(950_000.0, bend("5AX|24F-V4 DF/DF").exMin, 0.0)
    }

    @Test
    fun `30F width limit`() {
        bend("5A|30F-2.1E", b = 5.125)
        assertTrue(blocks { bend("5A|30F-2.1E", b = 8.75) }.contains("30F"))
        assertTrue(blocks { bend("5A|30F-2.1E", b = 6.75) }.contains("30F"))       // wider than 6" nominal (5-1/8")
        bend("5A|30F-2.1E", b = 8.75, o = Options(manufacturerQualifiedWiderThan6In = true))
        bend("5A|28F-2.1E", b = 8.75)                                                       // 28F has no width limit
        assertTrue(blocks { bend("5AX|30F-E1 SP/SP", b = 8.75) }.contains("30F"))
        bend("5AX|30F-E1 SP/SP", b = 8.75, o = Options(manufacturerQualifiedWiderThan6In = true))
        assertTrue(Nds2024Glulam.entry("5A|30F-2.1E")!!.hints.contains(Nds2024Glulam.Hints.THIRTY_F_WIDTH))
    }

    @Test
    fun `Table 5B values depth factor and combination 22`() {
        // printed row 1 DF L3: E 1.6 1.5 0.79, Fc-perp 560, Ft 950, Fc 1550 (4+) 1250 (2-3), Fby 1450 / 1250 / 1000, Fvy 230, Fbx 1250, Fvx 265, G 0.50
        val x = ax("5B|1", n = 8)
        assertEquals(listOf(950.0, 1550.0, 1450.0, 230.0, 1250.0, 265.0, 560.0), listOf(x.ft, x.fc, x.fby, x.fvy, x.fbxPos, x.fvx, x.fcPerpY))
        assertEquals(listOf(1_600_000.0, 1_500_000.0, 790_000.0, 0.5), listOf(x.exTrue, x.ex, x.exMin, x.gSideFace))
        assertEquals(listOf(1250.0, 1250.0, 1250.0), listOf(ax("5B|1", n = 3).fc, ax("5B|1", n = 3).fby, ax("5B|1", n = 3).fbxNeg))
        assertEquals(listOf(1250.0, 1000.0), ax("5B|1", n = 2).let { listOf(it.fc, it.fby) })
        // Fbx is printed to 15" deep; deeper x 0.88
        assertEquals(1.0, ax("5B|1", d = 15.0).fbxDepthFactor, 0.0)
        assertEquals(0.88, ax("5B|1", d = 15.5).fbxDepthFactor, 0.0)
        assertEquals(1.0, bend("5C|12F-V1", d = 30.0).fbxDepthFactor, 0.0)           // 5A and 5C do not have it
        // combination 22: printed SW L3: E 1.1 1.0 0.53, Fvx 195, Fvy 170
        assertTrue(blocks { ax("5B|22") }.contains("SW"))
        val p = ax("5B|22", o = Options(swSpecies = emptySet()))
        assertEquals(listOf(1_100_000.0, 1_000_000.0, 530_000.0, 195.0, 170.0), listOf(p.exTrue, p.ex, p.exMin, p.fvx, p.fvy))
        val cedar = ax("5B|22", o = Options(swSpecies = setOf(SwSpecies.WESTERN_CEDARS)))
        assertEquals(listOf(1_000_000.0, 900_000.0, 477_200.0, 195.0, 170.0), listOf(cedar.exTrue, cedar.ex, cedar.exMin, cedar.fvx, cedar.fvy))
        assertEquals(900_000.0, cedar.ey, 0.0)
        val spruce = ax("5B|22", o = Options(swSpecies = setOf(SwSpecies.COAST_SITKA_SPRUCE)))
        assertEquals(listOf(1_000_000.0, 530_000.0, 185.0, 160.0), listOf(spruce.ex, spruce.exMin, spruce.fvx, spruce.fvy))
        val both = ax("5B|22", o = Options(swSpecies = setOf(SwSpecies.REDWOOD_OPEN_GRAIN, SwSpecies.EASTERN_WHITE_PINE)))
        assertEquals(listOf(900_000.0, 477_200.0, 185.0, 160.0), listOf(both.ex, both.exMin, both.fvx, both.fvy))
        // other 5B rows do not ask
        ax("5B|14")
    }

    @Test
    fun `hardwood Tables 5C and 5D`() {
        // 5C 12F-V1 printed: 1200 600 285 125 | 1.2 0.63 | 1050 285 110 | 1.0 0.53 | 600 800
        val x = bend("5C|12F-V1")
        assertEquals(listOf(1200.0, 600.0, 285.0, 125.0, 1050.0, 285.0, 110.0, 600.0, 800.0), listOf(x.fbxPos, x.fbxNeg, x.fcPerpXTensionFace, x.fvx, x.fby, x.fcPerpY, x.fvy, x.ft, x.fc))
        assertEquals(listOf(1_200_000.0, 630_000.0, 1_000_000.0, 530_000.0), listOf(x.ex, x.exMin, x.ey, x.eyMin))
        assertNull(x.exTrue)
        // 5D H1 printed: E 1.3, Emin 0.67, Fc-perp 835, Ft 425, Fc 900/900, Fby 1250/1100/875, Fvy 175, Fbx 925, Fvx 200, G 0.63
        val h = ax("5D|H1", n = 4)
        assertEquals(listOf(425.0, 900.0, 1250.0, 175.0, 925.0, 200.0, 835.0, 0.63), listOf(h.ft, h.fc, h.fby, h.fvy, h.fbxPos, h.fvx, h.fcPerpY, h.gSideFace))
        assertEquals(875.0, ax("5D|H1", n = 2).fby, 0.0)
        assertEquals(1100.0, ax("5D|H1", n = 3).fby, 0.0)
        assertEquals(listOf(1_300_000.0, 670_000.0), listOf(h.ex, h.exMin))
        assertEquals(10, h.cvExponent)
    }
}
