package com.fahrnerlabs.nomadtrack.permission

data class OnboardingBaselineActions(
    val onUseCurrentLocation: () -> Unit,
    val onPickCountry: () -> Unit,
    val onConfirm: () -> Unit,
    val onRetryResolve: () -> Unit,
    val onSkip: () -> Unit,
    val onOpenSettings: () -> Unit,
)
