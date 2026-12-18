package com.lz.solver.envelope

import com.lz.model.regulatory.LoadCategory
import com.lz.model.regulatory.codes.BuildingCode
import com.lz.model.regulatory.codes.ServiceabilityCriterion
import com.lz.model.regulatory.loads.ServiceabilityCombinations
import com.lz.model.structural.ServiceabilityResult
import com.lz.model.structural.StationDemand
import com.lz.model.structural.StructuralMember
import com.lz.model.units.Force
import com.lz.model.units.Length
import com.lz.model.units.Moment
import com.lz.model.units.inInches
import com.lz.model.units.inches
import com.lz.solver.analysis.AnalysisResult
import java.util.UUID
import kotlin.math.abs

/**
 * Service to evaluate serviceability responses (deflections) against code limits
 * using full analyzed diagrams.
 */
object ServiceabilityEvaluationService {

    /**
     * Evaluates serviceability per span. Each span uses its own override
     * criteria list if present in [spanOverrides], falling back to the
     * building code's criteria otherwise — and, critically, uses that
     * span's own length as the denominator base (doubled for a cantilever,
     * per IBC 1604.3) and that span's own governing deflection, not the
     * whole member's. (Deflection limits like L/360 are defined per span;
     * lumping a multi-span beam's total length into one L/360 check was
     * never correct, independent of the override feature this enables.)
     */
    fun evaluate(
        member: StructuralMember,
        analysisResult: AnalysisResult,
        buildingCode: BuildingCode,
        spanOverrides: Map<UUID, List<ServiceabilityCriterion>> = emptyMap(),
        /** Unfactored service combinations for the "Total Load" check (see [ServiceabilityCombinations]). */
        serviceCombinations: ServiceabilityCombinations.Result = ServiceabilityCombinations.forCombinationSet(null)
    ): List<ServiceabilityResult> {
        val nodesById = member.nodes.associateBy { it.id }

        return member.spans.flatMap { span ->
            val criteria = spanOverrides[span.id] ?: buildingCode.serviceabilityCriteria

            // Per IBC 1604.3 (and matching convention elsewhere), a cantilever's
            // deflection-limit length is taken as TWICE its actual physical
            // length — same denominators (L/360, L/240, etc.) as any other span,
            // just against double the L. Net effect: a cantilever's allowable
            // deflection in absolute inches is double what using its raw physical
            // length would give. A span counts as a cantilever here if either end
            // node is genuinely unsupported (NodeBoundaryCondition.free() — no
            // restraint on any DOF), regardless of which end of the span that
            // node happens to be, and independent of whether default or
            // per-span-override criteria are in use — this is a property of the
            // span's own structural condition, not of which criteria set applies.
            val isCantilever = listOf(span.startNodeId, span.endNodeId).any { nodeId ->
                nodesById[nodeId]?.boundaryCondition?.isConstrained() == false
            }
            val spanLengthInches = span.length.inches * if (isCantilever) 2.0 else 1.0

            criteria.mapNotNull { criterion ->
                // A check generated from a code table (it carries a code reference) on a single load category is left out when that
                // category produces no deflection on this span (no such load is on the member), so a snow or wind limit does not
                // appear on a member with no snow or wind.
                val category = criterion.loadCategory
                if (category != null && criterion.codeReference != null && !categoryDeflects(analysisResult, category, span.id)) {
                    return@mapNotNull null
                }
                var basis: String? = null
                val actualDeflection: Length
                if (criterion.loadCategory == null) {
                    val creepFactor = criterion.creepDeadFactor
                    val total = if (creepFactor != null) findMaxCreepDeflection(analysisResult, span.id, creepFactor, criterion.codeReference, criterion.sustainedLiveFraction)
                    else findMaxServiceDeflection(analysisResult, span.id, serviceCombinations)
                    actualDeflection = total.deflection
                    basis = total.basis
                } else {
                    val raw = findMaxDeflectionForCategory(analysisResult, criterion.loadCategory!!, span.id).deflection
                    if (criterion.loadScale != 1.0) {
                        actualDeflection = Length(raw.inInches * criterion.loadScale)
                        basis = "Unfactored ${criterion.loadCategory!!.label} deflection x ${criterion.loadScale} " +
                            "(${criterion.codeReference ?: "per the criterion"})."
                    } else {
                        actualDeflection = raw
                    }
                }
                val allowableDeflectionInches = if (criterion.spanDenominator > 0) spanLengthInches / criterion.spanDenominator else 0.0

                ServiceabilityResult(
                    actualDeflection = actualDeflection,
                    allowableDeflection = Length(allowableDeflectionInches),
                    utilization = if (allowableDeflectionInches > 0) abs(actualDeflection.inInches) / allowableDeflectionInches else 0.0,
                    criterion = criterion,
                    spanId = span.id,
                    basis = basis
                )
            }
        }
    }

    private data class ServiceTotal(val deflection: Length, val basis: String)

    /** Whether the unfactored loads of [category] deflect the span at all (the analysis lists every category of the combinations, with zeros when there is no load). */
    private fun categoryDeflects(result: AnalysisResult, category: LoadCategory, spanId: UUID): Boolean =
        stationsByCategory(result, spanId)[category]?.any { abs(it.deflection.inInches) > 1e-12 } == true

    /**
     * "Total Load" deflection: the worst deflection over the unfactored service combinations, built by superposing the
     * unfactored per-category results station by station (the analysis is linear). Falls back to the governing
     * strength combination only when no category results exist, and says so.
     */
    private fun findMaxServiceDeflection(
        result: AnalysisResult,
        spanId: UUID,
        service: ServiceabilityCombinations.Result
    ): ServiceTotal {
        val byCategory = stationsByCategory(result, spanId)
        if (byCategory.isEmpty()) {
            val fallback = findMaxDeflectionForGoverningCombination(result, spanId)
            return ServiceTotal(
                fallback.deflection,
                "ASSUMED: no unfactored category results were available, so the deflection under the governing " +
                    "strength combination is shown instead of a service combination."
            )
        }
        val stationCount = byCategory.values.maxOf { it.size }
        var best = 0.0
        var bestName = service.combinations.firstOrNull()?.name ?: "none"
        for (c in service.combinations) {
            for (i in 0 until stationCount) {
                var d = 0.0
                for ((cat, factor) in c.factors) d += factor * (byCategory[cat]?.getOrNull(i)?.deflection?.inInches ?: 0.0)
                if (abs(d) > abs(best)) { best = d; bestName = c.name }
            }
        }
        return ServiceTotal(best.inches, "Governing service combination: $bestName. ${service.basis}")
    }

    private fun stationsByCategory(result: AnalysisResult, spanId: UUID): Map<LoadCategory, List<StationDemand>> =
        result.categoryResults.mapNotNull { (name, r) ->
            val cat = LoadCategory.values().firstOrNull { it.name == name } ?: return@mapNotNull null
            cat to r.spanResults.flatMap { it.stationDemands }.filter { it.spanId == spanId }
        }.toMap()

    /**
     * Creep-based "Total Load": k x (dead load deflection) + the larger of the live and roof live load deflections, station by
     * station. With k = 0.5 or 1.0 this is the IBC Table 1604.3 footnote d reading (the D + L limit applies to the creep component
     * of the long-term dead load deflection plus the short-term live load deflection: snow, wind and the immediate dead load
     * deflection itself are not part of this column). With k = Kcr it is NDS 3.5.2: delta T = Kcr x delta LT + delta ST with the dead
     * load as the long-term component and live load as the short-term component.
     */
    private fun findMaxCreepDeflection(
        result: AnalysisResult,
        spanId: UUID,
        k: Double,
        codeReference: String?,
        sustained: Double = 0.0
    ): ServiceTotal {
        val nds = codeReference?.startsWith("NDS") == true
        val byCategory = stationsByCategory(result, spanId)
        if (byCategory.isEmpty()) {
            val fallback = findMaxDeflectionForGoverningCombination(result, spanId)
            return ServiceTotal(
                fallback.deflection,
                "ASSUMED: no unfactored category results were available, so the deflection under the governing " +
                    "strength combination is shown instead of the creep-based combination."
            )
        }
        val stationCount = byCategory.values.maxOf { it.size }
        var best = 0.0
        var bestName = "$k D"
        for (i in 0 until stationCount) {
            val dead = byCategory[LoadCategory.DEAD]?.getOrNull(i)?.deflection?.inInches ?: 0.0
            for (cat in listOf(LoadCategory.LIVE, LoadCategory.ROOF_LIVE)) {
                val live = byCategory[cat]?.getOrNull(i)?.deflection?.inInches ?: 0.0
                // Long-term component D + s L, short-term (1 - s) L; s = 0 gives k D + L.
                val d = k * (dead + sustained * live) + (1.0 - sustained) * live
                if (abs(d) > abs(best)) { best = d; bestName = if (sustained > 0.0) "$k (D + $sustained ${cat.shortLabel}) + ${1.0 - sustained} ${cat.shortLabel}" else "$k D + ${cat.shortLabel}" }
            }
        }
        val text = if (nds) {
            "NDS 3.5.2 total deflection: Kcr x dead load deflection + live load deflection (Kcr = $k); governing: $bestName. " +
                if (sustained > 0.0) "The long-term component is the dead load plus $sustained of the live load (the sustained fraction entered; the NDS gives no value); the rest of the live load is the short-term component."
                else "The dead load is taken as the long-term component and the live load as the short-term component."
        } else {
            "IBC Table 1604.3 footnote d: creep component ($k x immediate dead load deflection) plus the live load deflection " +
                "(L or Lr); governing: $bestName. The immediate dead load deflection itself, snow and wind are not part of this column."
        }
        return ServiceTotal(best.inches, text)
    }

    private fun findMaxDeflectionForGoverningCombination(
        result: AnalysisResult,
        spanId: UUID
    ): StationDemand {
        // "Total Load" deflection now means "under the same governing
        // combination already shown everywhere else on this screen"
        // (result.spanResults comes from combinationResults[governingCombination-
        // Name], one single combo held consistent at every station — see the
        // MemberAnalysisSolver fix), not the worst deflection independently
        // found under ANY factored strength combo scanned across
        // combinationResults. The old approach had no consistent engineering
        // meaning: it could report the worst deflection from a dead-only combo
        // at one span/station and a dead+live combo at another, with nothing
        // tying it to the same governing case the Analysis tab and the GOV%
        // badge were already built around — hence the header/Design-tab
        // mismatch even with only Dead + Live active.
        return result.spanResults
            .flatMap { it.stationDemands }
            .filter { it.spanId == spanId }
            .maxByOrNull { abs(it.deflection.inInches) }
            ?: StationDemand(
                spanId = spanId,
                x = 0.0.inches,
                moment = Moment(0.0),
                shear = Force(0.0)
            )
    }

    private fun findMaxDeflectionForCategory(
        result: AnalysisResult,
        category: LoadCategory,
        spanId: UUID
    ): StationDemand {
        // Was: looked for a *combination* literally named after the category
        // (e.g. "Live Load" or "LL") — but combos are named things like
        // "1.2D + 1.6L", so that lookup essentially never matched anything,
        // and silently fell through to the same governing-envelope fallback
        // used when there's no category filter at all. That's why a "Live
        // Load" deflection check and the "Total Load" check reported the
        // same number. What "Live Load deflection" actually means is the
        // unfactored, live-only demand — exactly what categoryResults holds.
        val categoryResult = result.categoryResults[category.name]

        // No entry for this category means no loads of that category were ever
        // applied to the member — the correct live/snow/wind-alone deflection
        // in that case really is zero, not "whatever the governing envelope
        // happens to show" (that envelope is dominated by whichever categories
        // ARE present, and has nothing to do with this one).
        return categoryResult?.spanResults
            ?.flatMap { it.stationDemands }
            ?.filter { it.spanId == spanId }
            ?.maxByOrNull { abs(it.deflection.inInches) }
            ?: StationDemand(
                spanId = spanId,
                x = 0.0.inches,
                moment = Moment(0.0),
                shear = Force(0.0)
            )
    }
}