package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Donor
import com.example.data.formatPhoneNumber

@Composable
fun FindDonorsScreen(
    searchState: SearchUiState,
    currentUserId: String,
    onSelectBloodGroup: (String) -> Unit,
    onCityQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onToggleRevealContact: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val copiedMessage = stringResource(R.string.donor_phone_copied)

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.find_title), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text(stringResource(R.string.find_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item(key = "search_form") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.find_blood_group_label), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    BloodGroupSelector(selectedGroup = searchState.selectedBloodGroup, onSelect = onSelectBloodGroup, testTagPrefix = "search_group")

                    OutlinedTextField(
                        value = searchState.cityQuery,
                        onValueChange = { if (it.length <= 80) onCityQueryChange(it) },
                        label = { Text(stringResource(R.string.find_city_label)) },
                        placeholder = { Text(stringResource(R.string.find_city_placeholder)) },
                        leadingIcon = { Icon(Icons.Outlined.LocationOn, contentDescription = stringResource(R.string.cd_city_icon)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                        modifier = Modifier.fillMaxWidth().testTag("search_city_input"),
                    )

                    Button(
                        onClick = onSearch,
                        enabled = !searchState.isSearching,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("search_donors_button"),
                    ) {
                        if (searchState.isSearching) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(stringResource(R.string.find_searching), style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.find_search_button), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        if (searchState.errorMessage != null) {
            item(key = "error") {
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(searchState.errorMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(16.dp))
                }
            }
        } else if (!searchState.hasSearched && !searchState.isSearching) {
            item(key = "prompt") {
                EmptyInfoCard(Icons.Outlined.Search, stringResource(R.string.find_prompt_title), stringResource(R.string.find_prompt_body))
            }
        } else if (searchState.hasSearched && !searchState.isSearching && searchState.results.isEmpty()) {
            item(key = "empty") {
                val citySuffix = if (searchState.lastSearchedCity.isNotBlank()) {
                    stringResource(R.string.find_empty_city_suffix, searchState.lastSearchedCity)
                } else ""
                EmptyInfoCard(
                    Icons.Outlined.PersonSearch,
                    stringResource(R.string.find_empty_title),
                    stringResource(R.string.find_empty_body, searchState.lastSearchedBloodGroup, citySuffix),
                )
            }
        } else if (searchState.results.isNotEmpty()) {
            item(key = "count") {
                val countText = if (searchState.results.size == 1) {
                    stringResource(R.string.find_results_count_one)
                } else {
                    stringResource(R.string.find_results_count_many, searchState.results.size)
                }
                Text(countText, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            items(items = searchState.results, key = { it.id.ifBlank { it.userId } }) { donor ->
                val donorKey = donor.id.ifBlank { donor.userId }
                DonorResultCard(
                    donor = donor,
                    isCurrentUser = donor.userId == currentUserId,
                    isContactRevealed = donorKey in searchState.revealedDonorIds,
                    onContactClick = { onToggleRevealContact(donorKey) },
                    onCallClick = { phone -> context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) },
                    onCopyClick = { phone ->
                        clipboard.setText(AnnotatedString(phone))
                        onShowMessage(copiedMessage)
                    },
                )
            }
        }
    }
}

@Composable
private fun DonorResultCard(
    donor: Donor,
    isCurrentUser: Boolean,
    isContactRevealed: Boolean,
    onContactClick: () -> Unit,
    onCallClick: (String) -> Unit,
    onCopyClick: (String) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().testTag("donor_card_${donor.userId}"),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                BloodGroupBadge(bloodGroup = donor.bloodGroup, size = 54.dp)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(donor.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        if (isCurrentUser) {
                            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer) {
                                Text(stringResource(R.string.donor_you_tag), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = stringResource(R.string.cd_city_icon), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        Text(donor.city, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    AvailabilityPill(available = donor.available)
                }
            }

            if (isContactRevealed) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (donor.allowPhoneVisible && donor.contactPhone.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(formatPhoneNumber(donor.contactPhone), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onCopyClick(donor.contactPhone) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("copy_phone_${donor.userId}"),
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = stringResource(R.string.cd_copy_phone), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.donor_copy_button))
                            }
                            Button(
                                onClick = { onCallClick(donor.contactPhone) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("call_donor_${donor.userId}"),
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = stringResource(R.string.cd_call_donor), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.donor_call_button))
                            }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Lock, contentDescription = stringResource(R.string.cd_privacy_icon), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.donor_phone_hidden), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            OutlinedButton(
                onClick = onContactClick,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("contact_button_${donor.userId}"),
            ) {
                Text(
                    text = stringResource(if (isContactRevealed) R.string.donor_hide_contact_button else R.string.donor_contact_button),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun EmptyInfoCard(icon: ImageVector, title: String, body: String) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp)) {
            Icon(imageVector = icon, contentDescription = stringResource(R.string.cd_empty_search), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}
