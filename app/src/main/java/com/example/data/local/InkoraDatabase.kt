package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities =
    [
      NoteEntity::class,
      NoteAttachmentEntity::class,
      DetectiveBoardEntity::class,
      DetectiveNodeEntity::class,
      DetectiveConnectionEntity::class,
      TimelineEntryEntity::class,
    ],
  version = 2,
  exportSchema = false,
)
abstract class InkoraDatabase : RoomDatabase() {
  abstract fun inkoraDao(): InkoraDao

  companion object {
    @Volatile private var INSTANCE: InkoraDatabase? = null

    val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE detective_nodes ADD COLUMN pinStyle TEXT NOT NULL DEFAULT 'TACK'"
          )
          db.execSQL(
            "ALTER TABLE detective_nodes ADD COLUMN pinXFraction REAL NOT NULL DEFAULT 0.5"
          )
          db.execSQL(
            "ALTER TABLE detective_nodes ADD COLUMN pinYFraction REAL NOT NULL DEFAULT 0.08"
          )
        }
      }

    fun getInstance(context: Context): InkoraDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                InkoraDatabase::class.java,
                "inkora_database.db",
              )
              .addMigrations(MIGRATION_1_2)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
