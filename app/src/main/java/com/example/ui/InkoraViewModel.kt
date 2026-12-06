package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.InkoraPreferences
import com.example.data.InkoraRepository
import com.example.data.backup.BackupResult
import com.example.data.local.DetectiveBoardEntity
import com.example.data.local.DetectiveNodeEntity
import com.example.data.local.NoteAttachmentEntity
import com.example.data.local.NoteEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SavingStatus {
  IDLE,
  SAVING,
  SAVED,
}

data class DetectiveNodeSearchHit(
  val node: DetectiveNodeEntity,
  val boardName: String,
)

data class GlobalSearchResults(
  val query: String = "",
  val notes: List<NoteEntity> = emptyList(),
  val boards: List<DetectiveBoardEntity> = emptyList(),
  val detectiveNodes: List<DetectiveNodeSearchHit> = emptyList(),
) {
  val isEmpty: Boolean
    get() = notes.isEmpty() && boards.isEmpty() && detectiveNodes.isEmpty()
}

class InkoraViewModel(application: Application) : AndroidViewModel(application) {
  val repository: InkoraRepository = InkoraRepository.create(application)

  val preferences: StateFlow<InkoraPreferences> =
    repository.preferencesManager.preferencesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = repository.preferencesManager.getInitialSnapshot(),
    )

  val allNotes: StateFlow<List<NoteEntity>> =
    repository.allNotes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allAttachments: StateFlow<List<NoteAttachmentEntity>> =
    repository.allAttachments.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      emptyList(),
    )

  val allBoards: StateFlow<List<DetectiveBoardEntity>> =
    repository.allBoards.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allDetectiveNodes: StateFlow<List<DetectiveNodeEntity>> =
    repository.allDetectiveNodes.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      emptyList(),
    )

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _savingStatus = MutableStateFlow(SavingStatus.IDLE)
  val savingStatus: StateFlow<SavingStatus> = _savingStatus.asStateFlow()

  private val _backupFeedback = MutableStateFlow<BackupResult?>(null)
  val backupFeedback: StateFlow<BackupResult?> = _backupFeedback.asStateFlow()

  val searchResults: StateFlow<GlobalSearchResults> =
    combine(_searchQuery, allNotes, allBoards, allDetectiveNodes) { query, notes, boards, nodes ->
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
          GlobalSearchResults()
        } else {
          val matchingNotes =
            notes.filter {
              !it.isDeleted &&
                (it.title.contains(trimmed, ignoreCase = true) ||
                  it.content.contains(trimmed, ignoreCase = true))
            }
          val matchingBoards =
            boards.filter {
              it.name.contains(trimmed, ignoreCase = true) ||
                it.caseTitle.contains(trimmed, ignoreCase = true) ||
                it.caseDescription.contains(trimmed, ignoreCase = true)
            }
          val boardMap = boards.associateBy { it.id }
          val matchingNodes =
            nodes
              .filter {
                it.title.contains(trimmed, ignoreCase = true) ||
                  it.body.contains(trimmed, ignoreCase = true) ||
                  it.caption.contains(trimmed, ignoreCase = true)
              }
              .mapNotNull { node ->
                val board = boardMap[node.boardId] ?: return@mapNotNull null
                DetectiveNodeSearchHit(node = node, boardName = board.name)
              }
          GlobalSearchResults(
            query = trimmed,
            notes = matchingNotes,
            boards = matchingBoards,
            detectiveNodes = matchingNodes,
          )
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GlobalSearchResults(),
      )

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun clearSearchQuery() {
    _searchQuery.value = ""
  }

  fun toggleTheme() {
    viewModelScope.launch {
      repository.preferencesManager.setDarkTheme(!preferences.value.isDarkTheme)
    }
  }

  fun setDarkTheme(isDark: Boolean) {
    viewModelScope.launch { repository.preferencesManager.setDarkTheme(isDark) }
  }

  fun completeOnboarding() {
    viewModelScope.launch { repository.preferencesManager.setOnboardingCompleted(true) }
  }

  fun replayOnboarding() {
    viewModelScope.launch { repository.preferencesManager.setOnboardingCompleted(false) }
  }

  fun setFontSizePreset(preset: String) {
    viewModelScope.launch { repository.preferencesManager.setFontSizePreset(preset) }
  }

  fun setDefaultNoteColor(colorKey: String) {
    viewModelScope.launch { repository.preferencesManager.setDefaultNoteColor(colorKey) }
  }

  fun setDefaultNoteFontSize(preset: String) {
    viewModelScope.launch { repository.preferencesManager.setDefaultNoteFontSize(preset) }
  }

  fun setDefaultThreadColor(hex: String) {
    viewModelScope.launch { repository.preferencesManager.setDefaultThreadColor(hex) }
  }

  fun setDefaultPinColor(hex: String) {
    viewModelScope.launch { repository.preferencesManager.setDefaultPinColor(hex) }
  }

  fun setGridVisible(visible: Boolean) {
    viewModelScope.launch { repository.preferencesManager.setGridVisible(visible) }
  }

  fun createNewNote(onCreated: (String) -> Unit) {
    viewModelScope.launch {
      val created = repository.createNote(defaultColor = preferences.value.defaultNoteColor)
      onCreated(created.id)
    }
  }

  fun togglePinNote(note: NoteEntity) {
    viewModelScope.launch { repository.saveNote(note.copy(isPinned = !note.isPinned)) }
  }

  fun toggleArchiveNote(note: NoteEntity) {
    viewModelScope.launch {
      repository.saveNote(note.copy(isArchived = !note.isArchived, isPinned = false))
    }
  }

  fun renameNote(note: NoteEntity, newTitle: String) {
    viewModelScope.launch { repository.saveNote(note.copy(title = newTitle.trim())) }
  }

  fun duplicateNote(note: NoteEntity, onDuplicated: ((String) -> Unit)? = null) {
    viewModelScope.launch {
      val copy = repository.duplicateNote(note)
      onDuplicated?.invoke(copy.id)
    }
  }

  fun moveNoteToTrash(note: NoteEntity) {
    viewModelScope.launch { repository.moveNoteToTrash(note) }
  }

  fun restoreNoteFromTrash(note: NoteEntity) {
    viewModelScope.launch { repository.restoreNoteFromTrash(note) }
  }

  fun deleteNotePermanently(noteId: String) {
    viewModelScope.launch { repository.deleteNotePermanently(noteId) }
  }

  fun createNewBoard(name: String, onCreated: (String) -> Unit) {
    viewModelScope.launch {
      val board =
        repository.createBoard(
          name = name,
          defaultThreadColor = preferences.value.defaultThreadColor,
          defaultPinColor = preferences.value.defaultPinColor,
        )
      onCreated(board.id)
    }
  }

  fun renameBoard(board: DetectiveBoardEntity, newName: String) {
    viewModelScope.launch { repository.saveBoard(board.copy(name = newName.trim())) }
  }

  fun deleteBoard(boardId: String) {
    viewModelScope.launch { repository.deleteBoard(boardId) }
  }

  fun exportBackup(uri: Uri) {
    viewModelScope.launch { _backupFeedback.value = repository.exportBackup(uri) }
  }

  fun importBackup(uri: Uri, replaceExisting: Boolean) {
    viewModelScope.launch { _backupFeedback.value = repository.importBackup(uri, replaceExisting) }
  }

  fun clearBackupFeedback() {
    _backupFeedback.value = null
  }
}
