package com.example.engine

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.model.BashModule
import com.example.model.GeneratedBashScript
import com.example.model.ScriptAuditFinding
import com.example.model.ScriptFindingSeverity
import java.io.File
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BashScriptEngine {

  /**
   * Safely wraps any untrusted input (e.g., URL or domain) in POSIX single quotes
   * so metacharacters like `;`, `$(...)`, backticks, or spaces can never execute.
   */
  fun shellSingleQuote(raw: String): String {
    val sanitized = raw.replace("\r", "").replace("\n", "")
    return "'" + sanitized.replace("'", "'\"'\"'") + "'"
  }

  fun normalizeUrlAndHost(rawInput: String): Pair<String, String> {
    val trimmed = rawInput.trim().replace("\r", "").replace("\n", "")
    if (trimmed.isEmpty()) return "https://example.com" to "example.com"
    val candidate = if (trimmed.contains("://")) trimmed else "https://$trimmed"
    val parsed = runCatching { URL(candidate) }.getOrNull()
    val safeUrl =
      if (parsed != null && parsed.protocol.lowercase(Locale.US) in setOf("http", "https") && parsed.host.isNotBlank()) {
        parsed.toString()
      } else {
        "https://example.com"
      }
    val safeHost =
      if (parsed != null && parsed.host.isNotBlank()) {
        parsed.host.lowercase(Locale.US)
      } else {
        "example.com"
      }
    return safeUrl to safeHost
  }

  fun generateScript(
    rawUrl: String,
    modules: Set<BashModule>,
    includeTimestampDir: Boolean = true,
  ): GeneratedBashScript {
    val activeModules = modules.ifEmpty { setOf(BashModule.DNS_WHOIS, BashModule.HTTP_HEADERS) }
    val (targetUrl, host) = normalizeUrlAndHost(rawUrl)
    val safeSlug = host.replace(Regex("[^a-z0-9]+"), "_").trim('_').take(36).ifBlank { "target" }
    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    val fileName = "phishguard_triage_${safeSlug}_$stamp.sh"

    val requiredTools = buildList {
      if (BashModule.DNS_WHOIS in activeModules) {
        add("dig")
        add("whois")
      }
      if (BashModule.TLS_CERT in activeModules) add("openssl")
      if (
        BashModule.HTTP_HEADERS in activeModules ||
          BashModule.SOURCE_CAPTURE in activeModules ||
          BashModule.BATCH_CSV in activeModules
      ) {
        add("curl")
      }
      if (BashModule.SOURCE_CAPTURE in activeModules) add("sha256sum")
      if (BashModule.STATIC_GREP in activeModules) add("grep")
      if (BashModule.BATCH_CSV in activeModules) add("awk")
    }.distinct()

    val needsSourceFile =
      BashModule.SOURCE_CAPTURE in activeModules || BashModule.STATIC_GREP in activeModules

    val script = buildString {
      appendLine("#!/usr/bin/env bash")
      appendLine("# ==================================================================")
      appendLine("# PHISHGUARD - Defensive Phishing Triage Bash Script")
      appendLine("# Generated : ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date())}")
      appendLine("# Target    : $targetUrl")
      appendLine("# Safety    : Read-only CLI inspection. Never executes fetched HTML/JS.")
      appendLine("# Usage     : chmod +x $fileName && ./$fileName")
      appendLine("# ==================================================================")
      appendLine("set -euo pipefail")
      appendLine("IFS=\$'\\n\\t'")
      appendLine()
      appendLine("# Safely single-quoted target values (prevents shell injection)")
      appendLine("TARGET_URL=${shellSingleQuote(targetUrl)}")
      appendLine("TARGET_HOST=${shellSingleQuote(host)}")
      appendLine("USER_AGENT='PhishGuard-SafeInspector/1.0'")
      if (includeTimestampDir) {
        appendLine("OUT_DIR=\"phishguard_\${TARGET_HOST//[^a-zA-Z0-9_-]/_}_\$(date +%Y%m%d_%H%M%S)\"")
        appendLine("mkdir -p \"\$OUT_DIR\"")
        appendLine("echo \"[+] Saving triage output to: \$OUT_DIR\"")
      } else {
        appendLine("OUT_DIR='.'")
      }
      appendLine()
      appendLine("# Verify required CLI tools are installed")
      appendLine("for tool in ${requiredTools.joinToString(" ")}; do")
      appendLine("  if ! command -v \"\$tool\" >/dev/null 2>&1; then")
      appendLine("    echo \"[!] Missing optional/required tool: \$tool\" >&2")
      appendLine("  fi")
      appendLine("done")
      appendLine()

      if (BashModule.DNS_WHOIS in activeModules) {
        appendLine("# --- 1. DNS & WHOIS Reconnaissance ---")
        appendLine("echo \"\\n=== DNS Records (\$TARGET_HOST) ===\"")
        appendLine("if command -v dig >/dev/null 2>&1; then")
        appendLine("  {")
        appendLine("    for rtype in A AAAA MX NS TXT; do")
        appendLine("      echo \"--- \$rtype ---\"")
        appendLine("      dig +short \"\$TARGET_HOST\" \"\$rtype\" || true")
        appendLine("    done")
        appendLine("  } | tee \"\$OUT_DIR/dns_records.txt\"")
        appendLine("fi")
        appendLine("if command -v whois >/dev/null 2>&1; then")
        appendLine("  echo \"\\n=== WHOIS Summary ===\"")
        appendLine("  whois \"\$TARGET_HOST\" 2>/dev/null | grep -iE 'registrar|creation|updated|expir|country|name server' | head -n 25 | tee \"\$OUT_DIR/whois_summary.txt\" || true")
        appendLine("fi")
        appendLine()
      }

      if (BashModule.TLS_CERT in activeModules) {
        appendLine("# --- 2. TLS / SSL Certificate Audit ---")
        appendLine("echo \"\\n=== TLS Certificate (\$TARGET_HOST:443) ===\"")
        appendLine("if command -v openssl >/dev/null 2>&1; then")
        appendLine("  echo | openssl s_client -servername \"\$TARGET_HOST\" -connect \"\${TARGET_HOST}:443\" 2>/dev/null \\")
        appendLine("    | openssl x509 -noout -subject -issuer -dates -ext subjectAltName 2>/dev/null \\")
        appendLine("    | tee \"\$OUT_DIR/tls_cert.txt\" || echo \"[!] TLS inspection failed or non-HTTPS host.\"")
        appendLine("fi")
        appendLine()
      }

      if (BashModule.HTTP_HEADERS in activeModules) {
        appendLine("# --- 3. HTTP Headers & Redirect Chain ---")
        appendLine("echo \"\\n=== HTTP Headers & Redirects ===\"")
        appendLine("curl -sIL --max-redirs 5 --connect-timeout 8 --max-time 15 -A \"\$USER_AGENT\" \"\$TARGET_URL\" \\")
        appendLine("  | tee \"\$OUT_DIR/http_headers.txt\" || echo \"[!] HTTP header trace failed.\"")
        appendLine("echo \"\\n--- Security Header Check ---\"")
        appendLine("for hdr in strict-transport-security content-security-policy x-frame-options x-content-type-options referrer-policy; do")
        appendLine("  if grep -iq \"^\$hdr:\" \"\$OUT_DIR/http_headers.txt\" 2>/dev/null; then")
        appendLine("    echo \"  [OK]      \$hdr\"")
        appendLine("  else")
        appendLine("    echo \"  [MISSING] \$hdr\"")
        appendLine("  fi")
        appendLine("done")
        appendLine()
      }

      if (needsSourceFile) {
        appendLine("# --- 4. Safe Plain-Text Source Capture (512 KB cap) ---")
        appendLine("SOURCE_FILE=\"\$OUT_DIR/page_source.txt\"")
        appendLine("echo \"\\n=== Fetching Plain-Text Source (max 512 KB) ===\"")
        appendLine("curl -fsSL --max-redirs 5 --max-filesize 524288 --connect-timeout 8 --max-time 15 \\")
        appendLine("  -A \"\$USER_AGENT\" \"\$TARGET_URL\" -o \"\$SOURCE_FILE\" || echo \"[!] Source fetch failed or exceeded 512 KB.\"")
        appendLine("if [[ -s \"\$SOURCE_FILE\" ]]; then")
        appendLine("  echo \"[+] Saved \$(wc -c < \"\$SOURCE_FILE\") bytes to \$SOURCE_FILE\"")
        if (BashModule.SOURCE_CAPTURE in activeModules) {
          appendLine("  if command -v sha256sum >/dev/null 2>&1; then")
          appendLine("    sha256sum \"\$SOURCE_FILE\" | tee \"\$OUT_DIR/source.sha256\"")
          appendLine("  fi")
        }
        appendLine("fi")
        appendLine()
      }

      if (BashModule.STATIC_GREP in activeModules) {
        appendLine("# --- 5. Static Phishing Pattern Scan (No Execution) ---")
        appendLine("if [[ -s \"\$OUT_DIR/page_source.txt\" ]]; then")
        appendLine("  echo \"\\n=== Passive Pattern Scan ===\"")
        appendLine("  {")
        appendLine("    grep -inEo 'type=.?password' \"\$OUT_DIR/page_source.txt\" | head -n 5 || true")
        appendLine("    grep -inEo '(eval|atob|document\\.write)\\(' \"\$OUT_DIR/page_source.txt\" | head -n 10 || true")
        appendLine("    grep -inEo 'http-equiv=.?refresh' \"\$OUT_DIR/page_source.txt\" | head -n 5 || true")
        appendLine("    grep -inEo '<form[^>]*action=[^ >]*' \"\$OUT_DIR/page_source.txt\" | head -n 10 || true")
        appendLine("    grep -inEo 'window\\.location(\\.href)?' \"\$OUT_DIR/page_source.txt\" | head -n 5 || true")
        appendLine("  } | tee \"\$OUT_DIR/pattern_hits.txt\"")
        appendLine("fi")
        appendLine()
      }

      if (BashModule.BATCH_CSV in activeModules) {
        appendLine("# --- 6. Batch URL Triage Loop (Optional urls.txt -> CSV) ---")
        appendLine("if [[ -f \"urls.txt\" ]]; then")
        appendLine("  CSV_OUT=\"\$OUT_DIR/batch_summary.csv\"")
        appendLine("  echo \"url,http_code,final_url,total_time_s\" > \"\$CSV_OUT\"")
        appendLine("  while IFS= read -r line; do")
        appendLine("    [[ -z \"\$line\" || \"\$line\" =~ ^# ]] && continue")
        appendLine("    printf '\"%s\",' \"\$line\" >> \"\$CSV_OUT\"")
        appendLine("    curl -s -o /dev/null -L --max-redirs 5 --connect-timeout 6 --max-time 12 \\")
        appendLine("      -A \"\$USER_AGENT\" -w '%{http_code},\"%{url_effective}\",%{time_total}\\n' \\")
        appendLine("      \"\$line\" >> \"\$CSV_OUT\" || echo 'ERR,,' >> \"\$CSV_OUT\"")
        appendLine("  done < \"urls.txt\"")
        appendLine("  echo \"[+] Batch CSV saved to \$CSV_OUT\"")
        appendLine("fi")
        appendLine()
      }

      appendLine("echo \"\\n[✓] PhishGuard triage complete.\"")
    }

    return GeneratedBashScript(
      targetUrl = targetUrl,
      host = host,
      fileName = fileName,
      scriptText = script,
      includedModules = activeModules,
      requiredTools = requiredTools,
      lineCount = script.lines().size,
      runCommand = "chmod +x $fileName && ./$fileName",
    )
  }

  /**
   * Static safety & quality audit for any Bash script text.
   * Never executes commands — inspects text purely locally.
   */
  fun auditScript(script: String): List<ScriptAuditFinding> {
    val findings = mutableListOf<ScriptAuditFinding>()
    val trimmed = script.trim()
    if (trimmed.isEmpty()) {
      return listOf(
        ScriptAuditFinding(
          ScriptFindingSeverity.WARN,
          "Empty script",
          "Generate or paste a Bash script to run the safety audit.",
        )
      )
    }

    // Shebang
    if (trimmed.startsWith("#!/usr/bin/env bash") || trimmed.startsWith("#!/bin/bash")) {
      findings.add(
        ScriptAuditFinding(
          ScriptFindingSeverity.GOOD,
          "Valid Bash shebang",
          "Script explicitly targets Bash.",
        )
      )
    } else {
      findings.add(
        ScriptAuditFinding(
          ScriptFindingSeverity.WARN,
          "Missing Bash shebang",
          "Add '#!/usr/bin/env bash' at line 1 for predictable execution.",
        )
      )
    }

    // Strict mode
    if (Regex("set\\s+-.*e.*u.*pipefail").containsMatchIn(trimmed)) {
      findings.add(
        ScriptAuditFinding(
          ScriptFindingSeverity.GOOD,
          "Strict mode enabled",
          "'set -euo pipefail' stops safely on unexpected errors or unset variables.",
        )
      )
    } else {
      findings.add(
        ScriptAuditFinding(
          ScriptFindingSeverity.WARN,
          "Strict mode not detected",
          "Consider adding 'set -euo pipefail' to catch failures early.",
        )
      )
    }

    // Dangerous remote pipe execution
    if (Regex("(curl|wget)[^|\\n]*\\|\\s*(sudo\\s+)?(ba)?sh").containsMatchIn(trimmed)) {
      findings.add(
        ScriptAuditFinding(
          ScriptFindingSeverity.DANGER,
          "Remote code execution pipe (curl | sh)",
          "Never pipe downloaded content directly into a shell. Save to plain text and inspect first.",
        )
      )
    }

    // Destructive rm -rf
    if (Regex("\\brm\\s+-rf\\s+(/|\\*|\\\$)").containsMatchIn(trimmed)) {
      findings.add(
        ScriptAuditFinding(
          ScriptFindingSeverity.DANGER,
          "Potentially destructive rm -rf",
          "Verify paths carefully before running recursive force deletions.",
        )
      )
    }

    // chmod 777
    if (Regex("\\bchmod\\s+(-R\\s+)?777\\b").containsMatchIn(trimmed)) {
      findings.add(
        ScriptAuditFinding(
          ScriptFindingSeverity.WARN,
          "Overly permissive chmod 777",
          "Use least-privilege permissions (e.g., chmod +x or chmod 700).",
        )
      )
    }

    // eval usage (outside comments / grep regex patterns)
    val activeLines =
      trimmed.lines().filterNot { it.trimStart().startsWith("#") || it.contains("grep ") }
    if (activeLines.any { Regex("(^|[;&|\\s])eval\\s+").containsMatchIn(it) }) {
      findings.add(
        ScriptAuditFinding(
          ScriptFindingSeverity.DANGER,
          "Uses eval()",
          "Avoid eval on external or untrusted inputs to prevent command injection.",
        )
      )
    }

    // Balanced control keywords (if/fi, do/done)
    val ifCount = activeLines.sumOf { Regex("(^|[;\\s])if\\s").findAll(it).count() }
    val fiCount = activeLines.sumOf { Regex("(^|[;\\s])fi(\\s|$|;)").findAll(it).count() }
    if (ifCount != fiCount) {
      findings.add(
        ScriptAuditFinding(
          ScriptFindingSeverity.WARN,
          "Unbalanced if/fi blocks ($ifCount if, $fiCount fi)",
          "Check conditional blocks for a missing 'fi' terminator.",
        )
      )
    }

    val doCount = activeLines.sumOf { Regex("(^|[;\\s])do(\\s|$|;)").findAll(it).count() }
    val doneCount = activeLines.sumOf { Regex("(^|[;\\s])done(\\s|$|;)").findAll(it).count() }
    if (doCount != doneCount) {
      findings.add(
        ScriptAuditFinding(
          ScriptFindingSeverity.WARN,
          "Unbalanced do/done blocks ($doCount do, $doneCount done)",
          "Check loop blocks for a missing 'done' terminator.",
        )
      )
    }

    if (findings.none { it.severity != ScriptFindingSeverity.GOOD }) {
      findings.add(
        ScriptAuditFinding(
          ScriptFindingSeverity.GOOD,
          "No dangerous shell patterns found",
          "Static audit found no remote shell pipes, eval calls, or destructive deletes.",
        )
      )
    }

    return findings
  }

  fun shareBashScript(context: Context, script: GeneratedBashScript): Result<Unit> = runCatching {
    val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
    val outFile = File(reportsDir, script.fileName)
    outFile.writeText(script.scriptText, Charsets.UTF_8)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "PhishGuard Bash Script: ${script.fileName}")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(intent, "Share Bash Script (.sh)"))
  }
}
