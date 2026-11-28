package com.apex.sentinel

import com.apex.sentinel.domain.EvaluationRequest
import com.apex.sentinel.domain.PolicyEngine
import com.apex.sentinel.domain.RiskSignals
import com.apex.sentinel.domain.defaultPolicy
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.test.Test

class TrafficQualityReplayTest {
    @Serializable
    private data class Verdict(
        val case: String,
        val action: String,
        val score: Int,
        val reasons: List<String>,
    )

    @Test
    fun `produce scoped synthetic verdicts for comparison with Apex Ad Server`() {
        val policy = defaultPolicy()
        val engine = PolicyEngine()
        val clean = RiskSignals(trustTier = 0, requestsPerMinute = 1, ipRisk = 0.0, deviceIntegrity = "MEETS_DEVICE_INTEGRITY")
        val cases = mapOf(
            "clean" to clean,
            "request_burst" to clean.copy(requestsPerMinute = 128),
            "missing_seller_evidence" to clean,
            "missing_device_evidence" to clean.copy(deviceIntegrity = "UNKNOWN"),
            "network_risk" to clean.copy(ipRisk = 0.9),
        )
        for ((scenario, signals) in cases) {
            val result = engine.evaluate(
                EvaluationRequest(eventId = "fixture-event", eventType = "auction", subjectId = "fixture-subject", signals = signals),
                policy,
            )
            val verdict = Verdict(scenario, result.decision.name, result.score, result.reasons)
            println("APEX_TRAFFIC_REPLAY_V1 ${Json.encodeToString(Verdict.serializer(), verdict)}")
        }
    }
}
