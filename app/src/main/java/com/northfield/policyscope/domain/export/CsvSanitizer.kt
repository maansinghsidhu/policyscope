package com.northfield.policyscope.domain.export

import com.northfield.policyscope.domain.model.CoverageMatrixRow
import com.northfield.policyscope.domain.model.PolicyProfile
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object CsvSanitizer {

    private val dangerousFormulaPrefixes = charArrayOf('=', '+', '-', '@', '\t', '\r')
    private const val MAX_IMPORT_BYTES = 512_000
    private const val MAX_IMPORT_POLICIES = 25

    private val jsonCodec =
        Json {
            ignoreUnknownKeys = true
            prettyPrint = true
        }

    fun sanitizeCell(raw: String): String {
        val trimmed = raw.replace("\n", " ").replace("\r", " ")
        val escaped =
            if (trimmed.isNotEmpty() && dangerousFormulaPrefixes.any { it == trimmed[0] }) {
                "'$trimmed"
            } else {
                trimmed
            }
        val quoted = escaped.replace("\"", "\"\"")
        return "\"$quoted\""
    }

    fun exportMatrixCsv(
        policyA: PolicyProfile,
        policyB: PolicyProfile,
        policyC: PolicyProfile?,
        rows: List<CoverageMatrixRow>,
    ): String {
        val sb = StringBuilder()
        val headers = buildList {
            add("Coverage Metric")
            add("${policyA.carrierName} (${policyA.policyNumber})")
            add("${policyB.carrierName} (${policyB.policyNumber})")
            if (policyC != null) {
                add("${policyC.carrierName} (${policyC.policyNumber})")
            }
            add("Delta")
            add("Severity")
        }
        sb.appendLine(headers.joinToString(",") { sanitizeCell(it) })
        for (row in rows) {
            val cols = buildList {
                add(row.rowType.name)
                add(row.policyAValue)
                add(row.policyBValue)
                if (policyC != null) {
                    add(row.policyCValue.orEmpty())
                }
                add(row.deltaBadge)
                add(row.severity.name)
            }
            sb.appendLine(cols.joinToString(",") { sanitizeCell(it) })
        }
        return sb.toString()
    }

    fun exportPoliciesJson(policies: List<PolicyProfile>): String = jsonCodec.encodeToString(policies)

    fun parsePoliciesJsonBounded(rawJson: String): List<PolicyProfile> {
        val bytes = rawJson.toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_IMPORT_BYTES) {
            "Import payload exceeds ${MAX_IMPORT_BYTES / 1024} KB safety limit."
        }
        val parsed = jsonCodec.decodeFromString<List<PolicyProfile>>(rawJson)
        require(parsed.size <= MAX_IMPORT_POLICIES) {
            "Import contains ${parsed.size} policies (maximum allowed is $MAX_IMPORT_POLICIES)."
        }
        return parsed
    }
}
