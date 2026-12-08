package com.lz.solver.material

/**
 * NDS 2024 Supplement, Table 4D (visually graded timbers, 5" x 5" and larger): row selection and the Table 4D
 * adjustment factors, on top of the data in [Nds2024Table4D]. Solver-side only: it is not yet reachable from the
 * material model (that needs the catalog id on the wood material, a separate patch). Anything the printed pages do
 * not settle throws [CodeDataBlockedException]; nothing is filled from another edition or guessed.
 *
 * What the Table 4D pages print, and how it is used here:
 *  - Rows are selected by species, grade, size classification and, where a species is printed as separate row sets
 *    per agency (Douglas Fir-Larch and Sitka Spruce: PLIB and WWPA), by agency. Grade names are matched ignoring case
 *    and spaces, so "No.1" and "No. 1" (printed both ways) are the same grade; "Dense" grades are separate grades.
 *  - Size factor CF: Fb only, (12/d)^(1/9) for d > 12 in., else 1.0; Ft and Fc 1.0. NDS 4.3.6.2 (Eq. 4.3-1) defines d as
 *    the depth of the rectangular bending member, 5" or thicker (the Table 4D page words this as loads on the narrow face).
 *  - Flat use Cfu applies only to rows classified "Beams and Stringers", by grade: Select Structural Fb 0.86, E and
 *    Emin 1.00; No.1 Fb 0.74, E and Emin 0.90; No.2 none; other properties 1.00.
 *  - Wet service CM: Fb 1.00, Ft 1.00, Fv 1.00, Fc-perp 0.67, Fc 0.91, E and Emin 1.00. Southern Pine and Mixed
 *    Southern Pine are printed as wet service values ([Nds2024Table4D.Row.wetServiceValues]) and take no further CM.
 *    There are no CM threshold tests in Table 4D.
 *
 * Assumptions and gaps (flagged):
 *  - Size classification from dimensions follows NDS 4.1.3.3 / 4.1.3.4 ([classify]): both use nominal sizes; Beams
 *    and Stringers are 5" (nominal) or thicker with the width more than 2" greater than the thickness, Posts and
 *    Timbers are at least 5" x 5" with the width not more than 2" greater than the thickness. Species printed under the
 *    single "5x5 and Larger" classification are not split ([sizeClassFor]). NDS 4.1.5.3 requires the net GREEN dressed
 *    sizes (Table 1A/1B) in capacity computations for 5" and thicker lumber; section properties are not handled here.
 *  - Flat use is blocked for the "5 x 5 and Larger" classification (Baldcypress, Southern Pine, Mixed Southern Pine):
 *    the page gives Cfu for "Beams and Stringers" only, and those rows are not classified that way. It is also blocked
 *    for the Dense grades printed in Beams and Stringers (Douglas Fir-Larch "Dense Select Structural",
 *    "Dense No. 1" for PLIB and WWPA, and "No. 2 Dense" for WWPA), because Cfu is printed for Select Structural, No.1 and No.2 only.
 *  - Spruce Pine (footnote 2) and the combined-species lowest-value rule (footnote 3) are not encoded here.
 */
internal object Nds2024Timbers {

    enum class SizeClass(val label: String) {
        BEAMS_AND_STRINGERS("Beams and Stringers"),
        POSTS_AND_TIMBERS("Posts and Timbers"),
        FIVE_BY_FIVE_AND_LARGER("5x5 and Larger")
    }

    data class Selection(
        /** Species as printed in Table 4D (upper case in the data; matched ignoring case). */
        val species: String,
        /** Grade as printed, for example "Select Structural", "No.1" or "Dense No. 1". */
        val grade: String,
        val sizeClass: SizeClass,
        /** Needed only where the species has separate row sets per agency; otherwise optional. */
        val agency: String? = null
    )

    /** Reference design values in psi (normal duration, dry service unless [wetServiceValues]). */
    data class Design(
        val fb: Double, val ft: Double, val fv: Double, val fcPerp: Double, val fc: Double,
        val e: Double, val eMin: Double, val specificGravity: Double, val wetServiceValues: Boolean
    )

    data class FlatUseFactors(val fb: Double, val eAndEMin: Double, val other: Double)

    data class WetServiceFactors(
        val fb: Double, val ft: Double, val fv: Double, val fcPerp: Double, val fc: Double, val e: Double, val eMin: Double
    )

    private fun norm(s: String) = s.filter { !it.isWhitespace() }.lowercase()

    private fun classOf(r: Nds2024Table4D.Row): SizeClass {
        val c = norm(r.sizeClassification)
        return when {
            c.startsWith("beams") -> SizeClass.BEAMS_AND_STRINGERS
            c.startsWith("posts") -> SizeClass.POSTS_AND_TIMBERS
            else -> SizeClass.FIVE_BY_FIVE_AND_LARGER
        }
    }

    fun row(sel: Selection): Nds2024Table4D.Row {
        val named = Nds2024Table4D.rows.filter { norm(it.species) == norm(sel.species) }
        if (named.isEmpty()) blocked("Table 4D prints no species \"${sel.species}\".")
        val inClass = named.filter { classOf(it) == sel.sizeClass }
        if (inClass.isEmpty()) {
            blocked("Table 4D prints ${sel.species} as ${named.map { classOf(it).label }.distinct()}, not as ${sel.sizeClass.label}.")
        }
        val graded = inClass.filter { norm(it.grade) == norm(sel.grade) }
        if (graded.isEmpty()) {
            blocked("Table 4D prints no grade \"${sel.grade}\" for ${sel.species}, ${sel.sizeClass.label}; printed: ${inClass.map { it.grade }.distinct()}.")
        }
        val agencies = graded.flatMap { it.gradingRulesAgencies }.distinct()
        val hits = if (sel.agency == null) graded else graded.filter { sel.agency in it.gradingRulesAgencies }
        if (hits.isEmpty()) blocked("Table 4D prints ${sel.species} ${sel.grade} for $agencies, not for ${sel.agency}.")
        if (hits.size > 1) blocked("Table 4D prints ${sel.species} ${sel.grade} for more than one agency row set $agencies; give the grading agency.")
        return hits[0]
    }

    fun design(sel: Selection): Design = row(sel).let {
        Design(
            fb = it.fb.toDouble(), ft = it.ft.toDouble(), fv = it.fv.toDouble(), fcPerp = it.fcPerp.toDouble(),
            fc = it.fc.toDouble(), e = it.e.toDouble(), eMin = it.eMin.toDouble(),
            specificGravity = it.specificGravity, wetServiceValues = it.wetServiceValues
        )
    }

    /**
     * Size factor on Fb, CF = (12/d)^(1/9) <= 1.0 (NDS Eq. 4.3-1) for a bending member whose depth in the bending plane is
     * [depthIn]; Ft and Fc take 1.0.
     */
    fun sizeFactorFb(depthIn: Double): Double {
        require(depthIn > 0.0) { "depth must be positive" }
        return if (depthIn > 12.0) Math.pow(12.0 / depthIn, 1.0 / 9.0) else 1.0
    }

    /**
     * NDS 4.1.3.3 / 4.1.3.4 from the nominal dimensions (either order): the thickness is the smaller one. Below 5" thick is
     * not timber. Beams and Stringers: width more than 2" greater than the thickness; Posts and Timbers: not more than 2".
     */
    fun classify(nominalDimensionAIn: Double, nominalDimensionBIn: Double): SizeClass {
        val t = Math.min(nominalDimensionAIn, nominalDimensionBIn)
        val w = Math.max(nominalDimensionAIn, nominalDimensionBIn)
        if (t < 5.0) blocked("A ${t}\" nominal thickness is not timber (NDS 4.1.3.3 and 4.1.3.4 start at 5\" nominal).")
        return if (w - t > 2.0) SizeClass.BEAMS_AND_STRINGERS else SizeClass.POSTS_AND_TIMBERS
    }

    /**
     * The size classification under which Table 4D prints [species] for these nominal dimensions: the single
     * "5x5 and Larger" classification where the species is printed that way, else [classify].
     */
    fun sizeClassFor(species: String, nominalDimensionAIn: Double, nominalDimensionBIn: Double): SizeClass {
        val classes = Nds2024Table4D.rows.filter { norm(it.species) == norm(species) }.map { classOf(it) }.distinct()
        if (classes.isEmpty()) blocked("Table 4D prints no species \"$species\".")
        if (classes == listOf(SizeClass.FIVE_BY_FIVE_AND_LARGER)) {
            classify(nominalDimensionAIn, nominalDimensionBIn)   // still rejects non-timber sizes
            return SizeClass.FIVE_BY_FIVE_AND_LARGER
        }
        return classify(nominalDimensionAIn, nominalDimensionBIn)
    }

    /** Flat use factors for a Beams and Stringers row, by grade; blocked where Table 4D does not print them. */
    fun flatUse(sel: Selection): FlatUseFactors {
        val r = row(sel)
        when (classOf(r)) {
            SizeClass.BEAMS_AND_STRINGERS -> Unit
            else -> blocked("Table 4D prints the flat use factor for Beams and Stringers only; ${r.species} is printed as ${classOf(r).label}.")
        }
        return when (norm(r.grade)) {
            "selectstructural" -> FlatUseFactors(fb = 0.86, eAndEMin = 1.0, other = 1.0)
            "no.1" -> FlatUseFactors(fb = 0.74, eAndEMin = 0.90, other = 1.0)
            "no.2" -> FlatUseFactors(fb = 1.0, eAndEMin = 1.0, other = 1.0)
            else -> blocked("Table 4D prints the flat use factor for Select Structural, No.1 and No.2 only, not for \"${r.grade}\".")
        }
    }

    /** Wet service CM for the row; Southern Pine and Mixed Southern Pine rows are already wet service values. */
    fun wetService(sel: Selection): WetServiceFactors =
        if (row(sel).wetServiceValues) WetServiceFactors(1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0)
        else WetServiceFactors(fb = 1.0, ft = 1.0, fv = 1.0, fcPerp = 0.67, fc = 0.91, e = 1.0, eMin = 1.0)

    private fun blocked(reason: String): Nothing = throw CodeDataBlockedException(reason)
}
