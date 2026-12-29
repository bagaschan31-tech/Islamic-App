package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.core.model.DailyWorshipLog
import com.example.core.model.DoaBookmarkItem
import com.example.core.model.DoaHistoryItem
import com.example.core.model.DzikirFavoriteItem
import com.example.core.model.DzikirItemProgress
import com.example.core.model.DzikirMode
import com.example.core.model.PersonalWorshipTarget
import com.example.core.model.TargetLinkedSource
import com.example.core.model.TargetPeriod
import com.example.core.model.TargetUnit
import com.example.core.model.TasbihActiveState
import com.example.core.model.TasbihSessionRecord
import com.example.core.model.WorshipChecklistEntry
import com.example.core.model.WorshipItemType

@Entity(tableName = "tasbih_active_state")
data class TasbihActiveStateEntity(
    @PrimaryKey val id: Int = 1,
    val presetId: String,
    val count: Int,
    val targetCount: Int,
    val updatedAt: Long,
    val schemaVersion: Int = 1
) {
    fun toDomain(): TasbihActiveState = TasbihActiveState(
        presetId = presetId,
        count = count.coerceAtLeast(0),
        targetCount = targetCount.coerceAtLeast(1),
        updatedAt = updatedAt
    )
}

@Entity(tableName = "tasbih_sessions")
data class TasbihSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val presetId: String,
    val presetTitle: String,
    val arabicText: String,
    val count: Int,
    val targetCount: Int,
    val completedTarget: Boolean,
    val dateKey: String,
    val createdAt: Long,
    val schemaVersion: Int = 1
) {
    fun toDomain(): TasbihSessionRecord = TasbihSessionRecord(
        id = id,
        presetId = presetId,
        presetTitle = presetTitle,
        arabicText = arabicText,
        count = count,
        targetCount = targetCount,
        completedTarget = completedTarget,
        dateKey = dateKey,
        createdAt = createdAt
    )
}

@Entity(tableName = "daily_worship_logs")
data class DailyWorshipLogEntity(
    @PrimaryKey val dateKey: String,
    val tasbihTotalCount: Int,
    val tasbihSessionCount: Int,
    val morningDzikirDone: Boolean,
    val eveningDzikirDone: Boolean,
    val afterPrayerDzikirCount: Int,
    val updatedAt: Long,
    val schemaVersion: Int = 1
) {
    fun toDomain(): DailyWorshipLog = DailyWorshipLog(
        dateKey = dateKey,
        tasbihTotalCount = tasbihTotalCount,
        tasbihSessionCount = tasbihSessionCount,
        morningDzikirDone = morningDzikirDone,
        eveningDzikirDone = eveningDzikirDone,
        afterPrayerDzikirCount = afterPrayerDzikirCount,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "dzikir_progress")
data class DzikirProgressEntity(
    @PrimaryKey val id: String,
    val mode: String,
    val itemId: String,
    val currentCount: Int,
    val targetCount: Int,
    val isCompleted: Boolean,
    val dateKey: String,
    val updatedAt: Long,
    val schemaVersion: Int = 1
) {
    fun toDomain(): DzikirItemProgress = DzikirItemProgress(
        id = id,
        mode = runCatching { DzikirMode.valueOf(mode) }.getOrDefault(DzikirMode.PAGI),
        itemId = itemId,
        currentCount = currentCount.coerceAtLeast(0),
        targetCount = targetCount.coerceAtLeast(1),
        isCompleted = isCompleted,
        dateKey = dateKey,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "dzikir_favorites")
data class DzikirFavoriteEntity(
    @PrimaryKey val itemKey: String,
    val mode: String,
    val itemId: String,
    val title: String,
    val arabicText: String,
    val reference: String,
    val createdAt: Long,
    val schemaVersion: Int = 1
) {
    fun toDomain(): DzikirFavoriteItem = DzikirFavoriteItem(
        itemKey = itemKey,
        mode = runCatching { DzikirMode.valueOf(mode) }.getOrDefault(DzikirMode.PAGI),
        itemId = itemId,
        title = title,
        arabicText = arabicText,
        reference = reference,
        createdAt = createdAt
    )
}

@Entity(tableName = "doa_bookmarks")
data class DoaBookmarkEntity(
    @PrimaryKey val doaId: String,
    val title: String,
    val categoryName: String,
    val arabicText: String,
    val transliteration: String,
    val translation: String,
    val reference: String,
    val createdAt: Long,
    val schemaVersion: Int = 1
) {
    fun toDomain(): DoaBookmarkItem = DoaBookmarkItem(
        doaId = doaId,
        title = title,
        categoryName = categoryName,
        arabicText = arabicText,
        transliteration = transliteration,
        translation = translation,
        reference = reference,
        createdAt = createdAt
    )
}

@Entity(tableName = "doa_history")
data class DoaHistoryEntity(
    @PrimaryKey val doaId: String,
    val title: String,
    val categoryName: String,
    val openedAt: Long,
    val schemaVersion: Int = 1
) {
    fun toDomain(): DoaHistoryItem = DoaHistoryItem(
        doaId = doaId,
        title = title,
        categoryName = categoryName,
        openedAt = openedAt
    )
}

// --- Phase 9: Daily Worship Tracker Entities ---

@Entity(
    tableName = "worship_checklist_entries",
    indices = [Index(value = ["dateKey"], name = "index_worship_checklist_dateKey")]
)
data class WorshipChecklistEntryEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val itemId: String,
    val category: String,
    val isCompleted: Boolean,
    val completedAt: Long,
    val note: String
) {
    fun toDomain(): WorshipChecklistEntry? {
        val type = WorshipItemType.fromId(itemId) ?: return null
        return WorshipChecklistEntry(
            dateKey = dateKey,
            itemType = type,
            isCompleted = isCompleted,
            completedAt = completedAt,
            note = note
        )
    }
}

@Entity(tableName = "worship_personal_targets")
data class PersonalWorshipTargetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String,
    val period: String,
    val unit: String,
    val targetValue: Int,
    val linkedSource: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): PersonalWorshipTarget = PersonalWorshipTarget(
        id = id,
        title = title,
        description = description,
        period = TargetPeriod.fromStorage(period),
        unit = TargetUnit.fromStorage(unit),
        targetValue = targetValue.coerceAtLeast(1),
        linkedSource = TargetLinkedSource.fromStorage(linkedSource),
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(
    tableName = "worship_target_logs",
    indices = [
        Index(value = ["targetId"], name = "index_worship_target_logs_targetId"),
        Index(value = ["periodKey"], name = "index_worship_target_logs_periodKey")
    ]
)
data class WorshipTargetLogEntity(
    @PrimaryKey val id: String,
    val targetId: Long,
    val periodKey: String,
    val currentValue: Int,
    val targetValueSnapshot: Int,
    val isCompleted: Boolean,
    val updatedAt: Long
)

@Entity(
    tableName = "worship_quran_daily_ayahs",
    indices = [Index(value = ["dateKey"], name = "index_worship_quran_dateKey")]
)
data class WorshipQuranReadAyahEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val surahNumber: Int,
    val surahNameLatin: String,
    val ayahNumber: Int,
    val mushafPage: Int,
    val recordedAt: Long
)
