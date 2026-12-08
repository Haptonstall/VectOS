package com.lz.solver.material

/**
 * NDS 2024 Supplement, Table 4F (non-North American visually graded dimension lumber, 2" to 4" thick): row selection
 * and the Table 4F adjustment factors, on top of the data in [Nds2024Table4F]. Solver-side only: it is not yet reachable
 * from the material model (that needs the catalog id on the wood material, a separate patch). Anything the printed pages
 * do not settle throws [CodeDataBlockedException]; nothing is filled from another edition or guessed.
 *
 * What the Table 4F pages print, and how it is used here:
 *  - Rows are selected by the printed species / country heading ([Nds2024Table4F.Row.species], matched ignoring case and
 *    repeated spaces) and grade (matched ignoring case and spaces: "No. 1" and "No.1" are the same grade).
 *  - The size cell is enforced: "2" & wider" for Select Structural to Stud, "2" - 4" wide" for Construction, Standard and
 *    Utility. Thickness is 2", 3" or 4" nominal; other thicknesses block.
 *  - Size factor CF (Fb, Ft, Fc) is the Table 4F table below, which is relative to the base widths in the shading note
 *    (12" for Select Structural to No.3, 6" for Stud, 4" for Construction, Standard and Utility). Stud 8" and wider use the
 *    No. 3 grade values and size factors. Utility 2" and 3" wide has Fb and Ft 0.4 and Fc 0.6 for 2" and 3" thickness, and
 *    no printed Fb factor for 4" thickness, which blocks. Widths that are not a printed nominal width (7", 9", 11", 13")
 *    block.
 *  - Footnote 2 (Douglas Fir/European Larch): values apply to 2x4 dimension lumber only and take no size factor; any other
 *    nominal size blocks, and CF is 1.0.
 *  - Footnote 4 (Scots Pine, Germany): excludes Baden-Wurttemburg and Saarland. The resolver cannot know the origin, so it
 *    blocks unless the caller states that the lumber is from outside those states.
 *  - Flat use Cfu (Fb only): thickness 2" and 3" column or 4" column by width as printed; applies when the load is on the wide
 *    face, in addition to CF. Width 2" and 3" has no 4" thickness value, which blocks.
 *  - Cr = 1.15 when the user marks the member a repetitive member (NDS 4.3.9 conditions are the user's input).
 *  - Wet service CM: Fb 0.85 (1.0 when (Fb)(CF) <= 1,150 psi), Ft 1.0, Fv 0.97, Fc-perp 0.67, Fc 0.8 (1.0 when (Fc)(CF) <= 750
 *    psi), E and Emin 0.9. CF in those tests is the size factor of the member (Cr and Cfu are not in them).
 *
 * Assumptions (flagged, please confirm):
 *  - Footnote 2 is read strictly: only nominal 2" x 4" members, although the size cell of those blocks reads "2" - 4" wide".
 *  - "Width (depth)" in the CF and Cfu tables is the larger nominal dimension of the piece, and "Thickness (breadth)" the
 *    smaller, whether the member is used edgewise or flatwise (CF is for edgewise use, Cfu is then applied for flatwise use).
 *  - The combined-species lowest-value rule (footnote 3) is not encoded here.
 */
internal object Nds2024NonNorthAmerican {

    data class Selection(
        /** Printed block heading, for example "NORWAY SPRUCE - Finland". */
        val species: String,
        val grade: String,
        /** Required for Scots Pine - Germany (footnote 4): true when the lumber is not from Baden-Wurttemburg or Saarland. */
        val originOutsideExcludedGermanStates: Boolean = false
    )

    data class Member(
        /** Smaller nominal dimension in inches: 2, 3 or 4. */
        val nominalThicknessIn: Double,
        /** Larger nominal dimension (width, or depth when used edgewise) in inches. */
        val nominalWidthIn: Double,
        /** Load on the wide face: Cfu applies to Fb. */
        val flatwise: Boolean = false,
        /** The user's repetitive member input (Cr = 1.15). */
        val repetitive: Boolean = false
    )

    data class WetServiceFactors(
        val fb: Double, val ft: Double, val fv: Double, val fcPerp: Double, val fc: Double, val e: Double, val eMin: Double
    )

    /** Reference values in psi as printed for the grade actually used, plus the factors to multiply them by. */
    data class Resolved(
        val row: Nds2024Table4F.Row,
        val fb: Double, val ft: Double, val fv: Double, val fcPerp: Double, val fc: Double,
        val e: Double, val eMin: Double, val specificGravity: Double,
        val cfFb: Double, val cfFt: Double, val cfFc: Double,
        val cfuFb: Double,
        val crFb: Double,
        val wetService: WetServiceFactors,
        /** True when a Stud member 8" or wider was resolved to the No. 3 grade. */
        val studUsedNo3: Boolean
    )

    private fun norm(s: String) = s.filter { !it.isWhitespace() }.lowercase()

    private fun normHeading(s: String) = s.trim().replace(Regex("\\s+"), " ").lowercase()

    private fun rowFor(species: String, grade: String): Nds2024Table4F.Row {
        val named = Nds2024Table4F.rows.filter { normHeading(it.species) == normHeading(species) }
        if (named.isEmpty()) blocked("Table 4F prints no species/country block \"$species\".")
        return named.firstOrNull { norm(it.grade) == norm(grade) }
            ?: blocked("Table 4F prints no grade \"$grade\" for $species; printed: ${named.map { it.grade }}.")
    }

    private val sizeNumber = Regex("""(\d+)"""")

    private fun checkSizeCell(r: Nds2024Table4F.Row, m: Member) {
        val widths = sizeNumber.findAll(r.sizeClassification).map { it.groupValues[1].toDouble() }.toList()
        val ok = if (r.sizeClassification.contains("wider")) m.nominalWidthIn >= widths[0]
        else m.nominalWidthIn >= widths[0] && m.nominalWidthIn <= widths[1]
        if (!ok) blocked("Table 4F prints ${r.species} ${r.grade} for ${r.sizeClassification}, not for a ${m.nominalWidthIn}\" wide member.")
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
        else -> blocked("Table 4F prints size factors for nominal widths of 2\", 3\", 4\", 5\", 6\", 8\", 10\", 12\" and 14\" and wider, not $w\".")
    }

    private val selFbThin = doubleArrayOf(1.5, 1.4, 1.3, 1.2, 1.1, 1.0, 0.9)      // Fb, 2" and 3" thick
    private val selFb4 = doubleArrayOf(1.5, 1.4, 1.3, 1.3, 1.2, 1.1, 1.0)         // Fb, 4" thick
    private val selFt = doubleArrayOf(1.5, 1.4, 1.3, 1.2, 1.1, 1.0, 0.9)
    private val selFc = doubleArrayOf(1.15, 1.1, 1.1, 1.05, 1.0, 1.0, 0.9)

    private fun cfThicknessCheck(t: Double) {
        if (t != 2.0 && t != 3.0 && t != 4.0) blocked("Table 4F is for 2\", 3\" and 4\" thick lumber, not $t\".")
    }

    /** Printed size factors (Fb, Ft, Fc) for the grade row actually used. */
    private fun sizeFactors(grade: String, m: Member): Triple<Double, Double, Double> {
        cfThicknessCheck(m.nominalThicknessIn)
        val thin = m.nominalThicknessIn < 4.0
        val w = m.nominalWidthIn
        return when (norm(grade)) {
            "selectstructural", "no.1", "no.2", "no.3" -> {
                val i = widthRow(w)
                Triple(if (thin) selFbThin[i] else selFb4[i], selFt[i], selFc[i])
            }
            "stud" -> when (widthRow(w)) {
                0 -> Triple(1.1, 1.1, 1.05)
                1, 2 -> Triple(1.0, 1.0, 1.0)
                else -> blocked("Stud 8\" and wider takes the No. 3 grade values and size factors.")
            }
            "construction", "standard" -> {
                if (widthRow(w) != 0) blocked("Construction and Standard are printed for 2\", 3\" and 4\" widths.")
                Triple(1.0, 1.0, 1.0)
            }
            "utility" -> when (w) {
                4.0 -> Triple(1.0, 1.0, 1.0)
                2.0, 3.0 ->
                    if (thin) Triple(0.4, 0.4, 0.6)
                    else blocked("Table 4F prints no Fb size factor for 4\" thick Utility 2\" and 3\" wide.")
                else -> blocked("Utility is printed for 2\", 3\" and 4\" widths.")
            }
            else -> blocked("No Table 4F size factor for grade \"$grade\".")
        }
    }

    /** Printed flat use factor for Fb: thickness 2" and 3" or 4" column by width. */
    fun flatUseCfu(nominalThicknessIn: Double, nominalWidthIn: Double): Double {
        cfThicknessCheck(nominalThicknessIn)
        val thin = nominalThicknessIn < 4.0
        return when {
            nominalWidthIn == 2.0 || nominalWidthIn == 3.0 ->
                if (thin) 1.0 else blocked("Table 4F prints no flat use factor for 4\" thick, 2\" or 3\" wide lumber.")
            nominalWidthIn == 4.0 -> if (thin) 1.1 else 1.0
            nominalWidthIn == 5.0 -> if (thin) 1.1 else 1.05
            nominalWidthIn == 6.0 || nominalWidthIn == 8.0 -> if (thin) 1.15 else 1.05
            nominalWidthIn >= 10.0 && nominalWidthIn % 2.0 == 0.0 -> if (thin) 1.2 else 1.1
            else -> blocked("Table 4F prints flat use factors for nominal widths of 2\", 3\", 4\", 5\", 6\", 8\" and 10\" and wider, not $nominalWidthIn\".")
        }
    }

    fun resolve(sel: Selection, member: Member, wetService: Boolean): Resolved {
        val first = rowFor(sel.species, sel.grade)
        if (4 in first.footnotes && !sel.originOutsideExcludedGermanStates) {
            blocked("Table 4F footnote 4: ${first.species} does not include Baden-Wurttemburg and Saarland; confirm the lumber is from elsewhere.")
        }
        cfThicknessCheck(member.nominalThicknessIn)
        val twoByFourOnly = 2 in first.footnotes
        if (twoByFourOnly && !(member.nominalThicknessIn == 2.0 && member.nominalWidthIn == 4.0)) {
            blocked("Table 4F footnote 2: ${first.species} values apply to 2x4 dimension lumber only.")
        }
        // Stud 8" and wider: No. 3 values and size factors (checked against the Stud size cell first)
        checkSizeCell(first, member)
        val studNo3 = norm(first.grade) == "stud" && member.nominalWidthIn >= 8.0
        val row = if (studNo3) rowFor(sel.species, "No. 3") else first

        val (cfFb, cfFt, cfFc) = if (twoByFourOnly) Triple(1.0, 1.0, 1.0) else sizeFactors(row.grade, member)
        val cfu = if (member.flatwise) flatUseCfu(member.nominalThicknessIn, member.nominalWidthIn) else 1.0
        val cr = if (member.repetitive) 1.15 else 1.0
        val cm = if (!wetService) WetServiceFactors(1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0) else WetServiceFactors(
            fb = if (row.fb * cfFb <= 1150.0) 1.0 else 0.85, ft = 1.0, fv = 0.97, fcPerp = 0.67,
            fc = if (row.fc * cfFc <= 750.0) 1.0 else 0.8, e = 0.9, eMin = 0.9
        )
        return Resolved(
            row = row, fb = row.fb.toDouble(), ft = row.ft.toDouble(), fv = row.fv.toDouble(), fcPerp = row.fcPerp.toDouble(),
            fc = row.fc.toDouble(), e = row.e.toDouble(), eMin = row.eMin.toDouble(), specificGravity = row.specificGravity,
            cfFb = cfFb, cfFt = cfFt, cfFc = cfFc, cfuFb = cfu, crFb = cr, wetService = cm, studUsedNo3 = studNo3
        )
    }

    private fun blocked(reason: String): Nothing = throw CodeDataBlockedException(reason)
}
