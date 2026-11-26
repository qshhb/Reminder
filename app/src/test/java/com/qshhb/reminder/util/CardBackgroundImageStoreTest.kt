package com.qshhb.reminder.util

import java.io.File
import java.io.IOException
import java.util.Base64
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CardBackgroundImageStoreTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun `压缩包和JSON图片恢复保留原始字节`() {
        val directory = temporaryFolder.newFolder("images")
        val store = CardBackgroundImageStore(directory)
        val bytes = byteArrayOf(0, 1, 2, 3, -1)

        store.restoreImages(mapOf("archive.webp" to bytes))
        store.restoreFromBackup(mapOf("legacy.webp" to Base64.getEncoder().encodeToString(bytes)))

        assertArrayEquals(bytes, File(directory, "archive.webp").readBytes())
        assertArrayEquals(bytes, File(directory, "legacy.webp").readBytes())
    }

    @Test
    fun `重复恢复保留已存在的同名图片`() {
        val directory = temporaryFolder.newFolder("images")
        val store = CardBackgroundImageStore(directory)
        val bytes = byteArrayOf(1, 2)

        store.restoreImages(mapOf("same.webp" to bytes))
        store.restoreImages(mapOf("same.webp" to byteArrayOf(3)))
        store.restoreFromBackup(mapOf("same.webp" to "无效Base64也不覆盖已有文件"))

        assertArrayEquals(bytes, File(directory, "same.webp").readBytes())
    }

    @Test
    fun `Base64解码失败不会留下图片半成品且可以重试`() {
        val directory = temporaryFolder.newFolder("images")
        val store = CardBackgroundImageStore(directory)

        try {
            store.restoreFromBackup(mapOf("image.webp" to "%%%"))
            fail("应报告图片解码失败")
        } catch (_: IllegalArgumentException) {
        }
        assertTrue(directory.listFiles().orEmpty().isEmpty())

        store.restoreImages(mapOf("image.webp" to byteArrayOf(1)))
        assertArrayEquals(byteArrayOf(1), File(directory, "image.webp").readBytes())
    }

    @Test
    fun `图片目录无法写入时报告失败`() {
        val blockedDirectory = temporaryFolder.newFile("blocked")
        val store = CardBackgroundImageStore(blockedDirectory)

        try {
            store.restoreImages(mapOf("image.webp" to byteArrayOf(1)))
            fail("应报告目录创建失败")
        } catch (_: IOException) {
        }

        assertTrue(blockedDirectory.isFile)
        assertFalse(File(blockedDirectory, "image.webp").exists())
    }
}
