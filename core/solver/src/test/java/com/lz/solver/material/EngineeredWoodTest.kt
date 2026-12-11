package com.lz.solver.material

import com.lz.solver.material.EngineeredWood.IJoist
import com.lz.solver.material.EngineeredWood.NotchSide
import com.lz.solver.material.EngineeredWood.Scl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Engineered wood scaffold (NDS 2024 Chapters 7 and 8). The products below are made up for the tests (they are NOT manufacturer
 * data); the factors are hand calculated from the Chapter 7 and 8 rules.
 */
class EngineeredWoodTest {

    private fun blocks(block: () -> Unit): String {
        try { block() } catch (e: CodeDataBlockedException) { return e.message ?: "" }
        fail("expected CodeDataBlockedException"); return ""
    }

    private val complete = Scl.Product(
        label = "TEST LVL", kind = Scl.Kind.LVL, source = "TEST-ESR-0000",
        fb = 2600.0, ft = 1700.0, fc = 2500.0, fcPerp = 750.0, fv = 285.0, e = 2_000_000.0, eMin = 1_016_535.0,
        bendingVolumeFactor = Scl.VolumeFactorSpec(12.0, 0.111), tensionVolumeFactor = Scl.VolumeFactorSpec(3.0, 0.14),
        volumeFactorsStated = true
    )

    private fun cond(depth: Double = 11.875, length: Double? = null, rep: Boolean = false, wet: Boolean = false, treated: Boolean = false,
                     flat: Boolean = false, shear: Boolean = false, conn: Boolean = false) =
        Scl.Conditions(depth, length, rep, wet, treated, flat, shear, conn)

    @Test
    fun `an empty product is blocked and everything missing is listed`() {
        val p = Scl.Product("TEST EMPTY", Scl.Kind.PSL, null)
        val msg = blocks { Scl.resolve(p, cond()) }
        for (m in listOf("source", "Fb", "Ft", "Fc", "Fc-perp", "Fv", "E", "Emin", "volume factors")) assertTrue(m, msg.contains(m))
        assertEquals(9, p.missingCore().size)
        assertTrue(complete.missingCore().isEmpty())
        // one value missing
        assertTrue(blocks { Scl.resolve(complete.copy(fcPerp = null), cond()) }.contains("Fc-perp"))
        assertFalse(blocks { Scl.resolve(complete.copy(fcPerp = null), cond()) }.contains("Fb"))
        // a volume factor must be stated, even when the answer is none
        assertTrue(blocks { Scl.resolve(complete.copy(volumeFactorsStated = false), cond()) }.contains("volume"))
        val none = complete.copy(bendingVolumeFactor = Scl.VolumeFactorSpec.NONE_PER_MANUFACTURER, tensionVolumeFactor = null)
        val r = Scl.resolve(none, cond())
        assertEquals(listOf(1.0, 1.0), listOf(r.cvFb, r.cvFt!!))
    }

    @Test
    fun `SCL factors`() {
        val r = Scl.resolve(complete, cond(depth = 11.875, length = 12.0))
        assertEquals(listOf(2600.0, 1700.0, 2500.0, 750.0, 285.0, 2_000_000.0, 1_016_535.0), listOf(r.fb, r.ft, r.fc, r.fcPerp, r.fv, r.e, r.eMin))
        assertEquals(setOf("Fb", "Ft", "Fv", "Fc"), r.cdApplies)                        // not E, Emin, Fc-perp
        assertEquals(1.0, r.cr, 0.0)
        assertEquals(1.04, Scl.resolve(complete, cond(rep = true)).cr, 0.0)
        // CV = (12/d)^0.111 hand calculated: 9.25" -> 1.02931 (> 1: applies with CL), 18" -> 0.95599, 24" -> 0.92595 (the lesser of CV and CL applies)
        val shallow = Scl.resolve(complete, cond(depth = 9.25))
        assertEquals(1.02931, shallow.cvFb, 5e-6); assertTrue(shallow.cvFbAppliesWithCl)
        val deep = Scl.resolve(complete, cond(depth = 18.0))
        assertEquals(0.95599, deep.cvFb, 5e-6); assertFalse(deep.cvFbAppliesWithCl)
        assertEquals(0.92595, Scl.resolve(complete, cond(depth = 24.0)).cvFb, 5e-6)
        assertEquals(1.0, Scl.resolve(complete, cond(depth = 12.0)).cvFb, 0.0)
        assertFalse(Scl.resolve(complete, cond(depth = 12.0)).cvFbAppliesWithCl)       // CV = 1.0 is not > 1.0
        // tension: (3/L)^0.14: 20 ft -> 0.76675 ; 2 ft -> 1.05841
        assertEquals(0.76675, Scl.resolve(complete, cond(length = 20.0)).cvFt!!, 5e-6)
        assertEquals(1.05841, Scl.resolve(complete, cond(length = 2.0)).cvFt!!, 5e-6)
        assertNull(Scl.resolve(complete, cond(length = null)).cvFt)                      // no length: Ft checks stay blocked
        blocks { Scl.resolve(complete, cond(depth = 0.0)) }
    }

    @Test
    fun `optional needs`() {
        // wet service, treatment, flatwise use, shear deflection and connections each need their own entries
        assertTrue(blocks { Scl.resolve(complete, cond(wet = true)) }.contains("wet service"))
        val wetP = complete.copy(wetService = Scl.WetServiceFactors(0.8, 0.8, 0.875, 0.67, 0.73, 0.9, 0.9))
        assertEquals(0.67, Scl.resolve(wetP, cond(wet = true)).wetService.fcPerp, 0.0)
        assertEquals(1.0, Scl.resolve(wetP, cond(wet = false)).wetService.fb, 0.0)
        assertTrue(blocks { Scl.resolve(wetP, cond(treated = true)) }.contains("8.3.10"))
        val flat = blocks { Scl.resolve(complete, cond(flat = true)) }
        assertTrue(flat.contains("flatwise Fb") && flat.contains("flatwise Fv") && flat.contains("flatwise E"))
        val withFlat = complete.copy(fbFlat = 2800.0, fvFlat = 150.0, eFlat = 1_900_000.0)
        val f = Scl.resolve(withFlat, cond(flat = true))
        assertEquals(listOf(2800.0, 150.0, 1_900_000.0), listOf(f.fb, f.fv, f.e))
        val sd = blocks { Scl.resolve(complete, cond(shear = true)) }
        assertTrue(sd.contains("true E") && sd.contains("shear modulus G") && sd.contains("kappa"))
        val r = Scl.resolve(complete.copy(eTrue = 2_100_000.0, shearModulus = 130_000.0, kappa = 1.2), cond(shear = true))
        assertEquals(listOf(2_100_000.0, 130_000.0, 1.2), listOf(r.eTrue, r.shearModulus, r.kappa))
        assertTrue(blocks { Scl.resolve(complete, cond(conn = true)) }.contains("specific gravity"))
        assertEquals(0.50, Scl.resolve(complete.copy(specificGravity = 0.50), cond(conn = true)).specificGravity!!, 0.0)
        assertNull(Scl.resolve(complete, cond()).eTrue)
    }

    @Test
    fun `SCL notches and taper cuts`() {
        // tension side: ends for bearing only, at most 1/10 of the depth
        assertTrue(EngineeredWood.notchCheck(NotchSide.TENSION, true, 1.1875, 11.875).allowed)
        assertFalse(EngineeredWood.notchCheck(NotchSide.TENSION, true, 1.2, 11.875).allowed)
        assertFalse(EngineeredWood.notchCheck(NotchSide.TENSION, false, 0.5, 11.875).allowed)
        // compression side: ends only, at most 2/5 of the depth, not into the middle third
        assertTrue(EngineeredWood.notchCheck(NotchSide.COMPRESSION, true, 4.75, 11.875).allowed)
        assertFalse(EngineeredWood.notchCheck(NotchSide.COMPRESSION, true, 4.76, 11.875).allowed)
        assertFalse(EngineeredWood.notchCheck(NotchSide.COMPRESSION, true, 2.0, 11.875, extendsIntoMiddleThird = true).allowed)
        assertFalse(EngineeredWood.notchCheck(NotchSide.COMPRESSION, false, 1.0, 11.875).allowed)
        assertFalse(EngineeredWood.notchCheck(NotchSide.TENSION, true, 1.0, 0.0).allowed)
    }

    private val ij = IJoist.Product(
        label = "TEST I-JOIST", source = "TEST-ESR-1111", momentCapacityLbIn = 55_000.0, shearCapacityLb = 1_800.0,
        endBearing = listOf(IJoist.Bearing(1.75, 1_100.0, false), IJoist.Bearing(3.5, 1_500.0, false), IJoist.Bearing(3.5, 1_800.0, true)),
        interiorBearing = listOf(IJoist.Bearing(3.5, 2_900.0, false)),
        ei = 250e6, eiMin = 110e6, k = 4.5e6
    )

    @Test
    fun `I-joists`() {
        val empty = IJoist.Product("TEST EMPTY", null)
        val msg = blocks { IJoist.resolve(empty, IJoist.Conditions(true)) }
        for (m in listOf("source", "Mr", "Vr", "end bearing", "interior bearing", "EI", "(EI)min", "K")) assertTrue(m, msg.contains(m))
        val r = IJoist.resolve(ij, IJoist.Conditions(true))
        assertEquals(listOf(55_000.0, 1_800.0, 250e6, 110e6, 4.5e6), listOf(r.mr, r.vr, r.ei, r.eiMin, r.k))
        assertEquals(setOf("Mr", "Vr", "Rr"), r.cdApplies)                              // not EI, (EI)min or K
        assertEquals(listOf(1.0, 1.0), listOf(r.cr, r.cl))
        assertTrue(blocks { IJoist.resolve(ij, IJoist.Conditions(false)) }.contains("7.3.5.2"))
        assertTrue(blocks { IJoist.resolve(ij, IJoist.Conditions(true, wetService = true)) }.contains("7.1.4"))
        IJoist.resolve(ij.copy(manufacturerPermitsWetService = true), IJoist.Conditions(true, wetService = true))
        assertTrue(blocks { IJoist.resolve(ij, IJoist.Conditions(true, preservativeTreated = true)) }.contains("7.3.7"))
        blocks { IJoist.resolve(ij.copy(k = null), IJoist.Conditions(true)) }
    }

    @Test
    fun `I-joist bearing is read from the entered table only`() {
        // never interpolated or extrapolated: the longest entered length not exceeding the actual bearing length
        assertEquals(1100.0, IJoist.bearingCapacity(ij.endBearing, 1.75, false), 0.0)
        assertEquals(1100.0, IJoist.bearingCapacity(ij.endBearing, 3.0, false), 0.0)
        assertEquals(1500.0, IJoist.bearingCapacity(ij.endBearing, 3.5, false), 0.0)
        assertEquals(1500.0, IJoist.bearingCapacity(ij.endBearing, 6.0, false), 0.0)
        assertEquals(1800.0, IJoist.bearingCapacity(ij.endBearing, 3.5, true), 0.0)
        assertTrue(blocks { IJoist.bearingCapacity(ij.endBearing, 1.5, false) }.contains("bearing length"))
        blocks { IJoist.bearingCapacity(ij.endBearing, 1.75, true) }                  // no stiffener value below 3.5"
        assertEquals(2900.0, IJoist.bearingCapacity(ij.interiorBearing, 4.0, false), 0.0)
    }
}
