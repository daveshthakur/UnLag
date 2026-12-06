package com.example.cloud

import com.example.data.model.Badge
import com.example.data.model.UserPcConfig
import com.example.ui.theme.AppThemeMode
import com.example.util.AppLanguage
import com.example.util.SecuritySanitizer
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * UID-scoped Firestore repository syncing the authenticated user's PC rig,
 * preferences, badges, and My Wins FPS records to the provisioned Firestore database.
 */
class CloudAccountRepository(
    private val firestore: FirebaseFirestore,
    private val userId: String
) {
    private fun requireUserId(): String =
        userId.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("CloudAccountRepository requires a non-blank authenticated UID")

    private fun userDocRef() = firestore.collection("users").document(requireUserId())
    private fun winsCollectionRef() = userDocRef().collection("wins")

    fun observeProfile(): Flow<UserAccountProfile?> {
        val uid = requireUserId()
        val path = "users/$uid"
        return userDocRef()
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        UserAccountProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                val firestoreEx = e as? FirebaseFirestoreException
                    ?: e.cause as? FirebaseFirestoreException
                handleFirestoreError(firestoreEx ?: e, OperationType.GET, path)
                throw e
            }
    }

    fun observeWins(): Flow<List<CloudWinRecord>> {
        val uid = requireUserId()
        val path = "users/$uid/wins"
        return winsCollectionRef()
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .snapshots()
            .map { querySnapshot ->
                querySnapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CloudWinRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                val firestoreEx = e as? FirebaseFirestoreException
                    ?: e.cause as? FirebaseFirestoreException
                handleFirestoreError(firestoreEx ?: e, OperationType.LIST, path)
                throw e
            }
    }

    suspend fun upsertProfile(
        displayName: String,
        email: String,
        pcConfig: UserPcConfig,
        themeMode: AppThemeMode,
        appLanguage: AppLanguage,
        calibrationCompleted: Boolean,
        disclaimerDismissed: Boolean,
        shortcutPromptDismissed: Boolean,
        unlockedBadges: Set<Badge>,
        loadoutsCopiedCount: Int
    ): Result<Unit> {
        val uid = requireUserId()
        val path = "users/$uid"
        val safeDisplayName = SecuritySanitizer.sanitizeSingleLineInput(displayName, 80)
        val safeEmail = SecuritySanitizer.sanitizeSingleLineInput(email, 160)
        val safeGpuSeries = SecuritySanitizer.sanitizeSingleLineInput(pcConfig.gpuSeries, 40)
            .ifBlank { "RTX 30 Series" }
        val safeGpuModel = SecuritySanitizer.sanitizeSingleLineInput(pcConfig.gpuModel, 64)
            .ifBlank { "GeForce RTX 3060" }
        val safeResolution = if (pcConfig.resolution in listOf("1080p", "1440p", "4K")) {
            pcConfig.resolution
        } else {
            "1080p"
        }
        val safeBadges = unlockedBadges.map { it.id }.distinct().take(20)
        val safeLoadoutsCount = loadoutsCopiedCount.coerceIn(0, 100_000)

        return try {
            val docRef = userDocRef()
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updatePayload = hashMapOf<String, Any>(
                    "displayName" to safeDisplayName,
                    "email" to safeEmail,
                    "gpuSeries" to safeGpuSeries,
                    "gpuModel" to safeGpuModel,
                    "vramGb" to pcConfig.vramGb.coerceIn(2, 64),
                    "cpuTier" to pcConfig.cpuTier.name,
                    "ramGb" to pcConfig.ramGb.coerceIn(4, 256),
                    "resolution" to safeResolution,
                    "targetFps" to pcConfig.targetFps.coerceIn(30, 360),
                    "presetMode" to pcConfig.presetMode.name,
                    "themeMode" to themeMode.name,
                    "appLanguage" to appLanguage.name,
                    "calibrationCompleted" to calibrationCompleted,
                    "disclaimerDismissed" to disclaimerDismissed,
                    "shortcutPromptDismissed" to shortcutPromptDismissed,
                    "unlockedBadgeIds" to safeBadges,
                    "loadoutsCopiedCount" to safeLoadoutsCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = hashMapOf<String, Any>(
                    "uid" to uid,
                    "displayName" to safeDisplayName,
                    "email" to safeEmail,
                    "gpuSeries" to safeGpuSeries,
                    "gpuModel" to safeGpuModel,
                    "vramGb" to pcConfig.vramGb.coerceIn(2, 64),
                    "cpuTier" to pcConfig.cpuTier.name,
                    "ramGb" to pcConfig.ramGb.coerceIn(4, 256),
                    "resolution" to safeResolution,
                    "targetFps" to pcConfig.targetFps.coerceIn(30, 360),
                    "presetMode" to pcConfig.presetMode.name,
                    "themeMode" to themeMode.name,
                    "appLanguage" to appLanguage.name,
                    "calibrationCompleted" to calibrationCompleted,
                    "disclaimerDismissed" to disclaimerDismissed,
                    "shortcutPromptDismissed" to shortcutPromptDismissed,
                    "unlockedBadgeIds" to safeBadges,
                    "loadoutsCopiedCount" to safeLoadoutsCount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addWin(
        gameTitle: String,
        fpsBefore: Int?,
        fpsAfter: Int?
    ): Result<Unit> {
        val uid = requireUserId()
        val path = "users/$uid/wins"
        val cleanTitle = SecuritySanitizer.sanitizeSingleLineInput(
            gameTitle,
            SecuritySanitizer.MAX_GAME_TITLE_LENGTH
        ).ifBlank { "Unknown Game" }
        val cleanBefore = fpsBefore?.takeIf { it in 1..SecuritySanitizer.MAX_FPS_INPUT }
        val cleanAfter = fpsAfter?.takeIf { it in 1..SecuritySanitizer.MAX_FPS_INPUT }

        val rawMap = mapOf<String, Any?>(
            "userId" to uid,
            "gameTitle" to cleanTitle,
            "fpsBefore" to cleanBefore,
            "fpsAfter" to cleanAfter,
            "createdAt" to FieldValue.serverTimestamp()
        )
        val payload = rawMap.filterValues { it != null }.mapValues { it.value as Any }

        return try {
            winsCollectionRef().add(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllCloudData(): Result<Unit> {
        val uid = requireUserId()
        val path = "users/$uid"
        return try {
            val winsSnapshot = winsCollectionRef().get().await()
            if (!winsSnapshot.isEmpty) {
                val batch = firestore.batch()
                winsSnapshot.documents.forEach { doc ->
                    batch.delete(doc.reference)
                }
                batch.commit().await()
            }
            userDocRef().delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
