package com.lz.solver.material

/**
 * Engineered wood products under NDS 2024 Chapter 8 (structural composite lumber: LVL, PSL, LSL, OSL) and Chapter 7
 * (prefabricated wood I-joists). Reference design values for both come only from the manufacturer's approved recommendations
 * or evaluation report (NDS 8.2, 7.2), so nothing is tabulated here: the user enters the product's values, and every
 * calculation is hard-blocked ([CodeDataBlockedException]) until the values it needs have been entered. Solver-side only; the
 * model type and entry screens are separate patches (see docs/engineered-wood-design.md).
 *
 * Structural composite lumber, ASD, from the Chapter 8 text:
 *  - CD applies to all reference values except E, Emin and Fc-perp (8.3.2).
 *  - CM: the reference values are for dry service (8.1.4, 8.3.3); a wet service request needs the manufacturer's CM values.
 *  - Pressure-preservative treatment: only per the manufacturer (8.3.10); blocked here.
 *  - Cr = 1.04 on Fb for joists, studs or similar members in contact or spaced at most 24" on center, at least 3 in number,
 *    joined by a load distributing element (8.3.7): the user's input.
 *  - CV on Fb and on Ft comes from the manufacturer (8.3.6): Fb by depth, (reference depth / d)^exponent, and Ft by length,
 *    (reference length / L)^exponent (commentary C8.3.6). CV may exceed 1.0 for a shallower or shorter member. When CV <= 1.0 it does
 *    not apply together with CL (the lesser applies); when CV > 1.0 both apply (8.3.6.1): [Scl.Resolved.cvFbAppliesWithCl].
 *  - Notches and taper cuts: tension side only at ends for bearing, depth at most 1/10 of the member depth; compression side only
 *    at ends, depth at most 2/5, not extending into the middle third of the span (8.4.1): [notchCheck].
 *  - LRFD factors (KF, phi) are in Table 8.3.1, which is not in the extractable text of the main-body PDF; ASD only.
 *
 * Prefabricated wood I-joists, ASD (Chapter 7): CD applies to Mr, Vr and Rr, not to EI, EImin or K (7.3.2); Cr = 1.0 (7.3.6); dry
 * service only unless the manufacturer permits more (7.1.4, 7.3.3); lateral stability CL = 1.0 only when the compression flange is
 * supported throughout its length and the ends have lateral support (7.3.5.2), the column-flange method (7.3.5.3) is not
 * implemented and blocks; web holes, bearing values and notches are manufacturer data and outside this resolver (7.4.3, 7.4.1, 7.4.4);
 * the shear provisions of 3.4.2.2 do not apply to I-joists (7.4.7), the entered Vr is used as is.
 *
 * Flagged choices: stresses and moduli are psi, I-joist Mr in lb-in, Vr and Rr in lb, EI and EImin in lb-in^2, K in lb; both families
 * need an explicit statement of the volume factor (an exponent, or [Scl.VolumeFactorSpec.NONE_PER_MANUFACTURER]) so that a forgotten
 * volume factor cannot pass silently.
 */
internal object EngineeredWood {

    // ---- structural composite lumber ------------------------------------------------------------------------------------

    object Scl {
        enum class Kind { LVL, PSL, LSL, OSL }

        /** CV = (reference / dimension)^exponent; [NONE_PER_MANUFACTURER] states that the manufacturer gives no volume factor. */
        data class VolumeFactorSpec(val reference: Double, val exponent: Double) {
            init {
                require(reference > 0.0 && exponent > 0.0) { "reference and exponent must be positive" }
            }

            companion object {
                val NONE_PER_MANUFACTURER: VolumeFactorSpec? = null
            }
        }

        /** The manufacturer's wet service factors (only when the manufacturer allows wet service). */
        data class WetServiceFactors(val fb: Double, val ft: Double, val fv: Double, val fcPerp: Double, val fc: Double, val e: Double, val eMin: Double)

        /**
         * One SCL product grade as published by its manufacturer. Everything is nullable so a half-filled entry can exist; use
         * [missingCore] or [resolve] to find what is still needed.
         */
        data class Product(
            val label: String,
            val kind: Kind,
            /** Evaluation report or approved recommendation the values come from. */
            val source: String?,
            val fb: Double? = null, val ft: Double? = null, val fc: Double? = null, val fcPerp: Double? = null, val fv: Double? = null,
            /** Apparent modulus of elasticity (includes shear deformation) and Emin. */
            val e: Double? = null, val eMin: Double? = null,
            /** For shear deflection computed separately: true (flexural) E, shear modulus G and the shear coefficient kappa. */
            val eTrue: Double? = null, val shearModulus: Double? = null, val kappa: Double? = null,
            /** Specific gravity for connection design. */
            val specificGravity: Double? = null,
            /** Fb by depth: reference depth in inches. Ft by length: reference length in feet. */
            val bendingVolumeFactor: VolumeFactorSpec? = null,
            val tensionVolumeFactor: VolumeFactorSpec? = null,
            /** True once the user has stated the volume factors (an exponent or "none"), so null can mean "none". */
            val volumeFactorsStated: Boolean = false,
            /** Flatwise values, when the manufacturer publishes them. */
            val fbFlat: Double? = null, val fvFlat: Double? = null, val eFlat: Double? = null,
            val wetService: WetServiceFactors? = null
        ) {
            /** The names of the core values still to be entered. */
            fun missingCore(): List<String> = buildList {
                if (source.isNullOrBlank()) add("source (evaluation report)")
                if (fb == null) add("Fb"); if (ft == null) add("Ft"); if (fc == null) add("Fc"); if (fcPerp == null) add("Fc-perp")
                if (fv == null) add("Fv"); if (e == null) add("E"); if (eMin == null) add("Emin")
                if (!volumeFactorsStated) add("volume factors (an exponent, or none)")
            }
        }

        data class Conditions(
            val depthIn: Double,
            /** Length for the tension volume factor, ft. */
            val lengthFt: Double? = null,
            val repetitive: Boolean = false,
            val wetService: Boolean = false,
            val preservativeTreated: Boolean = false,
            /** Load on the wide face (flatwise use). */
            val flatwise: Boolean = false,
            val needsShearDeflection: Boolean = false,
            val needsConnections: Boolean = false
        )

        /** Factors apply to the reference values; E, Emin and Fc-perp take no CD (8.3.2). */
        data class Resolved(
            val product: Product,
            val fb: Double, val ft: Double, val fc: Double, val fcPerp: Double, val fv: Double,
            val e: Double, val eMin: Double,
            val eTrue: Double?, val shearModulus: Double?, val kappa: Double?, val specificGravity: Double?,
            val cdApplies: Set<String>,
            val cr: Double,
            val cvFb: Double,
            /** Null when the product has a tension volume factor and no length was given: Ft checks must be blocked until it is. */
            val cvFt: Double?,
            /** True when CV > 1.0: CV then applies together with CL; otherwise the lesser of CV and CL applies. */
            val cvFbAppliesWithCl: Boolean,
            val wetService: WetServiceFactors
        )

        private val dry = WetServiceFactors(1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0)

        fun resolve(p: Product, c: Conditions): Resolved {
            val missing = p.missingCore().toMutableList()
            if (c.flatwise) {
                if (p.fbFlat == null) missing += "flatwise Fb"
                if (p.fvFlat == null) missing += "flatwise Fv"
                if (p.eFlat == null) missing += "flatwise E"
            }
            if (c.needsShearDeflection) {
                if (p.eTrue == null) missing += "true E"
                if (p.shearModulus == null) missing += "shear modulus G"
                if (p.kappa == null) missing += "kappa"
            }
            if (c.needsConnections && p.specificGravity == null) missing += "specific gravity"
            if (c.wetService && p.wetService == null) missing += "wet service factors (the product is dry service only unless the manufacturer says otherwise)"
            if (missing.isNotEmpty()) blocked("${p.label}: enter ${missing.joinToString(", ")} (from ${p.source ?: "the manufacturer's evaluation report"}).")
            if (c.preservativeTreated) blocked("${p.label}: pressure-preservative treatment is only per the manufacturer (NDS 8.3.10).")
            if (c.depthIn <= 0.0) blocked("The member depth must be positive.")

            val cvFb = p.bendingVolumeFactor?.let { Math.pow(it.reference / c.depthIn, it.exponent) } ?: 1.0
            // null when the product has a tension volume factor but no member length was given: Ft checks must then be blocked
            val cvFt: Double? = if (p.tensionVolumeFactor == null) 1.0
            else c.lengthFt?.let { Math.pow(p.tensionVolumeFactor.reference / it, p.tensionVolumeFactor.exponent) }
            return Resolved(
                product = p,
                fb = if (c.flatwise) p.fbFlat!! else p.fb!!, ft = p.ft!!, fc = p.fc!!, fcPerp = p.fcPerp!!, fv = if (c.flatwise) p.fvFlat!! else p.fv!!,
                e = if (c.flatwise) p.eFlat!! else p.e!!, eMin = p.eMin!!,
                eTrue = p.eTrue, shearModulus = p.shearModulus, kappa = p.kappa, specificGravity = p.specificGravity,
                cdApplies = setOf("Fb", "Ft", "Fv", "Fc"),
                cr = if (c.repetitive) 1.04 else 1.0,
                cvFb = cvFb, cvFt = cvFt, cvFbAppliesWithCl = cvFb > 1.0,
                wetService = if (c.wetService) p.wetService!! else dry
            )
        }
    }

    enum class NotchSide { TENSION, COMPRESSION }

    data class NotchResult(val allowed: Boolean, val reason: String)

    /**
     * NDS 8.4.1 for SCL bending members: tension side notches and taper cuts only at the ends for bearing over a support, at most
     * 1/10 of the member depth; compression side only at the ends, at most 2/5 of the depth, not extending into the middle third
     * of the span. The shear at a notch is the designer's (NDS 3.4.3, commentary C8.4.1).
     */
    fun notchCheck(side: NotchSide, atEndForBearing: Boolean, notchDepthIn: Double, memberDepthIn: Double, extendsIntoMiddleThird: Boolean = false): NotchResult {
        if (memberDepthIn <= 0.0 || notchDepthIn < 0.0) return NotchResult(false, "Invalid notch or member depth.")
        if (!atEndForBearing) return NotchResult(false, "SCL bending members are notched or taper cut only at the ends (NDS 8.4.1).")
        return when (side) {
            NotchSide.TENSION ->
                if (notchDepthIn <= memberDepthIn / 10.0) NotchResult(true, "Within 1/10 of the depth (NDS 8.4.1.1).")
                else NotchResult(false, "A tension side notch may not exceed 1/10 of the member depth (NDS 8.4.1.1).")
            NotchSide.COMPRESSION ->
                if (extendsIntoMiddleThird) NotchResult(false, "A compression side end notch or taper cut may not extend into the middle third of the span (NDS 8.4.1.2).")
                else if (notchDepthIn <= memberDepthIn * 2.0 / 5.0) NotchResult(true, "Within 2/5 of the depth (NDS 8.4.1.2).")
                else NotchResult(false, "A compression side notch may not exceed 2/5 of the member depth (NDS 8.4.1.2).")
        }
    }

    // ---- prefabricated wood I-joists ------------------------------------------------------------------------------------

    object IJoist {
        /** A bearing capacity at a bearing length, with or without web stiffeners, as published by the manufacturer. */
        data class Bearing(val bearingLengthIn: Double, val capacityLb: Double, val withWebStiffeners: Boolean)

        data class Product(
            val label: String,
            val source: String?,
            val momentCapacityLbIn: Double? = null,
            val shearCapacityLb: Double? = null,
            val endBearing: List<Bearing> = emptyList(),
            val interiorBearing: List<Bearing> = emptyList(),
            val ei: Double? = null,
            val eiMin: Double? = null,
            /** Shear deflection coefficient K, lb. */
            val k: Double? = null,
            /** True once the user states the manufacturer permits wet service. */
            val manufacturerPermitsWetService: Boolean = false
        ) {
            fun missingCore(): List<String> = buildList {
                if (source.isNullOrBlank()) add("source (evaluation report)")
                if (momentCapacityLbIn == null) add("Mr"); if (shearCapacityLb == null) add("Vr")
                if (endBearing.isEmpty()) add("end bearing capacities"); if (interiorBearing.isEmpty()) add("interior bearing capacities")
                if (ei == null) add("EI"); if (eiMin == null) add("(EI)min"); if (k == null) add("K")
            }
        }

        data class Conditions(
            /** Compression flange supported throughout its length and ends laterally supported (NDS 7.3.5.2). */
            val compressionFlangeLaterallySupported: Boolean,
            val wetService: Boolean = false,
            val preservativeTreated: Boolean = false
        )

        data class Resolved(
            val product: Product,
            val mr: Double, val vr: Double, val ei: Double, val eiMin: Double, val k: Double,
            val endBearing: List<Bearing>, val interiorBearing: List<Bearing>,
            /** Reference values that take CD: Mr, Vr and the bearing capacities; not EI, (EI)min or K (NDS 7.3.2). */
            val cdApplies: Set<String>,
            val cr: Double,
            val cl: Double
        )

        fun resolve(p: Product, c: Conditions): Resolved {
            val missing = p.missingCore()
            if (missing.isNotEmpty()) blocked("${p.label}: enter ${missing.joinToString(", ")} (from ${p.source ?: "the manufacturer's evaluation report"}).")
            if (c.preservativeTreated) blocked("${p.label}: pressure-preservative treatment is only per the manufacturer (NDS 7.3.7).")
            if (c.wetService && !p.manufacturerPermitsWetService) blocked("${p.label}: I-joists are dry service unless the manufacturer permits more (NDS 7.1.4).")
            if (!c.compressionFlangeLaterallySupported) {
                blocked("${p.label}: CL = 1.0 needs the compression flange supported throughout its length and laterally supported ends (NDS 7.3.5.2); the column method of 7.3.5.3 is not implemented.")
            }
            return Resolved(
                product = p, mr = p.momentCapacityLbIn!!, vr = p.shearCapacityLb!!, ei = p.ei!!, eiMin = p.eiMin!!, k = p.k!!,
                endBearing = p.endBearing, interiorBearing = p.interiorBearing,
                cdApplies = setOf("Mr", "Vr", "Rr"), cr = 1.0, cl = 1.0
            )
        }

        /** The manufacturer's bearing capacity at [bearingLengthIn]: the entry for the longest length not exceeding it, never extrapolated. */
        fun bearingCapacity(list: List<Bearing>, bearingLengthIn: Double, withWebStiffeners: Boolean): Double {
            val candidates = list.filter { it.withWebStiffeners == withWebStiffeners && it.bearingLengthIn <= bearingLengthIn }
            return candidates.maxByOrNull { it.bearingLengthIn }?.capacityLb
                ?: blocked("No manufacturer bearing capacity is entered for a bearing length of ${bearingLengthIn}\" ${if (withWebStiffeners) "with" else "without"} web stiffeners.")
        }
    }

    private fun blocked(reason: String): Nothing = throw CodeDataBlockedException(reason)
}
