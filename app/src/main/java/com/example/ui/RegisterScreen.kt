package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BLOOD_GROUPS
import com.example.data.CombinedDonorProfile
import com.example.data.DonorFormErrors
import com.example.data.DonorFormValidator

@Composable
fun RegisterScreen(
    existingProfile: CombinedDonorProfile?,
    defaultName: String,
    defaultEmail: String,
    isSubmitting: Boolean,
    onRegisterSubmit: (String, String, String, String, String, Boolean) -> Unit,
    onGoToDashboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.register_title), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            Text(stringResource(R.string.register_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (existingProfile != null) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(24.dp)) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = stringResource(R.string.cd_verified_donor), tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(48.dp))
                    Text(stringResource(R.string.register_already_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
                    Text(
                        stringResource(R.string.register_already_body, existingProfile.donor.bloodGroup, existingProfile.donor.city),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onGoToDashboard,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("register_go_dashboard_button"),
                    ) {
                        Text(stringResource(R.string.register_go_dashboard), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            return
        }

        var name by rememberSaveable { mutableStateOf(defaultName) }
        var email by rememberSaveable { mutableStateOf(defaultEmail) }
        var phone by rememberSaveable { mutableStateOf("") }
        var bloodGroup by rememberSaveable { mutableStateOf(BLOOD_GROUPS.first()) }
        var city by rememberSaveable { mutableStateOf("") }
        var allowPhoneVisible by rememberSaveable { mutableStateOf(true) }
        var errors by remember { mutableStateOf(DonorFormErrors()) }

        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(16.dp)) {
                DonorFormFields(
                    name = name,
                    onNameChange = { name = it; errors = errors.copy(nameErrorRes = null) },
                    email = email,
                    onEmailChange = { email = it; errors = errors.copy(emailErrorRes = null) },
                    phone = phone,
                    onPhoneChange = { phone = it; errors = errors.copy(phoneErrorRes = null) },
                    bloodGroup = bloodGroup,
                    onBloodGroupChange = { bloodGroup = it; errors = errors.copy(bloodGroupErrorRes = null) },
                    city = city,
                    onCityChange = { city = it; errors = errors.copy(cityErrorRes = null) },
                    allowPhoneVisible = allowPhoneVisible,
                    onAllowPhoneVisibleChange = { allowPhoneVisible = it },
                    errors = errors,
                    enabled = !isSubmitting,
                    tagPrefix = "register",
                )
                Button(
                    onClick = {
                        val validation = DonorFormValidator.validate(name, email, phone, bloodGroup, city)
                        errors = validation
                        if (validation.isValid) {
                            onRegisterSubmit(name, email, phone, bloodGroup, city, allowPhoneVisible)
                        }
                    },
                    enabled = !isSubmitting,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().height(56.dp).testTag("register_submit_button"),
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(stringResource(R.string.register_submitting), style = MaterialTheme.typography.labelLarge)
                    } else {
                        Text(stringResource(R.string.register_submit_button), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
