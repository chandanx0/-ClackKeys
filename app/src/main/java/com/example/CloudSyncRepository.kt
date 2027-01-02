package com.example

import android.content.Context
import androidx.annotation.Keep
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Synced non-sensitive ClackKeys keyboard preferences stored under:
 * /users/{userId}/settings/{settingId}
 *
 * Keystrokes, clipboard contents, emojis, and passwords are never synced to Firestore.
 */
@Keep
@IgnoreExtraProperties
data class CloudKeyboardSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val themeId: String = TypewriterThemeId.MINIMAL_CHROME.storageKey,
    val soundPack: String = SoundPack.CLASSIC_TYPEWRITER.storageKey,
    val volume: Double = 0.80,
    val hapticStrength: String = HapticStrength.MEDIUM.storageKey,
    val showMechanicalLevers: Boolean = true,
    val keyboardHeightDp: Double = KeyboardSettings.DEFAULT_HEIGHT_DP.toDouble(),
    val oneHandedSide: String = OneHandedSide.OFF.storageKey,
    val floatingMode: Boolean = false,
    val languageLayout: String = KeyboardLanguageLayout.EN_QWERTY.storageKey,
    val pinnedShortcuts: List<String> = ToolbarShortcut.defaultPinned.map { it.storageKey },
    val autofillStripEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Sign in with Google to access Cloud Sync.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Signed-in account changed; please try again.")
        }
        return uid
    }

    private fun settingsDocRef(userId: String, settingId: String = DEFAULT_SETTING_ID) =
        db.collection("users").document(userId).collection("settings").document(settingId)

    /**
     * Observes the authenticated user's synced keyboard preferences in real time.
     * Uses ServerTimestampBehavior.ESTIMATE so local pending writes never emit null timestamps.
     */
    fun observeSettings(
        userId: String,
        settingId: String = DEFAULT_SETTING_ID,
    ): Flow<CloudKeyboardSettings?> = flow {
        val uid = requireUserId(expectedUserId = userId)
        val docRef = settingsDocRef(uid, settingId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            CloudKeyboardSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    /**
     * Saves non-sensitive keyboard preferences to Firestore.
     * Uses a transaction so initial creates write immutable createdAt while subsequent updates
     * preserve createdAt and only mutate allowed fields.
     */
    suspend fun saveSettings(
        userId: String,
        settings: KeyboardSettings,
        settingId: String = DEFAULT_SETTING_ID,
    ): Result<Unit> {
        var docPath = "users/$userId/settings/$settingId"
        return try {
            val uid = requireUserId(expectedUserId = userId)
            require(VALID_ID_REGEX.matches(settingId)) { "Invalid settings profile ID." }
            val docRef = settingsDocRef(uid, settingId)
            docPath = docRef.path

            val sanitizedVolume = settings.volume.toDouble().coerceIn(0.0, 1.0)
            val sanitizedHeight = settings.keyboardHeightDp.toDouble().coerceIn(
                KeyboardSettings.MIN_HEIGHT_DP.toDouble(),
                KeyboardSettings.MAX_HEIGHT_DP.toDouble(),
            )
            val sanitizedShortcuts = settings.pinnedShortcuts
                .map { it.storageKey }
                .distinct()
                .take(ToolbarShortcut.MAX_PINNED_COUNT)
                .ifEmpty { ToolbarShortcut.defaultPinned.map { it.storageKey } }

            db.runTransaction { transaction ->
                val existing = transaction.get(docRef)
                if (!existing.exists()) {
                    val createPayload = mapOf(
                        "userId" to uid,
                        "themeId" to settings.themeId.storageKey,
                        "soundPack" to settings.soundPack.storageKey,
                        "volume" to sanitizedVolume,
                        "hapticStrength" to settings.hapticStrength.storageKey,
                        "showMechanicalLevers" to settings.showMechanicalLevers,
                        "keyboardHeightDp" to sanitizedHeight,
                        "oneHandedSide" to settings.oneHandedSide.storageKey,
                        "floatingMode" to settings.floatingMode,
                        "languageLayout" to settings.languageLayout.storageKey,
                        "pinnedShortcuts" to sanitizedShortcuts,
                        "autofillStripEnabled" to settings.autofillStripEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    transaction.set(docRef, createPayload)
                } else {
                    val updatePayload = mapOf(
                        "themeId" to settings.themeId.storageKey,
                        "soundPack" to settings.soundPack.storageKey,
                        "volume" to sanitizedVolume,
                        "hapticStrength" to settings.hapticStrength.storageKey,
                        "showMechanicalLevers" to settings.showMechanicalLevers,
                        "keyboardHeightDp" to sanitizedHeight,
                        "oneHandedSide" to settings.oneHandedSide.storageKey,
                        "floatingMode" to settings.floatingMode,
                        "languageLayout" to settings.languageLayout.storageKey,
                        "pinnedShortcuts" to sanitizedShortcuts,
                        "autofillStripEnabled" to settings.autofillStripEnabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    transaction.update(docRef, updatePayload)
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Deletes the user's cloud backup document.
     */
    suspend fun deleteSettings(
        userId: String,
        settingId: String = DEFAULT_SETTING_ID,
    ): Result<Unit> {
        var docPath = "users/$userId/settings/$settingId"
        return try {
            val uid = requireUserId(expectedUserId = userId)
            require(VALID_ID_REGEX.matches(settingId)) { "Invalid settings profile ID." }
            val docRef = settingsDocRef(uid, settingId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val DEFAULT_SETTING_ID = "default"
        private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
    }
}
