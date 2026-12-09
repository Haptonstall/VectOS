package com.lz.solver.material

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Spruce Pine graded to SPIB rules is not tabulated. Table 4B footnote 3 (and Table 4D footnote 2, with the same factors and
 * rounding text) derives it from the Mixed Southern Pine values: multiply by the conversion factor for each property (Fb 0.78,
 * Ft 0.78, Fv 0.98, Fc-perp 0.73, Fc 0.78, E and Emin 0.82; held in [Nds2024Table4B.sprucePineConversion]) and round
 *  - E to the nearest 100,000 psi and Emin to the nearest 10,000 psi,
 *  - Fv and Fc-perp down to the next lower multiple of 5 psi,
 *  - Fb, Ft and Fc down to the next lower multiple of 50 psi if 1,000 psi or greater, otherwise of 25 psi.
 * The products are formed exactly (decimal arithmetic) before rounding. No specific gravity is printed for Spruce Pine, so none
 * is returned.
 *
 * Assumptions (flagged, please confirm):
 *  - The footnote prints "to the nearest 100,000 psi for E; to the nearest 10,000 psi for E". The second one is read as Emin.
 *  - "1,000 psi or greater" is tested on the product before rounding.
 *  - "Nearest" rounds a tie upward; Emin is the Mixed Southern Pine Emin times 0.82 (not derived from the rounded E).
 *  - Table 4D footnote 2 is applied to the Mixed Southern Pine 5x5-and-larger rows, which are printed as wet service values, so the
 *    result is also a wet service value (see [Nds2024Table4D.Row.wetServiceValues]).
 */
internal object Nds2024SprucePine {

    data class Values(val fb: Int, val ft: Int, val fv: Int, val fcPerp: Int, val fc: Int, val e: Int, val eMin: Int)

    fun fromMixedSouthernPine(fb: Int, ft: Int, fv: Int, fcPerp: Int, fc: Int, e: Int, eMin: Int): Values {
        val k = Nds2024Table4B.sprucePineConversion
        fun product(v: Int, f: Double) = BigDecimal(v).multiply(BigDecimal.valueOf(f))
        fun floorTo(x: BigDecimal, step: Int) = x.divide(BigDecimal(step), 0, RoundingMode.FLOOR).multiply(BigDecimal(step)).toInt()
        fun nearestTo(x: BigDecimal, step: Int) = x.divide(BigDecimal(step), 0, RoundingMode.HALF_UP).multiply(BigDecimal(step)).toInt()
        fun bigProperty(v: Int, f: Double): Int {
            val p = product(v, f)
            return floorTo(p, if (p >= BigDecimal(1000)) 50 else 25)
        }
        return Values(
            fb = bigProperty(fb, k.fb), ft = bigProperty(ft, k.ft),
            fv = floorTo(product(fv, k.fv), 5), fcPerp = floorTo(product(fcPerp, k.fcPerp), 5),
            fc = bigProperty(fc, k.fc),
            e = nearestTo(product(e, k.eAndEMin), 100_000), eMin = nearestTo(product(eMin, k.eAndEMin), 10_000)
        )
    }

    /** Spruce Pine for a Table 4B Mixed Southern Pine row, for example grade "No.2" and width classification "5\" - 6\" wide". */
    fun from4B(grade: String, widthClassification: String): Values {
        val r = Nds2024Table4B.find("MIXED SOUTHERN PINE", grade, widthClassification)
            ?: throw CodeDataBlockedException("Table 4B prints no Mixed Southern Pine $grade $widthClassification to derive Spruce Pine from.")
        return fromMixedSouthernPine(r.fb, r.ft, r.fv, r.fcPerp, r.fc, r.e, r.eMin)
    }

    /** Spruce Pine for a Table 4D Mixed Southern Pine (5x5 and larger) row, by printed grade. */
    fun from4D(grade: String): Values {
        val r = Nds2024Timbers.row(
            Nds2024Timbers.Selection("Mixed Southern Pine", grade, Nds2024Timbers.SizeClass.FIVE_BY_FIVE_AND_LARGER)
        )
        return fromMixedSouthernPine(r.fb, r.ft, r.fv, r.fcPerp, r.fc, r.e, r.eMin)
    }
}
