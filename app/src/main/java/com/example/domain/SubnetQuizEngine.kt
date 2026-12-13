package com.example.domain

import kotlin.random.Random

enum class QuizTopic(val label: String) {
    ALL("All Topics"),
    ADDRESSES("Net & Broadcast"),
    HOSTS_AND_MASKS("Masks & Hosts"),
    IPV6("IPv6")
}

enum class QuizQuestionType {
    BROADCAST_ADDRESS,
    NETWORK_ADDRESS,
    FIRST_USABLE_HOST,
    LAST_USABLE_HOST,
    USABLE_HOSTS_COUNT,
    SUBNET_MASK_FROM_CIDR,
    MAGIC_NUMBER,
    IPV6_COMPRESSION,
    IPV6_NETWORK_PREFIX,
    IPV6_SLASH64_SUBNETS,
    IPV6_SCOPE
}

data class QuizQuestion(
    val id: Int,
    val type: QuizQuestionType,
    val prompt: String,
    val targetCidrText: String,
    val options: List<String>,
    val correctAnswer: String,
    val explanationSteps: List<String>
)

object SubnetQuizEngine {

    fun generateQuestion(
        questionNumber: Int,
        topic: QuizTopic = QuizTopic.ALL,
        random: Random = Random.Default
    ): QuizQuestion {
        val allowedTypes = when (topic) {
            QuizTopic.ALL -> QuizQuestionType.entries
            QuizTopic.ADDRESSES -> listOf(
                QuizQuestionType.BROADCAST_ADDRESS,
                QuizQuestionType.NETWORK_ADDRESS,
                QuizQuestionType.FIRST_USABLE_HOST,
                QuizQuestionType.LAST_USABLE_HOST
            )
            QuizTopic.HOSTS_AND_MASKS -> listOf(
                QuizQuestionType.USABLE_HOSTS_COUNT,
                QuizQuestionType.SUBNET_MASK_FROM_CIDR,
                QuizQuestionType.MAGIC_NUMBER
            )
            QuizTopic.IPV6 -> listOf(
                QuizQuestionType.IPV6_COMPRESSION,
                QuizQuestionType.IPV6_NETWORK_PREFIX,
                QuizQuestionType.IPV6_SLASH64_SUBNETS,
                QuizQuestionType.IPV6_SCOPE
            )
        }

        val type = allowedTypes[random.nextInt(allowedTypes.size)]
        return buildQuestionForType(questionNumber, type, random)
    }

    fun buildQuestionForType(
        id: Int,
        type: QuizQuestionType,
        random: Random = Random.Default
    ): QuizQuestion {
        return when (type) {
            QuizQuestionType.IPV6_COMPRESSION -> buildIpv6CompressionQuestion(id, random)
            QuizQuestionType.IPV6_NETWORK_PREFIX -> buildIpv6NetworkPrefixQuestion(id, random)
            QuizQuestionType.IPV6_SLASH64_SUBNETS -> buildIpv6Slash64Question(id, random)
            QuizQuestionType.IPV6_SCOPE -> buildIpv6ScopeQuestion(id, random)
            else -> buildIpv4Question(id, type, random)
        }
    }

    private fun buildIpv4Question(
        id: Int,
        type: QuizQuestionType,
        random: Random
    ): QuizQuestion {
        val cidr = when (type) {
            QuizQuestionType.USABLE_HOSTS_COUNT -> random.nextInt(20, 31)
            QuizQuestionType.SUBNET_MASK_FROM_CIDR -> random.nextInt(17, 31)
            QuizQuestionType.MAGIC_NUMBER -> listOf(17, 18, 19, 20, 21, 22, 23, 25, 26, 27, 28, 29, 30).random(random)
            else -> random.nextInt(17, 30)
        }

        val ipStr = generateInterestingIp(random)
        val calc = Ipv4Math.calculate(ipStr, cidr)!!
        val target = "$ipStr/$cidr"

        return when (type) {
            QuizQuestionType.BROADCAST_ADDRESS -> {
                val correct = calc.broadcastAddress
                val distractors = buildIpDistractors(calc, correct, isBroadcast = true, random = random)
                QuizQuestion(
                    id = id,
                    type = type,
                    prompt = "Find the broadcast address for $target",
                    targetCidrText = target,
                    options = (distractors + correct).shuffled(random),
                    correctAnswer = correct,
                    explanationSteps = buildRangeExplanationSteps(calc, "Broadcast Address", correct)
                )
            }

            QuizQuestionType.NETWORK_ADDRESS -> {
                val correct = calc.networkAddress
                val distractors = buildIpDistractors(calc, correct, isBroadcast = false, random = random)
                QuizQuestion(
                    id = id,
                    type = type,
                    prompt = "Find the network ID for $target",
                    targetCidrText = target,
                    options = (distractors + correct).shuffled(random),
                    correctAnswer = correct,
                    explanationSteps = buildRangeExplanationSteps(calc, "Network Address", correct)
                )
            }

            QuizQuestionType.FIRST_USABLE_HOST -> {
                val correct = calc.firstUsableHost
                val candidates = linkedSetOf(
                    calc.networkAddress,
                    Ipv4Math.uIntToIpv4(calc.networkUInt + 2u),
                    calc.lastUsableHost,
                    calc.broadcastAddress
                ).filter { it != correct }.take(3)
                QuizQuestion(
                    id = id,
                    type = type,
                    prompt = "Find the first usable host IP for $target",
                    targetCidrText = target,
                    options = (candidates + correct).shuffled(random),
                    correctAnswer = correct,
                    explanationSteps = buildRangeExplanationSteps(
                        calc,
                        "First Usable Host (Network + 1)",
                        correct
                    )
                )
            }

            QuizQuestionType.LAST_USABLE_HOST -> {
                val correct = calc.lastUsableHost
                val candidates = linkedSetOf(
                    calc.broadcastAddress,
                    Ipv4Math.uIntToIpv4(calc.broadcastUInt - 2u),
                    calc.firstUsableHost,
                    calc.networkAddress
                ).filter { it != correct }.take(3)
                QuizQuestion(
                    id = id,
                    type = type,
                    prompt = "Find the last usable host IP for $target",
                    targetCidrText = target,
                    options = (candidates + correct).shuffled(random),
                    correctAnswer = correct,
                    explanationSteps = buildRangeExplanationSteps(
                        calc,
                        "Last Usable Host (Broadcast - 1)",
                        correct
                    )
                )
            }

            QuizQuestionType.USABLE_HOSTS_COUNT -> {
                val hostBits = 32 - cidr
                val total = 1L shl hostBits
                val correct = (total - 2L).toString()
                val candidates = linkedSetOf(
                    total.toString(),
                    ((1L shl (hostBits - 1)) - 2L).coerceAtLeast(2L).toString(),
                    ((1L shl (hostBits + 1)) - 2L).toString(),
                    (total - 4L).coerceAtLeast(1L).toString()
                ).filter { it != correct }.take(3)
                QuizQuestion(
                    id = id,
                    type = type,
                    prompt = "How many usable host addresses are in a /$cidr subnet?",
                    targetCidrText = "/$cidr",
                    options = (candidates + correct).shuffled(random),
                    correctAnswer = correct,
                    explanationSteps = listOf(
                        "1. Count host bits: 32 - $cidr = $hostBits host bits.",
                        "2. Calculate total IP addresses: 2^$hostBits = $total.",
                        "3. Subtract 2 reserved addresses (Network ID and Broadcast): $total - 2 = $correct usable hosts."
                    )
                )
            }

            QuizQuestionType.SUBNET_MASK_FROM_CIDR -> {
                val correct = calc.subnetMask
                val candidates = listOf(-3, -2, -1, 1, 2, 3)
                    .mapNotNull { delta ->
                        val altCidr = cidr + delta
                        if (altCidr in 8..30 && altCidr != cidr) {
                            Ipv4Math.uIntToIpv4(Ipv4Math.cidrToMaskUInt(altCidr))
                        } else null
                    }
                    .distinct()
                    .filter { it != correct }
                    .take(3)
                QuizQuestion(
                    id = id,
                    type = type,
                    prompt = "What is the dotted-decimal subnet mask for /$cidr?",
                    targetCidrText = "/$cidr",
                    options = (candidates + correct).shuffled(random),
                    correctAnswer = correct,
                    explanationSteps = listOf(
                        "1. /$cidr has $cidr consecutive 1-bits followed by ${32 - cidr} 0-bits.",
                        "2. Break into 4 octets of 8 bits: ${
                            calc.maskOctetBits.joinToString(".") { octet ->
                                octet.joinToString("") { it.value.toString() }
                            }
                        }.",
                        "3. Convert each octet to decimal: $correct."
                    )
                )
            }

            QuizQuestionType.MAGIC_NUMBER -> {
                val correct = calc.magicNumber.toString()
                val candidates = listOf(4, 8, 16, 32, 64, 128, 2)
                    .filter { it != calc.magicNumber }
                    .shuffled(random)
                    .take(3)
                    .map { it.toString() }
                QuizQuestion(
                    id = id,
                    type = type,
                    prompt = "What is the Magic Number (block size in Octet ${calc.interestingOctetIndex}) for /$cidr?",
                    targetCidrText = "/$cidr",
                    options = (candidates + correct).shuffled(random),
                    correctAnswer = correct,
                    explanationSteps = listOf(
                        "1. Find the subnet mask for /$cidr: ${calc.subnetMask}.",
                        "2. Identify the interesting octet (Octet ${calc.interestingOctetIndex}): value is ${calc.interestingMaskOctet}.",
                        "3. Apply the Magic Number formula: 256 - ${calc.interestingMaskOctet} = $correct."
                    )
                )
            }

            else -> error("Unexpected IPv4 type $type")
        }
    }

    private fun buildIpv6CompressionQuestion(id: Int, random: Random): QuizQuestion {
        val h0 = "2001"
        val h1 = "0db8"
        val h2 = listOf("00a1", "004c", "08b0", "000f").random(random)
        val h6 = listOf("0010", "00ff", "0370", "002a").random(random)
        val h7 = listOf("0001", "0042", "7334", "0a05").random(random)

        val expanded = "$h0:$h1:$h2:0000:0000:0000:$h6:$h7"
        val calc = Ipv6Math.calculate(expanded, 64)!!
        val correct = calc.compressedAddress

        val h2Trim = h2.trimStart('0').ifEmpty { "0" }
        val h6Trim = h6.trimStart('0').ifEmpty { "0" }
        val h7Trim = h7.trimStart('0').ifEmpty { "0" }

        val distractors = linkedSetOf(
            "$h0:$h1:$h2::$h6:$h7",
            "$h0:db8:$h2Trim:0:0:0:$h6Trim:$h7Trim",
            "$h0:db8:$h2Trim::0::$h6Trim:$h7Trim",
            "$h0:db8:$h2::0:$h6Trim:$h7Trim"
        ).filter { it != correct }.take(3)

        return QuizQuestion(
            id = id,
            type = QuizQuestionType.IPV6_COMPRESSION,
            prompt = "Compress $expanded using RFC 5952 rules",
            targetCidrText = "IPv6 · RFC 5952",
            options = (distractors + correct).shuffled(random),
            correctAnswer = correct,
            explanationSteps = listOf(
                "1. Remove leading zeros from each 16-bit hextet ($h1 → db8, $h2 → $h2Trim, $h6 → $h6Trim, $h7 → $h7Trim).",
                "2. Replace the longest consecutive run of all-zero hextets (0000:0000:0000) with a single ::.",
                "3. Result: $correct."
            )
        )
    }

    private fun buildIpv6NetworkPrefixQuestion(id: Int, random: Random): QuizQuestion {
        val prefix = listOf(32, 48, 56, 64).random(random)
        val h2 = random.nextInt(0x1000, 0x9999).toString(16)
        val h3 = ((random.nextInt(1, 15) shl 12) or random.nextInt(0x0100, 0x0FFF)).toString(16)
        val h4 = random.nextInt(0x1000, 0xFFFF).toString(16)
        val h7 = random.nextInt(0x0010, 0x0FFF).toString(16)

        val ipStr = "2001:db8:$h2:$h3:$h4::${h7}"
        val calc = Ipv6Math.calculate(ipStr, prefix)!!
        val correct = "${calc.networkCompressed}/$prefix"

        val altPrefixes = listOf(32, 48, 56, 64).filter { it != prefix }
        val distractors = linkedSetOf<String>().apply {
            altPrefixes.forEach { alt ->
                val altCalc = Ipv6Math.calculate(ipStr, alt)!!
                add("${altCalc.networkCompressed}/$prefix")
            }
            add("${calc.compressedAddress}/$prefix")
        }.filter { it != correct }.take(3)

        return QuizQuestion(
            id = id,
            type = QuizQuestionType.IPV6_NETWORK_PREFIX,
            prompt = "Find the compressed network prefix for $ipStr/$prefix",
            targetCidrText = "IPv6 /$prefix",
            options = (distractors + correct).shuffled(random),
            correctAnswer = correct,
            explanationSteps = listOf(
                "1. A /$prefix prefix keeps the first $prefix bits (${prefix / 4} hex nibbles) and zeros all remaining ${128 - prefix} bits.",
                "2. Masking $ipStr to /$prefix produces ${calc.networkExpanded}.",
                "3. Compress trailing zeros with :: → $correct."
            )
        )
    }

    private fun buildIpv6Slash64Question(id: Int, random: Random): QuizQuestion {
        val prefix = listOf(48, 52, 56, 60, 62).random(random)
        val calc = Ipv6Math.calculate("2001:db8::", prefix)!!
        val correct = calc.slash64CountDisplay!!
        val subnetBits = 64 - prefix

        val distractors = listOf(48, 52, 56, 60, 62)
            .filter { it != prefix }
            .mapNotNull { Ipv6Math.calculate("2001:db8::", it)?.slash64CountDisplay }
            .filter { it != correct }
            .shuffled(random)
            .take(3)

        return QuizQuestion(
            id = id,
            type = QuizQuestionType.IPV6_SLASH64_SUBNETS,
            prompt = "How many /64 LAN subnets fit inside a /$prefix IPv6 block?",
            targetCidrText = "/$prefix → /64",
            options = (distractors + correct).shuffled(random),
            correctAnswer = correct,
            explanationSteps = listOf(
                "1. Standard IPv6 LANs use a /64 prefix.",
                "2. Subtract your allocation prefix from 64: 64 - $prefix = $subnetBits subnet bits.",
                "3. Calculate 2^$subnetBits = $correct /64 subnets."
            )
        )
    }

    private fun buildIpv6ScopeQuestion(id: Int, random: Random): QuizQuestion {
        val samples = listOf(
            "2606:4700:4700::1111" to "Global Unicast · 2000::/3",
            "fd12:3456:789a::1" to "Unique Local (ULA) · fc00::/7",
            "fe80::1a2b:3c4d" to "Link-Local · fe80::/10",
            "ff02::1" to "Multicast · ff00::/8",
            "2001:db8::42" to "Documentation · 2001:db8::/32",
            "::1" to "Loopback · ::1/128"
        )
        val (sampleIp, _) = samples.random(random)
        val calc = Ipv6Math.calculate(sampleIp, 64)!!
        val correct = calc.scope.badgeLabel

        val distractors = samples
            .map { it.second }
            .filter { it != correct }
            .distinct()
            .shuffled(random)
            .take(3)

        val reason = when (calc.scope) {
            Ipv6Scope.GLOBAL_UNICAST -> "Addresses starting with 2xxx or 3xxx fall inside 2000::/3 (public Global Unicast)."
            Ipv6Scope.UNIQUE_LOCAL -> "Addresses starting with fc00:: through fdff:: belong to fc00::/7 (private Unique Local Addresses)."
            Ipv6Scope.LINK_LOCAL -> "Addresses starting with fe80:: through febf:: fall inside fe80::/10 (Link-Local, non-routable)."
            Ipv6Scope.MULTICAST -> "Addresses starting with ffxx belong to ff00::/8 (IPv6 Multicast)."
            Ipv6Scope.DOCUMENTATION -> "2001:db8::/32 is reserved by RFC 3849 for documentation and lab examples."
            Ipv6Scope.LOOPBACK -> "::1 (127 zeros followed by 1) is the IPv6 Loopback address, equivalent to 127.0.0.1."
            else -> "Identified by inspecting the leading IPv6 prefix bits."
        }

        return QuizQuestion(
            id = id,
            type = QuizQuestionType.IPV6_SCOPE,
            prompt = "Which IPv6 address scope does $sampleIp belong to?",
            targetCidrText = "IPv6 Scope",
            options = (distractors + correct).shuffled(random),
            correctAnswer = correct,
            explanationSteps = listOf(
                "1. Inspect the leading hextet/prefix of $sampleIp.",
                "2. $reason",
                "3. Scope: $correct."
            )
        )
    }

    private fun generateInterestingIp(random: Random): String {
        return when (random.nextInt(3)) {
            0 -> "10.${random.nextInt(1, 250)}.${random.nextInt(1, 250)}.${random.nextInt(1, 250)}"
            1 -> "172.${random.nextInt(16, 32)}.${random.nextInt(1, 250)}.${random.nextInt(1, 250)}"
            else -> "192.168.${random.nextInt(1, 250)}.${random.nextInt(1, 250)}"
        }
    }

    private fun buildIpDistractors(
        calc: SubnetCalculation,
        correct: String,
        isBroadcast: Boolean,
        random: Random
    ): List<String> {
        val pool = linkedSetOf<String>()
        val delta = calc.magicNumber.toUInt()
        val shift = (4 - calc.interestingOctetIndex) * 8
        val step = delta shl shift

        if (isBroadcast) {
            pool += calc.lastUsableHost
            pool += calc.networkAddress
            pool += Ipv4Math.uIntToIpv4(calc.broadcastUInt + step)
            pool += Ipv4Math.uIntToIpv4(calc.broadcastUInt - 2u)
            pool += Ipv4Math.uIntToIpv4(calc.networkUInt + step)
        } else {
            pool += calc.firstUsableHost
            pool += calc.broadcastAddress
            pool += Ipv4Math.uIntToIpv4(calc.networkUInt + step)
            pool += Ipv4Math.uIntToIpv4(calc.networkUInt - step)
            pool += Ipv4Math.uIntToIpv4(calc.networkUInt + 2u)
        }

        var extra = 1u
        while (pool.count { it != correct } < 3) {
            pool += Ipv4Math.uIntToIpv4(calc.networkUInt + extra)
            extra++
        }

        return pool.filter { it != correct }.shuffled(random).take(3)
    }

    private fun buildRangeExplanationSteps(
        calc: SubnetCalculation,
        targetLabel: String,
        answer: String
    ): List<String> {
        val interestingOctetValue = when (calc.interestingOctetIndex) {
            1 -> ((calc.ipUInt shr 24) and 0xFFu).toInt()
            2 -> ((calc.ipUInt shr 16) and 0xFFu).toInt()
            3 -> ((calc.ipUInt shr 8) and 0xFFu).toInt()
            else -> (calc.ipUInt and 0xFFu).toInt()
        }
        val netInteresting = (interestingOctetValue / calc.magicNumber) * calc.magicNumber
        val nextSubnetInteresting = netInteresting + calc.magicNumber

        return listOf(
            "1. Subnet mask for /${calc.cidr} is ${calc.subnetMask}. Interesting octet is Octet ${calc.interestingOctetIndex} (mask value ${calc.interestingMaskOctet}).",
            "2. Magic Number = 256 - ${calc.interestingMaskOctet} = ${calc.magicNumber}. Multiples in Octet ${calc.interestingOctetIndex}: ..., $netInteresting, $nextSubnetInteresting, ...",
            "3. ${calc.inputIp} falls in the block starting at $netInteresting (Network: ${calc.networkAddress}) before $nextSubnetInteresting (Broadcast: ${calc.broadcastAddress}).",
            "4. Usable hosts run from ${calc.firstUsableHost} to ${calc.lastUsableHost}. Therefore, $targetLabel = $answer."
        )
    }
}
