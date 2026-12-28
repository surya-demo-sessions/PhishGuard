package com.example.data

data class AwarenessTopic(
  val id: String,
  val title: String,
  val subtitle: String,
  val iconKey: String,
  val summary: String,
  val keyTips: List<String>,
)

data class QuizQuestion(
  val id: Int,
  val question: String,
  val options: List<String>,
  val correctIndex: Int,
  val explanation: String,
)

data class SampleScanItem(val label: String, val url: String, val description: String)

data class SampleMessageItem(val label: String, val text: String)

object AwarenessContent {
  val sampleUrls =
    listOf(
      SampleScanItem(
        label = "Safe Example",
        url = "https://www.github.com/login",
        description = "Official HTTPS domain",
      ),
      SampleScanItem(
        label = "Lookalike Brand",
        url = "http://paypa1-secure-verify.xyz/login?update=account",
        description = "Homoglyph + risky TLD + demo list",
      ),
      SampleScanItem(
        label = "Subdomain Trick",
        url = "https://paypal.com.account-verify-alert.top/signin",
        description = "Brand hidden in subdomain",
      ),
      SampleScanItem(
        label = "IP Address URL",
        url = "http://198.51.100.42:8080/bank/verify-otp",
        description = "Raw IPv4 + non-standard port",
      ),
      SampleScanItem(
        label = "Encoded / @ Trick",
        url = "https://google.com@secure-login-sbi-kyc.click/%76%65%72%69%66%79",
        description = "Misleading '@' + encoding",
      ),
      SampleScanItem(
        label = "Malformed",
        url = "not a valid link://??",
        description = "Safe validation check",
      ),
    )

  val sampleMessages =
    listOf(
      SampleMessageItem(
        label = "Fake Bank KYC",
        text =
          "URGENT: Dear valued customer, your bank account will be suspended within 24 hours! Your KYC expired. Click here to verify now and share your OTP: http://secure-login-sbi-kyc.click/update",
      ),
      SampleMessageItem(
        label = "Prize Scam",
        text =
          "CONGRATULATIONS! You have won a free iPhone cash prize in our lucky winner lottery. Pay a small processing fee using a gift card and claim your prize at http://free-prize-claim-now.tk/claim",
      ),
      SampleMessageItem(
        label = "Legitimate Notice",
        text =
          "Hi team, our project expo rehearsal starts at 3:00 PM in Lab 2. Please bring your laptop and slides.",
      ),
    )

  val topics =
    listOf(
      AwarenessTopic(
        id = "what_is_phishing",
        title = "What Is Phishing?",
        subtitle = "Understanding deceptive digital traps",
        iconKey = "shield",
        summary =
          "Phishing is a social-engineering attack where scammers pretend to be a trusted bank, app, college, or friend to trick you into revealing passwords, OTPs, card details, or installing malware.",
        keyTips =
          listOf(
            "Phishing happens via SMS (smishing), email, voice calls (vishing), chat apps, and QR codes (quishing).",
            "Scammers rely on emotion — fear, urgency, or excitement — so you act before checking.",
            "Always pause and verify through an official app or typed bookmark.",
          ),
      ),
      AwarenessTopic(
        id = "how_attacks_work",
        title = "How Phishing Attacks Work",
        subtitle = "The 4-step attacker playbook",
        iconKey = "radar",
        summary =
          "Most phishing campaigns follow a repeatable sequence designed to harvest credentials or funds within minutes.",
        keyTips =
          listOf(
            "1. Lure: A convincing message claims your account is locked or you won a reward.",
            "2. Hook: A lookalike link, QR code, or attachment directs you to a cloned login page.",
            "3. Capture: Anything you type (password, OTP, card number) is sent directly to the attacker.",
            "4. Abuse: Attackers immediately sign into your real account or trigger transfers.",
          ),
      ),
      AwarenessTopic(
        id = "fake_websites",
        title = "Spot Fake Websites",
        subtitle = "Read URLs from right to left",
        iconKey = "link",
        summary =
          "The true owner of a website is always the registered domain immediately before the first single slash (/). Subdomains placed before it can say anything the attacker wants.",
        keyTips =
          listOf(
            "In paypal.com.verify-alert.top, the real domain is verify-alert.top — NOT paypal.com.",
            "Watch for character swaps like 0 instead of O (amaz0n) or 1 instead of L (paypa1).",
            "HTTPS (padlock icon) ONLY encrypts the connection; phishing sites frequently use HTTPS too.",
          ),
      ),
      AwarenessTopic(
        id = "suspicious_messages",
        title = "Inspect Emails & SMS",
        subtitle = "Red flags hidden in plain text",
        iconKey = "mail",
        summary =
          "Before tapping any link inside an email or text message, check tone, sender identity, spelling, and what the message is asking you to do.",
        keyTips =
          listOf(
            "Check for urgent deadlines like \"within 2 hours\" or \"final warning\".",
            "Look at generic greetings like \"Dear valued customer\" instead of your real name.",
            "Never call phone numbers or tap links inside an unexpected alert — look up the official contact yourself.",
          ),
      ),
      AwarenessTopic(
        id = "password_safety",
        title = "Password Safety",
        subtitle = "Strong, unique protection per account",
        iconKey = "key",
        summary =
          "Even if one website suffers a data breach, unique passwords keep every other account protected.",
        keyTips =
          listOf(
            "Use long passphrases (12+ characters) mixing unrelated words, digits, and symbols.",
            "Never reuse your banking or email password on shopping or forum websites.",
            "Consider a reputable password manager and enable Two-Factor Authentication (2FA).",
          ),
      ),
      AwarenessTopic(
        id = "otp_protection",
        title = "OTP & PIN Protection",
        subtitle = "Your last line of account defense",
        iconKey = "lock",
        summary =
          "A One-Time Password (OTP) is strictly for YOUR login or transaction confirmation — never for receiving money or verifying identity with a caller.",
        keyTips =
          listOf(
            "No legitimate bank, courier, or government official will ever ask for your OTP, CVV, or UPI PIN.",
            "Remember: you never need to enter your UPI PIN to receive money.",
            "If you receive an unexpected OTP, do not share it and change your password promptly.",
          ),
      ),
      AwarenessTopic(
        id = "safe_browsing",
        title = "Safe Browsing Habits",
        subtitle = "Everyday habits that block scams",
        iconKey = "globe",
        summary =
          "Simple daily routines dramatically reduce your chance of falling for deceptive links or fake QR codes.",
        keyTips =
          listOf(
            "Bookmark important banking, college, and shopping portals and use those bookmarks directly.",
            "Preview QR code destinations carefully before opening them — especially on public posters.",
            "Keep your phone OS and browser updated so built-in phishing protections stay current.",
          ),
      ),
      AwarenessTopic(
        id = "common_scams",
        title = "Common Online Scams",
        subtitle = "KYC, parcel, job & refund traps",
        iconKey = "warning",
        summary =
          "Knowing the most frequent scam storylines makes them easy to recognize immediately.",
        keyTips =
          listOf(
            "Fake KYC Expiry: Messages threatening instant SIM or bank freeze unless you click a link.",
            "Parcel / Customs Fee: Small unpaid delivery fee links mimicking trusted couriers.",
            "Fake Job / Task Offers: High daily pay for liking posts followed by upfront deposit requests.",
            "QR Code Refund Scams: Scammers claim scanning a QR code sends you money — it actually deducts money.",
          ),
      ),
    )

  val quizQuestions =
    listOf(
      QuizQuestion(
        id = 1,
        question = "In https://paypal.com.account-check.xyz/login, which domain actually owns the website?",
        options = listOf("paypal.com", "account-check.xyz", "login.paypal.com", "com.account-check"),
        correctIndex = 1,
        explanation =
          "Always read right-to-left before the first single slash (/). Everything before account-check.xyz is just a subdomain controlled by the attacker.",
      ),
      QuizQuestion(
        id = 2,
        question = "Does seeing a padlock icon (HTTPS) guarantee a website is legitimate and safe?",
        options = listOf(
          "Yes, only verified companies get HTTPS",
          "No, HTTPS only encrypts traffic — phishing sites use it too",
          "Yes, if the URL also contains the word 'secure'",
          "Only on mobile browsers",
        ),
        correctIndex = 1,
        explanation =
          "Free TLS certificates allow phishing sites to display HTTPS padlocks too. HTTPS protects privacy in transit, not sender honesty.",
      ),
      QuizQuestion(
        id = 3,
        question = "An SMS says: \"Your bank KYC expires in 2 hours. Share OTP to prevent freeze.\" What should you do?",
        options = listOf(
          "Reply immediately with the OTP",
          "Click the link and sign in quickly",
          "Ignore the link and verify via your official bank app or branch",
          "Forward it to friends to ask if it works",
        ),
        correctIndex = 2,
        explanation =
          "Banks never demand OTPs over SMS or threaten 2-hour account freezes through random links. Always verify directly through official channels.",
      ),
      QuizQuestion(
        id = 4,
        question = "What does the URL trick https://google.com@fake-login.top actually navigate to?",
        options = listOf("google.com", "fake-login.top", "Both pages sequentially", "Nowhere, it crashes"),
        correctIndex = 1,
        explanation =
          "In URL authority syntax, text before '@' is treated as user info and ignored by browsers when resolving the host. The browser opens fake-login.top.",
      ),
      QuizQuestion(
        id = 5,
        question = "What makes amaz0n-deals.com suspicious?",
        options = listOf(
          "It uses a zero (0) instead of 'o' to resemble Amazon",
          "It ends in .com",
          "It has no uppercase letters",
          "It is too short",
        ),
        correctIndex = 0,
        explanation =
          "Homoglyph substitution (replacing 'o' with '0', or 'l' with '1') is a classic lookalike technique called typosquatting.",
      ),
      QuizQuestion(
        id = 6,
        question = "If PhishGuard gives a URL a Low Risk score (10/100), what does that mean?",
        options = listOf(
          "The website is 100% guaranteed safe forever",
          "No major URL pattern warnings triggered, though caution is still wise",
          "You should disable 2FA on that website",
          "The site is officially endorsed by PhishGuard",
        ),
        correctIndex = 1,
        explanation =
          "PhishGuard is a risk-assessment tool. Brand-new phishing pages can occasionally look structurally normal, so always verify unexpected requests.",
      ),
      QuizQuestion(
        id = 7,
        question = "A buyer claims you must scan a QR code and enter your UPI PIN to RECEIVE a refund. Is this safe?",
        options = listOf(
          "Yes, scanning always deposits money",
          "No — UPI PIN is only required to SEND money",
          "Yes, if the QR code is sent over WhatsApp",
          "Only if it is under ₹500",
        ),
        correctIndex = 1,
        explanation =
          "Scanning a QR code and entering your PIN authorizes an outgoing payment, never an incoming refund.",
      ),
      QuizQuestion(
        id = 8,
        question = "Why should you be cautious of shortened URLs like bit.ly or tinyurl links in unexpected texts?",
        options = listOf(
          "They always contain viruses",
          "They hide the real destination domain until opened",
          "They disable HTTPS",
          "They are illegal to use",
        ),
        correctIndex = 1,
        explanation =
          "Shorteners are legitimate tools, but they mask where the link leads — making it hard to inspect for lookalike domains beforehand.",
      ),
    )

  val architectureModules =
    listOf(
      "UrlValidator.kt" to "Safe offline URL parsing, scheme checks, IPv4/IPv6 detection, subdomain splitting & malformed-input rejection.",
      "BrandDetector.kt" to "Homoglyph normalization, subdomain impersonation, hyphenated lookalikes & Levenshtein edit distance across 28 brands.",
      "PhishingDetector.kt" to "Transparent weighted rule-based scoring engine (0–100) mapping Low (0–29), Medium (30–59), High (60–100).",
      "MlClassifier.kt" to "10-feature on-device Logistic Regression classifier with sigmoid confidence output & feature attribution.",
      "ReputationChecker.kt" to "Privacy-first offline demo threat list with explicit opt-in consent notice before external lookups.",
      "MessageAnalyzer.kt" to "SMS/email social-engineering analyzer with highlighted spans and safe embedded URL extraction.",
      "QrCodeHelper.kt" to "ZXing offline QR decoder via zero-permission Photo Picker (<= 5 MB validation) + Expo demo QR generator.",
      "PhishGuardDatabase.kt" to "Local Room SQLite database storing scan history, risk metrics, and reactive Flow analytics.",
      "PdfReportGenerator.kt" to "Native Android PdfDocument exporter generating branded A4 security reports shared via FileProvider.",
    )
}
