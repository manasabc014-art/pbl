package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CombinedDonorProfile
import com.example.data.DonorFormErrors
import com.example.data.DonorFormValidator
import com.example.data.formatPhoneNumber

@Composable
fun DashboardScreen(
    profileState: UiState<CombinedDonorProfile?>,
    accountEmail: String,
    isSubmitting: Boolean,
    onGoToRegister: () -> Unit,
    onToggleAvailability: (Boolean) -> Unit,
    onSaveEdit: (CombinedDonorProfile, String, String, String, String, String, Boolean, () -> Unit) -> Unit,
    onDeleteAccount: (emailKey: String?) -> Unit,
    onLogOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.dashboard_title), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            Text(stringResource(R.string.dashboard_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        when (profileState) {
            is UiState.Loading -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp)) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is UiState.Error -> {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(20.dp)) {
                        Icon(Icons.Outlined.ErrorOutline, contentDescription = stringResource(R.string.cd_error_icon), tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(32.dp))
                        Text(profileState.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer, textAlign = TextAlign.Center)
                    }
                }
                LogoutButton(onClick = onLogOut, enabled = !isSubmitting)
            }

            is UiState.Success -> {
                val profile = profileState.data
                if (profile == null) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(24.dp)) {
                            Icon(Icons.Outlined.PersonAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                            Text(stringResource(R.string.dashboard_not_registered_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
                            Text(stringResource(R.string.dashboard_not_registered_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                            if (accountEmail.isNotBlank()) {
                                Text(accountEmail, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onGoToRegister,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("dashboard_register_button"),
                            ) {
                                Text(stringResource(R.string.dashboard_register_cta), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    LogoutButton(onClick = onLogOut, enabled = !isSubmitting)
                } else {
                    RegisteredDashboardContent(
                        profile = profile,
                        isSubmitting = isSubmitting,
                        onToggleAvailability = onToggleAvailability,
                        onSaveEdit = onSaveEdit,
                        onRequestDelete = { showDeleteDialog = true },
                        onLogOut = onLogOut,
                    )
                    if (showDeleteDialog) {
                        AlertDialog(
                            onDismissRequest = { if (!isSubmitting) showDeleteDialog = false },
                            title = { Text(stringResource(R.string.dashboard_delete_title)) },
                            text = { Text(stringResource(R.string.dashboard_delete_message)) },
                            confirmButton = {
                                Button(
                                    onClick = { showDeleteDialog = false; onDeleteAccount(profile.privateProfile.emailKey) },
                                    enabled = !isSubmitting,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                                    modifier = Modifier.testTag("confirm_delete_account_button"),
                                ) { Text(stringResource(R.string.dashboard_delete_confirm)) }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = { showDeleteDialog = false },
                                    enabled = !isSubmitting,
                                    modifier = Modifier.testTag("cancel_delete_account_button"),
                                ) { Text(stringResource(R.string.dashboard_cancel_button)) }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RegisteredDashboardContent(
    profile: CombinedDonorProfile,
    isSubmitting: Boolean,
    onToggleAvailability: (Boolean) -> Unit,
    onSaveEdit: (CombinedDonorProfile, String, String, String, String, String, Boolean, () -> Unit) -> Unit,
    onRequestDelete: () -> Unit,
    onLogOut: () -> Unit,
) {
    var isEditing by remember { mutableStateOf(false) }
    var editName by remember(profile, isEditing) { mutableStateOf(profile.donor.name) }
    var editEmail by remember(profile, isEditing) { mutableStateOf(profile.privateProfile.email) }
    var editPhone by remember(profile, isEditing) { mutableStateOf(profile.privateProfile.phone) }
    var editBloodGroup by remember(profile, isEditing) { mutableStateOf(profile.donor.bloodGroup) }
    var editCity by remember(profile, isEditing) { mutableStateOf(profile.donor.city) }
    var editAllowPhone by remember(profile, isEditing) { mutableStateOf(profile.donor.allowPhoneVisible) }
    var errors by remember { mutableStateOf(DonorFormErrors()) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(20.dp)) {
            BloodGroupBadge(bloodGroup = profile.donor.bloodGroup, size = 60.dp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(profile.donor.name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(profile.donor.city, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AvailabilityPill(available = profile.donor.available)
            }
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.dashboard_availability_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    stringResource(if (profile.donor.available) R.string.dashboard_availability_on else R.string.dashboard_availability_off),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = profile.donor.available,
                onCheckedChange = onToggleAvailability,
                enabled = !isSubmitting,
                colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.onTertiary, checkedTrackColor = MaterialTheme.colorScheme.tertiary),
                modifier = Modifier.testTag("availability_switch"),
            )
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.dashboard_profile_details), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                if (!isEditing) {
                    TextButton(onClick = { errors = DonorFormErrors(); isEditing = true }, enabled = !isSubmitting, modifier = Modifier.testTag("dashboard_edit_button")) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.dashboard_edit_button))
                    }
                }
            }

            if (!isEditing) {
                DetailRow(Icons.Outlined.Email, stringResource(R.string.field_email_label), profile.privateProfile.email)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                DetailRow(Icons.Outlined.Phone, stringResource(R.string.field_phone_label), formatPhoneNumber(profile.privateProfile.phone))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                DetailRow(Icons.Outlined.LocationOn, stringResource(R.string.field_city_label), profile.donor.city)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                DetailRow(
                    if (profile.donor.allowPhoneVisible) Icons.Outlined.Visibility else Icons.Outlined.Lock,
                    stringResource(R.string.cd_privacy_icon),
                    stringResource(if (profile.donor.allowPhoneVisible) R.string.dashboard_phone_visible_yes else R.string.dashboard_phone_visible_no),
                )
            } else {
                DonorFormFields(
                    name = editName,
                    onNameChange = { editName = it; errors = errors.copy(nameErrorRes = null) },
                    email = editEmail,
                    onEmailChange = { editEmail = it; errors = errors.copy(emailErrorRes = null) },
                    phone = editPhone,
                    onPhoneChange = { editPhone = it; errors = errors.copy(phoneErrorRes = null) },
                    bloodGroup = editBloodGroup,
                    onBloodGroupChange = { editBloodGroup = it; errors = errors.copy(bloodGroupErrorRes = null) },
                    city = editCity,
                    onCityChange = { editCity = it; errors = errors.copy(cityErrorRes = null) },
                    allowPhoneVisible = editAllowPhone,
                    onAllowPhoneVisibleChange = { editAllowPhone = it },
                    errors = errors,
                    enabled = !isSubmitting,
                    tagPrefix = "edit",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { errors = DonorFormErrors(); isEditing = false },
                        enabled = !isSubmitting,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f).height(50.dp).testTag("edit_cancel_button"),
                    ) { Text(stringResource(R.string.dashboard_cancel_button)) }
                    Button(
                        onClick = {
                            val validation = DonorFormValidator.validate(editName, editEmail, editPhone, editBloodGroup, editCity)
                            errors = validation
                            if (validation.isValid) {
                                onSaveEdit(profile, editName, editEmail, editPhone, editBloodGroup, editCity, editAllowPhone) { isEditing = false }
                            }
                        },
                        enabled = !isSubmitting,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f).height(50.dp).testTag("edit_save_button"),
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(R.string.dashboard_save_button))
                        }
                    }
                }
            }
        }
    }

    LogoutButton(onClick = onLogOut, enabled = !isSubmitting)

    TextButton(
        onClick = onRequestDelete,
        enabled = !isSubmitting,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dashboard_delete_account_button"),
    ) {
        Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.dashboard_delete_button), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun LogoutButton(onClick: () -> Unit, enabled: Boolean) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("dashboard_logout_button"),
    ) {
        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.dashboard_logout_button), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun DetailRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
