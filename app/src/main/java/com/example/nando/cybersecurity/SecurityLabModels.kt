package com.example.nando.cybersecurity

enum class SecurityAuditMode(
    val id: String,
    val title: String,
    val subtitle: String
) {
    OWASP_CODE_AUDIT(
        id = "owasp_code",
        title = "OWASP Code Audit",
        subtitle = "Check user-owned source code for injection, auth, secret leaks, and insecure storage."
    ),
    MANIFEST_CONFIG_REVIEW(
        id = "manifest_config",
        title = "Manifest & Config Review",
        subtitle = "Inspect AndroidManifest.xml, network security config, or server config for hardening gaps."
    ),
    SECURITY_LOG_INSPECTION(
        id = "log_inspection",
        title = "Log & Incident Triage",
        subtitle = "Analyze exported auth, firewall, or crash logs for anomalies and remediation steps."
    ),
    HARDENING_CHECKLIST(
        id = "hardening",
        title = "Defensive Hardening",
        subtitle = "Generate least-privilege, TLS, and Android Play Policy defensive architecture guidance."
    )
}
