package org.tasks.compose.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class PreferenceRowTest {
    private val switchTitle = "Afficher l'écran d'édition sans déverrouiller l'appareil"
    private val preferenceTitle = "Personnaliser les options d'affichage de cet écran"
    private val summary = "Permet d'utiliser la fenêtre des réglages rapides sans déverrouiller l'appareil."

    @Test
    fun longFrenchLabelsAndDescriptionsWrapAtPhoneWidth() = runDesktopComposeUiTest(width = 320, height = 1000) {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 1.3f)) {
                MaterialTheme {
                    Column {
                        SettingsItemCard {
                            SwitchPreferenceRow(
                                title = switchTitle,
                                checked = false,
                                onCheckedChange = {},
                            )
                        }
                        SettingsItemCard {
                            PreferenceRow(
                                title = preferenceTitle,
                                summary = summary,
                                showChevron = true,
                                onClick = {},
                            )
                        }
                    }
                }
            }
        }
        val switchLayout = textLayout(switchTitle)
        val preferenceLayout = textLayout(preferenceTitle)
        val summaryLayout = textLayout(summary)
        assertTrue(switchLayout.lineCount > 1)
        assertTrue(preferenceLayout.lineCount > 1)
        assertTrue(summaryLayout.lineCount > 2)
        assertFalse(switchLayout.hasVisualOverflow)
        assertFalse(preferenceLayout.hasVisualOverflow)
        assertFalse(summaryLayout.hasVisualOverflow)
    }

    private fun ComposeUiTest.textLayout(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        onNodeWithText(text, useUnmergedTree = true)
            .fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.single()
    }
}
