package com.qshhb.reminder.data

import android.content.Context
import com.qshhb.reminder.util.CalendarManager
import com.qshhb.reminder.util.CardBackgroundImageManager
import com.qshhb.reminder.util.ReminderScheduler
import com.qshhb.reminder.widget.WidgetUpdateHelper

/** 数据提交后的系统同步与资源清理，便于独立验证 Repository 的写入行为。 */
internal interface ReminderSideEffects {
    fun cancelAlarms(item: ReminderItem)
    fun syncReminder(item: ReminderItem)
    fun cancelReminder(item: ReminderItem)
    suspend fun deleteBackgroundImage(fileName: String)
    suspend fun pruneBackgroundImages(reminders: List<ReminderItem>)
    suspend fun notifyDataChanged(repository: ReminderRepository)
}

internal class AndroidReminderSideEffects(context: Context) : ReminderSideEffects {
    private val app = context.applicationContext

    override fun cancelAlarms(item: ReminderItem) {
        ReminderScheduler.cancelReminder(app, item)
    }

    override fun syncReminder(item: ReminderItem) {
        ReminderScheduler.scheduleReminder(app, item)
        CalendarManager.addOrUpdateEvent(app, item)
        ReminderScheduler.updateActiveNotification(app, item)
    }

    override fun cancelReminder(item: ReminderItem) {
        cancelAlarms(item)
        CalendarManager.deleteEvent(app, item)
    }

    override suspend fun deleteBackgroundImage(fileName: String) {
        CardBackgroundImageManager.deleteImage(app, fileName)
    }

    override suspend fun pruneBackgroundImages(reminders: List<ReminderItem>) {
        CardBackgroundImageManager.pruneOrphans(app, reminders)
    }

    override suspend fun notifyDataChanged(repository: ReminderRepository) {
        WidgetUpdateHelper.updateAllWidgets(app)
        BackupPreferences.saveLastDataChangeTimestamp(app, System.currentTimeMillis())
        BackupPreferences.triggerAutoBackup(app, repository)
    }
}
