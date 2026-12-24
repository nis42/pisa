package com.pisa.app.feature.auth.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pisa.app.core.designsystem.component.GlassBackground
import com.pisa.app.core.designsystem.component.GlassCard
import com.pisa.app.core.designsystem.theme.PisaTheme
import com.pisa.app.feature.auth.domain.entity.AuthError
import com.pisa.app.feature.auth.domain.entity.DisplayName
import com.pisa.app.resources.Res
import com.pisa.app.resources.account_confirmation_pending
import com.pisa.app.resources.account_display_name
import com.pisa.app.resources.account_display_name_hint
import com.pisa.app.resources.account_display_name_invalid
import com.pisa.app.resources.account_display_name_needs_connection
import com.pisa.app.resources.account_display_name_taken
import com.pisa.app.resources.account_email
import com.pisa.app.resources.account_error_email_not_confirmed
import com.pisa.app.resources.account_error_email_taken
import com.pisa.app.resources.account_error_invalid_credentials
import com.pisa.app.resources.account_error_invalid_input
import com.pisa.app.resources.account_error_rate_limited
import com.pisa.app.resources.account_error_unknown
import com.pisa.app.resources.account_error_weak_password
import com.pisa.app.resources.account_hide_password
import com.pisa.app.resources.account_show_password
import com.pisa.app.resources.account_password
import com.pisa.app.resources.account_profile_not_synced
import com.pisa.app.resources.account_profile_save
import com.pisa.app.resources.account_profile_save_error
import com.pisa.app.resources.account_profile_title
import com.pisa.app.resources.account_publish_by_default
import com.pisa.app.resources.account_publish_by_default_hint
import com.pisa.app.resources.account_sign_in
import com.pisa.app.resources.account_sign_in_title
import com.pisa.app.resources.account_sign_out
import com.pisa.app.resources.account_sign_up
import com.pisa.app.resources.account_sign_up_title
import com.pisa.app.resources.account_signed_in_as
import com.pisa.app.resources.account_signed_in_sync_hint
import com.pisa.app.resources.account_switch_to_sign_in
import com.pisa.app.resources.account_switch_to_sign_up
import com.pisa.app.resources.ic_visibility
import com.pisa.app.resources.ic_visibility_off
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Account card with its own [AccountViewModel]; the feature's entry point for the app shell. */
@Composable
fun AccountRoot(modifier: Modifier = Modifier, viewModel: AccountViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AccountCard(state = state, onAction = viewModel::onAction, modifier = modifier)
}

/** Sign-in / sign-up form, or the signed-in user with a sign-out button. */
@Composable
fun AccountCard(
    state: AccountUiState,
    onAction: (AccountAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.isSignedIn) {
                SignedIn(state = state, onAction = onAction)
            } else {
                SignInForm(state = state, onAction = onAction)
            }
        }
    }
}

@Composable
private fun SignedIn(state: AccountUiState, onAction: (AccountAction) -> Unit) {
    Text(stringResource(Res.string.account_signed_in_as), style = MaterialTheme.typography.labelLarge)
    state.userEmail?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
    Text(
        text = stringResource(Res.string.account_signed_in_sync_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    OutlinedButton(onClick = { onAction(AccountAction.SignOut) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(Res.string.account_sign_out))
    }
    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
    ProfileForm(state = state, onAction = onAction)
}

/** Display name (public, shown on published answers) and the default for publishing new answers. */
@Composable
private fun ProfileForm(state: AccountUiState, onAction: (AccountAction) -> Unit) {
    Text(stringResource(Res.string.account_profile_title), style = MaterialTheme.typography.titleMedium)
    // Problems with the name are shown at the field; other save errors below the form.
    val nameError = when (state.profileError) {
        ProfileError.INVALID_DISPLAY_NAME ->
            stringResource(Res.string.account_display_name_invalid, DisplayName.MIN_LENGTH, DisplayName.MAX_LENGTH)
        ProfileError.DISPLAY_NAME_TAKEN -> stringResource(Res.string.account_display_name_taken)
        ProfileError.DISPLAY_NAME_NEEDS_CONNECTION -> stringResource(Res.string.account_display_name_needs_connection)
        ProfileError.SAVE_FAILED, null -> null
    }
    OutlinedTextField(
        value = state.displayNameInput,
        onValueChange = { onAction(AccountAction.DisplayNameChanged(it)) },
        label = { Text(stringResource(Res.string.account_display_name)) },
        supportingText = { Text(nameError ?: stringResource(Res.string.account_display_name_hint)) },
        isError = nameError != null,
        singleLine = true,
        enabled = !state.isSavingProfile,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onAction(AccountAction.SaveProfile) }),
        // No autofill content type on purpose: the public name should be chosen, not the real name filled in.
        modifier = Modifier.fillMaxWidth(),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = state.publishByDefaultInput,
                enabled = !state.isSavingProfile,
                role = Role.Switch,
                onValueChange = { onAction(AccountAction.PublishByDefaultChanged(it)) },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(stringResource(Res.string.account_publish_by_default), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(Res.string.account_publish_by_default_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // The row handles clicks, so the switch itself must not (one target for accessibility).
        Switch(checked = state.publishByDefaultInput, onCheckedChange = null, enabled = !state.isSavingProfile)
    }
    if (state.profileError == ProfileError.SAVE_FAILED) {
        Text(
            text = stringResource(Res.string.account_profile_save_error),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    } else if (!state.isProfileSynced && !state.hasProfileChanges) {
        Text(
            text = stringResource(Res.string.account_profile_not_synced),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Button(
        onClick = { onAction(AccountAction.SaveProfile) },
        enabled = state.hasProfileChanges && !state.isSavingProfile,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(Res.string.account_profile_save))
    }
}

@Composable
private fun SignInForm(state: AccountUiState, onAction: (AccountAction) -> Unit) {
    val isSignUp = state.mode == AccountMode.SIGN_UP
    Text(
        text = stringResource(if (isSignUp) Res.string.account_sign_up_title else Res.string.account_sign_in_title),
        style = MaterialTheme.typography.titleMedium,
    )
    if (state.confirmationPending) {
        Text(
            text = stringResource(Res.string.account_confirmation_pending),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    // Purely visual state, so it lives here and not in the ViewModel; survives rotation.
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    // Tells password managers what the fields are. When creating an account they offer a generated
    // password and ask to save it; when signing in they offer the saved login.
    val emailContentType = if (isSignUp) ContentType.NewUsername else ContentType.Username
    val passwordContentType = if (isSignUp) ContentType.NewPassword else ContentType.Password
    OutlinedTextField(
        value = state.email,
        onValueChange = { onAction(AccountAction.EmailChanged(it)) },
        label = { Text(stringResource(Res.string.account_email)) },
        singleLine = true,
        enabled = !state.isBusy,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
            autoCorrectEnabled = false,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentType = emailContentType },
    )
    OutlinedTextField(
        value = state.password,
        onValueChange = { onAction(AccountAction.PasswordChanged(it)) },
        label = { Text(stringResource(Res.string.account_password)) },
        singleLine = true,
        enabled = !state.isBusy,
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(
                    painter = painterResource(if (passwordVisible) Res.drawable.ic_visibility_off else Res.drawable.ic_visibility),
                    // Describes the action, not the current state.
                    contentDescription = stringResource(
                        if (passwordVisible) Res.string.account_hide_password else Res.string.account_show_password,
                    ),
                )
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
            autoCorrectEnabled = false,
        ),
        keyboardActions = KeyboardActions(onDone = { onAction(AccountAction.Submit) }),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentType = passwordContentType },
    )
    state.error?.let {
        Text(
            text = stringResource(it.messageRes()),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
    Button(
        onClick = { onAction(AccountAction.Submit) },
        enabled = !state.isBusy,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(if (isSignUp) Res.string.account_sign_up else Res.string.account_sign_in))
    }
    TextButton(onClick = { onAction(AccountAction.ToggleMode) }, enabled = !state.isBusy) {
        Text(stringResource(if (isSignUp) Res.string.account_switch_to_sign_in else Res.string.account_switch_to_sign_up))
    }
}

private fun AuthError.messageRes(): StringResource = when (this) {
    AuthError.INVALID_CREDENTIALS -> Res.string.account_error_invalid_credentials
    AuthError.EMAIL_NOT_CONFIRMED -> Res.string.account_error_email_not_confirmed
    AuthError.EMAIL_TAKEN -> Res.string.account_error_email_taken
    AuthError.WEAK_PASSWORD -> Res.string.account_error_weak_password
    AuthError.INVALID_INPUT -> Res.string.account_error_invalid_input
    AuthError.RATE_LIMITED -> Res.string.account_error_rate_limited
    AuthError.UNKNOWN -> Res.string.account_error_unknown
}

@Preview(widthDp = 400, heightDp = 480)
@Composable
private fun AccountCardSignedOutPreview() {
    PisaTheme {
        GlassBackground {
            AccountCard(state = AccountUiState(email = "nils@example.com"), onAction = {}, modifier = Modifier.padding(16.dp))
        }
    }
}

@Preview(widthDp = 400, heightDp = 640)
@Composable
private fun AccountCardSignedInPreview() {
    PisaTheme {
        GlassBackground {
            AccountCard(
                state = AccountUiState(
                    isSignedIn = true,
                    userEmail = "nils@example.com",
                    displayNameInput = "Nils",
                    savedDisplayName = "Nils",
                    publishByDefaultInput = true,
                    savedPublishByDefault = true,
                ),
                onAction = {},
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
