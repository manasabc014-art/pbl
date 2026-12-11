package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.BLOOD_GROUPS
import com.example.data.CombinedDonorProfile
import com.example.data.Donor
import com.example.data.DonorRepository
import com.example.data.DuplicateEmailException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class SearchUiState(
    val selectedBloodGroup: String = BLOOD_GROUPS.first(),
    val cityQuery: String = "",
    val hasSearched: Boolean = false,
    val lastSearchedBloodGroup: String = BLOOD_GROUPS.first(),
    val lastSearchedCity: String = "",
    val isSearching: Boolean = false,
    val results: List<Donor> = emptyList(),
    val errorMessage: String? = null,
    val revealedDonorIds: Set<String> = emptySet(),
)

data class ActionUiState(
    val isSubmitting: Boolean = false,
    val feedbackMessageRes: Int? = null,
    val errorMessage: String? = null,
    val errorMessageRes: Int? = null,
)

class BloodLinkViewModel(
    private val repository: DonorRepository,
    val currentUserId: String,
    val accountName: String,
    val accountEmail: String,
) : ViewModel() {

    val profileState: StateFlow<UiState<CombinedDonorProfile?>> = combine(
        repository.observeMyDonorCard(currentUserId),
        repository.observeMyPrivateProfile(currentUserId),
    ) { donor, privateProfile ->
        if (donor != null && privateProfile != null) {
            UiState.Success(CombinedDonorProfile(donor = donor, privateProfile = privateProfile))
        } else {
            UiState.Success(null)
        } as UiState<CombinedDonorProfile?>
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing donor profile", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Unable to load your donor profile."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _actionState = MutableStateFlow(ActionUiState())
    val actionState: StateFlow<ActionUiState> = _actionState.asStateFlow()

    fun updateSelectedBloodGroup(bloodGroup: String) {
        if (bloodGroup in BLOOD_GROUPS) {
            _searchState.update { it.copy(selectedBloodGroup = bloodGroup, errorMessage = null) }
        }
    }

    fun updateCityQuery(city: String) {
        _searchState.update { it.copy(cityQuery = city, errorMessage = null) }
    }

    fun searchDonors() {
        val current = _searchState.value
        val bloodGroup = current.selectedBloodGroup
        val city = current.cityQuery.trim()
        viewModelScope.launch {
            _searchState.update { it.copy(isSearching = true, errorMessage = null, revealedDonorIds = emptySet()) }
            repository.searchDonors(bloodGroup, city).fold(
                onSuccess = { donors ->
                    _searchState.update {
                        it.copy(
                            hasSearched = true,
                            lastSearchedBloodGroup = bloodGroup,
                            lastSearchedCity = city,
                            isSearching = false,
                            results = donors,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _searchState.update {
                        it.copy(
                            hasSearched = true,
                            lastSearchedBloodGroup = bloodGroup,
                            lastSearchedCity = city,
                            isSearching = false,
                            results = emptyList(),
                            errorMessage = error.localizedMessage ?: "Unable to search donors right now.",
                        )
                    }
                },
            )
        }
    }

    fun toggleRevealContact(donorId: String) {
        _searchState.update { state ->
            val updated = if (donorId in state.revealedDonorIds) state.revealedDonorIds - donorId else state.revealedDonorIds + donorId
            state.copy(revealedDonorIds = updated)
        }
    }

    fun registerDonor(
        name: String,
        email: String,
        phone: String,
        bloodGroup: String,
        city: String,
        allowPhoneVisible: Boolean,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _actionState.value = ActionUiState(isSubmitting = true)
            repository.registerDonor(currentUserId, name, email, phone, bloodGroup, city, allowPhoneVisible).fold(
                onSuccess = {
                    _actionState.value = ActionUiState(feedbackMessageRes = R.string.register_success)
                    onSuccess()
                },
                onFailure = { _actionState.value = mapActionError(it) },
            )
        }
    }

    fun updateProfile(
        current: CombinedDonorProfile,
        name: String,
        email: String,
        phone: String,
        bloodGroup: String,
        city: String,
        allowPhoneVisible: Boolean,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _actionState.value = ActionUiState(isSubmitting = true)
            repository.updateDonorProfile(current, name, email, phone, bloodGroup, city, allowPhoneVisible).fold(
                onSuccess = {
                    _actionState.value = ActionUiState(feedbackMessageRes = R.string.dashboard_update_success)
                    onSuccess()
                },
                onFailure = { _actionState.value = mapActionError(it) },
            )
        }
    }

    fun toggleAvailability(available: Boolean) {
        viewModelScope.launch {
            _actionState.value = ActionUiState(isSubmitting = true)
            repository.toggleAvailability(currentUserId, available).fold(
                onSuccess = { _actionState.value = ActionUiState(feedbackMessageRes = R.string.dashboard_status_updated) },
                onFailure = { _actionState.value = mapActionError(it) },
            )
        }
    }

    fun deleteAccount(emailKey: String?, onDeleted: () -> Unit) {
        viewModelScope.launch {
            _actionState.value = ActionUiState(isSubmitting = true)
            repository.deleteDonorAccount(currentUserId, emailKey).fold(
                onSuccess = {
                    _actionState.value = ActionUiState(feedbackMessageRes = R.string.dashboard_deleted_success)
                    onDeleted()
                },
                onFailure = { _actionState.value = mapActionError(it) },
            )
        }
    }

    fun clearFeedback() {
        _actionState.update { it.copy(feedbackMessageRes = null, errorMessage = null, errorMessageRes = null) }
    }

    private fun mapActionError(error: Throwable): ActionUiState = when (error) {
        is DuplicateEmailException -> ActionUiState(errorMessageRes = R.string.err_email_taken)
        else -> ActionUiState(
            errorMessage = error.localizedMessage,
            errorMessageRes = if (error.localizedMessage.isNullOrBlank()) R.string.err_generic else null,
        )
    }

    private companion object {
        const val TAG = "BloodLinkVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
