package com.yuukifst.orpheus.presentation.screens

import com.yuukifst.orpheus.presentation.components.rememberCollapsingHeaderState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.presentation.components.CollapsibleCommonTopBar
import com.yuukifst.orpheus.presentation.components.MiniPlayerHeight
import com.yuukifst.orpheus.presentation.components.OrpheusEmptyState
import com.yuukifst.orpheus.presentation.components.OrpheusEmptyStateSize
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing

@Composable
fun AccountsScreen(
    onBackClick: () -> Unit
) {
    val lazyListState = rememberLazyListState()

    val header = rememberCollapsingHeaderState(lazyListState, maxHeight = 180.dp)
    val collapseFraction by header::collapseFraction

    Box(modifier = Modifier.nestedScroll(header.nestedScrollConnection).fillMaxSize()) {
        val currentTopBarHeightDp = header.height

        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = currentTopBarHeightDp,
                // The empty state carries its own 16 dp edge.
                bottom = MiniPlayerHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + OrpheusSpacing.md
            )
        ) {
            item(key = "empty") {
                OrpheusEmptyState(
                    title = stringResource(R.string.presentation_batch_b_accounts_no_linked_title),
                    body = stringResource(R.string.presentation_batch_b_accounts_no_linked_body),
                    size = OrpheusEmptyStateSize.Card
                )
            }
        }

        CollapsibleCommonTopBar(
            title = stringResource(R.string.settings_accounts_row_title),
            collapseFraction = collapseFraction,
            headerHeight = currentTopBarHeightDp,
            onBackClick = onBackClick,
            expandedTitleStartPadding = 20.dp,
            collapsedTitleStartPadding = 68.dp
        )
    }
}
