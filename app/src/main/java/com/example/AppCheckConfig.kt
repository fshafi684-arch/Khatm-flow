package com.example

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import java.util.UUID
import kotlin.system.exitProcess

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val APP_CHECK_STATE_PREFS = "khatmflow_appcheck_state"
private const val KEY_DEBUG_TOKEN_FROM_INTENT = "debug_token_from_intent"
private const val KEY_USE_LOCAL_DEBUG_TOKEN = "use_local_debug_token"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val PENDING_RECAPTCHA_SITE_KEY = "recaptcha-site-key-pending-publish"

const val FIREBASE_APPCHECK_CONSOLE_URL =
    "https://console.firebase.google.com/project/gen-lang-client-0768190505/appcheck/apps"

@Volatile
var appCheckDiagnostic: String = "not_initialized"
    private set

private fun ensureFirebaseInitialized(context: Context) {
    if (FirebaseApp.getApps(context).isEmpty()) {
        FirebaseApp.initializeApp(context)
    }
}

private fun debugStorePrefs(context: Context) = context.getSharedPreferences(
    "$DEBUG_STORE_PREFIX${FirebaseApp.getInstance().persistenceKey}",
    Context.MODE_PRIVATE
)

private fun appCheckStatePrefs(context: Context) = context.getSharedPreferences(
    APP_CHECK_STATE_PREFS,
    Context.MODE_PRIVATE
)

private fun resolveRecaptchaSiteKey(context: Context): String? {
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    if (resId == 0) return null
    val siteKey = context.getString(resId).trim()
    return siteKey.takeIf { it.isNotBlank() && it != PENDING_RECAPTCHA_SITE_KEY }
}

/**
 * Reads the persisted App Check debug UUID for this install, or creates and synchronously
 * commits a new one so DebugAppCheckProviderFactory always uses the exact token shown in UI.
 */
fun getOrCreateLocalDebugToken(context: Context): String {
    ensureFirebaseInitialized(context)
    val prefs = debugStorePrefs(context)
    val existing = prefs.getString(DEBUG_SECRET_KEY, null)?.trim()
    if (!existing.isNullOrEmpty()) return existing
    val generated = UUID.randomUUID().toString()
    prefs.edit()
        .putString(DEBUG_SECRET_KEY, generated)
        .commit()
    return generated
}

fun isUsingLocalDebugToken(context: Context): Boolean =
    appCheckStatePrefs(context).getBoolean(KEY_USE_LOCAL_DEBUG_TOKEN, false)

fun setUseLocalDebugToken(context: Context, enabled: Boolean) {
    ensureFirebaseInitialized(context)
    if (enabled) {
        // Ensure a valid token exists before switching so the restarted process uses this exact UUID.
        getOrCreateLocalDebugToken(context)
    }
    appCheckStatePrefs(context).edit()
        .putBoolean(KEY_USE_LOCAL_DEBUG_TOKEN, enabled)
        .commit()
}

fun saveCustomDebugToken(context: Context, rawToken: String): Boolean {
    val cleaned = rawToken.trim()
    if (cleaned.length < 8) return false
    ensureFirebaseInitialized(context)
    val stored = debugStorePrefs(context).edit()
        .putString(DEBUG_SECRET_KEY, cleaned)
        .commit()
    val flagged = appCheckStatePrefs(context).edit()
        .putBoolean(KEY_USE_LOCAL_DEBUG_TOKEN, true)
        .putBoolean(KEY_DEBUG_TOKEN_FROM_INTENT, false)
        .commit()
    return stored && flagged
}

/**
 * Restarts the app process cleanly so a newly selected AppCheckProviderFactory takes effect.
 */
fun restartAppForAppCheck(context: Context) {
    val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
    if (launchIntent != null) {
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(launchIntent)
    }
    if (context is Activity) {
        context.finishAffinity()
    }
    exitProcess(0)
}

/**
 * Configures Firebase App Check before any UI, ViewModel, or Firebase AI Logic call.
 * Uses synchronous .commit() for the debug secret to avoid racing DebugAppCheckProviderFactory.
 * Order:
 * 1. Fresh launch Intent extra FIREBASE_APPCHECK_DEBUG_TOKEN (AI Studio emulator)
 * 2. Previously injected emulator Intent token
 * 3. User-enabled local debug token mode (for sideloaded phone APKs registered in Firebase Console)
 * 4. RecaptchaAppCheckProviderFactory when recaptcha_site_key is configured
 * 5. Fallback DebugAppCheckProviderFactory
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        ensureFirebaseInitialized(context)

        if (BuildConfig.DEBUG) {
            val debugPrefs = debugStorePrefs(context)
            val statePrefs = appCheckStatePrefs(context)
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!debugToken.isNullOrEmpty()) {
                // CRITICAL: commit() synchronously before DebugAppCheckProviderFactory reads it.
                debugPrefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                statePrefs.edit()
                    .putBoolean(KEY_DEBUG_TOKEN_FROM_INTENT, true)
                    .commit()
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                appCheckDiagnostic = "debug_intent_token"
                Log.d(TAG, "DebugAppCheckProviderFactory installed with intent debug token.")
                return
            }

            val hasIntentToken = statePrefs.getBoolean(KEY_DEBUG_TOKEN_FROM_INTENT, false)
            val storedToken = debugPrefs.getString(DEBUG_SECRET_KEY, null)
            if (hasIntentToken && !storedToken.isNullOrEmpty()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                appCheckDiagnostic = "debug_stored_intent_token"
                Log.d(TAG, "DebugAppCheckProviderFactory installed with previously injected token.")
                return
            }

            if (statePrefs.getBoolean(KEY_USE_LOCAL_DEBUG_TOKEN, false)) {
                // Guarantee the stored secret exists synchronously before installing DebugAppCheckProviderFactory.
                getOrCreateLocalDebugToken(context)
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                appCheckDiagnostic = "debug_local_token"
                Log.d(TAG, "DebugAppCheckProviderFactory installed with local user debug token.")
                return
            }

            val siteKey = resolveRecaptchaSiteKey(context)
            if (siteKey != null) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                appCheckDiagnostic = "debug_recaptcha"
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed for standalone debug APK.")
                return
            }

            Log.w(TAG, "No debug token or recaptcha_site_key found; falling back to DebugAppCheckProviderFactory.")
            getOrCreateLocalDebugToken(context)
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            appCheckDiagnostic = "debug_auto_unregistered"
        } else {
            val siteKey = resolveRecaptchaSiteKey(context)
            if (siteKey != null) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                appCheckDiagnostic = "release_recaptcha"
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else {
                appCheckDiagnostic = "release_missing_site_key"
                Log.e(TAG, "recaptcha_site_key string resource not found or blank.")
            }
        }
    } catch (e: Exception) {
        appCheckDiagnostic = "init_error:${e.javaClass.simpleName}:${e.message.orEmpty().take(80)}"
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
