package com.example.ui.calculator

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.catalog.AreaUnit
import com.example.data.catalog.CropProfile
import com.example.ui.fertilizer.FertilizerAreaUnit
import com.example.ui.fertilizer.FertilizerCalculatorScreen
import com.example.ui.fertilizer.FertilizerCrop
import com.example.ui.fertilizer.FertilizerCalculatorViewModel
import kotlinx.coroutines.flow.collect

/**
 * A single agronomy destination with two top-level modes, matching the
 * expandable two-mode selector used by Plant Doctor.
 * Existing calculation engines and their saved state remain intact.
 */
@Composable
fun UnifiedAgronomyScreen(
    calculatorViewModel: CalculatorViewModel,
    fertilizerViewModel: FertilizerCalculatorViewModel,
    initialNpkMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    var showNpk by rememberSaveable { mutableStateOf(initialNpkMode) }

    // Keep the shared farm context (crop + area) aligned across both services.
    // Calculation engines and soil measurements remain independent.
    LaunchedEffect(calculatorViewModel, fertilizerViewModel) {
        // Initialize the NPK tab from the same saved farm context shown by soil/irrigation.
        val startingSoil = calculatorViewModel.uiState.value
        FertilizerCrop.entries.firstOrNull { it.name == startingSoil.selectedCrop.name }
            ?.let(fertilizerViewModel::selectCrop)
        val startingArea = startingSoil.areaInput.replace(',', '.').toDoubleOrNull()
        if (startingArea != null && startingArea > 0.0) {
            val startingUnit = when (startingSoil.areaUnit) {
                AreaUnit.HECTARE -> FertilizerAreaUnit.HECTARE
                AreaUnit.SQUARE_METER -> FertilizerAreaUnit.SQUARE_METER
            }
            fertilizerViewModel.setFarmArea(startingSoil.areaInput, startingUnit)
        }

        var previousSoil = calculatorViewModel.uiState.value
        var previousNpk = fertilizerViewModel.uiState.value

        snapshotFlow {
            calculatorViewModel.uiState.value to fertilizerViewModel.uiState.value
        }.collect { (soil, npk) ->
            val soilCropChanged = soil.selectedCrop != previousSoil.selectedCrop
            val npkCropChanged = npk.selectedCrop.name != previousNpk.selectedCrop.name
            val soilAreaChanged = soil.areaInput != previousSoil.areaInput ||
                soil.areaUnit != previousSoil.areaUnit
            val npkAreaChanged = npk.areaInput != previousNpk.areaInput ||
                npk.areaUnit != previousNpk.areaUnit

            previousSoil = soil
            previousNpk = npk

            if (soilCropChanged && !npkCropChanged) {
                FertilizerCrop.entries.firstOrNull { it.name == soil.selectedCrop.name }
                    ?.let(fertilizerViewModel::selectCrop)
            } else if (npkCropChanged && !soilCropChanged) {
                CropProfile.entries.firstOrNull { it.name == npk.selectedCrop.name }
                    ?.let(calculatorViewModel::selectCrop)
            }

            if (soilAreaChanged && !npkAreaChanged) {
                val value = soil.areaInput.replace(',', '.').toDoubleOrNull()
                if (value != null && value > 0.0) {
                    when (soil.areaUnit) {
                        AreaUnit.HECTARE ->
                            fertilizerViewModel.setFarmArea(soil.areaInput, FertilizerAreaUnit.HECTARE)
                        AreaUnit.SQUARE_METER ->
                            fertilizerViewModel.setFarmArea(soil.areaInput, FertilizerAreaUnit.SQUARE_METER)
                    }
                }
            } else if (npkAreaChanged && !soilAreaChanged) {
                val value = npk.areaInput.replace(',', '.').toDoubleOrNull()
                if (value != null && value > 0.0) {
                    when (npk.areaUnit) {
                        FertilizerAreaUnit.HECTARE ->
                            calculatorViewModel.setFarmArea(npk.areaInput, AreaUnit.HECTARE)
                        FertilizerAreaUnit.DUNAM ->
                            calculatorViewModel.setFarmArea((value * 0.1).toString(), AreaUnit.HECTARE)
                        FertilizerAreaUnit.SQUARE_METER ->
                            calculatorViewModel.setFarmArea(npk.areaInput, AreaUnit.SQUARE_METER)
                    }
                }
            }
        }
    }

    val soilWeight by animateFloatAsState(
        targetValue = if (!showNpk) 1.65f else 0.85f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "agronomy_soil_tab_width"
    )
    val npkWeight by animateFloatAsState(
        targetValue = if (showNpk) 1.65f else 0.85f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
        label = "agronomy_npk_tab_width"
    )

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("agronomy_module_tabs"),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(soilWeight)
                    .height(70.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { showNpk = false }
                    .testTag("agronomy_irrigation_tab"),
                color = if (!showNpk) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(
                    1.dp,
                    if (!showNpk) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.WaterDrop,
                        contentDescription = null,
                        tint = if (!showNpk) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(25.dp)
                    )
                    AnimatedVisibility(
                        visible = !showNpk,
                        enter = fadeIn(spring()) + expandHorizontally(spring()),
                        exit = fadeOut(spring()) + shrinkHorizontally(spring())
                    ) {
                        Text(
                            text = "التربة والري",
                            modifier = Modifier.padding(start = 8.dp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .weight(npkWeight)
                    .height(70.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { showNpk = true }
                    .testTag("agronomy_npk_tab"),
                color = if (showNpk) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(
                    1.dp,
                    if (showNpk) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Science,
                        contentDescription = null,
                        tint = if (showNpk) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(25.dp)
                    )
                    AnimatedVisibility(
                        visible = showNpk,
                        enter = fadeIn(spring()) + expandHorizontally(spring()),
                        exit = fadeOut(spring()) + shrinkHorizontally(spring())
                    ) {
                        Text(
                            text = "التسميد و NPK",
                            modifier = Modifier.padding(start = 8.dp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (showNpk) {
                FertilizerCalculatorScreen(
                    viewModel = fertilizerViewModel,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CalculatorScreen(
                    viewModel = calculatorViewModel,
                    modifier = Modifier.fillMaxSize(),
                    onOpenNpkCalculator = { showNpk = true }
                )
            }
        }
    }
}
