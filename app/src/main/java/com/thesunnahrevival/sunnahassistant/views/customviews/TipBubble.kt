package com.thesunnahrevival.sunnahassistant.views.customviews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.Icons
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import com.thesunnahrevival.sunnahassistant.R

private val POINTER_HEIGHT = 8.dp

/**
 * [getPointerCenter] gives where the pointer is, from the left of a bubble of this width. It is near the
 * start at the top, and near the end at the bottom, if this is null.
 * [footer] is below the text, for example for buttons.
 */
@Composable
fun TipBubble(
    title: String,
    text: String,
    containerColor: Color,
    titleColor: Color,
    textColor: Color,
    isPointerAtTop: Boolean,
    modifier: Modifier = Modifier,
    getPointerCenter: ((width: Float) -> Float)? = null,
    onDismiss: (() -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null
) {
    val density = LocalDensity.current
    val shape = remember(density, isPointerAtTop, getPointerCenter) {
        bubbleShape(density, isPointerAtTop, getPointerCenter)
    }
    Row(
        modifier = modifier
            .background(containerColor, shape)
            .padding(
                top = if (isPointerAtTop) POINTER_HEIGHT else 0.dp,
                bottom = if (isPointerAtTop) 0.dp else POINTER_HEIGHT
            )
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(
                    start = 16.dp,
                    end = if (onDismiss == null) 16.dp else 0.dp,
                    top = 12.dp,
                    bottom = if (footer == null) 12.dp else 0.dp
                )
        ) {
            Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.body1,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
                Text(text = text, style = MaterialTheme.typography.body2, color = textColor)
            }
            footer?.invoke()
        }
        if (onDismiss != null) {
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.dismiss),
                    tint = textColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun bubbleShape(
    density: Density,
    isPointerAtTop: Boolean,
    getPointerCenter: ((width: Float) -> Float)?
): Shape =
    GenericShape { size, layoutDirection ->
        with(density) {
            val pointer = POINTER_HEIGHT.toPx()
            val inset = 40.dp.toPx()
            val isPointerLeft = isPointerAtTop == (layoutDirection == LayoutDirection.Ltr)
            val center = getPointerCenter?.invoke(size.width)
                ?: if (isPointerLeft) inset else size.width - inset
            val top = if (isPointerAtTop) pointer else 0f
            val bottom = if (isPointerAtTop) size.height else size.height - pointer
            val base = if (isPointerAtTop) top else bottom
            val tip = if (isPointerAtTop) 0f else size.height

            addRoundRect(
                RoundRect(0f, top, size.width, bottom, CornerRadius(12.dp.toPx()))
            )
            moveTo(center - pointer, base)
            lineTo(center, tip)
            lineTo(center + pointer, base)
            close()
        }
    }
