package com.lz.solver.material

/**
 * NDS 2024 Supplement, Table 4E (visually graded decking): row selection and the Table 4E adjustment factors, on
 * top of the data in [Nds2024Table4E]. Solver-side only: it is not yet reachable from the material model (that needs
 * the catalog id on the wood material, a separate patch). Anything the printed pages do not settle throws
 * [CodeDataBlockedException]; nothing is filled from another edition or guessed.
 *
 * What the Table 4E pages print, and how it is used here:
 *  - Table 4E gives Fb (single member and repetitive member), Fc-perp, E and Emin only. Ft, Fv and Fc parallel are not
 *    printed for decking and are not offered. NDS 4.2.5.2: decking bending values apply only when the load is on the
 *    wide face, so any other load direction is blocked.
 *  - Fb: the single member column, or (Fb)(Cr), which already includes Cr = 1.15 (page and NDS 4.3.9). No Cr and no flat
 *    use factor is applied on top of either. Whether the member is a repetitive member is the caller's input.
 *  - Printed dashes are null: single member Fb (Balsam Fir, Eastern Hemlock-Tamarack, Eastern Spruce, Eastern White
 *    Pine, Northern Pine, Northern White Cedar) blocks a non-repetitive request; Fc-perp stays null in the result and
 *    must not be replaced with a number (bearing checks must be blocked or skipped).
 *  - Size factor CF: Fb only, all species except Redwood: 2" thick 1.10, 3" thick 1.04 (the printed values are for 4"
 *    thick, so 4" is 1.0). Other thicknesses (for example the 2-1/2" thick Southern Pine surfaced-green block) have no
 *    printed CF and block.
 *  - Wet service CM: Fb 0.85 (1.0 when (Fb)(CF) <= 1,150 psi), Fc-perp 0.67, E and Emin 0.9. Southern Pine is printed
 *    twice: surfaced dry (dry service only) and surfaced green (any service condition). In wet service the page says to
 *    use the surfaced green values for surfaced dry Southern Pine, with no further adjustment; the green block starts
 *    at 2-1/2" thick, so 2" thick Southern Pine decking in wet service blocks.
 *  - The size cell of the selected block (thickness range and width range as printed) is enforced: a member outside it
 *    is blocked.
 *
 * Assumptions (flagged, please confirm):
 *  - CF is applied to whichever Fb is used (single or repetitive); the page says "bending design values, Fb".
 *  - The CM threshold "(Fb)(CF) <= 1,150 psi" is tested on the Fb actually used (single or repetitive, after CF); the page
 *    does not say which column "Fb" means, and the single member column is a dash for several species.
 *  - Thickness and width are nominal inches as printed in the size cell.
 *  - The combined-species lowest-value rule (footnote 2) is not encoded here.
 */
internal object Nds2024Decking {

    enum class Surfacing { SURFACED_DRY, SURFACED_GREEN }

    data class Selection(
        /** Species as printed in Table 4E (upper case in the data; matched ignoring case and spaces). */
        val species: String,
        /** Grade as printed, for example "Select", "Selected", "Select Dex", "Commercial" or "Dense Select". */
        val grade: String,
        /** Needed only when species and grade alone leave more than one block; otherwise optional. */
        val agency: String? = null,
        /** Required for Southern Pine only (the table prints a surfaced dry and a surfaced green block). */
        val surfacing: Surfacing? = null
    )

    data class Member(
        val nominalThicknessIn: Double,
        val nominalWidthIn: Double,
        /** Table 4E values apply to flatwise (wide face) loading only (NDS 4.2.5.2). */
        val loadOnWideFace: Boolean = true,
        /** Repetitive member use per the Table 4E adjustment page and NDS 4.3.9: the user's input. */
        val repetitive: Boolean
    )

    data class WetServiceFactors(val fb: Double, val fcPerp: Double, val e: Double, val eMin: Double)

    /** Reference values in psi as printed (Fb is the single or the (Fb)(Cr) column per the member), plus the factors. */
    data class Resolved(
        val row: Nds2024Table4E.Row,
        val fb: Double,
        /** Null where the table prints a dash. */
        val fcPerp: Double?,
        val e: Double,
        val eMin: Double,
        val specificGravity: Double,
        /** Size factor to apply to Fb (1.0 where none applies). */
        val sizeFactorFb: Double,
        /** Wet service factors to apply, all 1.0 in dry service and for Southern Pine in wet service. */
        val wetService: WetServiceFactors,
        /** True when surfaced dry Southern Pine was replaced by the surfaced green block for wet service. */
        val usedSurfacedGreenForWetService: Boolean
    )

    private fun norm(s: String) = s.filter { !it.isWhitespace() }.lowercase()

    private fun isSouthernPine(r: Nds2024Table4E.Row) = norm(r.species) == "southernpine"

    private fun surfacingOf(r: Nds2024Table4E.Row): Surfacing? = r.surfacing?.lowercase()?.let {
        if (it.contains("surfaced dry")) Surfacing.SURFACED_DRY else if (it.contains("surfaced green")) Surfacing.SURFACED_GREEN else null
    }

    private val numberRegex = Regex("""(\d+(?:-\d+/\d+)?)"""")

    private fun inches(s: String): Double {
        val m = Regex("""^(\d+)(?:-(\d+)/(\d+))?$""").matchEntire(s) ?: blocked("Unreadable printed dimension \"$s\".")
        return m.groupValues[1].toDouble() + if (m.groupValues[2].isNotEmpty()) m.groupValues[2].toDouble() / m.groupValues[3].toDouble() else 0.0
    }

    /** Checks the nominal thickness and width against the block's printed size cell, for example `2"-4" thick / 4"-12"wide`. */
    private fun checkSize(r: Nds2024Table4E.Row, m: Member) {
        val parts = r.sizeClassification.split(" / ")
        if (parts.size != 2) blocked("Unreadable printed size cell \"${r.sizeClassification}\".")
        val thick = numberRegex.findAll(parts[0]).map { inches(it.groupValues[1]) }.toList()
        val wide = numberRegex.findAll(parts[1]).map { inches(it.groupValues[1]) }.toList()
        if (thick.isEmpty() || thick.size > 2 || wide.isEmpty() || wide.size > 2) blocked("Unreadable printed size cell \"${r.sizeClassification}\".")
        val tOk = m.nominalThicknessIn >= thick.first() && m.nominalThicknessIn <= (thick.getOrNull(1) ?: thick.first())
        val orWider = parts[1].contains("wider")
        val wOk = m.nominalWidthIn >= wide.first() && (orWider || m.nominalWidthIn <= (wide.getOrNull(1) ?: wide.first()))
        if (!tOk || !wOk) {
            blocked("Table 4E prints ${r.species} ${r.grade} for ${r.sizeClassification}, not for ${m.nominalThicknessIn}\" thick x ${m.nominalWidthIn}\" wide.")
        }
    }

    private fun candidates(sel: Selection, surfacing: Surfacing?): List<Nds2024Table4E.Row> {
        val named = Nds2024Table4E.rows.filter { norm(it.species) == norm(sel.species) }
        if (named.isEmpty()) blocked("Table 4E prints no species \"${sel.species}\".")
        val graded = named.filter { norm(it.grade) == norm(sel.grade) }
        if (graded.isEmpty()) blocked("Table 4E prints no grade \"${sel.grade}\" for ${sel.species}; printed: ${named.map { it.grade }.distinct()}.")
        val byAgency = if (sel.agency == null) graded else graded.filter { sel.agency in it.gradingRulesAgencies }
        if (byAgency.isEmpty()) blocked("Table 4E prints ${sel.species} ${sel.grade} for ${graded.flatMap { it.gradingRulesAgencies }.distinct()}, not for ${sel.agency}.")
        return if (surfacing == null) byAgency else byAgency.filter { surfacingOf(it) == surfacing }
    }

    fun resolve(sel: Selection, member: Member, wetService: Boolean): Resolved {
        if (!member.loadOnWideFace) blocked("Table 4E bending values apply only when the load is on the wide face (NDS 4.2.5.2).")
        val southernPine = norm(sel.species) == "southernpine"
        var surfacing: Surfacing? = null
        var usedGreen = false
        if (southernPine) {
            surfacing = sel.surfacing ?: blocked("Southern Pine decking is printed as surfaced dry and surfaced green; say which.")
            if (wetService && surfacing == Surfacing.SURFACED_DRY) {
                surfacing = Surfacing.SURFACED_GREEN
                usedGreen = true
            }
        } else if (sel.surfacing != null) {
            blocked("Table 4E prints a surfacing note for Southern Pine only.")
        }
        val hits = candidates(sel, surfacing)
        if (hits.isEmpty()) blocked("Table 4E prints no matching block for ${sel.species} ${sel.grade}.")
        if (hits.size > 1) blocked("Table 4E prints ${sel.species} ${sel.grade} in more than one block ${hits.flatMap { it.gradingRulesAgencies }.distinct()}; give the grading agency.")
        val r = hits[0]
        checkSize(r, member)

        val fbRef = if (member.repetitive) r.fbRepetitive
        else r.fbSingle ?: blocked("Table 4E prints no single member Fb (a dash) for ${r.species} ${r.grade}; only the repetitive member value is available.")

        val cf = if (norm(r.species) == "redwood") 1.0 else when (member.nominalThicknessIn) {
            2.0 -> 1.10
            3.0 -> 1.04
            4.0 -> 1.0
            else -> blocked("Table 4E prints the size factor for 2\" and 3\" thick decking (4\" is the base); not for ${member.nominalThicknessIn}\" thick.")
        }
        val cm = when {
            !wetService -> WetServiceFactors(1.0, 1.0, 1.0, 1.0)
            southernPine -> WetServiceFactors(1.0, 1.0, 1.0, 1.0)
            else -> WetServiceFactors(fb = if (fbRef * cf <= 1150.0) 1.0 else 0.85, fcPerp = 0.67, e = 0.9, eMin = 0.9)
        }
        return Resolved(
            row = r, fb = fbRef.toDouble(), fcPerp = r.fcPerp?.toDouble(), e = r.e.toDouble(), eMin = r.eMin.toDouble(),
            specificGravity = r.specificGravity, sizeFactorFb = cf, wetService = cm, usedSurfacedGreenForWetService = usedGreen
        )
    }

    private fun blocked(reason: String): Nothing = throw CodeDataBlockedException(reason)
}
