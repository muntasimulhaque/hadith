package io.github.muntasimulhaque.hadith.feature.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.muntasimulhaque.hadith.core.Collection
import io.github.muntasimulhaque.hadith.ui.kit.TextButton

/** The four places Contents can show. A tab is a place, not a toggle. */
enum class BrowseTab(val collection: Collection?) {
    Bukhari(Collection.Bukhari),
    Muslim(Collection.Muslim),
    LastRead(null),
    Saved(null),
}

/**
 * Contents' four doors, side by side: the two collections' short names, the
 * reader's last places, and what they kept. A door is only its word; the list
 * below says the rest. The labels wrap in a FlowRow only when the system font
 * scale outgrows the line, so at the reader's own size the four stand on one
 * line and every door stays visible and whole (owner decision, 0.9; 0.7).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrowseTabs(
    selected: BrowseTab,
    strings: BrowseStrings,
    onTab: (BrowseTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = listOf(
        BrowseTab.Bukhari to strings.bukhariTab,
        BrowseTab.Muslim to strings.muslimTab,
        BrowseTab.LastRead to strings.lastRead,
        BrowseTab.Saved to strings.saved,
    )
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEach { (tab, label) ->
            TextButton(
                text = label,
                onClick = { onTab(tab) },
                selected = tab == selected,
            )
        }
    }
}
