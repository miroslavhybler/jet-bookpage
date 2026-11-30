package com.jet.bookpage.example

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jet.bookpage.BookPager
import com.jet.bookpage.example.ui.theme.JetbookpageTheme
import com.jet.bookpage.rememberBookPagerState
import kotlinx.coroutines.launch

private data class Plate(
    @get:StringRes val group: Int,
    @get:StringRes val title: Int,
    @get:StringRes val latinName: Int,
    @get:DrawableRes val illustration: Int,
    @get:StringRes val imageDescription: Int,
    @get:StringRes val notes: Int,
)

private val WoodlandPlates = listOf(
    Plate(
        group = R.string.fern_group, title = R.string.fern_title, latinName = R.string.fern_latin,
        illustration = R.drawable.lady_fern, imageDescription = R.string.fern_description, notes = R.string.fern_notes,
    ),
    Plate(
        group = R.string.fungus_group, title = R.string.fungus_title, latinName = R.string.fungus_latin,
        illustration = R.drawable.chanterelle, imageDescription = R.string.fungus_description, notes = R.string.fungus_notes,
    ),
    Plate(
        group = R.string.pine_group, title = R.string.pine_title, latinName = R.string.pine_latin,
        illustration = R.drawable.scots_pine, imageDescription = R.string.pine_description, notes = R.string.pine_notes,
    ),
)

@Composable
fun ReaderScreen() {
    val pager = rememberBookPagerState(pageCount = { WoodlandPlates.size })
    val scope = rememberCoroutineScope()
    ReaderScreenImpl(
        currentPage = pager.currentPage,
        isTurning = pager.isTurning,
        onPrevious = { scope.launch { pager.previousPage() } },
        onNext = { scope.launch { pager.nextPage() } },
    ) { modifier ->
        BookPager(modifier = modifier, state = pager) { index ->
            var bookmarked by rememberSaveable { mutableStateOf(value = false) }
            SpecimenPage(
                plate = WoodlandPlates[index],
                bookmarked = bookmarked,
                onBookmarkChange = { bookmarked = it },
            )
        }
    }
}

@Composable
private fun ReaderScreenImpl(
    currentPage: Int,
    isTurning: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    pages: @Composable (Modifier) -> Unit,
) {
    Scaffold(containerColor = MaterialTheme.colorScheme.surfaceContainer) { contentPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(paddingValues = contentPadding),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp).fillMaxSize().padding(horizontal = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(id = R.string.app_name),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = stringResource(id = R.string.guide_name),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                pages(Modifier.weight(weight = 1f).fillMaxWidth().shadow(elevation = 3.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onPrevious, enabled = currentPage > 0 && !isTurning) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_previous),
                            contentDescription = stringResource(id = R.string.previous_plate),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(id = R.string.page_position, currentPage + 1, WoodlandPlates.size),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text = stringResource(id = R.string.turn_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledIconButton(onClick = onNext, enabled = currentPage < WoodlandPlates.lastIndex && !isTurning) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_next),
                            contentDescription = stringResource(id = R.string.next_plate),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecimenPage(
    plate: Plate,
    bookmarked: Boolean,
    onBookmarkChange: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().background(color = MaterialTheme.colorScheme.surface)
            .verticalScroll(state = rememberScrollState()).padding(horizontal = 24.dp, vertical = 18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(id = plate.group),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            IconToggleButton(checked = bookmarked, onCheckedChange = onBookmarkChange) {
                Icon(
                    painter = painterResource(id = if (bookmarked) R.drawable.ic_bookmarked else R.drawable.ic_bookmark),
                    contentDescription = stringResource(id = R.string.bookmark_page),
                )
            }
        }
        HorizontalDivider()
        Spacer(modifier = Modifier.height(height = 16.dp))
        Text(
            modifier = Modifier.semantics { heading() },
            text = stringResource(id = plate.title),
            style = MaterialTheme.typography.headlineLarge,
        )
        Text(
            text = stringResource(id = plate.latinName),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(height = 22.dp))
        Image(
            modifier = Modifier.fillMaxWidth().aspectRatio(ratio = 1.5f),
            painter = painterResource(id = plate.illustration),
            contentDescription = stringResource(id = plate.imageDescription),
            contentScale = ContentScale.Crop,
        )
        Spacer(modifier = Modifier.height(height = 20.dp))
        Text(text = stringResource(id = plate.notes), style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview(showBackground = true)
@Composable
private fun ReaderScreenPreview() {
    JetbookpageTheme {
        ReaderScreenImpl(currentPage = 0, isTurning = false, onPrevious = {}, onNext = {}) { modifier ->
            Box(modifier = modifier) {
                SpecimenPage(plate = WoodlandPlates.first(), bookmarked = false, onBookmarkChange = {})
            }
        }
    }
}
