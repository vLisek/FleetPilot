package com.madebylisek.fleetpilot.core.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.madebylisek.fleetpilot.core.theme.FleetPilotTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

class FleetPilotWheelPickerState internal constructor(
    internal val list: LazyListState
) {
    val selectedIndex: Int by derivedStateOf {
        val layout = list.layoutInfo

        layout.visibleItemsInfo.minByOrNull {
            abs(it.offset + it.size / 2f - layout.center)
        }?.index ?: list.firstVisibleItemIndex
    }

    val isScrollInProgress: Boolean
        get() = list.isScrollInProgress
}

@Composable
fun rememberFleetPilotWheelPickerState(
    initialIndex: Int = 0
): FleetPilotWheelPickerState {
    val list = rememberLazyListState(
        initialFirstVisibleItemIndex = initialIndex
    )

    return remember(list) {
        FleetPilotWheelPickerState(list)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FleetPilotWheelPicker(
    options: List<String>,
    state: FleetPilotWheelPickerState,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return

    val colors = FleetPilotTheme.colors
    val selectedStyle = MaterialTheme.typography.headlineSmall
    val defaultStyle = MaterialTheme.typography.titleMedium

    val rowHeight = with(LocalDensity.current) {
        maxOf(44.dp, selectedStyle.lineHeight.toDp() + 8.dp)
    }

    val shape = RoundedCornerShape(8.dp)
    val scope = rememberCoroutineScope()

    var focused by remember {
        mutableStateOf(false)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(rowHeight * 5),
        contentAlignment = Alignment.Center
    ) {
        val verticalPadding = maxOf(
            0.dp,
            (maxHeight - rowHeight) / 2
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(rowHeight)
                .background(colors.surfaceContainerHigh, shape)
                .border(
                    width = 1.dp,
                    color = if (focused) {
                        colors.primary
                    } else {
                        colors.outlineVariant
                    },
                    shape = shape
                )
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .selectableGroup()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) {
                        return@onPreviewKeyEvent false
                    }

                    val offset = when (event.key) {
                        Key.DirectionUp -> -1
                        Key.DirectionDown -> 1
                        else -> return@onPreviewKeyEvent false
                    }

                    val index = (state.selectedIndex + offset)
                        .coerceIn(options.indices)

                    scope.launch {
                        state.list.animateScrollToItem(index)
                    }

                    true
                }
                .onFocusChanged {
                    focused = it.hasFocus
                }
                .focusable(),
            state = state.list,
            contentPadding = PaddingValues(
                vertical = verticalPadding
            ),
            flingBehavior = rememberSnapFlingBehavior(
                state.list,
                snapPosition = SnapPosition.Center
            )
        ) {
            items(options.size) { index ->
                val selected = index == state.selectedIndex

                val distance = abs(
                    index - state.selectedIndex
                )

                val opacity = when (distance) {
                    0 -> 1f
                    1 -> 0.70f
                    else -> 0.45f
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rowHeight)
                        .focusProperties {
                            canFocus = false
                        }
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton
                        ) {
                            scope.launch {
                                state.list.animateScrollToItem(index)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = options[index],
                        style = if (selected) {
                            selectedStyle
                        } else {
                            defaultStyle
                        },
                        color = if (selected) {
                            colors.primary
                        } else {
                            colors.onSurface.copy(alpha = opacity)
                        }
                    )
                }
            }
        }
    }
}

private val LazyListLayoutInfo.center: Float
    get() = (viewportStartOffset + viewportEndOffset) / 2f