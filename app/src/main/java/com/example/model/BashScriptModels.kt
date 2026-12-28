package com.example.model

enum class BashModule(
  val title: String,
  val subtitle: String,
  val cliTools: String,
) {
  DNS_WHOIS(
    title = "DNS & WHOIS Recon",
    subtitle = "Query A, AAAA, MX, TXT, NS & domain registration",
    cliTools = "dig, whois",
  ),
  TLS_CERT(
    title = "TLS Certificate Audit",
    subtitle = "Inspect issuer, validity dates & TLS protocol",
    cliTools = "openssl",
  ),
  HTTP_HEADERS(
    title = "HTTP Headers & Redirects",
    subtitle = "Trace redirects & check HSTS, CSP, X-Frame-Options",
    cliTools = "curl",
  ),
  SOURCE_CAPTURE(
    title = "Plain-Text Source + SHA-256",
    subtitle = "Save page safely (512 KB cap) and compute hash",
    cliTools = "curl, sha256sum",
  ),
  STATIC_GREP(
    title = "Phishing Pattern Scan",
    subtitle = "Grep saved text for password inputs, eval/atob & forms",
    cliTools = "grep",
  ),
  BATCH_CSV(
    title = "Batch URL CSV Loop",
    subtitle = "Include reusable loop reading urls.txt into a CSV",
    cliTools = "curl, awk",
  ),
}

enum class ScriptFindingSeverity {
  GOOD,
  WARN,
  DANGER,
}

data class ScriptAuditFinding(
  val severity: ScriptFindingSeverity,
  val title: String,
  val detail: String,
)

data class GeneratedBashScript(
  val targetUrl: String,
  val host: String,
  val fileName: String,
  val scriptText: String,
  val includedModules: Set<BashModule>,
  val requiredTools: List<String>,
  val lineCount: Int,
  val runCommand: String,
)
