package com.jet.bookpage

import android.app.UiAutomation
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BookPagerTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var state: BookPagerState

    @Test
    fun flatPagesHandleTapsAndBothTurnDirections() {
        val tappedPages = mutableListOf<Int>()
        compose.setContent {
            TestBook { index ->
                Box(modifier = Modifier.fillMaxSize().clickable { tappedPages.add(index) })
            }
        }

        val book = compose.onNodeWithTag(BookTag)
        book.performTouchInput { click() }
        swipePage(towardLeft = true)
        book.performTouchInput { click() }
        swipePage(towardLeft = true) // Already on the last page.
        assertFlatAt(page = 1)
        swipePage(towardLeft = false)
        book.performTouchInput { click() }
        swipePage(towardLeft = false) // Already on the first page.
        assertFlatAt(page = 0)

        compose.runOnIdle { assertEquals(listOf(0, 1, 0), tappedPages) }
    }

    @Test
    fun partialDragDrawsBothPagesAndShadedPaperThenCancels() {
        compose.setContent {
            TestBook { index ->
                val color = if (index == 0) Color.Red else Color.Green
                Box(modifier = Modifier.fillMaxSize().background(color = color))
            }
        }

        val book = compose.onNodeWithTag(BookTag)
        book.performTouchInput {
            down(position = Offset(x = width * .94f, y = centerY))
            moveTo(position = Offset(x = width * .8f, y = centerY))
            moveTo(position = Offset(x = width * .55f, y = centerY))
        }
        compose.runOnIdle {
            assertTrue(state.isTurning)
            assertEquals(0, state.currentPage)
        }

        // Pure-color pages make curl lighting visible as a third band. A horizontal slide
        // would leave only two solid colors across this scanline.
        val pixels = book.captureToImage().toPixelMap()
        var red = 0
        var green = 0
        var shaded = 0
        for (x in 1 until pixels.width - 1) {
            val color = pixels[x, pixels.height / 2]
            when {
                color.red > .97f && color.green < .03f && color.blue < .03f -> red++
                color.green > .97f && color.red < .03f && color.blue < .03f -> green++
                else -> shaded++
            }
        }
        assertTrue("Flat current page must be visible ($red pixels)", red > pixels.width / 20)
        assertTrue("Exposed next page must be visible ($green pixels)", green > pixels.width / 20)
        assertTrue("Bent paper and its shadow must be visible ($shaded pixels)", shaded > pixels.width / 50)

        book.performTouchInput { cancel() }
        assertFlatAt(page = 0)
    }

    @Test
    fun shortSlowDragReturnsToTheCurrentPage() {
        compose.setContent { TestBook {} }

        compose.onNodeWithTag(BookTag).performTouchInput {
            swipe(
                start = Offset(x = width * .94f, y = centerY),
                end = Offset(x = width * .76f, y = centerY),
                durationMillis = 600,
            )
        }

        assertFlatAt(page = 0)
    }

    @Test
    fun rtlRightwardDragRevealsTheNextPageOnTheLeftAndTurnsForward() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                TestBook { index ->
                    val color = if (index == 0) Color.Red else Color.Green
                    Box(modifier = Modifier.fillMaxSize().background(color = color))
                }
            }
        }
        val book = compose.onNodeWithTag(BookTag)
        book.performTouchInput {
            down(position = Offset(x = width * .06f, y = centerY))
            moveTo(position = Offset(x = width * .2f, y = centerY))
            moveTo(position = Offset(x = width * .48f, y = centerY))
        }
        val pixels = book.captureToImage().toPixelMap()
        val left = pixels[pixels.width / 20, pixels.height / 2]
        val right = pixels[pixels.width * 19 / 20, pixels.height / 2]
        assertTrue("Next page must emerge at the left edge", left.green > .95f && left.red < .05f)
        assertTrue("Current page must stay flat at the right edge", right.red > .95f && right.green < .05f)

        book.performTouchInput {
            moveTo(position = Offset(x = width * .94f, y = centerY))
            up()
        }
        assertFlatAt(page = 1)
        // The same physical leftward swipe that advances an LTR book goes back in RTL.
        swipePage(towardLeft = true)
        assertFlatAt(page = 0)
    }

    @Test
    fun accessibilityPageActionsTurnTheBook() {
        compose.setContent { TestBook {} }

        compose.onNode(SemanticsMatcher.keyIsDefined(key = SemanticsActions.PageRight))
            .performSemanticsAction(key = SemanticsActions.PageRight)
        assertFlatAt(page = 1)
        compose.onNode(SemanticsMatcher.keyIsDefined(key = SemanticsActions.PageLeft))
            .performSemanticsAction(key = SemanticsActions.PageLeft)
        assertFlatAt(page = 0)
    }

    @Test
    fun androidAccessibilityServiceCanFocusAControlAndTurnThePage() {
        val service = InstrumentationRegistry.getInstrumentation().getUiAutomation(
            UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES,
        )
        compose.setContent {
            TestBook { index ->
                Box(
                    modifier = Modifier.fillMaxSize()
                        .semantics { contentDescription = "page control $index" }
                        .focusable(),
                )
            }
        }

        val control = waitForAndroidNode(service) { it.contentDescription == "page control 0" }
        if (!control.isFocused) {
            assertTrue(control.performAction(AccessibilityNodeInfo.ACTION_FOCUS))
        }
        waitForAndroidNode(service) { it.contentDescription == "page control 0" && it.isFocused }
        val turnRight = AccessibilityNodeInfo.AccessibilityAction.ACTION_PAGE_RIGHT.id
        val pager = waitForAndroidNode(service) { node -> node.actionList.any { it.id == turnRight } }
        assertTrue(pager.performAction(turnRight))

        assertFlatAt(page = 1)
        waitForAndroidNode(service) { it.contentDescription == "page control 1" }
    }

    @Test
    fun programmaticTurnHidesPageControlsUntilTheNewPageSettles() {
        lateinit var scope: CoroutineScope
        compose.setContent {
            scope = rememberCoroutineScope()
            TestBook { index ->
                Box(modifier = Modifier.fillMaxSize().clickable {}.testTag("control $index"))
            }
        }

        compose.onNodeWithTag("control 0").assertExists()
        compose.mainClock.autoAdvance = false
        try {
            compose.runOnIdle { scope.launch { state.nextPage() } }
            compose.mainClock.advanceTimeBy(milliseconds = 80)
            compose.runOnIdle { assertTrue(state.isTurning) }
            compose.onNodeWithTag("control 0").assertDoesNotExist()
            compose.onNodeWithTag("control 1").assertDoesNotExist()
        } finally {
            compose.mainClock.autoAdvance = true
        }
        assertFlatAt(page = 1)
        compose.onNodeWithTag("control 1").assertExists()

        compose.runOnIdle { scope.launch { state.previousPage() } }
        assertFlatAt(page = 0)
        compose.onNodeWithTag("control 0").assertExists()
    }

    @Test
    fun verticalGestureScrollsLiveContent() {
        lateinit var scroll: ScrollState
        compose.setContent {
            TestBook { index ->
                val pageScroll = rememberScrollState()
                if (index == 0) scroll = pageScroll
                Box(modifier = Modifier.fillMaxSize().verticalScroll(state = pageScroll)) {
                    Spacer(modifier = Modifier.height(height = 900.dp))
                }
            }
        }

        compose.onNodeWithTag(BookTag).performTouchInput { swipeUp() }

        compose.runOnIdle { assertTrue(scroll.value > 0) }
        assertFlatAt(page = 0)
    }

    @Test
    fun restoredPageStaysWithinAChangingBook() {
        val pageCount = mutableIntStateOf(3)
        val restore = StateRestorationTester(composeTestRule = compose)
        restore.setContent {
            TestBook(pageCount = { pageCount.intValue }) { index ->
                check(index in 0 until pageCount.intValue) { "Requested page $index outside the book" }
                Box(modifier = Modifier.fillMaxSize().testTag("page $index"))
            }
        }
        swipePage(towardLeft = true)
        swipePage(towardLeft = true)

        restore.emulateSavedInstanceStateRestore()
        assertFlatAt(page = 2)

        compose.runOnIdle { pageCount.intValue = 1 }
        assertFlatAt(page = 0)
        compose.runOnIdle { pageCount.intValue = 0 }
        compose.onNodeWithTag("page 0").assertDoesNotExist()
        compose.runOnIdle { pageCount.intValue = 2 }
        compose.onNodeWithTag("page 0").assertExists()
    }

    @Composable
    private fun TestBook(pageCount: () -> Int = { 2 }, page: @Composable (Int) -> Unit) {
        state = rememberBookPagerState(pageCount = pageCount)
        Box(modifier = Modifier.size(width = 260.dp, height = 320.dp).testTag(BookTag)) {
            BookPager(modifier = Modifier.fillMaxSize(), state = state, content = page)
        }
    }

    private fun swipePage(towardLeft: Boolean) {
        compose.onNodeWithTag(BookTag).performTouchInput {
            val left = Offset(x = width * .06f, y = centerY)
            val right = Offset(x = width * .94f, y = centerY)
            swipe(start = if (towardLeft) right else left, end = if (towardLeft) left else right)
        }
        compose.waitForIdle()
    }

    private fun assertFlatAt(page: Int) {
        compose.runOnIdle {
            assertEquals(page, state.currentPage)
            assertFalse(state.isTurning)
        }
    }

    private fun waitForAndroidNode(
        service: UiAutomation,
        matches: (AccessibilityNodeInfo) -> Boolean,
    ): AccessibilityNodeInfo {
        var result: AccessibilityNodeInfo? = null
        compose.waitUntil(timeoutMillis = 5_000) {
            val root = service.rootInActiveWindow ?: return@waitUntil false
            val pending = ArrayDeque(listOf(root))
            while (pending.isNotEmpty()) {
                val node = pending.removeFirst()
                if (matches(node)) {
                    result = node
                    return@waitUntil true
                }
                for (index in 0 until node.childCount) {
                    node.getChild(index)?.let(pending::addLast)
                }
            }
            false
        }
        return checkNotNull(result)
    }

    private companion object {
        const val BookTag = "book"
    }
}
