package dev.fyro.dailycommit.today

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.uuid.Uuid

private val AUTO_SCROLL_EDGE = 72.dp
private val AUTO_SCROLL_MAX_STEP = 16.dp
private val DRAG_ELEVATION = 10.dp
private const val DRAG_SCALE = 1.02f
private const val SWAP_THRESHOLD_FRACTION = 0.6f

data class TodayReorderCallbacks(
    val onDragStart: () -> Unit = {},
    val onDragMove: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> },
    val onDragEnd: () -> Unit = {},
    val onDragCancel: () -> Unit = {},
    val onMoveHabit: (fromIndex: Int, toIndex: Int) -> Unit = { _, _ -> },
)

internal data class ReorderSlot(
    val index: Int,
    val offset: Int,
    val size: Int,
)

internal data class SwapTarget(
    val targetIndex: Int,
    val slotDelta: Float,
)

internal data class GridReorderSlot(
    val index: Int,
    val offsetX: Int,
    val offsetY: Int,
    val width: Int,
    val height: Int,
)

internal data class GridSwapTarget(
    val targetIndex: Int,
    val slotDeltaX: Float,
    val slotDeltaY: Float,
)

/**
 * Finds the adjacent vertical slot to swap with once the dragged item moves past 60% of the
 * distance to that slot, leaving a 20% hysteresis band after the swap to prevent oscillation.
 */
internal fun findSwapTarget(
    dragged: ReorderSlot,
    dragOffset: Float,
    visibleSlots: List<ReorderSlot>,
): SwapTarget? =
    when {
        dragOffset > 0f -> {
            visibleSlots
                .firstOrNull { it.index == dragged.index + 1 }
                ?.let { next ->
                    val slotDelta = ((next.offset + next.size) - (dragged.offset + dragged.size)).toFloat()
                    if (dragOffset >= slotDelta * SWAP_THRESHOLD_FRACTION) {
                        SwapTarget(targetIndex = next.index, slotDelta = slotDelta)
                    } else {
                        null
                    }
                }
        }

        dragOffset < 0f -> {
            visibleSlots
                .firstOrNull { it.index == dragged.index - 1 }
                ?.let { previous ->
                    val slotDelta = (previous.offset - dragged.offset).toFloat()
                    if (dragOffset <= slotDelta * SWAP_THRESHOLD_FRACTION) {
                        SwapTarget(targetIndex = previous.index, slotDelta = slotDelta)
                    } else {
                        null
                    }
                }
        }

        else -> {
            null
        }
    }

/**
 * Finds the grid slot whose bounds contain the dragged card's center, along with the 2D pixel
 * shift needed to keep the card aligned with the pointer after the swap.
 */
internal fun findGridSwapTarget(
    dragged: GridReorderSlot,
    dragOffsetX: Float,
    dragOffsetY: Float,
    visibleSlots: List<GridReorderSlot>,
): GridSwapTarget? {
    val centerX = dragged.offsetX + dragOffsetX + dragged.width / 2f
    val centerY = dragged.offsetY + dragOffsetY + dragged.height / 2f
    return visibleSlots
        .firstOrNull { slot ->
            slot.index != dragged.index &&
                centerX >= slot.offsetX &&
                centerX <= slot.offsetX + slot.width &&
                centerY >= slot.offsetY &&
                centerY <= slot.offsetY + slot.height
        }?.let { target ->
            GridSwapTarget(
                targetIndex = target.index,
                slotDeltaX = (target.offsetX - dragged.offsetX).toFloat(),
                slotDeltaY = (target.offsetY - dragged.offsetY).toFloat(),
            )
        }
}

/**
 * Computes how many pixels to scroll the container when a dragged item approaches the top or bottom edge.
 */
internal fun autoScrollStep(
    dragTop: Float,
    dragBottom: Float,
    viewportStart: Int,
    viewportEnd: Int,
    edgeThresholdPx: Float,
    maxStepPx: Float,
): Float =
    when {
        edgeThresholdPx <= 0f || maxStepPx <= 0f -> {
            0f
        }

        dragTop < viewportStart + edgeThresholdPx -> {
            val fraction = (((viewportStart + edgeThresholdPx) - dragTop) / edgeThresholdPx).coerceIn(0f, 1f)
            -maxStepPx * fraction
        }

        dragBottom > viewportEnd - edgeThresholdPx -> {
            val fraction = ((dragBottom - (viewportEnd - edgeThresholdPx)) / edgeThresholdPx).coerceIn(0f, 1f)
            maxStepPx * fraction
        }

        else -> {
            0f
        }
    }

@Stable
internal class ListDragReorderState(
    private val listState: LazyListState,
    private val indexOffset: () -> Int,
    private val haptics: HapticFeedback,
    private val callbacks: () -> TodayReorderCallbacks,
) {
    var draggingItemId by mutableStateOf<Uuid?>(null)
        private set
    var draggingItemOffset by mutableFloatStateOf(0f)
        private set
    private var expectedHabitIndex: Int? = null

    val isDragging: Boolean
        get() = draggingItemId != null

    fun startDrag(itemId: Uuid) {
        val offset = indexOffset()
        val itemInfo =
            listState.layoutInfo.visibleItemsInfo
                .firstOrNull { it.key == itemId.toString() && it.index >= offset }
                ?: return
        draggingItemId = itemId
        draggingItemOffset = 0f
        expectedHabitIndex = itemInfo.index - offset
        callbacks().onDragStart()
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun dragBy(deltaY: Float) {
        if (draggingItemId == null) return
        draggingItemOffset += deltaY
        checkForSwap()
    }

    fun endDrag() {
        if (draggingItemId == null) return
        draggingItemId = null
        draggingItemOffset = 0f
        expectedHabitIndex = null
        callbacks().onDragEnd()
    }

    fun cancelDrag() {
        if (draggingItemId == null) return
        draggingItemId = null
        draggingItemOffset = 0f
        expectedHabitIndex = null
        callbacks().onDragCancel()
    }

    fun checkForSwap() {
        val offset = indexOffset()
        val habitItems = listState.layoutInfo.visibleItemsInfo.filter { it.index >= offset }
        val itemInfo =
            draggingItemId
                ?.let { id -> habitItems.firstOrNull { it.key == id.toString() } }
                ?.takeIf { expectedHabitIndex == null || it.index - offset == expectedHabitIndex }
                ?: return

        val habitIndex = itemInfo.index - offset
        val dragged = ReorderSlot(index = habitIndex, offset = itemInfo.offset, size = itemInfo.size)
        val slots = habitItems.map { ReorderSlot(index = it.index - offset, offset = it.offset, size = it.size) }
        val target = findSwapTarget(dragged = dragged, dragOffset = draggingItemOffset, visibleSlots = slots) ?: return

        val firstVisible = listState.firstVisibleItemIndex
        val targetLazyIndex = target.targetIndex + offset
        if (itemInfo.index == firstVisible || targetLazyIndex == firstVisible) {
            listState.requestScrollToItem(firstVisible, listState.firstVisibleItemScrollOffset)
        }
        expectedHabitIndex = target.targetIndex
        draggingItemOffset -= target.slotDelta
        callbacks().onDragMove(habitIndex, target.targetIndex)
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    suspend fun autoScrollIfNeeded(
        edgeThresholdPx: Float,
        maxStepPx: Float,
    ) {
        val layoutInfo = listState.layoutInfo
        val itemInfo =
            draggingItemId?.let { id -> layoutInfo.visibleItemsInfo.firstOrNull { it.key == id.toString() } }
                ?: return
        val dragTop = itemInfo.offset + draggingItemOffset
        val step =
            autoScrollStep(
                dragTop = dragTop,
                dragBottom = dragTop + itemInfo.size,
                viewportStart = layoutInfo.viewportStartOffset,
                viewportEnd = layoutInfo.viewportEndOffset,
                edgeThresholdPx = edgeThresholdPx,
                maxStepPx = maxStepPx,
            )
        if (step != 0f) {
            val consumed = listState.scrollBy(step)
            if (consumed != 0f) {
                draggingItemOffset += consumed
                checkForSwap()
            }
        }
    }
}

@Stable
internal class GridDragReorderState(
    private val gridState: LazyGridState,
    private val haptics: HapticFeedback,
    private val callbacks: () -> TodayReorderCallbacks,
) {
    var draggingItemId by mutableStateOf<Uuid?>(null)
        private set
    var draggingItemOffsetX by mutableFloatStateOf(0f)
        private set
    var draggingItemOffsetY by mutableFloatStateOf(0f)
        private set
    private var expectedIndex: Int? = null

    val isDragging: Boolean
        get() = draggingItemId != null

    fun startDrag(itemId: Uuid) {
        val itemInfo =
            gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == itemId.toString() }
                ?: return
        draggingItemId = itemId
        draggingItemOffsetX = 0f
        draggingItemOffsetY = 0f
        expectedIndex = itemInfo.index
        callbacks().onDragStart()
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun dragBy(
        deltaX: Float,
        deltaY: Float,
    ) {
        if (draggingItemId == null) return
        draggingItemOffsetX += deltaX
        draggingItemOffsetY += deltaY
        checkForSwap()
    }

    fun endDrag() {
        if (draggingItemId == null) return
        draggingItemId = null
        draggingItemOffsetX = 0f
        draggingItemOffsetY = 0f
        expectedIndex = null
        callbacks().onDragEnd()
    }

    fun cancelDrag() {
        if (draggingItemId == null) return
        draggingItemId = null
        draggingItemOffsetX = 0f
        draggingItemOffsetY = 0f
        expectedIndex = null
        callbacks().onDragCancel()
    }

    fun checkForSwap() {
        val visibleItems = gridState.layoutInfo.visibleItemsInfo
        val itemInfo =
            draggingItemId
                ?.let { id -> visibleItems.firstOrNull { it.key == id.toString() } }
                ?.takeIf { expectedIndex == null || it.index == expectedIndex }
                ?: return

        val dragged =
            GridReorderSlot(
                index = itemInfo.index,
                offsetX = itemInfo.offset.x,
                offsetY = itemInfo.offset.y,
                width = itemInfo.size.width,
                height = itemInfo.size.height,
            )
        val slots =
            visibleItems.map {
                GridReorderSlot(
                    index = it.index,
                    offsetX = it.offset.x,
                    offsetY = it.offset.y,
                    width = it.size.width,
                    height = it.size.height,
                )
            }
        val target =
            findGridSwapTarget(
                dragged = dragged,
                dragOffsetX = draggingItemOffsetX,
                dragOffsetY = draggingItemOffsetY,
                visibleSlots = slots,
            ) ?: return

        val firstVisible = gridState.firstVisibleItemIndex
        if (itemInfo.index == firstVisible || target.targetIndex == firstVisible) {
            gridState.requestScrollToItem(firstVisible, gridState.firstVisibleItemScrollOffset)
        }
        expectedIndex = target.targetIndex
        draggingItemOffsetX -= target.slotDeltaX
        draggingItemOffsetY -= target.slotDeltaY
        callbacks().onDragMove(itemInfo.index, target.targetIndex)
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    suspend fun autoScrollIfNeeded(
        edgeThresholdPx: Float,
        maxStepPx: Float,
    ) {
        val layoutInfo = gridState.layoutInfo
        val itemInfo =
            draggingItemId?.let { id -> layoutInfo.visibleItemsInfo.firstOrNull { it.key == id.toString() } }
                ?: return
        val dragTop = itemInfo.offset.y + draggingItemOffsetY
        val step =
            autoScrollStep(
                dragTop = dragTop,
                dragBottom = dragTop + itemInfo.size.height,
                viewportStart = layoutInfo.viewportStartOffset,
                viewportEnd = layoutInfo.viewportEndOffset,
                edgeThresholdPx = edgeThresholdPx,
                maxStepPx = maxStepPx,
            )
        if (step != 0f) {
            val consumed = gridState.scrollBy(step)
            if (consumed != 0f) {
                draggingItemOffsetY += consumed
                checkForSwap()
            }
        }
    }
}

@Composable
internal fun rememberListDragReorderState(
    listState: LazyListState,
    indexOffset: Int,
    callbacks: TodayReorderCallbacks,
): ListDragReorderState {
    val haptics = LocalHapticFeedback.current
    val currentOffset by rememberUpdatedState(indexOffset)
    val currentCallbacks by rememberUpdatedState(callbacks)
    val state =
        remember(listState, haptics) {
            ListDragReorderState(
                listState = listState,
                indexOffset = { currentOffset },
                haptics = haptics,
                callbacks = { currentCallbacks },
            )
        }
    val density = LocalDensity.current
    val edgeThresholdPx = with(density) { AUTO_SCROLL_EDGE.toPx() }
    val maxStepPx = with(density) { AUTO_SCROLL_MAX_STEP.toPx() }

    LaunchedEffect(state.draggingItemId) {
        while (state.draggingItemId != null) {
            withFrameMillis {}
            state.checkForSwap()
            state.autoScrollIfNeeded(edgeThresholdPx = edgeThresholdPx, maxStepPx = maxStepPx)
        }
    }
    DisposableEffect(state) {
        onDispose { state.cancelDrag() }
    }
    return state
}

@Composable
internal fun rememberGridDragReorderState(
    gridState: LazyGridState,
    callbacks: TodayReorderCallbacks,
): GridDragReorderState {
    val haptics = LocalHapticFeedback.current
    val currentCallbacks by rememberUpdatedState(callbacks)
    val state =
        remember(gridState, haptics) {
            GridDragReorderState(
                gridState = gridState,
                haptics = haptics,
                callbacks = { currentCallbacks },
            )
        }
    val density = LocalDensity.current
    val edgeThresholdPx = with(density) { AUTO_SCROLL_EDGE.toPx() }
    val maxStepPx = with(density) { AUTO_SCROLL_MAX_STEP.toPx() }

    LaunchedEffect(state.draggingItemId) {
        while (state.draggingItemId != null) {
            withFrameMillis {}
            state.checkForSwap()
            state.autoScrollIfNeeded(edgeThresholdPx = edgeThresholdPx, maxStepPx = maxStepPx)
        }
    }
    DisposableEffect(state) {
        onDispose { state.cancelDrag() }
    }
    return state
}

/** Lifts the dragged habit and moves it by [offset], which is read only while drawing. */
@Composable
internal fun rememberDragLift(
    isDragging: Boolean,
    cornerRadius: Dp,
    offset: () -> Offset,
): Modifier {
    val scale = animateFloatAsState(targetValue = if (isDragging) DRAG_SCALE else 1f)
    val elevation = animateDpAsState(targetValue = if (isDragging) DRAG_ELEVATION else 0.dp)
    return remember(isDragging, cornerRadius, offset, scale, elevation) {
        val cardShape = RoundedCornerShape(cornerRadius)
        Modifier
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer {
                val (x, y) = offset()
                translationX = x
                translationY = y
                scaleX = scale.value
                scaleY = scale.value
                shadowElevation = elevation.value.toPx()
                shape = cardShape
                clip = false
            }
    }
}

internal fun Modifier.longPressDragVertical(
    habitId: Uuid,
    enabled: Boolean,
    dragState: ListDragReorderState,
): Modifier =
    if (!enabled) {
        this
    } else {
        pointerInput(habitId, dragState) {
            detectDragGesturesAfterLongPress(
                onDragStart = { dragState.startDrag(habitId) },
                onDragEnd = { dragState.endDrag() },
                onDragCancel = { dragState.cancelDrag() },
                onDrag = { change, dragAmount ->
                    change.consume()
                    dragState.dragBy(dragAmount.y)
                },
            )
        }
    }

internal fun Modifier.longPressDragGrid(
    habitId: Uuid,
    enabled: Boolean,
    dragState: GridDragReorderState,
): Modifier =
    if (!enabled) {
        this
    } else {
        pointerInput(habitId, dragState) {
            detectDragGesturesAfterLongPress(
                onDragStart = { dragState.startDrag(habitId) },
                onDragEnd = { dragState.endDrag() },
                onDragCancel = { dragState.cancelDrag() },
                onDrag = { change, dragAmount ->
                    change.consume()
                    dragState.dragBy(dragAmount.x, dragAmount.y)
                },
            )
        }
    }

/**
 * Adds Move up and Move down for screen readers. Use it on the element that takes the focus of the screen reader,
 * because the actions of a plain container cannot be reached.
 */
internal fun Modifier.habitReorderActions(
    index: Int,
    totalCount: Int,
    labels: ReorderLabels,
    onMoveHabit: (fromIndex: Int, toIndex: Int) -> Unit,
): Modifier {
    if (totalCount < 2) return this
    return semantics {
        customActions =
            buildList {
                if (index > 0) {
                    add(moveAction(labels.moveUp) { onMoveHabit(index, index - 1) })
                }
                if (index < totalCount - 1) {
                    add(moveAction(labels.moveDown) { onMoveHabit(index, index + 1) })
                }
            }
    }
}

private fun moveAction(
    label: String,
    move: () -> Unit,
) = CustomAccessibilityAction(label) {
    move()
    true
}

/** Moves the habit with Alt+Up and Alt+Down while anything inside it has the keyboard focus. */
internal fun Modifier.habitReorderKeys(
    index: Int,
    totalCount: Int,
    onMoveHabit: (fromIndex: Int, toIndex: Int) -> Unit,
): Modifier =
    onPreviewKeyEvent { event ->
        val target =
            when (event.key) {
                Key.DirectionUp -> index - 1
                Key.DirectionDown -> index + 1
                else -> -1
            }
        val handled = event.type == KeyEventType.KeyDown && event.isAltPressed && target in 0..<totalCount
        if (handled) onMoveHabit(index, target)
        handled
    }
