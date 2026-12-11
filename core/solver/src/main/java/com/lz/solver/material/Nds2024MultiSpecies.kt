package com.lz.solver.material

/**
 * NDS 2024 Supplement, Table 4G (multi-species and country grademarked visually graded dimension lumber, 2" to 4" thick):
 * row selection by stamping label and the Table 4G adjustment factors, on top of the data in [Nds2024Table4G]. Solver-side
 * only: it is not yet reachable from the material model (that needs the catalog id on the wood material, a separate patch).
 * Anything the printed pages do not settle throws [CodeDataBlockedException]; nothing is filled from another edition or guessed.
 *
 * What the Table 4G pages print, and how it is used here:
 *  - The lumber is selected by the label stamped on it (the first entry of the black bar, footnote 3), matched ignoring case
 *    and spaces; the agency (third entry) is optional and, when given, must be one of the stamping's agencies. Two printed labels,
 *    "SPF/SPF-S" (TP) and "SPF/SPF-s" (NLGA), differ only in the case of one letter; they share one group of values, so a match
 *    on either gives the same values, and a label that matches stampings in different groups blocks until the agency is given.
 *  - Footnote 2: for a combination stamp the lowest value of each element (Fb, Ft, Fv, Fc-perp, Fc, E, Emin, G) across the
 *    listed species is already the tabulated value, so nothing is combined here (see [Nds2024CombinedSpecies] for the same rule
 *    applied to species the user combines).
 *  - Footnote 5: SCOTS PINE from GERMANY does not include Baden-Wurttemburg and Saarland. The resolver cannot know the origin,
 *    so every group carrying that footnote blocks unless the caller states the lumber is from elsewhere.
 *  - Footnote 1: 2" to 4" thick lumber uses the DRY dressed sizes (Table 1A) regardless of moisture content; section
 *    properties are not handled here.
 *  - The Table 4G adjustment factors page prints the same Cr, Cfu, CM and CF as Table 4A / 4F, with the shading note (base
 *    widths 12" for Select Structural, No.1 & Btr, No.1, No.2 and No.3; 6" for Stud; 4" for Construction, Standard and Utility):
 *    CF for Fb (2" and 3" thick / 4" thick), Ft and Fc; Stud 8" and wider takes the No. 3 grade values and size factors; Utility
 *    2" and 3" wide has Fb and Ft 0.4 and Fc 0.6 (no printed Fb value for 4" thickness, which blocks); Cfu is the printed
 *    thickness 2"-3" / 4" table (Fb only); Cr is 1.15 when the user marks the member repetitive; wet service CM is Fb 0.85
 *    (1.0 when (Fb)(CF) <= 1,150 psi), Ft 1.0, Fv 0.97, Fc-perp 0.67, Fc 0.8 (1.0 when (Fc)(CF) <= 750 psi), E and Emin 0.9.
 *  - The size cell of the grade row is enforced ("2" & wider", or "2" - 4" wide" for Construction, Standard and Utility), and
 *    widths that are not a printed nominal width block.
 *  - "No. 1 & Btr" exists only in the groups that print it.
 *
 * Assumption (flagged): "Width (depth)" in the CF and Cfu tables is the larger nominal dimension of the piece and "Thickness
 * (breadth)" the smaller, used the same way edgewise or flatwise (Cfu is then applied for flatwise use).
 */
internal object Nds2024MultiSpecies {

    data class Selection(
        /** The label stamped on the lumber, as printed in [Nds2024Table4G.Stamping.label]. */
        val label: String,
        val grade: String,
        /** Optional grading rules agency from the stamp; must be one of the stamping's agencies when given. */
        val agency: String? = null,
        /** Required for the Scots Pine from Germany groups (footnote 5): true when the lumber is not from Baden-Wurttemburg or Saarland. */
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
        val group: Nds2024Table4G.Group,
        val stamping: Nds2024Table4G.Stamping,
        val row: Nds2024Table4G.Row,
        val fb: Double, val ft: Double, val fv: Double, val fcPerp: Double, val fc: Double,
        val e: Double, val eMin: Double, val specificGravity: Double,
        val cfFb: Double, val cfFt: Double, val cfFc: Double,
        val cfuFb: Double,
        val crFb: Double,
        val wetService: WetServiceFactors,
        /** True when a Stud member 8" and wider was resolved to the No. 3 grade. */
        val studUsedNo3: Boolean
    )

    private fun norm(s: String) = s.filter { !it.isWhitespace() }.lowercase()

    private fun groupFor(sel: Selection): Pair<Nds2024Table4G.Group, Nds2024Table4G.Stamping> {
        var hits = Nds2024Table4G.groups.flatMap { g -> g.stampings.filter { norm(it.label) == norm(sel.label) }.map { g to it } }
        if (hits.isEmpty()) blocked("Table 4G prints no stamping label \"${sel.label}\".")
        if (sel.agency != null) {
            val byAgency = hits.filter { sel.agency in it.second.gradingRulesAgencies }
            if (byAgency.isEmpty()) {
                blocked("Table 4G prints \"${hits[0].second.label}\" for ${hits.flatMap { it.second.gradingRulesAgencies }.distinct()}, not for ${sel.agency}.")
            }
            hits = byAgency
        }
        // "SPF/SPF-S" (TP) and "SPF/SPF-s" (NLGA) differ only in the case of one letter and share one group of values.
        if (hits.map { it.first }.distinct().size > 1) blocked("Table 4G prints the label \"${sel.label}\" in more than one value group; give the agency.")
        return hits.firstOrNull { it.second.label.filter { c -> !c.isWhitespace() } == sel.label.filter { c -> !c.isWhitespace() } } ?: hits[0]
    }

    private fun rowFor(g: Nds2024Table4G.Group, s: Nds2024Table4G.Stamping, grade: String): Nds2024Table4G.Row =
        g.rows.firstOrNull { norm(it.grade) == norm(grade) }
            ?: blocked("Table 4G prints no grade \"$grade\" for \"${s.label}\"; printed: ${g.rows.map { it.grade }}.")

    private val sizeNumber = Regex("""(\d+)"""")

    private fun checkSizeCell(r: Nds2024Table4G.Row, s: Nds2024Table4G.Stamping, m: Member) {
        val widths = sizeNumber.findAll(r.sizeClassification).map { it.groupValues[1].toDouble() }.toList()
        val ok = if (r.sizeClassification.contains("wider")) m.nominalWidthIn >= widths[0]
        else m.nominalWidthIn >= widths[0] && m.nominalWidthIn <= widths[1]
        if (!ok) blocked("Table 4G prints ${r.grade} for \"${s.label}\" as ${r.sizeClassification}, not for a ${m.nominalWidthIn}\" wide member.")
    }

    private fun familyOf(grade: String): Nds2024DimensionLumberFactors.GradeFamily = when (norm(grade)) {
        "selectstructural", "no.1&btr", "no.1", "no.2", "no.3" -> Nds2024DimensionLumberFactors.GradeFamily.STRUCTURAL
        "stud" -> Nds2024DimensionLumberFactors.GradeFamily.STUD
        "construction", "standard" -> Nds2024DimensionLumberFactors.GradeFamily.CONSTRUCTION_STANDARD
        "utility" -> Nds2024DimensionLumberFactors.GradeFamily.UTILITY
        else -> blocked("No Table 4G size factor for grade \"$grade\".")
    }

    /** Printed size factors (Fb, Ft, Fc) for the grade row actually used: the shared Table 4A / 4F / 4G factor table. */
    private fun sizeFactors(grade: String, m: Member): Triple<Double, Double, Double> =
        Nds2024DimensionLumberFactors.sizeFactors(familyOf(grade), m.nominalThicknessIn, m.nominalWidthIn).let { Triple(it.fb, it.ft, it.fc) }

    /** Printed flat use factor for Fb: thickness 2" and 3" or 4" column by width (shared table). */
    fun flatUseCfu(nominalThicknessIn: Double, nominalWidthIn: Double): Double =
        Nds2024DimensionLumberFactors.flatUseCfu(nominalThicknessIn, nominalWidthIn)

    fun resolve(sel: Selection, member: Member, wetService: Boolean): Resolved {
        val (group, stamping) = groupFor(sel)
        if (5 in group.footnotes && !sel.originOutsideExcludedGermanStates) {
            blocked("Table 4G footnote 5: SCOTS PINE from GERMANY does not include Baden-Wurttemburg and Saarland; confirm the lumber is from elsewhere.")
        }
        Nds2024DimensionLumberFactors.checkThickness(member.nominalThicknessIn)
        val first = rowFor(group, stamping, sel.grade)
        checkSizeCell(first, stamping, member)
        val studNo3 = norm(first.grade) == "stud" && member.nominalWidthIn >= 8.0
        val row = if (studNo3) rowFor(group, stamping, "No. 3") else first

        val (cfFb, cfFt, cfFc) = sizeFactors(row.grade, member)
        val cfu = if (member.flatwise) flatUseCfu(member.nominalThicknessIn, member.nominalWidthIn) else 1.0
        val cr = Nds2024DimensionLumberFactors.repetitiveCr(member.repetitive)
        val cm = if (!wetService) WetServiceFactors(1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0)
        else Nds2024DimensionLumberFactors.wetService(row.fb * cfFb, row.fc * cfFc).let {
            WetServiceFactors(it.fb, it.ft, it.fv, it.fcPerp, it.fc, it.e, it.eMin)
        }
        return Resolved(
            group = group, stamping = stamping, row = row,
            fb = row.fb.toDouble(), ft = row.ft.toDouble(), fv = row.fv.toDouble(), fcPerp = row.fcPerp.toDouble(), fc = row.fc.toDouble(),
            e = row.ePsi.toDouble(), eMin = row.eMinPsi.toDouble(), specificGravity = group.specificGravity,
            cfFb = cfFb, cfFt = cfFt, cfFc = cfFc, cfuFb = cfu, crFb = cr, wetService = cm, studUsedNo3 = studNo3
        )
    }

    private fun blocked(reason: String): Nothing = throw CodeDataBlockedException(reason)
}
