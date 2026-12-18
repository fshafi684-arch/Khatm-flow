package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LiveGroupCircle
import com.example.model.AppLanguage
import com.example.model.ChallengeAntiCheatMode
import com.example.model.ChallengeFairPaceMode
import com.example.model.ChallengeGenderRole

data class LocalizedChallengeRule(
    val number: Int,
    val title: String,
    val body: String
)

fun buildLocalizedChallengeRules(
    circle: LiveGroupCircle,
    language: AppLanguage
): List<LocalizedChallengeRule> {
    val days = circle.challengeDurationDays
    val pages = circle.challengeMushafPages
    val isSpotCheck = circle.parsedAntiCheatMode() == ChallengeAntiCheatMode.MUSHAF_SPOT_CHECK
    val isRankFair = circle.parsedFairPaceMode() == ChallengeFairPaceMode.COMPETE_ON_RANK

    return when (language) {
        AppLanguage.ENGLISH -> listOf(
            LocalizedChallengeRule(
                1,
                "Full 30-Juz Race & Time Limit",
                "Everyone competes individually to read all $pages pages (30 Juz) within $days days. All progress cards lock automatically once the deadline arrives."
            ),
            LocalizedChallengeRule(
                2,
                "Organizer Start & Early End",
                "Members join in the Lobby first. Only the group organizer starts the live clock, and the organizer may end the challenge early when connected to the internet."
            ),
            LocalizedChallengeRule(
                3,
                "One Phone, Your Own Card",
                "You can only edit your own reading progress card from your own signed-in Google account. Nobody else can modify your progress."
            ),
            LocalizedChallengeRule(
                4,
                "Reading Honesty & Anti-Cheat",
                if (isSpotCheck) {
                    "Physical Mushaf Spot-Check is enabled: jumping +5 or more pages requires answering a Surah spot-check question, and unrealistic single-session bursts are blocked."
                } else {
                    "In-App Verified Reader is enabled: manual shortcuts are restricted so pages count cleanly when read inside the in-app Quran reader."
                }
            ),
            LocalizedChallengeRule(
                5,
                "Sisters-Only Excused Pause",
                "Only Sisters may activate Excused Pause during menstruation — Brothers cannot pause. " +
                    if (isRankFair) {
                        "Final rankings evaluate excused Sisters fairly by their active daily pace (after minimum active days)."
                    } else {
                        "Raw pages determine rank, while excused Sisters receive a Fair-Pace Honor recognition."
                    }
            ),
            LocalizedChallengeRule(
                6,
                "Offline Sync & Winner Announcement",
                "Updates made offline stay saved locally as Pending Sync and must sync before the deadline ends. When the timer finishes, the 1st/2nd/3rd Winner Podium is announced."
            )
        )

        AppLanguage.AMHARIC -> listOf(
            LocalizedChallengeRule(
                1,
                "የሙሉ 30 ጁዝ ውድድር እና የጊዜ ገደብ",
                "እያንዳንዱ ተሳታፊ በ$days ቀናት ውስጥ ሙሉውን $pages ገጾች (30 ጁዝ) ለመጨረስ ይወዳደራል። ሰዓቱ ሲያልቅ የሁሉም ካርዶች በራሳቸው ይቆለፋሉ።"
            ),
            LocalizedChallengeRule(
                2,
                "በአዘጋጁ መጀመር እና ቀድሞ መጨረስ",
                "ሁሉም መጀመሪያ በመጠበቂያ ክፍል ይቀላቀላሉ። ሰዓቱን የሚጀምረው አዘጋጁ ብቻ ነው፤ ከኢንተርኔት ጋር ሲገናኝም ቀድሞ መጨረስ ይችላል።"
            ),
            LocalizedChallengeRule(
                3,
                "በየስልኩ የራስን እድገት ብቻ ማዘመን",
                "በራስዎ ስልክ እና የGoogle መለያ የራስዎን ስም እና ገጽ ብቻ ማዘመን ይችላሉ። የሌሎችን እድገት መቀየር አይቻልም።"
            ),
            LocalizedChallengeRule(
                4,
                "የንባብ ታማኝነት እና ቁጥጥር",
                if (isSpotCheck) {
                    "በሙስሃፍ + የፈተና ማረጋገጫ ተመርጧል፡ በአንድ ጊዜ +5 ወይም ከዚያ በላይ ገጽ ሲጨምሩ የሱራ ማረጋገጫ ጥያቄ ይጠየቃሉ፤ ተአማኒ ያልሆኑ ዝላይዎች ይታገዳሉ።"
                } else {
                    "በመተግበሪያው ውስጥ የተረጋገጠ ንባብ ተመርጧል፡ ገጾች የሚቆጠሩት በመተግበሪያው ቁርዓን አንባቢ ውስጥ በትክክል ሲነበቡ ነው።"
                }
            ),
            LocalizedChallengeRule(
                5,
                "የእህቶች ብቻ የእረፍት ፈቃድ",
                "በወር አበባ ጊዜ የእረፍት ፈቃድን መጠቀም የሚችሉት እህቶች ብቻ ናቸው — ወንድሞች ማቆም አይችሉም። " +
                    if (isRankFair) {
                        "በመጨረሻም እህቶች በነበራቸው ንቁ ቀናት የንባብ ፍጥነት በፍትሃዊነት ይመዘናሉ።"
                    } else {
                        "ደረጃው በተነበበ ገጽ ሲሆን፣ እህቶች በንቁ ፍጥነታቸው የክብር እውቅና ያገኛሉ።"
                    }
            ),
            LocalizedChallengeRule(
                6,
                "ከመስመር ውጭ ንባብ እና የአሸናፊ መግለጫ",
                "ያለ ኢንተርኔት የተመዘገቡ እድገቶች ኢንተርኔት ሲገኝ ይመሳሰላሉ። የውድድሩ ጊዜ ሲያልቅ የ1ኛ፣ 2ኛ እና 3ኛ አሸናፊዎች ይታወጃሉ።"
            )
        )

        AppLanguage.OROMIC -> listOf(
            LocalizedChallengeRule(
                1,
                "Dorgommii Juz 30 Guutuu fi Daangaa Yeroo",
                "Namni hundi guyyoota $days keessatti fuula $pages (Juz 30) guutuu dubbisuuf dorgoma. Yeroon yoo dhumu kaardiin hundi ofumaan cufama."
            ),
            LocalizedChallengeRule(
                2,
                "Jalqabsiisaa fi Dursanii Cufuu Qopheessaa",
                "Miseensonni hundi kutaa eegumsaa keessatti makamu. Sa'aatii dorgommii kan jalqabsiisu qopheessaa qofa; interneetii waliin dursiisuu danda'a."
            ),
            LocalizedChallengeRule(
                3,
                "Bilbila Keetti Kaardii Kee Qofa",
                "Herrega Google keetiin maqaa fi guddina fuula keetii qofa haaromsuu dandeessa. Kan nama biraa jijjiiruun hin danda'amu."
            ),
            LocalizedChallengeRule(
                4,
                "Amanamummaa Dubbisaa",
                if (isSpotCheck) {
                    "Mirkaneessi Mushafaa banameera: fuula +5 fi isaa ol yoo dabalte gaaffii Suuraa deebisuun dirqama; utaalcha humnaa olii ni dhorka."
                } else {
                    "Dubbisa Appii Keessaa Mirkanaa'e filatameera: fuulli kan lakkaa'amu yeroo dubbisa appii keessaa mirkanaa'een qofa."
                }
            ),
            LocalizedChallengeRule(
                5,
                "Boqonnaa Hayyamamaa Obboleettii Qofaaf",
                "Yeroo laguu (xurii) boqonnaa hayyamamaa banuu kan danda'an obboleettii qofa — obboleessi dhaabuu hin danda'u. " +
                    if (isRankFair) {
                        "Dhumarratti obboleettiin saffisa guyyoota si'aawaa isaanitiin haqa qabeessaan madaalamu."
                    } else {
                        "Sadarkaan lakkoofsa fuulaatiin yoo ta'u, obboleettiin baajii kabaja saffisaa argatu."
                    }
            ),
            LocalizedChallengeRule(
                6,
                "Wal-simsiisa Interneetii fi Labsii Mo'ataa",
                "Haaromsi interneetii malee godhame hanga deebitee wal-qunnamtutti tursa. Yeroon yoo dhumu Mo'ataan 1ffaa, 2ffaa fi 3ffaa ni labsama."
            )
        )

        AppLanguage.ARABIC -> listOf(
            LocalizedChallengeRule(
                1,
                "سباق ٣٠ جزءاً كاملاً والوقت المحدد",
                "يتنافس كل مشترك على قراءة جميع صفحات المصحف ($pages صفحة / ٣٠ جزءاً) خلال $days يوماً. تُقفل البطاقات تلقائياً عند انتهاء الوقت."
            ),
            LocalizedChallengeRule(
                2,
                "بدء التحدي والإنهاء المبكر",
                "ينضم الجميع أولاً في غرفة الانتظار، ولا يبدأ العداد إلا منظم المجموعة، ويمكنه إنهاء التحدي مبكراً بشرط توفر الإنترنت."
            ),
            LocalizedChallengeRule(
                3,
                "بطاقتك من هاتفك فقط",
                "لا يمكنك تعديل إلا بطاقة اسمك وتقدمك من حساب Google الخاص بك؛ لا يستطيع أي شخص آخر تعديل صفحاتك."
            ),
            LocalizedChallengeRule(
                4,
                "أمانة القراءة ومنع التلاعب",
                if (isSpotCheck) {
                    "وضع المصحف الورقي مفعّل: أي قفزة من ٥ صفحات فأكثر تتطلب الإجابة عن سؤال تحقق من السورة في تلك الصفحة، وتُمنع القفزات غير الواقعية."
                } else {
                    "وضع القارئ الموثّق مفعّل: تُحتسب الصفحات الموثّقة بوقت قراءة حقيقي داخل قارئ القرآن في التطبيق."
                }
            ),
            LocalizedChallengeRule(
                5,
                "التوقف المعذور للأخوات فقط",
                "يحق للأخوات فقط تفعيل التوقف المعذور أثناء العذر الشرعي — ولا يُسمح للإخوة بالتوقف. " +
                    if (isRankFair) {
                        "تُقيّم الأخوات بعدل وفق وتيرة قراءتهن في الأيام النشطة لاحتساب مراكزهن."
                    } else {
                        "يُعتمد عدد الصفحات للترتيب وتُمنح الأخوات شارة تقدير الوتيرة العادلة."
                    }
            ),
            LocalizedChallengeRule(
                6,
                "العمل دون إنترنت وإعلان الفائز",
                "التحديثات دون اتصال تُحفظ مؤقتاً لحين عودة الإنترنت قبل انتهاء المهلة. وعند انتهاء الوقت يُعلن الفائز ومنصة التتويج للمراكز الثلاثة الأولى."
            )
        )
    }
}

@Composable
fun ChallengeRulesDialog(
    circle: LiveGroupCircle,
    currentLanguage: AppLanguage,
    isJoinMode: Boolean,
    defaultDisplayName: String,
    isSubmitting: Boolean,
    onConfirmJoin: (displayName: String, genderRole: ChallengeGenderRole, agreedToAll: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val rules = remember(circle, currentLanguage) {
        buildLocalizedChallengeRules(circle, currentLanguage)
    }

    var checkedRuleNumbers by remember(circle.id, isJoinMode) {
        mutableStateOf(if (isJoinMode) emptySet() else rules.map { it.number }.toSet())
    }
    val initialName = remember(defaultDisplayName) {
        defaultDisplayName.trim().substringBefore(" ").take(24)
    }
    var displayName by remember { mutableStateOf(initialName) }
    var selectedRole by remember { mutableStateOf<ChallengeGenderRole?>(null) }

    val allRulesChecked = checkedRuleNumbers.size == rules.size
    val canJoin = isJoinMode &&
        allRulesChecked &&
        displayName.trim().isNotEmpty() &&
        selectedRole != null &&
        !isSubmitting

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = strings.challengeRulesTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = circle.circleName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isJoinMode) strings.challengeRulesJoinSubtitle else strings.challengeRulesViewSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isJoinMode && !allRulesChecked) {
                    OutlinedButton(
                        onClick = { checkedRuleNumbers = rules.map { it.number }.toSet() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("agree_all_rules_button"),
                        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.challengeAgreeAllButton)
                    }
                }

                rules.forEach { rule ->
                    val checked = rule.number in checkedRuleNumbers
                    Surface(
                        onClick = {
                            if (isJoinMode) {
                                checkedRuleNumbers = if (checked) {
                                    checkedRuleNumbers - rule.number
                                } else {
                                    checkedRuleNumbers + rule.number
                                }
                            }
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = if (checked && isJoinMode) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (checked && isJoinMode) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("challenge_rule_card_${rule.number}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Box(
                                        modifier = Modifier.size(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${rule.number}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                                Text(
                                    text = rule.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Text(
                                text = rule.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (isJoinMode) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            checkedRuleNumbers = if (isChecked) {
                                                checkedRuleNumbers + rule.number
                                            } else {
                                                checkedRuleNumbers - rule.number
                                            }
                                        },
                                        modifier = Modifier.testTag("rule_checkbox_${rule.number}")
                                    )
                                    Text(
                                        text = strings.challengeRuleAgreeLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                if (isJoinMode) {
                    HorizontalDivider()

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(28) },
                        label = { Text(strings.challengeYourNameLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("challenge_join_name_input")
                    )

                    Text(
                        text = strings.challengeGenderLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ChallengeGenderRole.entries.forEach { role ->
                            val selected = selectedRole == role
                            FilterChip(
                                selected = selected,
                                onClick = { selectedRole = role },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("join_role_${role.name.lowercase()}"),
                                label = {
                                    Text(
                                        text = if (role == ChallengeGenderRole.BROTHER) {
                                            strings.challengeRoleBrother
                                        } else {
                                            strings.challengeRoleSister
                                        }
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isJoinMode) {
                Button(
                    onClick = {
                        val role = selectedRole ?: return@Button
                        onConfirmJoin(displayName.trim(), role, allRulesChecked)
                    },
                    enabled = canJoin,
                    modifier = Modifier.testTag("confirm_join_challenge_rules_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.challengeJoinConfirmedButton)
                }
            } else {
                Button(onClick = onDismiss) {
                    Text(strings.actionClose)
                }
            }
        },
        dismissButton = if (isJoinMode) {
            {
                TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                    Text(strings.actionCancel)
                }
            }
        } else null
    )
}
