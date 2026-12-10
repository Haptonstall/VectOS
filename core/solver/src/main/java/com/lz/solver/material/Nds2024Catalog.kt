package com.lz.solver.material

import com.lz.solver.material.Nds2024DimensionLumberFactors.WetServiceFactors

/**
 * The NDS 2024 Supplement sawn-lumber catalog (Tables 4A to 4G): what the material picker can offer, what extra inputs each
 * choice needs, and one entry point that resolves a choice to design values plus the adjustment factors, whatever table it is
 * in. Solver-side only; the optional catalog id on the wood material model and the catalog-driven picker are separate patches.
 * Everything delegates to the per-table resolvers ([Nds2024DimensionLumber], [Nds2024MsrMel], [Nds2024Timbers],
 * [Nds2024Decking], [Nds2024NonNorthAmerican], [Nds2024MultiSpecies]); a choice the printed pages do not settle throws
 * [CodeDataBlockedException] there, with the reason, and is never filled from another edition.
 *
 * Entries (one per picker line): Table 4A species block, Table 4B Southern Pine / Mixed Southern Pine / Spruce Pine (derived),
 * Table 4C MSR and MEL grade designation, Table 4D timber species, Table 4E decking species, Table 4F species and country block,
 * Table 4G stamping label. The id is "<table>|<printed name>", for example "4A|ALASKA CEDAR" or "4C|2250f-1.9E"; it is stable and
 * is what the material model should store, together with the printed grade.
 *
 * [Entry.inputs] lists the extra inputs the picker must collect for the entry (a grading agency where two row sets exist, the
 * Southern Pine surfacing for decking, the footnote 2 species for MSR/MEL, and the origin confirmation for Scots Pine from
 * Germany); [Entry.hints] and [Hints] hold the short texts the UI can show.
 *
 * Member orientation, in one field: [Member.loadOnWideFace] is false for the usual edgewise bending, true for flatwise bending
 * (the flat use factor is then applied where the Supplement prints one) and is required to be true for decking (Table 4E values
 * apply to wide-face loading only). [Member.bendingDepthIn] is the depth in the bending plane for the Table 4D size factor
 * (defaults to the larger nominal dimension for edgewise bending and the smaller for wide-face bending). Cr (Cr = 1.15) is the
 * user's [Member.repetitive] input and applies to 2" to 4" thick lumber only (Tables 4A, 4B, 4C, 4F, 4G); it is already inside the
 * Table 4E (Fb)(Cr) column and does not apply to timbers.
 */
internal object Nds2024Catalog {

    enum class Table(val label: String) {
        T4A("Table 4A: dimension lumber, all species except Southern Pine"),
        T4B("Table 4B: Southern Pine dimension lumber"),
        T4C("Table 4C: MSR and MEL dimension lumber"),
        T4D("Table 4D: timbers, 5\" x 5\" and larger"),
        T4E("Table 4E: decking"),
        T4F("Table 4F: non-North American dimension lumber"),
        T4G("Table 4G: multi-species and country grademarked lumber")
    }

    /**
     * Extra inputs the picker must collect for an entry before it can be resolved. STAMPED_FT: Table 4C prints 1950f-1.9E,
     * 2250f-2.0E and 2500f-2.2E twice for the same agency (PLIB), differing only in Ft, so the Ft from the grade stamp is needed.
     */
    enum class Input { AGENCY, SURFACING, GERMANY_ORIGIN, MSR_SPECIES, STAMPED_FT }

    data class Entry(
        val id: String,
        val table: Table,
        /** The printed species block, designation or stamping label. */
        val name: String,
        /** Table 4G: the printed mix of species and countries; Table 4C: MSR or MEL. */
        val description: String?,
        /** Printed grades (for Table 4C, the designation itself). */
        val grades: List<String>,
        /** Printed grading rules agencies (union over the entry's rows). */
        val agencies: List<String>,
        val inputs: Set<Input>,
        val hints: List<String>
    )

    object Hints {
        const val REPETITIVE = "Repetitive member (Cr = 1.15): use only for 2\" to 4\" thick members that are in contact or spaced at most 24\" on center, at least 3 in number, and joined by floor, roof or other load distributing elements (NDS 4.3.9)."
        const val WET_SERVICE = "Wet service applies when the moisture content will exceed 19% for an extended period (wet service factors CM)."
        const val FLATWISE = "Flatwise bending (load on the wide face) applies the printed flat use factor where the Supplement prints one."
        const val DRY_DRESSED = "2\" to 4\" thick lumber uses the dry dressed sizes (Table 1A) whatever the moisture content at manufacture or use."
        const val GREEN_DRESSED = "Timbers 5\" and thicker use the net green dressed sizes in capacity computations (NDS 4.1.5.3)."
        const val OPTIONAL_SP_CF = "Southern Pine 4\" thick, 8\" to 12\" wide: Fb may be multiplied by CF = 1.1 (optional, off by default)."
        const val SP_WIDER_THAN_12 = "Southern Pine wider than 12\": the 12\" wide values times CF = 0.9 on Fb, Ft and Fc."
        const val NOMINAL_WIDTHS = "Only the nominal widths the tables print are available (2, 3, 4, 5, 6, 8, 10, 12, 14 and wider even widths)."
        const val GERMANY = "Scots Pine from Germany does not include Baden-Wurttemburg and Saarland: confirm the origin."
        const val DECKING_FACE = "Decking bending values apply to loads on the wide face only; Ft, Fv and Fc parallel are not printed for decking."
        const val DECKING_CR = "The (Fb)(Cr) column already includes the repetitive member factor; do not apply Cr again."
        const val DECKING_DASH = "A dash in the table (single member Fb, Fc-perp for some species) is not filled: that check is blocked."
        const val COMBINED = "Combining species uses the lowest value of each property (see the combined-species rule)."
        const val MSR_STAMP = "MSR/MEL: a stamped E or Ft replaces the table value (footnote 3); the Emin for a changed E must come from the grade stamp."
        const val MSR_TWICE = "This designation is printed twice for the same agency with different Ft: enter the Ft from the grade stamp."
        const val MSR_SPECIES = "Choose the footnote 2 species and agency from the grade stamp; they give G, Fv and Fc-perp (by E)."
        const val SP_DECKING = "Southern Pine decking is printed surfaced dry and surfaced green; in wet service surfaced dry uses the surfaced green values (2\" thick blocks)."
        const val TIMBER_CLASS = "Beams and Stringers vs Posts and Timbers follows from the nominal sizes (NDS 4.1.3.3 / 4.1.3.4); Southern Pine, Mixed Southern Pine and Baldcypress are printed as 5x5 and larger."
        const val TIMBER_FLAT = "Flat use factors for timbers exist for Beams and Stringers graded Select Structural, No.1 and No.2 only; Dense grades and the 5x5-and-larger rows are blocked."
        const val TWO_BY_FOUR = "Douglas Fir/European Larch values apply to nominal 2x4 lumber only and take no size factor."
        const val SPRUCE_PINE = "Spruce Pine is derived from Mixed Southern Pine (rounded as printed); no specific gravity is printed, so checks that need G are blocked."
        const val COMBINED_GRADE = "Printed as one grade, No. 1/ No. 2."
        const val SP_NO_DENSE_STRUCTURAL = "Dense Structural 86 / 72 / 65 have no 2024 Table 4B row."
    }

    data class Member(
        val nominalThicknessIn: Double,
        val nominalWidthIn: Double,
        val loadOnWideFace: Boolean = false,
        val repetitive: Boolean = false,
        val bendingDepthIn: Double? = null
    )

    data class Options(
        val agency: String? = null,
        val surfacing: Nds2024Decking.Surfacing? = null,
        val originOutsideExcludedGermanStates: Boolean = false,
        /** Table 4C footnote 2 species, for example "Hem-Fir" (see [msrSpeciesChoices]). */
        val msrSpecies: String? = null,
        val stampedE: Int? = null,
        val stampedEmin: Int? = null,
        val stampedFt: Int? = null,
        val southernPine18EStampedG055: Boolean = false,
        val applyOptionalSouthernPineSizeFactor: Boolean = false
    )

    /** Reference values in psi as printed (null where the table prints none) and the factors to multiply them by. */
    data class Resolved(
        val entryId: String,
        val table: Table,
        val species: String,
        val gradeUsed: String,
        val fb: Double?, val ft: Double?, val fv: Double?, val fcPerp: Double?, val fc: Double?,
        val e: Double, val eMin: Double,
        val specificGravity: Double?,
        val cfFb: Double, val cfFt: Double, val cfFc: Double,
        /** Flat use factor on Fb. */
        val cfuFb: Double,
        /** Flat use factor on E and Emin (Table 4D Beams and Stringers only). */
        val cfuEAndEMin: Double,
        val crFb: Double,
        val wetService: WetServiceFactors,
        val notes: List<String>
    )

    // ---- Entries ---------------------------------------------------------------------------------------------------

    private fun <T> List<T>.distinctKeepOrder() = LinkedHashSet(this).toList()

    private fun norm(s: String) = s.filter { !it.isWhitespace() }.lowercase()

    val entries: List<Entry> by lazy { build() }

    fun entry(id: String): Entry? = entries.firstOrNull { it.id == id }

    fun entries(table: Table): List<Entry> = entries.filter { it.table == table }

    /** The footnote 2 species a Table 4C choice can be paired with. */
    val msrSpeciesChoices: List<String> by lazy { Nds2024Table4C.speciesRows.map { it.species }.distinctKeepOrder() }

    private fun build(): List<Entry> {
        val out = mutableListOf<Entry>()

        // 4A
        for (species in Nds2024Table4A.rows.map { it.species }.distinctKeepOrder()) {
            val rows = Nds2024Table4A.rows.filter { it.species == species }
            val hints = mutableListOf(Hints.DRY_DRESSED, Hints.REPETITIVE, Hints.FLATWISE, Hints.WET_SERVICE, Hints.NOMINAL_WIDTHS)
            if (rows.any { it.grade == "No. 1/ No. 2" }) hints += Hints.COMBINED_GRADE
            out += Entry("4A|$species", Table.T4A, species, null, rows.map { it.grade }.distinctKeepOrder(),
                rows.flatMap { it.gradingRulesAgencies }.distinctKeepOrder(), emptySet(), hints)
        }

        // 4B (Southern Pine, Mixed Southern Pine) and Spruce Pine derived from Mixed Southern Pine
        val bHints = listOf(Hints.DRY_DRESSED, Hints.REPETITIVE, Hints.FLATWISE, Hints.WET_SERVICE, Hints.OPTIONAL_SP_CF, Hints.SP_WIDER_THAN_12, Hints.NOMINAL_WIDTHS)
        for (species in listOf("SOUTHERN PINE", "MIXED SOUTHERN PINE")) {
            val rows = Nds2024Table4B.rows.filter { it.species == species }
            val extra = if (species == "SOUTHERN PINE") listOf(Hints.SP_NO_DENSE_STRUCTURAL) else emptyList()
            out += Entry("4B|$species", Table.T4B, species, null, rows.map { it.grade }.distinctKeepOrder(), listOf("SPIB"), emptySet(), bHints + extra)
        }
        out += Entry("4B|SPRUCE PINE", Table.T4B, "SPRUCE PINE", "Derived from Mixed Southern Pine (Table 4B footnote 3)",
            Nds2024Table4B.rows.filter { it.species == "MIXED SOUTHERN PINE" }.map { it.grade }.distinctKeepOrder(), listOf("SPIB"), emptySet(),
            bHints + Hints.SPRUCE_PINE)

        // 4C
        for (designation in Nds2024Table4C.rows.map { it.designation }.distinctKeepOrder()) {
            val rows = Nds2024Table4C.rows.filter { it.designation == designation }
            val inputs = mutableSetOf(Input.AGENCY, Input.MSR_SPECIES)
            val hints = mutableListOf(Hints.MSR_SPECIES, Hints.MSR_STAMP, Hints.DRY_DRESSED, Hints.REPETITIVE, Hints.FLATWISE, Hints.WET_SERVICE)
            if (rows.flatMap { it.gradingRulesAgencies }.let { a -> a.size != a.toSet().size }) { inputs += Input.STAMPED_FT; hints += Hints.MSR_TWICE }
            out += Entry("4C|$designation", Table.T4C, designation, rows[0].system.name, listOf(designation),
                rows.flatMap { it.gradingRulesAgencies }.distinctKeepOrder(), inputs, hints)
        }

        // 4D
        for (species in Nds2024Table4D.rows.map { it.species }.distinctKeepOrder()) {
            val rows = Nds2024Table4D.rows.filter { it.species == species }
            val agencySets = rows.map { it.gradingRulesAgencies.toSet() }.distinct()
            val needsAgency = rows.groupBy { it.grade to it.sizeClassification }.any { (_, g) -> g.size > 1 }
            val hints = mutableListOf(Hints.GREEN_DRESSED, Hints.TIMBER_CLASS, Hints.TIMBER_FLAT, Hints.WET_SERVICE)
            if (rows.any { it.wetServiceValues }) hints += "Printed as wet service values: no further wet service factor is applied."
            out += Entry("4D|$species", Table.T4D, species, null, rows.map { it.grade }.distinctKeepOrder(),
                rows.flatMap { it.gradingRulesAgencies }.distinctKeepOrder(), if (needsAgency || agencySets.size > 1 && needsAgency) setOf(Input.AGENCY) else emptySet(), hints)
        }

        // 4E
        for (species in Nds2024Table4E.rows.map { it.species }.distinctKeepOrder()) {
            val rows = Nds2024Table4E.rows.filter { it.species == species }
            val needsAgency = rows.groupBy { Triple(it.grade, it.surfacing, it.gradingRulesAgencies.toSet()) }.keys
                .groupBy { it.first to it.second }.any { it.value.size > 1 }
            val inputs = mutableSetOf<Input>()
            if (needsAgency) inputs += Input.AGENCY
            val hints = mutableListOf(Hints.DECKING_FACE, Hints.DECKING_CR, Hints.DECKING_DASH, Hints.WET_SERVICE)
            if (norm(species) == "southernpine") { inputs += Input.SURFACING; hints += Hints.SP_DECKING }
            out += Entry("4E|$species", Table.T4E, species, null, rows.map { it.grade }.distinctKeepOrder(),
                rows.flatMap { it.gradingRulesAgencies }.distinctKeepOrder(), inputs, hints)
        }

        // 4F
        for (species in Nds2024Table4F.rows.map { it.species }.distinctKeepOrder()) {
            val rows = Nds2024Table4F.rows.filter { it.species == species }
            val inputs = mutableSetOf<Input>()
            val hints = mutableListOf(Hints.DRY_DRESSED, Hints.REPETITIVE, Hints.FLATWISE, Hints.WET_SERVICE, Hints.NOMINAL_WIDTHS)
            if (rows.any { 4 in it.footnotes }) { inputs += Input.GERMANY_ORIGIN; hints += Hints.GERMANY }
            if (rows.any { 2 in it.footnotes }) hints += Hints.TWO_BY_FOUR
            out += Entry("4F|$species", Table.T4F, species, null, rows.map { it.grade }.distinctKeepOrder(),
                rows.flatMap { it.gradingRulesAgencies }.distinctKeepOrder(), inputs, hints)
        }

        // 4G
        for (g in Nds2024Table4G.groups) for (s in g.stampings) {
            val inputs = mutableSetOf<Input>()
            val hints = mutableListOf(Hints.DRY_DRESSED, Hints.REPETITIVE, Hints.FLATWISE, Hints.WET_SERVICE, Hints.NOMINAL_WIDTHS, Hints.COMBINED)
            if (5 in g.footnotes) { inputs += Input.GERMANY_ORIGIN; hints += Hints.GERMANY }
            out += Entry("4G|${s.label}", Table.T4G, s.label, s.description, g.rows.map { it.grade }.distinctKeepOrder(), s.gradingRulesAgencies, inputs, hints)
        }
        return out
    }

    // ---- Resolution ------------------------------------------------------------------------------------------------

    fun resolve(entryId: String, grade: String, member: Member, wetService: Boolean, options: Options = Options()): Resolved {
        val entry = entry(entryId) ?: blocked("Unknown catalog entry \"$entryId\".")
        if (entry.grades.none { norm(it) == norm(grade) } && !(entry.table == Table.T4B && norm(grade) in setOf("no.3", "stud")) &&
            !(entry.table == Table.T4A && norm(grade) in setOf("no.1", "no.2") && entry.grades.any { it == "No. 1/ No. 2" })) {
            blocked("${entry.name} has no grade \"$grade\"; offered: ${entry.grades}.")
        }
        return when (entry.table) {
            Table.T4A, Table.T4B -> lumber(entry, grade, member, wetService, options)
            Table.T4C -> msr(entry, member, wetService, options)
            Table.T4D -> timber(entry, grade, member, wetService, options)
            Table.T4E -> decking(entry, grade, member, wetService, options)
            Table.T4F -> nonNorthAmerican(entry, grade, member, wetService, options)
            Table.T4G -> multiSpecies(entry, grade, member, wetService, options)
        }
    }

    private fun lumber(e: Entry, grade: String, m: Member, wet: Boolean, o: Options): Resolved {
        val x = Nds2024DimensionLumber.resolve(
            Nds2024DimensionLumber.Selection(e.name, grade, o.agency),
            Nds2024DimensionLumber.Member(m.nominalThicknessIn, m.nominalWidthIn, m.loadOnWideFace, m.repetitive, o.applyOptionalSouthernPineSizeFactor), wet
        )
        return Resolved(e.id, e.table, x.species, x.gradeUsed, x.fb, x.ft, x.fv, x.fcPerp, x.fc, x.e, x.eMin, x.specificGravity,
            x.cfFb, x.cfFt, x.cfFc, x.cfuFb, 1.0, x.crFb, x.wetService, x.notes)
    }

    private fun msr(e: Entry, m: Member, wet: Boolean, o: Options): Resolved {
        if (m.nominalThicknessIn > 2.0) blocked("Table 4C MSR/MEL lumber is 2\" and less in thickness, not ${m.nominalThicknessIn}\".")
        val agency = o.agency ?: blocked("Table 4C: give the grading rules agency from the grade stamp (${e.agencies}).")
        val species = o.msrSpecies ?: blocked("Table 4C: give the footnote 2 species (G, Fv and Fc-perp depend on it).")
        val d = Nds2024MsrMel.design(Nds2024MsrMel.Input(e.name, agency, species, o.stampedE, o.stampedEmin, o.stampedFt, o.southernPine18EStampedG055))
        val cfu = if (m.loadOnWideFace) Nds2024MsrMel.flatUseCfu(m.nominalThicknessIn, m.nominalWidthIn) else 1.0
        val w = if (wet) Nds2024MsrMel.wetService(d.fb, d.fc).let { WetServiceFactors(it.fb, it.ft, it.fv, it.fcPerp, it.fc, it.e, it.eMin) }
        else Nds2024DimensionLumberFactors.noWetService
        return Resolved(e.id, e.table, species, e.name, d.fb, d.ft, d.fv, d.fcPerp, d.fc, d.e, d.eMin, d.specificGravity,
            1.0, 1.0, 1.0, cfu, 1.0, Nds2024MsrMel.repetitiveMemberCr(m.nominalThicknessIn, m.repetitive), w, listOf("No size factor is printed for Table 4C."))
    }

    private fun timber(e: Entry, grade: String, m: Member, wet: Boolean, o: Options): Resolved {
        val dimClass = Nds2024Timbers.classify(m.nominalThicknessIn, m.nominalWidthIn)
        val sizeClass = Nds2024Timbers.sizeClassFor(e.name, m.nominalThicknessIn, m.nominalWidthIn)
        val sel = Nds2024Timbers.Selection(e.name, grade, sizeClass, o.agency)
        val row = Nds2024Timbers.row(sel)
        val d = Nds2024Timbers.design(sel)
        val big = Math.max(m.nominalThicknessIn, m.nominalWidthIn)
        val small = Math.min(m.nominalThicknessIn, m.nominalWidthIn)
        val depth = m.bendingDepthIn ?: if (m.loadOnWideFace) small else big
        val cf = Nds2024Timbers.sizeFactorFb(depth)
        val notes = mutableListOf<String>()
        var cfuFb = 1.0
        var cfuE = 1.0
        if (m.loadOnWideFace && dimClass == Nds2024Timbers.SizeClass.BEAMS_AND_STRINGERS) {
            val f = Nds2024Timbers.flatUse(sel)
            cfuFb = f.fb; cfuE = f.eAndEMin
        }
        if (m.repetitive) notes += "Cr does not apply to timbers."
        val w = Nds2024Timbers.wetService(sel).let { WetServiceFactors(it.fb, it.ft, it.fv, it.fcPerp, it.fc, it.e, it.eMin) }
        return Resolved(e.id, e.table, row.species, row.grade, d.fb, d.ft, d.fv, d.fcPerp, d.fc, d.e, d.eMin, d.specificGravity,
            cf, 1.0, 1.0, cfuFb, cfuE, 1.0, if (wet) w else Nds2024DimensionLumberFactors.noWetService, notes)
    }

    private fun decking(e: Entry, grade: String, m: Member, wet: Boolean, o: Options): Resolved {
        val x = Nds2024Decking.resolve(
            Nds2024Decking.Selection(e.name, grade, o.agency, o.surfacing),
            Nds2024Decking.Member(m.nominalThicknessIn, m.nominalWidthIn, m.loadOnWideFace, m.repetitive), wet
        )
        val w = x.wetService
        val notes = mutableListOf("Cr is already inside the (Fb)(Cr) column; no Cfu applies to decking.")
        if (x.usedSurfacedGreenForWetService) notes += "Surfaced dry Southern Pine in wet service: surfaced green values used."
        return Resolved(e.id, e.table, x.row.species, x.row.grade, x.fb, null, null, x.fcPerp, null, x.e, x.eMin, x.specificGravity,
            x.sizeFactorFb, 1.0, 1.0, 1.0, 1.0, 1.0, WetServiceFactors(w.fb, 1.0, 1.0, w.fcPerp, 1.0, w.e, w.eMin), notes)
    }

    private fun nonNorthAmerican(e: Entry, grade: String, m: Member, wet: Boolean, o: Options): Resolved {
        val x = Nds2024NonNorthAmerican.resolve(
            Nds2024NonNorthAmerican.Selection(e.name, grade, o.originOutsideExcludedGermanStates),
            Nds2024NonNorthAmerican.Member(m.nominalThicknessIn, m.nominalWidthIn, m.loadOnWideFace, m.repetitive), wet
        )
        val w = x.wetService
        val notes = if (x.studUsedNo3) listOf("Stud 8\" and wider: No. 3 grade values and size factors used.") else emptyList()
        return Resolved(e.id, e.table, x.row.species, x.row.grade, x.fb, x.ft, x.fv, x.fcPerp, x.fc, x.e, x.eMin, x.specificGravity,
            x.cfFb, x.cfFt, x.cfFc, x.cfuFb, 1.0, x.crFb, WetServiceFactors(w.fb, w.ft, w.fv, w.fcPerp, w.fc, w.e, w.eMin), notes)
    }

    private fun multiSpecies(e: Entry, grade: String, m: Member, wet: Boolean, o: Options): Resolved {
        val x = Nds2024MultiSpecies.resolve(
            Nds2024MultiSpecies.Selection(e.name, grade, o.agency, o.originOutsideExcludedGermanStates),
            Nds2024MultiSpecies.Member(m.nominalThicknessIn, m.nominalWidthIn, m.loadOnWideFace, m.repetitive), wet
        )
        val w = x.wetService
        val notes = if (x.studUsedNo3) listOf("Stud 8\" and wider: No. 3 grade values and size factors used.") else emptyList()
        return Resolved(e.id, e.table, x.stamping.label, x.row.grade, x.fb, x.ft, x.fv, x.fcPerp, x.fc, x.e, x.eMin, x.specificGravity,
            x.cfFb, x.cfFt, x.cfFc, x.cfuFb, 1.0, x.crFb, WetServiceFactors(w.fb, w.ft, w.fv, w.fcPerp, w.fc, w.e, w.eMin), notes)
    }

    private fun blocked(reason: String): Nothing = throw CodeDataBlockedException(reason)
}
