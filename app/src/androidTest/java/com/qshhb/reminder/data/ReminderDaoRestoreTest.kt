package com.qshhb.reminder.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReminderDaoRestoreTest {
    private lateinit var database: ReminderDatabase
    private lateinit var dao: ReminderDao

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, ReminderDatabase::class.java).build()
        dao = database.reminderDao()
    }

    @After
    fun tearDown() { database.close() }

    private fun reminder(id: Int = 0, title: String = "测试提醒") = ReminderItem(
        id = id,
        title = title,
        date = LocalDate.of(2030, 1, 10),
        type = ReminderType.ANNUAL,
        isLunar = false,
        tag = "",
        isPinned = false
    )

    @Test
    fun replacementReturnsActualGeneratedIds() = runBlocking {
        dao.insert(reminder(id = 12, title = "旧记录"))

        val ids = dao.replaceAll(listOf(reminder(title = "新记录一"), reminder(title = "新记录二")))
        val restored = dao.getAllRemindersIncludingRecycleBinList()

        assertEquals(ids.map { it.toInt() }, restored.map { it.id })
        assertEquals(listOf("新记录一", "新记录二"), restored.map { it.title })
        assertTrue(ids.all { it > 12 })
    }

    @Test
    fun failedReplacementRollsBackDeleteAndInsert() = runBlocking {
        val previous = reminder(id = 12, title = "保留原记录")
        dao.insert(previous)
        var failure: Exception? = null

        try {
            // 同一批次重复主键，触发真实 Room/SQLite 插入失败。
            dao.replaceAll(listOf(reminder(id = 100), reminder(id = 100)))
        } catch (e: Exception) {
            failure = e
        }

        assertNotNull("应触发重复主键失败", failure)
        assertEquals(listOf(previous), dao.getAllRemindersIncludingRecycleBinList())
    }

    @Test
    fun emptyReplacementClearsExistingRows() = runBlocking {
        dao.insert(reminder(id = 12))

        assertTrue(dao.replaceAll(emptyList()).isEmpty())
        assertTrue(dao.getAllRemindersIncludingRecycleBinList().isEmpty())
    }
}
