package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanDao {
  @Query("SELECT * FROM scan_history ORDER BY scannedAtMillis DESC")
  fun getAllScans(): Flow<List<ScanRecordEntity>>

  @Query("SELECT * FROM scan_history WHERE id = :id LIMIT 1")
  suspend fun getScanById(id: Long): ScanRecordEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertScan(record: ScanRecordEntity): Long

  @Query("DELETE FROM scan_history WHERE id = :id")
  suspend fun deleteScanById(id: Long)

  @Query("DELETE FROM scan_history")
  suspend fun clearAllScans()
}
