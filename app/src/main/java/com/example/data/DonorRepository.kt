package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DuplicateEmailException : IllegalStateException("This email is already registered to another donor.")

class DonorRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireMatchingUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        require(uid.isNotBlank() && uid == expectedUserId) {
            "Signed-in user does not match requested profile."
        }
        return uid
    }

    private fun requireSignedInUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    fun observeMyDonorCard(userId: String): Flow<Donor?> = flow {
        val uid = requireMatchingUserId(userId)
        val path = "$COLLECTION_DONORS/$uid"
        emitAll(
            db.collection(COLLECTION_DONORS).document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(Donor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyPrivateProfile(userId: String): Flow<UserPrivateProfile?> = flow {
        val uid = requireMatchingUserId(userId)
        val path = "$COLLECTION_USERS/$uid"
        emitAll(
            db.collection(COLLECTION_USERS).document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserPrivateProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun searchDonors(bloodGroup: String, cityQuery: String): Result<List<Donor>> {
        val path = COLLECTION_DONORS
        return try {
            requireSignedInUserId()
            require(bloodGroup in BLOOD_GROUPS) { "Select a valid blood group." }
            val normalizedCity = cityQuery.trim().lowercase()
            val snapshot = db.collection(COLLECTION_DONORS)
                .whereEqualTo("bloodGroup", bloodGroup)
                .get()
                .await()

            val donors = snapshot.toObjects(Donor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { donor ->
                    normalizedCity.isEmpty() ||
                        donor.cityNormalized.contains(normalizedCity) ||
                        donor.city.contains(normalizedCity, ignoreCase = true)
                }
                .sortedWith(compareByDescending<Donor> { it.available }.thenBy { it.name.lowercase() })
            Result.success(donors)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun registerDonor(
        userId: String,
        name: String,
        email: String,
        phone: String,
        bloodGroup: String,
        city: String,
        allowPhoneVisible: Boolean,
    ): Result<Unit> {
        var path = "$COLLECTION_DONORS/$userId"
        return try {
            val uid = requireMatchingUserId(userId)
            val input = DonorFormValidator.normalizeOrThrow(name, email, phone, bloodGroup, city, allowPhoneVisible)
            val now = FieldValue.serverTimestamp()
            val emailRef = db.collection(COLLECTION_DONOR_EMAILS).document(input.emailKey)
            val userRef = db.collection(COLLECTION_USERS).document(uid)
            val donorRef = db.collection(COLLECTION_DONORS).document(uid)
            path = donorRef.path

            val batch = db.batch()
            batch.set(emailRef, mapOf<String, Any>("userId" to uid, "createdAt" to now))
            batch.set(
                userRef,
                mapOf<String, Any>(
                    "userId" to uid,
                    "email" to input.email,
                    "emailKey" to input.emailKey,
                    "phone" to input.phone,
                    "createdAt" to now,
                    "updatedAt" to now,
                )
            )
            batch.set(
                donorRef,
                mapOf<String, Any>(
                    "userId" to uid,
                    "name" to input.name,
                    "bloodGroup" to input.bloodGroup,
                    "city" to input.city,
                    "cityNormalized" to input.cityNormalized,
                    "available" to true,
                    "allowPhoneVisible" to input.allowPhoneVisible,
                    "contactPhone" to if (input.allowPhoneVisible) input.phone else "",
                    "createdAt" to now,
                    "updatedAt" to now,
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.CREATE, path)
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                Result.failure(DuplicateEmailException())
            } else {
                Result.failure(e)
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDonorProfile(
        current: CombinedDonorProfile,
        name: String,
        email: String,
        phone: String,
        bloodGroup: String,
        city: String,
        allowPhoneVisible: Boolean,
    ): Result<Unit> {
        val userId = current.donor.userId
        var path = "$COLLECTION_DONORS/$userId"
        var emailChanged = false
        return try {
            val uid = requireMatchingUserId(userId)
            val input = DonorFormValidator.normalizeOrThrow(name, email, phone, bloodGroup, city, allowPhoneVisible)
            val oldEmailKey = current.privateProfile.emailKey
            emailChanged = oldEmailKey != input.emailKey
            val now = FieldValue.serverTimestamp()

            val userRef = db.collection(COLLECTION_USERS).document(uid)
            val donorRef = db.collection(COLLECTION_DONORS).document(uid)
            path = donorRef.path

            val batch = db.batch()
            if (emailChanged) {
                if (isValidEmailKey(oldEmailKey)) {
                    batch.delete(db.collection(COLLECTION_DONOR_EMAILS).document(oldEmailKey))
                }
                batch.set(
                    db.collection(COLLECTION_DONOR_EMAILS).document(input.emailKey),
                    mapOf<String, Any>("userId" to uid, "createdAt" to now)
                )
                batch.update(
                    userRef,
                    mapOf<String, Any>(
                        "email" to input.email,
                        "emailKey" to input.emailKey,
                        "phone" to input.phone,
                        "updatedAt" to now,
                    )
                )
            } else {
                batch.update(userRef, mapOf<String, Any>("phone" to input.phone, "updatedAt" to now))
            }

            batch.update(
                donorRef,
                mapOf<String, Any>(
                    "name" to input.name,
                    "bloodGroup" to input.bloodGroup,
                    "city" to input.city,
                    "cityNormalized" to input.cityNormalized,
                    "allowPhoneVisible" to input.allowPhoneVisible,
                    "contactPhone" to if (input.allowPhoneVisible) input.phone else "",
                    "updatedAt" to now,
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            if (emailChanged && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                Result.failure(DuplicateEmailException())
            } else {
                Result.failure(e)
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAvailability(userId: String, available: Boolean): Result<Unit> {
        val path = "$COLLECTION_DONORS/$userId"
        return try {
            val uid = requireMatchingUserId(userId)
            db.collection(COLLECTION_DONORS).document(uid)
                .update(mapOf<String, Any>("available" to available, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDonorAccount(userId: String, emailKey: String?): Result<Unit> {
        val path = "$COLLECTION_DONORS/$userId"
        return try {
            val uid = requireMatchingUserId(userId)
            val batch = db.batch()
            batch.delete(db.collection(COLLECTION_DONORS).document(uid))
            batch.delete(db.collection(COLLECTION_USERS).document(uid))
            if (!emailKey.isNullOrBlank() && isValidEmailKey(emailKey)) {
                batch.delete(db.collection(COLLECTION_DONOR_EMAILS).document(emailKey))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private companion object {
        const val COLLECTION_DONORS = "donors"
        const val COLLECTION_USERS = "users"
        const val COLLECTION_DONOR_EMAILS = "donorEmails"
    }
}
