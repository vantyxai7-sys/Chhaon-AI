package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "offline_report_drafts")
data class OfflineReportDraft(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0L,
    val userId: String,
    val title: String,
    val description: String,
    val category: String,
    val locationName: String,
    val city: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val exposureLevel: String,
    val sunLevel: String,
    val shadeLevel: String,
    val waterAvailable: Boolean,
    val visibility: String,
    val localPhotoUri: String?,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val lastSyncError: String? = null
)

@Dao
interface OfflineDraftDao {
    @Query("SELECT * FROM offline_report_drafts WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeDrafts(userId: String): Flow<List<OfflineReportDraft>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(draft: OfflineReportDraft): Long

    @Query("DELETE FROM offline_report_drafts WHERE localId = :localId AND userId = :userId")
    suspend fun deleteById(localId: Long, userId: String)

    @Query("UPDATE offline_report_drafts SET lastSyncError = :error WHERE localId = :localId AND userId = :userId")
    suspend fun markSyncError(localId: Long, userId: String, error: String?)
}

@Database(
    entities = [OfflineReportDraft::class],
    version = 1,
    exportSchema = false
)
abstract class ChhaonDatabase : RoomDatabase() {
    abstract fun draftDao(): OfflineDraftDao

    companion object {
        @Volatile
        private var INSTANCE: ChhaonDatabase? = null

        fun getInstance(context: Context): ChhaonDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChhaonDatabase::class.java,
                    "chhaon_offline.db"
                ).build().also { INSTANCE = it }
            }
    }
}
