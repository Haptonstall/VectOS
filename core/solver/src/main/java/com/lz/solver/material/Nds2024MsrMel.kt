package com.lz.solver.material

/**
 * NDS 2024 Supplement, Table 4C (MSR and MEL dimension lumber): design-value resolution and the Table 4C adjustment
 * factors, on top of the data in [Nds2024Table4C]. Solver-side only: it is not yet reachable from the material model
 * (that needs the catalog id on the wood material, a separate patch). Anything the printed table does not settle
 * throws [CodeDataBlockedException]; nothing is filled from another edition or guessed.
 *
 * What the Table 4C page prints, and how it is used here:
 *  - Grade rows are looked up by designation AND agency ([Nds2024Table4C.find]). 1950f-1.9E, 2250f-2.0E and
 *    2500f-2.2E are each printed twice for the SAME agency (PLIB) and differ only in Ft, so those need the Ft from
 *    the grade stamp (footnote 3) to be resolved.
 *  - Footnote 3: a stamped E or Ft replaces the tabulated one; Fc stays the Table 4C value for that Fb. The page does
 *    not say what Emin goes with a stamped E that differs from the table, so Emin must then be supplied from the
 *    stamp (assumption, flagged): it is not derived.
 *  - Footnote 2: G, Fv and Fc-perp come from the species table by species, agency and E (the stamped E when given).
 *    A stamped G different from the table is not supported (the footnote says Fv and Fc-perp "may be calculated in
 *    accordance with the grading rule requirements"; those rules are not in the Supplement). The one printed
 *    exception, Southern Pine 1.8E stamped G = 0.55, is supported by [Input.southernPine18EStampedG055].
 *  - No size factor CF is printed for Table 4C, so none is offered here.
 *  - Flat use Cfu has only the 2" thickness column. Cr is 1.15 for 2" to 4" thick members in repetitive use; whether
 *    the member qualifies is the user's input. CM is wet service only.
 *
 * Assumption (flagged): an "a to b" or single-value E range is read as a tenth-of-a-million grid (E must be a
 * multiple of 100,000 psi, otherwise blocked); "x & higher" / "x and higher" is read as E >= x.
 * Printed irregularity kept as printed: Englemann Spruce-Lodgepole Pine has overlapping rows "1.0 and higher" and
 * "1.5 and higher" for the same agency, so E >= 1.5 is blocked as ambiguous rather than choosing one.
 */
internal object Nds2024MsrMel {

    data class Input(
        /** Printed designation, for example "2250f-1.9E" or "M-24". */
        val designation: String,
        /** Grading rules agency on the grade stamp, for example "NLGA". */
        val agency: String,
        /** Footnote 2 species name as printed in [Nds2024Table4C.speciesRows], for example "Hem-Fir". */
        val species: String,
        val stampedE: Int? = null,
        val stampedEmin: Int? = null,
        val stampedFt: Int? = null,
        /** Southern Pine 1.8E marked with a specific gravity of 0.55 on the grade stamp (footnote 2 asterisk). */
        val southernPine18EStampedG055: Boolean = false
    )

    /** Reference design values in psi (normal duration, dry service). */
    data class Design(
        val fb: Double,
        val ft: Double,
        val fc: Double,
        val e: Double,
        val eMin: Double,
        val fv: Double,
        val fcPerp: Double,
        val specificGravity: Double
    )

    data class WetServiceFactors(
        val fb: Double, val ft: Double, val fv: Double, val fcPerp: Double, val fc: Double, val e: Double, val eMin: Double
    )

    fun design(input: Input): Design {
        val candidates = Nds2024Table4C.rows.filter { it.designation == input.designation }
        if (candidates.isEmpty()) blocked("Table 4C prints no grade ${input.designation}.")
        val byAgency = candidates.filter { input.agency in it.gradingRulesAgencies }
        if (byAgency.isEmpty()) {
            blocked("Table 4C prints ${input.designation} for ${candidates.flatMap { it.gradingRulesAgencies }.distinct()}, not for ${input.agency}.")
        }
        val row: Nds2024Table4C.Row
        var ft: Int
        if (byAgency.size == 1) {
            row = byAgency[0]
            ft = input.stampedFt ?: row.ft
        } else {
            val sameElse = byAgency.all {
                it.fb == byAgency[0].fb && it.fc == byAgency[0].fc && it.e == byAgency[0].e && it.eMin == byAgency[0].eMin
            }
            val stamp = input.stampedFt ?: blocked(
                "Table 4C prints ${input.designation} (${input.agency}) twice with Ft ${byAgency.map { it.ft }}; " +
                    "enter the Ft from the grade stamp (footnote 3)."
            )
            if (!sameElse) blocked("Table 4C prints ${input.designation} (${input.agency}) more than once with different Fb, Fc or E.")
            row = byAgency[0]
            ft = stamp
        }

        val e = input.stampedE ?: row.e
        val eMin = if (e == row.e) (input.stampedEmin ?: row.eMin) else (input.stampedEmin ?: blocked(
            "The stamped E ($e psi) differs from the Table 4C E (${row.e} psi) for ${input.designation}; " +
                "Table 4C does not give the Emin for it, so enter the Emin from the grade stamp."
        ))

        val sp = speciesRow(input.species, input.agency, e)
        var g = sp.specificGravity
        var fv = sp.fv
        var fcPerp = sp.fcPerp
        if (input.southernPine18EStampedG055) {
            if (!sp.footnoteMarked) blocked("The stamped G = 0.55 exception is printed only for Southern Pine 1.8E.")
            g = Nds2024Table4C.SOUTHERN_PINE_1_8E_G055.SPECIFIC_GRAVITY
            fv = Nds2024Table4C.SOUTHERN_PINE_1_8E_G055.FV
            fcPerp = Nds2024Table4C.SOUTHERN_PINE_1_8E_G055.FC_PERP
        }
        return Design(
            fb = row.fb.toDouble(), ft = ft.toDouble(), fc = row.fc.toDouble(), e = e.toDouble(), eMin = eMin.toDouble(),
            fv = fv.toDouble(), fcPerp = fcPerp.toDouble(), specificGravity = g
        )
    }

    private val rangeRegex = Regex("""^(\d\.\d)(?: to (\d\.\d)| (?:&|and) higher)?$""")

    private fun tenths(s: String) = Math.round(s.toDouble() * 10).toInt()

    /** The footnote 2 row for [species], [agency] and [e] (psi), or a block when none or more than one is printed. */
    internal fun speciesRow(species: String, agency: String, e: Int): Nds2024Table4C.SpeciesRow {
        if (e % 100_000 != 0) blocked("E $e psi is not a multiple of 100,000 psi; the footnote 2 table is printed in tenths of a million.")
        val t = e / 100_000
        val named = Nds2024Table4C.speciesRows.filter { it.species == species }
        if (named.isEmpty()) blocked("Table 4C footnote 2 has no species \"$species\".")
        val hits = named.filter { r ->
            agency in r.gradingRulesAgencies && run {
                val m = rangeRegex.matchEntire(r.eRange.trim()) ?: blocked("Unreadable printed E range \"${r.eRange}\".")
                val lo = tenths(m.groupValues[1])
                val printed = r.eRange.trim()
                val hi = when {
                    m.groupValues[2].isNotEmpty() -> tenths(m.groupValues[2])
                    printed.endsWith("higher") -> Int.MAX_VALUE
                    else -> lo
                }
                t in lo..hi
            }
        }
        if (hits.isEmpty()) blocked("Table 4C footnote 2 prints no row for $species, $agency, E ${e / 1_000_000.0}.")
        if (hits.size > 1) blocked("Table 4C footnote 2 prints more than one row for $species, $agency, E ${e / 1_000_000.0}.")
        return hits[0]
    }

    /** Table 4C flat use factor, thickness 2" column only; widths other than the printed nominal widths are blocked. */
    fun flatUseCfu(nominalThicknessIn: Double, nominalWidthIn: Double): Double {
        if (nominalThicknessIn != 2.0) blocked("Table 4C prints the flat use factor for 2\" thickness only.")
        return when (nominalWidthIn) {
            2.0, 3.0 -> 1.0
            4.0, 5.0 -> 1.1
            6.0, 8.0 -> 1.15
            else -> if (nominalWidthIn >= 10.0 && nominalWidthIn % 2.0 == 0.0) 1.2
            else blocked("Table 4C flat use factor is not printed for a nominal width of $nominalWidthIn\".")
        }
    }

    /** Repetitive member factor: 1.15 for 2" to 4" thick members the user marks as repetitive, else 1.0. */
    fun repetitiveMemberCr(nominalThicknessIn: Double, repetitive: Boolean): Double =
        if (repetitive && nominalThicknessIn in 2.0..4.0) 1.15 else 1.0

    /** Wet service CM. Neither threshold test includes a size factor (Table 4C prints none). */
    fun wetService(fb: Double, fc: Double): WetServiceFactors = WetServiceFactors(
        fb = if (fb <= 1150.0) 1.0 else 0.85, ft = 1.0, fv = 0.97, fcPerp = 0.67,
        fc = if (fc <= 750.0) 1.0 else 0.8, e = 0.9, eMin = 0.9
    )

    private fun blocked(reason: String): Nothing = throw CodeDataBlockedException(reason)
}
