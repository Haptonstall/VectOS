package com.lz.solver.envelope

import com.lz.model.regulatory.LoadCategory
import com.lz.model.regulatory.codes.IbcDeflectionLimits
import com.lz.model.regulatory.codes.IbcDeflectionLimits.Construction
import com.lz.model.regulatory.codes.IbcDeflectionLimits.CreepBasis
import com.lz.model.regulatory.codes.IbcDeflectionLimits.Edition
import com.lz.model.regulatory.codes.IbcDeflectionLimits.NdsKcr
import com.lz.model.regulatory.codes.IbcDeflectionLimits.Options
import com.lz.model.regulatory.codes.IbcDeflectionLimits.WindBasis
import com.lz.model.regulatory.codes.ServiceabilityCriterion
import com.lz.model.regulatory.codes.ServiceabilityLimitType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * IBC Table 1604.3 criteria. Expected values are typed by hand from the table as confirmed for the 2015, 2018, 2021 and 2024
 * editions (limit denominators l/x; columns L or Lr | S or W | D + L), not read back from the object under test.
 *
 * Expected checks per row (category, limit type, denominator):
 *  - roofs: roof live (Lr), live (L, which may also be applied to a roof member), snow (S), wind (W), total (D + L)
 *  - floor: live, total
 *  - exterior walls: wind only
 *  - interior partitions: live only (horizontal partition load carried on the live category)
 *  - farm building, greenhouse: total only
 */
class IbcDeflectionLimitsTest {

    private data class Exp(val type: ServiceabilityLimitType, val category: LoadCategory?, val denominator: Int)

    private val live = ServiceabilityLimitType.LIVE_LOAD_DEFLECTION
    private val total = ServiceabilityLimitType.TOTAL_LOAD_DEFLECTION

    /** The table, hand-typed, in the order the checks are listed: roof live, live, snow, wind, total. */
    private val table: Map<Construction, List<Exp>> = mapOf(
        Construction.ROOF_PLASTER to listOf(
            Exp(live, LoadCategory.ROOF_LIVE, 360), Exp(live, LoadCategory.LIVE, 360), Exp(live, LoadCategory.SNOW, 360), Exp(live, LoadCategory.WIND, 360), Exp(total, null, 240)),
        Construction.ROOF_NONPLASTER to listOf(
            Exp(live, LoadCategory.ROOF_LIVE, 240), Exp(live, LoadCategory.LIVE, 240), Exp(live, LoadCategory.SNOW, 240), Exp(live, LoadCategory.WIND, 240), Exp(total, null, 180)),
        Construction.ROOF_NO_CEILING to listOf(
            Exp(live, LoadCategory.ROOF_LIVE, 180), Exp(live, LoadCategory.LIVE, 180), Exp(live, LoadCategory.SNOW, 180), Exp(live, LoadCategory.WIND, 180), Exp(total, null, 120)),
        Construction.FLOOR to listOf(
            Exp(live, LoadCategory.LIVE, 360), Exp(total, null, 240)),
        Construction.EXTERIOR_WALL_PLASTER to listOf(Exp(live, LoadCategory.WIND, 360)),
        Construction.EXTERIOR_WALL_BRITTLE to listOf(Exp(live, LoadCategory.WIND, 240)),
        Construction.EXTERIOR_WALL_FLEXIBLE to listOf(Exp(live, LoadCategory.WIND, 120)),
        Construction.PARTITION_PLASTER to listOf(Exp(live, LoadCategory.LIVE, 360)),
        Construction.PARTITION_BRITTLE to listOf(Exp(live, LoadCategory.LIVE, 240)),
        Construction.PARTITION_FLEXIBLE to listOf(Exp(live, LoadCategory.LIVE, 120)),
        Construction.FARM_BUILDING to listOf(Exp(total, null, 180)),
        Construction.GREENHOUSE to listOf(Exp(total, null, 120))
    )

    private fun summary(list: List<ServiceabilityCriterion>) =
        list.map { Exp(it.limitType, it.loadCategory, it.spanDenominator.toInt()) }

    private fun byCategory(list: List<ServiceabilityCriterion>, c: LoadCategory) = list.single { it.loadCategory == c }

    private fun totalOf(list: List<ServiceabilityCriterion>) = list.single { it.limitType == total && it.name != "Long-Term Deflection (NDS 3.5.2)" }

    private fun expectIllegalArgument(block: () -> Unit) {
        try {
            block()
            fail("expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // expected
        }
    }

    // ---- the 12 rows ----------------------------------------------------------------------------------------------------

    @Test
    fun allTwelveConstructionsAreCovered() {
        assertEquals(12, Construction.values().size)
        assertEquals(Construction.values().toSet(), table.keys)
    }

    @Test
    fun everyRowMatchesTheTableInEveryEdition() {
        for (e in Edition.values()) for ((c, expected) in table) {
            assertEquals("${e.label} ${c.label}", expected, summary(IbcDeflectionLimits.criteria(e, c)))
        }
    }

    @Test
    fun rowObjectMatchesTheTable() {
        // (L, S or W, D + L); null is a dash.
        val rows = mapOf(
            Construction.ROOF_PLASTER to Triple(360, 360, 240),
            Construction.ROOF_NONPLASTER to Triple(240, 240, 180),
            Construction.ROOF_NO_CEILING to Triple(180, 180, 120),
            Construction.FLOOR to Triple(360, null, 240),
            Construction.EXTERIOR_WALL_PLASTER to Triple(null, 360, null),
            Construction.EXTERIOR_WALL_BRITTLE to Triple(null, 240, null),
            Construction.EXTERIOR_WALL_FLEXIBLE to Triple(null, 120, null),
            Construction.PARTITION_PLASTER to Triple(360, null, null),
            Construction.PARTITION_BRITTLE to Triple(240, null, null),
            Construction.PARTITION_FLEXIBLE to Triple(120, null, null),
            Construction.FARM_BUILDING to Triple(null, null, 180),
            Construction.GREENHOUSE to Triple(null, null, 120)
        )
        for ((c, t) in rows) {
            val r = IbcDeflectionLimits.row(c)
            assertEquals(c.label, t.first, r.live)
            assertEquals(c.label, t.second, r.snowOrWind)
            assertEquals(c.label, t.third, r.deadPlusLive)
        }
    }

    @Test
    fun hasFlagsFollowTheTable() {
        val roofs = listOf(Construction.ROOF_PLASTER, Construction.ROOF_NONPLASTER, Construction.ROOF_NO_CEILING)
        val walls = listOf(Construction.EXTERIOR_WALL_PLASTER, Construction.EXTERIOR_WALL_BRITTLE, Construction.EXTERIOR_WALL_FLEXIBLE)
        val withTotal = roofs + listOf(Construction.FLOOR, Construction.FARM_BUILDING, Construction.GREENHOUSE)
        for (c in Construction.values()) {
            assertEquals(c.label + " wind", c in roofs || c in walls, IbcDeflectionLimits.hasWind(c))
            assertEquals(c.label + " snow", c in roofs, IbcDeflectionLimits.hasSnow(c))
            assertEquals(c.label + " total", c in withTotal, IbcDeflectionLimits.hasTotal(c))
        }
    }

    @Test
    fun roofsCheckBothRoofLiveAndLiveWithTheSameLimit() {
        for ((c, d) in listOf(Construction.ROOF_PLASTER to 360.0, Construction.ROOF_NONPLASTER to 240.0, Construction.ROOF_NO_CEILING to 180.0)) {
            val list = IbcDeflectionLimits.criteria(Edition.IBC_2018, c)
            assertEquals(c.label, d, byCategory(list, LoadCategory.ROOF_LIVE).spanDenominator, 0.0)
            assertEquals(c.label, d, byCategory(list, LoadCategory.LIVE).spanDenominator, 0.0)
            assertEquals("Live Load", byCategory(list, LoadCategory.LIVE).name)
        }
        // floors and partitions have only the live check
        assertEquals(0, IbcDeflectionLimits.criteria(Edition.IBC_2018, Construction.FLOOR).count { it.loadCategory == LoadCategory.ROOF_LIVE })
        assertEquals(0, IbcDeflectionLimits.criteria(Edition.IBC_2018, Construction.PARTITION_BRITTLE).count { it.loadCategory == LoadCategory.ROOF_LIVE })
    }

    @Test
    fun sustainedFractionIsCarriedOnTheLongTermLineOnly() {
        val o = Options(longTerm = NdsKcr.DRY_SEASONED, sustainedLiveFraction = 0.3)
        val list = IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR, o)
        assertEquals(0.3, list.single { it.name == "Long-Term Deflection (NDS 3.5.2)" }.sustainedLiveFraction, 0.0)
        assertTrue(list.single { it.name == "Long-Term Deflection (NDS 3.5.2)" }.description.contains("0.3 L"))
        for (k in list.filter { it.name != "Long-Term Deflection (NDS 3.5.2)" }) assertEquals(0.0, k.sustainedLiveFraction, 0.0)
        // default: all of the live load is short-term
        assertEquals(0.0, IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR, Options(longTerm = NdsKcr.DRY_SEASONED))
            .single { it.name == "Long-Term Deflection (NDS 3.5.2)" }.sustainedLiveFraction, 0.0)
        // the bounds are 0 and 1 inclusive
        IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR, Options(longTerm = NdsKcr.DRY_SEASONED, sustainedLiveFraction = 1.0))
        expectIllegalArgument { IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR, Options(sustainedLiveFraction = -0.1)) }
        expectIllegalArgument { IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR, Options(sustainedLiveFraction = 1.1)) }
    }

    @Test
    fun kcrFactorsAreThoseOfNds2024Section352() {
        assertEquals(listOf(1.5, 2.0), NdsKcr.values().map { it.factor })
    }

    @Test
    fun liveCheckUsesRoofLiveOnRoofsAndLiveElsewhere() {
        val roof = byCategory(IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.ROOF_NONPLASTER), LoadCategory.ROOF_LIVE)
        assertEquals("Roof Live Load", roof.name)
        val floor = byCategory(IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR), LoadCategory.LIVE)
        assertEquals("Live Load", floor.name)
    }

    @Test
    fun defaultsKeepScalesAtOneAndNoCreepFactor() {
        for (e in Edition.values()) for (c in Construction.values()) for (k in IbcDeflectionLimits.criteria(e, c)) {
            assertEquals(1.0, k.loadScale, 0.0)
            assertNull(k.creepDeadFactor)
            if (k.limitType == total) assertEquals("Total Load", k.name)
        }
    }

    @Test
    fun codeReferenceNamesEditionTableAndRow() {
        val k = IbcDeflectionLimits.criteria(Edition.IBC_2021, Construction.GREENHOUSE).single()
        assertEquals("IBC 2021 Table 1604.3, Greenhouse", k.codeReference)
    }

    @Test
    fun liveColumnHeadingDiffersBy2015() {
        assertTrue(IbcDeflectionLimits.criteria(Edition.IBC_2015, Construction.FLOOR).first().description.contains("(L column)"))
        for (e in listOf(Edition.IBC_2018, Edition.IBC_2021, Edition.IBC_2024))
            assertTrue(IbcDeflectionLimits.criteria(e, Construction.FLOOR).first().description.contains("(L or Lr column)"))
    }

    // ---- options --------------------------------------------------------------------------------------------------------

    @Test
    fun windScaleAppliesToWindCriterionOnly() {
        val o = Options(wind = WindBasis.COMPONENT_AND_CLADDING_0_42)
        for (c in listOf(Construction.ROOF_PLASTER, Construction.EXTERIOR_WALL_BRITTLE)) {
            val list = IbcDeflectionLimits.criteria(Edition.IBC_2015, c, o)
            for (k in list) assertEquals(if (k.loadCategory == LoadCategory.WIND) 0.42 else 1.0, k.loadScale, 0.0)
            assertTrue(list.any { it.loadCategory == LoadCategory.WIND })
        }
    }

    @Test
    fun tenYearWindIsAsEnteredButLabelled() {
        val k = byCategory(IbcDeflectionLimits.criteria(Edition.IBC_2021, Construction.ROOF_NONPLASTER, Options(wind = WindBasis.TEN_YEAR_MRI)), LoadCategory.WIND)
        assertEquals(1.0, k.loadScale, 0.0)
        assertTrue(k.description.contains("10-year"))
    }

    @Test
    fun snowFactorAppliesToSnowOnlyAnd2024Only() {
        val k = IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.ROOF_NO_CEILING, Options(snowAt0_7 = true))
        assertEquals(0.7, byCategory(k, LoadCategory.SNOW).loadScale, 0.0)
        assertEquals(1.0, byCategory(k, LoadCategory.WIND).loadScale, 0.0)
        assertEquals(1.0, byCategory(k, LoadCategory.ROOF_LIVE).loadScale, 0.0)
        assertTrue(byCategory(k, LoadCategory.SNOW).description.contains("footnote j"))
    }

    @Test
    fun snowFactorOnARowWithoutSnowChangesNothing() {
        assertEquals(
            IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR),
            IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR, Options(snowAt0_7 = true)))
    }

    @Test
    fun creepBasisSetsTheFactorOnTheTotalCheck() {
        val dry = totalOf(IbcDeflectionLimits.criteria(Edition.IBC_2018, Construction.FLOOR, Options(creep = CreepBasis.DRY_WOOD_0_5D)))
        assertEquals(0.5, dry.creepDeadFactor!!, 0.0)
        assertEquals(240.0, dry.spanDenominator, 0.0)
        assertEquals("Total Load (creep component)", dry.name)
        val other = totalOf(IbcDeflectionLimits.criteria(Edition.IBC_2018, Construction.FLOOR, Options(creep = CreepBasis.OTHER_1_0D)))
        assertEquals(1.0, other.creepDeadFactor!!, 0.0)
        val plain = totalOf(IbcDeflectionLimits.criteria(Edition.IBC_2018, Construction.FLOOR))
        assertNull(plain.creepDeadFactor)
        assertEquals("Total Load", plain.name)
    }

    @Test
    fun longTermLineUsesKcrAndTheRowsDeadPlusLiveLimit() {
        val list = IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.ROOF_NONPLASTER, Options(longTerm = NdsKcr.DRY_SEASONED))
        val lt = list.single { it.name == "Long-Term Deflection (NDS 3.5.2)" }
        assertEquals(1.5, lt.creepDeadFactor!!, 0.0)
        assertEquals(180.0, lt.spanDenominator, 0.0)
        assertEquals(total, lt.limitType)
        assertNull(lt.loadCategory)
        assertTrue(lt.codeReference!!.startsWith("NDS 3.5.2"))
        val wet = IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR, Options(longTerm = NdsKcr.WET_OR_UNSEASONED))
            .single { it.name == "Long-Term Deflection (NDS 3.5.2)" }
        assertEquals(2.0, wet.creepDeadFactor!!, 0.0)
        assertEquals(240.0, wet.spanDenominator, 0.0)
        // the immediate total check stays beside it
        assertEquals(2, list.count { it.limitType == total })
    }

    @Test
    fun longTermLineIsAbsentWhereTheRowHasNoDeadPlusLiveLimit() {
        for (c in listOf(Construction.EXTERIOR_WALL_FLEXIBLE, Construction.PARTITION_BRITTLE)) {
            val list = IbcDeflectionLimits.criteria(Edition.IBC_2024, c, Options(longTerm = NdsKcr.DRY_SEASONED))
            assertTrue(list.none { it.limitType == total })
        }
    }

    // ---- edition availability and errors -----------------------------------------------------------------------------------

    @Test
    fun windBasesByEdition() {
        assertEquals(listOf(WindBasis.AS_ENTERED, WindBasis.COMPONENT_AND_CLADDING_0_42), IbcDeflectionLimits.availableWindBases(Edition.IBC_2015))
        assertEquals(listOf(WindBasis.AS_ENTERED, WindBasis.COMPONENT_AND_CLADDING_0_42), IbcDeflectionLimits.availableWindBases(Edition.IBC_2018))
        assertEquals(WindBasis.values().toList(), IbcDeflectionLimits.availableWindBases(Edition.IBC_2021))
        assertEquals(WindBasis.values().toList(), IbcDeflectionLimits.availableWindBases(Edition.IBC_2024))
    }

    @Test
    fun snowFactorOnlyIn2024() {
        assertEquals(listOf(false, false, false, true), Edition.values().map { IbcDeflectionLimits.snowFactorAvailable(it) })
    }

    @Test
    fun unavailableOptionsAreRejected() {
        expectIllegalArgument { IbcDeflectionLimits.criteria(Edition.IBC_2018, Construction.FLOOR, Options(wind = WindBasis.TEN_YEAR_MRI)) }
        expectIllegalArgument { IbcDeflectionLimits.criteria(Edition.IBC_2015, Construction.FLOOR, Options(wind = WindBasis.TEN_YEAR_MRI)) }
        expectIllegalArgument { IbcDeflectionLimits.criteria(Edition.IBC_2021, Construction.ROOF_PLASTER, Options(snowAt0_7 = true)) }
        expectIllegalArgument { IbcDeflectionLimits.criteria(Edition.IBC_2018, Construction.ROOF_PLASTER, Options(snowAt0_7 = true)) }
        // available ones do not throw
        IbcDeflectionLimits.criteria(Edition.IBC_2021, Construction.ROOF_PLASTER, Options(wind = WindBasis.TEN_YEAR_MRI))
        IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.ROOF_PLASTER, Options(snowAt0_7 = true))
    }

    @Test
    fun sanitizeDropsOnlyWhatTheEditionLacks() {
        val all = Options(WindBasis.TEN_YEAR_MRI, true, CreepBasis.DRY_WOOD_0_5D, NdsKcr.WET_OR_UNSEASONED)
        assertEquals(Options(WindBasis.AS_ENTERED, false, CreepBasis.DRY_WOOD_0_5D, NdsKcr.WET_OR_UNSEASONED), IbcDeflectionLimits.sanitize(Edition.IBC_2015, all))
        assertEquals(Options(WindBasis.AS_ENTERED, false, CreepBasis.DRY_WOOD_0_5D, NdsKcr.WET_OR_UNSEASONED), IbcDeflectionLimits.sanitize(Edition.IBC_2018, all))
        assertEquals(Options(WindBasis.TEN_YEAR_MRI, false, CreepBasis.DRY_WOOD_0_5D, NdsKcr.WET_OR_UNSEASONED), IbcDeflectionLimits.sanitize(Edition.IBC_2021, all))
        assertEquals(all, IbcDeflectionLimits.sanitize(Edition.IBC_2024, all))
        val c42 = Options(wind = WindBasis.COMPONENT_AND_CLADDING_0_42)
        assertEquals(c42, IbcDeflectionLimits.sanitize(Edition.IBC_2015, c42))
        // a sanitized set is always accepted by criteria()
        for (e in Edition.values()) IbcDeflectionLimits.criteria(e, Construction.ROOF_PLASTER, IbcDeflectionLimits.sanitize(e, all))
    }

    // ---- recognize ---------------------------------------------------------------------------------------------------

    @Test
    fun recognizeRoundTripsEveryRowAndEdition() {
        for (e in Edition.values()) for (c in Construction.values()) {
            val s = IbcDeflectionLimits.recognize(IbcDeflectionLimits.criteria(e, c))
            assertNotNull("${e.label} ${c.label}", s)
            assertEquals(e, s!!.edition)
            assertEquals(c, s.construction)
            assertEquals(Options(), s.options)
        }
    }

    @Test
    fun recognizeRoundTripsOptionsThatChangeTheOutput() {
        val cases = listOf(
            Triple(Edition.IBC_2015, Construction.ROOF_NONPLASTER, Options(wind = WindBasis.COMPONENT_AND_CLADDING_0_42)),
            Triple(Edition.IBC_2021, Construction.EXTERIOR_WALL_PLASTER, Options(wind = WindBasis.TEN_YEAR_MRI)),
            Triple(Edition.IBC_2024, Construction.ROOF_NO_CEILING, Options(WindBasis.COMPONENT_AND_CLADDING_0_42, true, CreepBasis.DRY_WOOD_0_5D, NdsKcr.DRY_SEASONED)),
            Triple(Edition.IBC_2018, Construction.FLOOR, Options(creep = CreepBasis.OTHER_1_0D)),
            Triple(Edition.IBC_2024, Construction.GREENHOUSE, Options(longTerm = NdsKcr.WET_OR_UNSEASONED)),
            Triple(Edition.IBC_2024, Construction.ROOF_NONPLASTER, Options(longTerm = NdsKcr.DRY_SEASONED, sustainedLiveFraction = 0.3))
        )
        for ((e, c, o) in cases) {
            val s = IbcDeflectionLimits.recognize(IbcDeflectionLimits.criteria(e, c, o))
            assertEquals(Triple(e, c, o), Triple(s!!.edition, s.construction, s.options))
        }
    }

    @Test
    fun recognizeReturnsAnEquivalentSelectionWhereAnOptionHasNoEffect() {
        // snow factor and 10-year wind do nothing on a floor, so any selection that regenerates the same criteria is correct
        val generated = IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR, Options(snowAt0_7 = true, wind = WindBasis.TEN_YEAR_MRI))
        val s = IbcDeflectionLimits.recognize(generated)!!
        assertEquals(generated, IbcDeflectionLimits.criteria(s.edition, s.construction, s.options))
    }

    @Test
    fun recognizeRejectsEditedOrForeignCriteria() {
        val base = IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.ROOF_NONPLASTER)
        assertNull(IbcDeflectionLimits.recognize(emptyList()))
        assertNull(IbcDeflectionLimits.recognize(base.drop(1)))
        assertNull(IbcDeflectionLimits.recognize(base.mapIndexed { i, k -> if (i == 0) k.copy(spanDenominator = 300.0) else k }))
        assertNull(IbcDeflectionLimits.recognize(base.mapIndexed { i, k -> if (i == 1) k.copy(loadScale = 0.5) else k }))
        assertNull(IbcDeflectionLimits.recognize(base.map { it.copy(codeReference = null) }))
        val custom = listOf(ServiceabilityCriterion(live, "Live Load", LoadCategory.LIVE, 360.0, "L/360 live load"))
        assertNull(IbcDeflectionLimits.recognize(custom))
        // a stored fraction outside 0..1 is not a generated set (and must not throw)
        val lt = IbcDeflectionLimits.criteria(Edition.IBC_2024, Construction.FLOOR, Options(longTerm = NdsKcr.DRY_SEASONED, sustainedLiveFraction = 0.5))
        assertNull(IbcDeflectionLimits.recognize(lt.map { if (it.sustainedLiveFraction > 0.0) it.copy(sustainedLiveFraction = 1.5) else it }))
        // a reference naming an unknown edition or row
        assertNull(IbcDeflectionLimits.recognize(base.map { it.copy(codeReference = "IBC 2030 Table 1604.3, Floor members") }))
        assertNull(IbcDeflectionLimits.recognize(base.map { it.copy(codeReference = "IBC 2024 Table 1604.3, Bridge") }))
    }
}
