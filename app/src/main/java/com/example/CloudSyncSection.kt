package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NeuButtonStyle
import com.example.ui.theme.NeuTheme
import com.example.ui.theme.NeumorphicButton
import com.example.ui.theme.NeumorphicCard
import com.example.ui.theme.NeumorphicIconBadge
import com.example.ui.theme.NeumorphicInsetWell
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"
private const val CLOUD_VM_TAG = "CloudSyncVM"

sealed interface CloudSyncUiState {
    data object Loading : CloudSyncUiState
    data class Ready(val settings: CloudKeyboardSettings?) : CloudSyncUiState
    data class Error(val message: String) : CloudSyncUiState
}

class CloudSyncViewModel(
    private val repository: CloudSyncRepository,
    private val currentUserId: String,
) : ViewModel() {

    val cloudState: StateFlow<CloudSyncUiState> = repository.observeSettings(currentUserId)
        .map<CloudKeyboardSettings?, CloudSyncUiState> { CloudSyncUiState.Ready(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(CLOUD_VM_TAG, "Error observing cloud settings", rootError)
            emit(CloudSyncUiState.Error(rootError.localizedMessage ?: "Failed to sync cloud backup."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CloudSyncUiState.Loading,
        )

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun backupSettings(settings: KeyboardSettings) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            _statusMessage.value = null
            val result = repository.saveSettings(currentUserId, settings)
            _statusMessage.value = if (result.isSuccess) {
                "Preferences backed up to cloud."
            } else {
                "Backup failed: ${result.exceptionOrNull()?.localizedMessage ?: "Please try again."}"
            }
            _isBusy.value = false
        }
    }

    fun deleteBackup() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            _statusMessage.value = null
            val result = repository.deleteSettings(currentUserId)
            _statusMessage.value = if (result.isSuccess) {
                "Cloud backup deleted."
            } else {
                "Delete failed: ${result.exceptionOrNull()?.localizedMessage ?: "Please try again."}"
            }
            _isBusy.value = false
        }
    }

    fun notifyRestored(themeName: String) {
        _statusMessage.value = "Restored cloud preferences ($themeName)."
    }
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

private fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit,
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign-in failed.")
        }
    }
}

private fun signOutFromCloud(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onComplete: () -> Unit,
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onComplete()
            }
        }
    }
}

/**
 * Auth-gated Cloud Backup & Sync card.
 * The keyboard IME remains fully functional offline when signed out; Firestore reads/writes
 * only start after Google Sign-In succeeds.
 */
@Composable
fun CloudSyncSection(
    localSettings: KeyboardSettings,
    preferences: KeyboardPreferences,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var authError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    authError = null
                },
                onUnauthenticated = {},
            )
        }
    }

    val user = currentUser
    if (user == null) {
        CloudSyncSignedOutCard(
            errorMessage = authError,
            onSignInStart = { authError = null },
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
                authError = null
            },
            onAuthError = { authError = it },
            credentialManager = credentialManager,
        )
    } else {
        key(user.uid) {
            val viewModel: CloudSyncViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        CloudSyncViewModel(
                            repository = CloudSyncRepository(db),
                            currentUserId = user.uid,
                        )
                    }
                },
            )
            CloudSyncSignedInCard(
                user = user,
                localSettings = localSettings,
                preferences = preferences,
                viewModel = viewModel,
                onSignOut = {
                    signOutFromCloud(credentialManager, scope) {
                        currentUser = null
                        authError = null
                    }
                },
            )
        }
    }
}

@Composable
private fun CloudSyncSignedOutCard(
    errorMessage: String?,
    onSignInStart: () -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    credentialManager: CredentialManager,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }

    val neu = NeuTheme.colors

    NeumorphicCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                NeumorphicIconBadge(size = 42.dp, cornerRadius = 14.dp, inset = true) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = neu.muted,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.cloud_sync_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = neu.ink,
                    )
                    Text(
                        text = stringResource(R.string.cloud_sync_privacy_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.muted,
                    )
                }
            }

            if (errorMessage != null) {
                NeumorphicInsetWell(
                    cornerRadius = 12.dp,
                    fillColor = neu.crimsonSoft,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = neu.crimsonBottom,
                    )
                }
            }

            NeumorphicButton(
                onClick = {
                    onSignInStart()
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            onAuthError(msg)
                        },
                        onAuthCancelled = {
                            isLoading = false
                        },
                    )
                },
                enabled = !isLoading,
                style = NeuButtonStyle.PRIMARY_CRIMSON,
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("google_sign_in_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = stringResource(R.string.btn_sign_in_google),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }
}

@Composable
private fun CloudSyncSignedInCard(
    user: FirebaseUser,
    localSettings: KeyboardSettings,
    preferences: KeyboardPreferences,
    viewModel: CloudSyncViewModel,
    onSignOut: () -> Unit,
) {
    val neu = NeuTheme.colors
    val cloudState by viewModel.cloudState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    val dateFormatter = remember {
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
    }

    NeumorphicCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    NeumorphicIconBadge(
                        size = 42.dp,
                        cornerRadius = 14.dp,
                        accentTop = neu.mintSoft,
                        accentBottom = neu.mintSoft,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = neu.mint,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = user.displayName ?: user.email ?: "Signed In",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = neu.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = user.email ?: stringResource(R.string.cloud_sync_privacy_note),
                            style = MaterialTheme.typography.labelMedium,
                            color = neu.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                NeumorphicButton(
                    onClick = onSignOut,
                    style = NeuButtonStyle.RAISED,
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("cloud_sign_out_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = neu.muted,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.btn_sign_out),
                        style = MaterialTheme.typography.labelMedium,
                        color = neu.muted,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(neu.divider.copy(alpha = 0.75f)),
            )

            when (val state = cloudState) {
                CloudSyncUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = neu.crimsonTop,
                        )
                        Text(
                            text = "Checking cloud backup…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = neu.muted,
                        )
                    }
                }
                is CloudSyncUiState.Error -> {
                    NeumorphicInsetWell(
                        cornerRadius = 12.dp,
                        fillColor = neu.crimsonSoft,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = neu.crimsonBottom,
                        )
                    }
                }
                is CloudSyncUiState.Ready -> {
                    val saved = state.settings
                    if (saved == null) {
                        Text(
                            text = "No cloud backup yet. Save your current theme, sound, haptic, and toolbar settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = neu.muted,
                        )
                    } else {
                        val themeLabel = TypewriterThemes.byId(TypewriterThemeId.fromKey(saved.themeId)).displayName
                        val soundLabel = SoundPack.fromKey(saved.soundPack).label
                        val updatedDate = (saved.updatedAt ?: saved.createdAt)?.toDate()
                        val updatedText = updatedDate?.let { dateFormatter.format(it) } ?: "Just now"
                        NeumorphicInsetWell(
                            cornerRadius = 14.dp,
                            depth = 2.5.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Last backup: $updatedText",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = neu.ink,
                                )
                                Text(
                                    text = "$themeLabel • $soundLabel • ${saved.keyboardHeightDp.toInt()} dp",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = neu.muted,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        NeumorphicButton(
                            onClick = { viewModel.backupSettings(localSettings) },
                            enabled = !isBusy,
                            style = NeuButtonStyle.PRIMARY_CRIMSON,
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cloud_backup_button"),
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_backup_now), maxLines = 1, style = MaterialTheme.typography.labelLarge)
                        }

                        if (saved != null) {
                            NeumorphicButton(
                                onClick = {
                                    scope.launch {
                                        preferences.applyCloudSettings(saved)
                                        val themeLabel = TypewriterThemes.byId(
                                            TypewriterThemeId.fromKey(saved.themeId)
                                        ).displayName
                                        viewModel.notifyRestored(themeLabel)
                                    }
                                },
                                enabled = !isBusy,
                                style = NeuButtonStyle.RAISED,
                                cornerRadius = 14.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cloud_restore_button"),
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.btn_restore_backup), maxLines = 1, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    if (saved != null) {
                        NeumorphicButton(
                            onClick = { viewModel.deleteBackup() },
                            enabled = !isBusy,
                            style = NeuButtonStyle.RAISED,
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cloud_delete_backup_button"),
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = neu.crimsonBottom,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_delete_backup),
                                color = neu.crimsonBottom,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            if (statusMessage != null) {
                Text(
                    text = statusMessage!!,
                    style = MaterialTheme.typography.labelMedium,
                    color = neu.crimsonBottom,
                )
            }

            Text(
                text = stringResource(R.string.cloud_sync_privacy_note),
                style = MaterialTheme.typography.labelSmall,
                color = neu.muted,
            )
        }
    }
}
