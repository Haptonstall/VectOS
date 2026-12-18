package com.lz.solver.envelope

import com.lz.model.regulatory.LoadCategory
import com.lz.model.regulatory.LoadCombination
import com.lz.model.regulatory.codes.BuildingCode
import com.lz.model.regulatory.codes.IbcDeflectionLimits
import com.lz.model.regulatory.codes.IbcDeflectionLimits.Construction
import com.lz.model.regulatory.codes.IbcDeflectionLimits.CreepBasis
import com.lz.model.regulatory.codes.IbcDeflectionLimits.Edition
import com.lz.model.regulatory.codes.IbcDeflectionLimits.NdsKcr
import com.lz.model.regulatory.codes.IbcDeflectionLimits.Options
import com.lz.model.regulatory.codes.IbcDeflectionLimits.WindBasis
import com.lz.model.regulatory.codes.ServiceabilityCriterion
import com.lz.model.regulatory.loads.CombinationType
import com.lz.model.regulatory.loads.ServiceabilityCombinations
import com.lz.model.structural.DesignMethodology
import com.lz.model.structural.Load
import com.lz.model.structural.LoadCase
import com.lz.model.structural.NodeBoundaryCondition
import com.lz.model.structural.SpanGeometry
import com.lz.model.structural.StructuralMember
import com.lz.model.structural.StructuralNode
import com.lz.model.units.Area
import com.lz.model.units.ElasticModulus
import com.lz.model.units.ForcePerLength
import com.lz.model.units.MomentOfInertia
import com.lz.model.units.inInches
import com.lz.model.units.inches
import com.lz.solver.analysis.AnalysisConfig
import com.lz.solver.analysis.MemberAnalysisSolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

/**
 * The IBC Table 1604.3 criteria through the evaluation service. Simple span L = 100 in, E = 1,000,000 psi, I = 100 in^4, uniform
 * loads in lb/in: delta = 5 w L^4 / (384 E I) = 0.0130208333 in per lb/in. D = 10 -> 0.130208333; L = 20 -> 0.260416667;
 * S = 15 -> 0.1953125; W = 100 -> 1.302083333.
 */
class ServiceabilityIbcCriteriaTest {

    private val perLbIn = 5.0 * 1e8 / (384.0 * 1_000_000.0 * 100.0)

    private fun member(): StructuralMember {
        val nodes = listOf(NodeBoundaryCondition.pinned(), NodeBoundaryCondition.roller())
            .map { StructuralNode(id = UUID.randomUUID(), boundaryCondition = it) }
        val span = SpanGeometry(id = UUID.randomUUID(), length = 100.0.inches, startNodeId = nodes[0].id, endNodeId = nodes[1].id)
        return StructuralMember(nodes = nodes, spans = listOf(span))
    }

    private fun solve(m: StructuralMember, loads: Map<LoadCategory, Double>): com.lz.solver.analysis.AnalysisResult {
        val cases = loads.map { (cat, w) ->
            LoadCase(cat.name, cat.label, listOf<Load>(
                Load.UniformDistributedLoad(ForcePerLength(w), m.spans[0].id, 0.0.inches, 100.0.inches, category = cat)))
        }
        val strength = LoadCombination(
            id = "s", name = "1.2D + 1.6L", methodology = DesignMethodology.LRFD, type = CombinationType.STRENGTH,
            equationText = "", factors = mapOf(LoadCategory.DEAD to 1.2, LoadCategory.LIVE to 1.6), codeReference = "test"
        )
        return MemberAnalysisSolver.solve(
            AnalysisConfig(
                member = m, loadCases = cases, combinations = listOf(strength),
                modulusOfElasticity = ElasticModulus(1_000_000.0), momentOfInertiaX = MomentOfInertia(100.0),
                crossSectionalArea = Area(10.0)
            )
        )
    }

    private fun evaluate(m: StructuralMember, r: com.lz.solver.analysis.AnalysisResult, criteria: List<ServiceabilityCriterion>, setId: String? = "ASCE_7_16_ASD") =
        ServiceabilityEvaluationService.evaluate(
            m, r, BuildingCode(id = "t", shortName = "t", longName = "t"), mapOf(m.spans[0].id to criteria),
            ServiceabilityCombinations.forCombinationSet(setId)
        )

    private fun near(expected: Double, actual: Double, what: String) = assertEquals(what, expected, actual, 1e-6)

    private fun defl(res: List<com.lz.model.structural.ServiceabilityResult>, name: String) = Math.abs(res.first { it.criterion.name == name }.actualDeflection.inInches)

    @Test
    fun `a snow governed roof fails the S column even though the total check passes`() {
        // roof members supporting nonplaster ceiling: S limit L/240 = 0.416667, D + L limit L/180 = 0.555556
        // D = 2 -> 0.0260417 ; S = 33 -> 0.4296875 : S alone is over its limit, D + S = 0.4557292 is under the total limit
        val m = member()
        val r = solve(m, mapOf(LoadCategory.DEAD to 2.0, LoadCategory.SNOW to 33.0))
        val res = evaluate(m, r, IbcDeflectionLimits.criteria(Edition.IBC_2021, Construction.ROOF_NONPLASTER))
        val snow = res.first { it.criterion.name == "Snow Load" }
        near(0.4296875, Math.abs(snow.actualDeflection.inInches), "S alone")
        near(100.0 / 240.0, snow.allowableDeflection.inInches, "L/240")
        assertTrue(snow.utilization > 1.0)
        near(0.4296875 / (100.0 / 240.0), snow.utilization, "S utilization")
        val total = res.first { it.criterion.name == "Total Load" }
        near(0.0260416667 + 0.4296875, Math.abs(total.actualDeflection.inInches), "D + S in the combination check")
        assertTrue(total.utilization < 1.0)
        near(33.0 * perLbIn, defl(res, "Snow Load"), "check")
    }

    @Test
    fun `snow at 0_7 only in 2024 and wind bases`() {
        val m = member()
        val r = solve(m, mapOf(LoadCategory.SNOW to 15.0, LoadCategory.WIND to 100.0))
        val plain = evaluate(m, r, IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.ROOF_NONPLASTER))
        near(0.1953125, defl(plain, "Snow Load"), "S as entered")
        assertNull(plain.first { it.criterion.name == "Snow Load" }.basis)
        val s07 = evaluate(m, r, IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.ROOF_NONPLASTER, Options(snowAt0_7 = true)))
        near(0.7 * 0.1953125, defl(s07, "Snow Load"), "0.7 S")
        assertTrue(s07.first { it.criterion.name == "Snow Load" }.basis!!.contains("0.7"))
        near(0.13671875 / (100.0 / 240.0), s07.first { it.criterion.name == "Snow Load" }.utilization, "utilization")
        // wind: as entered, 0.42 C&C, and the 10-year basis (as entered)
        near(1.302083333, defl(plain, "Wind Load"), "W as entered")
        val cc = evaluate(m, r, IbcDeflectionLimits.criteria(Edition.IBC_2021, Construction.ROOF_NONPLASTER, Options(wind = WindBasis.COMPONENT_AND_CLADDING_0_42)))
        near(0.42 * 1.302083333, defl(cc, "Wind Load"), "0.42 W")
        near(0.546875 / (100.0 / 240.0), cc.first { it.criterion.name == "Wind Load" }.utilization, "utilization")
        val ten = evaluate(m, r, IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.ROOF_NONPLASTER, Options(wind = WindBasis.TEN_YEAR_MRI)))
        near(1.302083333, defl(ten, "Wind Load"), "10-year wind as entered")
        // no loads of a category: the generated check is left out, not shown as zero
        val none = evaluate(m, solve(m, mapOf(LoadCategory.DEAD to 10.0)), IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.ROOF_NONPLASTER))
        assertEquals(listOf("Total Load"), none.map { it.criterion.name })
    }

    @Test
    fun `a generated check is shown only for load categories that are present`() {
        val m = member()
        // snow only on a roof: roof live, live and wind checks are absent
        val snowOnly = evaluate(m, solve(m, mapOf(LoadCategory.DEAD to 10.0, LoadCategory.SNOW to 15.0)), IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.ROOF_NO_CEILING))
        assertEquals(listOf("Snow Load", "Total Load"), snowOnly.map { it.criterion.name })
        // a floor with no live load keeps only the total check
        val floor = evaluate(m, solve(m, mapOf(LoadCategory.DEAD to 10.0)), IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR))
        assertEquals(listOf("Total Load"), floor.map { it.criterion.name })
        // a custom (no code reference) check stays even with no load of its category
        val custom = listOf(ServiceabilityCriterion(com.lz.model.regulatory.codes.ServiceabilityLimitType.LIVE_LOAD_DEFLECTION, "Live Load", LoadCategory.LIVE, 360.0, "custom"))
        val kept = evaluate(m, solve(m, mapOf(LoadCategory.DEAD to 10.0)), custom)
        assertEquals(1, kept.size)
        near(0.0, Math.abs(kept[0].actualDeflection.inInches), "no live")
    }

    @Test
    fun `live load applied to a roof member is checked against the roof limit`() {
        val m = member()
        val res = evaluate(m, solve(m, mapOf(LoadCategory.DEAD to 10.0, LoadCategory.LIVE to 20.0)), IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.ROOF_NONPLASTER))
        // L = 20 -> 0.260416667 against L/240 = 0.416666667: 0.625
        val live = res.single { it.criterion.name == "Live Load" }
        near(0.260416667, Math.abs(live.actualDeflection.inInches), "L on a roof")
        near(100.0 / 240.0, live.allowableDeflection.inInches, "L/240")
        near(0.625, live.utilization, "utilization")
        assertTrue(res.none { it.criterion.name == "Roof Live Load" })
    }

    @Test
    fun `NDS 3_5_2 with a sustained live load fraction`() {
        val m = member()
        // D = 0.130208333, L = 0.260416667 (hand: 10 and 20 lb/in x 0.0130208333)
        // Kcr 1.5, s = 0.3: 1.5 (D + 0.3 L) + 0.7 L = 1.5 x 0.208333333 + 0.182291667 = 0.494791667
        val r = solve(m, mapOf(LoadCategory.DEAD to 10.0, LoadCategory.LIVE to 20.0))
        val o = Options(longTerm = NdsKcr.DRY_SEASONED, sustainedLiveFraction = 0.3)
        val res = evaluate(m, r, IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR, o))
        val lt = res.single { it.criterion.name == "Long-Term Deflection (NDS 3.5.2)" }
        near(0.494791667, Math.abs(lt.actualDeflection.inInches), "1.5 (D + 0.3 L) + 0.7 L")
        assertTrue(lt.basis!!, lt.basis!!.contains("0.3") && lt.basis!!.contains("sustained"))
        // s = 1: every bit of the load is long-term, 2.0 (D + L) = 0.78125
        val all = evaluate(m, r, IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR, Options(longTerm = NdsKcr.WET_OR_UNSEASONED, sustainedLiveFraction = 1.0)))
        near(0.78125, defl(all, "Long-Term Deflection (NDS 3.5.2)"), "2.0 (D + L)")
        // roof live: D = 0.130208333, Lr = 30 -> 0.390625; Kcr 1.5, s = 0.5: 1.5 (D + 0.5 Lr) + 0.5 Lr = 0.48828125 + 0.1953125 = 0.68359375
        val rr = solve(m, mapOf(LoadCategory.DEAD to 10.0, LoadCategory.ROOF_LIVE to 30.0))
        val roof = evaluate(m, rr, IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.ROOF_NO_CEILING, Options(longTerm = NdsKcr.DRY_SEASONED, sustainedLiveFraction = 0.5)))
        near(0.68359375, defl(roof, "Long-Term Deflection (NDS 3.5.2)"), "roof live sustained")
        // the IBC footnote d creep check ignores the fraction field (it is 0 there)
        val ibc = evaluate(m, r, IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR, o.copy(longTerm = null, creep = CreepBasis.DRY_WOOD_0_5D)))
        near(0.325520833, defl(ibc, "Total Load (creep component)"), "0.5D + L")
    }

    @Test
    fun `exterior wall is a wind only check`() {
        val m = member()
        val r = solve(m, mapOf(LoadCategory.DEAD to 10.0, LoadCategory.WIND to 20.0))
        for ((c, d) in listOf(Construction.EXTERIOR_WALL_PLASTER to 360.0, Construction.EXTERIOR_WALL_BRITTLE to 240.0, Construction.EXTERIOR_WALL_FLEXIBLE to 120.0)) {
            val res = evaluate(m, r, IbcDeflectionLimits.criteria(Edition.IBC_2018, c))
            assertEquals(1, res.size)
            near(20.0 * perLbIn, defl(res, "Wind Load"), "W")
            near(100.0 / d, res[0].allowableDeflection.inInches, "L/${d.toInt()}")
        }
    }

    @Test
    fun `creep component total per IBC footnote d`() {
        val m = member()
        val r = solve(m, mapOf(LoadCategory.DEAD to 10.0, LoadCategory.LIVE to 20.0, LoadCategory.SNOW to 15.0))
        // D = 0.130208333, L = 0.260416667: 0.5D + L = 0.325520833 ; 1.0D + L = 0.390625 ; snow is not in the D + L column
        val half = evaluate(m, r, IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR, Options(creep = CreepBasis.DRY_WOOD_0_5D)))
        val t = half.first { it.criterion.name == "Total Load (creep component)" }
        near(0.325520833, Math.abs(t.actualDeflection.inInches), "0.5D + L")
        near(100.0 / 240.0, t.allowableDeflection.inInches, "L/240")
        assertTrue(t.basis!!, t.basis!!.contains("footnote d") && t.basis!!.contains("0.5 D + LL"))
        val one = evaluate(m, r, IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR, Options(creep = CreepBasis.OTHER_1_0D)))
        near(0.390625, defl(one, "Total Load (creep component)"), "1.0D + L")
        // the default stays the immediate service combinations (worst of D + L and D + 0.75L + 0.75S here is D + 0.75L + 0.75S)
        val imm = evaluate(m, r, IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR))
        near(0.130208333 + 0.75 * 0.260416667 + 0.75 * 0.1953125, defl(imm, "Total Load"), "immediate")
        assertTrue(imm.first { it.criterion.name == "Total Load" }.basis!!.contains("Governing service combination"))
        // roof live load: 0.5D + Lr, and the larger of L and Lr governs
        val rr = solve(m, mapOf(LoadCategory.DEAD to 10.0, LoadCategory.LIVE to 20.0, LoadCategory.ROOF_LIVE to 30.0))
        val roof = evaluate(m, rr, IbcDeflectionLimits.criteria(Edition.IBC_2015, Construction.ROOF_NONPLASTER, Options(creep = CreepBasis.DRY_WOOD_0_5D)))
        val tr = roof.first { it.criterion.name == "Total Load (creep component)" }
        near(0.5 * 0.130208333 + 30.0 * perLbIn, Math.abs(tr.actualDeflection.inInches), "0.5D + Lr")
        assertTrue(tr.basis!!, tr.basis!!.contains("RLL"))
        // dead load only: the creep component alone
        val dOnly = evaluate(m, solve(m, mapOf(LoadCategory.DEAD to 10.0)), IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR, Options(creep = CreepBasis.DRY_WOOD_0_5D)))
        near(0.5 * 0.130208333, defl(dOnly, "Total Load (creep component)"), "creep of D alone")
    }

    @Test
    fun `NDS 3_5_2 long-term deflection`() {
        val m = member()
        val r = solve(m, mapOf(LoadCategory.DEAD to 10.0, LoadCategory.LIVE to 20.0))
        // Kcr x D + L: 1.5 x 0.130208333 + 0.260416667 = 0.455729167 ; 2.0 x 0.130208333 + 0.260416667 = 0.520833333
        val dry = evaluate(m, r, IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR, Options(longTerm = NdsKcr.DRY_SEASONED)))
        near(0.455729167, defl(dry, "Long-Term Deflection (NDS 3.5.2)"), "1.5D + L")
        assertTrue(dry.first { it.criterion.name == "Long-Term Deflection (NDS 3.5.2)" }.basis!!.contains("NDS 3.5.2"))
        val wet = evaluate(m, r, IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR, Options(longTerm = NdsKcr.WET_OR_UNSEASONED)))
        near(0.520833333, defl(wet, "Long-Term Deflection (NDS 3.5.2)"), "2.0D + L")
        // both lines are present together with the code check
        assertEquals(listOf("Live Load", "Total Load", "Long-Term Deflection (NDS 3.5.2)"), dry.map { it.criterion.name })
    }

    @Test
    fun `cantilever doubling still applies to the generated criteria`() {
        val nodes = listOf(NodeBoundaryCondition.fixed(), NodeBoundaryCondition.free())
            .map { StructuralNode(id = UUID.randomUUID(), boundaryCondition = it) }
        val span = SpanGeometry(id = UUID.randomUUID(), length = 100.0.inches, startNodeId = nodes[0].id, endNodeId = nodes[1].id)
        val m = StructuralMember(nodes = nodes, spans = listOf(span))
        val cases = listOf(LoadCase("L", "Live", listOf<Load>(Load.UniformDistributedLoad(ForcePerLength(5.0), span.id, 0.0.inches, 100.0.inches, category = LoadCategory.LIVE))))
        val strength = LoadCombination(id = "s", name = "1.6L", methodology = DesignMethodology.LRFD, type = CombinationType.STRENGTH,
            equationText = "", factors = mapOf(LoadCategory.LIVE to 1.6), codeReference = "test")
        val r = MemberAnalysisSolver.solve(AnalysisConfig(member = m, loadCases = cases, combinations = listOf(strength),
            modulusOfElasticity = ElasticModulus(1_000_000.0), momentOfInertiaX = MomentOfInertia(100.0), crossSectionalArea = Area(10.0)))
        val res = evaluate(m, r, IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR))
        near(200.0 / 360.0, res.first { it.criterion.name == "Live Load" }.allowableDeflection.inInches, "2 x cantilever length / 360")
    }
}
