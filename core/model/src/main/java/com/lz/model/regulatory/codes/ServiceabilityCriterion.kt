package com.lz.model.regulatory.codes

import com.lz.model.regulatory.LoadCategory
import kotlinx.serialization.Serializable

/**
 * Categories of code-defined serviceability checks.
 */
@Serializable
enum class ServiceabilityLimitType {
    TOTAL_LOAD_DEFLECTION,
    LIVE_LOAD_DEFLECTION,
    PONDING,
    VIBRATION,
    LATERAL_DRIFT
}

/**
 * A single code-required serviceability limit, e.g. L/360 for live load deflection.
 * Sourced from building code tables (IBC Table 1604.3, AISC Design Guide, etc.)
 */
@Serializable
data class ServiceabilityCriterion(
    val limitType: ServiceabilityLimitType,
    val name: String,
    val loadCategory: LoadCategory?,
    val spanDenominator: Double,
    val description: String,
    /**
     * Multiplies the deflection of a single-category check ([loadCategory] set): IBC Table 1604.3 footnote f lets the wind load be
     * taken as 0.42 times the component and cladding loads, and (2024) footnote j lets snow be taken as 0.7 times the design snow.
     */
    val loadScale: Double = 1.0,
    /**
     * Set on a combined ("Total Load", [loadCategory] null) check to evaluate k x (dead load deflection) + (live or roof live load
     * deflection, whichever is larger) instead of the worst unfactored service combination. k is the creep component of IBC
     * Table 1604.3 footnote d (0.5 for dry wood in dry use, 1.0 otherwise) or the NDS 3.5.2 creep factor Kcr (1.5 or 2.0).
     */
    val creepDeadFactor: Double? = null,
    /**
     * Only read together with [creepDeadFactor] on an NDS 3.5.2 long-term check. The NDS defines the total deflection as
     * Kcr x (deflection of the long-term component of the load) + (deflection of the short-term component) and its commentary says
     * the long-term component is the dead load plus any sustained live load, without giving the sustained fraction. This is the
     * fraction s of the live (and roof live) load treated as long-term: total = Kcr (D + s L) + (1 - s) L. 0 means all of the live
     * load is short-term.
     */
    val sustainedLiveFraction: Double = 0.0,
    /** The code clause this limit comes from, when it was generated from a code table. */
    val codeReference: String? = null
)