package com.example

import com.example.domain.AddressScope
import com.example.domain.AllocationStatus
import com.example.domain.Ipv4Math
import com.example.domain.Ipv6Math
import com.example.domain.Ipv6Scope
import com.example.domain.QuizQuestionType
import com.example.domain.QuizTopic
import com.example.domain.RouteSummarizer
import com.example.domain.SubnetQuizEngine
import com.example.domain.VlanRequirement
import com.example.domain.VlsmExportFormat
import com.example.domain.VlsmExporter
import com.example.domain.VlsmPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class Ipv4NetworkingTest {

    @Test
    fun `calculator computes 192_168_1_10 slash 24 accurately`() {
        val calc = Ipv4Math.calculate("192.168.1.10", 24)
        assertNotNull(calc)
        calc!!
        assertEquals("192.168.1.0", calc.networkAddress)
        assertEquals("192.168.1.255", calc.broadcastAddress)
        assertEquals("192.168.1.1", calc.firstUsableHost)
        assertEquals("192.168.1.254", calc.lastUsableHost)
        assertEquals(254L, calc.totalUsableHosts)
        assertEquals("255.255.255.0", calc.subnetMask)
        assertEquals("0.0.0.255", calc.wildcardMask)
        assertEquals("Class C", calc.ipClass)
        assertEquals(AddressScope.PRIVATE_RFC1918, calc.addressScope)
        assertEquals(1, calc.magicNumber)
        assertEquals(3, calc.interestingOctetIndex)
    }

    @Test
    fun `calculator computes 10_45_12_78 slash 20 with magic number 16`() {
        val calc = Ipv4Math.calculate("10.45.12.78", 20)
        assertNotNull(calc)
        calc!!
        assertEquals("10.45.0.0", calc.networkAddress)
        assertEquals("10.45.15.255", calc.broadcastAddress)
        assertEquals("10.45.0.1", calc.firstUsableHost)
        assertEquals("10.45.15.254", calc.lastUsableHost)
        assertEquals(4094L, calc.totalUsableHosts)
        assertEquals("255.255.240.0", calc.subnetMask)
        assertEquals("0.0.15.255", calc.wildcardMask)
        assertEquals(3, calc.interestingOctetIndex)
        assertEquals(16, calc.magicNumber)
        assertEquals(AddressScope.PRIVATE_RFC1918, calc.addressScope)
    }

    @Test
    fun `calculator handles slash 30 point to point and public scope`() {
        val calc = Ipv4Math.calculate("8.8.8.8", 30)!!
        assertEquals("8.8.8.8", calc.networkAddress)
        assertEquals("8.8.8.11", calc.broadcastAddress)
        assertEquals("8.8.8.9", calc.firstUsableHost)
        assertEquals("8.8.8.10", calc.lastUsableHost)
        assertEquals(2L, calc.totalUsableHosts)
        assertEquals(4, calc.magicNumber)
        assertEquals(AddressScope.PUBLIC, calc.addressScope)
    }

    @Test
    fun `invalid ip inputs return null gracefully without throwing`() {
        assertNull(Ipv4Math.calculate("", 24))
        assertNull(Ipv4Math.calculate("192.168.1", 24))
        assertNull(Ipv4Math.calculate("256.168.1.1", 24))
        assertNull(Ipv4Math.calculate("192.168.1.-1", 24))
        assertNull(Ipv4Math.calculate("192.168.1.1.1", 24))
        assertNull(Ipv4Math.calculate("abc.def.ghi.jkl", 24))
    }

    @Test
    fun `vlsm sorts largest to smallest with zero overlap and accurate remaining blocks`() {
        val reqs = listOf(
            VlanRequirement("1", "Management", 50),
            VlanRequirement("2", "Cameras", 20),
            VlanRequirement("3", "Guest Wi-Fi", 100)
        )
        val result = VlsmPlanner.plan("192.168.10.0/24", reqs)
        assertTrue(result.isValidBase)
        assertFalse(result.hasOverflow)
        assertEquals(3, result.allocations.size)

        // Largest first: Guest Wi-Fi (100 -> /25), Management (50 -> /26), Cameras (20 -> /27)
        val first = result.allocations[0]
        assertEquals("Guest Wi-Fi", first.name)
        assertEquals(25, first.cidr)
        assertEquals("192.168.10.0", first.networkAddress)
        assertEquals("192.168.10.127", first.broadcastAddress)

        val second = result.allocations[1]
        assertEquals("Management", second.name)
        assertEquals(26, second.cidr)
        assertEquals("192.168.10.128", second.networkAddress)
        assertEquals("192.168.10.191", second.broadcastAddress)

        val third = result.allocations[2]
        assertEquals("Cameras", third.name)
        assertEquals(27, third.cidr)
        assertEquals("192.168.10.192", third.networkAddress)
        assertEquals("192.168.10.223", third.broadcastAddress)

        // Remaining unallocated space: 192.168.10.224/27 (32 IPs)
        assertEquals(32L, result.totalRemainingAddresses)
        assertEquals(1, result.unallocatedBlocks.size)
        assertEquals("192.168.10.224", result.unallocatedBlocks[0].networkAddress)
        assertEquals(27, result.unallocatedBlocks[0].cidr)

        // Verify zero overlap across allocated ranges
        for (i in 0 until result.allocations.size - 1) {
            assertTrue(result.allocations[i].endIpLong < result.allocations[i + 1].startIpLong)
        }
    }

    @Test
    fun `vlsm flags overflow cleanly when requested hosts exceed capacity`() {
        val reqs = listOf(
            VlanRequirement("1", "Huge Dept", 200),
            VlanRequirement("2", "Extra Dept", 100)
        )
        val result = VlsmPlanner.plan("192.168.10.0/24", reqs)
        assertTrue(result.isValidBase)
        assertTrue(result.hasOverflow)
        assertEquals(AllocationStatus.ALLOCATED, result.allocations[0].status)
        assertEquals(AllocationStatus.INSUFFICIENT_SPACE, result.allocations[1].status)
    }

    @Test
    fun `quiz engine generates 4 unique options including correct answer for every type`() {
        val rng = Random(42)
        QuizQuestionType.entries.forEachIndexed { idx, type ->
            val q = SubnetQuizEngine.buildQuestionForType(idx + 1, type, rng)
            assertEquals(4, q.options.distinct().size)
            assertTrue(q.correctAnswer in q.options)
            assertTrue(q.explanationSteps.isNotEmpty())
        }
        val topicQuestion = SubnetQuizEngine.generateQuestion(1, QuizTopic.ADDRESSES, rng)
        assertEquals(4, topicQuestion.options.distinct().size)

        val ipv6Question = SubnetQuizEngine.generateQuestion(2, QuizTopic.IPV6, rng)
        assertEquals(4, ipv6Question.options.distinct().size)
        assertTrue(ipv6Question.type.name.startsWith("IPV6_"))
    }

    @Test
    fun `ipv6 math expands compresses and computes prefix boundaries accurately`() {
        val calc = Ipv6Math.calculate("2001:0db8:85a3:0000:0000:8a2e:0370:7334", 48)
        assertNotNull(calc)
        calc!!
        assertEquals("2001:db8:85a3::8a2e:370:7334", calc.compressedAddress)
        assertEquals("2001:0db8:85a3:0000:0000:8a2e:0370:7334", calc.expandedAddress)
        assertEquals("2001:db8:85a3::", calc.networkCompressed)
        assertEquals("2001:0db8:85a3:ffff:ffff:ffff:ffff:ffff", calc.rangeEndExpanded)
        assertEquals("65,536", calc.slash64CountDisplay)
        assertEquals(Ipv6Scope.DOCUMENTATION, calc.scope)
        assertEquals("ff02::1:ff70:7334", calc.solicitedNodeMulticast)
    }

    @Test
    fun `ipv6 handles link local loopback ula and invalid strings gracefully`() {
        val linkLocal = Ipv6Math.calculate("fe80::1", 64)!!
        assertEquals(Ipv6Scope.LINK_LOCAL, linkLocal.scope)
        assertEquals("fe80::", linkLocal.networkCompressed)
        assertEquals("1", linkLocal.slash64CountDisplay)

        val ula = Ipv6Math.calculate("fd12:3456:789a::1", 64)!!
        assertEquals(Ipv6Scope.UNIQUE_LOCAL, ula.scope)

        val loopback = Ipv6Math.calculate("::1", 128)!!
        assertEquals(Ipv6Scope.LOOPBACK, loopback.scope)
        assertEquals("0000:0000:0000:0000:0000:0000:0000:0001", loopback.expandedAddress)

        assertNull(Ipv6Math.calculate("2001::1::2", 64))
        assertNull(Ipv6Math.calculate("2001:::1", 64))
        assertNull(Ipv6Math.calculate("gggg::1", 64))
        assertNull(Ipv6Math.calculate("", 64))
    }

    @Test
    fun `route summarizer aggregates contiguous and non contiguous routes accurately`() {
        val exact = RouteSummarizer.summarize(
            "192.168.0.0/24\n192.168.1.0/24\n192.168.2.0/24\n192.168.3.0/24"
        )
        assertTrue(exact.isValid)
        assertEquals("192.168.0.0", exact.summaryNetwork)
        assertEquals(22, exact.summaryCidr)
        assertEquals("255.255.252.0", exact.summaryMask)
        assertEquals("0.0.3.255", exact.summaryWildcard)
        assertEquals(1024L, exact.summaryTotalAddresses)
        assertEquals(0L, exact.extraGapAddresses)
        assertTrue(exact.isExactContiguous)

        val gapped = RouteSummarizer.summarize("10.10.0.0/24, 10.10.3.0/24")
        assertTrue(gapped.isValid)
        assertEquals("10.10.0.0", gapped.summaryNetwork)
        assertEquals(22, gapped.summaryCidr)
        assertFalse(gapped.isExactContiguous)
        assertEquals(512L, gapped.coveredUniqueAddresses)
        assertEquals(512L, gapped.extraGapAddresses)

        val invalid = RouteSummarizer.summarize("10.10.0.0/99")
        assertFalse(invalid.isValid)
        assertNotNull(invalid.errorMessage)
    }

    @Test
    fun `vlsm exporter generates csv markdown cisco ios and mikrotik outputs`() {
        val reqs = listOf(
            VlanRequirement("1", "Guest Wi-Fi", 100),
            VlanRequirement("2", "Management", 50)
        )
        val planResult = VlsmPlanner.plan("192.168.10.0/24", reqs)

        val csv = VlsmExporter.export("Branch Office", planResult, VlsmExportFormat.CSV)
        assertTrue(csv.contains("Rank,Department,Requested Hosts,Network"))
        assertTrue(csv.contains("\"Guest Wi-Fi\",100,192.168.10.0,/25"))

        val md = VlsmExporter.export("Branch Office", planResult, VlsmExportFormat.MARKDOWN)
        assertTrue(md.contains("## Branch Office"))
        assertTrue(md.contains("| 1 | Guest Wi-Fi | 100 | `192.168.10.0/25` |"))

        val cisco = VlsmExporter.export("Branch Office", planResult, VlsmExportFormat.CISCO_IOS)
        assertTrue(cisco.contains("interface Vlan10"))
        assertTrue(cisco.contains("ip address 192.168.10.1 255.255.255.128"))

        val mikrotik = VlsmExporter.export("Branch Office", planResult, VlsmExportFormat.MIKROTIK)
        assertTrue(mikrotik.contains("/interface vlan add name=vlan10 vlan-id=10"))
        assertTrue(mikrotik.contains("/ip address add address=192.168.10.1/25 interface=vlan10"))
    }
}
