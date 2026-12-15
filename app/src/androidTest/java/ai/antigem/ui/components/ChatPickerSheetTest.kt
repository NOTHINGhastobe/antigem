package ai.antigem.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ChatPickerSheetTest {
    @get:Rule val compose = createComposeRule()

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun shortSheetShowsItsOptionAndReceivesATouch() {
        var selected = false
        compose.setContent {
            MaterialTheme {
                ChatPickerSheet(onDismissRequest = {}) {
                    Text(
                        "First model",
                        Modifier.fillMaxWidth().clickable { selected = true }.padding(16.dp)
                    )
                }
            }
        }

        // A clip above the sheet's drag offset leaves short content entirely outside the clip.
        // A semantics-only click can still succeed even when the user sees an empty rectangle.
        compose.onNodeWithText("First model").assertIsDisplayed().performTouchInput { click() }
        compose.runOnIdle { assertTrue(selected) }
    }
}
