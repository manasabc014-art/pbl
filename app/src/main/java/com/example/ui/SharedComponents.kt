package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BLOOD_GROUPS
import com.example.data.DonorFormErrors

@Composable
fun BloodLinkLogoRow(
    modifier: Modifier = Modifier,
    iconSize: Dp = 44.dp,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Image(
            painter = painterResource(id = R.drawable.img_bloodlink_icon_1796999723218),
            contentDescription = stringResource(R.string.cd_app_logo),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(iconSize)
                .clip(MaterialTheme.shapes.small),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.app_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun BloodGroupBadge(
    bloodGroup: String,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = bloodGroup,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
fun AvailabilityPill(available: Boolean, modifier: Modifier = Modifier) {
    val bgColor = if (available) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val fgColor = if (available) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(shape = CircleShape, color = bgColor, modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Surface(shape = CircleShape, color = fgColor, modifier = Modifier.size(7.dp), content = {})
            Text(
                text = stringResource(if (available) R.string.donor_status_available else R.string.donor_status_unavailable),
                style = MaterialTheme.typography.labelMedium,
                color = fgColor,
            )
        }
    }
}

@Composable
fun BloodGroupSelector(
    selectedGroup: String,
    onSelect: (String) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        BLOOD_GROUPS.chunked(4).forEach { rowGroups ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                rowGroups.forEach { group ->
                    val isSelected = group == selectedGroup
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable(role = Role.RadioButton) { onSelect(group) }
                            .testTag("${testTagPrefix}_$group"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = group,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DonorFormFields(
    name: String,
    onNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    phone: String,
    onPhoneChange: (String) -> Unit,
    bloodGroup: String,
    onBloodGroupChange: (String) -> Unit,
    city: String,
    onCityChange: (String) -> Unit,
    allowPhoneVisible: Boolean,
    onAllowPhoneVisibleChange: (Boolean) -> Unit,
    errors: DonorFormErrors,
    enabled: Boolean,
    tagPrefix: String,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= 80) onNameChange(it) },
            label = { Text(stringResource(R.string.field_name_label)) },
            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = stringResource(R.string.cd_person_icon)) },
            isError = errors.nameErrorRes != null,
            supportingText = errors.nameErrorRes?.let { res -> { Text(stringResource(res)) } },
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_name_input"),
        )
        OutlinedTextField(
            value = email,
            onValueChange = { if (it.length <= 120) onEmailChange(it) },
            label = { Text(stringResource(R.string.field_email_label)) },
            leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = stringResource(R.string.cd_email_icon)) },
            isError = errors.emailErrorRes != null,
            supportingText = errors.emailErrorRes?.let { res -> { Text(stringResource(res)) } },
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_email_input"),
        )
        OutlinedTextField(
            value = phone,
            onValueChange = { raw -> onPhoneChange(raw.filter { it.isDigit() }.take(10)) },
            label = { Text(stringResource(R.string.field_phone_label)) },
            leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = stringResource(R.string.cd_phone_icon)) },
            isError = errors.phoneErrorRes != null,
            supportingText = errors.phoneErrorRes?.let { res -> { Text(stringResource(res)) } },
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_phone_input"),
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.field_blood_group_label), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            BloodGroupSelector(
                selectedGroup = bloodGroup,
                onSelect = { if (enabled) onBloodGroupChange(it) },
                testTagPrefix = "${tagPrefix}_group",
            )
            errors.bloodGroupErrorRes?.let { res ->
                Text(stringResource(res), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
        OutlinedTextField(
            value = city,
            onValueChange = { if (it.length <= 80) onCityChange(it) },
            label = { Text(stringResource(R.string.field_city_label)) },
            leadingIcon = { Icon(Icons.Outlined.LocationCity, contentDescription = stringResource(R.string.cd_city_icon)) },
            isError = errors.cityErrorRes != null,
            supportingText = errors.cityErrorRes?.let { res -> { Text(stringResource(res)) } },
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_city_input"),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable(enabled = enabled, role = Role.Checkbox) { onAllowPhoneVisibleChange(!allowPhoneVisible) }
                .testTag("${tagPrefix}_allow_phone_checkbox"),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.defaultMinSize(minHeight = 56.dp).padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                Checkbox(
                    checked = allowPhoneVisible,
                    onCheckedChange = null,
                    enabled = enabled,
                    colors = CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.primary,
                        checkmarkColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.field_allow_phone_label), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(stringResource(R.string.field_allow_phone_helper), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
