package com.example.domain

data class ParsedRoute(
    val originalInput: String,
    val networkAddress: String,
    val cidr: Int,
    val startLong: Long,
    val endLong: Long,
    val totalAddresses: Long
)

data class RouteSummaryResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val inputRoutes: List<ParsedRoute> = emptyList(),
    val summaryNetwork: String = "",
    val summaryCidr: Int = 0,
    val summaryMask: String = "",
    val summaryWildcard: String = "",
    val summaryRangeStart: String = "",
    val summaryRangeEnd: String = "",
    val summaryTotalAddresses: Long = 0L,
    val coveredUniqueAddresses: Long = 0L,
    val extraGapAddresses: Long = 0L,
    val isExactContiguous: Boolean = false
) {
    fun toClipboardText(): String = buildString {
        appendLine("SubnetHex Route Summary")
        appendLine("Summary Supernet: $summaryNetwork/$summaryCidr")
        appendLine("Subnet Mask: $summaryMask")
        appendLine("Wildcard Mask: $summaryWildcard")
        appendLine("Covered Range: $summaryRangeStart – $summaryRangeEnd")
        appendLine("Supernet Size: $summaryTotalAddresses IPs")
        appendLine("Contiguous Exact Match: ${if (isExactContiguous) "Yes" else "No ($extraGapAddresses extra gap IPs)"}")
        appendLine("Input Routes (${inputRoutes.size}):")
        inputRoutes.forEach { appendLine("  - ${it.networkAddress}/${it.cidr}") }
    }
}

object RouteSummarizer {

    fun summarize(rawInput: String): RouteSummaryResult {
        val tokens = rawInput
            .split('\n', ',', ';', ' ')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (tokens.isEmpty()) {
            return RouteSummaryResult(
                isValid = false,
                errorMessage = "Enter at least 2 IPv4/CIDR networks (e.g. 192.168.0.0/24, 192.168.1.0/24)."
            )
        }

        val parsed = mutableListOf<ParsedRoute>()
        for (token in tokens) {
            val route = parseRoute(token)
                ?: return RouteSummaryResult(
                    isValid = false,
                    errorMessage = "Invalid route '$token'. Use CIDR format like 10.10.0.0/24."
                )
            parsed += route
        }

        val minStartUInt = parsed.minOf { it.startLong }.toUInt()
        val maxEndUInt = parsed.maxOf { it.endLong }.toUInt()

        val xorDiff = minStartUInt xor maxEndUInt
        val commonPrefix = Integer.numberOfLeadingZeros(xorDiff.toInt()).coerceIn(0, 32)
        val summaryMaskUInt = Ipv4Math.cidrToMaskUInt(commonPrefix)
        val summaryWildcardUInt = summaryMaskUInt.inv()
        val summaryNetUInt = minStartUInt and summaryMaskUInt
        val summaryEndUInt = summaryNetUInt or summaryWildcardUInt

        val summaryTotalAddresses = if (commonPrefix == 0) {
            1L shl 32
        } else {
            1L shl (32 - commonPrefix)
        }

        // Merge intervals to compute exact unique covered IPs & contiguity
        val sortedIntervals = parsed.map { it.startLong to it.endLong }.sortedBy { it.first }
        val merged = mutableListOf<Pair<Long, Long>>()
        for ((s, e) in sortedIntervals) {
            if (merged.isEmpty()) {
                merged += s to e
            } else {
                val (prevS, prevE) = merged.last()
                if (s <= prevE + 1L) {
                    merged[merged.lastIndex] = prevS to maxOf(prevE, e)
                } else {
                    merged += s to e
                }
            }
        }

        val coveredUnique = merged.sumOf { (s, e) -> (e - s + 1L) }
        val summaryStartLong = summaryNetUInt.toLong()
        val summaryEndLong = summaryEndUInt.toLong()
        val isExact = merged.size == 1 &&
            merged[0].first == summaryStartLong &&
            merged[0].second == summaryEndLong
        val extraGap = (summaryTotalAddresses - coveredUnique).coerceAtLeast(0L)

        return RouteSummaryResult(
            isValid = true,
            inputRoutes = parsed,
            summaryNetwork = Ipv4Math.uIntToIpv4(summaryNetUInt),
            summaryCidr = commonPrefix,
            summaryMask = Ipv4Math.uIntToIpv4(summaryMaskUInt),
            summaryWildcard = Ipv4Math.uIntToIpv4(summaryWildcardUInt),
            summaryRangeStart = Ipv4Math.uIntToIpv4(summaryNetUInt),
            summaryRangeEnd = Ipv4Math.uIntToIpv4(summaryEndUInt),
            summaryTotalAddresses = summaryTotalAddresses,
            coveredUniqueAddresses = coveredUnique,
            extraGapAddresses = extraGap,
            isExactContiguous = isExact
        )
    }

    private fun parseRoute(token: String): ParsedRoute? {
        val parts = token.split('/')
        val ipStr: String
        val cidr: Int
        when (parts.size) {
            1 -> {
                ipStr = parts[0]
                cidr = 32
            }
            2 -> {
                ipStr = parts[0]
                cidr = parts[1].toIntOrNull() ?: return null
                if (cidr !in 0..32) return null
            }
            else -> return null
        }

        val ipUInt = Ipv4Math.parseIpv4ToUInt(ipStr) ?: return null
        val maskUInt = Ipv4Math.cidrToMaskUInt(cidr)
        val netUInt = ipUInt and maskUInt
        val endUInt = netUInt or maskUInt.inv()
        val total = if (cidr == 0) (1L shl 32) else (1L shl (32 - cidr))

        return ParsedRoute(
            originalInput = token,
            networkAddress = Ipv4Math.uIntToIpv4(netUInt),
            cidr = cidr,
            startLong = netUInt.toLong(),
            endLong = endUInt.toLong(),
            totalAddresses = total
        )
    }
}
