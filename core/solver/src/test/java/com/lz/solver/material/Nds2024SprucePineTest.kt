package com.lz.solver.material

import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

/**
 * Spruce Pine derivation (Table 4B footnote 3, Table 4D footnote 2). Expected values are worked by hand from the printed Mixed
 * Southern Pine rows: multiply by 0.78 / 0.78 / 0.98 / 0.73 / 0.78 / 0.82, then round as the footnote says.
 */
class Nds2024SprucePineTest {

    private fun list(v: Nds2024SprucePine.Values) = listOf(v.fb, v.ft, v.fv, v.fcPerp, v.fc, v.e, v.eMin)

    @Test
    fun `Table 4B Mixed Southern Pine rows`() {
        val w24 = "2\" - 4\" wide"
        // Select Structural 2050/1200/175/565/1800/1.6M/580k:
        //   1599.00 -> 1550 ; 936.00 -> 925 (below 1,000: multiples of 25) ; 171.50 -> 170 ; 412.45 -> 410 ; 1404.00 -> 1400 ;
        //   1,312,000 -> 1,300,000 ; 475,600 -> 480,000
        assertEquals(listOf(1550, 925, 170, 410, 1400, 1_300_000, 480_000), list(Nds2024SprucePine.from4B("Select Structural", w24)))
        assertEquals(listOf(1100, 675, 170, 410, 1250, 1_200_000, 450_000), list(Nds2024SprucePine.from4B("No.1", w24)))
        assertEquals(listOf(850, 525, 170, 410, 1100, 1_100_000, 420_000), list(Nds2024SprucePine.from4B("No.2", w24)))
        assertEquals(listOf(500, 300, 170, 410, 650, 1_000_000, 360_000), list(Nds2024SprucePine.from4B("No.3 and Stud", w24)))
        assertEquals(listOf(675, 375, 170, 410, 1200, 1_100_000, 390_000), list(Nds2024SprucePine.from4B("Construction", "4\" wide")))
        assertEquals(listOf(175, 75, 170, 410, 650, 900_000, 330_000), list(Nds2024SprucePine.from4B("Utility", "4\" wide")))
        assertEquals(listOf(1400, 850, 170, 410, 1300, 1_300_000, 480_000), list(Nds2024SprucePine.from4B("Select Structural", "5\" - 6\" wide")))
        // No.1, 5"-6": 1014.00 -> 1000 (1,000 or greater: multiples of 50) ; 585.00 -> 575 ; 1209.00 -> 1200 ; 1,230,000 -> 1,200,000 ; 451,000 -> 450,000
        assertEquals(listOf(1000, 575, 170, 410, 1200, 1_200_000, 450_000), list(Nds2024SprucePine.from4B("No.1", "5\" - 6\" wide")))
    }

    @Test
    fun `rounding rules`() {
        // 1282 x 0.78 = 999.96 is below 1,000: down to a multiple of 25 -> 975 ; 1283 x 0.78 = 1000.74: down to a multiple of 50 -> 1000
        assertEquals(975, Nds2024SprucePine.fromMixedSouthernPine(1282, 1282, 175, 565, 1282, 1_000_000, 400_000).fb)
        assertEquals(975, Nds2024SprucePine.fromMixedSouthernPine(1282, 1282, 175, 565, 1282, 1_000_000, 400_000).fc)
        assertEquals(1000, Nds2024SprucePine.fromMixedSouthernPine(1283, 1283, 175, 565, 1283, 1_000_000, 400_000).ft)
        // Fv, Fc-perp: next lower multiple of 5. 200 x 0.98 = 196 -> 195 ; 200 x 0.73 = 146 -> 145 ; 175 x 0.98 = 171.5 -> 170
        val a = Nds2024SprucePine.fromMixedSouthernPine(1000, 1000, 200, 200, 1000, 1_000_000, 400_000)
        assertEquals(195, a.fv)
        assertEquals(145, a.fcPerp)
        // E rounds to the nearest 100,000: 1,500,000 x 0.82 = 1,230,000 -> 1,200,000 ; 1,700,000 x 0.82 = 1,394,000 -> 1,400,000
        assertEquals(1_200_000, Nds2024SprucePine.fromMixedSouthernPine(1000, 1000, 175, 565, 1000, 1_500_000, 400_000).e)
        assertEquals(1_400_000, Nds2024SprucePine.fromMixedSouthernPine(1000, 1000, 175, 565, 1000, 1_700_000, 400_000).e)
        // Emin rounds to the nearest 10,000, a tie upward: 250,000 x 0.82 = 205,000 -> 210,000 ; 400,000 x 0.82 = 328,000 -> 330,000
        assertEquals(210_000, Nds2024SprucePine.fromMixedSouthernPine(1000, 1000, 175, 565, 1000, 1_000_000, 250_000).eMin)
        assertEquals(330_000, Nds2024SprucePine.fromMixedSouthernPine(1000, 1000, 175, 565, 1000, 1_000_000, 400_000).eMin)
    }

    @Test
    fun `Table 4D Mixed Southern Pine rows`() {
        // Mixed Southern Pine No.1 (5x5 and larger) 1350/900/165/375/800/1.3M/470k:
        //   1053 -> 1050 ; 702 -> 700 ; 161.70 -> 160 ; 273.75 -> 270 ; 624 -> 600 ; 1,066,000 -> 1,100,000 ; 385,400 -> 390,000
        assertEquals(listOf(1050, 700, 160, 270, 600, 1_100_000, 390_000), list(Nds2024SprucePine.from4D("No.1")))
    }

    @Test
    fun `rows that are not printed are blocked`() {
        try { Nds2024SprucePine.from4B("Dense Select Structural", "2\" - 4\" wide"); fail("expected block") } catch (e: CodeDataBlockedException) { }
        try { Nds2024SprucePine.from4D("Not A Grade"); fail("expected block") } catch (e: CodeDataBlockedException) { }
    }
}
