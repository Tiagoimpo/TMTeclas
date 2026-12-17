package com.tmteclas.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

enum class ControlInspectSource { TOUCH, MIDI }

data class InspectedControlState(
    val id: String,
    val label: String,
    val scopeLabel: String,
    val value: Float,
    val valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    val formattedValue: String,
    val source: ControlInspectSource = ControlInspectSource.TOUCH,
    val pulseTick: Long = 0L,
    val onChange: (Float) -> Unit = {}
)

@Composable
fun ControlInspectOverlay(
    state: InspectedControlState?,
    autoDismissMidiMs: Long = 1200L,
    onDismiss: () -> Unit
) {
    LaunchedEffect(state?.id, state?.pulseTick, state?.source) {
        if (state != null && state.source == ControlInspectSource.MIDI) {
            delay(autoDismissMidiMs)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = state != null,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        val current = state ?: return@AnimatedVisibility
        val targetScale by animateFloatAsState(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "inspectScale"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xB805080D))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 280.dp, max = 380.dp)
                    .scale(targetScale)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF101722))
                    .border(
                        width = 1.5.dp,
                        color = if (current.source == ControlInspectSource.MIDI) Color(0xFF22D3EE) else Color(0xFF38BDF8),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = current.scopeLabel.uppercase(),
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (current.source == ControlInspectSource.MIDI) Color(0xFF0E7490) else Color(0xFF1E293B)
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (current.source == ControlInspectSource.MIDI) "MIDI LIVE" else "TOQUE",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF090D14))
                        .border(3.dp, Color(0xFF22C55E), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = current.label,
                            color = Color(0xFFCBD5E1),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = current.formattedValue,
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Slider(
                    value = current.value.coerceIn(current.valueRange.start, current.valueRange.endInclusive),
                    onValueChange = current.onChange,
                    valueRange = current.valueRange,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF22C55E),
                        activeTrackColor = Color(0xFF22C55E),
                        inactiveTrackColor = Color(0xFF1E293B)
                    )
                )

                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1E293B))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 24.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "FECHAR",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

fun buildTouchKnobState(
    id: String,
    label: String,
    scopeLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    unitSuffix: String = "%",
    scaleFactor: Float = if (unitSuffix == "%") 100f else 1f,
    onChange: (Float) -> Unit
): InspectedControlState {
    val shown = (value * scaleFactor)
    val formatted = if (unitSuffix == "%") "${shown.toInt()}%" else "${"%.1f".format(shown)}$unitSuffix"
    return InspectedControlState(
        id = id,
        label = label,
        scopeLabel = scopeLabel,
        value = value,
        valueRange = valueRange,
        formattedValue = formatted,
        source = ControlInspectSource.TOUCH,
        pulseTick = System.nanoTime(),
        onChange = onChange
    )
}
