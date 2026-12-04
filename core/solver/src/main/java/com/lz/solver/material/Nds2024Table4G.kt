package com.lz.solver.material

/**
 * NDS 2024 Supplement, Table 4G: Reference Design Values for Multi-Species and Country Grademarked Visually Graded
 * Dimension Lumber (2" - 4" thick). Values are in psi (E and Emin in 10^6 psi, as printed), for normal load duration
 * and dry service conditions. Extracted from the PDF's positioned words (the pages are printed rotated) and
 * independently from the content-stream order of the text; both agree on all 380 grade rows (47 value groups). The
 * stamping text, agency, size classification, specific gravity and notes come from the printed merged cells and were
 * attributed by position (each attribution uniquely determined).
 *
 * Structure: a [Group] is one set of values shared by one or more [Stamping]s. A stamping is one printed black-bar
 * entry: (1) the label stamped on the lumber, (2) the intended mix of species and countries, (3) the grading rules
 * agency (footnote 3). Several stampings that have identical values are printed above one set of values, and one
 * agency cell can span several stampings, so [Stamping.gradingRulesAgencies] is the agency cell the stamping falls
 * under. [Group.note] is the printed note giving the species and commercial grades in Tables 4A, 4B or 4F whose
 * minimum values these are (footnote 2: for each combination stamp the lowest value of every element across the
 * listed species and regions is tabulated). Printed typography differences were normalized: the non-breaking
 * hyphens in the notes are plain hyphens, and a hyphenated line break is joined.
 *
 * Grades are as printed; "No. 1 & Btr" appears only in the groups that print it (9 rows instead of 8). The size
 * classification is the printed merged cell: "2" & wider" for Select Structural, No. 1 & Btr, No. 1, No. 2, No. 3 and
 * Stud, and "2" - 4" wide" for Construction, Standard and Utility. Specific gravity G is one value per group
 * (footnote 4: oven-dry basis). [Group.footnotes] holds footnote numbers printed on the group: 5 marks "SCOTS PINE
 * from GERMANY", which does not include the states of Baden-Wurttemberg and Saarland. Footnote 1 (use of dry
 * dressed sizes) and the Table 4G Adjustment Factors page (the same factors as Table 4A: Cr, Cfu, CM and CF with
 * the same shading note) are NOT part of this data.
 *
 * One printed label carries a small superscript letter that is not part of its text and is kept in
 * [Stamping.superscripts]: the third stamping of the Spruce-Pine-Fir (South) group on page 73 of the
 * Supplement (label "SPF / SPF"), whose "s" is printed above the slash.
 *
 * This is source data only: NDS 2024 stays blocked for these stampings (see [NdsCodeData]); none of this table is
 * connected to the design code.
 */
object Nds2024Table4G {

    data class Stamping(
        /** The label stamped on the lumber, as printed. */
        val label: String,
        /** The intended mix of species and countries, as printed. */
        val description: String,
        /** Agencies of the printed agency cell this stamping falls under. */
        val gradingRulesAgencies: List<String>,
        /** Small superscript letters printed on the label, if any. */
        val superscripts: List<String>
    )

    data class Row(
        val grade: String,
        val sizeClassification: String,
        val fb: Int,
        val ft: Int,
        val fv: Int,
        val fcPerp: Int,
        val fc: Int,
        /** Modulus of elasticity in 10^6 psi, as printed. */
        val e: Double,
        /** Minimum modulus of elasticity in 10^6 psi, as printed. */
        val eMin: Double
    ) {
        val ePsi: Int get() = Math.round(e * 1_000_000.0).toInt()
        val eMinPsi: Int get() = Math.round(eMin * 1_000_000.0).toInt()
    }

    data class Group(
        val stampings: List<Stamping>,
        val note: String,
        val footnotes: List<Int>,
        val specificGravity: Double,
        val rows: List<Row>
    )

    val groups: List<Group> = listOf(
        Group(
            stampings = listOf(
                Stamping("As-N Spr-Sc P (I) AUS ROM UKR", "AUSTRIAN SPRUCE from AUSTRIA, NORWAY SPRUCE & SCOTS PINE from AUSTRIA, ROMANIA, & UKRAINE", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: AUSTRIAN SPRUCE from AUSTRIA & THE CZECH REPUBLIC; NORWAY SPRUCE from ROMANIA & UKRAINE; SCOTS PINE from AUSTRIA & THE CZECH REPUBLIC, ROMANIA, & UKRAINE",
            footnotes = listOf(),
            specificGravity = 0.38,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1250, 575, 100, 260, 1200, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 850, 375, 100, 260, 1050, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 725, 325, 100, 260, 950, 1.2, 0.44),
                Row("No. 3", "2\" & wider", 425, 200, 100, 260, 550, 1.1, 0.4),
                Row("Stud", "2\" & wider", 575, 250, 100, 260, 600, 1.1, 0.4),
                Row("Construction", "2\" - 4\" wide", 850, 375, 100, 260, 1200, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 475, 200, 100, 260, 1000, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 225, 100, 100, 260, 650, 1.0, 0.37)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("AS-Sc P (I) AUS", "AUSTRIAN SPRUCE & SCOTS PINE from AUSTRIA", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: AUSTRIAN SPRUCE from AUSTRIA & THE CZECH REPUBLIC; SCOTS PINE from AUSTRIA & THE CZECH REPUBLIC, ROMANIA, & UKRAINE",
            footnotes = listOf(),
            specificGravity = 0.43,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1300, 600, 135, 260, 1200, 1.7, 0.62),
                Row("No. 1", "2\" & wider", 900, 400, 135, 260, 1050, 1.6, 0.58),
                Row("No. 2", "2\" & wider", 775, 350, 135, 260, 1000, 1.4, 0.51),
                Row("No. 3", "2\" & wider", 450, 200, 135, 260, 575, 1.3, 0.47),
                Row("Stud", "2\" & wider", 600, 275, 135, 260, 625, 1.3, 0.47),
                Row("Construction", "2\" - 4\" wide", 875, 400, 135, 260, 1200, 1.3, 0.47),
                Row("Standard", "2\" - 4\" wide", 500, 225, 135, 260, 1000, 1.2, 0.44),
                Row("Utility", "2\" - 4\" wide", 225, 100, 135, 260, 675, 1.1, 0.4)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("AS/NSPR/SCOTP(I)AUS/GER", "AUSTRIAN SPRUCE from AUSTRIA, NORWAY SPRUCE & SCOTS PINE from AUSTRIA & GERMANY", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: AUSTRIAN SPRUCE from AUSTRIA & THE CZECH REPUBLIC; NORWAY SPRUCE from GERMANY, NE FRANCE, & SWITZERLAND; SCOTS PINE from AUSTRIA & THE CZECH REPUBLIC, ROMANIA, & UKRAINE; SCOTS PINE from GERMANY",
            footnotes = listOf(5),
            specificGravity = 0.42,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1200, 550, 135, 260, 1200, 1.6, 0.58),
                Row("No. 1", "2\" & wider", 800, 375, 135, 260, 1050, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 700, 325, 135, 260, 950, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 400, 175, 135, 260, 550, 1.0, 0.37),
                Row("Stud", "2\" & wider", 550, 250, 135, 260, 600, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 800, 375, 135, 260, 1150, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 450, 200, 135, 260, 975, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 225, 100, 135, 260, 625, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("DF/DF-N", "DOUGLAS FIR & DOUGLAS FIR (NORTH)", listOf("TP"), listOf()),
                Stamping("DF-L/DF-L(N)", "DOUGLAS FIR-LARCH & DOUGLAS FIR-LARCH (NORTH)", listOf("PLIB", "WWPA"), listOf()),
                Stamping("DF-L/DF(N)", "DOUGLAS FIR-LARCH & DOUGLAS FIR (NORTH)", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A: DOUGLAS FIR-LARCH & DOUGLAS FIR-LARCH (NORTH)",
            footnotes = listOf(),
            specificGravity = 0.49,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1350, 825, 180, 625, 1700, 1.9, 0.69),
                Row("No. 1 & Btr", "2\" & wider", 1150, 750, 180, 625, 1550, 1.8, 0.66),
                Row("No. 1", "2\" & wider", 850, 500, 180, 625, 1400, 1.6, 0.58),
                Row("No. 2", "2\" & wider", 850, 500, 180, 625, 1350, 1.6, 0.58),
                Row("No. 3", "2\" & wider", 475, 300, 180, 625, 775, 1.4, 0.51),
                Row("Stud", "2\" & wider", 650, 400, 180, 625, 850, 1.4, 0.51),
                Row("Construction", "2\" - 4\" wide", 950, 575, 180, 625, 1650, 1.5, 0.55),
                Row("Standard", "2\" - 4\" wide", 525, 325, 180, 625, 1400, 1.4, 0.51),
                Row("Utility", "2\" - 4\" wide", 250, 150, 180, 625, 900, 1.3, 0.47)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("D Fir-L-HF", "DOUGLAS FIR-LARCH & HEM-FIR from U.S.", listOf("PLIB"), listOf()),
                Stamping("DF-HF", "DOUGLAS FIR & HEM-FIR from U.S.", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A: DOUGLAS FIR-LARCH; HEM-FIR",
            footnotes = listOf(),
            specificGravity = 0.43,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1400, 925, 150, 405, 1500, 1.6, 0.58),
                Row("No. 1 & Btr", "2\" & wider", 1100, 725, 150, 405, 1350, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 975, 625, 150, 405, 1350, 1.5, 0.55),
                Row("No. 2", "2\" & wider", 850, 525, 150, 405, 1300, 1.3, 0.47),
                Row("No. 3", "2\" & wider", 500, 300, 150, 405, 725, 1.2, 0.44),
                Row("Stud", "2\" & wider", 675, 400, 150, 405, 800, 1.2, 0.44),
                Row("Construction", "2\" - 4\" wide", 975, 600, 150, 405, 1550, 1.3, 0.47),
                Row("Standard", "2\" - 4\" wide", 550, 325, 150, 405, 1300, 1.2, 0.44),
                Row("Utility", "2\" - 4\" wide", 250, 150, 150, 405, 850, 1.1, 0.4)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("DF-HF-SPF", "DOUGLAS FIR, HEM-FIR & SPRUCE-PINE-FIR from NORTH AMERICA", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A: DOUGLAS FIR-LARCH; HEM-FIR; SPRUCE-PINE-FIR",
            footnotes = listOf(),
            specificGravity = 0.42,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1250, 700, 135, 405, 1400, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 875, 450, 135, 405, 1150, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 850, 450, 135, 405, 1150, 1.3, 0.47),
                Row("No. 3", "2\" & wider", 500, 250, 135, 405, 650, 1.2, 0.44),
                Row("Stud", "2\" & wider", 675, 350, 135, 405, 725, 1.2, 0.44),
                Row("Construction", "2\" - 4\" wide", 975, 500, 135, 405, 1400, 1.3, 0.47),
                Row("Standard", "2\" - 4\" wide", 550, 275, 135, 405, 1150, 1.2, 0.44),
                Row("Utility", "2\" - 4\" wide", 250, 125, 135, 405, 750, 1.1, 0.4)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("DF-HF-SPF(S)", "DOUGLAS FIR, HEM-FIR & SPRUCE-PINE-FIR (SOUTH) from U.S.", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A: DOUGLAS FIR-LARCH; HEM-FIR; SPRUCE-PINE-FIR (SOUTH)",
            footnotes = listOf(),
            specificGravity = 0.36,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1300, 575, 135, 335, 1200, 1.3, 0.47),
                Row("No. 1", "2\" & wider", 875, 400, 135, 335, 1050, 1.2, 0.44),
                Row("No. 2", "2\" & wider", 775, 350, 135, 335, 1000, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 450, 200, 135, 335, 575, 1.0, 0.37),
                Row("Stud", "2\" & wider", 600, 275, 135, 335, 625, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 875, 400, 135, 335, 1200, 1.0, 0.37),
                Row("Standard", "2\" - 4\" wide", 500, 225, 135, 335, 1000, 0.9, 0.33),
                Row("Utility", "2\" - 4\" wide", 225, 100, 135, 335, 675, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("D Fir-SPF", "DOUGLAS FIR & SPRUCE-PINE-FIR from NORTH AMERICA", listOf("PLIB"), listOf()),
                Stamping("DF-L-SPF", "DOUGLAS FIR-LARCH & SPRUCE-PINE-FIR from NORTH AMERICA", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A: DOUGLAS FIR-LARCH; SPRUCE-PINE-FIR",
            footnotes = listOf(),
            specificGravity = 0.42,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1250, 700, 135, 425, 1400, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 875, 450, 135, 425, 1150, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 875, 450, 135, 425, 1150, 1.4, 0.51),
                Row("No. 3", "2\" & wider", 500, 250, 135, 425, 650, 1.2, 0.44),
                Row("Stud", "2\" & wider", 675, 350, 135, 425, 725, 1.2, 0.44),
                Row("Construction", "2\" - 4\" wide", 1000, 500, 135, 425, 1400, 1.3, 0.47),
                Row("Standard", "2\" - 4\" wide", 550, 275, 135, 425, 1150, 1.2, 0.44),
                Row("Utility", "2\" - 4\" wide", 275, 125, 135, 425, 750, 1.1, 0.4)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("DF-N Spr (I) N FRA", "DOUGLAS FIR & NORWAY SPRUCE from NORTHERN FRANCE", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: DOUGLAS FIR from FRANCE & GERMANY; NORWAY SPRUCE from GERMANY, NE FRANCE, & SWITZERLAND",
            footnotes = listOf(),
            specificGravity = 0.42,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1200, 550, 170, 355, 1200, 1.6, 0.58),
                Row("No. 1", "2\" & wider", 825, 375, 170, 355, 1050, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 725, 325, 170, 355, 950, 1.2, 0.44),
                Row("No. 3", "2\" & wider", 425, 200, 170, 355, 550, 1.1, 0.4),
                Row("Stud", "2\" & wider", 575, 250, 170, 355, 600, 1.1, 0.4),
                Row("Construction", "2\" - 4\" wide", 825, 375, 170, 355, 1200, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 475, 200, 170, 355, 975, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 225, 100, 170, 355, 650, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("DF/NSPR/SCOTP(I)GER/ROM/SW/UKR", "DOUGLAS FIR from GERMANY, NORWAY SPRUCE & SCOTS PINE from GERMANY , ROMANIA, SWEDEN, or UKRAINE", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: DOUGLAS FIR from FRANCE & GERMANY; NORWAY SPRUCE from GERMANY, NE FRANCE, & SWITZERLAND; NORWAY SPRUCE from ROMANIA & UKRAINE; NORWAY SPRUCE from SWEDEN; SCOTS PINE from AUSTRIA & THE CZECH REPUBLIC, ROMANIA, & UKRAINE; SCOTS PINE from GERMANY ; SCOTS PINE from SWEDEN",
            footnotes = listOf(5),
            specificGravity = 0.38,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1200, 550, 100, 270, 1200, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 800, 375, 100, 270, 1000, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 625, 275, 100, 270, 825, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 375, 175, 100, 270, 500, 1.0, 0.37),
                Row("Stud", "2\" & wider", 500, 225, 100, 270, 550, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 725, 325, 100, 270, 1100, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 400, 175, 100, 270, 900, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 200, 75, 100, 270, 600, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("DF/NSPR/SCOTP(I)GER", "DOUGLAS FIR, NORWAY SPRUCE, & SCOTS PINE from GERMANY", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: DOUGLAS FIR from FRANCE & GERMANY; NORWAY SPRUCE from GERMANY, NE FRANCE, & SWITZERLAND; SCOTS PINE from GERMANY",
            footnotes = listOf(5),
            specificGravity = 0.42,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1200, 550, 160, 355, 1200, 1.6, 0.58),
                Row("No. 1", "2\" & wider", 800, 375, 160, 355, 1050, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 700, 325, 160, 355, 950, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 400, 175, 160, 355, 550, 1.0, 0.37),
                Row("Stud", "2\" & wider", 550, 250, 160, 355, 600, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 800, 375, 160, 355, 1150, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 450, 200, 160, 355, 975, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 225, 100, 160, 355, 625, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("ES-LP", "ENGELMANN SPRUCE & LODGEPOLE PINE from NORTH AMERICA", listOf("PLIB", "WWPA"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A: SPRUCE-PINE-FIR (SOUTH)",
            footnotes = listOf(),
            specificGravity = 0.36,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1300, 575, 135, 335, 1200, 1.3, 0.47),
                Row("No. 1", "2\" & wider", 875, 400, 135, 335, 1050, 1.2, 0.44),
                Row("No. 2", "2\" & wider", 775, 350, 135, 335, 1000, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 450, 200, 135, 335, 575, 1.0, 0.37),
                Row("Stud", "2\" & wider", 600, 275, 135, 335, 625, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 875, 400, 135, 335, 1200, 1.0, 0.37),
                Row("Standard", "2\" - 4\" wide", 500, 225, 135, 335, 1000, 0.9, 0.33),
                Row("Utility", "2\" - 4\" wide", 225, 100, 135, 335, 675, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("ES-LP-AF", "ENGELMANN SPRUCE, LODGEPOLE PINE & SUBALPINE FIR from U.S.", listOf("PLIB", "WWPA"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A: SPRUCE-PINE-FIR (SOUTH); WESTERN WOODS",
            footnotes = listOf(),
            specificGravity = 0.36,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 900, 400, 135, 335, 1050, 1.2, 0.44),
                Row("No. 1", "2\" & wider", 675, 300, 135, 335, 950, 1.1, 0.37),
                Row("No. 2", "2\" & wider", 675, 300, 135, 335, 900, 1.0, 0.37),
                Row("No. 3", "2\" & wider", 375, 175, 135, 335, 525, 0.9, 0.33),
                Row("Stud", "2\" & wider", 525, 225, 135, 335, 575, 0.9, 0.33),
                Row("Construction", "2\" - 4\" wide", 775, 350, 135, 335, 1100, 1.0, 0.33),
                Row("Standard", "2\" - 4\" wide", 425, 200, 135, 335, 925, 0.9, 0.29),
                Row("Utility", "2\" - 4\" wide", 200, 100, 135, 335, 600, 0.8, 0.29)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("HF/DF-N/SPF/SPF-S", "HEM-FIR, DOUGLAS FIR (NORTH), SPRUCE-PINE-FIR & SPRUCE-PINE-FIR (SOUTH) from NORTH AMERICA", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A: HEM-FIR; DOUGLAS FIR-LARCH (NORTH); SPRUCE-PINE-FIR; SPRUCE-PINE-FIR (SOUTH)",
            footnotes = listOf(),
            specificGravity = 0.36,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1250, 575, 135, 335, 1200, 1.3, 0.47),
                Row("No. 1", "2\" & wider", 850, 400, 135, 335, 1050, 1.2, 0.44),
                Row("No. 2", "2\" & wider", 775, 350, 135, 335, 1000, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 450, 200, 135, 335, 575, 1.0, 0.37),
                Row("Stud", "2\" & wider", 600, 275, 135, 335, 625, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 875, 400, 135, 335, 1200, 1.0, 0.37),
                Row("Standard", "2\" - 4\" wide", 500, 225, 135, 335, 1000, 0.9, 0.33),
                Row("Utility", "2\" - 4\" wide", 225, 100, 135, 335, 675, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("HF/HF(N)", "HEM-FIR & HEM-FIR (NORTH) from NORTH AMERICA", listOf("PLIB", "WWPA"), listOf()),
                Stamping("HF/HF-N", "HEM-FIR & HEM-FIR (NORTH) from NORTH AMERICA", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A: HEM-FIR; HEM-FIR (NORTH)",
            footnotes = listOf(),
            specificGravity = 0.43,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1300, 775, 145, 405, 1500, 1.6, 0.58),
                Row("No. 1 & Btr", "2\" & wider", 1100, 725, 145, 405, 1350, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 975, 575, 145, 405, 1350, 1.5, 0.55),
                Row("No. 2", "2\" & wider", 850, 525, 145, 405, 1300, 1.3, 0.47),
                Row("No. 3", "2\" & wider", 500, 300, 145, 405, 725, 1.2, 0.44),
                Row("Stud", "2\" & wider", 675, 400, 145, 405, 800, 1.2, 0.44),
                Row("Construction", "2\" - 4\" wide", 975, 600, 145, 405, 1550, 1.3, 0.47),
                Row("Standard", "2\" - 4\" wide", 550, 325, 145, 405, 1300, 1.2, 0.44),
                Row("Utility", "2\" - 4\" wide", 250, 150, 145, 405, 850, 1.1, 0.4)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("HF-SS", "HEM-FIR & SITKA SPRUCE from U.S.", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A: HEM-FIR; SPRUCE-PINE-FIR (SOUTH)",
            footnotes = listOf(),
            specificGravity = 0.36,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1300, 575, 135, 335, 1200, 1.3, 0.47),
                Row("No. 1", "2\" & wider", 875, 400, 135, 335, 1050, 1.2, 0.44),
                Row("No. 2", "2\" & wider", 775, 350, 135, 335, 1000, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 450, 200, 135, 335, 575, 1.0, 0.37),
                Row("Stud", "2\" & wider", 600, 275, 135, 335, 625, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 875, 400, 135, 335, 1200, 1.0, 0.37),
                Row("Standard", "2\" - 4\" wide", 500, 225, 135, 335, 1000, 0.9, 0.33),
                Row("Utility", "2\" - 4\" wide", 225, 100, 135, 335, 675, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("N Spr (I) EST FIN GER LTH NOR SW", "NORWAY SPRUCE from ESTONIA, FINLAND, GERMANY, LITHUANIA, NORWAY, & SWEDEN", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: NORWAY SPRUCE from ESTONIA, LATVIA, & LITHUANIA; NORWAY SPRUCE from FINLAND; NORWAY SPRUCE from GERMANY, NE FRANCE, & SWITZERLAND; NORWAY SPRUCE from NORWAY; NORWAY SPRUCE from SWEDEN",
            footnotes = listOf(),
            specificGravity = 0.42,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1200, 550, 115, 220, 1200, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 825, 375, 115, 220, 1000, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 625, 275, 115, 220, 875, 1.2, 0.44),
                Row("No. 3", "2\" & wider", 375, 175, 115, 220, 500, 1.1, 0.4),
                Row("Stud", "2\" & wider", 550, 250, 115, 220, 575, 1.1, 0.4),
                Row("Construction", "2\" - 4\" wide", 725, 325, 115, 220, 1100, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 400, 175, 115, 220, 900, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 200, 75, 115, 220, 600, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("N Spr-Sc P(I) EST", "NORWAY SPRUCE & SCOTS PINE from ESTONIA", listOf("PLIB"), listOf()),
                Stamping("N Spr-Sc P(I) LAT", "NORWAY SPRUCE & SCOTS PINE from LATVIA", listOf("PLIB"), listOf()),
                Stamping("N Spr-Sc P(I) LTH", "NORWAY SPRUCE & SCOTS PINE from LITHUANIA", listOf("PLIB"), listOf()),
                Stamping("NSPR/SCOTP(I)LAT/LTH", "NORWAY SPRUCE & SCOTS PINE from LATVIA & LITHUANIA", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: NORWAY SPRUCE from ESTONIA, LATVIA, & LITHUANIA; SCOTS PINE from ESTONIA, LATVIA, & LITHUANIA",
            footnotes = listOf(),
            specificGravity = 0.42,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1150, 525, 130, 430, 1150, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 800, 350, 130, 430, 1050, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 750, 325, 130, 430, 975, 1.2, 0.44),
                Row("No. 3", "2\" & wider", 425, 200, 130, 430, 550, 1.1, 0.4),
                Row("Stud", "2\" & wider", 575, 275, 130, 430, 625, 1.1, 0.4),
                Row("Construction", "2\" - 4\" wide", 850, 375, 130, 430, 1200, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 475, 225, 130, 430, 1000, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 225, 100, 130, 430, 650, 1.0, 0.37)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("N Spr-Sc P(I) FIN", "NORWAY SPRUCE & SCOTS PINE from FINLAND", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: NORWAY SPRUCE from FINLAND; SCOTS PINE from FINLAND",
            footnotes = listOf(),
            specificGravity = 0.42,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1300, 600, 125, 210, 1200, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 825, 375, 125, 210, 1000, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 625, 275, 125, 210, 875, 1.2, 0.44),
                Row("No. 3", "2\" & wider", 375, 175, 125, 210, 500, 1.1, 0.4),
                Row("Stud", "2\" & wider", 575, 250, 125, 210, 600, 1.1, 0.4),
                Row("Construction", "2\" - 4\" wide", 725, 325, 125, 210, 1100, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 400, 175, 125, 210, 900, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 200, 75, 125, 210, 600, 1.0, 0.37)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("N Spr-Sc P(I) GER", "NORWAY SPRUCE & SCOTS PINE from GERMANY", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: NORWAY SPRUCE from GERMANY, NE FRANCE, & SWITZERLAND; SCOTS PINE from GERMANY",
            footnotes = listOf(5),
            specificGravity = 0.42,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1200, 550, 160, 355, 1200, 1.6, 0.58),
                Row("No. 1", "2\" & wider", 800, 375, 160, 355, 1050, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 700, 325, 160, 355, 950, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 400, 175, 160, 355, 550, 1.0, 0.37),
                Row("Stud", "2\" & wider", 550, 250, 160, 355, 600, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 800, 375, 160, 355, 1150, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 450, 200, 160, 355, 975, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 225, 100, 160, 355, 625, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("N Spr-Sc P(I) ROM", "NORWAY SPRUCE & SCOTS PINE from ROMANIA", listOf("PLIB"), listOf()),
                Stamping("N SPr-Sc P(I) ROM-UKR", "NORWAY SPRUCE & SCOTS PINE from ROMANIA & UKRAINE", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: NORWAY SPRUCE from ROMANIA & UKRAINE; SCOTS PINE from AUSTRIA & THE CZECH REPUBLIC, ROMANIA, & UKRAINE",
            footnotes = listOf(),
            specificGravity = 0.38,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1250, 575, 100, 270, 1200, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 850, 375, 100, 270, 1050, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 725, 325, 100, 270, 950, 1.2, 0.44),
                Row("No. 3", "2\" & wider", 425, 200, 100, 270, 550, 1.1, 0.4),
                Row("Stud", "2\" & wider", 575, 250, 100, 270, 600, 1.1, 0.4),
                Row("Construction", "2\" - 4\" wide", 850, 375, 100, 270, 1200, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 475, 200, 100, 270, 1000, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 225, 100, 100, 270, 650, 1.0, 0.37)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("N Spr-Sc P(I) SW", "NORWAY SPRUCE & SCOTS PINE from SWEDEN", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: NORWAY SPRUCE from SWEDEN; SCOTS PINE from SWEDEN",
            footnotes = listOf(),
            specificGravity = 0.42,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1250, 550, 120, 285, 1200, 1.6, 0.58),
                Row("No. 1", "2\" & wider", 850, 375, 120, 285, 1000, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 625, 275, 120, 285, 875, 1.2, 0.44),
                Row("No. 3", "2\" & wider", 375, 175, 120, 285, 500, 1.1, 0.4),
                Row("Stud", "2\" & wider", 500, 225, 120, 285, 550, 1.1, 0.4),
                Row("Construction", "2\" - 4\" wide", 725, 325, 120, 285, 1100, 1.2, 0.44),
                Row("Standard", "2\" - 4\" wide", 400, 175, 120, 285, 900, 1.1, 0.4),
                Row("Utility", "2\" - 4\" wide", 200, 75, 120, 285, 600, 1.0, 0.37)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("N Spr-S Fir (I) GER", "NORWAY SPRUCE & SILVER FIR from GERMANY", listOf("PLIB"), listOf()),
                Stamping("N Spr-S Fir (I) N FRA", "NORWAY SPRUCE & SILVER FIR from NORTHERN FRANCE", listOf("PLIB"), listOf()),
                Stamping("N Spr-S Fir(I) GER N FRA", "NORWAY SPRUCE & SILVER FIR from GERMANY & NORTHERN FRANCE", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: NORWAY SPRUCE from GERMANY, NE FRANCE, & SWITZERLAND; SILVER FIR (Abies alba ) from GERMANY, NE FRANCE, & SWITZERLAND",
            footnotes = listOf(),
            specificGravity = 0.42,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 950, 425, 125, 355, 1100, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 725, 325, 125, 355, 975, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 725, 325, 125, 355, 950, 1.2, 0.44),
                Row("No. 3", "2\" & wider", 425, 200, 125, 355, 550, 1.1, 0.4),
                Row("Stud", "2\" & wider", 575, 250, 125, 355, 600, 1.1, 0.4),
                Row("Construction", "2\" - 4\" wide", 825, 375, 125, 355, 1150, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 475, 200, 125, 355, 975, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 225, 100, 125, 355, 650, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("N Spr-Sc P-DF (I) GER", "NORWAY SPRUCE, SCOTS PINE & DOUGLAS FIR from GERMANY", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: NORWAY SPRUCE from GERMANY, NE FRANCE, & SWITZERLAND; SCOTS PINE from GERMANY ; DOUGLAS FIR from FRANCE & GERMANY",
            footnotes = listOf(5),
            specificGravity = 0.42,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1200, 550, 160, 355, 1200, 1.6, 0.58),
                Row("No. 1", "2\" & wider", 800, 375, 160, 355, 1050, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 700, 325, 160, 355, 950, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 400, 175, 160, 355, 550, 1.0, 0.37),
                Row("Stud", "2\" & wider", 550, 250, 160, 355, 600, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 800, 375, 160, 355, 1150, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 450, 200, 160, 355, 975, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 225, 100, 160, 355, 625, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("N Spr-Sc P-DF-L (I) GER", "NORWAY SPRUCE, SCOTS PINE & DOUGLAS FIR from GERMANY , EUROPEAN LARCH from AUSTRIA, THE CZECH REPUBLIC & BAVARIA (2x4, 3x4 and 4x4 only)", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: NORWAY SPRUCE from GERMANY, NE FRANCE, & SWITZERLAND; SCOTS PINE from GERMANY ; DOUGLAS FIR from FRANCE & GERMANY; EUROPEAN LARCH from AUSTRIA, THE CZECH REPUBLIC & BAVARIA (This grademark only available in 2x4, 3x4 and 4x4 sizes)",
            footnotes = listOf(5),
            specificGravity = 0.42,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1200, 550, 160, 355, 1200, 1.6, 0.58),
                Row("No. 1", "2\" & wider", 800, 375, 160, 355, 1050, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 700, 325, 160, 355, 950, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 400, 175, 160, 355, 550, 1.0, 0.37),
                Row("Stud", "2\" & wider", 550, 250, 160, 355, 600, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 800, 375, 160, 355, 1150, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 450, 200, 160, 355, 975, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 225, 100, 160, 355, 625, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("N Spr-Sc P-DF-S Fir (I) GER", "NORWAY SPRUCE, SCOTS PINE, DOUGLAS FIR & SILVER FIR from GERMANY", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: NORWAY SPRUCE from GERMANY, NE FRANCE, & SWITZERLAND; SCOTS PINE from GERMANY ; DOUGLAS FIR from FRANCE & GERMANY; SILVER FIR (Abies alba ) from GERMANY, NE FRANCE, & SWITZERLAND",
            footnotes = listOf(5),
            specificGravity = 0.42,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 950, 425, 125, 355, 1100, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 725, 325, 125, 355, 975, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 700, 325, 125, 355, 950, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 400, 175, 125, 355, 550, 1.0, 0.37),
                Row("Stud", "2\" & wider", 550, 250, 125, 355, 600, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 800, 375, 125, 355, 1150, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 450, 200, 125, 355, 975, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 225, 100, 125, 355, 625, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("NSPR/SCOTP(I)EST/FIN/GER/LIT/ROM/SW/UKR", "NORWAY SPRUCE & SCOTS PINE from ESTONIA, FINLAND, GERMANY , LITHUANIA, ROMANIA, SWEDEN & UKRAINE", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: NORWAY SPRUCE from ESTONIA, LATVIA, & LITHUANIA; NORWAY SPRUCE from FINLAND; NORWAY SPRUCE from GERMANY, NE FRANCE, & SWITZERLAND; NORWAY SPRUCE from SWEDEN; NORWAY SPRUCE from ROMANIA & UKRAINE; SCOTS PINE from ESTONIA, LATVIA, & LITHUANIA; SCOTS PINE from FINLAND; SCOTS PINE from GERMANY ; SCOTS PINE from SWEDEN; SCOTS PINE from AUSTRIA & THE CZECH REPUBLIC, ROMANIA, & UKRAINE",
            footnotes = listOf(5),
            specificGravity = 0.38,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1150, 525, 100, 210, 1150, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 800, 350, 100, 210, 1000, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 625, 275, 100, 210, 875, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 375, 175, 100, 210, 500, 1.0, 0.37),
                Row("Stud", "2\" & wider", 500, 225, 100, 210, 550, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 725, 325, 100, 210, 1100, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 400, 175, 100, 210, 900, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 200, 75, 100, 210, 600, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("NSPR/SCOTP(I)GER/ROM/SW/UKR", "NORWAY SPRUCE & SCOTS PINE from GERMANY , ROMANIA, SWEDEN or UKRAINE", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: NORWAY SPRUCE from GERMANY, NE FRANCE, & SWITZERLAND; NORWAY SPRUCE from SWEDEN; NORWAY SPRUCE from ROMANIA & UKRAINE; SCOTS PINE from GERMANY ; SCOTS PINE from SWEDEN, SCOTS PINE from AUSTRIA & THE CZECH REPUBLIC, ROMANIA, & UKRAINE",
            footnotes = listOf(5),
            specificGravity = 0.38,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1200, 550, 100, 270, 1200, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 800, 375, 100, 270, 1000, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 625, 275, 100, 270, 875, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 375, 175, 100, 270, 500, 1.0, 0.37),
                Row("Stud", "2\" & wider", 500, 225, 100, 270, 550, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 725, 325, 100, 270, 1100, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 400, 175, 100, 270, 900, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 200, 75, 100, 270, 600, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("NSPR/SCOTP(I)GER/SW", "NORWAY SPRUCE & SCOTS PINE from GERMANY or SWEDEN", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: NORWAY SPRUCE from GERMANY, NE FRANCE, & SWITZERLAND; NORWAY SPRUCE from SWEDEN; SCOTS PINE from GERMANY ; SCOTS PINE from SWEDEN",
            footnotes = listOf(5),
            specificGravity = 0.42,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1200, 550, 120, 285, 1200, 1.6, 0.58),
                Row("No. 1", "2\" & wider", 800, 375, 120, 285, 1000, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 625, 275, 120, 285, 875, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 375, 175, 120, 285, 500, 1.0, 0.37),
                Row("Stud", "2\" & wider", 500, 225, 120, 285, 550, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 725, 325, 120, 285, 1100, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 400, 175, 120, 285, 900, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 200, 75, 120, 285, 600, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("NSPR/SCOTP(I)SW", "NORWAY SPRUCE & SCOTS PINE from SWEDEN", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: NORWAY SPRUCE from SWEDEN; SCOTS PINE from SWEDEN",
            footnotes = listOf(),
            specificGravity = 0.42,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1250, 550, 120, 285, 1200, 1.6, 0.58),
                Row("No. 1", "2\" & wider", 825, 375, 120, 285, 1000, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 625, 275, 120, 285, 875, 1.2, 0.44),
                Row("No. 3", "2\" & wider", 375, 175, 120, 285, 500, 1.1, 0.4),
                Row("Stud", "2\" & wider", 500, 225, 120, 285, 550, 1.1, 0.4),
                Row("Construction", "2\" - 4\" wide", 725, 325, 120, 285, 1100, 1.2, 0.44),
                Row("Standard", "2\" - 4\" wide", 400, 175, 120, 285, 900, 1.1, 0.4),
                Row("Utility", "2\" - 4\" wide", 200, 75, 120, 285, 600, 1.0, 0.37)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("NSPR/SCOTP/SFIR(I)GER", "NORWAY SPRUCE, SCOTS PINE & SILVER FIR from GERMANY", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: NORWAY SPRUCE from GERMANY, NE FRANCE, & SWITZERLAND; SCOTS PINE from GERMANY ; SILVER FIR (Abies alba ) from GERMANY, NE FRANCE, & SWITZERLAND",
            footnotes = listOf(5),
            specificGravity = 0.42,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 950, 425, 125, 355, 1100, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 725, 325, 125, 355, 975, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 700, 325, 125, 355, 950, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 400, 175, 125, 355, 550, 1.0, 0.37),
                Row("Stud", "2\" & wider", 550, 250, 125, 355, 600, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 800, 375, 125, 355, 1150, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 450, 200, 125, 355, 975, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 225, 100, 125, 355, 625, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("PP-LP", "PONDEROSA PINE & LODGEPOLE PINE from NORTH AMERICA", listOf("PLIB", "WWPA"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A: SPRUCE-PINE-FIR (SOUTH); WESTERN WOODS",
            footnotes = listOf(),
            specificGravity = 0.36,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 900, 400, 135, 335, 1050, 1.2, 0.44),
                Row("No. 1", "2\" & wider", 675, 300, 135, 335, 950, 1.1, 0.4),
                Row("No. 2", "2\" & wider", 675, 300, 135, 335, 900, 1.0, 0.37),
                Row("No. 3", "2\" & wider", 375, 175, 135, 335, 525, 0.9, 0.33),
                Row("Stud", "2\" & wider", 525, 225, 135, 335, 575, 0.9, 0.33),
                Row("Construction", "2\" - 4\" wide", 775, 350, 135, 335, 1100, 1.0, 0.33),
                Row("Standard", "2\" - 4\" wide", 425, 200, 135, 335, 925, 0.9, 0.29),
                Row("Utility", "2\" - 4\" wide", 200, 100, 135, 335, 600, 0.8, 0.29)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("R. PINE/NSPR(N)/SPF/SPF(S)", "RED PINE, NORWAY SPRUCE (NORTH), SPRUCE-PINE-FIR, & SPRUCE-PINE-FIR(S) from NORTH AMERICA", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A: NORTHERN SPECIES; NORWAY SPRUCE (NORTH); SPRUCE-PINE-FIR; SPRUCE-PINE-FIR(S)",
            footnotes = listOf(),
            specificGravity = 0.35,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 950, 425, 110, 335, 1100, 1.1, 0.4),
                Row("No. 1", "2\" & wider", 625, 275, 110, 335, 850, 1.1, 0.4),
                Row("No. 2", "2\" & wider", 625, 275, 110, 335, 850, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 350, 150, 110, 335, 500, 1.0, 0.37),
                Row("Stud", "2\" & wider", 475, 225, 110, 335, 550, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 700, 325, 110, 335, 1050, 1.0, 0.37),
                Row("Standard", "2\" - 4\" wide", 400, 175, 110, 335, 875, 0.9, 0.33),
                Row("Utility", "2\" - 4\" wide", 175, 75, 110, 335, 575, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("Sc P (I) EST FIN GER LTH SW", "SCOTS PINE from ESTONIA, FINLAND, GERMANY, LITHUANIA, or SWEDEN", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4F: SCOTS PINE from ESTONIA, LATVIA, & LITHUANIA; SCOTS PINE from FINLAND; SCOTS PINE from GERMANY; SCOTS PINE from SWEDEN",
            footnotes = listOf(),
            specificGravity = 0.45,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1150, 525, 120, 210, 1150, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 800, 350, 120, 210, 1000, 1.4, 0.51),
                Row("No. 2", "2\" & wider", 625, 275, 120, 210, 875, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 375, 175, 120, 210, 500, 1.0, 0.37),
                Row("Stud", "2\" & wider", 500, 225, 120, 210, 550, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 725, 325, 120, 210, 1100, 1.1, 0.4),
                Row("Standard", "2\" - 4\" wide", 400, 175, 120, 210, 900, 1.0, 0.37),
                Row("Utility", "2\" - 4\" wide", 200, 75, 120, 210, 600, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("Sitka Sp/HF", "SITKA SPRUCE & HEM-FIR from U.S.", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A: HEM-FIR; SPRUCE-PINE-FIR (SOUTH)",
            footnotes = listOf(),
            specificGravity = 0.36,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1300, 575, 135, 335, 1200, 1.3, 0.47),
                Row("No. 1", "2\" & wider", 875, 400, 135, 335, 1050, 1.2, 0.44),
                Row("No. 2", "2\" & wider", 775, 350, 135, 335, 1000, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 450, 200, 135, 335, 575, 1.0, 0.37),
                Row("Stud", "2\" & wider", 600, 275, 135, 335, 625, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 875, 400, 135, 335, 1200, 1.0, 0.37),
                Row("Standard", "2\" - 4\" wide", 500, 225, 135, 335, 1000, 0.9, 0.33),
                Row("Utility", "2\" - 4\" wide", 225, 100, 135, 335, 675, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("SPF/SPF-S", "SPRUCE-PINE-FIR & SPRUCE-PINE-FIR (SOUTH) from NORTH AMERICA", listOf("TP"), listOf()),
                Stamping("SPF/SPF(S)", "SPRUCE-PINE-FIR & SPRUCE-PINE-FIR (SOUTH) from NORTH AMERICA", listOf("PLIB"), listOf()),
                Stamping("SPF / SPF", "SPRUCE-PINE-FIR & SPRUCE-PINE-FIR (SOUTH) from NORTH AMERICA", listOf("WWPA"), listOf("s")),
                Stamping("SPF/SPF-s", "SPRUCE-PINE-FIR & SPRUCE-PINE-FIR (SOUTH) from NORTH AMERICA", listOf("NLGA"), listOf()),
                Stamping("S-P-F/SPFs", "SPRUCE-PINE-FIR & SPRUCE-PINE-FIR (SOUTH) from NORTH AMERICA", listOf("NLGA"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A: SPRUCE-PINE-FIR; SPRUCE-PINE-FIR (SOUTH)",
            footnotes = listOf(),
            specificGravity = 0.36,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1250, 575, 135, 335, 1200, 1.3, 0.47),
                Row("No. 1", "2\" & wider", 875, 400, 135, 335, 1050, 1.2, 0.44),
                Row("No. 2", "2\" & wider", 775, 350, 135, 335, 1000, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 450, 200, 135, 335, 575, 1.0, 0.37),
                Row("Stud", "2\" & wider", 600, 275, 135, 335, 625, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 875, 400, 135, 335, 1200, 1.0, 0.37),
                Row("Standard", "2\" - 4\" wide", 500, 225, 135, 335, 1000, 0.9, 0.33),
                Row("Utility", "2\" - 4\" wide", 225, 100, 135, 335, 675, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("SPF/SPF-S AS/NSPR/SCOTP/SFIR(I)AUS/EST/FIN/GER/LTH/SW", "SPRUCE-PINE-FIR & SPRUCE-PINE-FIR (SOUTH) from NORTH AMERICA, AUSTRIAN SPRUCE from AUSTRIA, NORWAY SPRUCE from ESTONIA, FINLAND, GERMANY, LITHUANIA, or SWEDEN, SCOTS PINE from AUSTRIA, ESTONIA, FINLAND, GERMANY , LITHUANIA, or SWEDEN, & SILVER FIR from GERMANY", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A & 4F: SPRUCE-PINE-FIR; SPRUCE-PINE-FIR (SOUTH); AUSTRIAN SPRUCE from AUSTRIA & THE CZECH REPUBLIC; NORWAY SPRUCE from ESTONIA, LATVIA, & LITHUANIA; NORWAY SPRUCE from FINLAND; NORWAY SPRUCE from GERMANY, NE FRANCE & SWITZERLAND; NORWAY SPRUCE from SWEDEN; SCOTS PINE from AUSTRIA & THE CZECH REPUBLIC, ROMANIA, & UKRAINE; SCOTS PINE from ESTONIA, LATVIA, & LITHUANIA; SCOTS PINE from FINLAND; SCOTS PINE from GERMANY; SCOTS PINE from SWEDEN; SILVER FIR (Abies alba ) from GERMANY, NE FRANCE, & SWITZERLAND",
            footnotes = listOf(5),
            specificGravity = 0.36,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 950, 425, 120, 210, 1100, 1.3, 0.47),
                Row("No. 1", "2\" & wider", 725, 325, 120, 210, 975, 1.2, 0.44),
                Row("No. 2", "2\" & wider", 625, 275, 120, 210, 875, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 375, 175, 120, 210, 500, 1.0, 0.37),
                Row("Stud", "2\" & wider", 500, 225, 120, 210, 550, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 725, 325, 120, 210, 1100, 1.0, 0.37),
                Row("Standard", "2\" - 4\" wide", 400, 175, 120, 210, 900, 0.9, 0.33),
                Row("Utility", "2\" - 4\" wide", 200, 75, 120, 210, 600, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("SPF/SPF-S AS/NSPR/SCOTP/SFIR(I)AUS/FIN/GER/SW", "SPRUCE-PINE-FIR & SPRUCE-PINE-FIR (SOUTH) from NORTH AMERICA, AUSTRIAN SPRUCE from AUSTRIA, NORWAY SPRUCE from FINLAND, GERMANY, LITHUANIA, or SWEDEN, SCOTS PINE from AUSTRIA, FINLAND, GERMANY , LITHUANIA, or SWEDEN, & SILVER FIR from GERMANY", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A & 4F: SPRUCE-PINE-FIR; SPRUCE-PINE-FIR (SOUTH); AUSTRIAN SPRUCE from AUSTRIA & THE CZECH REPUBLIC; NORWAY SPRUCE from FINLAND; NORWAY SPRUCE from GERMANY, NE FRANCE & SWITZERLAND; NORWAY SPRUCE from SWEDEN; SCOTS PINE from AUSTRIA & THE CZECH REPUBLIC, ROMANIA, & UKRAINE; SCOTS PINE from GERMANY ; SCOTS PINE from SWEDEN; SILVER FIR (Abies alba ) from GERMANY, NE FRANCE, & SWITZERLAND",
            footnotes = listOf(5),
            specificGravity = 0.36,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 950, 425, 120, 210, 1100, 1.3, 0.47),
                Row("No. 1", "2\" & wider", 725, 325, 120, 210, 975, 1.2, 0.44),
                Row("No. 2", "2\" & wider", 625, 275, 120, 210, 875, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 375, 175, 120, 210, 500, 1.0, 0.37),
                Row("Stud", "2\" & wider", 500, 225, 120, 210, 550, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 725, 325, 120, 210, 1100, 1.0, 0.37),
                Row("Standard", "2\" - 4\" wide", 400, 175, 120, 210, 900, 0.9, 0.33),
                Row("Utility", "2\" - 4\" wide", 200, 75, 120, 210, 600, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("SPF/SPF-S AS/NSPR/SCOTP/SFIR(I)AUS/GER/ROM/SW/UKR", "SPRUCE-PINE-FIR & SPRUCE-PINE-FIR (SOUTH) from NORTH AMERICA, AUSTRIAN SPRUCE from AUSTRIA, NORWAY SPRUCE from GERMANY, ROMANIA, SWEDEN, or UKRAINE, SCOTS PINE from AUSTRIA, GERMANY , ROMANIA, SWEDEN, or UKRAINE, or SILVER FIR from GERMANY", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A & 4F: SPRUCE-PINE-FIR; SPRUCE-PINE-FIR (SOUTH); AUSTRIAN SPRUCE from AUSTRIA & THE CZECH REPUBLIC; NORWAY SPRUCE from GERMANY, NE FRANCE & SWITZERLAND; NORWAY SPRUCE from ROMANIA & UKRAINE; NORWAY SPRUCE from SWEDEN; SCOTS PINE from AUSTRIA & THE CZECH REPUBLIC, ROMANIA, & UKRAINE; SCOTS PINE from GERMANY ; SCOTS PINE from SWEDEN; SILVER FIR (Abies alba ) from GERMANY, NE FRANCE, & SWITZERLAND",
            footnotes = listOf(5),
            specificGravity = 0.36,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 950, 425, 100, 260, 1100, 1.3, 0.47),
                Row("No. 1", "2\" & wider", 725, 325, 100, 260, 975, 1.2, 0.44),
                Row("No. 2", "2\" & wider", 625, 275, 100, 260, 875, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 375, 175, 100, 260, 500, 1.0, 0.37),
                Row("Stud", "2\" & wider", 500, 225, 100, 260, 550, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 725, 325, 100, 260, 1100, 1.0, 0.37),
                Row("Standard", "2\" - 4\" wide", 400, 175, 100, 260, 900, 0.9, 0.33),
                Row("Utility", "2\" - 4\" wide", 200, 75, 100, 260, 600, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("SPF/SPF-S AS/NSPR/SCOTP/SFIR(I)AUS/EST/FIN/GER/LTH/ROM/SW/UKR", "SPRUCE-PINE-FIR & SPRUCE-PINE-FIR (SOUTH) from NORTH AMERICA, AUSTRIAN SPRUCE from AUSTRIA, NORWAY SPRUCE from ESTONIA, FINLAND, GERMANY, LITHUANIA, or SWEDEN, SCOTS PINE from AUSTRIA, ESTONIA, FINLAND, GERMANY , LITHUANIA, or SWEDEN, & SILVER FIR from GERMANY", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A & 4F: SPRUCE-PINE-FIR; SPRUCE-PINE-FIR (SOUTH); AUSTRIAN SPRUCE from AUSTRIA & THE CZECH REPUBLIC; NORWAY SPRUCE from ESTONIA, LATVIA, & LITHUANIA; NORWAY SPRUCE from FINLAND; NORWAY SPRUCE from GERMANY, NE FRANCE & SWITZERLAND; NORWAY SPRUCE from ROMANIA & UKRAINE; NORWAY SPRUCE from SWEDEN; SCOTS PINE from AUSTRIA & THE CZECH REPUBLIC, ROMANIA, & UKRAINE; SCOTS PINE from ESTONIA, LATVIA, & LITHUANIA; SCOTS PINE from FINLAND; SCOTS PINE from GERMANY ; SCOTS PINE from SWEDEN; SILVER FIR (Abies alba ) from GERMANY, NE FRANCE, & SWITZERLAND",
            footnotes = listOf(5),
            specificGravity = 0.36,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 950, 425, 100, 210, 1100, 1.3, 0.47),
                Row("No. 1", "2\" & wider", 725, 325, 100, 210, 975, 1.2, 0.44),
                Row("No. 2", "2\" & wider", 625, 275, 100, 210, 875, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 375, 175, 100, 210, 500, 1.0, 0.37),
                Row("Stud", "2\" & wider", 500, 225, 100, 210, 550, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 725, 325, 100, 210, 1100, 1.0, 0.37),
                Row("Standard", "2\" - 4\" wide", 400, 175, 100, 210, 900, 0.9, 0.33),
                Row("Utility", "2\" - 4\" wide", 200, 75, 100, 210, 600, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("S-P-F/ NSpr(N)", "SPRUCE-PINE-FIR & NORWAY SPRUCE (NORTH) from CANADA", listOf("NLGA"), listOf()),
                Stamping("SPF/NSpr(N)", "SPRUCE-PINE-FIR & NORWAY SPRUCE (NORTH) from CANADA", listOf("NLGA"), listOf())
            ),
            note = "Tabulated design values are the minimum values for from the following species and commercial grades in Table 4A: SPRUCE-PINE-FIR; NORWAY SPRUCE (NORTH)",
            footnotes = listOf(),
            specificGravity = 0.4,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 950, 600, 135, 410, 1100, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 650, 425, 135, 410, 900, 1.3, 0.47),
                Row("No. 2", "2\" & wider", 650, 425, 135, 410, 900, 1.3, 0.47),
                Row("No. 3", "2\" & wider", 375, 250, 135, 410, 525, 1.2, 0.44),
                Row("Stud", "2\" & wider", 500, 325, 135, 410, 575, 1.2, 0.44),
                Row("Construction", "2\" - 4\" wide", 700, 475, 135, 410, 1100, 1.2, 0.44),
                Row("Standard", "2\" - 4\" wide", 400, 275, 135, 410, 925, 1.1, 0.4),
                Row("Utility", "2\" - 4\" wide", 175, 125, 135, 410, 600, 1.1, 0.4)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("S-P-F/ SPFs/NSpr(N)", "SPRUCE-PINE-FIR & SPRUCE-PINE-FIR (S) From NORTH AMERICA, & NORWAY SPRUCE (NORTH) from NORTH AMERICA", listOf("NLGA"), listOf())
            ),
            note = "Tabulated desing values are the minimum values for the following species and commercial grades in Table 4A: SPRUCE-PINE-FIR; SPRUCE-PINE-FIR (S); NORWAY SPRUCE (NORTH)",
            footnotes = listOf(),
            specificGravity = 0.36,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 950, 575, 135, 335, 1100, 1.3, 0.47),
                Row("No. 1", "2\" & wider", 650, 400, 135, 335, 900, 1.2, 0.44),
                Row("No. 2", "2\" & wider", 650, 350, 135, 335, 900, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 375, 200, 135, 335, 525, 1.0, 0.37),
                Row("Stud", "2\" & wider", 500, 275, 135, 335, 575, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 700, 400, 135, 335, 1100, 1.0, 0.37),
                Row("Standard", "2\" - 4\" wide", 400, 225, 135, 335, 925, 0.9, 0.33),
                Row("Utility", "2\" - 4\" wide", 175, 100, 135, 335, 600, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("SPF/SPF-S NSPR/SCOTP(I)GER", "SPRUCE-PINE-FIR & SPRUCE-PINE-FIR (SOUTH) from NORTH AMERICA, NORWAY SPRUCE, & SCOTS PINE from GERMANY", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A & 4F: SPRUCE-PINE-FIR; SPRUCE-PINE-FIR (SOUTH); NORWAY SPRUCE from GERMANY, NE FRANCE, & SWITZERLAND; SCOTS PINE from GERMANY",
            footnotes = listOf(5),
            specificGravity = 0.36,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1200, 550, 135, 335, 1200, 1.3, 0.47),
                Row("No. 1", "2\" & wider", 800, 375, 135, 335, 1050, 1.2, 0.44),
                Row("No. 2", "2\" & wider", 700, 325, 135, 335, 950, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 400, 175, 135, 335, 550, 1.0, 0.37),
                Row("Stud", "2\" & wider", 550, 250, 135, 335, 600, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 800, 375, 135, 335, 1150, 1.0, 0.37),
                Row("Standard", "2\" - 4\" wide", 450, 200, 135, 335, 975, 0.9, 0.33),
                Row("Utility", "2\" - 4\" wide", 225, 100, 135, 335, 625, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("SPF/SPF-S NSPR/SCOTP(I)GER/ROM/SW/UKR", "SPRUCE-PINE-FIR & SPRUCE-PINE-FIR (SOUTH) from NORTH AMERICA, NORWAY SPRUCE, SCOTS PINE from GERMANY , ROMANIA, SWEDEN, & UKRAINE", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A & 4F: SPRUCE-PINE-FIR; SPRUCE-PINE-FIR (SOUTH); NORWAY SPRUCE from GERMANY, NE FRANCE, & SWITZERLAND; NORWAY SPRUCE from ROMANIA & UKRAINE; NORWAY SPRUCE from SWEDEN; SCOTS PINE from AUSTRIA & THE CZECH REPUBLIC, ROMANIA, & UKRAINE; SCOTS PINE from GERMANY ; SCOTS PINE from SWEDEN",
            footnotes = listOf(5),
            specificGravity = 0.36,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1200, 550, 100, 270, 1200, 1.3, 0.47),
                Row("No. 1", "2\" & wider", 800, 375, 100, 270, 1000, 1.2, 0.44),
                Row("No. 2", "2\" & wider", 625, 275, 100, 270, 875, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 375, 175, 100, 270, 500, 1.0, 0.37),
                Row("Stud", "2\" & wider", 500, 225, 100, 270, 550, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 725, 325, 100, 270, 1100, 1.0, 0.37),
                Row("Standard", "2\" - 4\" wide", 400, 175, 100, 270, 900, 0.9, 0.33),
                Row("Utility", "2\" - 4\" wide", 200, 75, 100, 270, 600, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("SPF/SPF-S NSPR/SCOTP(I)GER/SW", "SPRUCE-PINE-FIR, SPRUCE-PINE-FIR (SOUTH) from NORTH AMERICA, NORWAY SPRUCE, SCOTS PINE from GERMANY & SWEDEN", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A & 4F: SPRUCE-PINE-FIR; SPRUCE-PINE-FIR (SOUTH); NORWAY SPRUCE from GERMANY & SWEDEN; SCOTS PINE from GERMANY & SWEDEN",
            footnotes = listOf(5),
            specificGravity = 0.36,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1200, 550, 120, 285, 1200, 1.3, 0.47),
                Row("No. 1", "2\" & wider", 800, 375, 120, 285, 1000, 1.2, 0.44),
                Row("No. 2", "2\" & wider", 625, 275, 120, 285, 875, 1.1, 0.4),
                Row("No. 3", "2\" & wider", 375, 175, 120, 285, 500, 1.0, 0.37),
                Row("Stud", "2\" & wider", 500, 225, 120, 285, 550, 1.0, 0.37),
                Row("Construction", "2\" - 4\" wide", 725, 325, 120, 285, 1100, 1.0, 0.37),
                Row("Standard", "2\" - 4\" wide", 400, 175, 120, 285, 900, 0.9, 0.33),
                Row("Utility", "2\" - 4\" wide", 200, 75, 120, 285, 600, 0.9, 0.33)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("SYP/WEST WOODS/NORTH SPECIES", "SOUTHERN PINE, WESTERN WOODS, & NORTHERN SPECIES from NORTH AMERICA", listOf("TP"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A & 4B: SOUTHERN PINE; WESTERN WOODS; NORTHERN SPECIES",
            footnotes = listOf(),
            specificGravity = 0.35,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 900, 400, 110, 335, 1050, 1.1, 0.4),
                Row("No. 1", "2\" & wider", 625, 275, 110, 335, 850, 1.1, 0.4),
                Row("No. 2", "2\" & wider", 625, 275, 110, 335, 850, 1.0, 0.37),
                Row("No. 3", "2\" & wider", 350, 150, 110, 335, 500, 0.9, 0.33),
                Row("Stud", "2\" & wider", 475, 225, 110, 335, 550, 0.9, 0.33),
                Row("Construction", "2\" - 4\" wide", 700, 325, 110, 335, 1050, 1.0, 0.33),
                Row("Standard", "2\" - 4\" wide", 400, 175, 110, 335, 875, 0.9, 0.29),
                Row("Utility", "2\" - 4\" wide", 175, 75, 110, 335, 575, 0.8, 0.29)
            )
        ),
        Group(
            stampings = listOf(
                Stamping("WH-S Fir", "WESTERN HEMLOCK & PACIFIC SILVER FIR from U.S.", listOf("PLIB"), listOf())
            ),
            note = "Tabulated design values are the minimum values for the following species and commercial grades in Table 4A: HEM-FIR",
            footnotes = listOf(),
            specificGravity = 0.43,
            rows = listOf(
                Row("Select Structural", "2\" & wider", 1400, 925, 150, 405, 1500, 1.6, 0.58),
                Row("No. 1 & Btr", "2\" & wider", 1100, 725, 150, 405, 1350, 1.5, 0.55),
                Row("No. 1", "2\" & wider", 975, 625, 150, 405, 1350, 1.5, 0.55),
                Row("No. 2", "2\" & wider", 850, 525, 150, 405, 1300, 1.3, 0.47),
                Row("No. 3", "2\" & wider", 500, 300, 150, 405, 725, 1.2, 0.44),
                Row("Stud", "2\" & wider", 675, 400, 150, 405, 800, 1.2, 0.44),
                Row("Construction", "2\" - 4\" wide", 975, 600, 150, 405, 1550, 1.3, 0.47),
                Row("Standard", "2\" - 4\" wide", 550, 325, 150, 405, 1300, 1.2, 0.44),
                Row("Utility", "2\" - 4\" wide", 250, 150, 150, 405, 850, 1.1, 0.4)
            )
        )
    )

    /** Every stamping with the group that holds its values. */
    val stampings: List<Pair<Stamping, Group>> = groups.flatMap { g -> g.stampings.map { it to g } }

    fun find(label: String): Group? = stampings.firstOrNull { it.first.label == label }?.second
}
