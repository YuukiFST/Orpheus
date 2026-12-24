package com.yuukifst.orpheus.presentation.screens

import com.yuukifst.orpheus.presentation.components.rememberCollapsingHeaderState
import com.yuukifst.orpheus.ui.theme.OrpheusMotion
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.media3.common.util.UnstableApi
import coil.request.ImageRequest
import coil.size.Size
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.presentation.components.CollapsibleCommonTopBar
import com.yuukifst.orpheus.presentation.components.MiniPlayerHeight
import com.yuukifst.orpheus.presentation.components.SmartImage
import com.yuukifst.orpheus.ui.theme.TerminalCornerShape

private data class Contributor(
    val id: String,
    val displayName: String,
    val role: String,
    val avatarUrl: String? = null,
    val githubUrl: String? = null,
    val telegramUrl: String? = null,
)

private val AboutMaintainers = listOf(
    Contributor(
        id = "yuukifst",
        displayName = "@YuukiFST",
        role = "Author and maintainer",
        avatarUrl = "https://github.com/YuukiFST.png",
        githubUrl = "https://github.com/YuukiFST",
    )
)

private const val SourceRepoUrl = "https://github.com/YuukiFST/Orpheus"

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun AboutScreen(
    onNavigationIconClick: () -> Unit,
) {
    val context = LocalContext.current
    val versionName: String = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "N/A"
        } catch (_: Exception) {
            "N/A"
        }
    }

    val transitionState = remember { MutableTransitionState(false) }
    LaunchedEffect(Unit) {
        transitionState.targetState = true
    }
    val transition = rememberTransition(transitionState, label = "AboutAppearTransition")
    val contentAlpha by transition.animateFloat(
        label = "ContentAlpha",
        transitionSpec = { OrpheusMotion.screenEnterAlphaTween() },
    ) { if (it) 1f else 0f }
    val contentOffset by transition.animateDp(
        label = "ContentOffset",
        transitionSpec = { OrpheusMotion.screenEnterOffsetTween() },
    ) { if (it) 0.dp else 12.dp }

    val lazyListState = rememberLazyListState()
    val header = rememberCollapsingHeaderState(lazyListState, maxHeight = 170.dp)
    val collapseFraction by header::collapseFraction

    Box(
        modifier = Modifier
            .nestedScroll(header.nestedScrollConnection)
            .fillMaxSize()
            .graphicsLayer {
                alpha = contentAlpha
                translationY = contentOffset.toPx()
            },
    ) {
        val currentTopBarHeightDp = header.height
        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(
                top = currentTopBarHeightDp,
                start = OrpheusSpacing.md,
                end = OrpheusSpacing.md,
                bottom = MiniPlayerHeight +
                    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + OrpheusSpacing.md,
            ),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "identity") {
                AboutIdentity(versionName = versionName)
            }

            item(key = "project_title") {
                SettingsGroupHeading(stringResource(R.string.about_project_title))
            }
            item(key = "project_source") {
                val title = stringResource(R.string.about_link_source_title)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.cd_about_open_link, title),
                            onClick = { openUrl(context, SourceRepoUrl) },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.md),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.github),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.about_link_source_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.rounded_chevron_right_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "maintainer_title") {
                SettingsGroupHeading(stringResource(R.string.about_maintainer_title))
            }
            items(AboutMaintainers, key = { "maintainer_${it.id}" }) { contributor ->
                ContributorRow(
                    contributor = contributor,
                    onClick = contributor.githubUrl?.let { url -> { openUrl(context, url) } },
                )
            }
        }

        CollapsibleCommonTopBar(
            title = stringResource(R.string.screen_about),
            collapseFraction = collapseFraction,
            headerHeight = currentTopBarHeightDp,
            onBackClick = onNavigationIconClick,
            expandedTitleStartPadding = 20.dp,
            collapsedTitleStartPadding = 68.dp
        )
    }
}

/** The logo, the name in the theme's voice, one line of what it is and the version: no card around it. */
@Composable
private fun AboutIdentity(versionName: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = OrpheusSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.md),
    ) {
        Image(
            painter = painterResource(R.drawable.orpheus_logo),
            contentDescription = null,
            modifier = Modifier.size(56.dp).clip(TerminalCornerShape),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.about_app_name),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.about_tagline),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.about_version_format, versionName),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ContributorRow(
    contributor: Contributor,
    onClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OrpheusSpacing.md),
    ) {
        SmartImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(contributor.avatarUrl)
                .crossfade(true)
                .build(),
            contentDescription = stringResource(R.string.cd_contributor_avatar, contributor.displayName),
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            contentScale = ContentScale.Crop,
            placeholderResId = R.drawable.rounded_person_24,
            errorResId = R.drawable.rounded_person_24,
            targetSize = Size(96, 96),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = contributor.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = contributor.role,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        SocialIconButton(R.drawable.github, stringResource(R.string.cd_open_github_profile), contributor.githubUrl)
        SocialIconButton(R.drawable.telegram, stringResource(R.string.cd_open_telegram_profile), contributor.telegramUrl)
    }
}

@Composable
private fun SocialIconButton(
    painterRes: Int,
    contentDescription: String,
    url: String?,
) {
    if (url.isNullOrBlank()) return
    val context = LocalContext.current
    IconButton(onClick = { openUrl(context, url) }) {
        Icon(
            painter = painterResource(painterRes),
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun openUrl(context: Context, url: String) {
    val uri = try {
        url.toUri()
    } catch (_: Throwable) {
        return
    }
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
    }
}
