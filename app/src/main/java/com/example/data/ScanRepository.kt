package com.example.data

import com.example.model.AnalyticsSummary
import com.example.model.BrandFinding
import com.example.model.IndicatorSeverity
import com.example.model.RiskIndicator
import com.example.model.RiskLevel
import com.example.model.ScanSourceType
import com.example.model.UrlScanResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class ScanRepository(private val scanDao: ScanDao) {
  val allScans: Flow<List<ScanRecordEntity>> = scanDao.getAllScans()

  val analytics: Flow<AnalyticsSummary> =
    allScans.map { list ->
      if (list.isEmpty()) {
        AnalyticsSummary()
      } else {
        AnalyticsSummary(
          totalScans = list.size,
          lowCount = list.count { it.riskLevel == RiskLevel.LOW.name },
          mediumCount = list.count { it.riskLevel == RiskLevel.MEDIUM.name },
          highCount = list.count { it.riskLevel == RiskLevel.HIGH.name },
          avgRiskScore = list.map { it.riskScore }.average().toInt(),
        )
      }
    }

  suspend fun saveUrlScan(result: UrlScanResult): Long {
    val summaryLine =
      when {
        result.brandFinding != null &&
          result.brandFinding.findingType != com.example.model.BrandFindingType.OFFICIAL_MATCH ->
          "Possible ${result.brandFinding.brandName} lookalike"
        result.indicators.isNotEmpty() -> result.indicators.first().title
        else -> "No major URL warning signs detected"
      }
    val entity =
      ScanRecordEntity(
        sourceType = result.sourceType.name,
        originalInput = result.originalInput,
        normalizedUrl = result.parsedUrl.normalizedUrl,
        host = result.parsedUrl.host.ifBlank { result.originalInput.take(40) },
        riskScore = result.riskScore,
        riskLevel = result.riskLevel.name,
        mlConfidencePercent = result.mlPrediction.confidencePercent,
        indicatorCount = result.indicators.size,
        summaryLine = summaryLine,
        indicatorsJson = serializeIndicators(result.indicators),
        brandSummary = result.brandFinding?.let { "${it.brandName}: ${it.findingType.label}" },
        reputationStatus = result.reputation.statusLabel,
        scannedAtMillis = result.scannedAtMillis,
      )
    return scanDao.insertScan(entity)
  }

  suspend fun deleteById(id: Long) = scanDao.deleteScanById(id)

  suspend fun clearAll() = scanDao.clearAllScans()

  companion object {
    fun serializeIndicators(indicators: List<RiskIndicator>): String {
      val array = JSONArray()
      indicators.forEach { ind ->
        val obj = JSONObject()
        obj.put("title", ind.title)
        obj.put("severity", ind.severity.name)
        obj.put("points", ind.points)
        obj.put("explanation", ind.explanation)
        obj.put("precaution", ind.precaution)
        array.put(obj)
      }
      return array.toString()
    }

    fun deserializeIndicators(json: String): List<RiskIndicator> {
      return runCatching {
          val array = JSONArray(json)
          List(array.length()) { index ->
            val obj = array.getJSONObject(index)
            RiskIndicator(
              title = obj.optString("title"),
              severity =
                runCatching { IndicatorSeverity.valueOf(obj.optString("severity")) }
                  .getOrDefault(IndicatorSeverity.LOW),
              points = obj.optInt("points", 0),
              explanation = obj.optString("explanation"),
              precaution = obj.optString("precaution"),
            )
          }
        }
        .getOrDefault(emptyList())
    }
  }
}

fun ScanRecordEntity.toSourceType(): ScanSourceType =
  runCatching { ScanSourceType.valueOf(sourceType) }.getOrDefault(ScanSourceType.URL)

fun ScanRecordEntity.toRiskLevel(): RiskLevel =
  runCatching { RiskLevel.valueOf(riskLevel) }.getOrDefault(RiskLevel.fromScore(riskScore))

fun BrandFinding.shortLabel(): String = "$brandName (${findingType.label})"
