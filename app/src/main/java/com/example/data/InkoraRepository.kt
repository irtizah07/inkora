package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupResult
import com.example.data.local.DetectiveBoardEntity
import com.example.data.local.DetectiveConnectionEntity
import com.example.data.local.DetectiveNodeEntity
import com.example.data.local.InkoraDao
import com.example.data.local.InkoraDatabase
import com.example.data.local.NoteAttachmentEntity
import com.example.data.local.NoteEntity
import com.example.data.local.TimelineEntryEntity
import com.example.data.media.MediaStorageHelper
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class InkoraRepository(
  private val dao: InkoraDao,
  val preferencesManager: PreferencesManager,
  val mediaHelper: MediaStorageHelper,
  val backupManager: BackupManager,
) {
  companion object {
    fun create(context: Context): InkoraRepository {
      val db = InkoraDatabase.getInstance(context)
      val dao = db.inkoraDao()
      val prefs = PreferencesManager(context)
      val media = MediaStorageHelper(context)
      val backup = BackupManager(context, dao, prefs, media)
      return InkoraRepository(dao, prefs, media, backup)
    }
  }

  val allNotes: Flow<List<NoteEntity>> = dao.observeAllNotes()
  val allAttachments: Flow<List<NoteAttachmentEntity>> = dao.observeAllAttachments()
  val allBoards: Flow<List<DetectiveBoardEntity>> = dao.observeAllBoards()
  val allDetectiveNodes: Flow<List<DetectiveNodeEntity>> = dao.observeAllNodes()

  fun observeNoteById(id: String): Flow<NoteEntity?> = dao.observeNoteById(id)
  fun observeAttachmentsForNote(noteId: String): Flow<List<NoteAttachmentEntity>> =
    dao.observeAttachmentsForNote(noteId)

  fun observeBoardById(id: String): Flow<DetectiveBoardEntity?> = dao.observeBoardById(id)
  fun observeNodesForBoard(boardId: String): Flow<List<DetectiveNodeEntity>> =
    dao.observeNodesForBoard(boardId)
  fun observeConnectionsForBoard(boardId: String): Flow<List<DetectiveConnectionEntity>> =
    dao.observeConnectionsForBoard(boardId)
  fun observeTimelineForBoard(boardId: String): Flow<List<TimelineEntryEntity>> =
    dao.observeTimelineForBoard(boardId)

  suspend fun createNote(
    defaultColor: String,
    initialTitle: String = "",
    initialContent: String = "",
  ): NoteEntity {
    val now = System.currentTimeMillis()
    val note =
      NoteEntity(
        id = UUID.randomUUID().toString(),
        title = initialTitle,
        content = initialContent,
        colorTag = defaultColor,
        createdAt = now,
        updatedAt = now,
        lastOpenedAt = now,
      )
    dao.upsertNote(note)
    return note
  }

  suspend fun saveNote(note: NoteEntity) {
    dao.upsertNote(note.copy(updatedAt = System.currentTimeMillis()))
  }

  suspend fun touchNoteOpened(noteId: String) {
    val existing = dao.getNoteByIdOnce(noteId) ?: return
    dao.upsertNote(existing.copy(lastOpenedAt = System.currentTimeMillis()))
  }

  suspend fun duplicateNote(note: NoteEntity): NoteEntity {
    val now = System.currentTimeMillis()
    val copyId = UUID.randomUUID().toString()
    val duplicated =
      note.copy(
        id = copyId,
        title = if (note.title.isBlank()) "Untitled Note (Copy)" else "${note.title} (Copy)",
        isPinned = false,
        isArchived = false,
        isDeleted = false,
        deletedAt = null,
        createdAt = now,
        updatedAt = now,
        lastOpenedAt = now,
      )
    dao.upsertNote(duplicated)
    val attachments = dao.getAttachmentsForNoteOnce(note.id)
    for (att in attachments) {
      val newPath = mediaHelper.copyExistingMedia(att.filePath) ?: continue
      dao.upsertAttachment(
        att.copy(
          id = UUID.randomUUID().toString(),
          noteId = copyId,
          filePath = newPath,
          createdAt = now,
        )
      )
    }
    return duplicated
  }

  suspend fun moveNoteToTrash(note: NoteEntity) {
    dao.upsertNote(
      note.copy(
        isDeleted = true,
        isPinned = false,
        deletedAt = System.currentTimeMillis(),
        updatedAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun restoreNoteFromTrash(note: NoteEntity) {
    dao.upsertNote(
      note.copy(
        isDeleted = false,
        deletedAt = null,
        updatedAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun deleteNotePermanently(noteId: String) {
    val attachments = dao.getAttachmentsForNoteOnce(noteId)
    attachments.forEach { mediaHelper.deleteFileQuietly(it.filePath) }
    dao.deleteNotePermanently(noteId)
  }

  suspend fun addAttachmentToNote(noteId: String, uri: Uri): NoteAttachmentEntity? {
    val savedPath = mediaHelper.saveImageFromUri(uri) ?: return null
    val attachment = NoteAttachmentEntity(noteId = noteId, filePath = savedPath)
    dao.upsertAttachment(attachment)
    return attachment
  }

  suspend fun updateAttachment(attachment: NoteAttachmentEntity) {
    dao.upsertAttachment(attachment)
  }

  suspend fun deleteAttachment(attachment: NoteAttachmentEntity) {
    mediaHelper.deleteFileQuietly(attachment.filePath)
    dao.deleteAttachment(attachment.id)
  }

  // Detective Board Operations
  suspend fun createBoard(name: String, defaultThreadColor: String, defaultPinColor: String): DetectiveBoardEntity {
    val now = System.currentTimeMillis()
    val board =
      DetectiveBoardEntity(
        id = UUID.randomUUID().toString(),
        name = name.ifBlank { "Investigation Board" },
        caseTitle = name.ifBlank { "Untitled Case" },
        createdAt = now,
        updatedAt = now,
        lastOpenedAt = now,
      )
    dao.upsertBoard(board)
    // Add one clean starting card so a newly created board feels inviting immediately
    val starterNode =
      DetectiveNodeEntity(
        boardId = board.id,
        type = "TEXT",
        title = "Starting Lead",
        body = "Drag freely, tap to edit, or connect clues with threads.",
        category = "Observation",
        pinColorHex = defaultPinColor,
        x = 120f,
        y = 140f,
        width = 250f,
        height = 150f,
      )
    dao.upsertNode(starterNode)
    return board
  }

  suspend fun saveBoard(board: DetectiveBoardEntity) {
    dao.upsertBoard(board.copy(updatedAt = System.currentTimeMillis()))
  }

  suspend fun touchBoardOpened(boardId: String) {
    val existing = dao.getBoardByIdOnce(boardId) ?: return
    dao.upsertBoard(existing.copy(lastOpenedAt = System.currentTimeMillis()))
  }

  suspend fun deleteBoard(boardId: String) {
    val nodes = dao.getNodesForBoardOnce(boardId)
    nodes.forEach { mediaHelper.deleteFileQuietly(it.imagePath) }
    dao.deleteBoard(boardId)
  }

  suspend fun saveNode(node: DetectiveNodeEntity) {
    dao.upsertNode(node.copy(updatedAt = System.currentTimeMillis()))
  }

  suspend fun addImageNodeFromUri(
    boardId: String,
    uri: Uri,
    x: Float,
    y: Float,
    pinColorHex: String,
  ): DetectiveNodeEntity? {
    val path = mediaHelper.saveImageFromUri(uri) ?: return null
    val node =
      DetectiveNodeEntity(
        boardId = boardId,
        type = "IMAGE",
        title = "Evidence Photo",
        caption = "Tap to add caption",
        category = "Evidence",
        pinColorHex = pinColorHex,
        imagePath = path,
        x = x,
        y = y,
        width = 230f,
        height = 230f,
      )
    dao.upsertNode(node)
    return node
  }

  suspend fun deleteNodeAndConnections(nodeId: String, imagePath: String?) {
    mediaHelper.deleteFileQuietly(imagePath)
    dao.deleteNodeAndConnectionsTx(nodeId)
  }

  suspend fun saveConnection(connection: DetectiveConnectionEntity) {
    dao.upsertConnection(connection)
  }

  suspend fun createConnectionIfAbsent(connection: DetectiveConnectionEntity): Boolean {
    if (connection.fromNodeId == connection.toNodeId) return false
    val existing =
      dao.countConnectionsBetween(
        boardId = connection.boardId,
        a = connection.fromNodeId,
        b = connection.toNodeId,
      )
    if (existing > 0) return false
    dao.upsertConnection(connection)
    return true
  }

  suspend fun deleteConnection(connectionId: String) {
    dao.deleteConnection(connectionId)
  }

  suspend fun replaceBoardSnapshot(
    boardId: String,
    nodes: List<DetectiveNodeEntity>,
    connections: List<DetectiveConnectionEntity>,
  ) {
    dao.replaceBoardSnapshot(boardId, nodes, connections)
  }

  suspend fun saveTimelineEntry(entry: TimelineEntryEntity) {
    dao.upsertTimelineEntry(entry)
  }

  suspend fun deleteTimelineEntry(entryId: String) {
    dao.deleteTimelineEntry(entryId)
  }

  suspend fun exportBackup(uri: Uri): BackupResult = backupManager.exportToUri(uri)
  suspend fun importBackup(uri: Uri, replaceExisting: Boolean): BackupResult =
    backupManager.importFromUri(uri, replaceExisting)
}
