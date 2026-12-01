package com.example.ui.calculator

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.fertilizer.FertilizerCalculatorScreen
import com.example.ui.fertilizer.FertilizerCalculatorViewModel

/**
 * One entry point for the soil, irrigation and crop-nutrition tools.
 * The existing calculators remain separate workflows so their established
 * formulas, preferences and saved NPK history are preserved during integration.
 */
@Composable
fun UnifiedAgronomyScreen(
    calculatorViewModel: CalculatorViewModel,
    fertilizerViewModel: FertilizerCalculatorViewModel,
    initialNpkMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    var showNpk by remember(initialNpkMode) { mutableStateOf(initialNpkMode) }

    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("agronomy_module_tabs")
        ) {
            SegmentedButton(
                selected = !showNpk,
                onClick = { showNpk = false },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("agronomy_irrigation_tab")
            ) {
                Text("التربة والري")
            }
            SegmentedButton(
                selected = showNpk,
                onClick = { showNpk = true },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("agronomy_npk_tab")
            ) {
                Text("التسميد و NPK")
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
