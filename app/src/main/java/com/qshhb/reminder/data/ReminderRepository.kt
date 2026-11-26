@file:OptIn(ExperimentalSerializationApi::class)

package com.qshhb.reminder.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.ExperimentalSerializationApi

/**
 * Repository that provides insert, update, delete, and retrieve of [ReminderItem] from a given data source.
 */
class ReminderRepository internal constructor(
    private val reminderDao: ReminderDao,
    private val sideEffects: ReminderSideEffects
) {
    constructor(reminderDao: ReminderDao, context: Context) :
        this(reminderDao, AndroidReminderSideEffects(context))

    fun getAllRemindersStream(): Flow<List<ReminderItem>> = reminderDao.getAllReminders()

    suspend fun getAllRemindersList(): List<ReminderItem> = reminderDao.getAllRemindersList()

    /** 含回收站的全表查询：仅供背景图孤儿清理等需要全量引用的场景使用 */
    suspend fun getAllRemindersIncludingRecycleBinList(): List<ReminderItem> =
        reminderDao.getAllRemindersIncludingRecycleBinList()

    fun getRecycleBinRemindersStream(): Flow<List<ReminderItem>> = reminderDao.getRecycleBinReminders()

    suspend fun getRecycleBinRemindersList(): List<ReminderItem> = reminderDao.getRecycleBinRemindersList()

    /** 备份数据源：含保险柜事件（恢复备份时 isInSafe 字段随数据保留，直接回到保险柜）；不含回收站 */
    fun getBackupRemindersStream(): Flow<List<ReminderItem>> = reminderDao.getBackupReminders()

    suspend fun getBackupRemindersList(): List<ReminderItem> = reminderDao.getBackupRemindersList()

    fun getSafeRemindersStream(): Flow<List<ReminderItem>> = reminderDao.getSafeReminders()

    suspend fun getSafeRemindersList(): List<ReminderItem> = reminderDao.getSafeRemindersList()

    fun getReminderStream(id: Int): Flow<ReminderItem?> = reminderDao.getReminder(id)

    suspend fun getReminderById(id: Int): ReminderItem? = reminderDao.getReminderById(id)

    fun getDistinctTagsStream(): Flow<List<String>> = reminderDao.getDistinctTags()

    suspend fun insertReminder(item: ReminderItem): Long {
        val id = reminderDao.insert(item)
        syncReminder(item.copy(id = id.toInt()))
        notifyDataChanged()
        return id
    }

    suspend fun updateReminder(item: ReminderItem) {
        val previous = reminderDao.getReminderById(item.id) ?: return
        reminderDao.update(item)
        // 用旧配置取消全部旧闹钟，避免减少提醒时间条目后遗漏旧索引。
        sideEffects.cancelAlarms(previous)
        syncReminder(item)
        notifyDataChanged()
    }

    suspend fun deleteReminderById(id: Int) {
        val item = getReminderById(id)
        if (item != null) {
            sideEffects.cancelReminder(item)
            sideEffects.deleteBackgroundImage(item.cardBackgroundImagePath)
        }
        reminderDao.deleteById(id)
        notifyDataChanged()
    }

    suspend fun deleteRemindersByIds(ids: Set<Int>) {
        if (ids.isEmpty()) return
        ids.forEach { id ->
            val item = getReminderById(id)
            if (item != null) {
                sideEffects.cancelReminder(item)
                sideEffects.deleteBackgroundImage(item.cardBackgroundImagePath)
            }
        }
        reminderDao.deleteByIds(ids.toList())
        notifyDataChanged()
    }

    /**
     * 移入回收站：与删除路径一致地取消闹钟调度并移除系统日历事件，
     * 但保留背景图文件（恢复后仍可用），并记录进入回收站时间。
     * 数据变更后的 widget 刷新与自动备份触发链与删除保持一致。
     */
    suspend fun moveToRecycleBin(ids: Set<Int>) {
        if (ids.isEmpty()) return
        ids.forEach { id ->
            val item = getReminderById(id)
            if (item != null) {
                sideEffects.cancelReminder(item)
            }
        }
        reminderDao.moveToRecycleBin(ids.toList(), System.currentTimeMillis())
        notifyDataChanged()
    }

    /**
     * 从回收站恢复：清除回收标记后重建闹钟调度、系统日历事件与常驻通知，
     * 调度链与普通插入、更新保持一致。
     */
    suspend fun restoreReminders(ids: Set<Int>) {
        if (ids.isEmpty()) return
        reminderDao.restoreFromRecycleBin(ids.toList())
        ids.forEach { id ->
            val item = getReminderById(id)
            if (item != null) {
                syncReminder(item)
            }
        }
        notifyDataChanged()
    }

    /** 永久删除回收站内全部事件（复用完整删除路径，含背景图清理与备份触发） */
    suspend fun clearRecycleBin() {
        val items = getRecycleBinRemindersList()
        if (items.isEmpty()) return
        deleteRemindersByIds(items.map { it.id }.toSet())
    }

    /**
     * 移入保险柜：与回收站一致地取消闹钟调度并移除系统日历事件（隐私事件不产生任何系统侧痕迹），
     * 但保留背景图文件（移出后仍可用），并记录进入保险柜时间。
     * 保险柜事件仍参与备份（isInSafe 随序列化保留），数据变更后的自动备份触发链与回收站保持一致。
     */
    suspend fun moveToSafe(ids: Set<Int>) {
        if (ids.isEmpty()) return
        ids.forEach { id ->
            val item = getReminderById(id)
            if (item != null) {
                sideEffects.cancelReminder(item)
            }
        }
        reminderDao.moveToSafe(ids.toList(), System.currentTimeMillis())
        notifyDataChanged()
    }

    /**
     * 从保险柜移出（恢复为活跃事件）：清除保险柜标记后重建闹钟调度、系统日历事件与常驻通知，
     * 调度链与 restoreReminders 保持一致。
     */
    suspend fun restoreFromSafe(ids: Set<Int>) {
        if (ids.isEmpty()) return
        reminderDao.restoreFromSafe(ids.toList())
        ids.forEach { id ->
            val item = getReminderById(id)
            if (item != null) {
                syncReminder(item)
            }
        }
        notifyDataChanged()
    }

    suspend fun deleteAllReminders() {
        replaceAllReminders(emptyList())
    }

    /**
     * 覆盖恢复：资源已准备后在事务内替换记录，提交成功才取消旧调度、同步新 ID，
     * 最后按全表引用清理图片（包括保险柜和回收站），并统一刷新组件、触发备份。
     */
    suspend fun replaceAllReminders(items: List<ReminderItem>) {
        val previous = reminderDao.getAllRemindersIncludingRecycleBinList()
        val replacements = items.map { it.copy(id = 0) }
        val generatedIds = reminderDao.replaceAll(replacements)

        previous.forEach { sideEffects.cancelReminder(it) }
        replacements.zip(generatedIds).forEach { (item, id) ->
            syncReminder(item.copy(id = id.toInt()))
        }
        sideEffects.pruneBackgroundImages(reminderDao.getAllRemindersIncludingRecycleBinList())
        notifyDataChanged()
    }

    private fun syncReminder(item: ReminderItem) {
        if (item.isInSafe || item.isInRecycleBin) {
            sideEffects.cancelReminder(item)
        } else {
            sideEffects.syncReminder(item)
        }
    }

    private suspend fun notifyDataChanged() {
        sideEffects.notifyDataChanged(this)
    }
}
