package com.lz.solver.material

import com.lz.solver.material.Nds2024DimensionLumberFactors.GradeFamily

/**
 * NDS 2024 Supplement Table 4A (all species except Southern Pine) and Table 4B (Southern Pine, Mixed Southern Pine, and
 * Spruce Pine derived from Mixed Southern Pine): row selection by printed species block and grade, and the Table 4A / 4B
 * adjustment factors, for any species in those tables rather than only the ones the app enumerates today. Solver-side only: it
 * is not yet reachable from the material model (that needs the catalog id on the wood material, a separate patch).
 * Anything the printed pages do not settle throws [CodeDataBlockedException]; nothing is filled from another edition or guessed.
 *
 * Table 4A: the species block is selected by its printed name (matched ignoring case and spaces; the "(North)" and "(South)"
 * blocks are separate species). Grades are matched ignoring case and spaces. Seven blocks print one combined grade "No. 1/ No. 2";
 * a request for No. 1 or No. 2 on one of those uses it (noted in [Resolved.notes]). "No. 1 & Btr" exists only in the four blocks that print it.
 * Size cells are enforced ("2" & wider", or "2" - 4" wide" for Construction, Standard and Utility). Size factors are the Table 4A
 * CF table (Stud 8" and wider uses No. 3), then Cfu, Cr and CM per [Nds2024DimensionLumberFactors]; the CM test for Fc uses (Fc)(CF).
 *
 * Table 4B: the tabulated values depend on the member width (rows for 2"-4", 5"-6", 8", 10" and 12" wide; Construction, Standard
 * and Utility only for 4" wide, served here for nominal widths 2" to 4"). Widths of 14" and wider use the 12" row with the page's
 * CF = 0.9 on Fb, Ft and Fc. CF is otherwise already in the tabulated values; for 4" thick lumber 8" to 12" wide the page lets Fb be
 * multiplied by CF = 1.1, which is applied only when the caller asks for it. The CM test for Fc uses the tabulated (Fc). A grade request
 * for No. 3 or Stud uses the printed "No.3 and Stud" row.
 * Spruce Pine is derived by [Nds2024SprucePine] from the Mixed Southern Pine row of the same grade and width; it has no specific gravity.
 *
 * Assumptions (flagged, please confirm):
 *  - Widths that are not printed nominal widths (7", 9", 11", 13") block rather than rounding to a neighbouring width.
 *  - Table 4B, wider than 12": CF 0.9 and the optional CF 1.1 are not combined; asking for both blocks.
 *  - Table 4B Fc wet service test uses the tabulated Fc, as printed, without the 0.9 for members wider than 12".
 *  - The "surfaced dry Dense Structural 86/72/65" parenthesis on the Table 4B wet service text has no row in the 2024 table to apply to.
 *  - The combined-species lowest-value rule is in [Nds2024CombinedSpecies].
 */
internal object Nds2024DimensionLumber {

    data class Selection(
        /** A printed Table 4A species block, or "SOUTHERN PINE", "MIXED SOUTHERN PINE" or "SPRUCE PINE" (Table 4B). */
        val species: String,
        val grade: String,
        /** Optional grading rules agency; must be printed for the block when given. */
        val agency: String? = null
    )

    data class Member(
        /** Smaller nominal dimension in inches: 2, 3 or 4. */
        val nominalThicknessIn: Double,
        /** Larger nominal dimension (width, or depth when used edgewise) in inches. */
        val nominalWidthIn: Double,
        /** Load on the wide face: Cfu applies to Fb. */
        val flatwise: Boolean = false,
        /** The user's repetitive member input (Cr = 1.15). */
        val repetitive: Boolean = false,
        /** Table 4B only: apply the permitted CF = 1.1 to Fb for 4" thick lumber 8" to 12" wide. */
        val applyOptionalSouthernPineSizeFactor: Boolean = false
    )

    /** Reference values in psi as printed (or derived, for Spruce Pine), plus the factors to multiply them by. */
    data class Resolved(
        val table: String,
        val species: String,
        val gradeUsed: String,
        val fb: Double, val ft: Double, val fv: Double, val fcPerp: Double, val fc: Double,
        val e: Double, val eMin: Double,
        /** Null for Spruce Pine (none is printed). */
        val specificGravity: Double?,
        val cfFb: Double, val cfFt: Double, val cfFc: Double,
        val cfuFb: Double,
        val crFb: Double,
        val wetService: Nds2024DimensionLumberFactors.WetServiceFactors,
        val notes: List<String>
    )

    private fun norm(s: String) = s.filter { !it.isWhitespace() }.lowercase()

    fun resolve(sel: Selection, member: Member, wetService: Boolean): Resolved =
        when (norm(sel.species)) {
            "southernpine", "mixedsouthernpine", "sprucepine" -> resolve4B(sel, member, wetService)
            else -> resolve4A(sel, member, wetService)
        }

    // ---- Table 4A ------------------------------------------------------------------------------------------------

    private val sizeNumber = Regex("""(\d+)"""")

    private fun familyOf(grade: String): GradeFamily = when (norm(grade)) {
        "selectstructural", "no.1&btr", "no.1", "no.1/no.2", "no.2", "no.3" -> GradeFamily.STRUCTURAL
        "stud" -> GradeFamily.STUD
        "construction", "standard" -> GradeFamily.CONSTRUCTION_STANDARD
        "utility" -> GradeFamily.UTILITY
        else -> blocked("No size factor family for grade \"$grade\".")
    }

    private fun resolve4A(sel: Selection, m: Member, wet: Boolean): Resolved {
        Nds2024DimensionLumberFactors.checkThickness(m.nominalThicknessIn)
        val block = Nds2024Table4A.rows.filter { norm(it.species) == norm(sel.species) }
        if (block.isEmpty()) blocked("Table 4A prints no species block \"${sel.species}\".")
        if (sel.agency != null && block.none { sel.agency in it.gradingRulesAgencies }) {
            blocked("Table 4A prints ${block[0].species} for ${block[0].gradingRulesAgencies}, not for ${sel.agency}.")
        }
        val notes = mutableListOf<String>()
        fun find(grade: String) = block.firstOrNull { norm(it.grade) == norm(grade) }
        var row = find(sel.grade)
        if (row == null && norm(sel.grade) in setOf("no.1", "no.2")) {
            row = find("No. 1/ No. 2")?.also { notes += "${block[0].species} prints one combined grade \"No. 1/ No. 2\"; used for ${sel.grade}." }
        }
        row ?: blocked("Table 4A prints no grade \"${sel.grade}\" for ${block[0].species}; printed: ${block.map { it.grade }}.")

        val widths = sizeNumber.findAll(row.sizeClassification).map { it.groupValues[1].toDouble() }.toList()
        val inCell = if (row.sizeClassification.contains("wider")) m.nominalWidthIn >= widths[0]
        else m.nominalWidthIn >= widths[0] && m.nominalWidthIn <= widths[1]
        if (!inCell) blocked("Table 4A prints ${row.grade} for ${row.sizeClassification}, not for a ${m.nominalWidthIn}\" wide member.")

        if (norm(row.grade) == "stud" && m.nominalWidthIn >= 8.0) {
            row = find("No. 3") ?: blocked("Table 4A prints no No. 3 for ${block[0].species} to use for Stud 8\" and wider.")
            notes += "Stud 8\" and wider: No. 3 grade values and size factors used."
        }
        val cf = Nds2024DimensionLumberFactors.sizeFactors(familyOf(row.grade), m.nominalThicknessIn, m.nominalWidthIn)
        val cm = if (!wet) Nds2024DimensionLumberFactors.noWetService
        else Nds2024DimensionLumberFactors.wetService(row.fb * cf.fb, row.fc * cf.fc)
        return Resolved(
            table = "4A", species = row.species, gradeUsed = row.grade,
            fb = row.fb.toDouble(), ft = row.ft.toDouble(), fv = row.fv.toDouble(), fcPerp = row.fcPerp.toDouble(), fc = row.fc.toDouble(),
            e = row.e.toDouble(), eMin = row.eMin.toDouble(), specificGravity = row.specificGravity,
            cfFb = cf.fb, cfFt = cf.ft, cfFc = cf.fc,
            cfuFb = if (m.flatwise) Nds2024DimensionLumberFactors.flatUseCfu(m.nominalThicknessIn, m.nominalWidthIn) else 1.0,
            crFb = Nds2024DimensionLumberFactors.repetitiveCr(m.repetitive), wetService = cm, notes = notes
        )
    }

    // ---- Table 4B ------------------------------------------------------------------------------------------------

    private fun printed4BGrade(requested: String): String {
        val n = norm(requested)
        return when (n) {
            "no.3", "stud", "no.3andstud" -> "No.3 and Stud"
            else -> Nds2024Table4B.rows.map { it.grade }.distinct().firstOrNull { norm(it) == n }
                ?: blocked("Table 4B prints no grade \"$requested\".")
        }
    }

    private fun widthClassification(grade: String, w: Double): Pair<String, Boolean> {
        val csu = norm(grade) in setOf("construction", "standard", "utility")
        if (csu) {
            if (w < 2.0 || w > 4.0) blocked("Table 4B prints $grade for 4\" wide lumber (served here for nominal widths of 2\" to 4\"), not ${w}\".")
            return "4\" wide" to false
        }
        return when {
            w == 2.0 || w == 3.0 || w == 4.0 -> "2\" - 4\" wide" to false
            w == 5.0 || w == 6.0 -> "5\" - 6\" wide" to false
            w == 8.0 -> "8\" wide" to false
            w == 10.0 -> "10\" wide" to false
            w == 12.0 -> "12\" wide" to false
            w >= 14.0 && w % 2.0 == 0.0 -> "12\" wide" to true
            else -> blocked("Table 4B prints widths of 2\"-4\", 5\"-6\", 8\", 10\" and 12\" (14\" and wider use CF 0.9 on 12\"), not ${w}\".")
        }
    }

    private fun resolve4B(sel: Selection, m: Member, wet: Boolean): Resolved {
        Nds2024DimensionLumberFactors.checkThickness(m.nominalThicknessIn)
        if (sel.agency != null && sel.agency != "SPIB") blocked("Table 4B is graded to SPIB rules, not ${sel.agency}.")
        val notes = mutableListOf<String>()
        val spruce = norm(sel.species) == "sprucepine"
        val baseSpecies = if (spruce) "MIXED SOUTHERN PINE" else sel.species.trim().uppercase().replace(Regex("\\s+"), " ")
        val grade = printed4BGrade(sel.grade)
        if (norm(grade) != norm(sel.grade)) notes += "Requested ${sel.grade}: the printed Table 4B grade \"$grade\" is used."
        val (widthClass, wider) = widthClassification(grade, m.nominalWidthIn)
        val row = Nds2024Table4B.find(baseSpecies, grade, widthClass)
            ?: blocked("Table 4B prints no $baseSpecies $grade $widthClass.")

        val v = if (spruce) {
            notes += "Spruce Pine derived from Mixed Southern Pine $grade $widthClass (Table 4B footnote 3); no specific gravity is printed."
            Nds2024SprucePine.from4B(grade, widthClass)
        } else Nds2024SprucePine.Values(row.fb, row.ft, row.fv, row.fcPerp, row.fc, row.e, row.eMin)

        var cfFb = 1.0
        var cfOther = 1.0
        if (wider) { cfFb = 0.9; cfOther = 0.9; notes += "Wider than 12\": the 12\" wide values times CF 0.9 on Fb, Ft and Fc." }
        if (m.applyOptionalSouthernPineSizeFactor) {
            if (wider) blocked("The optional CF 1.1 and the CF 0.9 for lumber wider than 12\" are not combined (not settled by the page).")
            if (m.nominalThicknessIn != 4.0 || m.nominalWidthIn < 8.0 || m.nominalWidthIn > 12.0) {
                blocked("The Table 4B optional CF 1.1 is printed for 4\" thick lumber 8\" and wider (up to 12\" here).")
            }
            cfFb = 1.1
            notes += "Optional Table 4B CF 1.1 applied to Fb."
        }
        val cm = if (!wet) Nds2024DimensionLumberFactors.noWetService
        else Nds2024DimensionLumberFactors.wetService(v.fb * cfFb, v.fc.toDouble())
        return Resolved(
            table = "4B", species = if (spruce) "SPRUCE PINE" else row.species, gradeUsed = grade,
            fb = v.fb.toDouble(), ft = v.ft.toDouble(), fv = v.fv.toDouble(), fcPerp = v.fcPerp.toDouble(), fc = v.fc.toDouble(),
            e = v.e.toDouble(), eMin = v.eMin.toDouble(), specificGravity = if (spruce) null else row.specificGravity,
            cfFb = cfFb, cfFt = cfOther, cfFc = cfOther,
            cfuFb = if (m.flatwise) Nds2024DimensionLumberFactors.flatUseCfu(m.nominalThicknessIn, m.nominalWidthIn) else 1.0,
            crFb = Nds2024DimensionLumberFactors.repetitiveCr(m.repetitive), wetService = cm, notes = notes
        )
    }

    private fun blocked(reason: String): Nothing = throw CodeDataBlockedException(reason)
}
