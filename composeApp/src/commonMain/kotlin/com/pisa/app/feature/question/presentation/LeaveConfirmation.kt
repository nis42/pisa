package com.pisa.app.feature.question.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.pisa.app.core.navigation.LeaveGuard
import com.pisa.app.core.sharedui.UnsavedChangesDialog

/**
 * Leaving the screen while there are unsaved changes: the back arrow ([requestLeave]), system back and the
 * bottom navigation (via [LeaveGuard]) open [LeaveConfirmationDialog] instead of leaving right away.
 */
@Stable
internal class LeaveConfirmation(
    private val showDialogState: MutableState<Boolean>,
    private val afterLeavingState: MutableState<(() -> Unit)?>,
    private val hasUnsavedChanges: () -> Boolean,
    private val onNavigateUp: () -> Unit,
) {
    val isDialogShown: Boolean get() = showDialogState.value

    /** Back arrow: leaves, or asks first if there are unsaved changes. */
    fun requestLeave() {
        afterLeavingState.value = null
        if (hasUnsavedChanges()) showDialogState.value = true else onNavigateUp()
    }

    internal fun ask(afterLeaving: (() -> Unit)?) {
        afterLeavingState.value = afterLeaving
        showDialogState.value = true
    }

    /**
     * Leaves now: where the bottom navigation wanted to go, otherwise up. A tab switch keeps this screen on the
     * tab's back stack, the same as without unsaved changes.
     */
    fun leave() {
        val proceed = afterLeavingState.value
        afterLeavingState.value = null
        showDialogState.value = false
        if (proceed != null) proceed() else onNavigateUp()
    }

    fun dismiss() {
        showDialogState.value = false
        afterLeavingState.value = null
    }

    fun closeDialog() {
        showDialogState.value = false
    }
}

/**
 * Remembers the [LeaveConfirmation] and hooks it into system back and [leaveGuard] while [hasUnsavedChanges].
 * When [closeScreen] is requested (after save-and-leave) it leaves and reports it with [onCloseScreenHandled].
 */
@Composable
internal fun rememberLeaveConfirmation(
    hasUnsavedChanges: Boolean,
    closeScreen: Boolean,
    leaveGuard: LeaveGuard,
    onNavigateUp: () -> Unit,
    onCloseScreenHandled: () -> Unit,
): LeaveConfirmation {
    val showDialog = rememberSaveable { mutableStateOf(false) }
    // Where the bottom navigation wants to go once the user has decided. Without it, deciding closes this
    // screen. It is lost on configuration changes, so then the screen closes instead of switching tabs.
    val afterLeaving = remember { mutableStateOf<(() -> Unit)?>(null) }
    val currentHasUnsavedChanges by rememberUpdatedState(hasUnsavedChanges)
    val currentOnNavigateUp by rememberUpdatedState(onNavigateUp)
    val confirmation = remember {
        LeaveConfirmation(showDialog, afterLeaving, { currentHasUnsavedChanges }, { currentOnNavigateUp() })
    }
    DisposableEffect(leaveGuard, hasUnsavedChanges) {
        val interceptor: (() -> Unit) -> Unit = { proceed -> confirmation.ask(afterLeaving = proceed) }
        if (hasUnsavedChanges) leaveGuard.intercept(interceptor)
        onDispose { leaveGuard.release(interceptor) }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = hasUnsavedChanges,
        onBackCompleted = { confirmation.ask(afterLeaving = null) },
    )
    LaunchedEffect(closeScreen) {
        if (closeScreen) {
            // After a tab switch this screen comes back with the same ViewModel, and must not close again.
            onCloseScreenHandled()
            confirmation.leave()
        }
    }
    return confirmation
}

/** Asks whether to save the unsaved changes before leaving; shown while [LeaveConfirmation.isDialogShown]. */
@Composable
internal fun LeaveConfirmationDialog(
    confirmation: LeaveConfirmation,
    canDiscard: Boolean,
    onSaveAndLeave: () -> Unit,
    onDiscard: () -> Unit,
) {
    if (!confirmation.isDialogShown) return
    UnsavedChangesDialog(
        canDiscard = canDiscard,
        onSave = {
            // Leaving follows once the save succeeded (QuestionDetailUiState.closeScreen).
            confirmation.closeDialog()
            onSaveAndLeave()
        },
        onDiscard = {
            onDiscard()
            confirmation.leave()
        },
        onCancel = confirmation::dismiss,
    )
}
