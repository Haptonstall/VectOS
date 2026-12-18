package com.lz.ui.member

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.lz.model.regulatory.LoadCategory
import com.lz.model.regulatory.codes.IbcDeflectionLimits
import com.lz.model.regulatory.codes.ServiceabilityCriterion
import com.lz.model.regulatory.codes.ServiceabilityLimitType
import java.util.Locale

/**
 * Standard preset criteria sets. Reused by both the picker below and
 * anywhere else a sensible default is needed.
 */
object DeflectionPresets {

    val floor = listOf(
        ServiceabilityCriterion(
            limitType = ServiceabilityLimitType.LIVE_LOAD_DEFLECTION,
            name = "Live Load",
            loadCategory = LoadCategory.LIVE,
            spanDenominator = 360.0,
            description = "L/360 live load — typical floor"
        ),
        ServiceabilityCriterion(
            limitType = ServiceabilityLimitType.TOTAL_LOAD_DEFLECTION,
            name = "Total Load",
            loadCategory = null,
            spanDenominator = 240.0,
            description = "L/240 total load — typical floor"
        )
    )

    val roof = listOf(
        ServiceabilityCriterion(
            limitType = ServiceabilityLimitType.LIVE_LOAD_DEFLECTION,
            name = "Roof Live Load",
            loadCategory = LoadCategory.ROOF_LIVE,
            spanDenominator = 240.0,
            description = "L/240 roof live load — typical roof"
        ),
        ServiceabilityCriterion(
            limitType = ServiceabilityLimitType.TOTAL_LOAD_DEFLECTION,
            name = "Total Load",
            loadCategory = null,
            spanDenominator = 180.0,
            description = "L/180 total load — typical roof"
        )
    )

    /** Short label for display on the span editor's Deflect button. */
    fun labelFor(criteria: List<ServiceabilityCriterion>?): String = when {
        criteria == null -> "Standard"
        criteria == floor -> "Floor"
        criteria == roof -> "Roof"
        criteria.isEmpty() -> "Standard"
        else -> IbcDeflectionLimits.recognize(criteria)?.let { "IBC ${it.edition.year}: ${it.construction.shortLabel}" }
            ?: criteria.joinToString("/") { "L/${it.spanDenominator.toInt()}" }
    }
}

private enum class DeflectionPresetChoice { FLOOR, ROOF, IBC, CUSTOM, STANDARD }

@Composable
fun DeflectionCriteriaPickerDialog(
    currentCriteria: List<ServiceabilityCriterion>?,
    /** IBC edition of the project (Project Settings); the IBC Table 1604.3 criteria are generated for it. */
    ibcEdition: IbcDeflectionLimits.Edition = IbcDeflectionLimits.Edition.IBC_2024,
    onDismiss: () -> Unit,
    onConfirmed: (List<ServiceabilityCriterion>?) -> Unit
) {
    val recognized = remember(currentCriteria) { currentCriteria?.let { IbcDeflectionLimits.recognize(it) } }
    val initialChoice = when {
        currentCriteria == null -> DeflectionPresetChoice.STANDARD
        currentCriteria == DeflectionPresets.floor -> DeflectionPresetChoice.FLOOR
        currentCriteria == DeflectionPresets.roof -> DeflectionPresetChoice.ROOF
        recognized != null -> DeflectionPresetChoice.IBC
        else -> DeflectionPresetChoice.CUSTOM
    }
    var choice by remember { mutableStateOf(initialChoice) }

    // IBC Table 1604.3 selection; options the project's edition does not have are dropped.
    val initialOptions = recognized?.options?.let { IbcDeflectionLimits.sanitize(ibcEdition, it) } ?: IbcDeflectionLimits.Options()
    var construction by remember { mutableStateOf(recognized?.construction ?: IbcDeflectionLimits.Construction.FLOOR) }
    var wind by remember { mutableStateOf(initialOptions.wind) }
    var snowAt07 by remember { mutableStateOf(initialOptions.snowAt0_7) }
    var creep by remember { mutableStateOf(initialOptions.creep) }
    var includeLongTerm by remember { mutableStateOf(initialOptions.longTerm != null) }
    var kcr by remember { mutableStateOf(initialOptions.longTerm ?: IbcDeflectionLimits.NdsKcr.DRY_SEASONED) }
    var sustainedText by remember { mutableStateOf(percentText(initialOptions.sustainedLiveFraction)) }
    val sustainedFraction = parseSustainedFraction(sustainedText)
    val longTermApplies = includeLongTerm && IbcDeflectionLimits.hasTotal(construction)
    val canSave = choice != DeflectionPresetChoice.IBC || !longTermApplies || sustainedFraction != null

    val existingLive = currentCriteria?.firstOrNull { it.loadCategory != null }
    val existingTotal = currentCriteria?.firstOrNull { it.loadCategory == null }
    var liveDenomText by remember {
        mutableStateOf(existingLive?.spanDenominator?.let { "%.0f".format(it) } ?: "360")
    }
    var totalDenomText by remember {
        mutableStateOf(existingTotal?.spanDenominator?.let { "%.0f".format(it) } ?: "240")
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Deflection Criteria",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Override the deflection limit checked for this span only. Leave on Standard to use the active building code's criteria.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BracingOptionButton(
                        title = "Standard\n(Code)",
                        isSelected = choice == DeflectionPresetChoice.STANDARD,
                        onClick = { choice = DeflectionPresetChoice.STANDARD },
                        modifier = Modifier.weight(1f)
                    )
                    BracingOptionButton(
                        title = "Floor\n(L/360, L/240)",
                        isSelected = choice == DeflectionPresetChoice.FLOOR,
                        onClick = { choice = DeflectionPresetChoice.FLOOR },
                        modifier = Modifier.weight(1f)
                    )
                    BracingOptionButton(
                        title = "Roof\n(L/240, L/180)",
                        isSelected = choice == DeflectionPresetChoice.ROOF,
                        onClick = { choice = DeflectionPresetChoice.ROOF },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BracingOptionButton(
                        title = "IBC Table 1604.3\n(${ibcEdition.label})",
                        isSelected = choice == DeflectionPresetChoice.IBC,
                        onClick = { choice = DeflectionPresetChoice.IBC },
                        modifier = Modifier.weight(1f)
                    )
                    BracingOptionButton(
                        title = "Custom",
                        isSelected = choice == DeflectionPresetChoice.CUSTOM,
                        onClick = { choice = DeflectionPresetChoice.CUSTOM },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (choice == DeflectionPresetChoice.IBC) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    IbcCriteriaEditor(
                        edition = ibcEdition,
                        recognizedEdition = recognized?.edition,
                        construction = construction,
                        onConstruction = { construction = it },
                        wind = wind,
                        onWind = { wind = it },
                        snowAt07 = snowAt07,
                        onSnowAt07 = { snowAt07 = it },
                        creep = creep,
                        onCreep = { creep = it },
                        includeLongTerm = includeLongTerm,
                        onIncludeLongTerm = { includeLongTerm = it },
                        kcr = kcr,
                        onKcr = { kcr = it },
                        sustainedText = sustainedText,
                        onSustainedText = { sustainedText = it },
                        sustainedValid = sustainedFraction != null
                    )
                }

                if (choice == DeflectionPresetChoice.CUSTOM) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = liveDenomText,
                            onValueChange = { liveDenomText = it },
                            label = { Text("Live Load: L /") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = totalDenomText,
                            onValueChange = { totalDenomText = it },
                            label = { Text("Total Load: L /") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                    Text(
                        "Leave a field blank to skip that check for this span.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = onDismiss,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            val result: List<ServiceabilityCriterion>? = when (choice) {
                                DeflectionPresetChoice.STANDARD -> null
                                DeflectionPresetChoice.FLOOR -> DeflectionPresets.floor
                                DeflectionPresetChoice.ROOF -> DeflectionPresets.roof
                                DeflectionPresetChoice.IBC -> IbcDeflectionLimits.criteria(
                                    ibcEdition,
                                    construction,
                                    IbcDeflectionLimits.sanitize(
                                        ibcEdition,
                                        IbcDeflectionLimits.Options(
                                            wind = wind,
                                            snowAt0_7 = snowAt07,
                                            creep = creep,
                                            longTerm = if (longTermApplies) kcr else null,
                                            sustainedLiveFraction = if (longTermApplies) (sustainedFraction ?: 0.0) else 0.0
                                        )
                                    )
                                )
                                DeflectionPresetChoice.CUSTOM -> buildCustomCriteria(liveDenomText, totalDenomText)
                            }
                            onConfirmed(result)
                        },
                        enabled = canSave,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.height(56.dp).padding(horizontal = 8.dp)
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun buildCustomCriteria(liveDenomText: String, totalDenomText: String): List<ServiceabilityCriterion> {
    val results = mutableListOf<ServiceabilityCriterion>()
    liveDenomText.toDoubleOrNull()?.takeIf { it > 0 }?.let { denom ->
        results += ServiceabilityCriterion(
            limitType = ServiceabilityLimitType.LIVE_LOAD_DEFLECTION,
            name = "Live Load",
            loadCategory = LoadCategory.LIVE,
            spanDenominator = denom,
            description = "L/${denom.toInt()} live load — custom"
        )
    }
    totalDenomText.toDoubleOrNull()?.takeIf { it > 0 }?.let { denom ->
        results += ServiceabilityCriterion(
            limitType = ServiceabilityLimitType.TOTAL_LOAD_DEFLECTION,
            name = "Total Load",
            loadCategory = null,
            spanDenominator = denom,
            description = "L/${denom.toInt()} total load — custom"
        )
    }
    return results
}

/** The IBC Table 1604.3 case and the code-permitted options, for the project's edition. */
@Composable
private fun IbcCriteriaEditor(
    edition: IbcDeflectionLimits.Edition,
    recognizedEdition: IbcDeflectionLimits.Edition?,
    construction: IbcDeflectionLimits.Construction,
    onConstruction: (IbcDeflectionLimits.Construction) -> Unit,
    wind: IbcDeflectionLimits.WindBasis,
    onWind: (IbcDeflectionLimits.WindBasis) -> Unit,
    snowAt07: Boolean,
    onSnowAt07: (Boolean) -> Unit,
    creep: IbcDeflectionLimits.CreepBasis,
    onCreep: (IbcDeflectionLimits.CreepBasis) -> Unit,
    includeLongTerm: Boolean,
    onIncludeLongTerm: (Boolean) -> Unit,
    kcr: IbcDeflectionLimits.NdsKcr,
    onKcr: (IbcDeflectionLimits.NdsKcr) -> Unit,
    sustainedText: String,
    onSustainedText: (String) -> Unit,
    sustainedValid: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "${edition.label} Table 1604.3 (the edition is set in Project Settings)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (recognizedEdition != null && recognizedEdition != edition) {
            Text(
                "This span was set from ${recognizedEdition.label}. Saving regenerates it from ${edition.label}.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        Text(
            "Checks for snow, wind, live and roof live load appear only when that load is on the member.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        IbcDeflectionLimits.Construction.entries.forEach { c ->
            ChoiceRow(
                selected = c == construction,
                title = c.label,
                detail = limitsText(edition, IbcDeflectionLimits.row(c)),
                onClick = { onConstruction(c) }
            )
        }

        if (IbcDeflectionLimits.hasWind(construction)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            OptionTitle("Wind deflection")
            IbcDeflectionLimits.availableWindBases(edition).forEach { w ->
                ChoiceRow(selected = w == wind, title = w.label, detail = null, onClick = { onWind(w) })
            }
        }

        if (IbcDeflectionLimits.hasSnow(construction) && IbcDeflectionLimits.snowFactorAvailable(edition)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            CheckRow(checked = snowAt07, title = "Snow as 0.7 x design snow load (footnote j)", onChecked = onSnowAt07)
        }

        if (IbcDeflectionLimits.hasTotal(construction)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            OptionTitle("D + L deflection")
            IbcDeflectionLimits.CreepBasis.entries.forEach { b ->
                ChoiceRow(selected = b == creep, title = b.label, detail = null, onClick = { onCreep(b) })
            }
            Text(
                "Footnote d: the D + L limit applies to the creep component of the dead load deflection plus the live load deflection. " +
                    "0.5D is for wood dry at installation and used dry. Do not combine it with the NDS long-term check.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            CheckRow(
                checked = includeLongTerm,
                title = "Also check NDS 3.5.2 long-term deflection",
                onChecked = onIncludeLongTerm
            )
            if (includeLongTerm) {
                IbcDeflectionLimits.NdsKcr.entries.forEach { k ->
                    ChoiceRow(selected = k == kcr, title = k.label, detail = null, onClick = { onKcr(k) })
                }
                OutlinedTextField(
                    value = sustainedText,
                    onValueChange = onSustainedText,
                    label = { Text("Sustained part of live load, %") },
                    isError = !sustainedValid,
                    supportingText = {
                        Text(
                            if (sustainedValid) "Treated as long-term with the dead load. The NDS gives no value; 0 treats all live load as short-term."
                            else "Enter a number from 0 to 100."
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp)
                )
                Text(
                    "NDS 3.5.2: total deflection = Kcr x (long-term component) + (short-term component). The NDS sets no limit; " +
                        "the D + L limit of the selected case is used. The NDS lists no Kcr for SCL or I-joists in wet service, " +
                        "or for wood structural panels or CLT in wet service.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun OptionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun ChoiceRow(selected: Boolean, title: String, detail: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun CheckRow(checked: Boolean, title: String, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onChecked(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onChecked)
        Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
    }
}

private fun limitsText(edition: IbcDeflectionLimits.Edition, row: IbcDeflectionLimits.Row): String {
    fun limit(d: Int?) = d?.let { "L/$it" } ?: "\u2013"
    return "${edition.liveColumn}: ${limit(row.live)}   S or W: ${limit(row.snowOrWind)}   D + L: ${limit(row.deadPlusLive)}"
}

/** Percent text to a fraction in 0..1; blank is 0, anything else outside 0..100 (or not a number) is null. */
internal fun parseSustainedFraction(text: String): Double? {
    val t = text.trim()
    if (t.isEmpty()) return 0.0
    val v = t.toDoubleOrNull() ?: return null
    return if (v in 0.0..100.0) v / 100.0 else null
}

private fun percentText(fraction: Double): String =
    "%.2f".format(Locale.US, fraction * 100.0).trimEnd('0').trimEnd('.')
