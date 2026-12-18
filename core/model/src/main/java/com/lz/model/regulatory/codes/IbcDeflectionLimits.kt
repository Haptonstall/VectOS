package com.lz.model.regulatory.codes

import com.lz.model.regulatory.LoadCategory

/**
 * IBC Table 1604.3 "Deflection limits" (2015, 2018, 2021 and 2024) as span criteria, with the footnotes that change what is
 * compared against the limit. The table values are the same in the four editions (checked against the 2015, 2021 and 2024
 * printings; the 2018 numbers were not seen directly and are taken as unchanged); the editions differ in the column headings and
 * the footnotes below.
 *
 * Columns: L (or Lr, 2018 on) | S or W | D + L (D + (L or Lr)). Rows (limit denominators, l = span):
 *
 *   Roof members supporting plaster or stucco ceiling         360 | 360 | 240
 *   Roof members supporting nonplaster ceiling                240 | 240 | 180
 *   Roof members not supporting ceiling                       180 | 180 | 120
 *   Floor members                                             360 |  -  | 240
 *   Exterior walls, plaster or stucco finishes                 -  | 360 |  -
 *   Exterior walls, other brittle finishes                     -  | 240 |  -
 *   Exterior walls, flexible finishes                          -  | 120 |  -
 *   Interior partitions, plaster or stucco finishes           360 |  -  |  -   (horizontal partition load, IBC 1607)
 *   Interior partitions, other brittle finishes               240 |  -  |  -
 *   Interior partitions, flexible finishes                    120 |  -  |  -
 *   Farm buildings                                             -  |  -  | 180
 *   Greenhouses                                                -  |  -  | 120
 *
 * Footnotes used here:
 *  - i: l is the span between supports; for a cantilever l is twice the cantilever length (done in the evaluation service).
 *  - f: wind may be taken as 0.42 times the component and cladding loads for deflection (all four editions); from 2021 the wind
 *    deflection may instead be calculated directly with the 10-year mean recurrence interval wind speed (the loads then entered are
 *    the 10-year loads, so no scale is applied).
 *  - j (2024): snow may be taken as 0.7 times the design snow load for the S column.
 *  - d: the D + L limit applies only to the creep component of the long-term dead load deflection plus the short-term live load
 *    deflection. For wood members dry at installation and used dry (per the NDS) the creep component may be estimated as the immediate
 *    dead load deflection of 0.5D; for other moisture conditions (and CLT, wood structural panels) as that of D. The 0.5D estimate is
 *    an alternative to, not combined with, the NDS 3.5.2 long-term deflection.
 *
 * Defaults keep the existing, conservative behaviour: wind and snow as entered, and the "Total Load" check on the immediate service
 * combinations (full dead load deflection). Each code-permitted reduction is an explicit option.
 *
 * Text of the code was read from search excerpts of the ICC pages (the pages themselves block automated access) and confirmed by
 * the user; roof, floor, farm and greenhouse rows also appear in two older printings.
 */
object IbcDeflectionLimits {

    enum class Edition(val label: String, val year: Int, val liveColumn: String, val snowWindColumn: String) {
        IBC_2015("IBC 2015", 2015, "L", "S or W"),
        IBC_2018("IBC 2018", 2018, "L or Lr", "S or W"),
        IBC_2021("IBC 2021", 2021, "L or Lr", "S or W"),
        IBC_2024("IBC 2024", 2024, "L or Lr", "S or W")
    }

    enum class Construction(val label: String, val shortLabel: String) {
        ROOF_PLASTER("Roof, supporting plaster or stucco ceiling", "Roof (plaster)"),
        ROOF_NONPLASTER("Roof, supporting nonplaster ceiling", "Roof (ceiling)"),
        ROOF_NO_CEILING("Roof, not supporting a ceiling", "Roof (no ceiling)"),
        FLOOR("Floor members", "Floor"),
        EXTERIOR_WALL_PLASTER("Exterior wall, plaster or stucco finish", "Ext wall (plaster)"),
        EXTERIOR_WALL_BRITTLE("Exterior wall, other brittle finish", "Ext wall (brittle)"),
        EXTERIOR_WALL_FLEXIBLE("Exterior wall, flexible finish", "Ext wall (flexible)"),
        PARTITION_PLASTER("Interior partition, plaster or stucco finish", "Partition (plaster)"),
        PARTITION_BRITTLE("Interior partition, other brittle finish", "Partition (brittle)"),
        PARTITION_FLEXIBLE("Interior partition, flexible finish", "Partition (flexible)"),
        FARM_BUILDING("Farm building", "Farm building"),
        GREENHOUSE("Greenhouse", "Greenhouse")
    }

    /** Limit denominators for one row; null where the table has a dash. */
    data class Row(val live: Int?, val snowOrWind: Int?, val deadPlusLive: Int?)

    enum class WindBasis(val label: String, val scale: Double) {
        AS_ENTERED("As entered", 1.0),
        COMPONENT_AND_CLADDING_0_42("0.42 x C&C (fn f)", 0.42),
        TEN_YEAR_MRI("10-year wind, as entered (fn f)", 1.0)
    }

    enum class CreepBasis(val label: String, val factor: Double?) {
        IMMEDIATE_SERVICE_COMBINATIONS("Immediate D + L (conservative)", null),
        DRY_WOOD_0_5D("Creep 0.5D (dry wood, dry use)", 0.5),
        OTHER_1_0D("Creep 1.0D (other conditions)", 1.0)
    }

    /**
     * NDS 2024 3.5.2 time dependent deformation (creep) factor Kcr, as listed: 1.5 for seasoned lumber, glulam, prefabricated
     * I-joists and SCL in dry service; 2.0 for glulam in wet service, wood structural panels in dry service, unseasoned lumber or
     * seasoned lumber in wet service, and CLT in dry service. The NDS lists no Kcr for SCL or I-joists in wet service, nor for wood
     * structural panels or CLT in wet service; those cases have no code value and must not be offered a factor.
     */
    enum class NdsKcr(val label: String, val factor: Double) {
        DRY_SEASONED("Kcr 1.5: seasoned lumber, glulam, I-joists, SCL, dry service", 1.5),
        WET_OR_UNSEASONED("Kcr 2.0: unseasoned lumber, lumber or glulam in wet service, wood structural panels or CLT in dry service", 2.0)
    }

    data class Options(
        val wind: WindBasis = WindBasis.AS_ENTERED,
        /** 2024 footnote j: snow as 0.7 times the design snow load. */
        val snowAt0_7: Boolean = false,
        val creep: CreepBasis = CreepBasis.IMMEDIATE_SERVICE_COMBINATIONS,
        /** Adds an NDS 3.5.2 long-term check, Kcr x (dead load deflection) + (live load deflection), against the row's D + L limit (the NDS gives no limit). */
        val longTerm: NdsKcr? = null,
        /** Fraction s (0 to 1) of the live load treated as sustained on the [longTerm] line: Kcr (D + s L) + (1 - s) L. The NDS gives no value. */
        val sustainedLiveFraction: Double = 0.0
    )

    private val rows = mapOf(
        Construction.ROOF_PLASTER to Row(360, 360, 240),
        Construction.ROOF_NONPLASTER to Row(240, 240, 180),
        Construction.ROOF_NO_CEILING to Row(180, 180, 120),
        Construction.FLOOR to Row(360, null, 240),
        Construction.EXTERIOR_WALL_PLASTER to Row(null, 360, null),
        Construction.EXTERIOR_WALL_BRITTLE to Row(null, 240, null),
        Construction.EXTERIOR_WALL_FLEXIBLE to Row(null, 120, null),
        Construction.PARTITION_PLASTER to Row(360, null, null),
        Construction.PARTITION_BRITTLE to Row(240, null, null),
        Construction.PARTITION_FLEXIBLE to Row(120, null, null),
        Construction.FARM_BUILDING to Row(null, null, 180),
        Construction.GREENHOUSE to Row(null, null, 120)
    )

    fun row(c: Construction): Row = rows.getValue(c)

    private fun isRoof(c: Construction) = c == Construction.ROOF_PLASTER || c == Construction.ROOF_NONPLASTER || c == Construction.ROOF_NO_CEILING

    private fun isWall(c: Construction) = c == Construction.EXTERIOR_WALL_PLASTER || c == Construction.EXTERIOR_WALL_BRITTLE || c == Construction.EXTERIOR_WALL_FLEXIBLE

    fun availableWindBases(edition: Edition): List<WindBasis> =
        if (edition == Edition.IBC_2021 || edition == Edition.IBC_2024) WindBasis.values().toList()
        else listOf(WindBasis.AS_ENTERED, WindBasis.COMPONENT_AND_CLADDING_0_42)

    fun snowFactorAvailable(edition: Edition): Boolean = edition == Edition.IBC_2024

    /** Whether the row has a wind check, a snow check, a D + L check. */
    fun hasWind(c: Construction): Boolean = row(c).snowOrWind != null && (isRoof(c) || isWall(c))

    fun hasSnow(c: Construction): Boolean = row(c).snowOrWind != null && isRoof(c)

    fun hasTotal(c: Construction): Boolean = row(c).deadPlusLive != null

    /** Drops options the edition does not have (a 10-year wind basis before 2021, the 0.7 snow factor before 2024). */
    fun sanitize(edition: Edition, options: Options): Options = options.copy(
        wind = if (options.wind in availableWindBases(edition)) options.wind else WindBasis.AS_ENTERED,
        snowAt0_7 = options.snowAt0_7 && snowFactorAvailable(edition)
    )

    fun criteria(edition: Edition, construction: Construction, options: Options = Options()): List<ServiceabilityCriterion> {
        require(options.wind in availableWindBases(edition)) { "${options.wind.label} is not available in ${edition.label}." }
        require(!options.snowAt0_7 || snowFactorAvailable(edition)) { "The 0.7 snow factor (footnote j) is in the 2024 IBC only." }
        require(options.sustainedLiveFraction in 0.0..1.0) { "The sustained live load fraction must be between 0 and 1." }
        val row = row(construction)
        val ref = "${edition.label} Table 1604.3, ${construction.label}"
        val out = mutableListOf<ServiceabilityCriterion>()

        row.live?.let { d ->
            val roof = isRoof(construction)
            out += ServiceabilityCriterion(
                limitType = ServiceabilityLimitType.LIVE_LOAD_DEFLECTION,
                name = if (roof) "Roof Live Load" else "Live Load",
                loadCategory = if (roof) LoadCategory.ROOF_LIVE else LoadCategory.LIVE,
                spanDenominator = d.toDouble(),
                description = "L/$d ${if (roof) "roof live" else "live"} load (${edition.liveColumn} column) — ${construction.shortLabel}",
                codeReference = ref
            )
            // Live load may also be applied to a roof member; the same limit applies to it.
            if (roof) out += ServiceabilityCriterion(
                limitType = ServiceabilityLimitType.LIVE_LOAD_DEFLECTION,
                name = "Live Load",
                loadCategory = LoadCategory.LIVE,
                spanDenominator = d.toDouble(),
                description = "L/$d live load on a roof member (${edition.liveColumn} column) — ${construction.shortLabel}",
                codeReference = ref
            )
        }
        row.snowOrWind?.let { d ->
            if (hasSnow(construction)) {
                val scale = if (options.snowAt0_7) 0.7 else 1.0
                out += ServiceabilityCriterion(
                    limitType = ServiceabilityLimitType.LIVE_LOAD_DEFLECTION,
                    name = "Snow Load",
                    loadCategory = LoadCategory.SNOW,
                    spanDenominator = d.toDouble(),
                    description = "L/$d snow load (${edition.snowWindColumn} column)${if (options.snowAt0_7) ", 0.7 S (footnote j)" else ""} — ${construction.shortLabel}",
                    loadScale = scale,
                    codeReference = ref
                )
            }
            if (hasWind(construction)) {
                out += ServiceabilityCriterion(
                    limitType = ServiceabilityLimitType.LIVE_LOAD_DEFLECTION,
                    name = "Wind Load",
                    loadCategory = LoadCategory.WIND,
                    spanDenominator = d.toDouble(),
                    description = "L/$d wind load (${edition.snowWindColumn} column), ${options.wind.label} — ${construction.shortLabel}",
                    loadScale = options.wind.scale,
                    codeReference = ref
                )
            }
        }
        row.deadPlusLive?.let { d ->
            val k = options.creep.factor
            out += ServiceabilityCriterion(
                limitType = ServiceabilityLimitType.TOTAL_LOAD_DEFLECTION,
                name = if (k == null) "Total Load" else "Total Load (creep component)",
                loadCategory = null,
                spanDenominator = d.toDouble(),
                description = if (k == null) "L/$d total load (D + L column) — ${construction.shortLabel}"
                else "L/$d D + L, creep component ${k}D + live (footnote d) — ${construction.shortLabel}",
                creepDeadFactor = k,
                codeReference = ref
            )
            options.longTerm?.let { kcr ->
                out += ServiceabilityCriterion(
                    limitType = ServiceabilityLimitType.TOTAL_LOAD_DEFLECTION,
                    name = "Long-Term Deflection (NDS 3.5.2)",
                    loadCategory = null,
                    spanDenominator = d.toDouble(),
                    description = "L/$d with Kcr = ${kcr.factor}: " +
                        (if (options.sustainedLiveFraction > 0.0) "Kcr (D + ${options.sustainedLiveFraction} L) + ${1.0 - options.sustainedLiveFraction} L"
                        else "Kcr x dead load + live load") +
                        " (NDS 3.5.2; the NDS gives no limit, the D + L limit is used) — ${construction.shortLabel}",
                    creepDeadFactor = kcr.factor,
                    sustainedLiveFraction = options.sustainedLiveFraction,
                    codeReference = "NDS 3.5.2; $ref"
                )
            }
        }
        return out
    }

    data class Selection(val edition: Edition, val construction: Construction, val options: Options)

    /**
     * The selection that generated [criteria], or null when they are not exactly a generated set. The edition and the row are read from
     * the code reference of the first criterion ("<edition> Table 1604.3, <row>"), so only the options are searched.
     */
    fun recognize(criteria: List<ServiceabilityCriterion>): Selection? {
        val ref = criteria.firstOrNull()?.codeReference ?: return null
        val e = Edition.values().firstOrNull { ref.startsWith("${it.label} Table 1604.3, ") } ?: return null
        val c = Construction.values().firstOrNull { ref == "${e.label} Table 1604.3, ${it.label}" } ?: return null
        val sustained = criteria.firstOrNull { it.codeReference?.startsWith("NDS 3.5.2") == true }?.sustainedLiveFraction ?: 0.0
        if (sustained !in 0.0..1.0) return null
        for (w in WindBasis.values()) for (s in listOf(false, true))
            for (cr in CreepBasis.values()) for (lt in listOf<NdsKcr?>(null) + NdsKcr.values().toList()) {
                val o = Options(w, s, cr, lt, sustained)
                if (o != sanitize(e, o)) continue
                if (criteria(e, c, o) == criteria) return Selection(e, c, o)
            }
        return null
    }
}
