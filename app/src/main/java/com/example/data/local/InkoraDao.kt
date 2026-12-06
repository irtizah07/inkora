package com.example.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface InkoraDao {
  // Notes
  @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAt DESC")
  fun observeAllNotes(): Flow<List<NoteEntity>>

  @Query("SELECT * FROM notes")
  suspend fun getAllNotesOnce(): List<NoteEntity>

  @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
  fun observeNoteById(id: String): Flow<NoteEntity?>

  @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
  suspend fun getNoteByIdOnce(id: String): NoteEntity?

  @Upsert
  suspend fun upsertNote(note: NoteEntity)

  @Upsert
  suspend fun upsertNotes(notes: List<NoteEntity>)

  @Query("DELETE FROM notes WHERE id = :id")
  suspend fun deleteNotePermanently(id: String)

  @Query("DELETE FROM notes")
  suspend fun deleteAllNotes()

  // Note Attachments
  @Query("SELECT * FROM note_attachments WHERE noteId = :noteId ORDER BY createdAt ASC")
  fun observeAttachmentsForNote(noteId: String): Flow<List<NoteAttachmentEntity>>

  @Query("SELECT * FROM note_attachments")
  fun observeAllAttachments(): Flow<List<NoteAttachmentEntity>>

  @Query("SELECT * FROM note_attachments")
  suspend fun getAllAttachmentsOnce(): List<NoteAttachmentEntity>

  @Query("SELECT * FROM note_attachments WHERE noteId = :noteId")
  suspend fun getAttachmentsForNoteOnce(noteId: String): List<NoteAttachmentEntity>

  @Upsert
  suspend fun upsertAttachment(attachment: NoteAttachmentEntity)

  @Upsert
  suspend fun upsertAttachments(attachments: List<NoteAttachmentEntity>)

  @Query("DELETE FROM note_attachments WHERE id = :id")
  suspend fun deleteAttachment(id: String)

  // Detective Boards
  @Query("SELECT * FROM detective_boards ORDER BY lastOpenedAt DESC, updatedAt DESC")
  fun observeAllBoards(): Flow<List<DetectiveBoardEntity>>

  @Query("SELECT * FROM detective_boards")
  suspend fun getAllBoardsOnce(): List<DetectiveBoardEntity>

  @Query("SELECT * FROM detective_boards WHERE id = :id LIMIT 1")
  fun observeBoardById(id: String): Flow<DetectiveBoardEntity?>

  @Query("SELECT * FROM detective_boards WHERE id = :id LIMIT 1")
  suspend fun getBoardByIdOnce(id: String): DetectiveBoardEntity?

  @Upsert
  suspend fun upsertBoard(board: DetectiveBoardEntity)

  @Upsert
  suspend fun upsertBoards(boards: List<DetectiveBoardEntity>)

  @Query("DELETE FROM detective_boards WHERE id = :id")
  suspend fun deleteBoard(id: String)

  @Query("DELETE FROM detective_boards")
  suspend fun deleteAllBoards()

  // Detective Nodes
  @Query("SELECT * FROM detective_nodes WHERE boardId = :boardId ORDER BY createdAt ASC")
  fun observeNodesForBoard(boardId: String): Flow<List<DetectiveNodeEntity>>

  @Query("SELECT * FROM detective_nodes")
  fun observeAllNodes(): Flow<List<DetectiveNodeEntity>>

  @Query("SELECT * FROM detective_nodes")
  suspend fun getAllNodesOnce(): List<DetectiveNodeEntity>

  @Query("SELECT * FROM detective_nodes WHERE boardId = :boardId")
  suspend fun getNodesForBoardOnce(boardId: String): List<DetectiveNodeEntity>

  @Upsert
  suspend fun upsertNode(node: DetectiveNodeEntity)

  @Upsert
  suspend fun upsertNodes(nodes: List<DetectiveNodeEntity>)

  @Update
  suspend fun updateNode(node: DetectiveNodeEntity)

  @Query("DELETE FROM detective_nodes WHERE id = :id")
  suspend fun deleteNode(id: String)

  @Query("DELETE FROM detective_nodes WHERE boardId = :boardId")
  suspend fun deleteNodesForBoard(boardId: String)

  // Detective Connections
  @Query("SELECT * FROM detective_connections WHERE boardId = :boardId")
  fun observeConnectionsForBoard(boardId: String): Flow<List<DetectiveConnectionEntity>>

  @Query("SELECT * FROM detective_connections")
  suspend fun getAllConnectionsOnce(): List<DetectiveConnectionEntity>

  @Query("SELECT * FROM detective_connections WHERE boardId = :boardId")
  suspend fun getConnectionsForBoardOnce(boardId: String): List<DetectiveConnectionEntity>

  @Upsert
  suspend fun upsertConnection(connection: DetectiveConnectionEntity)

  @Upsert
  suspend fun upsertConnections(connections: List<DetectiveConnectionEntity>)

  @Query("DELETE FROM detective_connections WHERE id = :id")
  suspend fun deleteConnection(id: String)

  @Query("DELETE FROM detective_connections WHERE fromNodeId = :nodeId OR toNodeId = :nodeId")
  suspend fun deleteConnectionsForNode(nodeId: String)

  @Query("DELETE FROM detective_connections WHERE boardId = :boardId")
  suspend fun deleteConnectionsForBoard(boardId: String)

  @Query(
    """
    SELECT COUNT(*) FROM detective_connections
    WHERE boardId = :boardId
      AND ((fromNodeId = :a AND toNodeId = :b) OR (fromNodeId = :b AND toNodeId = :a))
    """
  )
  suspend fun countConnectionsBetween(boardId: String, a: String, b: String): Int

  @Transaction
  suspend fun replaceBoardSnapshot(
    boardId: String,
    nodes: List<DetectiveNodeEntity>,
    connections: List<DetectiveConnectionEntity>,
  ) {
    deleteConnectionsForBoard(boardId)
    deleteNodesForBoard(boardId)
    upsertNodes(nodes)
    upsertConnections(connections)
  }

  @Transaction
  suspend fun deleteNodeAndConnectionsTx(nodeId: String) {
    deleteConnectionsForNode(nodeId)
    deleteNode(nodeId)
  }

  // Timeline Entries
  @Query("SELECT * FROM timeline_entries WHERE boardId = :boardId ORDER BY orderIndex ASC")
  fun observeTimelineForBoard(boardId: String): Flow<List<TimelineEntryEntity>>

  @Query("SELECT * FROM timeline_entries")
  suspend fun getAllTimelineOnce(): List<TimelineEntryEntity>

  @Query("SELECT * FROM timeline_entries WHERE boardId = :boardId ORDER BY orderIndex ASC")
  suspend fun getTimelineForBoardOnce(boardId: String): List<TimelineEntryEntity>

  @Upsert
  suspend fun upsertTimelineEntry(entry: TimelineEntryEntity)

  @Upsert
  suspend fun upsertTimelineEntries(entries: List<TimelineEntryEntity>)

  @Query("DELETE FROM timeline_entries WHERE id = :id")
  suspend fun deleteTimelineEntry(id: String)
}
