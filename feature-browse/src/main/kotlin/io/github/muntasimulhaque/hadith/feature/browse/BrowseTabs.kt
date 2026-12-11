package io.github.muntasimulhaque.hadith.feature.browse

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
 * The row scrolls sideways when the phone cannot hold all four, and stands
 * centered when it can (owner decision, 1.1; 0.9 kept the four short names on
 * one line). The reader's chosen door is brought into view when the sheet
 * opens, so a reader who left Contents in Saved is not shown a row that starts
 * at Bukhari with Saved off the glass. The row is the reading's own measure,
 * so a tablet centers it without a second rule.
 */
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
    val scroll = rememberScrollState()
    val requesters = remember { List(tabs.size) { BringIntoViewRequester() } }
    val selectedIndex = tabs.indexOfFirst { it.first == selected }
    LaunchedEffect(selected) {
        // The requester needs one laid-out frame before it knows the door's
        // place in the row (owner decision, 1.1).
        withFrameNanos { }
        if (selectedIndex in requesters.indices) requesters[selectedIndex].bringIntoView()
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val viewport = maxWidth
        Row(
            Modifier
                .horizontalScroll(scroll)
                .widthIn(min = viewport),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, (tab, label) ->
                TextButton(
                    text = label,
                    onClick = { onTab(tab) },
                    selected = tab == selected,
                    modifier = Modifier.bringIntoViewRequester(requesters[index]),
                )
            }
        }
    }
}
