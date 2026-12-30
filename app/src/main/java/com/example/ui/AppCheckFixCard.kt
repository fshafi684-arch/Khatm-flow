package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.FIREBASE_APPCHECK_CONSOLE_URL
import com.example.appCheckDiagnostic
import com.example.getOrCreateLocalDebugToken
import com.example.isUsingLocalDebugToken
import com.example.model.AppLanguage
import com.example.restartAppForAppCheck
import com.example.saveCustomDebugToken
import com.example.setUseLocalDebugToken
import kotlinx.coroutines.delay

/**
 * Actionable recovery card shown in Muslim AI whenever Firebase App Check rejects requests
 * (common on sideloaded debug APKs launched outside the AI Studio emulator).
 * Lets the user copy or enter a debug token and open Firebase App Check Console without Logcat.
 */
@Composable
fun AppCheckFixCard(
    language: AppLanguage,
    errorMessage: String,
    probeDetail: String?,
    canRetry: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var debugToken by remember {
        mutableStateOf(
            if (BuildConfig.DEBUG) getOrCreateLocalDebugToken(context) else ""
        )
    }
    var localDebugEnabled by remember {
        mutableStateOf(BuildConfig.DEBUG && isUsingLocalDebugToken(context))
    }
    var copied by remember { mutableStateOf(false) }
    var showCustomInput by remember { mutableStateOf(false) }
    var customTokenInput by remember { mutableStateOf("") }
    var customInputError by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2_000L)
            copied = false
        }
    }

    val strings = remember(language) { appCheckCardStrings(language) }

    Surface(
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("app_check_fix_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 310.dp)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Key,
                    contentDescription = strings.title,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = strings.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
            }

            SelectionContainer {
                Text(
                    text = buildString {
                        append(errorMessage)
                        if (!probeDetail.isNullOrBlank()) {
                            append("\n")
                            append(probeDetail)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }

            if (BuildConfig.DEBUG) {
                Text(
                    text = if (localDebugEnabled) strings.registeredInstructions else strings.stepsSubtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium,
                        lineHeight = 17.sp
                    ),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )

                // Device Debug Token Box + 1-tap Copy
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.tokenLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SelectionContainer {
                                Text(
                                    text = debugToken,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                copyTokenToClipboard(context, debugToken)
                                copied = true
                                Toast.makeText(context, strings.copiedToast, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("app_check_copy_token_button")
                        ) {
                            Icon(
                                imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                contentDescription = strings.copyAction,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Primary Mode Switch Button + Firebase Console Button
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!localDebugEnabled) {
                        Button(
                            onClick = {
                                setUseLocalDebugToken(context, true)
                                localDebugEnabled = true
                                restartAppForAppCheck(context)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("app_check_enable_debug_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = strings.enableAndRestart)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { openFirebaseAppCheckConsole(context) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("app_check_open_console_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = strings.openConsole)
                        }

                        if (canRetry) {
                            Button(
                                onClick = onRetry,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("app_check_retry_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = strings.retry)
                            }
                        }
                    }
                }

                // Secondary controls: paste token or switch back to auto reCAPTCHA
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            showCustomInput = !showCustomInput
                            customInputError = false
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("app_check_toggle_paste_button")
                    ) {
                        Text(
                            text = strings.pasteCustomToken,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    if (localDebugEnabled) {
                        TextButton(
                            onClick = {
                                setUseLocalDebugToken(context, false)
                                restartAppForAppCheck(context)
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("app_check_use_auto_button")
                        ) {
                            Text(
                                text = strings.switchBackAuto,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showCustomInput) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customTokenInput,
                            onValueChange = {
                                customTokenInput = it
                                customInputError = false
                            },
                            label = { Text(strings.customTokenHint) },
                            singleLine = true,
                            isError = customInputError,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("app_check_custom_token_input")
                        )
                        Button(
                            onClick = {
                                val saved = saveCustomDebugToken(context, customTokenInput)
                                if (saved) {
                                    debugToken = customTokenInput.trim()
                                    restartAppForAppCheck(context)
                                } else {
                                    customInputError = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("app_check_save_custom_token_button")
                        ) {
                            Text(text = strings.saveAndRestart)
                        }
                    }
                }

                Text(
                    text = "Package: com.aistudio.khatmflow.qkmtw • Mode: $appCheckDiagnostic",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.78f)
                )
            } else if (canRetry) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("app_check_retry_button")
                    ) {
                        Text(text = strings.retry)
                    }
                }
            }
        }
    }
}

private fun copyTokenToClipboard(context: Context, token: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Firebase App Check Debug Token", token))
}

private fun openFirebaseAppCheckConsole(context: Context) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(FIREBASE_APPCHECK_CONSOLE_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, FIREBASE_APPCHECK_CONSOLE_URL, Toast.LENGTH_LONG).show()
    }
}

private data class AppCheckCardStrings(
    val title: String,
    val stepsSubtitle: String,
    val registeredInstructions: String,
    val tokenLabel: String,
    val copyAction: String,
    val copiedToast: String,
    val enableAndRestart: String,
    val openConsole: String,
    val retry: String,
    val pasteCustomToken: String,
    val switchBackAuto: String,
    val customTokenHint: String,
    val saveAndRestart: String
)

private fun appCheckCardStrings(language: AppLanguage): AppCheckCardStrings = when (language) {
    AppLanguage.AMHARIC -> AppCheckCardStrings(
        title = "የሙስሊም AI ማረጋገጫ (አንድ ጊዜ ብቻ)",
        stepsSubtitle = "ይህ ከGitHub የተጫነ ስሪት በGoogle አገልጋይ እንዲፈቀድ፡ 1) ቶከኑን ቀድተው 2) «Firebase App Check ክፈት» ላይ በcom.aistudio.khatmflow.qkmtw → Manage debug tokens አንድ ጊዜ ያስገቡ 3) ከታች ያለውን ቁልፍ ተጭነው መተግበሪያውን እንደገና ያስጀምሩ።",
        registeredInstructions = "የDebug Token ሁነታ ነቅቷል። ከታች ያለው ቶከን በFirebase App Check (Manage debug tokens) ላይ መመዝገቡን ያረጋግጡና «እንደገና» ይጫኑ።",
        tokenLabel = "የመሣሪያዎ Debug Token",
        copyAction = "ቶከኑን ቅዳ",
        copiedToast = "ቶከኑ ተቀድቷል",
        enableAndRestart = "Debug Token አንቃና እንደገና አስጀምር",
        openConsole = "Firebase ክፈት",
        retry = "እንደገና",
        pasteCustomToken = "ሌላ ቶከን አስገባ",
        switchBackAuto = "ወደ Auto ተመለስ",
        customTokenHint = "Debug token UUID",
        saveAndRestart = "አስቀምጥና እንደገና አስጀምር"
    )
    AppLanguage.ARABIC -> AppCheckCardStrings(
        title = "تفعيل التحقق لمسلم AI (مرة واحدة)",
        stepsSubtitle = "للسماح لهذه النسخة المثبتة من GitHub: انسخ الرمز أدناه وأضفه مرة واحدة في Firebase App Check ضمن com.aistudio.khatmflow.qkmtw ← Manage debug tokens ثم فعّل الوضع وأعد التشغيل.",
        registeredInstructions = "وضع رمز التصحيح مفعّل. تأكد من تسجيل الرمز أدناه في Firebase App Check ثم اضغط إعادة المحاولة.",
        tokenLabel = "رمز التحقق لجهازك",
        copyAction = "نسخ الرمز",
        copiedToast = "تم نسخ الرمز",
        enableAndRestart = "تفعيل الرمز وإعادة التشغيل",
        openConsole = "فتح Firebase",
        retry = "إعادة",
        pasteCustomToken = "لصق رمز مخصص",
        switchBackAuto = "الوضع التلقائي",
        customTokenHint = "معرف Debug token",
        saveAndRestart = "حفظ وإعادة التشغيل"
    )
    AppLanguage.OROMIC -> AppCheckCardStrings(
        title = "Mirkaneessa Muslim AI (Yeroo tokko)",
        stepsSubtitle = "Versionii GitHub irraa fe'ameef: tokenii armaan gadii garagalchii Firebase App Check keessatti com.aistudio.khatmflow.qkmtw → Manage debug tokens jalatti yeroo tokko galchi, sana booda banaa deebisi.",
        registeredInstructions = "Haalli Debug Token banameera. Tokeniin armaan gadii Firebase App Check keessatti galmaa'uu mirkaneessii irra deebi'i.",
        tokenLabel = "Debug Token meeshaa keetii",
        copyAction = "Tokenii garagalchi",
        copiedToast = "Tokeniin garagalchameera",
        enableAndRestart = "Debug Token banii deebisi",
        openConsole = "Firebase bani",
        retry = "Irra deebi'i",
        pasteCustomToken = "Tokenii biroo galchi",
        switchBackAuto = "Auto deebi'i",
        customTokenHint = "Debug token UUID",
        saveAndRestart = "Olkaa'ii deebisi"
    )
    AppLanguage.ENGLISH -> AppCheckCardStrings(
        title = "Muslim AI App Check Setup (One-Time)",
        stepsSubtitle = "For APKs installed from GitHub: 1) Copy this token, 2) Open Firebase App Check → com.aistudio.khatmflow.qkmtw → Manage debug tokens and add it once, 3) Tap Enable Debug Token & Restart.",
        registeredInstructions = "Local Debug Token mode is active. Confirm the token below is saved under Manage debug tokens in Firebase App Check, then tap Retry.",
        tokenLabel = "Device Debug Token",
        copyAction = "Copy token",
        copiedToast = "Debug token copied",
        enableAndRestart = "Enable Debug Token & Restart",
        openConsole = "Open Firebase",
        retry = "Retry",
        pasteCustomToken = "Paste custom token",
        switchBackAuto = "Use Auto mode",
        customTokenHint = "Debug token UUID",
        saveAndRestart = "Save & Restart"
    )
}
