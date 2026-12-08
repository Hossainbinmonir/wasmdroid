package com.example.ui.apps

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.WasmdroidPalette
import java.text.DecimalFormat

@Composable
fun CalculatorScreen() {
    var display by remember { mutableStateOf("0") }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var accumulator by remember { mutableStateOf<Double?>(null) }
    var resetOnNextDigit by remember { mutableStateOf(false) }

    val fmt = remember { DecimalFormat("#.##########") }

    fun compute(a: Double, b: Double, op: String): Double = when (op) {
        "+" -> a + b
        "−" -> a - b
        "×" -> a * b
        "÷" -> if (b == 0.0) Double.NaN else a / b
        else -> b
    }

    fun onKey(key: String) {
        when (key) {
            "AC" -> {
                display = "0"
                pendingOp = null
                accumulator = null
                resetOnNextDigit = false
            }
            "⌫" -> {
                if (resetOnNextDigit || display.length <= 1 || display == "Error") {
                    display = "0"
                    resetOnNextDigit = false
                } else {
                    display = display.dropLast(1)
                }
            }
            "+", "−", "×", "÷" -> {
                val value = display.toDoubleOrNull() ?: 0.0
                if (accumulator != null && pendingOp != null && !resetOnNextDigit) {
                    val result = compute(accumulator!!, value, pendingOp!!)
                    accumulator = result
                    display = if (result.isNaN()) "Error" else fmt.format(result)
                } else {
                    accumulator = value
                }
                pendingOp = key
                resetOnNextDigit = true
            }
            "=" -> {
                val value = display.toDoubleOrNull() ?: 0.0
                if (accumulator != null && pendingOp != null) {
                    val result = compute(accumulator!!, value, pendingOp!!)
                    display = if (result.isNaN()) "Error" else fmt.format(result)
                    accumulator = null
                    pendingOp = null
                    resetOnNextDigit = true
                }
            }
            "%" -> {
                val value = display.toDoubleOrNull() ?: 0.0
                display = fmt.format(value / 100.0)
            }
            "." -> {
                if (resetOnNextDigit) {
                    display = "0."
                    resetOnNextDigit = false
                } else if (!display.contains(".")) {
                    display += "."
                }
            }
            else -> {
                if (resetOnNextDigit || display == "0" || display == "Error") {
                    display = key
                    resetOnNextDigit = false
                } else if (display.length < 14) {
                    display += key
                }
            }
        }
    }

    val rows = listOf(
        listOf("AC", "⌫", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "−"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "=")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1D19))
            .padding(16.dp),
        verticalArrangement = Arrangement.Bottom
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.End
        ) {
            if (pendingOp != null && accumulator != null) {
                Text(
                    text = "${fmt.format(accumulator)} $pendingOp",
                    style = MaterialTheme.typography.titleMedium,
                    color = WasmdroidPalette.GateMutedText
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = display,
                fontSize = 48.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calc_display")
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { key ->
                        val isOp = key in setOf("÷", "×", "−", "+", "=")
                        val isUtil = key in setOf("AC", "⌫", "%")
                        val bg = when {
                            key == "=" -> WasmdroidPalette.OlivePrimary
                            isOp -> Color(0xFF394A2F)
                            isUtil -> Color(0xFF32363B)
                            else -> Color(0xFF25292E)
                        }
                        Box(
                            modifier = Modifier
                                .weight(if (key == "0") 2f else 1f)
                                .height(64.dp)
                                .clip(CircleShape)
                                .background(bg)
                                .clickable { onKey(key) }
                                .testTag("calc_key_$key"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = key,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
