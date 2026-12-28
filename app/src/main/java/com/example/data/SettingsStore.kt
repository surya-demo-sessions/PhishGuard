package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PhishGuardSettings(
  val externalLookupConsent: Boolean = false,
  val showMlComparison: Boolean = true,
  val showBeginnerTips: Boolean = true,
  val showHighRiskBanner: Boolean = true,
)

class SettingsStore(context: Context) {
  private val prefs =
    context.applicationContext.getSharedPreferences("phishguard_prefs", Context.MODE_PRIVATE)

  private val _settings =
    MutableStateFlow(
      PhishGuardSettings(
        externalLookupConsent = prefs.getBoolean(KEY_EXTERNAL_CONSENT, false),
        showMlComparison = prefs.getBoolean(KEY_SHOW_ML, true),
        showBeginnerTips = prefs.getBoolean(KEY_BEGINNER_TIPS, true),
        showHighRiskBanner = prefs.getBoolean(KEY_HIGH_RISK_BANNER, true),
      )
    )
  val settings: StateFlow<PhishGuardSettings> = _settings.asStateFlow()

  fun setExternalLookupConsent(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_EXTERNAL_CONSENT, enabled).apply()
    _settings.update { it.copy(externalLookupConsent = enabled) }
  }

  fun setShowMlComparison(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_SHOW_ML, enabled).apply()
    _settings.update { it.copy(showMlComparison = enabled) }
  }

  fun setShowBeginnerTips(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_BEGINNER_TIPS, enabled).apply()
    _settings.update { it.copy(showBeginnerTips = enabled) }
  }

  fun setShowHighRiskBanner(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_HIGH_RISK_BANNER, enabled).apply()
    _settings.update { it.copy(showHighRiskBanner = enabled) }
  }

  private companion object {
    const val KEY_EXTERNAL_CONSENT = "external_lookup_consent"
    const val KEY_SHOW_ML = "show_ml_comparison"
    const val KEY_BEGINNER_TIPS = "show_beginner_tips"
    const val KEY_HIGH_RISK_BANNER = "show_high_risk_banner"
  }
}
