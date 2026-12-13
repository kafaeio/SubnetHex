package com.example.domain

data class VlanRequirement(
    val id: String,
    val name: String,
    val requiredHosts: Int
)

enum class AllocationStatus {
    ALLOCATED,
    INSUFFICIENT_SPACE,
    INVALID_REQUIREMENT
}

data class VlsmSubnetAllocation(
    val id: String,
    val name: String,
    val requiredHosts: Int,
    val status: AllocationStatus,
    val cidr: Int = 0,
    val subnetMask: String = "",
    val networkAddress: String = "",
    val broadcastAddress: String = "",
    val firstUsableHost: String = "",
    val lastUsableHost: String = "",
    val totalAddresses: Long = 0L,
    val usableHosts: Long = 0L,
    val unusedHosts: Long = 0L,
    val startIpLong: Long = 0L,
    val endIpLong: Long = 0L
)

data class UnallocatedBlock(
    val networkAddress: String,
    val cidr: Int,
    val addressCount: Long,
    val rangeText: String
)

data class VlsmPlanResult(
    val isValidBase: Boolean,
    val errorMessage: String? = null,
    val baseNetworkAddress: String = "",
    val baseCidr: Int = 24,
    val baseTotalAddresses: Long = 0L,
    val totalAllocatedAddresses: Long = 0L,
    val totalRemainingAddresses: Long = 0L,
    val utilizationPercent: Float = 0f,
    val allocations: List<VlsmSubnetAllocation> = emptyList(),
    val unallocatedBlocks: List<UnallocatedBlock> = emptyList(),
    val hasOverflow: Boolean = false
)

object VlsmPlanner {

    fun parseCidrInput(input: String): Pair<UInt, Int>? {
        val trimmed = input.trim()
        val parts = trimmed.split('/')
        if (parts.size != 2) return null
        val ipUInt = Ipv4Math.parseIpv4ToUInt(parts[0]) ?: return null
        val cidr = parts[1].trim().toIntOrNull() ?: return null
        if (cidr !in 8..30) return null
        val networkStart = ipUInt and Ipv4Math.cidrToMaskUInt(cidr)
        return networkStart to cidr
    }

    fun plan(baseInput: String, requirements: List<VlanRequirement>): VlsmPlanResult {
        val parsed = parseCidrInput(baseInput)
            ?: return VlsmPlanResult(
                isValidBase = false,
                errorMessage = "Enter a valid IPv4/CIDR block (e.g., 192.168.10.0/24, /8 to /30)."
            )

        val (baseStartUInt, baseCidr) = parsed
        val baseStartLong = baseStartUInt.toLong()
        val baseTotalAddresses = 1L shl (32 - baseCidr)
        val baseEndLong = baseStartLong + baseTotalAddresses - 1L
        val baseNetworkAddress = Ipv4Math.uIntToIpv4(baseStartUInt)

        val validSorted = requirements
            .withIndex()
            .sortedWith(compareByDescending<IndexedValue<VlanRequirement>> { it.value.requiredHosts }.thenBy { it.index })
            .map { it.value }

        var cursor = baseStartLong
        var allocatedSum = 0L
        var hasOverflow = false
        val allocations = mutableListOf<VlsmSubnetAllocation>()

        for (req in validSorted) {
            if (req.requiredHosts <= 0) {
                allocations += VlsmSubnetAllocation(
                    id = req.id,
                    name = req.name.ifBlank { "Unnamed VLAN" },
                    requiredHosts = req.requiredHosts,
                    status = AllocationStatus.INVALID_REQUIREMENT
                )
                continue
            }

            val hostBits = findMinimumHostBits(req.requiredHosts)
            if (hostBits == null) {
                hasOverflow = true
                allocations += VlsmSubnetAllocation(
                    id = req.id,
                    name = req.name.ifBlank { "Unnamed VLAN" },
                    requiredHosts = req.requiredHosts,
                    status = AllocationStatus.INSUFFICIENT_SPACE
                )
                continue
            }

            val neededCidr = 32 - hostBits
            val blockSize = 1L shl hostBits
            val alignedStart = ((cursor + blockSize - 1L) / blockSize) * blockSize
            val blockEnd = alignedStart + blockSize - 1L

            if (neededCidr < baseCidr || blockEnd > baseEndLong) {
                hasOverflow = true
                allocations += VlsmSubnetAllocation(
                    id = req.id,
                    name = req.name.ifBlank { "Unnamed VLAN" },
                    requiredHosts = req.requiredHosts,
                    status = AllocationStatus.INSUFFICIENT_SPACE,
                    cidr = neededCidr,
                    totalAddresses = blockSize,
                    usableHosts = blockSize - 2L
                )
                continue
            }

            val netUInt = alignedStart.toUInt()
            val bcastUInt = blockEnd.toUInt()
            val maskUInt = Ipv4Math.cidrToMaskUInt(neededCidr)
            val usableHosts = blockSize - 2L

            allocations += VlsmSubnetAllocation(
                id = req.id,
                name = req.name.ifBlank { "Unnamed VLAN" },
                requiredHosts = req.requiredHosts,
                status = AllocationStatus.ALLOCATED,
                cidr = neededCidr,
                subnetMask = Ipv4Math.uIntToIpv4(maskUInt),
                networkAddress = Ipv4Math.uIntToIpv4(netUInt),
                broadcastAddress = Ipv4Math.uIntToIpv4(bcastUInt),
                firstUsableHost = Ipv4Math.uIntToIpv4(netUInt + 1u),
                lastUsableHost = Ipv4Math.uIntToIpv4(bcastUInt - 1u),
                totalAddresses = blockSize,
                usableHosts = usableHosts,
                unusedHosts = usableHosts - req.requiredHosts.toLong(),
                startIpLong = alignedStart,
                endIpLong = blockEnd
            )

            allocatedSum += blockSize
            cursor = blockEnd + 1L
        }

        val unallocatedBlocks = decomposeRangeToCidrBlocks(
            allocatedRanges = allocations
                .filter { it.status == AllocationStatus.ALLOCATED }
                .map { it.startIpLong to it.endIpLong },
            baseStart = baseStartLong,
            baseEnd = baseEndLong
        )

        val remainingAddresses = (baseTotalAddresses - allocatedSum).coerceAtLeast(0L)
        val utilization = if (baseTotalAddresses > 0L) {
            (allocatedSum.toFloat() / baseTotalAddresses.toFloat()).coerceIn(0f, 1f)
        } else 0f

        return VlsmPlanResult(
            isValidBase = true,
            baseNetworkAddress = baseNetworkAddress,
            baseCidr = baseCidr,
            baseTotalAddresses = baseTotalAddresses,
            totalAllocatedAddresses = allocatedSum,
            totalRemainingAddresses = remainingAddresses,
            utilizationPercent = utilization,
            allocations = allocations,
            unallocatedBlocks = unallocatedBlocks,
            hasOverflow = hasOverflow
        )
    }

    private fun findMinimumHostBits(requiredHosts: Int): Int? {
        if (requiredHosts <= 0) return null
        for (bits in 2..24) {
            val usable = (1L shl bits) - 2L
            if (usable >= requiredHosts.toLong()) return bits
        }
        return null
    }

    private fun decomposeRangeToCidrBlocks(
        allocatedRanges: List<Pair<Long, Long>>,
        baseStart: Long,
        baseEnd: Long
    ): List<UnallocatedBlock> {
        val sorted = allocatedRanges.sortedBy { it.first }
        val gaps = mutableListOf<Pair<Long, Long>>()
        var pointer = baseStart
        for ((start, end) in sorted) {
            if (start > pointer) {
                gaps += pointer to (start - 1L)
            }
            pointer = maxOf(pointer, end + 1L)
        }
        if (pointer <= baseEnd) {
            gaps += pointer to baseEnd
        }

        val blocks = mutableListOf<UnallocatedBlock>()
        for ((gapStart, gapEnd) in gaps) {
            var cur = gapStart
            while (cur <= gapEnd) {
                val remaining = gapEnd - cur + 1L
                var maxAlignedSize = 1L
                while (maxAlignedSize * 2L <= remaining && (cur % (maxAlignedSize * 2L)) == 0L) {
                    maxAlignedSize *= 2L
                }
                val hostBits = java.lang.Long.numberOfTrailingZeros(maxAlignedSize)
                val cidr = 32 - hostBits
                val netStr = Ipv4Math.uIntToIpv4(cur.toUInt())
                val endStr = Ipv4Math.uIntToIpv4((cur + maxAlignedSize - 1L).toUInt())
                blocks += UnallocatedBlock(
                    networkAddress = netStr,
                    cidr = cidr,
                    addressCount = maxAlignedSize,
                    rangeText = if (maxAlignedSize == 1L) netStr else "$netStr – $endStr"
                )
                cur += maxAlignedSize
            }
        }
        return blocks
    }
}
