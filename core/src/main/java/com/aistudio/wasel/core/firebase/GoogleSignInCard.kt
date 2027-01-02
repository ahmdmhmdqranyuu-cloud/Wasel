package com.aistudio.wasel.core.firebase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.aistudio.wasel.core.ui.components.Wasel3DCard
import com.aistudio.wasel.core.ui.components.Wasel3DIconBadge
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Reusable Firebase Authentication (Google Sign-In via Credential Manager) & Firestore sync card.
 * Degrades cleanly if the app module does not yet include its `google-services.json`.
 */
@Composable
fun FirebaseSyncCard(
    role: String,
    modifier: Modifier = Modifier,
    onSignedInUser: ((uid: String, email: String, name: String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val authManager = remember(context) { FirebaseAuthManager(context) }
    val syncRepo = remember(context) { FirestoreSyncRepository(context, authManager) }

    var isFirebaseReady by remember(context) { mutableStateOf(FirebaseSyncConfig.isInitialized(context)) }
    var userEmail by remember { mutableStateOf(authManager.currentUser()?.email.orEmpty()) }
    var userName by remember { mutableStateOf(authManager.currentUser()?.displayName.orEmpty()) }
    var userId by remember { mutableStateOf(authManager.currentUserId().orEmpty()) }
    var busy by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(authManager) {
        isFirebaseReady = FirebaseSyncConfig.isInitialized(context)
        authManager.authStateFlow().collectLatest { user ->
            userId = user?.uid.orEmpty()
            userEmail = user?.email.orEmpty()
            userName = user?.displayName.orEmpty()
        }
    }

    Wasel3DCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        elevation = 5.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Wasel3DIconBadge(
                    icon = when {
                        !isFirebaseReady -> Icons.Rounded.CloudOff
                        userId.isNotEmpty() -> Icons.Rounded.CloudDone
                        else -> Icons.Rounded.CloudSync
                    },
                    contentDescription = "حالة مزامنة Firebase",
                    accentColor = when {
                        !isFirebaseReady -> MaterialTheme.colorScheme.onSurfaceVariant
                        userId.isNotEmpty() -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.primary
                    },
                    size = 42.dp,
                    iconSize = 22.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("مزامنة Firebase السحابية", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = when {
                            !isFirebaseReady -> "غير مفعّلة في هذا التطبيق — أضف google-services.json لتفعيل المزامنة اللحظية"
                            userId.isNotEmpty() -> "متصل: ${userEmail.ifBlank { userName.ifBlank { userId } }}"
                            else -> "سجّل الدخول بحساب Google لمزامنة الطلبات والحالة مع Firestore"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            feedback?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (isFirebaseReady) {
                if (userId.isEmpty()) {
                    Button(
                        onClick = {
                            busy = true
                            feedback = null
                            scope.launch {
                                val res = authManager.signInWithGoogle(context)
                                res.onSuccess { user ->
                                    syncRepo.syncUserProfile(
                                        name = user.displayName ?: "مستخدم واصل",
                                        email = user.email.orEmpty(),
                                        phone = user.phoneNumber.orEmpty(),
                                        role = role,
                                    )
                                    onSignedInUser?.invoke(user.uid, user.email.orEmpty(), user.displayName.orEmpty())
                                    feedback = "تم تفعيل المزامنة السحابية بنجاح"
                                }.onFailure { err ->
                                    feedback = if (err is GetCredentialCancellationException) {
                                        "تم إلغاء تسجيل الدخول"
                                    } else {
                                        err.localizedMessage ?: "تعذر تسجيل الدخول عبر Google"
                                    }
                                }
                                busy = false
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("firebase_google_signin_button"),
                    ) {
                        Text(if (busy) "جاري الاتصال..." else "تسجيل الدخول عبر Google للمزامنة")
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            busy = true
                            scope.launch {
                                authManager.signOut()
                                feedback = "تم فصل حساب المزامنة السحابية"
                                busy = false
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("firebase_google_signout_button"),
                    ) {
                        Text("فصل حساب Google")
                    }
                }
            }
        }
    }
}
