@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.yuukifst.orpheus.presentation.screens

import com.yuukifst.orpheus.presentation.components.rememberCollapsingHeaderState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.presentation.components.CollapsibleCommonTopBar
import com.yuukifst.orpheus.presentation.components.MiniPlayerHeight
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape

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
                top = currentTopBarHeightDp + 8.dp,
                start = 16.dp,
                end = 16.dp,
                bottom = MiniPlayerHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                EmptyAccountsCard()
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

@Composable
private fun EmptyAccountsCard() {
    val noLinkedTitle = stringResource(R.string.presentation_batch_b_accounts_no_linked_title)
    val noLinkedBody = stringResource(R.string.presentation_batch_b_accounts_no_linked_body)
    Card(
        shape = TerminalCornerShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = noLinkedTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = noLinkedBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
