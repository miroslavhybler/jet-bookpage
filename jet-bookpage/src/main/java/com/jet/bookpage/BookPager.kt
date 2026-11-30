package com.jet.bookpage

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt

/**
 * A horizontally paged book with a cylindrical fold rendered from each page's live Compose layer.
 * Supply a bounded viewport and an opaque [paperColor] behind transparent page content.
 * [key] identifies the same page across insertions or removals. For restorable content state,
 * use keys supported by Android's Bundle and rememberSaveable inside [content].
 */
@Composable
fun BookPager(
    modifier: Modifier = Modifier,
    state: BookPagerState,
    paperColor: Color = MaterialTheme.colorScheme.surface,
    key: ((Int) -> Any)? = null,
    content: @Composable (Int) -> Unit,
) {
    val pager = state.pager
    val layoutDirection = LocalLayoutDirection.current
    var tilt by remember(state) { mutableFloatStateOf(-0.16f) }
    HorizontalPager(
        modifier = modifier.clipToBounds().pointerInput(state) {
            // Observe the grab without consuming it. Foundation arbitrates taps, nested
            // scrolling, horizontal touch slop, fling velocity and release animation.
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val grabTilt = (down.position.y / size.height.coerceAtLeast(1) - 0.5f) * 0.5f
                tilt = grabTilt
                do {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val finger = event.changes.firstOrNull { it.id == down.id } ?: break
                    val verticalDrag = (finger.position.y - down.position.y) / size.width.coerceAtLeast(1)
                    tilt = (grabTilt + verticalDrag).coerceIn(-0.35f, 0.35f)
                } while (finger.pressed)
            }
        },
        state = pager,
        key = key,
        overscrollEffect = null,
    ) { index ->
        // Lower indices are sheets nearer the front cover. Undo the pager's placement
        // in its own coordinate system so both pages occupy the same physical rectangle.
        val interactive = !state.isTurning && index == state.currentPage
        val pageSemantics = if (interactive) Modifier else Modifier.clearAndSetSemantics {}
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(zIndex = (pager.currentPage - index).toFloat())
                .graphicsLayer {
                    val distance = index - pager.currentPage - pager.currentPageOffsetFraction
                    // Keep pinned/offscreen items outside the viewport (including hit testing).
                    translationX = if (distance > -1f && distance < 1f) {
                        val offset = (distance * size.width).roundToInt().toFloat()
                        if (layoutDirection == LayoutDirection.Ltr) -offset else offset
                    } else {
                        0f
                    }
                }
                .pageCurl(
                    progress = { (pager.currentPage - index + pager.currentPageOffsetFraction).coerceIn(0f, 1f) },
                    tilt = { tilt },
                )
                .background(color = paperColor)
                .then(pageSemantics),
        ) {
            content(index)
            // A fresh touch during a turn hits this sibling first. The pager above still
            // receives it, so the reader can catch the moving page and reverse the drag.
            if (!interactive) {
                Box(
                    modifier = Modifier.matchParentSize().pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) awaitPointerEvent()
                        }
                    },
                )
            }
        }
    }
}
