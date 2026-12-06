package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.InkoraPreferences
import com.example.data.PreferencesManager
import com.example.data.local.DetectiveBoardEntity
import com.example.data.local.DetectiveConnectionEntity
import com.example.data.local.DetectiveNodeEntity
import com.example.data.local.InkoraDao
import com.example.data.local.NoteAttachmentEntity
import com.example.data.local.NoteEntity
import com.example.data.local.TimelineEntryEntity
import com.example.data.media.MediaStorageHelper
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

@JsonClass(generateAdapter = true)
data class BackupPreferencesDto(
  val isDarkTheme: Boolean = true,
  val onboardingCompleted: Boolean = true,
  val fontSizePreset: String = "MEDIUM",
  val defaultNoteColor: String = "DEFAULT",
  val defaultNoteFontSize: String = "MEDIUM",
  val defaultThreadColor: String = "#2563EB",
  val defaultPinColor: String = "#38BDF8",
  val gridVisible: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class BackupAttachmentDto(
  val id: String,
  val noteId: String,
  val widthFraction: Float,
  val caption: String,
  val createdAt: Long,
  val imageBase64: String? = null,
)

@JsonClass(generateAdapter = true)
data class BackupNodeDto(
  val node: DetectiveNodeEntity,
  val imageBase64: String? = null,
)

@JsonClass(generateAdapter = true)
data class InkoraBackupPayload(
  val version: Int = 1,
  val exportedAt: Long = System.currentTimeMillis(),
  val notes: List<NoteEntity> = emptyList(),
  val attachments: List<BackupAttachmentDto> = emptyList(),
  val boards: List<DetectiveBoardEntity> = emptyList(),
  val nodes: List<BackupNodeDto> = emptyList(),
  val connections: List<DetectiveConnectionEntity> = emptyList(),
  val timelineEntries: List<TimelineEntryEntity> = emptyList(),
  val preferences: BackupPreferencesDto? = null,
)

data class BackupResult(val success: Boolean, val message: String)

class BackupManager(
  private val context: Context,
  private val dao: InkoraDao,
  private val preferencesManager: PreferencesManager,
  private val mediaHelper: MediaStorageHelper,
) {
  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val adapter = moshi.adapter(InkoraBackupPayload::class.java).indent("  ")

  suspend fun exportJsonString(): String =
    withContext(Dispatchers.IO) {
      val notes = dao.getAllNotesOnce()
      val attachments =
        dao.getAllAttachmentsOnce().map { att ->
          BackupAttachmentDto(
            id = att.id,
            noteId = att.noteId,
            widthFraction = att.widthFraction,
            caption = att.caption,
            createdAt = att.createdAt,
            imageBase64 = mediaHelper.encodeFileToBase64(att.filePath),
          )
        }
      val boards = dao.getAllBoardsOnce()
      val nodes =
        dao.getAllNodesOnce().map { node ->
          BackupNodeDto(
            node = node,
            imageBase64 = mediaHelper.encodeFileToBase64(node.imagePath),
          )
        }
      val connections = dao.getAllConnectionsOnce()
      val timeline = dao.getAllTimelineOnce()
      val prefs = preferencesManager.preferencesFlow.first()
      val payload =
        InkoraBackupPayload(
          version = 1,
          exportedAt = System.currentTimeMillis(),
          notes = notes,
          attachments = attachments,
          boards = boards,
          nodes = nodes,
          connections = connections,
          timelineEntries = timeline,
          preferences =
            BackupPreferencesDto(
              isDarkTheme = prefs.isDarkTheme,
              onboardingCompleted = prefs.onboardingCompleted,
              fontSizePreset = prefs.fontSizePreset,
              defaultNoteColor = prefs.defaultNoteColor,
              defaultNoteFontSize = prefs.defaultNoteFontSize,
              defaultThreadColor = prefs.defaultThreadColor,
              defaultPinColor = prefs.defaultPinColor,
              gridVisible = prefs.gridVisible,
            ),
        )
      adapter.toJson(payload)
    }

  suspend fun exportToUri(uri: Uri): BackupResult =
    withContext(Dispatchers.IO) {
      try {
        val json = exportJsonString()
        context.contentResolver.openOutputStream(uri)?.use { out ->
          out.write(json.toByteArray(Charsets.UTF_8))
        } ?: return@withContext BackupResult(false, "Could not open destination file.")
        BackupResult(true, "Backup exported successfully.")
      } catch (e: Exception) {
        BackupResult(false, "Export failed: ${e.localizedMessage ?: "Unknown error"}")
      }
    }

  suspend fun importJsonString(json: String, replaceExisting: Boolean): BackupResult =
    withContext(Dispatchers.IO) {
      try {
        val payload =
          adapter.fromJson(json)
            ?: return@withContext BackupResult(false, "Invalid Inkora backup file.")

        if (replaceExisting) {
          dao.deleteAllNotes()
          dao.deleteAllBoards()
        }

        dao.upsertNotes(payload.notes)

        val restoredAttachments =
          payload.attachments.mapNotNull { dto ->
            val path = mediaHelper.decodeBase64ToFile(dto.imageBase64) ?: return@mapNotNull null
            NoteAttachmentEntity(
              id = dto.id,
              noteId = dto.noteId,
              filePath = path,
              widthFraction = dto.widthFraction,
              caption = dto.caption,
              createdAt = dto.createdAt,
            )
          }
        dao.upsertAttachments(restoredAttachments)

        dao.upsertBoards(payload.boards)

        val restoredNodes =
          payload.nodes.map { dto ->
            val restoredImage =
              if (!dto.imageBase64.isNullOrBlank()) {
                mediaHelper.decodeBase64ToFile(dto.imageBase64)
              } else {
                dto.node.imagePath
              }
            dto.node.copy(imagePath = restoredImage)
          }
        dao.upsertNodes(restoredNodes)
        dao.upsertConnections(payload.connections)
        dao.upsertTimelineEntries(payload.timelineEntries)

        payload.preferences?.let { p ->
          preferencesManager.applyRestoredPreferences(
            InkoraPreferences(
              isDarkTheme = p.isDarkTheme,
              onboardingCompleted = p.onboardingCompleted,
              fontSizePreset = p.fontSizePreset,
              defaultNoteColor = p.defaultNoteColor,
              defaultNoteFontSize = p.defaultNoteFontSize,
              defaultThreadColor = p.defaultThreadColor,
              defaultPinColor = p.defaultPinColor,
              gridVisible = p.gridVisible,
            )
          )
        }

        BackupResult(
          true,
          "Restored ${payload.notes.size} notes and ${payload.boards.size} investigation boards.",
        )
      } catch (e: Exception) {
        BackupResult(false, "Restore failed: ${e.localizedMessage ?: "Invalid format"}")
      }
    }

  suspend fun importFromUri(uri: Uri, replaceExisting: Boolean): BackupResult =
    withContext(Dispatchers.IO) {
      try {
        val json =
          context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
          } ?: return@withContext BackupResult(false, "Could not read selected file.")
        importJsonString(json, replaceExisting)
      } catch (e: Exception) {
        BackupResult(false, "Restore failed: ${e.localizedMessage ?: "Unknown error"}")
      }
    }
}
