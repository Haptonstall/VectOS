# Engineered wood products: design (NDS 2024 Chapters 7 and 8)

Status: solver-side scaffold in `EngineeredWood.kt` (this patch). The model type, the entry screens and the capacity-code
wiring are separate patches. Nothing here is product data: reference design values come only from the manufacturer's approved
recommendations or evaluation report (NDS 8.2 and 7.2), so the user enters them.

## Material type

A separate material type, not a wood species or glulam entry:

- `SCL` (LVL, PSL, LSL, OSL), solver type `EngineeredWood.Scl.Product`.
- `I-joist`, solver type `EngineeredWood.IJoist.Product`.

Each product carries a label, the source (evaluation report or recommendation), and the values below. Every value is optional in the
type so a half-entered product can be saved; every calculation is hard-blocked (`CodeDataBlockedException`) until what it needs has
been entered, and the message lists everything still missing at once.

## SCL values to enter (psi)

Always: Fb, Ft, Fc, Fc-perp, Fv, E (apparent, includes shear deformation), Emin, the source, and a statement of the volume factors.
Only when used: flatwise Fb, Fv and E (flatwise loading); true E, shear modulus G and kappa (shear deflection computed separately);
specific gravity (connection checks); wet service factors CM per property (wet service is blocked without them).

Volume factors: Fb by depth, CV = (reference depth / d)^exponent; Ft by length, CV = (reference length / L)^exponent (commentary C8.3.6).
CV can exceed 1.0 for a shallower or shorter member. "None" is a deliberate choice (`volumeFactorsStated`), never a blank.

## SCL adjustments (ASD, from the Chapter 8 text)

| Factor | Rule |
|---|---|
| CD | all reference values except E, Emin and Fc-perp (8.3.2) |
| CM | dry service only unless the manufacturer's CM values are entered (8.1.4, 8.3.3) |
| Ct | NDS 2.3.3 |
| CL | NDS 3.3.3; with CV: the lesser when CV <= 1.0, both when CV > 1.0 (8.3.6.1) |
| CV | manufacturer's exponent, Fb by depth, Ft by length (8.3.6) |
| Cr | 1.04 on Fb, user's input, for 3 or more members in contact or at most 24" on center joined by a load distributing element (8.3.7) |
| CP, Cb | NDS 3.7 and 3.10.4 |
| Treatment | manufacturer only (8.3.10): blocked |
| Notches | tension side: ends for bearing only, at most 1/10 of the depth; compression side: ends only, at most 2/5, not into the middle third (8.4.1) |

LRFD (KF, phi) is in Table 8.3.1, which does not extract as text from the main-body PDF: ASD only until that table is supplied.

## I-joist values to enter

Mr (lb-in), Vr (lb), end and interior bearing capacities by bearing length with and without web stiffeners (lb), EI and (EI)min (lb-in^2),
K (lb), the source. Adjustments (Chapter 7): CD on Mr, Vr and Rr only, not on EI, (EI)min or K (7.3.2); Cr = 1.0 (7.3.6); dry service unless
the manufacturer permits more (7.1.4); CL = 1.0 only with the compression flange supported throughout its length and laterally supported
ends (7.3.5.2), otherwise blocked (the 7.3.5.3 column method is not implemented); treatment blocked (7.3.7). Bearing capacity is read
from the entered table at the longest length not exceeding the actual bearing length, never interpolated or extrapolated. Web holes,
bearing details beyond the table, and notched flanges are manufacturer data (7.4.1, 7.4.3, 7.4.4); shear is not reduced by 3.4.2.2 (7.4.7).

## Entry screens (hints)

- Group the fields as above; show "required" for the core values and a short reason ("used when...") for the optional ones.
- Show the source field first; require it before saving as complete.
- Show the volume factor as exponent plus reference depth (and length for tension), with an explicit "none per manufacturer" choice.
- Offer Cr as a switch (default off) with the 8.3.7 conditions.
- Show the blocking message verbatim when a check is blocked; it names the missing values and where they come from.

## Open items

- Table 8.3.1 (LRFD factors) and any manufacturer-specific wet service data.
- Where the shear deflection code should take SCL's true E, G and kappa from (the app currently uses E / 16 for G on sawn lumber and glulam).
- I-joist deflection coefficients in the manufacturer's own form, and web hole and cantilever limits.
