package com.lz.solver.material

/**
 * NDS 2024 Supplement structural glued laminated timber, Tables 5A (stress classes), 5A Expanded (combinations), 5B (softwood,
 * axial and parallel-to-wide-face bending, 2 and 3 laminations), 5C (hardwood bending) and 5D (hardwood axial, 2 and 3
 * laminations): selection, the printed adjustment-factor pages (volume factor CV, flat use Cfu, wet service CM) and the
 * footnote-driven adjustments, on top of the data objects [Nds2024Table5A] to [Nds2024Table5D]. Solver-side only: it is not
 * yet reachable from the material model. Anything the printed pages do not settle throws [CodeDataBlockedException] with the
 * reason; nothing is filled from another edition.
 *
 * Entries: one per printed row; ids "5A|<stress class>", "5AX|<symbol> <outer>/<core>", "5B|<symbol>", "5C|<symbol>",
 * "5D|<symbol>". [Entry.inputs] lists the extra choices the picker must collect.
 *
 * Table choice by member: Tables 5A, 5A Expanded and 5C are for bending members of 4 or more laminations loaded perpendicular
 * to the wide faces ([Use.BENDING_PERPENDICULAR_TO_WIDE_FACES]); Tables 5B and 5D are for axial members, for bending parallel
 * to the wide faces and for 2 and 3 lamination members. A mismatch blocks with the table to use instead.
 *
 * Adjustment factors, as printed on the "Adjustment Factors" pages (identical on all four, except the exponent):
 *  - CV = (21/L)^(1/x) (12/d)^(1/x) (5.125/b)^(1/x) <= 1.0 on Fbx, x = 20 for Southern Pine and 10 otherwise (always 10 for
 *    hardwood Tables 5C and 5D); b is the width of the widest piece, "Thus b <= 10.75 in.", and the cap is applied. CV does not
 *    apply with the beam stability factor CL: the lesser applies (the capacity code takes the lesser).
 *  - Cfu on Fby: 1.01 (10-3/4" or 10-1/2"), 1.04 (8-3/4" or 8-1/2"), 1.07 (6-3/4"), 1.10 (5-1/8" or 5"), 1.16 (3-1/8" or 3"),
 *    1.19 (2-1/2"), for a member dimension parallel to the wide faces under 12"; 1.0 for 12" and over. A dimension under 12"
 *    that is not printed gives no Cfu (null), never an interpolated one.
 *  - CM (moisture content 16% or more): Fb 0.8, Ft 0.8, Fv 0.875, Fc-perp 0.53, Fc 0.73, E and Emin 0.833.
 *
 * Footnote-driven adjustments, all explicit options (a footnote that needs a choice blocks until it is made):
 *  - Cvr = 0.72 on Fvx and Fvy for the NDS 5.3.10 conditions (non-prismatic members, impact or repetitive cyclic loading,
 *    notches, connections): [Options.cvrCondition].
 *  - Multiple piece laminations that are not edge bonded: 0.4 (5, 7 or 9 laminations) or 0.5 (other members), cumulative with
 *    Cvr: [Options.layup]. Tables 5B and 5D print it for Fvy only; Tables 5A and 5C say "the reference design value" and it is
 *    applied here to Fvx and Fvy (flagged assumption).
 *  - 2 laminations 0.84 and 3 laminations 0.95 on Fvy, and 0.88 on Fbx above 15" deep (Tables 5B and 5D).
 *  - Southern Pine wane (rows marked for it): Fvx 0.67 for wane on both sides and 0.83 for one side, cumulative with Cvr:
 *    [Options.wane] is required for those rows when the lumber is Southern Pine.
 *  - Southern Pine shear increase to Fvx 300 and Fvy 260 (basic-table footnote 3, rows marked for it): opt-in
 *    [Options.southernPineShearIncrease]. Southern Pine fastener specific gravity 0.55 (footnote 10): opt-in
 *    [Options.southernPineFastenerG055].
 *  - 28F and 30F with more than 15 laminations: Ex true 2.1, Ex 2.0, Ex min 1.06 (basic footnote 9), or Ex 2.0 and Ex min
 *    1.06 (expanded footnote 7, which gives no Ex true: the printed Ex true is kept, flagged).
 *  - Table 5B combination 22 (SW): [Options.swSpecies] must say which species are used; E (and Ex true, flagged) is reduced by
 *    100,000 psi and Emin by 52,800 psi for Western Cedars, Western Cedars (North), Western Woods or Redwood (open grain), and
 *    Fvx and Fvy by 10 psi for Coast Sitka Spruce, Coast Species, Western White Pine or Eastern White Pine, before any other
 *    adjustment.
 *  - Balanced layup (basic table footnote 1): Fbx- equals Fbx+ ([Options.balancedLayup], basic stress classes only).
 *  - NOT applied: the Fbx- increase to 1,850 psi (Douglas Fir) / 1,950 psi (Southern Pine) "for specific combinations" (the
 *    combinations are not known), per the standing decision. 26F, 28F and 30F availability is a hint only. 30F members wider
 *    than 6" nominal are blocked unless [Options.manufacturerQualifiedWiderThan6In] (6" nominal is taken as 5-1/8", flagged).
 *
 * Other flagged items: the single E (and Emin) of Tables 5B and 5D is returned for both axes; Ex min for 28F and 30F Southern Pine
 * is printed 1.09 in the basic table and 1.11 in the expanded table, and the standing decision is to use 1.09 for both (the
 * expanded 28F/30F combinations are lowered from 1.11 to 1.09, with a note); the 20F-E7 HF/HF Ex true 1.8 against Ex 1.6
 * irregularity is kept as printed.
 */
internal object Nds2024Glulam {

    enum class Table(val label: String) {
        T5A("Table 5A: softwood stress classes (bending, 4 or more laminations)"),
        T5A_EXPANDED("Table 5A Expanded: softwood combinations (bending, 4 or more laminations)"),
        T5B("Table 5B: softwood (axial, parallel to wide faces, 2 and 3 laminations)"),
        T5C("Table 5C: hardwood (bending, 4 or more laminations)"),
        T5D("Table 5D: hardwood (axial, parallel to wide faces, 2 and 3 laminations)")
    }

    enum class Input {
        /** Whether the lumber is Southern Pine (decides CV's exponent and the Southern Pine footnotes): basic stress classes without the SP suffix. */
        SOUTHERN_PINE,
        /** The wane allowance (Southern Pine rows marked for wane). */
        WANE,
        /** Table 5B combination 22: which SW species are used. */
        SW_SPECIES
    }

    /** Optional choices an entry offers (what the picker can show as switches); required choices are in [Entry.inputs]. */
    enum class Option {
        /** Fbx- equal to Fbx+ ([Options.balancedLayup]): the basic Table 5A stress classes. */
        BALANCED_LAYUP,
        /** Southern Pine Fvx 300 and Fvy 260 ([Options.southernPineShearIncrease]): the marked basic stress classes. */
        SOUTHERN_PINE_SHEAR_INCREASE,
        /** Southern Pine fastener specific gravity 0.55 ([Options.southernPineFastenerG055]): the marked basic stress classes. */
        SOUTHERN_PINE_FASTENER_G055,
        /** 30F wider than 6" nominal ([Options.manufacturerQualifiedWiderThan6In]): needed above 5-1/8" wide, otherwise the entry blocks. */
        MANUFACTURER_QUALIFIED_WIDER_THAN_6_IN
    }

    data class Entry(
        val id: String,
        val table: Table,
        val name: String,
        val description: String?,
        val softwood: Boolean,
        /** True for rows that are Southern Pine by their printed name or species codes; null where the user must say. */
        val southernPine: Boolean?,
        val inputs: Set<Input>,
        val hints: List<String>,
        val options: Set<Option> = emptySet()
    )

    object Hints {
        const val TABLE_CHOICE = "Tables 5A and 5C: bending members of 4 or more laminations, loaded perpendicular to the wide faces. Tables 5B and 5D: axial members, bending parallel to the wide faces, and 2 or 3 laminations."
        const val CV = "Volume factor CV applies to Fbx and does not apply with the beam stability factor: the lesser applies. b is the width of the widest piece and is capped at 10.75\"."
        const val CVR = "Shear reduction factor Cvr = 0.72 applies to Fvx and Fvy for non-prismatic members, impact or repetitive cyclic loading, notches and connections (NDS 5.3.10)."
        const val MULTI_PIECE = "Laminations of multiple pieces across the width that are not edge bonded: 0.4 (5, 7 or 9 laminations) or 0.5 (other), cumulative with Cvr."
        const val FBX_NEG_INCREASE = "Fbx- may be increased to 1,850 psi (Douglas Fir) or 1,950 psi (Southern Pine) for specific combinations: not applied."
        const val BALANCED = "Balanced layup: Fbx- equals Fbx+ (the designer must specify it)."
        const val SP_SHEAR = "Southern Pine: Fvx and Fvy may be increased to 300 and 260 psi (opt-in)."
        const val SP_FASTENER = "Southern Pine: specific gravity for fastener design may be increased to 0.55 (opt-in)."
        const val WANE = "Southern Pine combination that may contain wane: Fvx x 0.67 (wane both sides) or x 0.83 (one side)."
        const val AVAILABILITY = "26F, 28F and 30F beams are not produced by all manufacturers: availability may be limited."
        const val THIRTY_F_WIDTH = "30F is limited to 6\" nominal width unless the manufacturer has qualified wider widths by full-scale tests."
        const val OVER_15_LAMINATIONS = "28F and 30F with more than 15 laminations use the higher Ex values."
        const val SW22 = "Combination 22 (SW): say which western species are used; some reduce E, Emin or shear."
        const val FIFTEEN_IN = "Fbx is printed for members to 15\" deep; deeper members take 0.88."
        const val TWO_THREE_LAMS = "2 laminations: Fvy x 0.84; 3 laminations: Fvy x 0.95."
        const val WET = "Wet service factors apply when the moisture content will be 16% or greater."
        const val FLAT_USE = "Flat use factor Cfu applies to Fby when the member dimension parallel to the wide faces is under 12\"; only the printed dimensions are available."
        const val HARDWOOD_G = "Hardwood fastener specific gravity is for the group of species permitted; the actual species' value may be used when known."
    }

    enum class Use { BENDING_PERPENDICULAR_TO_WIDE_FACES, AXIAL_OR_PARALLEL_TO_WIDE_FACES }

    enum class Layup { SINGLE_PIECE_OR_EDGE_BONDED, MULTI_PIECE_NOT_EDGE_BONDED }

    enum class Wane { NONE, ONE_SIDE, BOTH_SIDES }

    enum class SwSpecies {
        WESTERN_CEDARS, WESTERN_CEDARS_NORTH, WESTERN_WOODS, REDWOOD_OPEN_GRAIN,
        COAST_SITKA_SPRUCE, COAST_SPECIES, WESTERN_WHITE_PINE, EASTERN_WHITE_PINE
    }

    data class Member(
        /** Width of the member; for multiple piece width, the width of the widest piece (b). */
        val widthIn: Double,
        val depthIn: Double,
        val laminations: Int,
        val use: Use,
        /** Length between points of zero moment, ft; needed for CV only. */
        val spanFt: Double? = null
    )

    data class Options(
        val wetService: Boolean = false,
        val cvrCondition: Boolean = false,
        val layup: Layup = Layup.SINGLE_PIECE_OR_EDGE_BONDED,
        val wane: Wane? = null,
        val balancedLayup: Boolean = false,
        val southernPine: Boolean? = null,
        val southernPineShearIncrease: Boolean = false,
        val southernPineFastenerG055: Boolean = false,
        val swSpecies: Set<SwSpecies>? = null,
        val manufacturerQualifiedWiderThan6In: Boolean = false
    )

    data class WetServiceFactors(val fb: Double, val ft: Double, val fv: Double, val fcPerp: Double, val fc: Double, val eAndEMin: Double)

    /** Reference values in psi (moduli in psi) after the substitutions above, and the factors to multiply them by. */
    data class Resolved(
        val entryId: String,
        val table: Table,
        val name: String,
        val fbxPos: Double, val fbxNeg: Double, val fby: Double, val ft: Double, val fc: Double,
        val fvx: Double, val fvy: Double,
        val fcPerpXTensionFace: Double, val fcPerpXCompressionFace: Double, val fcPerpY: Double,
        val exTrue: Double?, val ex: Double, val exMin: Double, val eyTrue: Double?, val ey: Double, val eyMin: Double,
        val gTopBottomFace: Double, val gSideFace: Double,
        /** 20 for Southern Pine, else 10. */
        val cvExponent: Int,
        /** b used in CV, capped at 10.75". */
        val bForVolumeFactorIn: Double,
        /** CV, when the span was given for a bending-perpendicular member; null otherwise. */
        val volumeFactor: Double?,
        /** Null when the width is under 12" and not a printed dimension. */
        val cfuFby: Double?,
        /** 0.88 above 15" deep (Tables 5B and 5D), else 1.0. */
        val fbxDepthFactor: Double,
        /** Cvr, multi-piece and wane factors on Fvx. */
        val fvxFactor: Double,
        /** Cvr, multi-piece and 2/3 lamination factors on Fvy. */
        val fvyFactor: Double,
        val wetService: WetServiceFactors,
        val notes: List<String>
    )

    // ---- pure factor functions --------------------------------------------------------------------------------------

    /** CV = (21/L)^(1/x) (12/d)^(1/x) (5.125/b)^(1/x) <= 1.0 with b capped at 10.75". */
    fun volumeFactor(exponent: Int, spanFt: Double, depthIn: Double, widthIn: Double): Double {
        require(exponent == 10 || exponent == 20) { "x is 10 or 20" }
        require(spanFt > 0.0 && depthIn > 0.0 && widthIn > 0.0) { "L, d and b must be positive" }
        val b = Math.min(widthIn, 10.75)
        val cv = Math.pow((21.0 / spanFt) * (12.0 / depthIn) * (5.125 / b), 1.0 / exponent)
        return Math.min(cv, 1.0)
    }

    /** Flat use factor for the member dimension parallel to the wide faces; null for an unprinted dimension under 12". */
    fun flatUseFactor(dimensionIn: Double): Double? = when {
        dimensionIn >= 12.0 -> 1.0
        dimensionIn == 10.75 || dimensionIn == 10.5 -> 1.01
        dimensionIn == 8.75 || dimensionIn == 8.5 -> 1.04
        dimensionIn == 6.75 -> 1.07
        dimensionIn == 5.125 || dimensionIn == 5.0 -> 1.10
        dimensionIn == 3.125 || dimensionIn == 3.0 -> 1.16
        dimensionIn == 2.5 -> 1.19
        else -> null
    }

    private val wet = WetServiceFactors(fb = 0.8, ft = 0.8, fv = 0.875, fcPerp = 0.53, fc = 0.73, eAndEMin = 0.833)
    private val noWet = WetServiceFactors(1.0, 1.0, 1.0, 1.0, 1.0, 1.0)

    // ---- entries ----------------------------------------------------------------------------------------------------

    private fun has(markers: List<Nds2024Table5A.Marker>, column: String, n: Int) = markers.any { it.column == column && n in it.footnotes }

    private fun has5B(markers: List<Nds2024Table5B.Marker>, column: String, n: Int) = markers.any { it.column == column && n in it.footnotes }

    private fun combinationName(c: Nds2024Table5A.Combination) = "${c.symbol} ${c.outer}/${c.core}"

    val entries: List<Entry> by lazy {
        val out = mutableListOf<Entry>()
        for (c in Nds2024Table5A.stressClasses) {
            val inputs = mutableSetOf<Input>()
            val hints = mutableListOf(Hints.TABLE_CHOICE, Hints.CV, Hints.CVR, Hints.MULTI_PIECE, Hints.BALANCED, Hints.FLAT_USE, Hints.WET)
            if (!c.southernPineSuffix) inputs += Input.SOUTHERN_PINE
            if (has(c.markers, "fvx", 6)) { inputs += Input.WANE; hints += Hints.WANE }
            if (has(c.markers, "fbxNeg", 2)) hints += Hints.FBX_NEG_INCREASE
            if (has(c.markers, "fvx", 3)) hints += Hints.SP_SHEAR
            if (has(c.markers, "g", 10)) hints += Hints.SP_FASTENER
            if (has(c.markers, "label", 7)) hints += Hints.AVAILABILITY
            if (has(c.markers, "label", 8)) hints += Hints.THIRTY_F_WIDTH
            if (has(c.markers, "ex", 9)) hints += Hints.OVER_15_LAMINATIONS
            val options = mutableSetOf(Option.BALANCED_LAYUP)
            if (has(c.markers, "fvx", 3)) options += Option.SOUTHERN_PINE_SHEAR_INCREASE
            if (has(c.markers, "g", 10)) options += Option.SOUTHERN_PINE_FASTENER_G055
            if (has(c.markers, "label", 8)) options += Option.MANUFACTURER_QUALIFIED_WIDER_THAN_6_IN
            out += Entry("5A|${c.name}", Table.T5A, c.name, "Stress class", true, if (c.southernPineSuffix) true else null, inputs, hints, options)
        }
        for (c in Nds2024Table5A.combinations) {
            val header = Nds2024Table5A.expandedStressClasses.first { it.name == c.printedUnder }
            val sp = c.outer == "SP" && c.core == "SP"
            val inputs = mutableSetOf<Input>()
            val hints = mutableListOf(Hints.TABLE_CHOICE, Hints.CV, Hints.CVR, Hints.MULTI_PIECE, Hints.FLAT_USE, Hints.WET)
            if (has(c.markers, "label", 4)) { inputs += Input.WANE; hints += Hints.WANE }
            if (has(header.markers, "fbxPos", 5) || has(header.markers, "label", 5)) hints += Hints.AVAILABILITY
            if (has(header.markers, "fbxPos", 6)) hints += Hints.THIRTY_F_WIDTH
            if (has(c.markers, "ex", 7)) hints += Hints.OVER_15_LAMINATIONS
            val options = if (has(header.markers, "fbxPos", 6)) setOf(Option.MANUFACTURER_QUALIFIED_WIDER_THAN_6_IN) else emptySet()
            out += Entry("5AX|${combinationName(c)}", Table.T5A_EXPANDED, combinationName(c), "Combination of stress class ${c.printedUnder}", true, sp, inputs, hints, options)
        }
        for (r in Nds2024Table5B.rows) {
            val inputs = mutableSetOf<Input>()
            val hints = mutableListOf(Hints.TABLE_CHOICE, Hints.CV, Hints.CVR, Hints.MULTI_PIECE, Hints.TWO_THREE_LAMS, Hints.FIFTEEN_IN, Hints.FLAT_USE, Hints.WET)
            if (has5B(r.markers, "label", 5)) { inputs += Input.SW_SPECIES; hints += Hints.SW22 }
            out += Entry("5B|${r.symbol}", Table.T5B, "${r.symbol} ${r.species} ${r.grade}", r.section, true, r.section.contains("Southern Pine"), inputs, hints)
        }
        for (r in Nds2024Table5C.rows) {
            out += Entry("5C|${r.symbol}", Table.T5C, r.symbol, r.section + (r.speciesCode?.let { " ($it)" } ?: ""), false, false, emptySet(),
                listOf(Hints.TABLE_CHOICE, Hints.CV, Hints.CVR, Hints.MULTI_PIECE, Hints.FLAT_USE, Hints.WET, Hints.HARDWOOD_G))
        }
        for (r in Nds2024Table5D.rows) {
            out += Entry("5D|${r.symbol}", Table.T5D, "${r.symbol} ${r.speciesGroup} ${r.grade}", r.section, false, false, emptySet(),
                listOf(Hints.TABLE_CHOICE, Hints.CV, Hints.CVR, Hints.MULTI_PIECE, Hints.TWO_THREE_LAMS, Hints.FIFTEEN_IN, Hints.FLAT_USE, Hints.WET, Hints.HARDWOOD_G))
        }
        out
    }

    fun entry(id: String): Entry? = entries.firstOrNull { it.id == id }

    fun entries(table: Table): List<Entry> = entries.filter { it.table == table }

    // ---- resolution -------------------------------------------------------------------------------------------------

    private class Base(
        val fbxPos: Double, val fbxNeg: Double, val fby: Double, val ft: Double, val fc: Double, val fvx: Double, val fvy: Double,
        val fcPerpXTension: Double, val fcPerpXCompression: Double, val fcPerpY: Double,
        val exTrue: Double?, val ex: Double, val exMin: Double, val eyTrue: Double?, val ey: Double, val eyMin: Double,
        val gTopBottom: Double, val gSide: Double
    )

    private fun m(x: Double) = x * 1_000_000.0

    fun resolve(entryId: String, member: Member, options: Options = Options()): Resolved {
        val entry = entry(entryId) ?: blocked("Unknown glulam entry \"$entryId\".")
        val n = member.laminations
        if (n < 2) blocked("Glued laminated timber needs at least 2 laminations.")
        if (member.widthIn <= 0.0 || member.depthIn <= 0.0) blocked("The member width and depth must be positive.")
        val bendingTable = entry.table == Table.T5A || entry.table == Table.T5A_EXPANDED || entry.table == Table.T5C
        if (bendingTable) {
            if (n < 4) blocked("${entry.table.label.substringBefore(':')} is for 4 or more laminations; use Table ${if (entry.softwood) "5B" else "5D"} for $n laminations.")
            if (member.use != Use.BENDING_PERPENDICULAR_TO_WIDE_FACES) {
                blocked("${entry.table.label.substringBefore(':')} is for bending loaded perpendicular to the wide faces; use Table ${if (entry.softwood) "5B" else "5D"} for axial members or loading parallel to the wide faces.")
            }
        } else if (member.use == Use.BENDING_PERPENDICULAR_TO_WIDE_FACES && n >= 4) {
            blocked("Table ${if (entry.softwood) "5A" else "5C"} applies to bending members of 4 or more laminations loaded perpendicular to the wide faces; ${entry.table.label.substringBefore(':')} is for axial members, parallel-to-wide-face bending and 2 or 3 laminations.")
        }

        val notes = mutableListOf<String>()
        var base: Base
        var southernPine: Boolean
        var fvxWaneMarked = false
        var thirtyFWidthLimit = false
        var moreThan15Basic = false
        var moreThan15Expanded = false
        var shearIncreasePrinted = false
        var fastenerPrinted = false
        var sw22 = false
        val twoThreeLamTable = entry.table == Table.T5B || entry.table == Table.T5D
        val multiPieceOnFvxToo = !twoThreeLamTable

        when (entry.table) {
            Table.T5A -> {
                val c = Nds2024Table5A.stressClasses.first { "5A|${it.name}" == entry.id }
                southernPine = if (c.southernPineSuffix) true else options.southernPine
                    ?: blocked("${c.name}: say whether the lumber is Southern Pine (it decides the volume factor exponent).")
                base = Base(c.fbxPos.toDouble(), c.fbxNeg.toDouble(), c.fby.toDouble(), c.ft.toDouble(), c.fc.toDouble(), c.fvx.toDouble(), c.fvy.toDouble(),
                    c.fcPerpX.toDouble(), c.fcPerpX.toDouble(), c.fcPerpY.toDouble(),
                    m(c.exTrue), m(c.ex), m(c.exMin), m(c.eyTrue), m(c.ey), m(c.eyMin), c.g, c.g)
                fvxWaneMarked = has(c.markers, "fvx", 6)
                thirtyFWidthLimit = has(c.markers, "label", 8)
                moreThan15Basic = has(c.markers, "ex", 9)
                shearIncreasePrinted = has(c.markers, "fvx", 3)
                fastenerPrinted = has(c.markers, "g", 10)
            }
            Table.T5A_EXPANDED -> {
                val c = Nds2024Table5A.combinations.first { "5AX|${combinationName(it)}" == entry.id }
                southernPine = entry.southernPine == true
                base = Base(c.fbxPos.toDouble(), c.fbxNeg.toDouble(), c.fby.toDouble(), c.ft.toDouble(), c.fc.toDouble(), c.fvx.toDouble(), c.fvy.toDouble(),
                    c.fcPerpXTensionFace.toDouble(), c.fcPerpXCompressionFace.toDouble(), c.fcPerpY.toDouble(),
                    m(c.exTrue), m(c.ex), m(c.exMin), m(c.eyTrue), m(c.ey), m(c.eyMin), c.gTopBottomFace, c.gSideFace)
                fvxWaneMarked = has(c.markers, "label", 4)
                // the availability and 30F width footnotes are printed on the stress class heading of the group
                val header = Nds2024Table5A.expandedStressClasses.first { it.name == c.printedUnder }
                thirtyFWidthLimit = has(header.markers, "fbxPos", 6)
                moreThan15Expanded = has(c.markers, "ex", 7)
            }
            Table.T5B -> {
                val r = Nds2024Table5B.rows.first { "5B|${it.symbol}" == entry.id }
                southernPine = r.section.contains("Southern Pine")
                val fby = when { n >= 4 -> r.fbyLam4Plus; n == 3 -> r.fbyLam3; else -> r.fbyLam2 }
                val fc = if (n >= 4) r.fcLam4Plus else r.fcLam2or3
                base = Base(r.fbxLam2To15InDeep.toDouble(), r.fbxLam2To15InDeep.toDouble(), fby.toDouble(), r.ft.toDouble(), fc.toDouble(), r.fvx.toDouble(), r.fvy.toDouble(),
                    r.fcPerp.toDouble(), r.fcPerp.toDouble(), r.fcPerp.toDouble(),
                    m(r.eTrue), m(r.e), m(r.eMin), m(r.eTrue), m(r.e), m(r.eMin), r.specificGravity, r.specificGravity)
                sw22 = has5B(r.markers, "label", 5)
                notes += "Table 5B prints one E and Emin; they are returned for both axes."
            }
            Table.T5C -> {
                val r = Nds2024Table5C.rows.first { "5C|${it.symbol}" == entry.id }
                southernPine = false
                base = Base(r.fbxPos.toDouble(), r.fbxNeg.toDouble(), r.fby.toDouble(), r.ft.toDouble(), r.fc.toDouble(), r.fvx.toDouble(), r.fvy.toDouble(),
                    r.fcx.toDouble(), r.fcx.toDouble(), r.fcy.toDouble(), null, m(r.ex), m(r.exMin), null, m(r.ey), m(r.eyMin), r.specificGravity, r.specificGravity)
            }
            Table.T5D -> {
                val r = Nds2024Table5D.rows.first { "5D|${it.symbol}" == entry.id }
                southernPine = false
                val fby = when { n >= 4 -> r.fbyLam4Plus; n == 3 -> r.fbyLam3; else -> r.fbyLam2 }
                val fc = if (n >= 4) r.fcLam4Plus else r.fcLam2or3
                base = Base(r.fbxLam2To15InDeep.toDouble(), r.fbxLam2To15InDeep.toDouble(), fby.toDouble(), r.ft.toDouble(), fc.toDouble(), r.fvx.toDouble(), r.fvy.toDouble(),
                    r.fcPerp.toDouble(), r.fcPerp.toDouble(), r.fcPerp.toDouble(), null, m(r.e), m(r.eMin), null, m(r.e), m(r.eMin), r.specificGravity, r.specificGravity)
                notes += "Table 5D prints one E and Emin; they are returned for both axes."
            }
        }

        var fbxPos = base.fbxPos; var fbxNeg = base.fbxNeg
        var fvx = base.fvx; var fvy = base.fvy
        var exTrue = base.exTrue; var ex = base.ex; var exMin = base.exMin
        var eyTrue = base.eTrueY(); var ey = base.ey; var eyMin = base.eyMin
        var gTop = base.gTopBottom; var gSide = base.gSide

        // availability limit on 30F width
        if (thirtyFWidthLimit && member.widthIn > 5.125 && !options.manufacturerQualifiedWiderThan6In) {
            blocked("${entry.name}: 30F combinations are limited to 6\" nominal width (5-1/8\") unless the manufacturer has qualified wider widths; confirm that to proceed.")
        }

        // standing decision: Ex min 1.09 for 28F and 30F Southern Pine (printed 1.11 in the expanded table)
        if (entry.table == Table.T5A_EXPANDED && southernPine && (entry.name.startsWith("28F") || entry.name.startsWith("30F")) && exMin == m(1.11)) {
            exMin = m(1.09)
            notes += "Ex min 1.09 used for 28F/30F Southern Pine (printed 1.11 in the expanded table; decision: use the basic table value)."
        }

        // 28F and 30F with more than 15 laminations
        if (n > 15 && moreThan15Basic) {
            exTrue = m(2.1); ex = m(2.0); exMin = m(1.06)
            notes += "More than 15 laminations: Ex true 2.1, Ex 2.0, Ex min 1.06 million psi (footnote 9)."
        }
        if (n > 15 && moreThan15Expanded) {
            ex = m(2.0); exMin = m(1.06)
            notes += "More than 15 laminations: Ex 2.0 and Ex min 1.06 million psi (footnote 7); the printed Ex true is kept (the footnote gives none)."
        }

        // balanced layup
        if (options.balancedLayup) {
            if (entry.table != Table.T5A) blocked("Balanced layup (Fbx- equal to Fbx+) is a footnote of the basic Table 5A stress classes only.")
            fbxNeg = fbxPos
            notes += "Balanced layup: Fbx- set equal to Fbx+."
        }

        // Southern Pine options
        if (options.southernPineShearIncrease) {
            if (!(entry.table == Table.T5A && shearIncreasePrinted && southernPine)) blocked("The Southern Pine shear increase is printed for the marked Southern Pine stress classes of Table 5A only.")
            fvx = 300.0; fvy = 260.0
            notes += "Southern Pine shear increase: Fvx 300 and Fvy 260 psi."
        }
        if (options.southernPineFastenerG055) {
            if (!(entry.table == Table.T5A && fastenerPrinted && southernPine)) blocked("The Southern Pine fastener specific gravity 0.55 is printed for the marked Southern Pine stress classes of Table 5A only.")
            gTop = 0.55; gSide = 0.55
            notes += "Southern Pine fastener specific gravity 0.55."
        }

        // Table 5B combination 22 (SW)
        if (sw22) {
            val used = options.swSpecies ?: blocked("${entry.name}: say which species are used in the SW combination (Table 5B footnote 5); pass an empty set for none of the listed ones.")
            if (used.any { it in setOf(SwSpecies.WESTERN_CEDARS, SwSpecies.WESTERN_CEDARS_NORTH, SwSpecies.WESTERN_WOODS, SwSpecies.REDWOOD_OPEN_GRAIN) }) {
                ex -= 100_000.0; ey -= 100_000.0; exMin -= 52_800.0; eyMin -= 52_800.0
                exTrue = exTrue?.minus(100_000.0); eyTrue = eyTrue?.minus(100_000.0)
                notes += "SW species: E reduced by 100,000 psi and Emin by 52,800 psi (Ex true by 100,000 psi too, flagged)."
            }
            if (used.any { it in setOf(SwSpecies.COAST_SITKA_SPRUCE, SwSpecies.COAST_SPECIES, SwSpecies.WESTERN_WHITE_PINE, SwSpecies.EASTERN_WHITE_PINE) }) {
                fvx -= 10.0; fvy -= 10.0
                notes += "SW species: Fvx and Fvy reduced by 10 psi."
            }
        }

        // factors on shear and bending
        var fvxFactor = 1.0
        var fvyFactor = 1.0
        if (options.cvrCondition) { fvxFactor *= 0.72; fvyFactor *= 0.72; notes += "Cvr 0.72 on Fvx and Fvy." }
        if (options.layup == Layup.MULTI_PIECE_NOT_EDGE_BONDED) {
            val k = if (n == 5 || n == 7 || n == 9) 0.4 else 0.5
            fvyFactor *= k
            if (multiPieceOnFvxToo) { fvxFactor *= k; notes += "Unbonded multiple piece laminations: Fvx and Fvy x $k (read as applying to shear; flagged)." }
            else notes += "Unbonded multiple piece laminations: Fvy x $k."
        }
        if (twoThreeLamTable && n == 2) { fvyFactor *= 0.84; notes += "2 laminations: Fvy x 0.84." }
        if (twoThreeLamTable && n == 3) { fvyFactor *= 0.95; notes += "3 laminations: Fvy x 0.95." }
        if (fvxWaneMarked && southernPine) {
            val w = options.wane ?: blocked("${entry.name}: this Southern Pine combination may contain wane; say whether wane is allowed (none, one side, both sides).")
            when (w) {
                Wane.NONE -> Unit
                Wane.ONE_SIDE -> { fvxFactor *= 0.83; notes += "Wane on one side: Fvx x 0.83." }
                Wane.BOTH_SIDES -> { fvxFactor *= 0.67; notes += "Wane on both sides: Fvx x 0.67." }
            }
        }
        val fbxDepth = if (twoThreeLamTable && member.depthIn > 15.0) 0.88 else 1.0
        if (fbxDepth != 1.0) notes += "Deeper than 15\": Fbx x 0.88."

        val exponent = if (southernPine) 20 else 10
        val bCv = Math.min(member.widthIn, 10.75)
        if (member.widthIn > 10.75) notes += "b capped at 10.75\" for the volume factor."
        val cv = if (member.use == Use.BENDING_PERPENDICULAR_TO_WIDE_FACES && member.spanFt != null)
            volumeFactor(exponent, member.spanFt, member.depthIn, member.widthIn) else null

        return Resolved(
            entryId = entry.id, table = entry.table, name = entry.name,
            fbxPos = fbxPos, fbxNeg = fbxNeg, fby = base.fby, ft = base.ft, fc = base.fc, fvx = fvx, fvy = fvy,
            fcPerpXTensionFace = base.fcPerpXTension, fcPerpXCompressionFace = base.fcPerpXCompression, fcPerpY = base.fcPerpY,
            exTrue = exTrue, ex = ex, exMin = exMin, eyTrue = eyTrue, ey = ey, eyMin = eyMin,
            gTopBottomFace = gTop, gSideFace = gSide,
            cvExponent = exponent, bForVolumeFactorIn = bCv, volumeFactor = cv,
            cfuFby = flatUseFactor(member.widthIn), fbxDepthFactor = fbxDepth,
            fvxFactor = fvxFactor, fvyFactor = fvyFactor,
            wetService = if (options.wetService) wet else noWet, notes = notes
        )
    }

    private fun Base.eTrueY(): Double? = eyTrue

    private fun blocked(reason: String): Nothing = throw CodeDataBlockedException(reason)
}
