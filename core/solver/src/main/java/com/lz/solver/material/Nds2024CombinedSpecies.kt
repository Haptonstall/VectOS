package com.lz.solver.material

/**
 * NDS 2024 Supplement combined-species rule: "When individual species or species groups are combined, the design values to be
 * used for the combination shall be the lowest design values for each individual species or species group for each design
 * property" (Table 4A footnote 3, 4B footnote 4, 4D footnote 3, 4E footnote 2, 4F footnote 3, 4G footnote 2). Table 4G footnote 2
 * adds that the comparison covers Fb, Ft, Fv, Fc-perp, Fc, E, Emin and G, each compared on its own merit.
 *
 * [combine] takes the reference values of two or more species (or species groups) from the same table, for the same grade and
 * size, and returns the lowest of each property independently. Rules, all hard blocks rather than guesses:
 *  - at least two distinct components, and every component must come from the same table with the same grade and size
 *    classification ("regime"): the footnotes compare species, not grades or tables;
 *  - a property that a component does not print (a dash, or a property the table does not have, such as Ft for decking) is null
 *    for that component, and the combination is then null for it: the lowest of the remaining values is never used;
 *  - components whose adjustment-factor regime differs are not combined: Table 4D Southern Pine and Mixed Southern Pine are
 *    printed as wet service values, Table 4E has per-species size factors (Redwood takes none) and a surfaced dry / green choice
 *    for Southern Pine, and Table 4F footnote 2 blocks take no size factor and apply to 2x4 only.
 *
 * Assumption (flagged): G is combined like the design values (the lowest G). Only the Table 4G footnote 2 names G, but it is the
 * conservative choice for connection capacity and matches how that table treats it.
 *
 * Solver-side only: not yet reachable from the material model. Table 4G (stamped combinations that are already tabulated) is
 * handled with its own resolver.
 */
internal object Nds2024CombinedSpecies {

    /** Reference values in psi; null where the table prints no value (a dash) or has no such column. */
    data class Values(
        val fb: Double? = null, val ft: Double? = null, val fv: Double? = null, val fcPerp: Double? = null,
        val fc: Double? = null, val e: Double? = null, val eMin: Double? = null, val specificGravity: Double? = null
    )

    data class Component(
        /** For messages and for [Combined.governing], for example the species name. */
        val label: String,
        val values: Values,
        /** Table, grade, size and adjustment regime; all components of a combination must have the same one. */
        val regime: String
    )

    data class Combined(
        val values: Values,
        /** The first component whose value is the lowest, by property name; absent where the combined value is null. */
        val governing: Map<String, String>
    )

    fun combine(components: List<Component>): Combined {
        if (components.size < 2) blocked("A combination needs at least two species or species groups.")
        if (components.map { it.label }.distinct().size != components.size) blocked("The combined species must be distinct.")
        val regimes = components.map { it.regime }.distinct()
        if (regimes.size > 1) blocked("These species are not printed on a common basis and cannot be combined: $regimes.")

        val governing = linkedMapOf<String, String>()
        fun lowest(name: String, pick: (Values) -> Double?): Double? {
            val vs = components.map { pick(it.values) }
            if (vs.any { it == null }) return null
            val min = vs.filterNotNull().min()
            governing[name] = components[vs.indexOfFirst { it == min }].label
            return min
        }
        val v = Values(
            fb = lowest("fb") { it.fb }, ft = lowest("ft") { it.ft }, fv = lowest("fv") { it.fv },
            fcPerp = lowest("fcPerp") { it.fcPerp }, fc = lowest("fc") { it.fc }, e = lowest("e") { it.e },
            eMin = lowest("eMin") { it.eMin }, specificGravity = lowest("specificGravity") { it.specificGravity }
        )
        return Combined(v, governing)
    }

    private fun norm(s: String) = s.filter { !it.isWhitespace() }.lowercase()

    private fun d(i: Int) = i.toDouble()

    fun from4A(species: String, grade: String): Component {
        val r = Nds2024Table4A.find(species, grade) ?: blocked("Table 4A prints no $species $grade.")
        return Component(
            species, Values(d(r.fb), d(r.ft), d(r.fv), d(r.fcPerp), d(r.fc), d(r.e), d(r.eMin), r.specificGravity),
            "4A|${norm(r.grade)}|${r.sizeClassification}"
        )
    }

    fun from4B(species: String, grade: String, widthClassification: String): Component {
        val r = Nds2024Table4B.find(species, grade, widthClassification)
            ?: blocked("Table 4B prints no $species $grade $widthClassification.")
        return Component(
            species, Values(d(r.fb), d(r.ft), d(r.fv), d(r.fcPerp), d(r.fc), d(r.e), d(r.eMin), r.specificGravity),
            "4B|${norm(r.grade)}|${r.widthClassification}"
        )
    }

    fun from4D(sel: Nds2024Timbers.Selection): Component {
        val r = Nds2024Timbers.row(sel)
        val x = Nds2024Timbers.design(sel)
        return Component(
            r.species, Values(x.fb, x.ft, x.fv, x.fcPerp, x.fc, x.e, x.eMin, x.specificGravity),
            "4D|${sel.sizeClass.label}|${norm(r.grade)}|wetServiceValues=${r.wetServiceValues}"
        )
    }

    fun from4E(sel: Nds2024Decking.Selection, member: Nds2024Decking.Member, wetService: Boolean): Component {
        val x = Nds2024Decking.resolve(sel, member, wetService)
        val w = x.wetService
        return Component(
            x.row.species, Values(fb = x.fb, fcPerp = x.fcPerp, e = x.e, eMin = x.eMin, specificGravity = x.specificGravity),
            "4E|${norm(x.row.grade)}|cf=${x.sizeFactorFb}|wet=${w.fb},${w.fcPerp},${w.e},${w.eMin}|green=${x.usedSurfacedGreenForWetService}"
        )
    }

    fun from4F(sel: Nds2024NonNorthAmerican.Selection, member: Nds2024NonNorthAmerican.Member, wetService: Boolean): Component {
        val x = Nds2024NonNorthAmerican.resolve(sel, member, wetService)
        val w = x.wetService
        return Component(
            x.row.species, Values(x.fb, x.ft, x.fv, x.fcPerp, x.fc, x.e, x.eMin, x.specificGravity),
            "4F|${norm(x.row.grade)}|noSizeFactor=${2 in x.row.footnotes}|cf=${x.cfFb},${x.cfFt},${x.cfFc}|" +
                "wet=${w.fb},${w.fc}"
        )
    }

    private fun blocked(reason: String): Nothing = throw CodeDataBlockedException(reason)
}
