package com.qshhb.reminder.ui.tag

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qshhb.reminder.data.TagItem
import com.qshhb.reminder.data.TagRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TagManagementUiState(
    val tags: List<TagItem> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class TagManagementViewModel(
    private val tagRepository: TagRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TagManagementUiState())
    val uiState: StateFlow<TagManagementUiState> = _uiState.asStateFlow()

    init {
        loadTags()
    }

    private fun loadTags() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            tagRepository.getAllTagsFlow().collect { tagList ->
                _uiState.update { it.copy(tags = tagList, isLoading = false) }
            }
        }
    }

    fun addTag(name: String, color: String = "#2196F3") {
        viewModelScope.launch {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return@launch
            val maxSortOrder = _uiState.value.tags.maxOfOrNull { it.sortOrder } ?: 0
            tagRepository.insertTag(TagItem(name = trimmed, color = color, sortOrder = maxSortOrder + 1))
        }
    }

    fun updateTag(tag: TagItem, newName: String, newColor: String) {
        viewModelScope.launch {
            val trimmed = newName.trim()
            if (trimmed.isEmpty()) return@launch
            val updatedTag = tag.copy(name = trimmed, color = newColor)
            tagRepository.renameTagAndSyncReminders(tag.name, updatedTag)
        }
    }

    fun deleteTag(tag: TagItem) {
        viewModelScope.launch {
            tagRepository.deleteTagAndClearReminders(tag)
        }
    }

    fun moveTag(fromIndex: Int, toIndex: Int) {
        val currentList = _uiState.value.tags.toMutableList()
        if (fromIndex in currentList.indices && toIndex in currentList.indices) {
            val item = currentList.removeAt(fromIndex)
            currentList.add(toIndex, item)
            // 同步本地排序值，避免拖动后立即编辑标签时写回旧顺序。
            val sortedTags = currentList.mapIndexed { index, tag -> tag.copy(sortOrder = index) }
            _uiState.update { it.copy(tags = sortedTags) }
        }
    }

    fun moveTagUp(index: Int) {
        if (index > 0) {
            moveTag(index, index - 1)
            saveSortedList()
        }
    }

    fun moveTagDown(index: Int) {
        val currentList = _uiState.value.tags
        if (index < currentList.lastIndex) {
            moveTag(index, index + 1)
            saveSortedList()
        }
    }

    fun saveSortedList() {
        val sortedTags = _uiState.value.tags
        viewModelScope.launch {
            tagRepository.updateTagSortOrders(sortedTags)
        }
    }
}
