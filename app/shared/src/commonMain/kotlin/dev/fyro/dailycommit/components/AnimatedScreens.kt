package dev.fyro.dailycommit.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.unveilIn
import androidx.compose.animation.veilOut
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.node.Ref
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.NavigationEventState
import androidx.navigationevent.compose.rememberNavigationEventState
import dev.fyro.dailycommit.DailyCommitTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

private const val SCREEN_CHANGE_MILLIS = 280

/** The screen below moves by a fraction of the width, so it seems to lie further away. */
private const val LOWER_SCREEN_SHIFT = 4

private const val SHADE_ALPHA_DARK = 0.5f
private const val SHADE_ALPHA_LIGHT = 0.2f

private val ScreenEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

/**
 * Shows [screen] and slides to another one when it changes. The back gesture moves the open screen with the finger.
 *
 * @param previous opens when the user goes back. Null leaves going back to someone else.
 * @param depth a deeper screen comes in from the right and lies above the others.
 * @param content also draws a screen that is on its way out, after its state may be gone.
 */
@Composable
internal fun <S : Any> AnimatedScreens(
    screen: S,
    previous: S?,
    depth: (S) -> Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (S) -> Unit,
) {
    val backGesture = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(state = backGesture, isBackEnabled = previous != null, onBackCompleted = onBack)

    val position = remember { SeekableTransitionState(screen) }
    val gestureTarget = previous.takeIf { backGesture.progress != null }
    LaunchedEffect(screen, gestureTarget) {
        if (gestureTarget != null) {
            snapshotFlow { backGesture.progress }
                .filterNotNull()
                .collect { position.seekTo(it.coerceIn(0f, 1f), gestureTarget) }
        } else {
            position.settleOn(screen)
        }
    }

    val shade = Color.Black.copy(alpha = if (DailyCommitTheme.isDark) SHADE_ALPHA_DARK else SHADE_ALPHA_LIGHT)
    rememberTransition(position).AnimatedContent(
        modifier = modifier,
        transitionSpec = { slide(isDeeper = depth(targetState) >= depth(initialState), depth(targetState), shade) },
    ) { shown ->
        Box(modifier = Modifier.inert(shown != screen)) { content(shown) }
    }
}

private val NavigationEventState<*>.progress: Float?
    get() = (transitionState as? NavigationEventTransitionState.InProgress)?.latestEvent?.progress

private suspend fun <S> SeekableTransitionState<S>.settleOn(screen: S) {
    if (currentState != screen) {
        // Waits for the first frame of the new screen. Building it can take longer than the whole animation.
        if (currentState == targetState) seekTo(0f, screen)
        animateTo(screen, tween(SCREEN_CHANGE_MILLIS, easing = ScreenEasing))
    } else if (targetState != screen) {
        // The back gesture was cancelled, so the open screen returns from where the finger left it.
        coroutineScope {
            animate(fraction, 0f, animationSpec = tween(SCREEN_CHANGE_MILLIS, easing = ScreenEasing)) { value, _ ->
                launch { seekTo(value) }
            }
        }
        snapTo(screen)
    }
}

/** Linear, because the finger or [ScreenEasing] already decides about the pace. */
private fun slide(
    isDeeper: Boolean,
    targetDepth: Int,
    shade: Color,
): ContentTransform {
    val enter =
        if (isDeeper) {
            slideInHorizontally(linear()) { it }
        } else {
            slideInHorizontally(linear()) { -it / LOWER_SCREEN_SHIFT } + unveilIn(linear(), shade)
        }
    val exit =
        if (isDeeper) {
            slideOutHorizontally(linear()) { -it / LOWER_SCREEN_SHIFT } + veilOut(linear(), shade)
        } else {
            slideOutHorizontally(linear()) { it }
        }
    return ContentTransform(enter, exit, targetContentZIndex = targetDepth.toFloat(), sizeTransform = null)
}

private fun <T> linear() = tween<T>(SCREEN_CHANGE_MILLIS, easing = LinearEasing)

/** Visible on its way out, but out of reach for taps, keys and screen readers. */
internal fun Modifier.inert(isInert: Boolean): Modifier =
    if (isInert) {
        clearAndSetSemantics {}.onPreviewKeyEvent { true }.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                }
            }
        }
    } else {
        this
    }

/** The last value that was not null, for a screen that is on its way out. */
@Composable
internal fun <T : Any> rememberLast(value: T?): T? {
    val last = remember { Ref<T>() }
    val shown = value ?: last.value
    SideEffect { last.value = shown }
    return shown
}
