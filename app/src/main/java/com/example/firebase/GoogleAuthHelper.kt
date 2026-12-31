package com.example.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.IOException

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun isFirebaseConfigured(context: Context): Boolean {
    return try {
        FirebaseApp.getApps(context.applicationContext).isNotEmpty()
    } catch (_: Exception) {
        false
    }
}

/**
 * Dynamically resolves R.string.default_web_client_id generated from app/google-services.json
 * so builds without google-services.json still compile cleanly and fail gracefully at runtime.
 */
fun resolveWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier(
        "default_web_client_id",
        "string",
        context.packageName
    )
    if (resId == 0) return null
    return try {
        context.getString(resId).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

private fun formatCredentialError(error: Exception, isArabic: Boolean): String = when (error) {
    is NoCredentialException -> if (isArabic) {
        "لم يتم العثور على حساب Google متاح على هذا الجهاز. أضف حساب Google من إعدادات الجهاز ثم أعد المحاولة."
    } else {
        "No Google account was found on this device. Add a Google account in device settings and try again."
    }

    is GetCredentialProviderConfigurationException,
    is GetCredentialUnsupportedException -> if (isArabic) {
        "خدمة تسجيل الدخول عبر Google غير مدعومة أو تحتاج إلى تحديث خدمات Google Play على هذا الجهاز."
    } else {
        "Google Sign-In is unavailable or requires updated Google Play services on this device."
    }

    is GetCredentialInterruptedException -> if (isArabic) {
        "تمت مقاطعة عملية تسجيل الدخول. يُرجى المحاولة مرة أخرى."
    } else {
        "Sign-in was interrupted. Please try again."
    }

    is FirebaseNetworkException,
    is IOException -> if (isArabic) {
        "تعذر الاتصال بالإنترنت. تحقق من الشبكة ثم أعد المحاولة، أو العب كضيف."
    } else {
        "No internet connection. Check your network and try again, or play as guest."
    }

    is FirebaseAuthException -> if (isArabic) {
        "فشلت المصادقة في Firebase (${error.errorCode}): ${error.localizedMessage ?: "يرجى المحاولة لاحقاً"}"
    } else {
        "Firebase authentication failed (${error.errorCode}): ${error.localizedMessage ?: "Please try again later."}"
    }

    is GetCredentialException -> {
        val detail = error.errorMessage?.toString() ?: error.localizedMessage ?: error.type
        if (isArabic) {
            "تعذر الحصول على بيانات حساب Google ($detail)."
        } else {
            "Could not retrieve Google credentials ($detail)."
        }
    }

    else -> {
        val detail = error.localizedMessage?.takeIf { it.isNotBlank() }
        if (isArabic) {
            if (detail != null) "فشل تسجيل الدخول عبر Google: $detail"
            else "حدث خطأ غير متوقع أثناء تسجيل الدخول عبر Google. يُرجى المحاولة مجدداً."
        } else {
            detail ?: "An unexpected error occurred during Google Sign-In. Please try again."
        }
    }
}

private fun formatCancellationMessage(isArabic: Boolean): String = if (isArabic) {
    "تم إلغاء تسجيل الدخول أو أُغلقت نافذة اختيار الحساب. إذا أُلغي تلقائياً بعد اختيار الحساب، فتأكد من الاتصال بالإنترنت وتطابق بصمة SHA-1 في Firebase، أو اختر اللعب كضيف."
} else {
    "Google Sign-In was cancelled or dismissed. If it closed right after choosing an account, verify your internet connection and SHA-1 fingerprint in Firebase, or continue as guest."
}

/**
 * Silent auto sign-in using GetGoogleIdOption only (one credential option per request).
 */
fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (!isFirebaseConfigured(context)) {
        onUnauthenticated()
        return
    }
    Firebase.auth.currentUser?.let { existingUser ->
        onAuthSuccess(existingUser)
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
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
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authResult = Firebase.auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                    .await()
                val signedInUser = authResult.user ?: Firebase.auth.currentUser
                if (signedInUser != null) {
                    onAuthSuccess(signedInUser)
                } else {
                    onUnauthenticated()
                }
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

/**
 * Interactive Google Sign-In using GetSignInWithGoogleOption only (one credential option per request).
 * Reports every failure and cancellation explicitly to the UI instead of failing silently.
 */
fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    isArabic: Boolean,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: (String) -> Unit = {}
) {
    if (!isFirebaseConfigured(context)) {
        onAuthError(
            if (isArabic) "خدمة Firebase غير مهيّأة في هذه النسخة. يمكنك المتابعة كضيف."
            else "Firebase is not configured in this build. You can continue as guest."
        )
        return
    }
    val activity = context.findActivity() ?: run {
        onAuthError(
            if (isArabic) "تعذر فتح نافذة تسجيل الدخول عبر Google. أعد تشغيل التطبيق وحاول مجدداً."
            else "Unable to launch Google Sign-In without an active screen. Please restart the app and retry."
        )
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
        onAuthError(
            if (isArabic) "إعدادات تسجيل الدخول ناقصة (default_web_client_id غير موجود في google-services.json)."
            else "Google Sign-In configuration missing: default_web_client_id not found in google-services.json."
        )
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authResult = Firebase.auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                    .await()
                val signedInUser = authResult.user ?: Firebase.auth.currentUser
                if (signedInUser != null) {
                    onAuthSuccess(signedInUser)
                } else {
                    onAuthError(
                        if (isArabic) "تم التحقق من الحساب ولكن لم يتم استلام بيانات المستخدم من Firebase."
                        else "Google account verified, but Firebase did not return a user profile."
                    )
                }
            } else {
                onAuthError(
                    if (isArabic) "نوع بيانات الاعتماد المستلمة من Google غير متوقع (${credential.type})."
                    else "Unexpected credential type returned from Google (${credential.type})."
                )
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled(formatCancellationMessage(isArabic))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(formatCredentialError(e, isArabic))
        }
    }
}

/**
 * Safe sign-out: clears Credential Manager state before signing out inside NonCancellable.
 */
fun signOutFromFirebase(
    context: Context,
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    val appContext = context.applicationContext
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager?.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                try {
                    if (isFirebaseConfigured(appContext)) {
                        Firebase.auth.signOut()
                    }
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to sign out from Firebase: ${e.message}")
                }
                onSignOutComplete()
            }
        }
    }
}
