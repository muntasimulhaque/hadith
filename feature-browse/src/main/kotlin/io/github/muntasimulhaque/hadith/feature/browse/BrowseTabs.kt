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
 * Contents' four doors, side by side: the two collections by their **full
 * names**, the reader's last places, and what they kept. A door is only its
 * word; the list below says the rest.
 *
 * The row wraps to a second line when the width or the reader's font scale
 * cannot hold all four, and stands centered when it can (owner decision, 1.2;
 * 1.1 scrolled sideways and brought the chosen door into view, which left the
 * last door off the glass with no sign that it was there). It never scrolls:
 * every door is always composed and always visible. The row is the reading's
 * own measure, so a tablet centers it without a second rule.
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
        BrowseTab.Bukhari to strings.bukhari,
        BrowseTab.Muslim to strings.muslim,
        BrowseTab.LastRead to strings.lastRead,
        BrowseTab.Saved to strings.saved,
    )
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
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
