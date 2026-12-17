package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun normalizePhoneNumber(rawInput: String): String {
    val cleaned = rawInput.trim().replace(Regex("[\\s\\-()]"), "")
    if (cleaned.isEmpty()) return ""
    return when {
        cleaned.startsWith("+") -> "+" + cleaned.drop(1).filter { it.isDigit() }
        cleaned.startsWith("00") -> "+" + cleaned.drop(2).filter { it.isDigit() }
        cleaned.startsWith("03") && cleaned.length == 11 -> "+92" + cleaned.drop(1)
        cleaned.startsWith("92") && cleaned.length >= 11 -> "+$cleaned"
        else -> "+" + cleaned.filter { it.isDigit() }
    }
}

fun isValidE164Phone(normalized: String): Boolean =
    Regex("^\\+[1-9]\\d{6,14}$").matches(normalized)

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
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

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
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
                onAuthError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Google Sign-In failed")
        }
    }
}

fun onFacebookSignInClicked(
    context: Context,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit,
    scope: CoroutineScope,
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Facebook Sign-In without an Activity context")
        return
    }
    val auth = Firebase.auth
    val provider = OAuthProvider.newBuilder("facebook.com")
        .setScopes(listOf("public_profile", "email"))
        .build()

    scope.launch {
        try {
            val pending = auth.pendingAuthResult
            if (pending != null) {
                pending.await()
            } else {
                auth.startActivityForSignInWithProvider(activity, provider).await()
            }
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            val code = e.errorCode
            val msg = e.localizedMessage.orEmpty()
            Log.w("Auth", "Facebook Sign-In error ($code): $msg", e)
            if (code.contains("CANCEL", ignoreCase = true) || msg.contains("cancel", ignoreCase = true)) {
                onAuthCancelled()
            } else {
                onAuthError(
                    "Facebook login ke liye Firebase Console -> Authentication -> Sign-in method me Facebook provider enable aur configure karein (ya Google / Phone se sign in karein)."
                )
            }
        } catch (e: Exception) {
            val msg = e.localizedMessage.orEmpty()
            Log.e("Auth", "Facebook Sign-In failed: $msg", e)
            if (msg.contains("cancel", ignoreCase = true)) {
                onAuthCancelled()
            } else {
                onAuthError(
                    "Facebook login is waqt available nahi: Firebase Console me Facebook provider configure karein, ya Google se continue karein."
                )
            }
        }
    }
}

fun startPhoneVerification(
    context: Context,
    rawPhoneNumber: String,
    onCodeSent: (verificationId: String) -> Unit,
    onAutoVerified: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope,
) {
    val activity = context.findActivity() ?: run {
        onError("Unable to start Phone verification without an Activity context")
        return
    }
    val normalized = normalizePhoneNumber(rawPhoneNumber)
    if (!isValidE164Phone(normalized)) {
        onError("Sahi phone number likho (Ex: 03001234567 ya +923001234567)")
        return
    }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            scope.launch {
                try {
                    Firebase.auth.signInWithCredential(credential).await()
                    onAutoVerified()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    onError(e.localizedMessage ?: "Phone verification failed")
                }
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.w("Auth", "Phone verification failed: ${e.message}", e)
            val isNotAllowed = (e as? FirebaseAuthException)?.errorCode == "ERROR_OPERATION_NOT_ALLOWED" ||
                e.message?.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) == true
            if (isNotAllowed) {
                onError(
                    "Phone OTP ke liye Firebase Console -> Authentication -> Sign-in method me Phone enable karein. Aap apna number likh kar Google ke sath bhi sign up kar sakte hain."
                )
            } else {
                onError(e.localizedMessage ?: "Phone verification fail hui. Number check karein ya Google se sign in karein.")
            }
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken,
        ) {
            onCodeSent(verificationId)
        }
    }

    val options = PhoneAuthOptions.newBuilder(Firebase.auth)
        .setPhoneNumber(normalized)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)
        .build()
    PhoneAuthProvider.verifyPhoneNumber(options)
}

fun verifyPhoneOtpCode(
    verificationId: String,
    smsCode: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope,
) {
    val cleanCode = smsCode.trim()
    if (cleanCode.length < 4) {
        onError("6-digit OTP code likho")
        return
    }
    val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
    scope.launch {
        try {
            Firebase.auth.signInWithCredential(credential).await()
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Auth", "OTP verification failed", e)
            onError(e.localizedMessage ?: "Ghalat OTP code. Dobara try karein.")
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
