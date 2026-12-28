package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_history")
data class ScanRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val sourceType: String,
  val originalInput: String,
  val normalizedUrl: String,
  val host: String,
  val riskScore: Int,
  val riskLevel: String,
  val mlConfidencePercent: Int,
  val indicatorCount: Int,
  val summaryLine: String,
  val indicatorsJson: String,
  val brandSummary: String?,
  val reputationStatus: String,
  val scannedAtMillis: Long = System.currentTimeMillis(),
)
