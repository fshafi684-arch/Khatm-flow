package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmiriFontFamily

/**
 * Pure algorithmic Arabic Tajweed rule highlighter and offline Stop Signs / Rules reference sheet.
 * Works directly on bundled Uthmani Unicode Quran text while strictly preserving every character.
 */
object TajweedHelper {

    data class TajweedPalette(
        val ghunnah: Color,
        val qalqalah: Color,
        val madd: Color,
        val ikhfa: Color,
        val iqlab: Color,
        val idgham: Color,
        val waqf: Color
    )

    fun palette(isDark: Boolean): TajweedPalette = if (isDark) {
        TajweedPalette(
            ghunnah = Color(0xFF4ADE80),
            qalqalah = Color(0xFF60A5FA),
            madd = Color(0xFFF87171),
            ikhfa = Color(0xFFFB923C),
            iqlab = Color(0xFFC084FC),
            idgham = Color(0xFFA3E635),
            waqf = Color(0xFF2DD4BF)
        )
    } else {
        TajweedPalette(
            ghunnah = Color(0xFF1A7F3C),
            qalqalah = Color(0xFF1D62A8),
            madd = Color(0xFFB42318),
            ikhfa = Color(0xFFC25E00),
            iqlab = Color(0xFF7A359C),
            idgham = Color(0xFF4B7F1E),
            waqf = Color(0xFF0F766E)
        )
    }

    private val qalqalahLetters = setOf('ق', 'ط', 'ب', 'ج', 'د')
    private val ikhfaLetters = setOf('ت', 'ث', 'ج', 'د', 'ذ', 'ز', 'س', 'ش', 'ص', 'ض', 'ط', 'ظ', 'ف', 'ق', 'ك')
    private val idghamLetters = setOf('ي', 'ر', 'م', 'ل', 'و', 'ن', 'ى')
    private val waqfSigns = setOf('\u06D6', '\u06D7', '\u06D8', '\u06D9', '\u06DA', '\u06DB', '\u06DC', '\u06E9', '\u06DE')

    private const val SHADDAH = '\u0651'
    private const val SUKOON = '\u0652'
    private const val SMALL_HIGH_DOTLESS_HEAD = '\u06E1'
    private const val MADDAH = '\u0653'
    private const val SMALL_HIGH_MEEM_INITIAL = '\u06E2'
    private const val SMALL_LOW_MEEM = '\u06ED'
    private const val DAGGER_ALIF = '\u0670'
    private const val TANWEEN_FATH = '\u064B'
    private const val TANWEEN_DAM = '\u064C'
    private const val TANWEEN_KAS = '\u064D'

    private fun isCombiningMark(ch: Char): Boolean {
        val code = ch.code
        return (code in 0x064B..0x065F) ||
            code == 0x0670 ||
            (code in 0x06D6..0x06ED)
    }

    private fun isTanween(ch: Char): Boolean =
        ch == TANWEEN_FATH || ch == TANWEEN_DAM || ch == TANWEEN_KAS

    /**
     * Highlights Ghunnah, Qalqalah, Madd, Ikhfa, Iqlab, Idgham, and Waqf stop signs
     * in Uthmani Arabic text. Always preserves the exact underlying string.
     */
    fun annotateTajweed(
        text: String,
        isDark: Boolean = false
    ): AnnotatedString {
        if (text.isEmpty()) return AnnotatedString("")
        val colors = palette(isDark)
        val n = text.length

        return buildAnnotatedString {
            append(text)

            var i = 0
            while (i < n) {
                val ch = text[i]

                // Standalone Waqf stop signs, Rub-el-Hizb, and Sajdah marker
                if (ch in waqfSigns) {
                    addStyle(SpanStyle(color = colors.waqf, fontWeight = FontWeight.Bold), i, i + 1)
                    i += 1
                    continue
                }

                // Do not let spaces swallow a following Waqf / Rub-el-Hizb / Sajdah marker
                if (ch.isWhitespace()) {
                    i += 1
                    continue
                }

                // Collect combining marks belonging to this base character
                var marksEnd = i + 1
                var hasShaddah = false
                var hasSukoon = false
                var hasMaddah = false
                var hasIqlabMeem = false
                var hasTanween = false
                var hasDaggerAlif = false

                while (marksEnd < n && isCombiningMark(text[marksEnd])) {
                    val m = text[marksEnd]
                    when {
                        m == SHADDAH -> hasShaddah = true
                        m == SUKOON || m == SMALL_HIGH_DOTLESS_HEAD -> hasSukoon = true
                        m == MADDAH -> hasMaddah = true
                        m == SMALL_HIGH_MEEM_INITIAL || m == SMALL_LOW_MEEM -> hasIqlabMeem = true
                        isTanween(m) -> hasTanween = true
                        m == DAGGER_ALIF -> hasDaggerAlif = true
                    }
                    marksEnd += 1
                }

                // Locate next significant Arabic base letter (skipping spaces and tatweel)
                var nextLetterIdx = marksEnd
                while (nextLetterIdx < n && (text[nextLetterIdx].isWhitespace() || text[nextLetterIdx] == '\u0640' || isCombiningMark(text[nextLetterIdx]))) {
                    nextLetterIdx += 1
                }
                val nextLetter = if (nextLetterIdx < n) text[nextLetterIdx] else '\u0000'

                // 1. Maddah elongation (highest visual priority for extended vowels)
                if (hasMaddah) {
                    addStyle(SpanStyle(color = colors.madd), i, marksEnd)
                    i = marksEnd
                    continue
                }

                // 2. Ghunnah: Noon or Meem with Shaddah (نّ / مّ)
                if ((ch == 'ن' || ch == 'م') && hasShaddah) {
                    addStyle(SpanStyle(color = colors.ghunnah), i, marksEnd)
                    i = marksEnd
                    continue
                }

                // 3. Iqlab: Noon sakinah / Tanween marked with small meem or followed by ب
                if ((ch == 'ن' && (hasSukoon || hasIqlabMeem || marksEnd == i + 1) && (hasIqlabMeem || nextLetter == 'ب')) ||
                    ((hasTanween || hasIqlabMeem) && (hasIqlabMeem || nextLetter == 'ب'))
                ) {
                    addStyle(SpanStyle(color = colors.iqlab), i, marksEnd)
                    i = marksEnd
                    continue
                }

                // 4. Qalqalah: ق ط ب ج د with Sukoon
                if (ch in qalqalahLetters && hasSukoon) {
                    addStyle(SpanStyle(color = colors.qalqalah), i, marksEnd)
                    i = marksEnd
                    continue
                }

                // 5. Noon Sakinah / Tanween rules: Ikhfa & Idgham
                val isNoonSakinah = ch == 'ن' && (hasSukoon || marksEnd == i + 1)
                if (isNoonSakinah || hasTanween) {
                    when (nextLetter) {
                        in ikhfaLetters -> {
                            addStyle(SpanStyle(color = colors.ikhfa), i, marksEnd)
                            i = marksEnd
                            continue
                        }
                        in idghamLetters -> {
                            addStyle(SpanStyle(color = colors.idgham), i, marksEnd)
                            i = marksEnd
                            continue
                        }
                    }
                }

                // 6. Subtle natural elongation mark (dagger alif)
                if (hasDaggerAlif) {
                    // Color just the dagger alif glyph so base consonant stays crisp
                    var k = i + 1
                    while (k < marksEnd) {
                        if (text[k] == DAGGER_ALIF) {
                            addStyle(SpanStyle(color = colors.madd), k, k + 1)
                        }
                        k += 1
                    }
                }

                i = marksEnd
            }
        }
    }

    data class RuleGuideItem(
        val title: String,
        val arabicExample: String,
        val description: String,
        val ruleColor: (TajweedPalette) -> Color
    )

    val pronunciationRules: List<RuleGuideItem> = listOf(
        RuleGuideItem(
            title = "Ghunnah (Nasalization)",
            arabicExample = "إِنَّ • ثُمَّ",
            description = "Hold the nasal sound for 2 counts on Noon (نّ) or Meem (مّ) carrying a shaddah.",
            ruleColor = { it.ghunnah }
        ),
        RuleGuideItem(
            title = "Madd (Elongation)",
            arabicExample = "يُرَآءُونَ • الضَّآلِّينَ",
            description = "Stretch the vowel sound 2, 4, or 6 counts where a maddah (ٓ) or dagger alif (ٰ) appears.",
            ruleColor = { it.madd }
        ),
        RuleGuideItem(
            title = "Qalqalah (Echoing)",
            arabicExample = "لَمْ يَلِدْ • أَحَدْ",
            description = "Release a light echoing bounce on letters ق ط ب ج د when carrying a sukoon (ْ).",
            ruleColor = { it.qalqalah }
        ),
        RuleGuideItem(
            title = "Ikhfa (Concealment)",
            arabicExample = "عَن صَلَاتِهِمْ",
            description = "Blend Noon sakinah or Tanween softly with nasalization before the 15 Ikhfa letters.",
            ruleColor = { it.ikhfa }
        ),
        RuleGuideItem(
            title = "Iqlab (Conversion)",
            arabicExample = "مِنۢ بَعْدِ",
            description = "Convert Noon sakinah or Tanween into a light nasal Meem (م) before letter Ba (ب).",
            ruleColor = { it.iqlab }
        ),
        RuleGuideItem(
            title = "Idgham (Merging)",
            arabicExample = "فَوَيْلٌ لِّلْمُصَلِّينَ",
            description = "Merge Noon sakinah or Tanween smoothly into letters ي ر م ل و ن.",
            ruleColor = { it.idgham }
        )
    )

    data class StopSignGuideItem(
        val symbol: String,
        val name: String,
        val meaning: String
    )

    val stopSigns: List<StopSignGuideItem> = listOf(
        StopSignGuideItem("مـ", "Waqf Lazim", "Compulsory stop — continuing may alter the meaning."),
        StopSignGuideItem("لا", "La Waqf", "Do not stop here; continue reading smoothly."),
        StopSignGuideItem("ج", "Waqf Ja'iz", "Permissible stop — either stopping or continuing is fine."),
        StopSignGuideItem("صلى", "Al-Wasl Awla", "Continuing is preferred, though stopping is allowed."),
        StopSignGuideItem("قلى", "Al-Waqf Awla", "Stopping is preferred, though continuing is allowed."),
        StopSignGuideItem("ۛ  ۛ", "Mu'anaqah", "Stop at only one of the paired three-dot markers, not both."),
        StopSignGuideItem("۞", "Rub-el-Hizb", "Marks a quarter of a Hizb (one-eighth of a Juz)."),
        StopSignGuideItem("۩", "Sajdah Tilawah", "Indicates a verse of prostration.")
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TajweedRulesSheet(
    isDark: Boolean,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val palette = TajweedHelper.palette(isDark)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("tajweed_rules_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = strings.actionClose
                    )
                }
                Text(
                    text = strings.tajweedRulesTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.size(48.dp))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.tajweedPronunciationHeader,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

                TajweedHelper.pronunciationRules.forEach { rule ->
                    val swatch = rule.ruleColor(palette)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .background(swatch, CircleShape)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = rule.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = rule.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = rule.arabicExample,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 20.sp
                                    ),
                                    color = swatch
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.tajweedStopSignsHeader,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )

                TajweedHelper.stopSigns.forEach { sign ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = palette.waqf.copy(alpha = 0.14f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = sign.symbol,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = AmiriFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = palette.waqf
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = sign.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = sign.meaning,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Color highlighting is generated offline from Uthmani Unicode diacritics. Always confirm delicate recitation rulings with a qualified teacher.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp, bottom = 16.dp)
                )
            }
        }
    }
}
