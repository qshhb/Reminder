package com.qshhb.reminder.ui.easteregg

internal data class SecretNote(
    val id: String,
    val title: String,
    val body: String,
    val signature: String = ""
)

/**
 * 第二层隐藏页的便签文案，随安装包保存，离线可读。
 *
 * 下方是可直接替换的示例文案。修改 title、body、signature 即可更换内容；
 * 新增便签时使用新的唯一 id，已有便签的 id 尽量保持不变，以保留阅读进度。
 * body 可以使用三引号和 trimIndent() 编写多段文字。
 */
internal object SecretNotes {
    val entries = listOf(
        SecretNote(
            id = "note_01",
            title = "留给你的一句话",
            body = "有些话，想慢慢说给你听。\n\n所以把它们折成小小的便签，藏在这里。"
        ),
        SecretNote(
            id = "note_02",
            title = "平常的一天",
            body = "希望你今天有好好吃饭，也有一点属于自己的开心。\n\n哪怕只是很小、很小的一点。"
        ),
        SecretNote(
            id = "note_03",
            title = "不用着急",
            body = "累的时候，就停下来歇一会儿。\n\n你不必每一天都做得很好。"
        ),
        SecretNote(
            id = "note_04",
            title = "下一次见",
            body = "把今天没来得及说的话，留给下一次见面。\n\n也把一点期待，留给明天。"
        )
    )

    fun findById(id: String?): SecretNote? = entries.firstOrNull { it.id == id }
}
