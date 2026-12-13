package com.example.domain

import java.math.BigInteger
import java.text.NumberFormat
import java.util.Locale

enum class Ipv6Scope(val badgeLabel: String) {
    GLOBAL_UNICAST("Global Unicast · 2000::/3"),
    UNIQUE_LOCAL("Unique Local (ULA) · fc00::/7"),
    LINK_LOCAL("Link-Local · fe80::/10"),
    MULTICAST("Multicast · ff00::/8"),
    LOOPBACK("Loopback · ::1/128"),
    UNSPECIFIED("Unspecified · ::/128"),
    DOCUMENTATION("Documentation · 2001:db8::/32"),
    IPV4_MAPPED("IPv4-Mapped · ::ffff:0:0/96"),
    RESERVED("Reserved")
}

data class NibbleInfo(
    val nibbleIndex: Int,
    val hexChar: Char,
    val networkBitsCount: Int // 0..4 bits belonging to network prefix
)

data class HextetInfo(
    val index: Int,
    val value: Int,
    val hexFormatted: String,
    val nibbles: List<NibbleInfo>,
    val networkBitsCount: Int // 0..16
)

data class Ipv6Calculation(
    val inputAddress: String,
    val compressedAddress: String,
    val expandedAddress: String,
    val prefixLength: Int,
    val networkCompressed: String,
    val networkExpanded: String,
    val rangeEndCompressed: String,
    val rangeEndExpanded: String,
    val totalAddressesDisplay: String,
    val slash64CountDisplay: String?,
    val scope: Ipv6Scope,
    val solicitedNodeMulticast: String,
    val hextets: List<HextetInfo>
) {
    fun toClipboardText(): String = buildString {
        appendLine("SubnetHex IPv6 Summary")
        appendLine("Input: $compressedAddress/$prefixLength")
        appendLine("Expanded: $expandedAddress")
        appendLine("Network Prefix: $networkCompressed/$prefixLength")
        appendLine("Range Start: $networkExpanded")
        appendLine("Range End: $rangeEndExpanded")
        appendLine("Total Addresses: $totalAddressesDisplay")
        if (slash64CountDisplay != null) {
            appendLine("/64 Subnets: $slash64CountDisplay")
        }
        appendLine("Scope: ${scope.badgeLabel}")
        append("Solicited-Node Multicast: $solicitedNodeMulticast")
    }
}

object Ipv6Math {

    private val ALL_ONES_128 = BigInteger.ONE.shiftLeft(128).subtract(BigInteger.ONE)

    fun parseIpv6ToBigInt(raw: String): BigInteger? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.contains(":::")) return null

        val doubleColonParts = trimmed.split("::")
        if (doubleColonParts.size > 2) return null

        val hextets = mutableListOf<Int>()

        if (doubleColonParts.size == 2) {
            val leftStr = doubleColonParts[0]
            val rightStr = doubleColonParts[1]

            val leftParts = if (leftStr.isEmpty()) emptyList() else leftStr.split(':')
            val rightParts = if (rightStr.isEmpty()) emptyList() else rightStr.split(':')

            if (leftParts.any { !isValidHextet(it) } || rightParts.any { !isValidHextet(it) }) {
                return null
            }

            val missing = 8 - (leftParts.size + rightParts.size)
            if (missing < 1) return null

            leftParts.forEach { hextets += it.toInt(16) }
            repeat(missing) { hextets += 0 }
            rightParts.forEach { hextets += it.toInt(16) }
        } else {
            val parts = trimmed.split(':')
            if (parts.size != 8) return null
            if (parts.any { !isValidHextet(it) }) return null
            parts.forEach { hextets += it.toInt(16) }
        }

        if (hextets.size != 8) return null

        var result = BigInteger.ZERO
        for (h in hextets) {
            result = result.shiftLeft(16).or(BigInteger.valueOf(h.toLong()))
        }
        return result
    }

    private fun isValidHextet(segment: String): Boolean {
        if (segment.isEmpty() || segment.length > 4) return false
        return segment.all { ch ->
            ch in '0'..'9' || ch in 'a'..'f' || ch in 'A'..'F'
        }
    }

    fun bigIntToHextets(value: BigInteger): List<Int> {
        val mask16 = BigInteger.valueOf(0xFFFFL)
        return (7 downTo 0).map { idx ->
            value.shiftRight(idx * 16).and(mask16).toInt()
        }
    }

    fun formatExpanded(value: BigInteger): String {
        return bigIntToHextets(value).joinToString(":") { h ->
            h.toString(16).padStart(4, '0')
        }
    }

    /**
     * Formats IPv6 address according to RFC 5952 canonical zero compression.
     */
    fun formatCompressed(value: BigInteger): String {
        val hextets = bigIntToHextets(value)

        // Find longest run of >= 2 consecutive zero hextets (leftmost wins ties)
        var bestStart = -1
        var bestLen = 0
        var curStart = -1
        var curLen = 0

        for (i in hextets.indices) {
            if (hextets[i] == 0) {
                if (curStart == -1) {
                    curStart = i
                    curLen = 1
                } else {
                    curLen++
                }
                if (curLen > bestLen) {
                    bestStart = curStart
                    bestLen = curLen
                }
            } else {
                curStart = -1
                curLen = 0
            }
        }

        if (bestLen < 2) {
            return hextets.joinToString(":") { it.toString(16) }
        }

        val left = hextets.subList(0, bestStart).joinToString(":") { it.toString(16) }
        val right = hextets.subList(bestStart + bestLen, 8).joinToString(":") { it.toString(16) }
        return "${left}::${right}"
    }

    fun prefixToMaskBigInt(prefixLength: Int): BigInteger {
        require(prefixLength in 0..128) { "Prefix must be 0..128" }
        if (prefixLength == 0) return BigInteger.ZERO
        if (prefixLength == 128) return ALL_ONES_128
        val hostBits = 128 - prefixLength
        return ALL_ONES_128.shiftRight(hostBits).shiftLeft(hostBits)
    }

    fun determineScope(value: BigInteger): Ipv6Scope {
        if (value == BigInteger.ZERO) return Ipv6Scope.UNSPECIFIED
        if (value == BigInteger.ONE) return Ipv6Scope.LOOPBACK

        val hextets = bigIntToHextets(value)
        val h0 = hextets[0]
        val h1 = hextets[1]

        return when {
            h0 == 0x2001 && h1 == 0x0DB8 -> Ipv6Scope.DOCUMENTATION
            (h0 and 0xE000) == 0x2000 -> Ipv6Scope.GLOBAL_UNICAST
            (h0 and 0xFE00) == 0xFC00 -> Ipv6Scope.UNIQUE_LOCAL
            (h0 and 0xFFC0) == 0xFE80 -> Ipv6Scope.LINK_LOCAL
            (h0 and 0xFF00) == 0xFF00 -> Ipv6Scope.MULTICAST
            hextets[0] == 0 && hextets[1] == 0 && hextets[2] == 0 &&
                hextets[3] == 0 && hextets[4] == 0 && hextets[5] == 0xFFFF -> Ipv6Scope.IPV4_MAPPED
            else -> Ipv6Scope.RESERVED
        }
    }

    fun computeSolicitedNodeMulticast(value: BigInteger): String {
        val last24 = value.and(BigInteger.valueOf(0xFFFFFFL))
        val base = parseIpv6ToBigInt("ff02::1:ff00:0")!!
        return formatCompressed(base.or(last24))
    }

    fun calculate(ipString: String, prefixLength: Int): Ipv6Calculation? {
        if (prefixLength !in 8..128) return null
        val ipBigInt = parseIpv6ToBigInt(ipString) ?: return null

        val maskBigInt = prefixToMaskBigInt(prefixLength)
        val wildcardBigInt = ALL_ONES_128.xor(maskBigInt)
        val networkBigInt = ipBigInt.and(maskBigInt)
        val rangeEndBigInt = networkBigInt.or(wildcardBigInt)

        val hostBits = 128 - prefixLength
        val totalAddresses = BigInteger.ONE.shiftLeft(hostBits)
        val totalAddressesDisplay = formatBigCount(totalAddresses, hostBits)

        val slash64CountDisplay = if (prefixLength <= 64) {
            val subnetBits = 64 - prefixLength
            val count = BigInteger.ONE.shiftLeft(subnetBits)
            formatBigCount(count, subnetBits)
        } else {
            null
        }

        val hextetInts = bigIntToHextets(ipBigInt)
        val hextetInfos = hextetInts.mapIndexed { hIdx, hVal ->
            val hexStr = hVal.toString(16).padStart(4, '0')
            val hextetStartBit = hIdx * 16
            val hextetNetBits = (prefixLength - hextetStartBit).coerceIn(0, 16)
            val nibbles = hexStr.mapIndexed { nIdx, ch ->
                val nibbleStartBit = hextetStartBit + nIdx * 4
                val nibbleNetBits = (prefixLength - nibbleStartBit).coerceIn(0, 4)
                NibbleInfo(
                    nibbleIndex = hIdx * 4 + nIdx,
                    hexChar = ch,
                    networkBitsCount = nibbleNetBits
                )
            }
            HextetInfo(
                index = hIdx,
                value = hVal,
                hexFormatted = hexStr,
                nibbles = nibbles,
                networkBitsCount = hextetNetBits
            )
        }

        return Ipv6Calculation(
            inputAddress = ipString.trim(),
            compressedAddress = formatCompressed(ipBigInt),
            expandedAddress = formatExpanded(ipBigInt),
            prefixLength = prefixLength,
            networkCompressed = formatCompressed(networkBigInt),
            networkExpanded = formatExpanded(networkBigInt),
            rangeEndCompressed = formatCompressed(rangeEndBigInt),
            rangeEndExpanded = formatExpanded(rangeEndBigInt),
            totalAddressesDisplay = totalAddressesDisplay,
            slash64CountDisplay = slash64CountDisplay,
            scope = determineScope(ipBigInt),
            solicitedNodeMulticast = computeSolicitedNodeMulticast(ipBigInt),
            hextets = hextetInfos
        )
    }

    private fun formatBigCount(value: BigInteger, powerOfTwo: Int): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        return when {
            powerOfTwo <= 30 -> formatter.format(value)
            else -> "2^$powerOfTwo (≈ ${formatCompactPower(value)})"
        }
    }

    private fun formatCompactPower(value: BigInteger): String {
        val str = value.toString()
        val digits = str.length
        val lead = "${str[0]}.${str.substring(1, 3)}"
        val exp = digits - 1
        return "${lead}×10^$exp"
    }
}
