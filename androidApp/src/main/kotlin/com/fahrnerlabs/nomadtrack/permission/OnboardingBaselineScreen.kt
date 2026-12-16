package com.fahrnerlabs.nomadtrack.permission

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import com.fahrnerlabs.nomadtrack.ui.components.NomadButton
import com.fahrnerlabs.nomadtrack.ui.components.NomadButtonStyle
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcon
import com.fahrnerlabs.nomadtrack.ui.components.NomadIcons
import com.fahrnerlabs.nomadtrack.ui.util.countryCodeToFlag
import com.fahrnerlabs.nomadtrack.viewmodel.BaselineResolveState

/**
 * The first-stay step of onboarding. It never requests a permission on entry:
 * "Use my current location" is the explicit choice that opens the foreground
 * location dialog, and picking a country or skipping stays permission-free.
 */
@Composable
fun OnboardingBaselineScreen(
    state: BaselineResolveState,
    permissionDenied: Boolean,
    permissionPermanentlyDenied: Boolean,
    actions: OnboardingBaselineActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.onboarding_section_baseline),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            IconBadge(NomadIcons.Globe)
            Spacer(Modifier.height(24.dp))
            when (state) {
                BaselineResolveState.Idle -> IdleContent(
                    permissionDenied = permissionDenied,
                    permissionPermanentlyDenied = permissionPermanentlyDenied,
                )
                BaselineResolveState.Resolving -> ResolvingContent()
                is BaselineResolveState.Resolved -> ResolvedContent(state)
                is BaselineResolveState.Confirmed -> ConfirmedContent(state)
                is BaselineResolveState.Failed -> CenterText(stringResource(state.messageRes))
                BaselineResolveState.Skipped ->
                    CenterText(stringResource(R.string.onboarding_baseline_skipped))
            }
        }
        if (state is BaselineResolveState.Idle ||
            state is BaselineResolveState.Resolved ||
            state is BaselineResolveState.Failed
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 12.dp),
            ) {
                when (state) {
                    BaselineResolveState.Idle -> IdleActions(
                        permissionPermanentlyDenied = permissionPermanentlyDenied,
                        actions = actions,
                    )
                    is BaselineResolveState.Resolved -> ResolvedActions(actions)
                    is BaselineResolveState.Failed -> FailedActions(actions)
                    BaselineResolveState.Resolving -> Unit
                    is BaselineResolveState.Confirmed -> Unit
                    BaselineResolveState.Skipped -> Unit
                }
            }
        }
    }
}

@Composable
private fun ResolvingContent() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.onboarding_baseline_resolving),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ResolvedContent(state: BaselineResolveState.Resolved) {
    Text(
        text = stringResource(
            R.string.onboarding_baseline_resolved,
            countryCodeToFlag(state.countryCode),
            state.countryName,
        ),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(4.dp))
    CenterText(stringResource(R.string.onboarding_baseline_resolved_caption))
}

@Composable
private fun ConfirmedContent(state: BaselineResolveState.Confirmed) {
    Text(
        text = stringResource(
            R.string.onboarding_baseline_confirmed,
            countryCodeToFlag(state.countryCode),
            state.countryName,
        ),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun IdleContent(permissionDenied: Boolean, permissionPermanentlyDenied: Boolean) {
    CenterText(stringResource(R.string.onboarding_baseline_choose_body))
    if (permissionDenied) {
        Spacer(Modifier.height(16.dp))
        CenterText(
            stringResource(
                if (permissionPermanentlyDenied) {
                    R.string.onboarding_baseline_permission_blocked
                } else {
                    R.string.onboarding_baseline_permission_denied
                },
            ),
        )
    }
}

@Composable
private fun IdleActions(
    permissionPermanentlyDenied: Boolean,
    actions: OnboardingBaselineActions,
) {
    NomadButton(
        text = stringResource(R.string.onboarding_baseline_use_location),
        onClick = actions.onUseCurrentLocation,
        block = true,
        modifier = Modifier.testTag("onboarding_use_location"),
    )
    if (permissionPermanentlyDenied) {
        Spacer(Modifier.height(8.dp))
        NomadButton(
            text = stringResource(R.string.onboarding_open_app_settings),
            onClick = actions.onOpenSettings,
            style = NomadButtonStyle.Secondary,
            block = true,
            modifier = Modifier.testTag("onboarding_open_settings"),
        )
    }
    Spacer(Modifier.height(8.dp))
    NomadButton(
        text = stringResource(R.string.onboarding_baseline_pick_country),
        onClick = actions.onPickCountry,
        style = NomadButtonStyle.Secondary,
        block = true,
        modifier = Modifier.testTag("onboarding_pick_country"),
    )
    Spacer(Modifier.height(4.dp))
    NomadButton(
        text = stringResource(R.string.onboarding_skip),
        onClick = actions.onSkip,
        style = NomadButtonStyle.Quiet,
        block = true,
        modifier = Modifier.testTag("onboarding_skip"),
    )
}

@Composable
private fun ResolvedActions(actions: OnboardingBaselineActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NomadButton(
            text = stringResource(R.string.onboarding_confirm),
            onClick = actions.onConfirm,
        )
        NomadButton(
            text = stringResource(R.string.onboarding_retry),
            onClick = actions.onRetryResolve,
            style = NomadButtonStyle.Secondary,
        )
        NomadButton(
            text = stringResource(R.string.onboarding_skip),
            onClick = actions.onSkip,
            style = NomadButtonStyle.Quiet,
        )
    }
    Spacer(Modifier.height(8.dp))
    NomadButton(
        text = stringResource(R.string.onboarding_baseline_pick_country),
        onClick = actions.onPickCountry,
        style = NomadButtonStyle.Quiet,
        modifier = Modifier.testTag("onboarding_pick_country"),
    )
}

@Composable
private fun FailedActions(actions: OnboardingBaselineActions) {
    NomadButton(
        text = stringResource(R.string.onboarding_try_again),
        onClick = actions.onRetryResolve,
        block = true,
    )
    Spacer(Modifier.height(8.dp))
    NomadButton(
        text = stringResource(R.string.onboarding_baseline_pick_country),
        onClick = actions.onPickCountry,
        style = NomadButtonStyle.Secondary,
        block = true,
        modifier = Modifier.testTag("onboarding_pick_country"),
    )
    Spacer(Modifier.height(4.dp))
    NomadButton(
        text = stringResource(R.string.onboarding_skip),
        onClick = actions.onSkip,
        style = NomadButtonStyle.Quiet,
        block = true,
    )
}

@Composable
private fun CenterText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun IconBadge(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        NomadIcon(
            icon = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            size = 44.dp,
        )
    }
}
