package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlin.math.roundToInt

private val SheetBg = Color(0xFF121212)
private val SheetCardBg = Color(0xFF1A1A1A)
private val SheetDivider = Color(0xFF232323)
private val SheetActiveBg = Color(0xFF1A1916)
private val SheetTextPrimary = Color(0xFFF2EFEA)
private val SheetTextSecondary = Color(0xFF8B8780)
private val SheetLabelMuted = Color(0xFF706D68)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TasbihDhikrPickerSheet(
    language: AppLanguage,
    items: List<TasbihDhikrItem>,
    selectedIndex: Int,
    countsByDhikr: Map<String, Int>,
    targetsByDhikr: Map<String, Int>,
    accentColor: Color,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetBg,
        contentColor = SheetTextPrimary,
        scrimColor = Color.Black.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Text(
                text = when (language) {
                    AppLanguage.AMHARIC -> "ዚክር"
                    AppLanguage.OROMIC -> "Zikrii"
                    AppLanguage.ARABIC -> "الذكر"
                    AppLanguage.ENGLISH -> "Dhikr"
                },
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = SheetLabelMuted,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                    val isSelected = index == selectedIndex
                    val saved = countsByDhikr[item.id] ?: 0
                    val effectiveTarget = targetsByDhikr[item.id] ?: item.totalTarget
                    val rightLabel = if (effectiveTarget > 0) "$saved / $effectiveTarget" else "$saved"

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isSelected) SheetActiveBg else Color.Transparent)
                            .clickable { onSelect(index) }
                            .padding(vertical = 14.dp)
                            .testTag("tasbih_dhikr_option_${item.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(46.dp)
                                .background(if (isSelected) accentColor else Color.Transparent)
                        )
                        Spacer(modifier = Modifier.width(17.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            if (item.arabicHeader.isNotEmpty()) {
                                Text(
                                    text = item.arabicHeader,
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 23.sp,
                                    lineHeight = 30.sp,
                                    color = SheetTextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                            Text(
                                text = item.localizedTitle(language),
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = SheetTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.localizedSubtitle(language),
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.5.sp,
                                color = SheetTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = rightLabel,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 13.5.sp,
                            color = if (saved > 0) accentColor else SheetTextSecondary,
                            modifier = Modifier.padding(end = 20.dp)
                        )
                    }
                    if (index < items.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .height(0.5.dp)
                                .background(SheetDivider)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TasbihSettingsSheet(
    language: AppLanguage,
    selectedMaterial: TasbihMaterial,
    selectedTarget: Int,
    soundEnabled: Boolean,
    voiceOverEnabled: Boolean,
    vibrationEnabled: Boolean,
    tapToCount: Boolean,
    volumeDownToCount: Boolean,
    leftHanded: Boolean,
    keepScreenOn: Boolean,
    onSelectMaterial: (TasbihMaterial) -> Unit,
    onSelectTarget: (Int) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleVoiceOver: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onToggleTapToCount: (Boolean) -> Unit,
    onToggleVolumeDown: (Boolean) -> Unit,
    onToggleLeftHanded: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = selectedMaterial.accentColor
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetBg,
        contentColor = SheetTextPrimary,
        scrimColor = Color.Black.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = when (language) {
                    AppLanguage.AMHARIC -> "ዶቃዎች"
                    AppLanguage.OROMIC -> "Kollaawwan"
                    AppLanguage.ARABIC -> "الخرز"
                    AppLanguage.ENGLISH -> "Beads"
                },
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = SheetLabelMuted,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TasbihMaterial.entries.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { material ->
                            MaterialPreviewCard(
                                material = material,
                                label = material.label(language),
                                selected = material == selectedMaterial,
                                accentColor = material.accentColor,
                                onClick = { onSelectMaterial(material) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tasbih_material_${material.code}")
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Repetition target selector matching the reference screenshots (33, 99, 100, 1000, No limit)
            Text(
                text = when (language) {
                    AppLanguage.AMHARIC -> "ዒላማ"
                    AppLanguage.OROMIC -> "Galma"
                    AppLanguage.ARABIC -> "الهدف"
                    AppLanguage.ENGLISH -> "Target"
                },
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = SheetLabelMuted,
                modifier = Modifier.padding(bottom = 10.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TasbihStrandEngine.TARGET_OPTIONS.forEach { option ->
                    val isSelected = selectedTarget == option
                    val label = if (option == 0) {
                        when (language) {
                            AppLanguage.AMHARIC -> "ያለ ገደብ"
                            AppLanguage.OROMIC -> "Daangaa malee"
                            AppLanguage.ARABIC -> "بلا حد"
                            AppLanguage.ENGLISH -> "No limit"
                        }
                    } else {
                        option.toString()
                    }
                    val pillShape = RoundedCornerShape(24.dp)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(pillShape)
                            .clickable { onSelectTarget(option) }
                            .testTag("tasbih_target_$option"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(pillShape)
                                .background(if (isSelected) accent else SheetCardBg)
                                .padding(
                                    horizontal = if (option == 0) 14.dp else 13.dp,
                                    vertical = 10.dp
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 13.5.sp,
                                color = if (isSelected) Color(0xFF0E0E0E) else Color(0xFFC2BFB9),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.AMHARIC -> "ድምፅ"
                    AppLanguage.OROMIC -> "Sagalee"
                    AppLanguage.ARABIC -> "الصوت"
                    AppLanguage.ENGLISH -> "Sound"
                },
                subtitle = null,
                checked = soundEnabled,
                accentColor = accent,
                onCheckedChange = onToggleSound,
                testTag = "tasbih_setting_sound"
            )
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.AMHARIC -> "ለስላሳ የዚክር ድምፅ"
                    AppLanguage.OROMIC -> "Sagalee zikrii lallaafaa"
                    AppLanguage.ARABIC -> "نطق الذكر بهدوء"
                    AppLanguage.ENGLISH -> "Soft dhikr voice-over"
                },
                subtitle = when (language) {
                    AppLanguage.AMHARIC -> "ዶቃው ሲንቀሳቀስ የተመረጠውን ዚክር በለስላሳ ድምፅ ይነበባል"
                    AppLanguage.OROMIC -> "Kollaan yoo socho'u zikrii filatame sagalee lallaafaan dubbisa"
                    AppLanguage.ARABIC -> "ينطق الذكر المختار بصوت هادئ عند حركة الخرزة"
                    AppLanguage.ENGLISH -> "Gently speaks the selected dhikr as each bead moves"
                },
                checked = voiceOverEnabled,
                accentColor = accent,
                onCheckedChange = onToggleVoiceOver,
                testTag = "tasbih_setting_voice_over"
            )
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.AMHARIC -> "ንዝረት"
                    AppLanguage.OROMIC -> "Hurgufama"
                    AppLanguage.ARABIC -> "الاهتزاز"
                    AppLanguage.ENGLISH -> "Vibration"
                },
                subtitle = null,
                checked = vibrationEnabled,
                accentColor = accent,
                onCheckedChange = onToggleVibration,
                testTag = "tasbih_setting_vibration"
            )
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.AMHARIC -> "በመንካት መቁጠር"
                    AppLanguage.OROMIC -> "Tuquudhaan lakkaa'uu"
                    AppLanguage.ARABIC -> "العد باللمس"
                    AppLanguage.ENGLISH -> "Tap to count"
                },
                subtitle = when (language) {
                    AppLanguage.AMHARIC -> "የትኛውንም ቦታ መንካት አንድ ዶቃ ይስባል"
                    AppLanguage.OROMIC -> "Iddoo kamiyyuu tuquun kollaa tokko harkisa"
                    AppLanguage.ARABIC -> "النقر في أي مكان يسحب خرزة واحدة"
                    AppLanguage.ENGLISH -> "A tap anywhere pulls one bead"
                },
                checked = tapToCount,
                accentColor = accent,
                onCheckedChange = onToggleTapToCount,
                testTag = "tasbih_setting_tap"
            )
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.AMHARIC -> "በድምፅ መቀነሻ ቁልፍ መቁጠር"
                    AppLanguage.OROMIC -> "Furtuu sagalee gad buusuun lakkaa'uu"
                    AppLanguage.ARABIC -> "العد بزر خفض الصوت"
                    AppLanguage.ENGLISH -> "Count with volume down"
                },
                subtitle = when (language) {
                    AppLanguage.AMHARIC -> "የድምፅ መቀነሻ ቁልፉ አንድ ዶቃ ይስባል"
                    AppLanguage.OROMIC -> "Furtuun sagalee kollaa tokko harkisa"
                    AppLanguage.ARABIC -> "زر خفض الصوت يسحب خرزة واحدة"
                    AppLanguage.ENGLISH -> "The volume down key pulls one bead"
                },
                checked = volumeDownToCount,
                accentColor = accent,
                onCheckedChange = onToggleVolumeDown,
                testTag = "tasbih_setting_volume_down"
            )
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.AMHARIC -> "ግራ እጅ"
                    AppLanguage.OROMIC -> "Harka bitaa"
                    AppLanguage.ARABIC -> "اليد اليسرى"
                    AppLanguage.ENGLISH -> "Left hand"
                },
                subtitle = when (language) {
                    AppLanguage.AMHARIC -> "ዶቃዎቹ በግራ በኩል ይሆናሉ"
                    AppLanguage.OROMIC -> "Kollaawwan karaa bitaarra jiraatu"
                    AppLanguage.ARABIC -> "الخرز على الجانب الأيسر"
                    AppLanguage.ENGLISH -> "Beads on the left side"
                },
                checked = leftHanded,
                accentColor = accent,
                onCheckedChange = onToggleLeftHanded,
                testTag = "tasbih_setting_left_hand"
            )
            SettingsToggleRow(
                title = when (language) {
                    AppLanguage.AMHARIC -> "ስክሪኑን እንደበራ አቆይ"
                    AppLanguage.OROMIC -> "Iskiriinii banaa godhi"
                    AppLanguage.ARABIC -> "إبقاء الشاشة مضاءة"
                    AppLanguage.ENGLISH -> "Keep screen on"
                },
                subtitle = null,
                checked = keepScreenOn,
                accentColor = accent,
                onCheckedChange = onToggleKeepScreenOn,
                testTag = "tasbih_setting_keep_screen_on"
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MaterialPreviewCard(
    material: TasbihMaterial,
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val beadBitmaps = material.beadVariantDrawables.map { ImageBitmap.imageResource(it) }
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .height(152.dp)
            .clip(shape)
            .background(SheetCardBg)
            .border(
                width = if (selected) 1.5.dp else 0.dp,
                color = if (selected) accentColor else Color.Transparent,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 2f || size.height <= 2f) return@Canvas
                val cx = size.width / 2f
                val beadW = size.width * when (material) {
                    TasbihMaterial.AMBER -> 0.28f
                    TasbihMaterial.TURQUOISE -> 0.30f
                    else -> 0.32f
                }
                val beadH = beadW * material.beadHeightToWidth
                val mid = size.height * 0.50f
                val centers = listOf(mid - beadH * 1.04f, mid, mid + beadH * 1.12f)
                val previewCordW = (size.width * 0.036f).coerceAtLeast(4.5f)
                with(TasbihTurquoiseRenderer) {
                    drawRealisticCord(
                        material = material,
                        cx = cx,
                        canvasH = size.height,
                        cordWidthPx = previewCordW,
                        baseSwayPx = 0f,
                        upperBeadBottomY = centers[1] + beadH * 0.48f,
                        lowerBeadTopY = centers[2] - beadH * 0.48f,
                        drawAmbientHalo = false
                    )
                }
                centers.forEachIndexed { idx, cy ->
                    val previewSlot = when (idx) {
                        0 -> 3
                        1 -> 1
                        else -> 6
                    }
                    if (material == TasbihMaterial.AMBER) {
                        with(TasbihTurquoiseRenderer) {
                            drawMaterialBead3D(
                                material = material,
                                slot = previewSlot,
                                cx = cx,
                                topY = cy - beadH / 2f,
                                pw = beadW,
                                ph = beadH,
                                canvasH = size.height
                            )
                        }
                    } else {
                        val sprite = if (beadBitmaps.size >= 5) {
                            when (idx) {
                                0 -> beadBitmaps[4] // heavily spiderweb-veined
                                1 -> beadBitmaps[1] // luminous smooth sky-blue with softbox window
                                else -> beadBitmaps[2] // diagonal veined
                            }
                        } else {
                            beadBitmaps[idx % beadBitmaps.size]
                        }
                        with(TasbihTurquoiseRenderer) {
                            drawPhotorealisticBead3D(
                                material = material,
                                bitmap = sprite,
                                slot = previewSlot,
                                cx = cx,
                                topY = cy - beadH / 2f,
                                pw = beadW,
                                ph = beadH,
                                canvasH = size.height
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 12.5.sp,
            color = if (selected) SheetTextPrimary else SheetTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                color = SheetTextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.5.sp,
                    color = SheetTextSecondary
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF0A0A0A),
                checkedTrackColor = accentColor,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = Color(0xFF8A8782),
                uncheckedTrackColor = Color(0xFF232323),
                uncheckedBorderColor = Color(0xFF3A3A3A)
            )
        )
    }
}

@Composable
internal fun TasbihResetConfirmDialog(
    language: AppLanguage,
    dhikrTitle: String,
    accentColor: Color,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1F1F1F),
        titleContentColor = SheetTextPrimary,
        textContentColor = SheetTextSecondary,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = when (language) {
                    AppLanguage.AMHARIC -> "$dhikrTitle ይጀመር?"
                    AppLanguage.OROMIC -> "$dhikrTitle deebi'ee jalqabu?"
                    AppLanguage.ARABIC -> "إعادة ضبط $dhikrTitle؟"
                    AppLanguage.ENGLISH -> "Reset $dhikrTitle?"
                },
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp
            )
        },
        text = {
            Text(
                text = when (language) {
                    AppLanguage.AMHARIC -> "ይህ ቆጠራ ወደ ዜሮ ይመለሳል። የዛሬው ጠቅላላ ይቀመጣል።"
                    AppLanguage.OROMIC -> "Lakkaa'i kun gara zeerootti deebi'a. Waliigalli har'aa ni tura."
                    AppLanguage.ARABIC -> "سيعود هذا العداد إلى الصفر مع حفظ إجمالي اليوم."
                    AppLanguage.ENGLISH -> "This count will return to zero. Today's total is kept."
                },
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 14.sp
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = when (language) {
                        AppLanguage.AMHARIC -> "ተወው"
                        AppLanguage.OROMIC -> "Dhiisi"
                        AppLanguage.ARABIC -> "إلغاء"
                        AppLanguage.ENGLISH -> "Cancel"
                    },
                    fontFamily = PlusJakartaSansFontFamily,
                    color = SheetTextPrimary
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("tasbih_reset_confirm_button")
            ) {
                Text(
                    text = when (language) {
                        AppLanguage.AMHARIC -> "እንደገና ጀምር"
                        AppLanguage.OROMIC -> "Jalqabi"
                        AppLanguage.ARABIC -> "إعادة"
                        AppLanguage.ENGLISH -> "Reset"
                    },
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor
                )
            }
        }
    )
}
