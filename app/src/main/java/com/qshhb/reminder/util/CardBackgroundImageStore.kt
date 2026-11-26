package com.qshhb.reminder.util

import com.qshhb.reminder.data.ReminderItem
import java.io.File
import java.io.IOException
import java.util.Base64

/** 背景图的文件恢复和引用清理；不依赖 Android 位图缓存。 */
internal class CardBackgroundImageStore(private val directory: File) {
    fun restoreImages(images: Map<String, ByteArray>) {
        images.forEach { (name, bytes) -> restoreImage(name) { bytes } }
    }

    fun restoreFromBackup(images: Map<String, String>) {
        images.forEach { (name, base64) ->
            restoreImage(name) { Base64.getDecoder().decode(base64) }
        }
    }

    private fun restoreImage(name: String, readBytes: () -> ByteArray) {
        if (name.isEmpty()) return
        // 两种备份格式均只使用文件名部分，图片始终写入应用私有目录。
        val safeName = name.replace('\\', '/').substringAfterLast('/')
        if (safeName.isEmpty() || safeName == "." || safeName == "..") {
            throw IOException("背景图片文件名无效")
        }
        if (!directory.isDirectory && !directory.mkdirs()) {
            throw IOException("无法创建背景图片目录")
        }
        val target = File(directory, safeName)
        if (target.exists()) {
            if (!target.isFile) throw IOException("无法恢复背景图片：$safeName")
            return // 智能合并时保留已存在的同名文件。
        }

        // 完整写入临时文件后再提交，失败时不会留下被下一次恢复误认为有效的半成品。
        val temporary = File.createTempFile("restore_", ".tmp", directory)
        try {
            temporary.writeBytes(readBytes())
            if (!temporary.renameTo(target)) {
                throw IOException("无法恢复背景图片：$safeName")
            }
        } finally {
            temporary.delete()
        }
    }

    fun pruneOrphans(reminders: List<ReminderItem>): List<String> {
        val referenced = reminders.map { it.cardBackgroundImagePath }
            .filter { it.isNotEmpty() }.toSet()
        return directory.listFiles().orEmpty().mapNotNull { file ->
            if (file.isFile && file.name !in referenced && file.delete()) file.name else null
        }
    }
}
