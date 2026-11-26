package com.qshhb.reminder.data

import com.qshhb.reminder.util.CardBackgroundImageStore
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.util.Base64
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ReminderRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val dao = MemoryReminderDao()
    private val effects = RecordingSideEffects(dao)
    private val repository = ReminderRepository(dao, effects)

    private fun reminder(id: Int = 0, image: String = "") = ReminderItem(
        id = id,
        title = "测试提醒",
        date = LocalDate.of(2030, 1, 10),
        type = ReminderType.ANNUAL,
        isLunar = false,
        tag = "",
        isPinned = false,
        cardBackgroundImagePath = image,
        notificationConfig = ReminderNotificationConfig(
            isEnabled = true,
            useAppNotification = true,
            useSystemCalendar = true,
            notificationTimes = listOf(NotificationTime(0, LocalTime.of(9, 0)))
        )
    )

    @Test
    fun `新增记录使用入库后的ID同步且只通知一次`() = runBlocking {
        val item = reminder()
        val id = repository.insertReminder(item)

        assertTrue(id > 0)
        assertEquals(listOf(item.copy(id = id.toInt())), effects.synced)
        assertEquals(effects.synced.single(), dao.getReminderById(id.toInt()))
        assertEquals(1, effects.dataChangeCount)
    }

    @Test
    fun `修改时间时取消旧配置并同步新配置`() = runBlocking {
        val previous = reminder(id = 12).copy(
            notificationConfig = reminder().notificationConfig.copy(
                notificationTimes = (0 until 12).map {
                    NotificationTime(it, LocalTime.of(9, 0))
                }
            )
        )
        dao.insert(previous)
        val updated = previous.copy(
            notificationConfig = previous.notificationConfig.copy(
                notificationTimes = listOf(NotificationTime(0, LocalTime.of(18, 0)))
            )
        )

        repository.updateReminder(updated)

        assertEquals(listOf(previous), effects.cancelledAlarms)
        assertEquals(listOf(updated), effects.synced)
        assertEquals(listOf("cancelAlarms:12", "sync:12", "dataChanged"), effects.operations)
        assertEquals(updated, dao.getReminderById(12))
    }

    @Test
    fun `关闭提醒立即提交关闭配置并撤销旧闹钟`() = runBlocking {
        val previous = reminder(id = 12)
        dao.insert(previous)
        val disabled = previous.copy(notificationConfig = previous.notificationConfig.copy(isEnabled = false))

        repository.updateReminder(disabled)

        assertEquals(listOf(previous), effects.cancelledAlarms)
        assertEquals(listOf(disabled), effects.synced)
        assertFalse(effects.synced.single().notificationConfig.isEnabled)
    }

    @Test
    fun `切换提醒渠道立即同步新的渠道配置`() = runBlocking {
        val previous = reminder(id = 12)
        dao.insert(previous)
        val calendarOnly = previous.copy(
            notificationConfig = previous.notificationConfig.copy(useAppNotification = false)
        )

        repository.updateReminder(calendarOnly)

        assertEquals(listOf(previous), effects.cancelledAlarms)
        assertEquals(listOf(calendarOnly), effects.synced)
        assertEquals(calendarOnly, dao.getReminderById(12))
    }

    @Test
    fun `插入保险柜和回收站记录只清理系统调度`() = runBlocking {
        val safe = reminder().copy(isInSafe = true)
        val recycled = reminder().copy(isInRecycleBin = true)

        val safeId = repository.insertReminder(safe).toInt()
        val recycledId = repository.insertReminder(recycled).toInt()

        assertTrue(effects.synced.isEmpty())
        assertEquals(listOf(safe.copy(id = safeId), recycled.copy(id = recycledId)), effects.cancelled)
    }

    @Test
    fun `编辑保险柜记录不会重新建立调度`() = runBlocking {
        val previous = reminder(id = 12).copy(isInSafe = true)
        dao.insert(previous)
        val updated = previous.copy(notes = "隐私备注")

        repository.updateReminder(updated)

        assertTrue(effects.synced.isEmpty())
        assertEquals(listOf(updated), effects.cancelled)
        assertEquals(updated, dao.getReminderById(12))
    }

    @Test
    fun `覆盖恢复保留压缩包图片以及保险柜和回收站的图片`() = runBlocking {
        val directory = temporaryFolder.newFolder("images")
        val store = CardBackgroundImageStore(directory)
        effects.imageStore = store
        val old = reminder(id = 12, image = "old.webp")
        dao.insert(old)
        File(directory, "old.webp").writeBytes(byteArrayOf(1))
        val newBytes = byteArrayOf(2, 3, 4)
        store.restoreImages(mapOf(
            "new.webp" to newBytes,
            "safe.webp" to byteArrayOf(5),
            "recycled.webp" to byteArrayOf(6)
        ))

        repository.replaceAllReminders(listOf(
            reminder(id = 100, image = "new.webp"),
            reminder(id = 200, image = "safe.webp").copy(isInSafe = true),
            reminder(id = 300, image = "recycled.webp").copy(isInRecycleBin = true)
        ))

        assertArrayEquals(newBytes, File(directory, "new.webp").readBytes())
        assertTrue(File(directory, "safe.webp").isFile)
        assertTrue(File(directory, "recycled.webp").isFile)
        assertFalse(File(directory, "old.webp").exists())
        assertEquals(3, effects.prunedReferences.single().size)
        assertEquals(1, effects.synced.size)
        assertEquals(listOf(41, 42, 43), dao.getAllRemindersIncludingRecycleBinList().map { it.id })
        assertEquals(41, effects.synced.single().id)
        assertEquals(old, effects.cancelled.first())
        assertEquals(1, effects.dataChangeCount)
        assertTrue(effects.operations.indexOf("pruneImages") > effects.operations.indexOf("sync:41"))
    }

    @Test
    fun `覆盖恢复保留旧版JSON的Base64图片`() = runBlocking {
        val directory = temporaryFolder.newFolder("legacy-images")
        val store = CardBackgroundImageStore(directory)
        effects.imageStore = store
        val bytes = byteArrayOf(7, 8, 9)
        store.restoreFromBackup(mapOf("legacy.webp" to Base64.getEncoder().encodeToString(bytes)))

        repository.replaceAllReminders(listOf(reminder(id = 100, image = "legacy.webp")))

        assertArrayEquals(bytes, File(directory, "legacy.webp").readBytes())
        assertEquals("legacy.webp", effects.prunedReferences.single().single().cardBackgroundImagePath)
    }

    @Test
    fun `覆盖恢复失败不会取消旧调度或清理图片`() = runBlocking {
        val directory = temporaryFolder.newFolder("failed-restore")
        val store = CardBackgroundImageStore(directory)
        effects.imageStore = store
        val previous = reminder(id = 12, image = "old.webp")
        dao.insert(previous)
        File(directory, "old.webp").writeBytes(byteArrayOf(1))
        store.restoreImages(mapOf("new.webp" to byteArrayOf(2)))
        dao.failReplacement = true

        expectFailure { repository.replaceAllReminders(listOf(reminder(image = "new.webp"))) }

        assertEquals(listOf(previous), dao.getAllRemindersIncludingRecycleBinList())
        assertTrue(File(directory, "old.webp").isFile)
        assertTrue(File(directory, "new.webp").isFile)
        assertTrue(effects.operations.isEmpty())
    }

    @Test
    fun `空备份覆盖恢复清理旧调度和孤儿图片并只通知一次`() = runBlocking {
        val directory = temporaryFolder.newFolder("empty-restore")
        effects.imageStore = CardBackgroundImageStore(directory)
        val previous = reminder(id = 12, image = "old.webp")
        dao.insert(previous)
        File(directory, "old.webp").writeBytes(byteArrayOf(1))

        repository.replaceAllReminders(emptyList())

        assertTrue(dao.getAllRemindersIncludingRecycleBinList().isEmpty())
        assertEquals(listOf(previous), effects.cancelled)
        assertTrue(effects.synced.isEmpty())
        assertFalse(File(directory, "old.webp").exists())
        assertEquals(1, effects.dataChangeCount)
    }

    @Test
    fun `写入失败不会发布系统同步或数据变更`() = runBlocking {
        val previous = reminder(id = 12)
        dao.insert(previous)
        dao.failWrites = true

        expectFailure { repository.insertReminder(reminder()) }
        expectFailure { repository.updateReminder(previous.copy(notes = "修改")) }

        assertEquals(listOf(previous), dao.getAllRemindersIncludingRecycleBinList())
        assertTrue(effects.operations.isEmpty())
    }

    @Test
    fun `编辑已经删除的记录不会创建孤立的系统提醒`() = runBlocking {
        repository.updateReminder(reminder(id = 999))

        assertTrue(effects.operations.isEmpty())
        assertTrue(dao.getAllRemindersIncludingRecycleBinList().isEmpty())
    }

    @Test
    fun `从回收站和保险柜恢复均按最新记录重建调度`() = runBlocking {
        dao.insert(reminder(id = 12).copy(isInRecycleBin = true, recycleBinTime = 100))
        dao.insert(reminder(id = 13).copy(isInSafe = true, safeTime = 100))

        repository.restoreReminders(setOf(12))
        repository.restoreFromSafe(setOf(13))

        assertEquals(listOf(12, 13), effects.synced.map { it.id })
        assertTrue(effects.synced.none { it.isInSafe || it.isInRecycleBin })
        assertEquals(2, effects.dataChangeCount)
    }

    private suspend fun expectFailure(block: suspend () -> Unit) {
        try {
            block()
            fail("预期数据库操作失败")
        } catch (_: IllegalStateException) {
        }
    }

    private class RecordingSideEffects(private val dao: MemoryReminderDao) : ReminderSideEffects {
        val synced = mutableListOf<ReminderItem>()
        val cancelled = mutableListOf<ReminderItem>()
        val cancelledAlarms = mutableListOf<ReminderItem>()
        val operations = mutableListOf<String>()
        val prunedReferences = mutableListOf<List<ReminderItem>>()
        var dataChangeCount = 0
        var imageStore: CardBackgroundImageStore? = null

        override fun cancelAlarms(item: ReminderItem) {
            cancelledAlarms += item
            operations += "cancelAlarms:${item.id}"
        }

        override fun syncReminder(item: ReminderItem) {
            // 同步只能发生在记录已写入之后，且必须使用实际入库 ID。
            assertEquals(item, dao.items[item.id])
            synced += item
            operations += "sync:${item.id}"
        }

        override fun cancelReminder(item: ReminderItem) {
            cancelled += item
            operations += "cancel:${item.id}"
        }

        override suspend fun deleteBackgroundImage(fileName: String) {
            operations += "deleteImage:$fileName"
        }

        override suspend fun pruneBackgroundImages(reminders: List<ReminderItem>) {
            assertEquals(dao.items.values.toList(), reminders)
            prunedReferences += reminders
            imageStore?.pruneOrphans(reminders)
            operations += "pruneImages"
        }

        override suspend fun notifyDataChanged(repository: ReminderRepository) {
            dataChangeCount++
            operations += "dataChanged"
        }
    }

    private class MemoryReminderDao : ReminderDao {
        val items = linkedMapOf<Int, ReminderItem>()
        private var nextId = 41
        var failWrites = false
        var failReplacement = false

        override suspend fun insert(item: ReminderItem): Long {
            check(!failWrites) { "测试写入失败" }
            val id = if (item.id == 0) nextId++ else item.id
            items[id] = item.copy(id = id)
            return id.toLong()
        }

        override suspend fun insertAll(items: List<ReminderItem>): List<Long> = items.map { insert(it) }

        override suspend fun replaceAll(items: List<ReminderItem>): List<Long> {
            check(!failReplacement) { "测试替换失败" }
            return super.replaceAll(items)
        }

        override suspend fun update(item: ReminderItem) {
            check(!failWrites) { "测试写入失败" }
            if (item.id in items) items[item.id] = item
        }

        override suspend fun delete(item: ReminderItem) { items.remove(item.id) }
        override suspend fun deleteById(id: Int) { items.remove(id) }
        override suspend fun deleteByIds(ids: List<Int>) { ids.forEach { items.remove(it) } }
        override suspend fun deleteAll() { items.clear() }
        override suspend fun getReminderById(id: Int): ReminderItem? = items[id]
        override fun getReminder(id: Int): Flow<ReminderItem?> = flowOf(items[id])
        override suspend fun getAllRemindersIncludingRecycleBinList(): List<ReminderItem> = items.values.toList()
        override suspend fun getAllRemindersList(): List<ReminderItem> = items.values.filter { !it.isInSafe && !it.isInRecycleBin }
        override fun getAllReminders(): Flow<List<ReminderItem>> = flowOf(items.values.filter { !it.isInSafe && !it.isInRecycleBin })
        override suspend fun getBackupRemindersList(): List<ReminderItem> = items.values.filterNot { it.isInRecycleBin }
        override fun getBackupReminders(): Flow<List<ReminderItem>> = flowOf(items.values.filterNot { it.isInRecycleBin })
        override suspend fun getRecycleBinRemindersList(): List<ReminderItem> = items.values.filter { it.isInRecycleBin && !it.isInSafe }
        override fun getRecycleBinReminders(): Flow<List<ReminderItem>> = flowOf(items.values.filter { it.isInRecycleBin && !it.isInSafe })
        override suspend fun getSafeRemindersList(): List<ReminderItem> = items.values.filter { it.isInSafe }
        override fun getSafeReminders(): Flow<List<ReminderItem>> = flowOf(items.values.filter { it.isInSafe })
        override fun getDistinctTags(): Flow<List<String>> = flowOf(items.values.map { it.tag }.filter { it.isNotEmpty() }.distinct())

        override suspend fun moveToRecycleBin(ids: List<Int>, time: Long) {
            transform(ids) { it.copy(isInRecycleBin = true, recycleBinTime = time, isInSafe = false, safeTime = 0) }
        }

        override suspend fun restoreFromRecycleBin(ids: List<Int>) {
            transform(ids) { it.copy(isInRecycleBin = false, recycleBinTime = 0) }
        }

        override suspend fun moveToSafe(ids: List<Int>, time: Long) {
            transform(ids) { it.copy(isInSafe = true, safeTime = time, isInRecycleBin = false, recycleBinTime = 0) }
        }

        override suspend fun restoreFromSafe(ids: List<Int>) {
            transform(ids) { it.copy(isInSafe = false, safeTime = 0, isInRecycleBin = false, recycleBinTime = 0) }
        }

        override suspend fun updateReminderTags(oldTag: String, newTag: String) {
            transform(items.values.filter { it.tag == oldTag }.map { it.id }) { it.copy(tag = newTag) }
        }

        override suspend fun clearReminderTags(tag: String) { updateReminderTags(tag, "") }

        private fun transform(ids: List<Int>, update: (ReminderItem) -> ReminderItem) {
            ids.forEach { id -> items[id]?.let { items[id] = update(it) } }
        }
    }
}
