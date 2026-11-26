package com.qshhb.reminder.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import com.qshhb.reminder.data.ReminderItem
import com.qshhb.reminder.data.ReminderRepository
import com.qshhb.reminder.data.AppThemeOption
import com.qshhb.reminder.data.themeOptionFlow
import com.qshhb.reminder.data.saveThemeOption
import com.qshhb.reminder.data.pureBlackFlow
import com.qshhb.reminder.data.savePureBlack
import com.qshhb.reminder.data.cardColoringFlow
import com.qshhb.reminder.data.saveCardColoring
import com.qshhb.reminder.data.dynamicColorFlow
import com.qshhb.reminder.data.saveDynamicColor
import com.qshhb.reminder.data.colorPaletteFlow
import com.qshhb.reminder.data.saveColorPalette
import com.qshhb.reminder.data.AppColorPalette
import com.qshhb.reminder.data.AppDefaultPage
import com.qshhb.reminder.data.saveDefaultPage
import com.qshhb.reminder.data.customColorFlow
import com.qshhb.reminder.data.saveCustomColor
import com.qshhb.reminder.data.predictiveBackFlow
import com.qshhb.reminder.data.savePredictiveBack
import com.qshhb.reminder.data.viewModeFlow
import com.qshhb.reminder.data.saveViewMode
import com.qshhb.reminder.data.scrollBehaviorFlow
import com.qshhb.reminder.data.saveScrollBehavior
import com.qshhb.reminder.data.NotificationStyleOption
import com.qshhb.reminder.data.BackupPreferences
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.Flow

class SettingsViewModel(private val reminderRepository: ReminderRepository) : ViewModel() {

    fun generateBackupFileName(): String {
        val timestamp = LocalDateTime.now()
            .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.getDefault()))
        return "reminder-backup-$timestamp.json"
    }

    fun themePreferenceFlow(context: Context): Flow<AppThemeOption> = themeOptionFlow(context)

    suspend fun updateThemePreference(context: Context, option: AppThemeOption) {
        saveThemeOption(context, option)
        BackupPreferences.saveLastDataChangeTimestamp(context, System.currentTimeMillis())
        BackupPreferences.triggerAutoBackup(context, reminderRepository)
    }

    fun getAllRemindersStream(): Flow<List<ReminderItem>> = reminderRepository.getAllRemindersStream()

    fun pureBlackPreferenceFlow(context: Context): Flow<Boolean> = pureBlackFlow(context)

    fun cardColoringPreferenceFlow(context: Context): Flow<Boolean> = cardColoringFlow(context)

    fun dynamicColorPreferenceFlow(context: Context): Flow<Boolean> = dynamicColorFlow(context)

    fun colorPalettePreferenceFlow(context: Context): Flow<AppColorPalette> = colorPaletteFlow(context)

    suspend fun updateColorPalettePreference(context: Context, palette: AppColorPalette) {
        saveColorPalette(context, palette)
        BackupPreferences.saveLastDataChangeTimestamp(context, System.currentTimeMillis())
        BackupPreferences.triggerAutoBackup(context, reminderRepository)
    }

    fun customColorPreferenceFlow(context: Context): Flow<Int> = customColorFlow(context)

    suspend fun updateCustomColorPreference(context: Context, color: Int) {
        saveCustomColor(context, color)
        BackupPreferences.saveLastDataChangeTimestamp(context, System.currentTimeMillis())
        BackupPreferences.triggerAutoBackup(context, reminderRepository)
    }

    suspend fun updatePureBlackPreference(context: Context, enabled: Boolean) {
        savePureBlack(context, enabled)
        BackupPreferences.saveLastDataChangeTimestamp(context, System.currentTimeMillis())
        BackupPreferences.triggerAutoBackup(context, reminderRepository)
    }

    suspend fun updateCardColoringPreference(context: Context, enabled: Boolean) {
        saveCardColoring(context, enabled)
        BackupPreferences.saveLastDataChangeTimestamp(context, System.currentTimeMillis())
        BackupPreferences.triggerAutoBackup(context, reminderRepository)
    }

    suspend fun updateDynamicColorPreference(context: Context, enabled: Boolean) {
        saveDynamicColor(context, enabled)
        BackupPreferences.saveLastDataChangeTimestamp(context, System.currentTimeMillis())
        BackupPreferences.triggerAutoBackup(context, reminderRepository)
    }

    fun predictiveBackPreferenceFlow(context: Context): Flow<Boolean> = predictiveBackFlow(context)

    suspend fun updatePredictiveBackPreference(context: Context, enabled: Boolean) {
        savePredictiveBack(context, enabled)
        BackupPreferences.saveLastDataChangeTimestamp(context, System.currentTimeMillis())
        BackupPreferences.triggerAutoBackup(context, reminderRepository)
    }

    fun defaultPageFlow(context: Context): Flow<AppDefaultPage> = com.qshhb.reminder.data.defaultPageFlow(context)

    suspend fun updateDefaultPage(context: Context, page: AppDefaultPage) {
        saveDefaultPage(context, page)
        BackupPreferences.saveLastDataChangeTimestamp(context, System.currentTimeMillis())
        BackupPreferences.triggerAutoBackup(context, reminderRepository)
    }

    fun homeCategoryPreferenceFlow(context: Context): Flow<Boolean> = com.qshhb.reminder.data.homeCategoryFlow(context)

    suspend fun updateHomeCategoryPreference(context: Context, enabled: Boolean) {
        com.qshhb.reminder.data.saveHomeCategory(context, enabled)
        BackupPreferences.saveLastDataChangeTimestamp(context, System.currentTimeMillis())
        BackupPreferences.triggerAutoBackup(context, reminderRepository)
    }

    fun scrollBehaviorPreferenceFlow(context: Context): Flow<String?> = scrollBehaviorFlow(context)

    suspend fun updateScrollBehaviorPreference(context: Context, behavior: String) {
        saveScrollBehavior(context, behavior)
        BackupPreferences.saveLastDataChangeTimestamp(context, System.currentTimeMillis())
        BackupPreferences.triggerAutoBackup(context, reminderRepository)
    }

    fun notificationStylePreferenceFlow(context: Context): Flow<NotificationStyleOption> =
        com.qshhb.reminder.data.notificationStyleFlow(context)

    suspend fun updateNotificationStylePreference(context: Context, style: NotificationStyleOption) {
        com.qshhb.reminder.data.saveNotificationStyle(context, style)
    }

    fun miIslandBypassPreferenceFlow(context: Context): Flow<Boolean> =
        com.qshhb.reminder.data.miIslandBypassFlow(context)

    suspend fun updateMiIslandBypassPreference(context: Context, enabled: Boolean) {
        com.qshhb.reminder.data.saveMiIslandBypass(context, enabled)
    }
}

