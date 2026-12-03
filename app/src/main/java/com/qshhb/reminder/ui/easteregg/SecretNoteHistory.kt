package com.qshhb.reminder.ui.easteregg

import android.content.Context
import kotlin.random.Random

internal data class SecretNoteSelection(
    val noteId: String,
    val seenIds: Set<String>
)

/** 一轮内不重复；开始新一轮时，也避开上一轮最后一张。 */
internal fun selectNextSecretNote(
    noteIds: List<String>,
    seenIds: Set<String>,
    lastNoteId: String?,
    random: Random = Random.Default
): SecretNoteSelection? {
    val availableIds = noteIds.distinct()
    if (availableIds.isEmpty()) return null

    // 更新安装包后，移除已经不存在的便签记录，新加入的便签仍可在本轮读到。
    val currentSeenIds = seenIds.intersect(availableIds.toSet())
    val unreadIds = availableIds.filterNot { it in currentSeenIds }
    val startsNewRound = unreadIds.isEmpty()
    val candidates = if (startsNewRound) {
        availableIds.filterNot { it == lastNoteId }.ifEmpty { availableIds }
    } else {
        unreadIds
    }
    val selectedId = candidates.random(random)
    return SecretNoteSelection(
        noteId = selectedId,
        seenIds = (if (startsNewRound) emptySet() else currentSeenIds) + selectedId
    )
}

/** 仅记录这台手机的阅读进度；正文仍在 SecretNotes.kt 中。入口在主线程串行调用。 */
internal class SecretNoteHistory(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "secret_note_history",
        Context.MODE_PRIVATE
    )

    fun nextNoteId(): String? {
        val selection = selectNextSecretNote(
            noteIds = SecretNotes.entries.map { it.id },
            seenIds = preferences.getStringSet("seen_ids", emptySet()).orEmpty().toSet(),
            lastNoteId = preferences.getString("last_note_id", null)
        ) ?: return null

        // apply() 立即更新内存、异步保存文件，下一次进入及正常重启均沿用进度。
        preferences.edit()
            .putStringSet("seen_ids", selection.seenIds)
            .putString("last_note_id", selection.noteId)
            .apply()
        return selection.noteId
    }
}
