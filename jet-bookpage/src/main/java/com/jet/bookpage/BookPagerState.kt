package com.jet.bookpage

import androidx.compose.animation.core.tween
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable

/** Reading position for a [BookPager]. Page indices are zero-based. */
@Stable
class BookPagerState(
    initialPage: Int = 0,
    pageCount: () -> Int,
) {
    internal val pager = PagerState(currentPage = initialPage.coerceAtLeast(0), pageCount = pageCount)

    /** The last settled page, or zero for an empty book. */
    val currentPage: Int
        get() = pager.settledPage.coerceIn(0, (pager.pageCount - 1).coerceAtLeast(0))

    val isTurning: Boolean get() = pager.isScrollInProgress

    suspend fun nextPage() = turnBy(pages = 1)

    suspend fun previousPage() = turnBy(pages = -1)

    private suspend fun turnBy(pages: Int) {
        val target = currentPage + pages
        if (!isTurning && target in 0 until pager.pageCount) {
            pager.animateScrollToPage(page = target, animationSpec = tween(durationMillis = 480))
        }
    }
}

/** Saves the settled reading position so recreation during a gesture opens a flat page. */
@Composable
fun rememberBookPagerState(
    initialPage: Int = 0,
    pageCount: () -> Int,
): BookPagerState {
    val latestCount by rememberUpdatedState(newValue = pageCount)
    return rememberSaveable(
        saver = Saver(
            save = { it.currentPage },
            restore = { BookPagerState(initialPage = it, pageCount = { latestCount() }) },
        ),
    ) {
        BookPagerState(initialPage = initialPage, pageCount = { latestCount() })
    }
}
