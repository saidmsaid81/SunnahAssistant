package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

@Immutable
private data class CoachMarkStep(
    val title: String,
    val description: String,
    val targetRect: Rect?,
    val isCircularTarget: Boolean,
    val centerCard: Boolean
)

@Composable
fun OnboardingCoachOverlay(
    fabBounds: Rect?,
    firstCardBounds: Rect?,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors
    val steps = listOf(
        CoachMarkStep(
            title = stringResource(R.string.add_new_to_do).trim(),
            description = stringResource(R.string.add_new_to_do_description).trim(),
            targetRect = fabBounds,
            isCircularTarget = true,
            centerCard = true
        ),
        CoachMarkStep(
            title = stringResource(R.string.edit_to_do).trim(),
            description = stringResource(R.string.edit_to_do_description).trim(),
            targetRect = firstCardBounds,
            isCircularTarget = false,
            centerCard = false
        ),
        CoachMarkStep(
            title = stringResource(R.string.gestures_demo).trim(),
            description = stringResource(R.string.gestures_description).trim(),
            targetRect = firstCardBounds,
            isCircularTarget = false,
            centerCard = false
        ),
        CoachMarkStep(
            title = stringResource(R.string.change_theme).trim(),
            description = stringResource(R.string.change_theme_description).trim(),
            targetRect = null,
            isCircularTarget = false,
            centerCard = true
        )
    )

    var stepIndex by remember { mutableIntStateOf(0) }
    val currentStep = steps[stepIndex.coerceIn(0, steps.lastIndex)]
    val isLastStep = stepIndex >= steps.lastIndex

    val advance: () -> Unit = {
        if (isLastStep) {
            onFinish()
        } else {
            stepIndex++
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = advance
            )
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.68f))

            currentStep.targetRect?.let { rect ->
                val pad = 8.dp.toPx()
                val left = (rect.left - pad).coerceIn(0f, size.width)
                val top = (rect.top - pad).coerceIn(0f, size.height)
                val width = (rect.width + pad * 2).coerceIn(0f, (size.width - left).coerceAtLeast(0f))
                val height = (rect.height + pad * 2).coerceIn(0f, (size.height - top).coerceAtLeast(0f))
                val corner = if (currentStep.isCircularTarget) width / 2f else 12.dp.toPx()

                if (width > 0f && height > 0f) {
                    drawRoundRect(
                        color = Color.Transparent,
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        cornerRadius = CornerRadius(corner, corner),
                        blendMode = BlendMode.Clear
                    )
                    drawRoundRect(
                        color = extendedColors.brand,
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        cornerRadius = CornerRadius(corner, corner),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }
            }
        }

        val cardAlignment = if (currentStep.centerCard) {
            Alignment.Center
        } else {
            Alignment.BottomCenter
        }

        Card(
            shape = RoundedCornerShape(12.dp),
            backgroundColor = extendedColors.cardBackground,
            elevation = 8.dp,
            modifier = Modifier
                .align(cardAlignment)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "${stepIndex + 1} / ${steps.size}",
                    style = MaterialTheme.typography.caption,
                    fontWeight = FontWeight.Medium,
                    color = extendedColors.brand
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = currentStep.title,
                    style = MaterialTheme.typography.h6,
                    fontWeight = FontWeight.Bold,
                    color = extendedColors.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = currentStep.description,
                    style = MaterialTheme.typography.body2,
                    color = extendedColors.textSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = stringResource(if (isLastStep) R.string.ok else R.string.next).uppercase(),
                        style = MaterialTheme.typography.button,
                        fontWeight = FontWeight.Bold,
                        color = extendedColors.brand,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(role = Role.Button, onClick = advance)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
