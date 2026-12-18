package com.lz.beam.ui

import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LineAxis
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.offset
import com.lz.beam.R
import com.lz.beam.model.BeamCalculationResults
import com.lz.beam.presentation.BeamViewModel
import com.lz.domain.project.Project
import com.lz.model.regulatory.LoadCombination
import com.lz.model.regulatory.codes.ServiceabilityCriterion
import com.lz.model.regulatory.loads.SeismicCombinationInputs
import com.lz.model.structural.BracingInput
import com.lz.model.structural.BracingMode
import com.lz.model.structural.CodeDataNotice
import com.lz.model.structural.CodeDataStatus
import com.lz.model.structural.CombinedStressCheck
import com.lz.model.structural.DesignPropertyGroup
import com.lz.model.structural.DesignEquationTrace
import com.lz.model.structural.DesignMethodology
import com.lz.model.structural.InteractionStatus
import com.lz.model.structural.Load
import com.lz.model.structural.LoadCase
import com.lz.model.regulatory.nds.NdsAdjustmentFactors
import com.lz.model.regulatory.nds.NdsEdition
import com.lz.model.structural.MaterialGrade
import com.lz.model.structural.MaterialType
import com.lz.model.structural.NodeBoundaryCondition
import com.lz.model.structural.PointCapacityResult
import com.lz.model.structural.SectionProfile
import com.lz.model.structural.ServiceabilityResult
import com.lz.model.structural.ShapeType
import com.lz.model.structural.SpanGeometry
import com.lz.model.structural.StrengthCheckResult
import com.lz.model.structural.StrengthDesignResult
import com.lz.model.structural.StructuralMember
import com.lz.model.units.Force
import com.lz.model.units.Length
import com.lz.model.units.Moment
import com.lz.model.units.UnitFormattingService
import com.lz.model.units.UnitSystem
import com.lz.model.units.feet
import com.lz.model.units.inInches
import com.lz.model.units.inFeet
import com.lz.model.units.inKiloNewtons
import com.lz.model.units.inKips
import com.lz.model.units.inLbFt
import com.lz.model.units.inLbIn
import com.lz.model.units.inMeters
import com.lz.model.units.inNewtonMeters
import com.lz.model.units.inPoundsForce
import com.lz.model.units.meters
import com.lz.solver.analysis.AnalysisPoint
import com.lz.solver.analysis.AnalysisResult
import com.lz.solver.analysis.ReactionResult
import com.lz.ui.AnalysisChart
import com.lz.ui.interpolateAnalysisValue
import com.lz.ui.SectionPicker
import com.lz.ui.boundary.BoundaryConditionPicker
import com.lz.ui.boundary.BoundaryConditionPickerConfig
import com.lz.ui.loads.LoadEditor
import com.lz.ui.material.WoodMaterialPickerDialog
import com.lz.ui.material.AdjustmentFactorsEditDialog
import com.lz.ui.material.displayName
import com.lz.ui.member.BracingPickerDialog
import com.lz.ui.member.DeflectionCriteriaPickerDialog
import com.lz.ui.member.SpanEditor
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.Locale
import kotlin.isFinite

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BeamCalculatorScreen(
    activeProject: Project,
    viewModel: BeamViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf(
        "Geometry",
        "Loads",
        "LCs",
        "Analysis",
        "Design"
    )

    val strengthDesignResults = viewModel.governingCapacityResults
    val serviceabilityResults = viewModel.serviceabilityResults

    // Per-category (Flexure/Shear/Axial/Torsion) breakdown removed — it
    // filtered on governingLimitState, which calculate() still hardcodes
    // to "See Report" for every point (Bug C, not yet fixed), so those
    // filters could never match real data. governingStrengthUtil below
    // uses the real overall utilizationRatio instead, which is correctly
    // populated regardless of Bug C.
    val governingStrengthUtil = strengthDesignResults.maxOfOrNull { it.utilizationRatio } ?: 0.0
    // Worst-case across every serviceability criterion AND every span. Each
    // individual criterion (Live Load, Total Load) is now tied to ONE
    // consistent combination throughout — Live Load to the unfactored live-only
    // demand, Total Load to the same governing combination the Analysis tab and
    // GOV% badge already use (see ServiceabilityEvaluationService) — so for a
    // single-span beam this header number will match one of the Design tab's
    // own criterion cards exactly. It can still differ on a multi-span member:
    // this picks the worst span AND worst criterion together, which may not be
    // the specific span/criterion currently in view on the Design tab.
    val worstServiceabilityResult = serviceabilityResults.maxByOrNull { it.utilization }
    val maxDeflectionUtil = worstServiceabilityResult?.utilization ?: 0.0

    val hasResults = viewModel.calculationResult != null
    val overallMaxUtil = if (hasResults) {
        maxOf(governingStrengthUtil, maxDeflectionUtil)
    } else 0.0
    val isPassing = overallMaxUtil <= 1.0

    val snackbarHostState = remember { SnackbarHostState() }

    val scope = rememberCoroutineScope()

    // Guards both the app-bar back arrow and the system back gesture/button
    // against discarding an unsaved calculation. Uses a manually-managed
    // OnBackPressedCallback (not the BackHandler composable) because onBack
    // itself calls backDispatcher.onBackPressed() — with our callback still
    // topmost on the dispatcher stack, that would just re-invoke this same
    // callback (infinite recursion). Disabling it synchronously for the
    // single onBack() call sidesteps that; a plain mutableStateOf-backed
    // "enabled" flag can't, since BackHandler only applies it on the next
    // recomposition, which hasn't happened yet at that point in the lambda.
    var showUnsavedChangesDialog by remember { mutableStateOf(false) }
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val backCallback = remember {
        object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (viewModel.hasUnsavedChanges) {
                    showUnsavedChangesDialog = true
                } else {
                    isEnabled = false
                    onBack()
                    isEnabled = true
                }
            }
        }
    }
    DisposableEffect(backDispatcher) {
        backDispatcher?.addCallback(backCallback)
        onDispose { backCallback.remove() }
    }
    val attemptBack: () -> Unit = { backCallback.handleOnBackPressed() }

    if (showUnsavedChangesDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedChangesDialog = false },
            title = { Text("Unsaved changes") },
            text = { Text("This calculation hasn't been saved. Save it before leaving, or discard the changes?") },
            confirmButton = {
                // hasUnsavedChanges will already be false by the time onSaved
                // fires (saveCalculation clears it on success), so this could
                // call onBack() directly and still work — but disabling the
                // callback explicitly here keeps both buttons' bypass of the
                // dialog check equally explicit rather than one of them
                // leaning on save-completion timing.
                TextButton(onClick = {
                    showUnsavedChangesDialog = false
                    viewModel.saveCalculation(
                        onSaved = {
                            backCallback.isEnabled = false
                            onBack()
                            backCallback.isEnabled = true
                        },
                        onError = { message ->
                            scope.launch {
                                snackbarHostState.showSnackbar("Save failed: $message")
                            }
                        }
                    )
                }) {
                    Text("Save & exit")
                }
            },
            dismissButton = {
                // Bypasses the same check handleOnBackPressed would otherwise
                // re-run (hasUnsavedChanges is still true here — discarding
                // doesn't touch the ViewModel's dirty state) and immediately
                // reopen this same dialog instead of leaving.
                TextButton(onClick = {
                    showUnsavedChangesDialog = false
                    backCallback.isEnabled = false
                    onBack()
                    backCallback.isEnabled = true
                }) {
                    Text("Discard")
                }
            }
        )
    }

    if (viewModel.showMethodologyPrompt) {
        // No dismiss-by-tapping-outside / back-press dismissal here — this
        // is a required up-front choice for a brand-new calculation (see
        // showMethodologyPrompt's doc comment in the ViewModel), not an
        // optional confirmation, so onDismissRequest intentionally does
        // nothing rather than closing it unanswered.
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Design methodology") },
            text = { Text("Choose ASD or LRFD for this calculation. You can still change it later from the Geometry tab.") },
            confirmButton = {
                TextButton(onClick = { viewModel.selectMethodology(DesignMethodology.LRFD) }) {
                    Text("LRFD")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.selectMethodology(DesignMethodology.ASD) }) {
                    Text("ASD")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Beam Design", style = MaterialTheme.typography.titleMedium)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Status Dot and FAIL/PASS
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = if (!hasResults) MaterialTheme.colorScheme.outline
                                        else if (isPassing) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error,
                                    shape = CircleShape,
                                    modifier = Modifier.size(8.dp)
                                ) {}
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (!hasResults) "NOT RUN" else if (isPassing) "PASS" else "FAIL",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (!hasResults) MaterialTheme.colorScheme.outline
                                        else if (isPassing) Color(0xFF4CAF50) else Color(0xFFF44336)
                                )
                            }

                            // Governing strength ratio (whichever limit state governs —
                            // see Bug C notes: per-category FLEX/SHEAR/AXIAL/TORSION
                            // breakdown needs governingLimitState routing to be
                            // trustworthy, so this shows the real overall ratio instead)
                            StatusBadgeSmall(
                                label = "GOV",
                                value = if (governingStrengthUtil.isInfinite() || governingStrengthUtil.isNaN()) "N.G." else "${(governingStrengthUtil * 100).toInt()}%",
                                isCritical = governingStrengthUtil > 1.0
                            )

                            // Deflection Badge — L/value of the single worst
                            // serviceability result, not a percentage (an
                            // engineer reads "L/280" directly; the ratio to
                            // the code limit is secondary to the shape of it).
                            StatusBadgeSmall(
                                label = "DEF",
                                value = worstServiceabilityResult?.lOverValueLabel() ?: "—",
                                isCritical = maxDeflectionUtil > 1.0
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = attemptBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.saveCalculation(
                            onSaved = {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Calculation saved successfully")
                                }
                            },
                            onError = { message ->
                                scope.launch {
                                    snackbarHostState.showSnackbar("Save failed: $message")
                                }
                            }
                        )
                    }) {
                        Icon(Icons.Default.Save, contentDescription = "Save")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            // 1. Interactive Beam Plot (Always visible at top)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            ) {
                BeamSideView(
                    member = viewModel.structuralMember,
                    section = viewModel.selectedSection,
                    strengthResults = strengthDesignResults,
                    showBracing = viewModel.showBracingOnPlot,
                    showUtilization = viewModel.showUtilizationOnPlot,
                    showJointLabels = viewModel.showJointLabels,
                    showLoads = viewModel.showLoadsOnPlot,
                    loads = viewModel.loadCases.flatMap { it.loads }, // All loads by default
                    spanBracing = viewModel.spanBracingInputs,
                    unitSystem = viewModel.unitSystem,
                    modifier = Modifier.fillMaxSize(),
                    onNodeClicked = { idx -> viewModel.editingSupportNodeIndex = idx }
                )

                // Floating Toolbar for Toggles (Items 3, 4, 5, 6)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f), CircleShape)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Loads Toggle
                    IconButton(onClick = { viewModel.showLoadsOnPlot = !viewModel.showLoadsOnPlot }) {
                        Icon(
                            imageVector = Icons.Default.VerticalAlignBottom,
                            contentDescription = "Toggle Loads",
                            tint = if (viewModel.showLoadsOnPlot) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    }
                    // Bracing Toggle
                    IconButton(onClick = { viewModel.showBracingOnPlot = !viewModel.showBracingOnPlot }) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = "Toggle Bracing",
                            tint = if (viewModel.showBracingOnPlot) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    }
                    // Joint Labels Toggle
                    IconButton(onClick = { viewModel.showJointLabels = !viewModel.showJointLabels }) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Toggle Labels",
                            tint = if (viewModel.showJointLabels) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    }
                    // Utilization Heatmap Toggle
                    IconButton(onClick = { viewModel.showUtilizationOnPlot = !viewModel.showUtilizationOnPlot }) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Toggle Heatmap",
                            tint = if (viewModel.showUtilizationOnPlot) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            // 1a. Saved-combination notices: what a restored calculation's saved combination
            // selection could not be matched to (renamed / removed / newly added combinations,
            // a missing set). Shown so a changed selection is never silent.
            if (viewModel.combinationNotices.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Load combinations changed since this calculation was saved",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        viewModel.combinationNotices.forEach { notice ->
                            Text(
                                notice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            // 1b. Calculation error banner. viewModel.calculationError is set
            // whenever calculate() throws, but calculationResult is
            // deliberately left as whatever it last was (so a transient
            // mistake — e.g. a span length cleared mid-edit — doesn't blank
            // the screen). Without this banner that silently stale result
            // was the ONLY thing visible anywhere in the UI — there was no
            // indication the numbers on screen didn't reflect current
            // inputs at all, on any tab.
            viewModel.calculationError?.let { error ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Column {
                            Text(
                                "Results below are from the last successful calculation " +
                                    "and may not reflect your current inputs",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // 2. Navigation Tabs
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = { HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)) }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            // 3. Main Content
            Box(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                    when (selectedTab) {
                        0 -> GeometryTab(viewModel)
                        1 -> LoadsTab(viewModel)
                        2 -> LoadCombinationsTab(viewModel)
                        3 -> AnalysisTab(viewModel)
                        4 -> DesignTab(viewModel)
                    }
                }
            }

            // Support Picker Dialog Overlay
            viewModel.editingSupportNodeIndex?.let { nodeIdx ->
                val condition = viewModel.structuralMember.nodes.getOrNull(nodeIdx)?.boundaryCondition
                    ?: NodeBoundaryCondition()

                BoundaryConditionPicker(
                    config = BeamBoundaryConditionConfig.config,
                    currentCondition = condition,
                    onDismiss = {
                        viewModel.editingSupportNodeIndex = null
                    },
                    onConfirmed = { newCondition ->
                        viewModel.updateBoundaryCondition(
                            nodeIdx,
                            newCondition
                        )
                        viewModel.editingSupportNodeIndex = null
                    }
                )
            }
        }
    }
}

/**
 * Shape-type chip label. Wood's shape types get names an engineer picking
 * a beam actually recognizes ("Solid Sawn", "Western Glulam", "Southern
 * Pine Glulam") rather than the raw enum name ("Solid rectangular",
 * "Glulam western"); every other shape type (steel) keeps the existing
 * generic enum-name-derived label unchanged.
 */
private fun ShapeType.shapeTypeChipLabel(): String = when (this) {
    ShapeType.SOLID_RECTANGULAR -> "Solid Sawn"
    ShapeType.GLULAM_WESTERN -> "Western Glulam"
    ShapeType.GLULAM_SOUTHERN_PINE -> "Southern Pine Glulam"
    else -> name.replace("_", " ").lowercase().capitalize()
}

@Composable
fun StatusBadgeSmall(label: String, value: String, isCritical: Boolean) {
    Surface(
        color = if (isCritical) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(4.dp)
    ) {
        Row(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (isCritical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(2.dp))
            Text(value, style = MaterialTheme.typography.labelSmall, color = if (isCritical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun BeamSideView(
    member: StructuralMember,
    section: SectionProfile?,
    strengthResults: List<PointCapacityResult>,
    showBracing: Boolean,
    showUtilization: Boolean,
    showJointLabels: Boolean,
    showLoads: Boolean,
    loads: List<Load>,
    spanBracing: Map<UUID, BracingInput>,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
    onNodeClicked: (Int) -> Unit
) {
    val totalLength = member.spans.sumOf { it.length.inInches }
    val materialColor = when (section?.materialType) {
        MaterialType.STEEL -> Color(0xFF607D8B) // Blue-grey for steel
        MaterialType.WOOD -> Color(0xFF8D6E63) // Brown for wood
        else -> Color.DarkGray
    }
    val loadColor = MaterialTheme.colorScheme.error
    val dimensionColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)

    BoxWithConstraints(modifier = modifier.padding(horizontal = 32.dp, vertical = 24.dp)) {
        val diagramWidthDp = maxWidth
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val centerY = height / 2f

            // X-scale
            val scale = width / totalLength.toFloat()

            // 1. Draw Beam Main Body (Items 7)
            val beamDepthInches = section?.depth?.inInches?.takeIf { it.isFinite() && it > 0 } ?: 8.0
            val beamHeightPx = (beamDepthInches * 2.0).toFloat().coerceIn(10f, 60f)

            drawRect(
                color = materialColor,
                topLeft = Offset(0f, centerY - beamHeightPx / 2f),
                size = androidx.compose.ui.geometry.Size(width, beamHeightPx)
            )

            // 2. Draw Spans & Supports
            var currentX = 0f
            member.spans.forEachIndexed { idx, span ->
                val spanLen = span.length.inInches.takeIf { it > 0 } ?: 1e-6
                val spanWidth = (spanLen * scale).toFloat()

                // Draw Start Support
                if (idx == 0) {
                    val startNode = member.nodes.getOrNull(0)
                    if (startNode != null) {
                        drawStructuralSupport(startNode.boundaryCondition, 0f, centerY + beamHeightPx / 2f, 30f, Color.Gray)
                    }
                    drawStructuralJoint(0f, centerY + beamHeightPx / 2f, if (showJointLabels) "1" else null, Color.Gray, showJointLabels)
                }

                // Draw End Support
                val endNode = member.nodes.getOrNull(idx + 1)
                if (endNode != null) {
                    drawStructuralSupport(endNode.boundaryCondition, currentX + spanWidth, centerY + beamHeightPx / 2f, 30f, Color.Gray)
                }
                drawStructuralJoint(currentX + spanWidth, centerY + beamHeightPx / 2f, if (showJointLabels) "${idx + 2}" else null, Color.Gray, showJointLabels)

                // Draw Span Dividers (Vertical ticks)
                drawLine(Color.LightGray, Offset(currentX, centerY - 20f), Offset(currentX, centerY + 20f), 2f)

                // Draw Bracing Icons if enabled
                if (showBracing) {
                    val bracing = spanBracing[span.id]
                    if (bracing != null) {
                        drawBracingIcons(currentX, spanWidth, centerY, bracing.topType, Color.Blue, true)
                        drawBracingIcons(currentX, spanWidth, centerY, bracing.bottomType, Color.Red, false)
                    }
                }

                currentX += spanWidth
            }

            // Compact span dimensions near the bottom edge.
            val dimensionY = height - 14.dp.toPx()
            val tickHalfHeight = 6.dp.toPx()
            val labelOffset = 7.dp.toPx()
            val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = dimensionColor.toArgb()
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = 11.dp.toPx()
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
            }

            currentX = 0f
            member.spans.forEach { span ->
                val spanLen = span.length.inInches.takeIf { it > 0 } ?: 1e-6
                val spanWidth = (spanLen * scale).toFloat()
                val endX = currentX + spanWidth

                drawLine(
                    color = dimensionColor,
                    start = Offset(currentX, dimensionY),
                    end = Offset(endX, dimensionY),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = dimensionColor,
                    start = Offset(currentX, dimensionY - tickHalfHeight),
                    end = Offset(currentX, dimensionY + tickHalfHeight),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = dimensionColor,
                    start = Offset(endX, dimensionY - tickHalfHeight),
                    end = Offset(endX, dimensionY + tickHalfHeight),
                    strokeWidth = 1.dp.toPx()
                )
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawText(
                        formatSpanDimension(span.length, unitSystem),
                        currentX + spanWidth / 2f,
                        dimensionY - labelOffset,
                        textPaint
                    )
                }

                currentX = endX
            }

            // 3. Draw Loads if enabled (Item 6)
            if (showLoads) {
                loads.forEach { load ->
                    // Resilient span mapping
                    val span = member.spans.find { it.id == load.spanId }
                        ?: (if (member.spans.size == 1) member.spans.first() else null)
                        ?: return@forEach

                    val spanLen = span.length.inInches.takeIf { it > 0 } ?: 1.0
                    val spanIdx = member.spans.indexOf(span)
                    val accumulatedInches = member.spans.take(spanIdx).sumOf { it.length.inInches }

                    val spanStartX = (accumulatedInches / totalLength).toFloat() * width
                    val spanW = (span.length.inInches / totalLength).toFloat() * width

                    when (load) {
                        is Load.PointLoad -> {
                            val x = spanStartX + (load.locationStart.inInches / spanLen).toFloat() * spanW
                            if (!x.isFinite()) return@forEach
                            val arrowLen = 40f
                            val headSize = 12f
                            val yBase = centerY - beamHeightPx / 2f - 4f

                            drawLine(
                                color = loadColor,
                                start = Offset(x, yBase - arrowLen),
                                end = Offset(x, yBase),
                                strokeWidth = 2.dp.toPx()
                            )
                            val headPath = Path().apply {
                                moveTo(x, yBase)
                                lineTo(x - headSize / 2, yBase - headSize)
                                lineTo(x + headSize / 2, yBase - headSize)
                                close()
                            }
                            drawPath(path = headPath, color = loadColor)
                        }
                        is Load.UniformDistributedLoad -> {
                            val x1 = spanStartX + (load.locationStart.inInches / spanLen).toFloat() * spanW
                            val x2 = spanStartX + (load.locationEnd.inInches / spanLen).toFloat() * spanW
                            if (!x1.isFinite() || !x2.isFinite()) return@forEach
                            val arrowLen = 25f
                            val headSize = 8f
                            val yBase = centerY - beamHeightPx / 2f - 4f
                            val arrowCount = ((x2 - x1) / 15f).toInt().coerceIn(2, 20)
                            val spacing = if (arrowCount > 1) (x2 - x1) / (arrowCount - 1) else 0f

                            drawLine(
                                color = loadColor,
                                start = Offset(x1, yBase - arrowLen),
                                end = Offset(x2, yBase - arrowLen),
                                strokeWidth = 1.dp.toPx()
                            )

                            for (i in 0 until arrowCount) {
                                val x = x1 + i * spacing
                                drawLine(
                                    color = loadColor,
                                    start = Offset(x, yBase - arrowLen),
                                    end = Offset(x, yBase),
                                    strokeWidth = 1.5.dp.toPx()
                                )
                                val headPath = Path().apply {
                                    moveTo(x, yBase)
                                    lineTo(x - headSize / 2, yBase - headSize)
                                    lineTo(x + headSize / 2, yBase - headSize)
                                    close()
                                }
                                drawPath(path = headPath, color = loadColor)
                            }
                        }
                        else -> {}
                    }
                }
            }

            // 4. Draw Utilization Envelope if enabled
            if (showUtilization && strengthResults.isNotEmpty() && strengthResults.size > 1) {
                val utilPoints = mutableListOf<Offset>()
                val step = width / (strengthResults.size - 1)
                strengthResults.forEachIndexed { i, res ->
                    val x = i * step
                    // Invert and scale utilization (1.0 = 40dp offset)
                    val yOff = (res.utilizationRatio.toFloat() * 40.dp.toPx()).coerceAtMost(centerY)
                    utilPoints.add(Offset(x, centerY - beamHeightPx / 2f - yOff))
                }

                // Draw as a filled area or line
                for (i in 0 until utilPoints.size - 1) {
                    val p1 = utilPoints[i]
                    val p2 = utilPoints[i+1]
                    if (p1.x.isFinite() && p1.y.isFinite() && p2.x.isFinite() && p2.y.isFinite()) {
                        drawLine(
                            color = getUtilizationColor(strengthResults[i].utilizationRatio),
                            start = p1,
                            end = p2,
                            strokeWidth = 3.dp.toPx()
                        )
                    }
                }
            }
        }

        // Transparent clickable regions for nodes
        var currentXInches = 0.0
        member.spans.forEachIndexed { idx, span ->
            // Start node of member
            if (idx == 0) {
                Box(modifier = Modifier
                    .size(40.dp)
                    .align(Alignment.CenterStart)
                    .offset(x = (-20).dp)
                    .drawBehind { drawCircle(Color.Transparent) }
                    .padding(8.dp)
                ) {
                    IconButton(onClick = { onNodeClicked(0) }, modifier = Modifier.fillMaxSize()) { }
                }
            }

            // End node of each span
            currentXInches += span.length.inInches
            val fraction = (currentXInches / totalLength).toFloat()
            val nodeIndex = idx + 1
            Box(modifier = Modifier
                .size(40.dp)
                .align(Alignment.CenterStart)
                .offset(x = (fraction * diagramWidthDp.value - 20f).dp)
                .padding(8.dp)
            ) {
                IconButton(onClick = { onNodeClicked(nodeIndex) }, modifier = Modifier.fillMaxSize()) { }
            }
        }
    }
}

fun getUtilizationColor(ratio: Double): Color = getUtilizationColorInternal(ratio)

internal fun getUtilizationColorInternal(ratio: Double): Color = when {
    ratio > 1.0 -> Color(0xFFF44336) // Red
    ratio > 0.9 -> Color(0xFFFF9800) // Orange
    ratio > 0.7 -> Color(0xFFFFC107) // Amber
    else -> Color(0xFF4CAF50) // Green
}

private fun formatSpanDimension(length: Length, unitSystem: UnitSystem): String {
    return if (unitSystem == UnitSystem.METRIC) {
        "${String.format(Locale.US, "%.2f", length.inMeters)} m"
    } else {
        "${String.format(Locale.US, "%.2f", length.inFeet)} ft"
    }
}

@Composable
fun GeometryTab(viewModel: BeamViewModel) {
    var isWoodPickerVisible by remember { mutableStateOf(false) }

    GeometryConfiguration(
        member = viewModel.structuralMember,
        selectedMaterial = viewModel.selectedMaterial,
        selectedSection = viewModel.selectedSection,
        availableMaterials = viewModel.availableMaterials,
        availableGrades = viewModel.availableGrades,
        availableShapeTypes = viewModel.availableShapeTypes,
        availableSections = viewModel.availableSections,
        selectedShapeType = viewModel.selectedShapeType,
        selectedGrade = viewModel.activeMaterialGrade,
        isStrongAxis = viewModel.isStrongAxis,
        onUpdateOrientation = viewModel::updateOrientation,
        methodology = viewModel.methodology,
        onUpdateMethodology = viewModel::selectMethodology,
        onMaterialSelected = {
            viewModel.onMaterialSelected(it)
        },
        onOpenWoodPicker = { isWoodPickerVisible = true },
        onGradeSelected = viewModel::onGradeSelected,
        onShapeTypeSelected = viewModel::onShapeTypeSelected,
        onSectionSelected = viewModel::onSectionSelected,
        onAddSpan = viewModel::addSpan,
        onRemoveSpan = viewModel::removeSpan,
        onUpdateSpanLength = viewModel::updateSpanLength,
        unitSystem = viewModel.unitSystem,
        activeSpanId = viewModel.activeSpanId,
        onSelectSpan = { viewModel.activeSpanId = it },
        onEditBracing = { viewModel.editingBracingSpanId = it },
        spanBracing = viewModel.spanBracingInputs,
        onEditDeflection = { viewModel.editingDeflectionSpanId = it },
        spanDeflectionOverrides = viewModel.spanDeflectionOverrides
    )

    if (isWoodPickerVisible) {
        WoodMaterialPickerDialog(
            currentGrade = viewModel.activeMaterialGrade as? MaterialGrade.Wood,
            shapeType = viewModel.selectedShapeType,
            edition = viewModel.activeNdsEdition ?: NdsEdition.NDS_2018,
            onDismiss = { isWoodPickerVisible = false },
            onConfirm = {
                viewModel.onGradeSelected(it)
                isWoodPickerVisible = false
            }
        )
    }

    viewModel.editingBracingSpanId?.let { spanId ->
        val span = viewModel.structuralMember.spans.find { it.id == spanId }
        if (span != null) {
            // spanBracingInputs only ever gets an entry via this dialog's own
            // onConfirmed callback below — for any span that hasn't had bracing
            // explicitly set yet (i.e. every span, always, on first open) the
            // map lookup is null. Previously this block required bracing !=
            // null to render at all, which meant the dialog could never open
            // for a first-time edit. BracingPickerDialog already defaults
            // safely per-material internally, so just feed it a sensible
            // material-appropriate default here instead of blocking on null.
            val bracing = viewModel.spanBracingInputs[spanId]
                ?: defaultBracingInputFor(viewModel.selectedMaterial)
            BracingPickerDialog(
                currentBracing = bracing,
                materialType = viewModel.selectedMaterial,
                unitSystem = viewModel.unitSystem,
                onDismiss = { viewModel.editingBracingSpanId = null },
                onConfirmed = {
                    viewModel.updateSpanBracing(spanId, it)
                    viewModel.editingBracingSpanId = null
                }
            )
        }
    }

    viewModel.editingDeflectionSpanId?.let { spanId ->
        val span = viewModel.structuralMember.spans.find { it.id == spanId }
        if (span != null) {
            DeflectionCriteriaPickerDialog(
                currentCriteria = viewModel.spanDeflectionOverrides[spanId],
                ibcEdition = viewModel.ibcDeflectionEdition,
                onDismiss = { viewModel.editingDeflectionSpanId = null },
                onConfirmed = {
                    viewModel.updateSpanDeflectionCriteria(spanId, it)
                    viewModel.editingDeflectionSpanId = null
                }
            )
        }
    }
}

/**
 * Mirrors BracingPickerDialog's own per-material `when` branch so the
 * placeholder passed in before a span has an explicit bracing entry is
 * already the right variant. For CONCRETE — which has no BracingInput
 * variant at all — this value is never read: BracingPickerDialog's `else`
 * branch renders "not applicable" regardless of what's passed.
 */
private fun defaultBracingInputFor(materialType: MaterialType): BracingInput = when (materialType) {
    MaterialType.STEEL, MaterialType.COLDFORM -> BracingInput.Steel()
    MaterialType.ALUMINUM -> BracingInput.Aluminum()
    MaterialType.WOOD -> BracingInput.Wood()
    MaterialType.MASONRY -> BracingInput.Masonry()
    MaterialType.CONCRETE -> BracingInput.Steel()
}

@Composable
fun LoadsTab(viewModel: BeamViewModel) {
    val selectedCombinationSet = viewModel.selectedCombinationSet

    LoadsConfiguration(
        loadCases = viewModel.loadCases,
        combinations = selectedCombinationSet?.combinations ?: emptyList(),
        selectedCombination = viewModel.adjustedSelectedAnalysisCombination,
        includeSelfWeight = viewModel.includeSelfWeight,
        onAddLoad = viewModel::onAddLoad,
        onRemoveLoad = viewModel::onRemoveLoad,
        onSelectLoad = viewModel::onSelectLoad,
        onCombinationSelected = { viewModel.selectedAnalysisCombination = it },
        onUpdateIncludeSelfWeight = { viewModel.includeSelfWeight = it },
        spans = viewModel.structuralMember.spans,
        unitSystem = viewModel.unitSystem,
        selectedLoad = viewModel.selectedLoad
    )
}

@Composable
fun AnalysisTab(viewModel: BeamViewModel) {
    val results = viewModel.calculationResult?.results

    if (results == null) {
        EmptyState("Run calculation to see analysis results")
    } else {
        AnalysisSummary(
            results = results,
            member = viewModel.structuralMember,
            unitSystem = viewModel.unitSystem,
            selectedCombination = viewModel.adjustedSelectedAnalysisCombination
        )
    }
}

@Composable
fun DesignTab(viewModel: BeamViewModel) {
    val results = viewModel.calculationResult?.results
    val detailedResult = viewModel.detailedStrengthResult
    val detailedCombinationName = viewModel.detailedStrengthCombinationName
    val governingSpanId = viewModel.governingSpanId

    if (results == null) {
        EmptyState("Run calculation to see design checks")
    } else {
        // Scope serviceability checks to the strength-governing span, PLUS
        // whichever span actually has the worst deflection — these are often
        // the same span, but not always (a short cantilever, for instance, can
        // easily have the worst deflection while a longer adjacent span governs
        // strength). Scoping to strength alone meant a failing deflection check
        // on any other span was completely invisible here — no card anywhere on
        // this tab — even though the header FAIL/DEF badge above was correctly
        // reporting it. The header must always point to something visible below
        // it. Results without a spanId (older persisted calculations, from
        // before per-span serviceability existed) are kept regardless.
        val deflectionGoverningSpanId =
            results.serviceabilityResults.maxByOrNull { it.utilization }?.spanId
        val scopedServiceabilityResults = results.serviceabilityResults.filter {
            it.spanId == null || it.spanId == governingSpanId || it.spanId == deflectionGoverningSpanId
        }
        DesignSummary(
            pointResults = results.strengthDesignResults,
            detailedResult = detailedResult,
            detailedCombinationName = detailedCombinationName,
            serviceabilityResults = scopedServiceabilityResults,
            allServiceabilityResults = results.serviceabilityResults,
            member = viewModel.structuralMember,
            unitSystem = viewModel.unitSystem,
            isStrongAxis = viewModel.isStrongAxis,
            buildingCodeName = viewModel.activeBuildingCodeName,
            shearCheck = viewModel.detailedShearCheck,
            shearLocationInches = viewModel.detailedShearLocationInches,
            shearIsWorstCase = viewModel.detailedShearIsWorstCase,
            strengthLocationInches = viewModel.detailedStrengthLocationInches,
            designLocationInches = viewModel.designLocationInches,
            onDesignLocationChanged = viewModel::onDesignLocationChanged,
            isWoodMaterial = viewModel.activeMaterialGrade is MaterialGrade.Wood,
            ndsAdjustmentFactors = viewModel.ndsAdjustmentFactors,
            onAdjustmentFactorsChanged = viewModel::onAdjustmentFactorsChanged,
            selectedProperties = viewModel.selectedPropertiesForCard
        )
    }
}

@Composable
fun BasisTab(viewModel: BeamViewModel) {
    val code = viewModel.activeBuildingCode

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Design Basis", style = MaterialTheme.typography.titleMedium)

        if (code != null) {
            InfoCard(
                title = "Building Code",
                value = code.longName,
                description = "Standard: ${code.standards.joinToString { it.shortName }}"
            )

            InfoCard(
                title = "Methodology",
                value = viewModel.methodology.name,
                description = if (viewModel.methodology == DesignMethodology.LRFD) "Load and Resistance Factor Design" else "Allowable Stress Design"
            )
        }
    }
}

@Composable
fun LoadCombinationsTab(viewModel: BeamViewModel) {
    val set = viewModel.selectedCombinationSet

    if (set == null) {
        EmptyState("No combination set selected")
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Load Combinations", style = MaterialTheme.typography.titleMedium)
            Text(set.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            SeismicOptionsCard(
                inputs = viewModel.seismicInputs,
                onChange = viewModel::onSeismicInputsChanged,
                notes = viewModel.combinationAssumptions
            )

            viewModel.adjustedCombinations.forEach { combo ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = viewModel.enabledCombinations.contains(combo.name),
                        onCheckedChange = { viewModel.toggleCombination(combo.name) }
                    )
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text(combo.name, style = MaterialTheme.typography.bodyMedium)
                        Text(combo.equationText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

/**
 * Optional seismic and live-load inputs for the ASCE combinations. SDS adds the vertical seismic effect
 * Ev = 0.2 SDS D; rho multiplies the seismic load (which is then QE); the checkbox claims the 0.5L exception.
 * Leaving them empty uses E as entered, and the notes below say so.
 */
@Composable
private fun SeismicOptionsCard(
    inputs: SeismicCombinationInputs,
    onChange: (SeismicCombinationInputs) -> Unit,
    notes: List<String>
) {
    var sds by remember { mutableStateOf(inputs.sds?.toString() ?: "") }
    val sdsValid = sds.isBlank() || sds.toDoubleOrNull()?.let { it.isFinite() && it >= 0.0 } == true
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Seismic and live load options", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = sds,
                onValueChange = {
                    sds = it
                    val v = it.toDoubleOrNull()
                    if (it.isBlank()) onChange(inputs.copy(sds = null))
                    else if (v != null && v.isFinite() && v >= 0.0) onChange(inputs.copy(sds = v))
                },
                label = { Text("SDS (optional)") },
                isError = !sdsValid,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("\u03C1", style = MaterialTheme.typography.bodyMedium)
                FilterChip(selected = inputs.rho == null, onClick = { onChange(inputs.copy(rho = null)) }, label = { Text("Not entered") })
                FilterChip(selected = inputs.rho == 1.0, onClick = { onChange(inputs.copy(rho = 1.0)) }, label = { Text("1.0") })
                FilterChip(selected = inputs.rho == 1.3, onClick = { onChange(inputs.copy(rho = 1.3)) }, label = { Text("1.3") })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = inputs.halfLive, onCheckedChange = { onChange(inputs.copy(halfLive = it)) })
                Text(
                    "0.5L exception: Lo \u2264 100 psf and not a garage or place of public assembly (strength design only)",
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f)
                )
            }
            Text(
                "The seismic load entered is taken as QE. SDS adds Ev = 0.2 SDS D to the dead-load factor of the seismic " +
                    "combinations; \u03C1 (1.0 or 1.3, ASCE 7 \u00a712.3.4) multiplies the seismic load. To use a total effect " +
                    "that already includes Ev and \u03C1, leave both empty.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            notes.forEach {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun RevisionsTab(viewModel: BeamViewModel) {
    // To be implemented with versioning service integration
    EmptyState("Revision tracking coming soon")
}

@Composable
fun EmptyState(message: String) {
    Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline, textAlign = TextAlign.Center)
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GeometryConfiguration(
    member: StructuralMember,
    selectedMaterial: MaterialType?,
    selectedSection: SectionProfile?,
    availableMaterials: List<MaterialType>,
    availableGrades: List<MaterialGrade>,
    availableShapeTypes: List<ShapeType>,
    availableSections: List<SectionProfile>,
    selectedShapeType: ShapeType?,
    selectedGrade: MaterialGrade?,
    isStrongAxis: Boolean,
    onUpdateOrientation: (Boolean) -> Unit,
    methodology: DesignMethodology,
    onUpdateMethodology: (DesignMethodology) -> Unit,
    onMaterialSelected: (MaterialType) -> Unit,
    onOpenWoodPicker: () -> Unit,
    onGradeSelected: (MaterialGrade) -> Unit,
    onShapeTypeSelected: (ShapeType) -> Unit,
    onSectionSelected: (SectionProfile?) -> Unit,
    onAddSpan: () -> Unit,
    onRemoveSpan: (UUID) -> Unit,
    onUpdateSpanLength: (UUID, Length) -> Unit,
    unitSystem: UnitSystem,
    activeSpanId: UUID?,
    onSelectSpan: (UUID) -> Unit,
    onEditBracing: (UUID) -> Unit,
    spanBracing: Map<UUID, BracingInput> = emptyMap(),
    onEditDeflection: (UUID) -> Unit,
    spanDeflectionOverrides: Map<UUID, List<ServiceabilityCriterion>> = emptyMap()
) {
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        // 1. Span Management
        SpanEditor(
            spans = member.spans,
            activeSpanId = activeSpanId,
            spanBracing = spanBracing,
            spanDeflectionOverrides = spanDeflectionOverrides,
            onAddSpan = onAddSpan,
            onRemoveSpan = onRemoveSpan,
            onUpdateSpanLength = onUpdateSpanLength,
            onSelectSpan = onSelectSpan,
            onEditBracing = onEditBracing,
            onEditDeflection = onEditDeflection
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

        // 2. Section Settings (Redesigned)
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Material Selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1. Material Type", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    availableMaterials.forEach { mat ->
                        FilterChip(
                            selected = selectedMaterial == mat,
                            onClick = { onMaterialSelected(mat) },
                            label = { Text(mat.name.lowercase().replaceFirstChar { it.uppercase() }) },
                            shape = RoundedCornerShape(20.dp)
                        )
                    }
                }
            }

            // Shape Type Selection (moved up: for wood this functions as a
            // "material sub-type" — Solid Sawn / Western Glulam / Southern
            // Pine Glulam — that the species/grade choice right after it
            // depends on, so it has to come first)
            if (availableShapeTypes.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("2. Shape Type", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableShapeTypes.forEach { shape ->
                            FilterChip(
                                selected = selectedShapeType == shape,
                                onClick = { onShapeTypeSelected(shape) },
                                label = { Text(shape.shapeTypeChipLabel()) },
                                shape = RoundedCornerShape(20.dp)
                            )
                        }
                    }
                }
            }

            // Material Grade Selection
            if (selectedMaterial == MaterialType.WOOD) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (selectedShapeType == ShapeType.SOLID_RECTANGULAR) "3. Wood Species & Grade" else "3. Combination Symbol",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(12.dp),
                        onClick = onOpenWoodPicker
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                val woodGrade = selectedGrade as? MaterialGrade.Wood
                                Text(
                                    text = woodGrade?.name ?: "No Grade Selected",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (woodGrade != null) "${woodGrade.species.displayName()} - ${woodGrade.grade.displayName()}" else "Select to configure",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(Icons.Default.Settings, contentDescription = "Edit Wood Grade", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            } else if (availableGrades.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("3. Material Grade", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableGrades.forEach { grade ->
                            FilterChip(
                                selected = selectedGrade == grade,
                                onClick = { onGradeSelected(grade) },
                                label = { Text(grade.name) },
                                shape = RoundedCornerShape(20.dp)
                            )
                        }
                    }
                }
            }

            // Section Selection (Dialog)
            if (availableSections.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("4. Select Profile", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)

                    SectionPicker(
                        sections = availableSections,
                        selectedSection = selectedSection,
                        onSectionSelected = onSectionSelected,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Orientation Toggle
            OrientationToggle(
                isStrongAxis = isStrongAxis,
                onToggle = { onUpdateOrientation(!isStrongAxis) },
                icon = Icons.Default.LineAxis,
                weight = selectedSection?.getWeightLbFt(490.0)?.toFloat() ?: 0f
            )

            // Methodology Toggle — set once via the entry prompt
            // (showMethodologyPrompt), changeable here afterward.
            MethodologyToggle(
                methodology = methodology,
                onToggle = {
                    onUpdateMethodology(
                        if (methodology == DesignMethodology.LRFD) DesignMethodology.ASD else DesignMethodology.LRFD
                    )
                }
            )
        }
    }
}

@Composable
fun MethodologyToggle(
    methodology: DesignMethodology,
    onToggle: () -> Unit
) {
    val isLrfd = methodology == DesignMethodology.LRFD
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        onClick = onToggle
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Rule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Methodology", style = MaterialTheme.typography.labelLarge)
                    Text(
                        if (isLrfd) "LRFD (Strength)" else "ASD (Allowable Stress)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Switch(checked = isLrfd, onCheckedChange = { onToggle() })
        }
    }
}

@Composable
fun OrientationToggle(
    isStrongAxis: Boolean,
    onToggle: () -> Unit,
    icon: ImageVector,
    weight: Float
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        onClick = onToggle
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Orientation", style = MaterialTheme.typography.labelLarge)
                    Text(
                        if (isStrongAxis) "Strong Axis (Ixx)" else "Weak Axis (Iyy)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Switch(checked = isStrongAxis, onCheckedChange = { onToggle() })
        }
    }
}

@Composable
fun LoadsConfiguration(
    loadCases: List<LoadCase>,
    combinations: List<LoadCombination>,
    selectedCombination: LoadCombination?,
    includeSelfWeight: Boolean,
    onAddLoad: (String, Load) -> Unit,
    onRemoveLoad: (String, UUID) -> Unit,
    onSelectLoad: (String, UUID) -> Unit,
    onCombinationSelected: (LoadCombination?) -> Unit,
    onUpdateIncludeSelfWeight: (Boolean) -> Unit,
    spans: List<SpanGeometry>,
    unitSystem: UnitSystem,
    selectedLoad: Load?
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Self Weight Toggle
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = includeSelfWeight, onCheckedChange = onUpdateIncludeSelfWeight)
            Text("Include Self-Weight", style = MaterialTheme.typography.bodyMedium)
        }

        // Selected Load Case Editor
        loadCases.forEach { case ->
            LoadCaseCard(
                case = case,
                spans = spans,
                onAddLoad = { onAddLoad(case.id, it) },
                onRemoveLoad = { onRemoveLoad(case.id, it) },
                onSelectLoad = { onSelectLoad(case.id, it) },
                unitSystem = unitSystem,
                selectedLoadId = selectedLoad?.id
            )
        }
    }
}

@Composable
fun LoadCaseCard(
    case: LoadCase,
    spans: List<SpanGeometry>,
    onAddLoad: (Load) -> Unit,
    onRemoveLoad: (UUID) -> Unit,
    onSelectLoad: (UUID) -> Unit,
    unitSystem: UnitSystem,
    selectedLoadId: UUID?
) {
    val totalLength = spans.sumOf { it.length.inInches }

    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            LoadEditor(
                loads = case.loads,
                activeCaseId = case.id,
                memberLength = totalLength,
                onAddLoad = onAddLoad,
                onDeleteLoad = { onRemoveLoad(it.id) },
                onLoadSelected = { it?.let { onSelectLoad(it.id) } },
                selectedLoad = case.loads.find { it.id == selectedLoadId },
                unitSystem = unitSystem,
                spans = spans
            )
        }
    }
}

@Composable
fun InfoCard(title: String, value: String, description: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun StatusBadge(label: String, value: String, isCritical: Boolean) {
    Surface(
        color = if (isCritical) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (isCritical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (isCritical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun AnalysisSummary(
    results: BeamCalculationResults?,
    member: StructuralMember,
    unitSystem: UnitSystem,
    selectedCombination: LoadCombination?
) {
    val analysis = if (selectedCombination != null) {
        results?.analysisResult?.combinationResults?.get(selectedCombination.name) ?: results?.analysisResult
    } else {
        results?.analysisResult
    }

    if (analysis == null) return

    val displayedCombinationName = selectedCombination?.name
        ?: analysis.governingCombinationName
        ?: "Governing Envelope"
    val momentUnitLabel = UnitFormattingService.getMomentUnitSymbol(unitSystem)
    val shearUnitLabel = UnitFormattingService.getForceUnitSymbol(unitSystem)

    val momentPoints = remember(analysis, unitSystem) {
        analysis.spanResults.flatMap { it.momentDiagram }.map { p ->
            val convertedValue = if (unitSystem == UnitSystem.METRIC) {
                Moment(p.value).inNewtonMeters / 1000.0
            } else {
                Moment(p.value).inLbFt / 1000.0
            }
            p.copy(value = convertedValue)
        }
    }

    val shearPoints = remember(analysis, unitSystem) {
        analysis.spanResults.flatMap { it.shearDiagram }.map { p ->
            val convertedValue = if (unitSystem == UnitSystem.METRIC) {
                Force(p.value).inKiloNewtons
            } else {
                Force(p.value).inKips
            }
            p.copy(value = convertedValue)
        }
    }

    // deflectionDiagram values are already stored in inches (raw base-unit double,
    // same as the other diagrams) — no unit conversion, same as the "Max Deflection"
    // summary row above, which also always displays inches regardless of unit system.
    val deflectionPoints = remember(analysis) {
        analysis.spanResults.flatMap { it.deflectionDiagram }
    }

    // Station picker: lets the user request the interpolated moment/shear/
    // deflection at an arbitrary point along the member, rather than only the
    // fixed set of pre-computed diagram points. Text-input only for now — a
    // draggable on-chart marker was considered but the chart currently has no
    // gesture-handling infrastructure at all, so that's deferred as a separate,
    // bigger follow-up rather than risking a half-working drag interaction here.
    var stationInputText by remember { mutableStateOf("") }
    val stationUnitLabel = if (unitSystem == UnitSystem.METRIC) "m" else "ft"

    val overallMinX = remember(momentPoints, shearPoints, deflectionPoints) {
        (momentPoints + shearPoints + deflectionPoints).minOfOrNull { it.x.inches }
    }
    val overallMaxX = remember(momentPoints, shearPoints, deflectionPoints) {
        (momentPoints + shearPoints + deflectionPoints).maxOfOrNull { it.x.inches }
    }

    // Station values entered outside the member's length are clamped rather
    // than rejected, matching how AnalysisChart itself already clamps a marker
    // to its plotted domain.
    val stationXInches = remember(stationInputText, unitSystem, overallMinX, overallMaxX) {
        val entered = stationInputText.toDoubleOrNull() ?: return@remember null
        val minX = overallMinX ?: return@remember null
        val maxX = overallMaxX ?: return@remember null
        val inches = if (unitSystem == UnitSystem.METRIC) entered.meters.inInches else entered.feet.inInches
        inches.coerceIn(minX, maxX)
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Force Envelopes", style = MaterialTheme.typography.titleMedium)
        InfoCard(
            title = if (selectedCombination != null) "Selected Load Combination" else "Governing Load Combination",
            value = displayedCombinationName,
            description = selectedCombination?.equationText ?: "Envelope of enabled load combinations"
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusBadge("Max Moment", "${String.format("%.2f", analysis.maxMoment.inLbIn / 12000.0)} k-ft", false)
            StatusBadge("Max Shear", "${String.format("%.2f", analysis.maxShear.inPoundsForce / 1000.0)} kips", false)
        }

        // Summary Table
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ResultRow("Max Deflection", "${String.format("%.3f", analysis.maxDeflection.inInches)} in")
                ResultRow("Max Axial", "${String.format("%.1f", analysis.maxAxial.inPoundsForce)} lbs")
                ResultRow("Max Torsion", "${String.format("%.1f", analysis.maxTorsion.inLbIn)} lb-in")
            }
        }

        // Diagrams Card
        if (shearPoints.isNotEmpty() || momentPoints.isNotEmpty() || deflectionPoints.isNotEmpty()) {
            Text("Analysis Diagrams", style = MaterialTheme.typography.titleMedium)

            // Station picker
            val maxStationDisplay = remember(overallMaxX, unitSystem) {
                val maxLength = Length(overallMaxX ?: 0.0)
                if (unitSystem == UnitSystem.METRIC) maxLength.inMeters else maxLength.inFeet
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stationInputText,
                        onValueChange = { stationInputText = it },
                        label = { Text("Station ($stationUnitLabel)") },
                        placeholder = { Text("e.g. ${String.format("%.1f", maxStationDisplay / 2.0)}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (stationXInches != null) {
                        val stationMoment = interpolateAnalysisValue(momentPoints, stationXInches)
                        val stationShear = interpolateAnalysisValue(shearPoints, stationXInches)
                        val stationDeflection = interpolateAnalysisValue(deflectionPoints, stationXInches)

                        stationMoment?.let { ResultRow("Moment ($momentUnitLabel)", String.format("%.2f", it)) }
                        stationShear?.let { ResultRow("Shear ($shearUnitLabel)", String.format("%.2f", it)) }
                        stationDeflection?.let { ResultRow("Deflection (in)", String.format("%.3f", it)) }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (shearPoints.isNotEmpty()) {
                        AnalysisChart(
                            title = "Shear Force ($shearUnitLabel)",
                            points = shearPoints,
                            unitLabel = shearUnitLabel,
                            lineColor = MaterialTheme.colorScheme.secondary, // Theme-aware secondary
                            modifier = Modifier.fillMaxWidth(),
                            invertY = false,
                            markerXInches = stationXInches
                        )
                    }

                    if (shearPoints.isNotEmpty() && momentPoints.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                    }

                    if (momentPoints.isNotEmpty()) {
                        AnalysisChart(
                            title = "Bending Moment ($momentUnitLabel)",
                            points = momentPoints,
                            unitLabel = momentUnitLabel,
                            lineColor = MaterialTheme.colorScheme.primary, // Theme-aware primary
                            modifier = Modifier.fillMaxWidth(),
                            invertY = true, // Standard convention (tension side down)
                            markerXInches = stationXInches
                        )
                    }

                    if ((shearPoints.isNotEmpty() || momentPoints.isNotEmpty()) && deflectionPoints.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                    }

                    if (deflectionPoints.isNotEmpty()) {
                        AnalysisChart(
                            title = "Deflection (in)",
                            points = deflectionPoints,
                            unitLabel = "in",
                            lineColor = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.fillMaxWidth(),
                            // Downward loads solve to negative deflection values (y-up
                            // convention); no inversion needed so the diagram naturally
                            // dips down on screen for a beam sagging under gravity loads.
                            invertY = false,
                            markerXInches = stationXInches
                        )
                    }
                }
            }
        }

        // Reaction Summary
        Text("Reactions", style = MaterialTheme.typography.titleSmall)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            analysis.reactions.sortedBy { it.nodeIndex }.forEach { reaction ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Node ${reaction.nodeIndex + 1}", fontWeight = FontWeight.Bold)
                        Text("${String.format("%.1f", reaction.verticalForce.inPoundsForce)} lbs", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun DesignSummary(
    pointResults: List<PointCapacityResult>,
    detailedResult: StrengthDesignResult?,
    detailedCombinationName: String?,
    serviceabilityResults: List<ServiceabilityResult>,
    allServiceabilityResults: List<ServiceabilityResult>,
    member: StructuralMember,
    unitSystem: UnitSystem,
    // Which principal axis the member is oriented to bend about (the
    // Geometry tab's strong/weak toggle). The primary bending card and its
    // secondary-axis companion are labelled from this.
    isStrongAxis: Boolean = true,
    // Shear is shown at its own station: the worst-case (largest |V|) one,
    // or the user's chosen location. Null falls back to the governing point's shear.
    // Name of the project's building code (e.g. "IBC 2024"), shown with the standard edition.
    buildingCodeName: String? = null,
    shearCheck: StrengthCheckResult<Force>? = null,
    shearLocationInches: Double? = null,
    shearIsWorstCase: Boolean = true,
    // Where the bending / axial / combined cards are evaluated, and the
    // location the user asked for (null = worst case).
    strengthLocationInches: Double? = null,
    designLocationInches: Double? = null,
    onDesignLocationChanged: ((Double?) -> Unit)? = null,
    // Only meaningful for wood materials — null/no-op for steel, aluminum,
    // masonry. When non-null, an "Edit Adjustment Factors" entry point is
    // shown next to the read-only Design Parameters summary below.
    isWoodMaterial: Boolean = false,
    ndsAdjustmentFactors: NdsAdjustmentFactors = NdsAdjustmentFactors(),
    onAdjustmentFactorsChanged: ((NdsAdjustmentFactors) -> Unit)? = null,
    // Selected Properties for materials that have no detailed design calculator (the calculator's own
    // groups are used when there is a detailed result).
    selectedProperties: List<DesignPropertyGroup> = emptyList()
) {
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        if (detailedResult == null && selectedProperties.isNotEmpty()) {
            SelectedPropertiesCard(selectedProperties)
        }
        // 1. Critical Strength Check (Governing)
        if (detailedResult != null) {
            detailedResult.standardLabel?.let { label ->
                CodeStandardCard(label, buildingCodeName, detailedResult.codeDataNotices)
            }
            if (onDesignLocationChanged != null) {
                DesignLocationControl(
                    unitSystem = unitSystem,
                    userLocationInches = designLocationInches,
                    strengthLocationInches = strengthLocationInches,
                    onLocationChanged = onDesignLocationChanged
                )
            }
            if (detailedResult.selectedProperties.isNotEmpty()) {
                SelectedPropertiesCard(detailedResult.selectedProperties)
            }
            Text(
                if (designLocationInches != null) "Strength Checks at Selected Location" else "Governing Strength Checks",
                style = MaterialTheme.typography.titleMedium
            )
            detailedCombinationName?.let {
                InfoCard(
                    title = "Governing Load Combination",
                    value = it,
                    description = "Worst utilization location along the beam"
                )
            }

            val primaryBendingLabel = if (isStrongAxis) "Bending (Mx)" else "Bending (My)"
            val secondaryBendingLabel =
                if (isStrongAxis) "Bending (My) — secondary axis" else "Bending (Mx) — secondary axis"
            DesignCard(primaryBendingLabel, detailedResult.momentCheck, unitSystem, initiallyExpanded = true)
            // Moment about the member's other principal axis, present only when
            // the analysis produced one (wood: checked against its own capacity).
            detailedResult.secondaryMomentCheck?.let { secondary ->
                DesignCard(secondaryBendingLabel, secondary, unitSystem)
            }
            val shearCardCheck = shearCheck ?: detailedResult.shearCheck
            val shearAt = shearLocationInches?.let { formatLocation(it, unitSystem) }
            DesignCard(
                label = "Shear (Vy)",
                check = shearCardCheck,
                unitSystem = unitSystem,
                subtitle = buildString {
                    shearCardCheck.governingCombination?.takeIf { it != "Current" }?.let { append("Combination: $it") }
                    if (shearAt != null) {
                        if (isNotEmpty()) append("  \u00b7  ")
                        append(if (shearIsWorstCase) "Worst case at x = $shearAt" else "At x = $shearAt")
                    }
                }.ifEmpty { null }
            )

            if (detailedResult.axialCheck.demand.inPoundsForce != 0.0) {
                DesignCard("Axial (Px)", detailedResult.axialCheck, unitSystem)
            }

            // AISC H1-1 is a steel-specific combined-force interaction
            // equation (AISC 360 Chapter H) — it does not apply to wood.
            // Wood's combined bending + axial / biaxial checks (NDS 3.9.1 and
            // 3.9.2) come from the capacity calculator as `combinedChecks`
            // and are shown as their own collapsible cards below.
            if (!isWoodMaterial) {
                val flexRatio = detailedResult.momentCheck.utilization
                val axialRatio = detailedResult.axialCheck.utilization
                val interactionValue = if (axialRatio >= 0.2) axialRatio + (8.0/9.0) * flexRatio else (axialRatio/2.0) + flexRatio

                InteractionCard(
                    label = "H1-1 Interaction",
                    equation = if (axialRatio >= 0.2) "Pr/Pc + 8/9(Mr/Mc)" else "Pr/2Pc + Mr/Mc",
                    value = interactionValue,
                    status = if (interactionValue <= 1.0) InteractionStatus.PASS else InteractionStatus.FAIL
                )
            } else {
                detailedResult.combinedChecks.forEach { combined ->
                    CombinedCheckCard(combined)
                }
            }

            DesignParameterSummary(detailedResult, unitSystem)

            if (isWoodMaterial && onAdjustmentFactorsChanged != null) {
                var isAdjustmentFactorsDialogVisible by remember { mutableStateOf(false) }
                TextButton(onClick = { isAdjustmentFactorsDialogVisible = true }) {
                    Text("Edit Adjustment Factors")
                }
                if (isAdjustmentFactorsDialogVisible) {
                    AdjustmentFactorsEditDialog(
                        currentFactors = ndsAdjustmentFactors,
                        onDismiss = { isAdjustmentFactorsDialogVisible = false },
                        onConfirm = { factors ->
                            onAdjustmentFactorsChanged(factors)
                            isAdjustmentFactorsDialogVisible = false
                        }
                    )
                }
            }
        }

        // 2. Serviceability Checks
        if (serviceabilityResults.isNotEmpty()) {
            // Own inner Column with tight spacing — the outer 24dp spacedBy is
            // meant to separate major sections (Strength vs Serviceability),
            // not pad between every card within this one. Screen space is
            // scarce here; readability doesn't need 24dp between a title, a
            // summary list, and each card.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Serviceability Checks", style = MaterialTheme.typography.titleMedium)

                // Clean per-span overview — one row per span, its OWN worst
                // (governing) criterion only, regardless of which span(s) the
                // detailed cards below happen to be scoped to. This is the only
                // place a beam with 3+ spans can see every span's deflection
                // status at once; the detailed cards further down only ever
                // show the strength-governing span plus whichever single span
                // has the single worst deflection member-wide.
                if (member.spans.size > 1) {
                    SpanDeflectionSummaryList(allServiceabilityResults, member)
                }

                // Only label which span a card belongs to when more than one span is
                // actually represented (e.g. strength governs on one span, deflection
                // on another) — a single-span beam, or a multi-span one where both
                // happen to coincide, doesn't need the extra label cluttering it.
                val distinctSpanIds = serviceabilityResults.mapNotNull { it.spanId }.distinct()
                val showSpanLabel = distinctSpanIds.size > 1
                serviceabilityResults.forEach { res ->
                    val spanLabel = res.spanId
                        ?.let { id -> member.spans.indexOfFirst { it.id == id } }
                        ?.takeIf { it >= 0 }
                        ?.let { "Span ${it + 1}" }
                    ServiceabilityCard(res, unitSystem, spanLabel = spanLabel.takeIf { showSpanLabel })
                }
            }
        }
    }
}

/**
 * A compact, one-row-per-span overview of which serviceability criterion
 * governs each span and by how much — the "clean list" view for beams with
 * more spans than the two detailed cards below can show at once. Each row
 * uses that span's OWN worst criterion (its own highest utilization among
 * whatever criteria apply to it), independent of what governs the member
 * as a whole.
 */
@Composable
private fun SpanDeflectionSummaryList(
    allServiceabilityResults: List<ServiceabilityResult>,
    member: StructuralMember
) {
    val bySpanId = allServiceabilityResults.filter { it.spanId != null }.groupBy { it.spanId }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            member.spans.forEachIndexed { index, span ->
                val governing = bySpanId[span.id]?.maxByOrNull { it.utilization } ?: return@forEachIndexed
                val isFail = governing.utilization > 1.0

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Span ${index + 1}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text(governing.criterion.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    }
                    Text(
                        governing.lOverValueLabel(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isFail) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    Text(
                        String.format("%.2f", governing.utilization),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isFail) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
                if (index < member.spans.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                }
            }
        }
    }
}

@Composable
fun PointCapacityCard(label: String, result: PointCapacityResult, unitSystem: UnitSystem) {
    // Legacy - replaced by DesignSummary/DesignCard
}

/**
 * The calculated L/value for a serviceability result — e.g. an actual
 * deflection that works out to L/420 against an allowable of L/360.
 * [ServiceabilityResult] doesn't store the span length directly, but it's
 * recoverable from allowableDeflection and the criterion's own denominator
 * (allowableDeflection = spanLength / spanDenominator), so no model change
 * is needed to add this. Null for an (effectively) zero actual deflection,
 * shown as L/∞ rather than a meaningless huge number.
 */
fun ServiceabilityResult.calculatedLOverValue(): Int? {
    val denominator = criterion.spanDenominator
    val actualInches = abs(actualDeflection.inInches)
    if (denominator <= 0 || actualInches <= 1e-9) return null
    val spanLengthInches = allowableDeflection.inInches * denominator
    return (spanLengthInches / actualInches).roundToInt()
}

private fun ServiceabilityResult.lOverValueLabel(): String =
    calculatedLOverValue()?.let { "L/$it" } ?: "L/\u221E"

@Composable
fun ServiceabilityCard(result: ServiceabilityResult, unitSystem: UnitSystem, spanLabel: String? = null) {
    val isFail = result.utilization > 1.0

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isFail) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (isFail) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            if (spanLabel != null) {
                Text(
                    spanLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(result.criterion.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                StatusBadgeSmall(
                    label = "RATIO",
                    value = String.format("%.2f", result.utilization),
                    isCritical = isFail
                )
            }

            Spacer(Modifier.height(4.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Actual", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text("${String.format("%.3f", result.actualDeflection.inInches)} in", style = MaterialTheme.typography.bodyMedium)
                }
                Column {
                    Text("Calculated", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text(result.lOverValueLabel(), style = MaterialTheme.typography.bodyMedium)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Allowable", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text("${String.format("%.3f", result.allowableDeflection.inInches)} in", style = MaterialTheme.typography.bodyMedium)
                }
            }

            Text(result.criterion.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(top = 2.dp))
            result.basis?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

@Composable
fun ResultRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DesignCard(
    label: String,
    check: StrengthCheckResult<*>,
    unitSystem: UnitSystem,
    initiallyExpanded: Boolean = false,
    // Extra line under the governing equation — e.g. which combination and
    // station a card describes when it differs from the other cards.
    subtitle: String? = null
) {
    val isFail = check.utilization > 1.0
    val demandStr = when (val d = check.demand) {
        is Moment -> "${String.format("%.1f", d.inLbIn / 12000.0)} k-ft"
        is Force -> "${String.format("%.1f", d.inPoundsForce / 1000.0)} kips"
        else -> d.toString()
    }
    val capacityStr = when (val c = check.capacity) {
        is Moment -> "${String.format("%.1f", c.inLbIn / 12000.0)} k-ft"
        is Force -> "${String.format("%.1f", c.inPoundsForce / 1000.0)} kips"
        else -> c.toString()
    }
    // Collapsed by default (except the first card, by caller's choice) —
    // with up to 7 checks' worth of multi-step derivations on this tab
    // once every NDS condition is covered, showing all of them expanded
    // at once would be an overwhelming wall of equations most of the time.
    var isExpanded by remember(label) { mutableStateOf(initiallyExpanded) }
    val hasTraces = check.traces.isNotEmpty()

    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .let { if (hasTraces) it.clickable { isExpanded = !isExpanded } else it }
                .padding(16.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    check.governingMode?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    subtitle?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        progress = check.utilization.toFloat().coerceAtMost(1f),
                        modifier = Modifier.size(32.dp),
                        color = getUtilizationColor(check.utilization),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeWidth = 4.dp
                    )
                    if (hasTraces) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse development" else "Expand development",
                            modifier = Modifier.padding(start = 4.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Demand", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text(demandStr, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Ratio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text(formatUtilization(check.utilization), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = getUtilizationColor(check.utilization))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Capacity", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text(capacityStr, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                }
            }

            if (hasTraces && isExpanded) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                check.traces.forEach { trace ->
                    EquationTraceItem(trace)
                }
            }
        }
    }
}

/**
 * Which code / standard edition the design was run against, and what the
 * calculator does NOT have backing for under it. Values missing for the
 * selected edition (another edition's numbers standing in) and rules the
 * calculator doesn't apply are shown in the error color and the card opens
 * expanded; items merely not yet checked against the edition's pages are
 * listed but don't demand attention. Silent use of another edition's values
 * is what this exists to prevent.
 */
@Composable
private fun CodeStandardCard(
    standardLabel: String,
    buildingCodeName: String?,
    notices: List<CodeDataNotice>
) {
    val severe = notices.filter {
        it.status == CodeDataStatus.NOT_SOURCED || it.status == CodeDataStatus.NOT_IMPLEMENTED
    }
    var isExpanded by remember(standardLabel, severe.size) { mutableStateOf(severe.isNotEmpty()) }
    val accent = if (severe.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            if (severe.isNotEmpty()) 2.dp else 1.dp,
            if (severe.isNotEmpty()) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .let { if (notices.isNotEmpty()) it.clickable { isExpanded = !isExpanded } else it }
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Code and Standard: $standardLabel" + (buildingCodeName?.let { " ($it)" } ?: ""),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        when {
                            severe.isNotEmpty() ->
                                "${severe.size} item${if (severe.size == 1) "" else "s"} not available for $standardLabel \u2014 results are provisional"
                            notices.isNotEmpty() ->
                                "${notices.size} item${if (notices.size == 1) "" else "s"} not yet checked against $standardLabel"
                            else -> "All design values sourced for $standardLabel"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                if (notices.isNotEmpty()) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.outline
                    )
                }
            }
            if (isExpanded) {
                notices.sortedByDescending { it.status.ordinal }.forEach { n ->
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                    )
                    val statusText = when (n.status) {
                        CodeDataStatus.NOT_SOURCED -> "Values not available for this edition"
                        CodeDataStatus.NOT_IMPLEMENTED -> "Not implemented"
                        CodeDataStatus.UNVERIFIED -> "Not yet checked"
                        CodeDataStatus.VERIFIED -> "Verified"
                    }
                    val statusColor = when (n.status) {
                        CodeDataStatus.NOT_SOURCED, CodeDataStatus.NOT_IMPLEMENTED -> MaterialTheme.colorScheme.error
                        CodeDataStatus.UNVERIFIED -> MaterialTheme.colorScheme.outline
                        CodeDataStatus.VERIFIED -> MaterialTheme.colorScheme.primary
                    }
                    Text(n.dataset, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text(statusText, style = MaterialTheme.typography.labelSmall, color = statusColor, fontWeight = FontWeight.Bold)
                    Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}

/** A station location as text in the project's units: "12.50 ft" or "3.810 m". */
private fun formatLocation(inches: Double, unitSystem: UnitSystem): String =
    if (unitSystem == UnitSystem.METRIC) String.format("%.3f m", inches * 0.0254)
    else String.format("%.2f ft", inches / 12.0)

/**
 * Lets the user pick a location along the member (same global x as the
 * Analysis tab's station picker, in ft or m) at which to see the design
 * calculation; blank means worst case. Says what each card is showing.
 */
@Composable
private fun DesignLocationControl(
    unitSystem: UnitSystem,
    userLocationInches: Double?,
    strengthLocationInches: Double?,
    onLocationChanged: (Double?) -> Unit
) {
    var text by remember { mutableStateOf("") }
    val unitLabel = if (unitSystem == UnitSystem.METRIC) "m" else "ft"
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Design Location", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { entered ->
                        text = entered
                        val v = entered.toDoubleOrNull()
                        onLocationChanged(
                            if (v == null) null
                            else if (unitSystem == UnitSystem.METRIC) v.meters.inInches else v.feet.inInches
                        )
                    },
                    label = { Text("Location x ($unitLabel from member start)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                if (userLocationInches != null) {
                    TextButton(onClick = { text = ""; onLocationChanged(null) }) { Text("Worst case") }
                }
            }
            Text(
                if (userLocationInches != null && strengthLocationInches != null)
                    "All checks are evaluated at exactly x = ${formatLocation(strengthLocationInches, unitSystem)}."
                else
                    "Leave blank for worst case: bending, axial and combined checks at the governing point" +
                        (strengthLocationInches?.let { " (x = ${formatLocation(it, unitSystem)})" } ?: "") +
                        "; shear at the station with the largest shear.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

/**
 * The material, section, adjustment factors and unbraced / effective lengths
 * the checks below actually used, grouped and collapsible, so a calculation's
 * inputs can be checked without reverse-engineering them from the traces.
 */
@Composable
private fun SelectedPropertiesCard(groups: List<DesignPropertyGroup>) {
    var isExpanded by remember { mutableStateOf(false) }
    fun value(group: String, symbol: String) =
        groups.firstOrNull { it.title == group }?.rows?.firstOrNull { it.symbol == symbol }?.value
    val summary = listOfNotNull(
        value("Material", "Species"), value("Material", "Grade"), value("Section", "Size")
    ).joinToString("  \u00b7  ")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().clickable { isExpanded = !isExpanded }.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Selected Properties", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (summary.isNotEmpty()) {
                        Text(summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse properties" else "Expand properties",
                    tint = MaterialTheme.colorScheme.outline
                )
            }
            if (isExpanded) {
                groups.forEach { group ->
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                    )
                    Text(group.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    group.rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                row.symbol,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(0.34f)
                            )
                            Text(
                                row.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.weight(0.38f)
                            )
                            Text(
                                row.value,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                modifier = Modifier.weight(0.28f)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * A utilization ratio as text. An infinite (or NaN) ratio means the member
 * cannot be made to satisfy the check at all — zero capacity against a real
 * demand, e.g. a slenderness limit exceeded, or a stability precondition like
 * fc < FcE violated — so it reads "N.G." (no good) instead of "Infinity".
 */
private fun formatUtilization(value: Double, decimals: Int = 2): String =
    if (value.isNaN() || value.isInfinite()) "N.G." else String.format("%.${decimals}f", value)

/**
 * One NDS 3.9 combined-stress check (bending + tension, bending + compression,
 * or biaxial bending): the governing ratio up front, and — when expanded — each
 * interaction equation's value against its limit, the full development
 * (stresses, adjusted design values, buckling stresses) as equation traces, and
 * any notes the reader should see (assumptions, why a ratio is N.G.).
 * Collapsed by default, like the other check cards.
 */
@Composable
private fun CombinedCheckCard(check: CombinedStressCheck) {
    var isExpanded by remember(check.label, check.clause) { mutableStateOf(false) }
    val hasDetail = check.equations.isNotEmpty() || check.traces.isNotEmpty() || check.notes.isNotEmpty()
    val ratioColor = getUtilizationColor(check.utilization)

    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .let { if (hasDetail) it.clickable { isExpanded = !isExpanded } else it }
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(check.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${check.clause} — governed by ${check.governingEquation}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Ratio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text(
                        formatUtilization(check.utilization),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = ratioColor
                    )
                }
                if (hasDetail) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse development" else "Expand development",
                        modifier = Modifier.padding(start = 8.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                }
            }

            if (hasDetail && isExpanded) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                )
                check.equations.forEach { eq ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(eq.equation, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "${formatUtilization(eq.value, 3)} ${if (eq.isStrictLimit) "<" else "≤"} " +
                                "${String.format("%.1f", eq.limit)}  ${if (eq.passes) "OK" else "N.G."}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (eq.passes) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error
                        )
                    }
                }
                check.traces.forEach { trace ->
                    EquationTraceItem(trace)
                }
                check.notes.forEach { note ->
                    Text(
                        note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun InteractionCard(
    label: String,
    equation: String,
    value: Double,
    status: InteractionStatus,
    trace: DesignEquationTrace? = null
) {
    val isFail = status == InteractionStatus.FAIL

    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (isFail) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f),
        border = androidx.compose.foundation.BorderStroke(2.dp, getUtilizationColor(value))
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(equation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(formatUtilization(value), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = getUtilizationColor(value))
                Text(if (isFail) "FAIL" else "PASS", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = getUtilizationColor(value))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesignParameterSummary(result: StrengthDesignResult, unitSystem: UnitSystem) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Design Parameters", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))

            // FlowRow for parameters
            FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                result.designParameters.forEach { (key, value) ->
                    Column {
                        Text(key, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EquationTraceItem(trace: DesignEquationTrace) {
    // The old layout crammed the full substituted equation into one
    // monospace line with no wrap-point awareness — fine for something
    // short, but a multi-term AISC formula (e.g. the elastic-LTB case)
    // easily runs 100+ characters and wraps mid-token into an unreadable
    // jumble on a phone-width screen, which is what prompted the rotation
    // in the first place. Leading with a wrapping "given" list of each
    // variable's substituted value (short, self-contained chips that each
    // wrap cleanly on their own) gives a readable trace at any width; the
    // full substituted-equation string is kept below for anyone who wants
    // the literal audit trail, but it's no longer the only way to read it.
    var isVariableInfoVisible by remember(trace) { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(trace.codeReference, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            if (trace.variables.isNotEmpty()) {
                IconButton(
                    onClick = { isVariableInfoVisible = true },
                    modifier = Modifier.size(20.dp).padding(start = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "What do these variables mean?",
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Text(
            trace.symbolicEquation,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 2.dp)
        )

        if (isVariableInfoVisible) {
            AlertDialog(
                onDismissRequest = { isVariableInfoVisible = false },
                title = { Text(trace.symbolicEquation) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        trace.variables.keys.forEach { name ->
                            val description = ndsVariableDescriptions[name]
                                ?: ndsVariableDescriptions[name.trimEnd('1', '2')]
                            Column {
                                Text(name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    description ?: "No description available for this variable.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { isVariableInfoVisible = false }) { Text("Close") }
                }
            )
        }

        if (trace.variables.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                trace.variables.forEach { (name, value) ->
                    Text(
                        "$name = ${formatTraceVariable(value)}",
                        style = androidx.compose.ui.text.TextStyle(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 12.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Text(
            trace.substitutedEquation,
            style = androidx.compose.ui.text.TextStyle(
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 15.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            "= ${trace.result} ${trace.units}",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

/**
 * Short, plain-language descriptions for the variable names that show up
 * in [DesignEquationTrace.variables] across the NDS wood and AISC steel
 * checks, shown via the info button next to each trace's equation.
 * Looked up by exact name first, then with a trailing axis digit ("1"/"2")
 * stripped, so e.g. "FcE1" and "FcE2" both fall back to the "FcE" entry
 * without needing two near-duplicate descriptions.
 */
private val ndsVariableDescriptions: Map<String, String> = mapOf(
    "Fb" to "Reference (tabulated) bending design value, before any adjustment factors.",
    "Ft" to "Reference tension design value parallel to grain, before adjustment factors.",
    "Fv" to "Reference shear design value parallel to grain, before adjustment factors.",
    "Fc" to "Reference compression design value parallel to grain, before adjustment factors.",
    "F*c" to "Fc multiplied by every adjustment factor except the column stability factor CP.",
    "F'c" to "Fc multiplied by every applicable adjustment factor, including CP — the final adjusted compression design value.",
    "F'b" to "Fb multiplied by every applicable adjustment factor — the final adjusted bending design value.",
    "F't" to "Ft multiplied by every applicable adjustment factor — the final adjusted tension design value.",
    "F'v" to "Fv multiplied by every applicable adjustment factor — the final adjusted shear design value.",
    "CD" to "Load duration factor — accounts for how long the governing load is sustained (NDS 2.3.2). Shorter-duration loads allow a higher design value.",
    "CM" to "Wet service factor — reduces design values for members used where moisture content stays elevated in service (NDS Table 4A/4B/5A).",
    "Ct" to "Temperature factor — reduces design values for sustained exposure above 100°F (NDS 2.3.3).",
    "CL" to "Beam stability factor — accounts for lateral-torsional buckling of the compression edge between points of lateral support (NDS 3.3.3).",
    "CF" to "Size factor — adjusts bending, tension, and compression values for sawn-lumber member size (NDS 4.3.6, Table 4A/4B).",
    "Cfu" to "Flat use factor — applies when a member is loaded on its wide face instead of the standard edgewise orientation (NDS 4.3.7).",
    "Ci" to "Incising factor — reduces design values for lumber incised for preservative treatment (NDS 4.3.8).",
    "Cr" to "Repetitive member factor — increases Fb for 2\"–4\" dimension lumber in a qualifying repetitive-member system (NDS 4.3.9).",
    "CP" to "Column stability factor — accounts for buckling of a compression member about its weak axis (NDS 3.7.1).",
    "CV" to "Volume factor — the glulam equivalent of CL/CF for bending; larger members get a lower factor (NDS 5.3.6). The lesser of CL and CV governs.",
    "E" to "Reference modulus of elasticity, before adjustment factors — governs deflection.",
    "Emin" to "Reference modulus of elasticity for stability calculations (beam and column buckling) — a reduced, more conservative value than E.",
    "E'min" to "Emin multiplied by applicable adjustment factors — the adjusted stability modulus used directly in FcE and CL/CP.",
    "FcE" to "Critical (Euler) buckling stress for the member's slenderness — compared against F*c to derive the stability factor.",
    "FbE" to "Critical (Euler) buckling stress for a bending member — compared against F*b to derive the beam stability factor CL.",
    "le/d" to "Slenderness ratio — effective unbraced length divided by the relevant section dimension. Must not exceed 50 per NDS 3.7.1.",
    "c" to "Buckling-curve constant used in the CP/CL formula — 0.8 for sawn lumber, 0.9 for glulam/structural composite lumber.",
    "A" to "Cross-sectional area of the member.",
    "Sx" to "Section modulus about the strong (x-x) axis — bending capacity is Fb multiplied by this.",
    "Sy" to "Section modulus about the weak (y-y) axis — used for flatwise bending, where the load acts on the member's wide face.",
    "Fby" to "Reference bending design value for bending about the weak (y-y) axis — tabulated separately from Fb for glulam (NDS Table 5A/5C). Sawn lumber has one tabulated Fb for both axes.",
    "F'by" to "Fby multiplied by every applicable adjustment factor (CL = 1.0 for flatwise bending) — the final adjusted weak-axis bending design value.",
    "F*b" to "Fb multiplied by every adjustment factor except the beam stability factor CL (NDS 3.9.1). For glulam the volume factor CV is included. Used in Eq. 3.9-1 and to derive CL.",
    "F*b1" to "F*b for bending about the strong (x-x) axis: every adjustment factor except CL (NDS 3.9.1).",
    "F*b2" to "F*b for bending about the weak (y-y) axis: every adjustment factor except CL — flatwise bending has no CL (NDS 3.9.1).",
    "F**b" to "Fb multiplied by every adjustment factor except the volume factor CV, so CL stays in (NDS 3.9.1). Used in Eq. 3.9-2. For sawn lumber, which has no CV, this equals F'b.",
    "F**b1" to "F**b for bending about the strong (x-x) axis: every adjustment factor except CV (NDS 3.9.1, Eq. 3.9-2).",
    "F**b2" to "F**b for bending about the weak (y-y) axis (NDS 3.9.1, Eq. 3.9-2).",
    "F'b1" to "Final adjusted bending design value for the strong (x-x) axis, including the beam stability factor CL (or the lesser of CL and CV for glulam).",
    "F'b2" to "Final adjusted bending design value for the weak (y-y) axis (CL = 1.0, flat use factor Cfu applies).",
    "ft" to "Actual tensile stress parallel to grain: axial tension T divided by the member's cross-sectional area.",
    "fc" to "Actual compressive stress parallel to grain: axial compression P divided by the member's cross-sectional area.",
    "fb1" to "Actual bending stress about the strong (x-x) axis: moment about that axis divided by Sx.",
    "fb2" to "Actual bending stress about the weak (y-y) axis: moment about that axis divided by Sy.",
    "T" to "Axial tension demand on the member at this station, from the governing load combination.",
    "P" to "Axial compression demand on the member at this station, from the governing load combination.",
    "M" to "Bending moment about the axis being checked at this station.",
    "RB" to "Slenderness ratio for bending members, sqrt(le x d / b^2) (NDS 3.3.3.6). Must not exceed 50 (NDS 3.3.3.7).",
    "KF\u03c6\u03bb" to "LRFD only. The product of the format conversion factor KF (NDS Table 2.3.5), the resistance factor \u03c6 (Table 2.3.6) and the time effect factor \u03bb (Appendix N, set per load combination) that multiplies the reference design value in place of CD. It is applied before the stability factors are computed, so CL and CP see it.",
    "lu" to "Unbraced length of the compression edge — the distance between points of lateral support for the axis being checked. Strong-axis and weak-axis bending, and the two column-buckling planes, can each have a different one.",
    "lu/d" to "Unbraced length divided by the member's depth in the plane of bending. It selects the row of NDS Table 3.3.3 used for the effective length (below 7, 7 to 14.3, or above 14.3).",
    "le" to "Effective length of the compression edge, accounting for how the load and bracing affect lateral buckling (NDS Table 3.3.3). With the load pattern not specified, the table's footnote 1 expressions are used: 2.06 lu (lu/d < 7), 1.63 lu + 3d (7 to 14.3), or 1.84 lu (> 14.3) — never less than any specific row of the table.",
    "le1" to "Effective length for buckling in the plane of strong-axis (x-x) bending — taken equal to the unbraced length.",
    "le2" to "Effective length for buckling in the plane of weak-axis (y-y) bending — taken equal to the unbraced length.",
    "d" to "Depth of the member in the plane of bending (the larger face dimension for edgewise bending).",
    "d1" to "Dimension of the wide face — the depth for strong-axis (edgewise) bending, used with le1 (NDS 3.9.2).",
    "d2" to "Dimension of the narrow face — the breadth for weak-axis (flatwise) bending, used with le2 (NDS 3.9.2).",
    "b" to "Breadth (width) of the member — the dimension perpendicular to the depth d.",
    "FcE1" to "Critical buckling stress for buckling in the strong-axis plane, 0.822 E'min / (le1/d1)^2 (NDS 3.9.2). The member must have fc < FcE1 for Eq. 3.9-3 to apply.",
    "FcE2" to "Critical buckling stress for buckling in the weak-axis plane, 0.822 E'min / (le2/d2)^2 (NDS 3.9.2). The member must have fc < FcE2 for Eq. 3.9-3 to apply.",
    "FbE/F*b" to "Ratio of the critical beam buckling stress to F*b — the single input to the beam stability factor CL formula (NDS Eq. 3.3-6).",
    "FcE/F*c" to "Ratio of the critical column buckling stress to F*c — the single input to the column stability factor CP formula (NDS 3.7.1).",
    "G" to "Specific gravity, used for fastener design — not a design-value adjustment factor itself.",
)

/** Trims a substituted-variable value to a compact, readable form for the
 *  "given" chips — whole numbers show with no decimal noise, everything
 *  else is capped at 3 decimals with trailing zeros trimmed. */
private fun formatTraceVariable(value: Double): String {
    if (value.isNaN() || value.isInfinite()) return value.toString()
    return if (value == value.toLong().toDouble() && kotlin.math.abs(value) < 1_000_000) {
        value.toLong().toString()
    } else {
        String.format("%.3f", value).trimEnd('0').trimEnd('.')
    }
}
