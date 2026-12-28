package com.northfield.policyscope.data.sync

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.northfield.policyscope.BuildConfig
import com.northfield.policyscope.domain.model.PolicyProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed class CloudSyncResult {
    data class Success(val email: String, val syncedCount: Int, val epochMs: Long) : CloudSyncResult()
    data class Unavailable(val reason: String) : CloudSyncResult()
    data class Error(val message: String) : CloudSyncResult()
}

class CloudSyncRepository(
    private val context: Context,
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun isFirebaseConfigured(): Boolean =
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    fun currentSignedInEmail(): String? {
        if (!isFirebaseConfigured()) return null
        return runCatching {
            val auth = FirebaseAuth.getInstance().apply {
                setTenantId(BuildConfig.FIREBASE_TENANT_ID)
            }
            auth.currentUser?.email
        }.getOrNull()
    }

    suspend fun signInWithGoogle(activityContext: Context): CloudSyncResult =
        withContext(Dispatchers.IO) {
            if (!isFirebaseConfigured()) {
                return@withContext CloudSyncResult.Unavailable(
                    "Cloud binder sync requires Play Firebase configuration.",
                )
            }
            val webClientId = resolveWebClientId()
            if (webClientId.isBlank()) {
                return@withContext CloudSyncResult.Unavailable(
                    "Google OAuth web client ID is not configured yet; using local offline binder.",
                )
            }

            runCatching {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                val credentialManager = CredentialManager.create(activityContext)
                val response = credentialManager.getCredential(activityContext, request)
                val googleCred = GoogleIdTokenCredential.createFrom(response.credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)

                val auth = FirebaseAuth.getInstance().apply {
                    setTenantId(BuildConfig.FIREBASE_TENANT_ID)
                }
                val result = auth.signInWithCredential(firebaseCred).await()
                val email = result.user?.email ?: googleCred.id
                CloudSyncResult.Success(email = email, syncedCount = 0, epochMs = System.currentTimeMillis())
            }.getOrElse { err ->
                CloudSyncResult.Error(err.localizedMessage ?: "Sign-in canceled or unavailable.")
            }
        }

    suspend fun syncPoliciesToFirestore(policies: List<PolicyProfile>): CloudSyncResult =
        withContext(Dispatchers.IO) {
            if (!isFirebaseConfigured()) {
                return@withContext CloudSyncResult.Unavailable("Offline mode: policies saved locally in Room.")
            }
            val auth = runCatching {
                FirebaseAuth.getInstance().apply {
                    setTenantId(BuildConfig.FIREBASE_TENANT_ID)
                }
            }.getOrNull() ?: return@withContext CloudSyncResult.Unavailable("Firebase Auth unavailable.")

            val user = auth.currentUser
                ?: return@withContext CloudSyncResult.Unavailable("Sign in with Google to sync household binder.")

            runCatching {
                val db = FirebaseFirestore.getInstance(
                    FirebaseApp.getInstance(),
                    BuildConfig.FIRESTORE_DATABASE_ID,
                )
                val now = System.currentTimeMillis()
                val batch = db.batch()
                val collectionRef = db.collection("users")
                    .document(user.uid)
                    .collection("records")
                    .document("policy_profiles")
                    .collection("items")

                for (policy in policies.take(25)) {
                    val docRef = collectionRef.document(policy.id)
                    val payload = mapOf(
                        "id" to policy.id,
                        "carrierName" to policy.carrierName,
                        "policyNumber" to policy.policyNumber,
                        "category" to policy.category.name,
                        "annualPremiumUsd" to policy.annualPremiumUsd,
                        "payloadJson" to json.encodeToString(policy),
                        "updatedAtEpochMs" to now,
                    )
                    batch.set(docRef, payload)
                }

                val backupRef = db.collection("users")
                    .document(user.uid)
                    .collection("backups")
                    .document("latest_binder")
                batch.set(
                    backupRef,
                    mapOf(
                        "count" to policies.size,
                        "updatedAtEpochMs" to now,
                    ),
                )
                batch.commit().await()
                CloudSyncResult.Success(
                    email = user.email ?: "Signed-in User",
                    syncedCount = policies.size,
                    epochMs = now,
                )
            }.getOrElse { err ->
                CloudSyncResult.Error(err.localizedMessage ?: "Firestore sync failed.")
            }
        }

    fun signOut() {
        if (!isFirebaseConfigured()) return
        runCatching {
            FirebaseAuth.getInstance().apply {
                setTenantId(BuildConfig.FIREBASE_TENANT_ID)
            }.signOut()
        }
    }

    private fun resolveWebClientId(): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) {
            return BuildConfig.GOOGLE_WEB_CLIENT_ID
        }
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId) else ""
    }
}
