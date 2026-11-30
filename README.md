# Jet Bookpage

An Android 13+ Jetpack Compose pager that curls a live page around a cylinder as you drag. The grab height and vertical movement change the fold angle. The curved surface carries the page's text and artwork onto its mirrored reverse and casts a shadow on the page underneath.

<img src="docs/page-turn.webp" alt="A fern illustration and its text curl diagonally to reveal the next illustrated page." width="290">

## Use the pager

Add `implementation(project(":jet-bookpage"))` to your app module. Give the pager a bounded area and supply your page content by index.

```kotlin
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.jet.bookpage.BookPager
import com.jet.bookpage.rememberBookPagerState

@Composable
fun ChapterReader(chapters: List<String>) {
    val book = rememberBookPagerState(pageCount = { chapters.size })
    BookPager(modifier = Modifier.fillMaxSize(), state = book) { index ->
        Text(text = chapters[index])
    }
}
```

Read `book.currentPage` for the settled zero-based index. Call `book.nextPage()` or `book.previousPage()` from a coroutine for an animated turn. `book.isTurning` covers dragging and settling. Use the optional `key` parameter for a collection whose order can change, and `rememberSaveable` for page-local state such as bookmarks.

The resting page handles its usual taps and vertical scrolls. Drag horizontally to turn in either direction. Releasing a short, slow drag returns the page to its starting position. The pager follows the layout direction in RTL and exposes standard accessibility paging actions.

## Rendering

Foundation's `HorizontalPager` handles gestures, flings, lazy composition and snapping. The page layers cancel its horizontal placement so that the two sheets line up. An AGSL `RuntimeShader` on the turning sheet samples the complete Compose subtree at coordinates projected onto a cylinder. The page below draws normally, and Android composites the fold and its shadow over it. The flat page has no shader effect.

The renderer requires a hardware-accelerated window on API 33 or newer. Standard Compose text, images, drawing and layouts participate. Separately composited surfaces such as video players and maps are outside the supported content.

## Run the sample

Run the `app` configuration in Android Studio, or install it with `./gradlew :app:installDebug` and launch **Understory**. Its three illustrated pages include vertical scrolling and independent bookmark controls. The botanical plates are original generated illustrations.
