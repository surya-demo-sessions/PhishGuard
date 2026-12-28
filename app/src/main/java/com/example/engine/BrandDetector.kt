package com.example.engine

import com.example.model.BrandFinding
import com.example.model.BrandFindingType
import com.example.model.ParsedUrl
import kotlin.math.max
import kotlin.math.min

/**
 * Detects potential brand impersonation via official domain comparison,
 * subdomain brand placement, homoglyph character substitution, hyphenated
 * lookalikes, and Levenshtein edit distance.
 *
 * Explicitly distinguishes suspicious resemblance from confirmed impersonation.
 */
object BrandDetector {
  data class BrandProfile(val name: String, val coreToken: String, val officialDomains: Set<String>)

  private val PROTECTED_BRANDS =
    listOf(
      BrandProfile("PayPal", "paypal", setOf("paypal.com")),
      BrandProfile("Google", "google", setOf("google.com", "google.co.in", "accounts.google.com")),
      BrandProfile("Amazon", "amazon", setOf("amazon.com", "amazon.in", "amazon.co.uk")),
      BrandProfile("Apple", "apple", setOf("apple.com", "icloud.com")),
      BrandProfile("Microsoft", "microsoft", setOf("microsoft.com", "live.com", "outlook.com")),
      BrandProfile("Netflix", "netflix", setOf("netflix.com")),
      BrandProfile("Facebook", "facebook", setOf("facebook.com", "fb.com")),
      BrandProfile("Instagram", "instagram", setOf("instagram.com")),
      BrandProfile("WhatsApp", "whatsapp", setOf("whatsapp.com")),
      BrandProfile("LinkedIn", "linkedin", setOf("linkedin.com")),
      BrandProfile("GitHub", "github", setOf("github.com")),
      BrandProfile("Dropbox", "dropbox", setOf("dropbox.com")),
      BrandProfile("Adobe", "adobe", setOf("adobe.com")),
      BrandProfile("Chase Bank", "chase", setOf("chase.com")),
      BrandProfile("Bank of America", "bankofamerica", setOf("bankofamerica.com")),
      BrandProfile("Citibank", "citibank", setOf("citi.com", "citibank.com")),
      BrandProfile("State Bank of India", "onlinesbi", setOf("onlinesbi.sbi", "sbi.co.in")),
      BrandProfile("HDFC Bank", "hdfcbank", setOf("hdfcbank.com")),
      BrandProfile("ICICI Bank", "icicibank", setOf("icicibank.com")),
      BrandProfile("Axis Bank", "axisbank", setOf("axisbank.com")),
      BrandProfile("Paytm", "paytm", setOf("paytm.com")),
      BrandProfile("PhonePe", "phonepe", setOf("phonepe.com")),
      BrandProfile("FedEx", "fedex", setOf("fedex.com")),
      BrandProfile("DHL", "dhl", setOf("dhl.com")),
      BrandProfile("Spotify", "spotify", setOf("spotify.com")),
      BrandProfile("Steam", "steampowered", setOf("steampowered.com", "steamcommunity.com")),
      BrandProfile("Stripe", "stripe", setOf("stripe.com")),
      BrandProfile("Coinbase", "coinbase", setOf("coinbase.com")),
    )

  fun analyze(parsed: ParsedUrl): BrandFinding? {
    if (parsed.isMalformed || parsed.isIpAddress || parsed.registeredDomain.isBlank()) return null

    val regDomain = parsed.registeredDomain.lowercase()
    val host = parsed.host.lowercase()
    val subdomain = parsed.subdomain.lowercase()
    val regLabel = regDomain.substringBefore(".")
    val normalizedRegLabel = normalizeHomoglyphs(regLabel)
    val normalizedSubdomain = normalizeHomoglyphs(subdomain)

    // 1. Check exact official match first (never falsely flag real official domains)
    for (brand in PROTECTED_BRANDS) {
      if (regDomain in brand.officialDomains || host in brand.officialDomains) {
        return BrandFinding(
          brandName = brand.name,
          officialDomain = brand.officialDomains.first(),
          findingType = BrandFindingType.OFFICIAL_MATCH,
          similarityScore = 1.0f,
          explanation =
            "Registered domain \"$regDomain\" matches the known official domain for ${brand.name}. Still verify the page content and certificate before signing in.",
        )
      }
    }

    var bestFinding: BrandFinding? = null
    var bestScore = 0f

    for (brand in PROTECTED_BRANDS) {
      val token = brand.coreToken
      val official = brand.officialDomains.first()

      // 2. Brand placed inside a subdomain of an unrelated registered domain
      if (
        normalizedSubdomain.contains(token) ||
          (token.length >= 5 && subdomain.replace("-", "").contains(token))
      ) {
        val candidate =
          BrandFinding(
            brandName = brand.name,
            officialDomain = official,
            findingType = BrandFindingType.SUBDOMAIN_IMPERSONATION,
            similarityScore = 0.90f,
            explanation =
              "The name \"${brand.name}\" appears inside the subdomain (\"$subdomain\"), while the actual controlling domain is \"$regDomain\". This is a suspicious resemblance, not proof by itself — official ${brand.name} pages use $official.",
          )
        if (candidate.similarityScore > bestScore) {
          bestScore = candidate.similarityScore
          bestFinding = candidate
        }
        continue
      }

      // 3. Homoglyph / character substitution (e.g., paypa1 -> paypal, g00gle -> google, amaz0n -> amazon)
      if (regLabel != token && normalizedRegLabel == token) {
        val candidate =
          BrandFinding(
            brandName = brand.name,
            officialDomain = official,
            findingType = BrandFindingType.HOMOGLYPH_SUBSTITUTION,
            similarityScore = 0.96f,
            explanation =
              "The domain label \"$regLabel\" uses lookalike characters that resemble \"$token\" (${brand.name}). Treat as a strong suspicious resemblance and verify against $official.",
          )
        if (candidate.similarityScore > bestScore) {
          bestScore = candidate.similarityScore
          bestFinding = candidate
        }
        continue
      }

      // 4. Hyphenated lookalike or embedded brand name inside an unrelated domain
      if (
        token.length >= 4 &&
          (regLabel.contains("$token-") ||
            regLabel.contains("-$token") ||
            normalizedRegLabel.contains(token)) &&
          regDomain != official
      ) {
        val type =
          if (regLabel.contains("-")) BrandFindingType.HYPHENATED_LOOKALIKE
          else BrandFindingType.SUSPICIOUS_RESEMBLANCE
        val candidate =
          BrandFinding(
            brandName = brand.name,
            officialDomain = official,
            findingType = type,
            similarityScore = 0.85f,
            explanation =
              "Domain \"$regDomain\" embeds or resembles \"${brand.name}\" alongside extra words or hyphens. This flags a suspicious resemblance rather than confirmed impersonation; verify directly at $official.",
          )
        if (candidate.similarityScore > bestScore) {
          bestScore = candidate.similarityScore
          bestFinding = candidate
        }
        continue
      }

      // 5. Fuzzy typo / Levenshtein similarity (for brands >= 5 chars)
      if (token.length >= 5) {
        val dist = levenshtein(normalizedRegLabel, token)
        val maxLen = max(normalizedRegLabel.length, token.length)
        val similarity = 1f - (dist.toFloat() / maxLen.toFloat())
        if (dist in 1..2 && similarity >= 0.72f) {
          val candidate =
            BrandFinding(
              brandName = brand.name,
              officialDomain = official,
              findingType = BrandFindingType.SUSPICIOUS_RESEMBLANCE,
              similarityScore = similarity,
              explanation =
                "Domain label \"$regLabel\" is only $dist edit(s) away from \"${brand.name}\" ($official). This may be an intentional typo-squat or an unrelated similar name — verify carefully.",
            )
          if (candidate.similarityScore > bestScore) {
            bestScore = candidate.similarityScore
            bestFinding = candidate
          }
        }
      }
    }

    return bestFinding
  }

  /** Converts common visual character substitutions to plain ASCII letters for comparison. */
  fun normalizeHomoglyphs(input: String): String {
    return input
      .lowercase()
      .replace("rn", "m")
      .replace("vv", "w")
      .replace('0', 'o')
      .replace('1', 'l')
      .replace('3', 'e')
      .replace('4', 'a')
      .replace('5', 's')
      .replace('6', 'g')
      .replace('8', 'b')
      .replace('@', 'a')
      .replace('$', 's')
  }

  fun levenshtein(a: String, b: String): Int {
    if (a == b) return 0
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length
    val dp = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
      var prev = dp[0]
      dp[0] = i
      for (j in 1..b.length) {
        val temp = dp[j]
        val cost = if (a[i - 1] == b[j - 1]) 0 else 1
        dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
        prev = temp
      }
    }
    return dp[b.length]
  }
}
