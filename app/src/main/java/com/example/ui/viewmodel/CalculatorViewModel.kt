package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.domain.Ipv4Math
import com.example.domain.Ipv6Calculation
import com.example.domain.Ipv6Math
import com.example.domain.RouteSummarizer
import com.example.domain.RouteSummaryResult
import com.example.domain.SubnetCalculation
import com.example.domain.SubnetMaskOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class IpVersionMode(val label: String, val isProFeature: Boolean = false) {
    IPV4("IPv4"),
    IPV6("IPv6"),
    SUMMARIZE("Summarize", isProFeature = true)
}

private const val DEFAULT_ROUTE_SUMMARY_INPUT =
    "192.168.0.0/24\n192.168.1.0/24\n192.168.2.0/24\n192.168.3.0/24"

data class CalculatorUiState(
    val ipVersionMode: IpVersionMode = IpVersionMode.IPV4,
    val ipInput: String = "192.168.1.10",
    val cidr: Int = 24,
    val ipError: String? = null,
    val calculation: SubnetCalculation = Ipv4Math.calculate("192.168.1.10", 24)!!,
    val maskOptions: List<SubnetMaskOption> = Ipv4Math.subnetMaskOptions(8, 30),
    val ipv6Input: String = "2001:db8:85a3::8a2e:370:7334",
    val ipv6PrefixLength: Int = 64,
    val ipv6Error: String? = null,
    val ipv6Calculation: Ipv6Calculation = Ipv6Math.calculate("2001:db8:85a3::8a2e:370:7334", 64)!!,
    val routeSummaryInput: String = DEFAULT_ROUTE_SUMMARY_INPUT,
    val routeSummaryResult: RouteSummaryResult = RouteSummarizer.summarize(DEFAULT_ROUTE_SUMMARY_INPUT)
)

class CalculatorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    fun onIpVersionModeChanged(mode: IpVersionMode) {
        _uiState.update { it.copy(ipVersionMode = mode) }
    }

    fun onIpInputChanged(raw: String) {
        val sanitized = raw.filter { it.isDigit() || it == '.' }.take(15)
        _uiState.update { current ->
            val calc = Ipv4Math.calculate(sanitized, current.cidr)
            if (calc != null) {
                current.copy(
                    ipInput = sanitized,
                    ipError = null,
                    calculation = calc
                )
            } else {
                current.copy(
                    ipInput = sanitized,
                    ipError = validateIpMessage(sanitized)
                )
            }
        }
    }

    fun onPresetSelected(presetIp: String) {
        _uiState.update { current ->
            val calc = Ipv4Math.calculate(presetIp, current.cidr) ?: current.calculation
            current.copy(
                ipInput = presetIp,
                ipError = null,
                calculation = calc
            )
        }
    }

    fun onCidrChanged(newCidr: Int) {
        val clamped = newCidr.coerceIn(8, 30)
        _uiState.update { current ->
            val targetIp = if (current.ipError == null) current.ipInput else current.calculation.inputIp
            val calc = Ipv4Math.calculate(targetIp, clamped) ?: current.calculation
            current.copy(
                cidr = clamped,
                calculation = calc
            )
        }
    }

    fun onIpv6InputChanged(raw: String) {
        val sanitized = raw.filter { ch ->
            ch.isDigit() || ch in 'a'..'f' || ch in 'A'..'F' || ch == ':'
        }.take(39)

        _uiState.update { current ->
            val calc = Ipv6Math.calculate(sanitized, current.ipv6PrefixLength)
            if (calc != null) {
                current.copy(
                    ipv6Input = sanitized,
                    ipv6Error = null,
                    ipv6Calculation = calc
                )
            } else {
                current.copy(
                    ipv6Input = sanitized,
                    ipv6Error = validateIpv6Message(sanitized)
                )
            }
        }
    }

    fun onIpv6PresetSelected(presetIp: String, suggestedPrefix: Int? = null) {
        _uiState.update { current ->
            val nextPrefix = (suggestedPrefix ?: current.ipv6PrefixLength).coerceIn(8, 128)
            val calc = Ipv6Math.calculate(presetIp, nextPrefix) ?: current.ipv6Calculation
            current.copy(
                ipv6Input = presetIp,
                ipv6PrefixLength = nextPrefix,
                ipv6Error = null,
                ipv6Calculation = calc
            )
        }
    }

    fun onIpv6PrefixChanged(newPrefix: Int) {
        val clamped = newPrefix.coerceIn(8, 128)
        _uiState.update { current ->
            val targetIp = if (current.ipv6Error == null) {
                current.ipv6Input
            } else {
                current.ipv6Calculation.inputAddress
            }
            val calc = Ipv6Math.calculate(targetIp, clamped) ?: current.ipv6Calculation
            current.copy(
                ipv6PrefixLength = clamped,
                ipv6Calculation = calc
            )
        }
    }

    fun onRouteSummaryInputChanged(raw: String) {
        val filtered = raw.filter { it.isDigit() || it == '.' || it == '/' || it == '\n' || it == ',' || it == ' ' }
            .take(500)
        _uiState.update {
            it.copy(
                routeSummaryInput = filtered,
                routeSummaryResult = RouteSummarizer.summarize(filtered)
            )
        }
    }

    fun loadRouteSummaryPreset(presetText: String) {
        _uiState.update {
            it.copy(
                routeSummaryInput = presetText,
                routeSummaryResult = RouteSummarizer.summarize(presetText)
            )
        }
    }

    private fun validateIpMessage(raw: String): String {
        if (raw.isBlank()) return "Enter an IPv4 address (e.g. 192.168.1.10)"
        val parts = raw.split('.')
        if (parts.size != 4) return "IPv4 requires 4 octets separated by dots"
        for (part in parts) {
            if (part.isEmpty()) return "Octet cannot be empty"
            val value = part.toIntOrNull() ?: return "Use digits 0–255 only"
            if (value !in 0..255) return "Each octet must be 0–255 ($value is out of range)"
        }
        return "Invalid IPv4 format"
    }

    private fun validateIpv6Message(raw: String): String {
        if (raw.isBlank()) return "Enter an IPv6 address (e.g. 2001:db8::1)"
        if (raw.contains(":::")) return "Triple colon (:::) is invalid"
        if (raw.split("::").size > 2) return "Only one :: compression is allowed"
        return "Enter 8 hextets or valid :: compressed IPv6"
    }
}
