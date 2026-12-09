package com.lz.solver.material

import com.lz.solver.material.Nds2024DimensionLumberFactors.GradeFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

/** The Table 4A / 4B adjustment factors as printed on the 2024 Supplement pages. */
class Nds2024DimensionLumberFactorsTest {

    private fun blocks(block: () -> Unit) {
        try { block() } catch (e: CodeDataBlockedException) { return }
        fail("expected CodeDataBlockedException")
    }

    private fun f(family: GradeFamily, t: Double, w: Double) =
        Nds2024DimensionLumberFactors.sizeFactors(family, t, w).let { listOf(it.fb, it.ft, it.fc) }

    @Test
    fun `size factors Select Structural to No 3`() {
        val rows = listOf(  // width, Fb 2"/3" thick, Fb 4" thick, Ft, Fc
            listOf(4.0, 1.5, 1.5, 1.5, 1.15), listOf(5.0, 1.4, 1.4, 1.4, 1.1), listOf(6.0, 1.3, 1.3, 1.3, 1.1),
            listOf(8.0, 1.2, 1.3, 1.2, 1.05), listOf(10.0, 1.1, 1.2, 1.1, 1.0), listOf(12.0, 1.0, 1.1, 1.0, 1.0),
            listOf(14.0, 0.9, 1.0, 0.9, 0.9), listOf(16.0, 0.9, 1.0, 0.9, 0.9)
        )
        for (r in rows) {
            assertEquals(listOf(r[1], r[3], r[4]), f(GradeFamily.STRUCTURAL, 2.0, r[0]))
            assertEquals(listOf(r[1], r[3], r[4]), f(GradeFamily.STRUCTURAL, 3.0, r[0]))
            assertEquals(listOf(r[2], r[3], r[4]), f(GradeFamily.STRUCTURAL, 4.0, r[0]))
        }
        assertEquals(listOf(1.5, 1.5, 1.15), f(GradeFamily.STRUCTURAL, 2.0, 2.0))
        assertEquals(listOf(1.5, 1.5, 1.15), f(GradeFamily.STRUCTURAL, 3.0, 3.0))
        blocks { f(GradeFamily.STRUCTURAL, 2.0, 7.0) }
        blocks { f(GradeFamily.STRUCTURAL, 2.0, 15.0) }
        blocks { f(GradeFamily.STRUCTURAL, 1.5, 8.0) }
    }

    @Test
    fun `size factors Stud Construction Standard Utility`() {
        assertEquals(listOf(1.1, 1.1, 1.05), f(GradeFamily.STUD, 2.0, 4.0))
        assertEquals(listOf(1.0, 1.0, 1.0), f(GradeFamily.STUD, 2.0, 5.0))
        assertEquals(listOf(1.0, 1.0, 1.0), f(GradeFamily.STUD, 4.0, 6.0))
        blocks { f(GradeFamily.STUD, 2.0, 8.0) }
        assertEquals(listOf(1.0, 1.0, 1.0), f(GradeFamily.CONSTRUCTION_STANDARD, 2.0, 3.0))
        blocks { f(GradeFamily.CONSTRUCTION_STANDARD, 2.0, 5.0) }
        assertEquals(listOf(1.0, 1.0, 1.0), f(GradeFamily.UTILITY, 4.0, 4.0))
        assertEquals(listOf(0.4, 0.4, 0.6), f(GradeFamily.UTILITY, 2.0, 3.0))
        blocks { f(GradeFamily.UTILITY, 4.0, 2.0) }
        blocks { f(GradeFamily.UTILITY, 2.0, 6.0) }
    }

    @Test
    fun `flat use repetitive and wet service`() {
        val thin = mapOf(4.0 to 1.1, 5.0 to 1.1, 6.0 to 1.15, 8.0 to 1.15, 10.0 to 1.2, 12.0 to 1.2, 16.0 to 1.2)
        val thick = mapOf(4.0 to 1.0, 5.0 to 1.05, 6.0 to 1.05, 8.0 to 1.05, 10.0 to 1.1, 12.0 to 1.1)
        for ((w, v) in thin) assertEquals(v, Nds2024DimensionLumberFactors.flatUseCfu(2.0, w), 0.0)
        for ((w, v) in thick) assertEquals(v, Nds2024DimensionLumberFactors.flatUseCfu(4.0, w), 0.0)
        assertEquals(1.0, Nds2024DimensionLumberFactors.flatUseCfu(3.0, 2.0), 0.0)
        blocks { Nds2024DimensionLumberFactors.flatUseCfu(4.0, 2.0) }
        blocks { Nds2024DimensionLumberFactors.flatUseCfu(2.0, 9.0) }
        assertEquals(1.15, Nds2024DimensionLumberFactors.repetitiveCr(true), 0.0)
        assertEquals(1.0, Nds2024DimensionLumberFactors.repetitiveCr(false), 0.0)
        val a = Nds2024DimensionLumberFactors.wetService(1151.0, 751.0)
        assertEquals(listOf(0.85, 1.0, 0.97, 0.67, 0.8, 0.9, 0.9), listOf(a.fb, a.ft, a.fv, a.fcPerp, a.fc, a.e, a.eMin))
        val b = Nds2024DimensionLumberFactors.wetService(1150.0, 750.0)
        assertEquals(listOf(1.0, 1.0), listOf(b.fb, b.fc))
    }
}
