package com.example.model

enum class KhatmNotificationAction {
    OPEN_SURAH_PAGE,
    OPEN_CURRENT_READING,
    OPEN_GUIDE,
    OPEN_REMINDERS_SETTINGS,
    OPEN_AUDIO_MANAGER,
    OPEN_MUSHAF_SELECTOR,
    OPEN_ROADMAP_TAB,
    OPEN_GROUP_TAB
}

data class KhatmNotificationItem(
    val id: String,
    val title: String,
    val dateLabel: String,
    val buttonLabel: String,
    val action: KhatmNotificationAction,
    val targetPage: Int? = null,
    val guideHeading: String? = null,
    val guideBody: String? = null,
    val isPinned: Boolean = false
)
