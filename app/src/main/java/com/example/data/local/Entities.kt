package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass
import java.util.UUID

@JsonClass(generateAdapter = true)
@Entity(tableName = "notes")
data class NoteEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val title: String = "",
  val content: String = "",
  val formattingJson: String = "[]",
  val colorTag: String = "DEFAULT",
  val fontSizeOverride: String? = null,
  val isPinned: Boolean = false,
  val isArchived: Boolean = false,
  val isDeleted: Boolean = false,
  val deletedAt: Long? = null,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val lastOpenedAt: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
@Entity(
  tableName = "note_attachments",
  foreignKeys =
    [
      ForeignKey(
        entity = NoteEntity::class,
        parentColumns = ["id"],
        childColumns = ["noteId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("noteId")],
)
data class NoteAttachmentEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val noteId: String,
  val filePath: String,
  val widthFraction: Float = 1.0f,
  val caption: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "detective_boards")
data class DetectiveBoardEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val name: String = "Untitled Investigation",
  val caseTitle: String = "",
  val caseDescription: String = "",
  val caseStatus: String = "Active",
  val observations: String = "",
  val questions: String = "",
  val conclusions: String = "",
  val panX: Float = 0f,
  val panY: Float = 0f,
  val zoom: Float = 1f,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
  val lastOpenedAt: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
@Entity(
  tableName = "detective_nodes",
  foreignKeys =
    [
      ForeignKey(
        entity = DetectiveBoardEntity::class,
        parentColumns = ["id"],
        childColumns = ["boardId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("boardId")],
)
data class DetectiveNodeEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val boardId: String,
  val type: String = "TEXT", // TEXT, IMAGE, QUICK
  val title: String = "",
  val body: String = "",
  val imagePath: String? = null,
  val caption: String = "",
  val category: String = "Note",
  val colorHex: String = "DEFAULT",
  val pinColorHex: String = "#38BDF8",
  val pinSize: Float = 1.0f,
  val x: Float = 0f,
  val y: Float = 0f,
  val width: Float = 240f,
  val height: Float = 160f,
  val rotation: Float = 0f,
  val isPinned: Boolean = true,
  val pinStyle: String = "TACK", // TACK, CIRCLE, RING, DIAMOND
  val pinXFraction: Float = 0.5f,
  val pinYFraction: Float = 0.08f,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
@Entity(
  tableName = "detective_connections",
  foreignKeys =
    [
      ForeignKey(
        entity = DetectiveBoardEntity::class,
        parentColumns = ["id"],
        childColumns = ["boardId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("boardId")],
)
data class DetectiveConnectionEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val boardId: String,
  val fromNodeId: String,
  val toNodeId: String,
  val label: String = "",
  val colorHex: String = "#2563EB",
  val thickness: Float = 3f,
  val lineStyle: String = "SOLID", // SOLID, DASHED
  val curveStyle: String = "CURVED", // CURVED, STRAIGHT
)

@JsonClass(generateAdapter = true)
@Entity(
  tableName = "timeline_entries",
  foreignKeys =
    [
      ForeignKey(
        entity = DetectiveBoardEntity::class,
        parentColumns = ["id"],
        childColumns = ["boardId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("boardId")],
)
data class TimelineEntryEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val boardId: String,
  val dateLabel: String = "",
  val title: String = "",
  val description: String = "",
  val evidenceRef: String = "",
  val orderIndex: Int = 0,
)
