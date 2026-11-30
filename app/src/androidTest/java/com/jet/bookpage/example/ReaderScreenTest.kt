package com.jet.bookpage.example

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class ReaderScreenTest {
    @get:Rule
    val reader = createAndroidComposeRule<MainActivity>()

    @Test
    fun navigationButtonsTurnThePageAndKeepEachBookmarkWithItsPage() {
        val bookmark = reader.onNodeWithContentDescription(reader.activity.getString(R.string.bookmark_page))
        val previous = reader.onNodeWithContentDescription(reader.activity.getString(R.string.previous_plate))
        val next = reader.onNodeWithContentDescription(reader.activity.getString(R.string.next_plate))

        previous.assertIsNotEnabled()
        bookmark.performClick().assertIsOn()
        next.performClick()
        reader.onNodeWithText(reader.activity.getString(R.string.fungus_title)).assertExists()
        bookmark.assertIsOff()
        next.performClick()
        reader.onNodeWithText(reader.activity.getString(R.string.pine_title)).assertExists()
        next.assertIsNotEnabled()
        previous.performClick()
        previous.performClick()
        reader.onNodeWithText(reader.activity.getString(R.string.fern_title)).assertExists()
        bookmark.assertIsOn()
    }
}
