package com.example.myapplication

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

// Scrollable screens reserve the bottom inset in their list content instead.
internal fun PaddingValues.withoutBottom() = PaddingValues(
    start = calculateStartPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
    top = calculateTopPadding(),
    end = calculateEndPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)
)

@Composable
internal fun FloatingBottomBar(
    items: List<Root>,
    selected: Root?,
    backdrop: GraphicsLayer?,
    onSelect: (Root) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.widthIn(max = 480.dp).fillMaxWidth().height(64.dp)
                .onGloballyPositioned { origin = it.positionInRoot() }
                .border(1.dp, colors.outlineVariant.copy(alpha = .55f), CircleShape)
                .clip(CircleShape)
        ) {
            // Blur only the copy behind the controls, never the icons or text.
            if (backdrop != null) {
                Box(Modifier.matchParentSize().blur(16.dp).drawBehind {
                    translate(-origin.x, -origin.y) { drawLayer(backdrop) }
                })
            }
            Row(
                Modifier.fillMaxSize()
                    .background(colors.surfaceContainerHigh.copy(alpha = if (backdrop == null) .96f else .72f))
                    .padding(6.dp).selectableGroup(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val active = item == selected
                    val label = stringResource(item.label)
                    val progress by animateFloatAsState(
                        targetValue = if (active) 1f else 0f,
                        animationSpec = spring(dampingRatio = .72f, stiffness = 380f),
                        label = "Tab expansion"
                    )
                    val tint = if (active) colors.onPrimaryContainer else colors.onSurface
                    Row(
                        Modifier.weight(1f + 1.55f * progress).fillMaxHeight()
                            .clip(CircleShape)
                            .background(colors.primaryContainer.copy(alpha = progress.coerceIn(0f, 1f)))
                            .selectable(active, role = Role.Tab) { onSelect(item) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(painterResource(item.icon), label, Modifier.size(24.dp), tint)
                        if (active && LocalDensity.current.fontScale <= 1.3f) {
                            Text(
                                label,
                                Modifier.padding(start = 4.dp)
                                    .graphicsLayer { alpha = progress.coerceIn(0f, 1f) }
                                    .clearAndSetSemantics {},
                                color = tint,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
