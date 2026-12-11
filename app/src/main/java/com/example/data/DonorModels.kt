package com.example.data

import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest

val BLOOD_GROUPS: List<String> = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")

private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
private val PHONE_REGEX = Regex("^[0-9]{10}$")
private val EMAIL_KEY_REGEX = Regex("^[a-f0-9]{64}$")

@Keep
@IgnoreExtraProperties
data class Donor(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val bloodGroup: String = "",
    val city: String = "",
    val cityNormalized: String = "",
    val available: Boolean = true,
    val allowPhoneVisible: Boolean = false,
    val contactPhone: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserPrivateProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val emailKey: String = "",
    val phone: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class CombinedDonorProfile(
    val donor: Donor,
    val privateProfile: UserPrivateProfile,
)

data class DonorFormErrors(
    val nameErrorRes: Int? = null,
    val emailErrorRes: Int? = null,
    val phoneErrorRes: Int? = null,
    val bloodGroupErrorRes: Int? = null,
    val cityErrorRes: Int? = null,
) {
    val isValid: Boolean
        get() = nameErrorRes == null &&
            emailErrorRes == null &&
            phoneErrorRes == null &&
            bloodGroupErrorRes == null &&
            cityErrorRes == null
}

data class NormalizedDonorInput(
    val name: String,
    val email: String,
    val emailKey: String,
    val phone: String,
    val bloodGroup: String,
    val city: String,
    val cityNormalized: String,
    val allowPhoneVisible: Boolean,
)

object DonorFormValidator {
    fun validate(
        name: String,
        email: String,
        phone: String,
        bloodGroup: String,
        city: String,
    ): DonorFormErrors {
        val trimmedName = name.trim()
        val trimmedEmail = email.trim()
        val digitsPhone = phone.trim()
        val trimmedCity = city.trim()

        return DonorFormErrors(
            nameErrorRes = when {
                trimmedName.isEmpty() -> R.string.err_name_required
                trimmedName.length !in 2..80 -> R.string.err_name_length
                else -> null
            },
            emailErrorRes = when {
                trimmedEmail.isEmpty() -> R.string.err_email_required
                trimmedEmail.length !in 5..120 || !EMAIL_REGEX.matches(trimmedEmail) -> R.string.err_email_invalid
                else -> null
            },
            phoneErrorRes = when {
                digitsPhone.isEmpty() -> R.string.err_phone_required
                !PHONE_REGEX.matches(digitsPhone) -> R.string.err_phone_invalid
                else -> null
            },
            bloodGroupErrorRes = if (bloodGroup !in BLOOD_GROUPS) R.string.err_blood_group_invalid else null,
            cityErrorRes = when {
                trimmedCity.isEmpty() -> R.string.err_city_required
                trimmedCity.length !in 2..80 -> R.string.err_city_length
                else -> null
            },
        )
    }

    fun normalizeOrThrow(
        name: String,
        email: String,
        phone: String,
        bloodGroup: String,
        city: String,
        allowPhoneVisible: Boolean,
    ): NormalizedDonorInput {
        val trimmedName = name.trim()
        val trimmedEmail = email.trim()
        val digitsPhone = phone.trim()
        val trimmedCity = city.trim()
        require(trimmedName.length in 2..80) { "Name must be between 2 and 80 characters." }
        require(trimmedEmail.length in 5..120 && EMAIL_REGEX.matches(trimmedEmail)) { "Enter a valid email address." }
        require(PHONE_REGEX.matches(digitsPhone)) { "Phone number must be exactly 10 digits." }
        require(bloodGroup in BLOOD_GROUPS) { "Select a valid blood group." }
        require(trimmedCity.length in 2..80) { "City must be between 2 and 80 characters." }

        val key = hashEmailKey(trimmedEmail)
        require(EMAIL_KEY_REGEX.matches(key)) { "Invalid email key." }
        return NormalizedDonorInput(
            name = trimmedName,
            email = trimmedEmail,
            emailKey = key,
            phone = digitsPhone,
            bloodGroup = bloodGroup,
            city = trimmedCity,
            cityNormalized = trimmedCity.lowercase(),
            allowPhoneVisible = allowPhoneVisible,
        )
    }
}

fun hashEmailKey(email: String): String {
    val normalized = email.trim().lowercase()
    val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
    return digest.joinToString(separator = "") { byte -> "%02x".format(byte) }
}

fun isValidEmailKey(key: String): Boolean = EMAIL_KEY_REGEX.matches(key)

fun formatPhoneNumber(digits: String): String {
    val clean = digits.filter { it.isDigit() }
    return if (clean.length == 10) {
        "${clean.substring(0, 3)}-${clean.substring(3, 6)}-${clean.substring(6, 10)}"
    } else {
        digits
    }
}
