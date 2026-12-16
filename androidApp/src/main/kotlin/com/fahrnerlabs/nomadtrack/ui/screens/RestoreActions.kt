package com.fahrnerlabs.nomadtrack.ui.screens

data class RestoreActions(
    val onBack: () -> Unit,
    val onCancelChecking: () -> Unit,
    val onChooseAnotherFile: () -> Unit,
    val onRestore: () -> Unit,
    val onRetry: () -> Unit,
    val onOpenToday: () -> Unit,
    val onSetupTracking: () -> Unit,
)
