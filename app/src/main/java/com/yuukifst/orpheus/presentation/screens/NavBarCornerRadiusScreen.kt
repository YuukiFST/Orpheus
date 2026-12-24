package com.yuukifst.orpheus.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.yuukifst.orpheus.R
import com.yuukifst.orpheus.data.preferences.DEFAULT_NAV_BAR_CORNER_RADIUS_DP
import com.yuukifst.orpheus.data.preferences.MAX_NAV_BAR_CORNER_RADIUS
import com.yuukifst.orpheus.data.preferences.MIN_NAV_BAR_CORNER_RADIUS
import com.yuukifst.orpheus.data.preferences.NavBarStyle
import com.yuukifst.orpheus.presentation.components.resolveNavBarSurfaceHeight
import com.yuukifst.orpheus.presentation.viewmodel.SettingsViewModel
import com.yuukifst.orpheus.ui.theme.OrpheusButton
import com.yuukifst.orpheus.ui.theme.OrpheusSpacing
import com.yuukifst.orpheus.ui.theme.OrpheusTextButton

const val DEFAULT_NAV_BAR_CORNER_RADIUS = DEFAULT_NAV_BAR_CORNER_RADIUS_DP.toFloat()

@Composable
fun NavBarCornerRadiusScreen(
    navController: NavController, settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val useSmoothCorners by settingsViewModel.useSmoothCorners.collectAsStateWithLifecycle()
    val isFullWidth = uiState.navBarStyle == NavBarStyle.FULL_WIDTH

    NavBarCornerRadiusContent(
        initialRadius = uiState.navBarCornerRadius.toFloat(),
        onRadiusChange = { settingsViewModel.setNavBarCornerRadius(it) },
        onDone = { navController.popBackStack() },
        onBack = { navController.popBackStack() },
        isFullWidth = isFullWidth,
        isCompactMode = uiState.navBarCompactMode,
        useSmoothCorners = useSmoothCorners,
    )
}

/** A title, the radius slider and, at the bottom edge, a live preview of the bar in its real place. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavBarCornerRadiusContent(
    initialRadius: Float,
    onRadiusChange: (Int) -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit,
    isFullWidth: Boolean,
    isCompactMode: Boolean = false,
    useSmoothCorners: Boolean = true,
) {
    fun Float.safeRadius(): Float =
        coerceIn(MIN_NAV_BAR_CORNER_RADIUS.toFloat(), MAX_NAV_BAR_CORNER_RADIUS.toFloat())

    var sliderValue by remember { mutableFloatStateOf(initialRadius.safeRadius()) }
    val hasBeenAdjusted = sliderValue != DEFAULT_NAV_BAR_CORNER_RADIUS

    val haptic = LocalHapticFeedback.current

    LaunchedEffect(initialRadius) {
        sliderValue = initialRadius.safeRadius()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painterResource(R.drawable.rounded_arrow_back_24),
                            contentDescription = stringResource(R.string.auth_cd_back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    OrpheusButton(
                        onClick = {
                            onRadiusChange(sliderValue.toInt().coerceIn(MIN_NAV_BAR_CORNER_RADIUS, MAX_NAV_BAR_CORNER_RADIUS))
                            onDone()
                        },
                        modifier = Modifier.padding(end = OrpheusSpacing.md)
                    ) {
                        Text(stringResource(R.string.action_done))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(top = paddingValues.calculateTopPadding())
                .padding(bottom = if (isFullWidth) 0.dp else paddingValues.calculateBottomPadding())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OrpheusSpacing.md),
                verticalArrangement = Arrangement.spacedBy(OrpheusSpacing.sm)
            ) {
                Text(
                    text = stringResource(R.string.presentation_batch_b_navbar_adjust_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.presentation_batch_b_navbar_adjust_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val effectiveRadius = if (useSmoothCorners && sliderValue <= 0f) {
                DEFAULT_NAV_BAR_CORNER_RADIUS
            } else {
                sliderValue
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OrpheusSpacing.md)
                        .padding(bottom = OrpheusSpacing.lg)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.presentation_batch_b_corner_radius_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (hasBeenAdjusted) {
                            OrpheusTextButton(
                                onClick = {
                                    sliderValue = DEFAULT_NAV_BAR_CORNER_RADIUS.safeRadius()
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            ) {
                                Text(stringResource(R.string.action_reset))
                            }
                        }
                        Text(
                            text = stringResource(
                                R.string.presentation_batch_b_corner_dp_format,
                                effectiveRadius.toInt()
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = OrpheusSpacing.sm)
                        )
                    }
                    OrpheusThinSlider(
                        value = sliderValue,
                        onValueChange = {
                            if (sliderValue != it) {
                                if (it.toInt() != sliderValue.toInt()) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                sliderValue = it.safeRadius()
                            }
                        },
                        valueRange = MIN_NAV_BAR_CORNER_RADIUS.toFloat()..MAX_NAV_BAR_CORNER_RADIUS.toFloat(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                val bottomPadding = paddingValues.calculateBottomPadding()
                val previewHeight = resolveNavBarSurfaceHeight(
                    navBarStyle = if (isFullWidth) NavBarStyle.FULL_WIDTH else NavBarStyle.DEFAULT,
                    systemNavBarInset = bottomPadding,
                    compactMode = isCompactMode
                )
                // The full-width dock is square like the real one; the radius only shapes the floating style.
                val previewShape = when {
                    isFullWidth || !useSmoothCorners -> RectangleShape
                    else -> RoundedCornerShape(effectiveRadius.dp)
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(previewHeight)
                        .padding(horizontal = if (isFullWidth) 0.dp else bottomPadding),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = previewShape,
                ) {}
            }
        }
    }
}
