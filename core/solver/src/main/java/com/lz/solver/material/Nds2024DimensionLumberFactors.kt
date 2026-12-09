package com.lz.solver.material

/**
 * The adjustment factors printed on the NDS 2024 Supplement "Table 4A Adjustment Factors" and "Table 4B Adjustment Factors"
 * pages (the Table 4F and 4G pages print the same factors; those resolvers carry their own copies for now). Pure tables:
 * nothing here looks at species or grade rows. A width or thickness the tables do not print blocks with
 * [CodeDataBlockedException]; nothing is interpolated or rounded to a neighbouring width.
 *
 *  - Size factor CF (Table 4A) for Fb (thickness 2" and 3" / 4" columns), Ft and Fc by grade family and nominal width.
 *    Stud 8" and wider takes the No. 3 grade values and size factors, which the caller resolves.
 *  - Flat use factor Cfu (Fb): thickness 2" and 3" / 4" columns by width; "-" for 2" and 3" wide in the 4" column blocks.
 *  - Repetitive member factor Cr = 1.15 when the user marks the member repetitive (the NDS 4.3.9 conditions are theirs).
 *  - Wet service factor CM: Fb 0.85 (1.0 when the value tested, (Fb)(CF), is <= 1,150 psi), Ft 1.0, Fv 0.97, Fc-perp 0.67, Fc 0.8
 *    (1.0 when the value tested is <= 750 psi), E and Emin 0.9. The value tested for Fc is (Fc)(CF) on the Table 4A page and
 *    (Fc) on the Table 4B page, so the caller passes the value to test.
 *
 * Assumption (flagged): "Width (depth)" is the larger nominal dimension of the piece, "Thickness (breadth)" the smaller,
 * whether the member is used edgewise or flatwise.
 */
internal object Nds2024DimensionLumberFactors {

    enum class GradeFamily {
        /** Select Structural, No. 1 & Btr, No. 1, No. 1/No. 2, No. 2, No. 3 (12" base width). */
        STRUCTURAL,
        STUD,
        CONSTRUCTION_STANDARD,
        UTILITY
    }

    data class SizeFactors(val fb: Double, val ft: Double, val fc: Double)

    data class WetServiceFactors(
        val fb: Double, val ft: Double, val fv: Double, val fcPerp: Double, val fc: Double, val e: Double, val eMin: Double
    )

    fun checkThickness(nominalThicknessIn: Double) {
        if (nominalThicknessIn != 2.0 && nominalThicknessIn != 3.0 && nominalThicknessIn != 4.0) {
            blocked("The Supplement dimension lumber tables are for 2\", 3\" and 4\" thick lumber, not $nominalThicknessIn\".")
        }
    }

    /** Index into the printed width rows 2/3/4, 5, 6, 8, 10, 12, 14 and wider; other widths are not printed. */
    private fun widthRow(w: Double): Int = when {
        w == 2.0 || w == 3.0 || w == 4.0 -> 0
        w == 5.0 -> 1
        w == 6.0 -> 2
        w == 8.0 -> 3
        w == 10.0 -> 4
        w == 12.0 -> 5
        w >= 14.0 && w % 2.0 == 0.0 -> 6
        else -> blocked("The size factor table prints nominal widths of 2\", 3\", 4\", 5\", 6\", 8\", 10\", 12\" and 14\" and wider, not $w\".")
    }

    private val fbThin = doubleArrayOf(1.5, 1.4, 1.3, 1.2, 1.1, 1.0, 0.9)     // Fb, 2" and 3" thick
    private val fb4 = doubleArrayOf(1.5, 1.4, 1.3, 1.3, 1.2, 1.1, 1.0)        // Fb, 4" thick
    private val ft = doubleArrayOf(1.5, 1.4, 1.3, 1.2, 1.1, 1.0, 0.9)
    private val fc = doubleArrayOf(1.15, 1.1, 1.1, 1.05, 1.0, 1.0, 0.9)

    fun sizeFactors(family: GradeFamily, nominalThicknessIn: Double, nominalWidthIn: Double): SizeFactors {
        checkThickness(nominalThicknessIn)
        val thin = nominalThicknessIn < 4.0
        val w = nominalWidthIn
        return when (family) {
            GradeFamily.STRUCTURAL -> {
                val i = widthRow(w)
                SizeFactors(if (thin) fbThin[i] else fb4[i], ft[i], fc[i])
            }
            GradeFamily.STUD -> when (widthRow(w)) {
                0 -> SizeFactors(1.1, 1.1, 1.05)
                1, 2 -> SizeFactors(1.0, 1.0, 1.0)
                else -> blocked("Stud 8\" and wider takes the No. 3 grade values and size factors.")
            }
            GradeFamily.CONSTRUCTION_STANDARD -> {
                if (widthRow(w) != 0) blocked("Construction and Standard are printed for 2\", 3\" and 4\" widths.")
                SizeFactors(1.0, 1.0, 1.0)
            }
            GradeFamily.UTILITY -> when (w) {
                4.0 -> SizeFactors(1.0, 1.0, 1.0)
                2.0, 3.0 ->
                    if (thin) SizeFactors(0.4, 0.4, 0.6)
                    else blocked("No Fb size factor is printed for 4\" thick Utility 2\" and 3\" wide.")
                else -> blocked("Utility is printed for 2\", 3\" and 4\" widths.")
            }
        }
    }

    fun flatUseCfu(nominalThicknessIn: Double, nominalWidthIn: Double): Double {
        checkThickness(nominalThicknessIn)
        val thin = nominalThicknessIn < 4.0
        return when {
            nominalWidthIn == 2.0 || nominalWidthIn == 3.0 ->
                if (thin) 1.0 else blocked("No flat use factor is printed for 4\" thick, 2\" or 3\" wide lumber.")
            nominalWidthIn == 4.0 -> if (thin) 1.1 else 1.0
            nominalWidthIn == 5.0 -> if (thin) 1.1 else 1.05
            nominalWidthIn == 6.0 || nominalWidthIn == 8.0 -> if (thin) 1.15 else 1.05
            nominalWidthIn >= 10.0 && nominalWidthIn % 2.0 == 0.0 -> if (thin) 1.2 else 1.1
            else -> blocked("Flat use factors are printed for nominal widths of 2\", 3\", 4\", 5\", 6\", 8\" and 10\" and wider, not $nominalWidthIn\".")
        }
    }

    fun repetitiveCr(repetitive: Boolean): Double = if (repetitive) 1.15 else 1.0

    /** [fbTested] is (Fb)(CF); [fcTested] is (Fc)(CF) for Table 4A and (Fc) for Table 4B. */
    fun wetService(fbTested: Double, fcTested: Double): WetServiceFactors = WetServiceFactors(
        fb = if (fbTested <= 1150.0) 1.0 else 0.85, ft = 1.0, fv = 0.97, fcPerp = 0.67,
        fc = if (fcTested <= 750.0) 1.0 else 0.8, e = 0.9, eMin = 0.9
    )

    val noWetService = WetServiceFactors(1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0)

    private fun blocked(reason: String): Nothing = throw CodeDataBlockedException(reason)
}
