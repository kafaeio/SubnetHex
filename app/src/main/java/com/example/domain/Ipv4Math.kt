package com.example.domain

enum class AddressScope(val badgeLabel: String) {
    PRIVATE_RFC1918("Private · RFC 1918"),
    LOOPBACK("Loopback · RFC 1122"),
    LINK_LOCAL("Link-Local · APIPA"),
    CGNAT("Shared · RFC 6598"),
    MULTICAST("Multicast · Class D"),
    EXPERIMENTAL("Reserved · Class E"),
    DOCUMENTATION("Documentation · TEST-NET"),
    PUBLIC("Public · Internet Routable")
}

data class BitInfo(
    val bitIndex: Int,
    val octetIndex: Int,
    val value: Int,
    val isNetworkBit: Boolean
)

data class SubnetMaskOption(
    val cidr: Int,
    val mask: String,
    val usableHosts: Long
)

data class SubnetCalculation(
    val inputIp: String,
    val cidr: Int,
    val ipUInt: UInt,
    val maskUInt: UInt,
    val wildcardUInt: UInt,
    val networkUInt: UInt,
    val broadcastUInt: UInt,
    val networkAddress: String,
    val broadcastAddress: String,
    val firstUsableHost: String,
    val lastUsableHost: String,
    val totalAddresses: Long,
    val totalUsableHosts: Long,
    val subnetMask: String,
    val wildcardMask: String,
    val ipClass: String,
    val addressScope: AddressScope,
    val interestingOctetIndex: Int,
    val interestingMaskOctet: Int,
    val magicNumber: Int,
    val octetBits: List<List<BitInfo>>,
    val maskOctetBits: List<List<BitInfo>>,
    val networkOctetBits: List<List<BitInfo>>
) {
    fun toClipboardText(): String = buildString {
        appendLine("SubnetHex IPv4 Summary")
        appendLine("Input: $inputIp/$cidr")
        appendLine("Network Address: $networkAddress/$cidr")
        appendLine("Broadcast Address: $broadcastAddress")
        appendLine("Usable Host Range: $firstUsableHost - $lastUsableHost")
        appendLine("Total Usable Hosts: $totalUsableHosts")
        appendLine("Subnet Mask: $subnetMask")
        appendLine("Wildcard Mask: $wildcardMask")
        appendLine("IP Class: $ipClass")
        appendLine("Scope: ${addressScope.badgeLabel}")
        append("Magic Number: $magicNumber (256 - $interestingMaskOctet in Octet $interestingOctetIndex)")
    }
}

object Ipv4Math {

    fun parseIpv4ToUInt(raw: String): UInt? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val parts = trimmed.split('.')
        if (parts.size != 4) return null

        var result = 0u
        for (part in parts) {
            if (part.isEmpty() || part.length > 3) return null
            if (!part.all { it.isDigit() }) return null
            val octet = part.toIntOrNull() ?: return null
            if (octet !in 0..255) return null
            result = (result shl 8) or octet.toUInt()
        }
        return result
    }

    fun uIntToIpv4(value: UInt): String {
        val o1 = (value shr 24) and 0xFFu
        val o2 = (value shr 16) and 0xFFu
        val o3 = (value shr 8) and 0xFFu
        val o4 = value and 0xFFu
        return "$o1.$o2.$o3.$o4"
    }

    fun cidrToMaskUInt(cidr: Int): UInt {
        require(cidr in 0..32) { "CIDR must be between 0 and 32, got $cidr" }
        return if (cidr == 0) 0u else (0xFFFFFFFFu shl (32 - cidr))
    }

    fun maskUIntToCidr(mask: UInt): Int? {
        var seenZero = false
        var cidr = 0
        for (bit in 31 downTo 0) {
            val isOne = ((mask shr bit) and 1u) == 1u
            if (isOne) {
                if (seenZero) return null
                cidr++
            } else {
                seenZero = true
            }
        }
        return cidr
    }

    fun subnetMaskOptions(minCidr: Int = 8, maxCidr: Int = 30): List<SubnetMaskOption> {
        return (minCidr..maxCidr).map { cidr ->
            val mask = uIntToIpv4(cidrToMaskUInt(cidr))
            val usable = usableHostCount(cidr)
            SubnetMaskOption(cidr = cidr, mask = mask, usableHosts = usable)
        }
    }

    fun usableHostCount(cidr: Int): Long {
        return when {
            cidr >= 32 -> 1L
            cidr == 31 -> 2L
            else -> (1L shl (32 - cidr)) - 2L
        }
    }

    fun classifyIp(ipUInt: UInt): String {
        val firstOctet = ((ipUInt shr 24) and 0xFFu).toInt()
        return when {
            firstOctet in 0..127 -> "Class A"
            firstOctet in 128..191 -> "Class B"
            firstOctet in 192..223 -> "Class C"
            firstOctet in 224..239 -> "Class D (Multicast)"
            else -> "Class E (Reserved)"
        }
    }

    fun determineScope(ipUInt: UInt): AddressScope {
        val o1 = ((ipUInt shr 24) and 0xFFu).toInt()
        val o2 = ((ipUInt shr 16) and 0xFFu).toInt()
        val o3 = ((ipUInt shr 8) and 0xFFu).toInt()

        return when {
            o1 == 10 -> AddressScope.PRIVATE_RFC1918
            o1 == 172 && o2 in 16..31 -> AddressScope.PRIVATE_RFC1918
            o1 == 192 && o2 == 168 -> AddressScope.PRIVATE_RFC1918
            o1 == 127 -> AddressScope.LOOPBACK
            o1 == 169 && o2 == 254 -> AddressScope.LINK_LOCAL
            o1 == 100 && o2 in 64..127 -> AddressScope.CGNAT
            o1 in 224..239 -> AddressScope.MULTICAST
            o1 >= 240 -> AddressScope.EXPERIMENTAL
            (o1 == 192 && o2 == 0 && o3 == 2) ||
                (o1 == 198 && o2 == 51 && o3 == 100) ||
                (o1 == 203 && o2 == 0 && o3 == 113) -> AddressScope.DOCUMENTATION
            else -> AddressScope.PUBLIC
        }
    }

    fun calculate(ipString: String, cidr: Int): SubnetCalculation? {
        if (cidr !in 1..32) return null
        val ipUInt = parseIpv4ToUInt(ipString) ?: return null

        val maskUInt = cidrToMaskUInt(cidr)
        val wildcardUInt = maskUInt.inv()
        val networkUInt = ipUInt and maskUInt
        val broadcastUInt = networkUInt or wildcardUInt

        val totalAddresses = 1L shl (32 - cidr)
        val totalUsableHosts = usableHostCount(cidr)

        val firstHostUInt = if (cidr <= 30) networkUInt + 1u else networkUInt
        val lastHostUInt = if (cidr <= 30) broadcastUInt - 1u else broadcastUInt

        val interestingOctetIndex = ((cidr - 1) / 8) + 1
        val shiftAmount = (4 - interestingOctetIndex) * 8
        val interestingMaskOctet = ((maskUInt shr shiftAmount) and 0xFFu).toInt()
        val magicNumber = 256 - interestingMaskOctet

        return SubnetCalculation(
            inputIp = uIntToIpv4(ipUInt),
            cidr = cidr,
            ipUInt = ipUInt,
            maskUInt = maskUInt,
            wildcardUInt = wildcardUInt,
            networkUInt = networkUInt,
            broadcastUInt = broadcastUInt,
            networkAddress = uIntToIpv4(networkUInt),
            broadcastAddress = uIntToIpv4(broadcastUInt),
            firstUsableHost = uIntToIpv4(firstHostUInt),
            lastUsableHost = uIntToIpv4(lastHostUInt),
            totalAddresses = totalAddresses,
            totalUsableHosts = totalUsableHosts,
            subnetMask = uIntToIpv4(maskUInt),
            wildcardMask = uIntToIpv4(wildcardUInt),
            ipClass = classifyIp(ipUInt),
            addressScope = determineScope(ipUInt),
            interestingOctetIndex = interestingOctetIndex,
            interestingMaskOctet = interestingMaskOctet,
            magicNumber = magicNumber,
            octetBits = buildOctetBits(ipUInt, cidr),
            maskOctetBits = buildOctetBits(maskUInt, cidr),
            networkOctetBits = buildOctetBits(networkUInt, cidr)
        )
    }

    fun buildOctetBits(value: UInt, cidr: Int): List<List<BitInfo>> {
        return (0 until 4).map { octetIdx ->
            val shiftBase = (3 - octetIdx) * 8
            (0 until 8).map { bitInOctet ->
                val globalBitIndex = octetIdx * 8 + bitInOctet
                val shift = shiftBase + (7 - bitInOctet)
                val bitValue = ((value shr shift) and 1u).toInt()
                BitInfo(
                    bitIndex = globalBitIndex,
                    octetIndex = octetIdx,
                    value = bitValue,
                    isNetworkBit = globalBitIndex < cidr
                )
            }
        }
    }
}
