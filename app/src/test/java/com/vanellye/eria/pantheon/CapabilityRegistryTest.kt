package com.vanellye.eria.pantheon

import org.junit.Assert.*
import org.junit.Test

class CapabilityRegistryTest {
    private class Verifier(private val accepted: Boolean = true) : CapabilityGrantVerifier {
        override fun verify(grant: CapabilityGrant) = accepted
    }
    private class Audit : CapabilityAuditSink {
        val decisions = mutableListOf<String>()
        override fun record(capabilityId: CapabilityId, scope: String, allowed: Boolean, reason: String) {
            decisions += "${allowed}:${reason}"
        }
    }
    private class Handler : CapabilityHandler {
        override val capabilityId = CapabilityId.INSPECT_RUNTIME
        override fun execute(request: CapabilityRequest) = mapOf("runtime" to "ready")
    }
    private fun grant(
        id: CapabilityId = CapabilityId.INSPECT_RUNTIME,
        scope: String = "runtime.inspect",
        expiry: Long = 200L,
        approved: Boolean = true,
        revoked: Boolean = false
    ) = CapabilityGrant(id, scope, "approval-test", expiry, approved, revoked)

    @Test fun dispatchesOnlyRegisteredAndVerifiedHandler() {
        val audit = Audit()
        val registry = CapabilityRegistry(Verifier(), audit) { 100L }
        registry.register(Handler())
        val result = registry.dispatch(CapabilityRequest(CapabilityId.INSPECT_RUNTIME, "runtime.inspect"), grant())
        assertTrue(result.allowed)
        assertTrue(result.actionTaken)
        assertEquals("ready", result.output["runtime"])
    }

    @Test fun deniesMissingGrant() {
        val audit = Audit()
        val registry = CapabilityRegistry(Verifier(), audit) { 100L }
        registry.register(Handler())
        val result = registry.dispatch(CapabilityRequest(CapabilityId.INSPECT_RUNTIME, "runtime.inspect"), null)
        assertFalse(result.allowed)
        assertFalse(result.actionTaken)
        assertEquals("grant_missing", result.reason)
    }

    @Test fun deniesWrongScopeAndExpiredOrRevokedGrants() {
        val registry = CapabilityRegistry(Verifier(), Audit()) { 100L }
        registry.register(Handler())
        val request = CapabilityRequest(CapabilityId.INSPECT_RUNTIME, "runtime.inspect")
        assertEquals("grant_scope_mismatch", registry.dispatch(request, grant(scope = "other")).reason)
        assertEquals("grant_expired", registry.dispatch(request, grant(expiry = 100L)).reason)
        assertEquals("grant_revoked", registry.dispatch(request, grant(revoked = true)).reason)
    }

    @Test fun deniesUnverifiedGrant() {
        val registry = CapabilityRegistry(Verifier(false), Audit()) { 100L }
        registry.register(Handler())
        val result = registry.dispatch(
            CapabilityRequest(CapabilityId.INSPECT_RUNTIME, "runtime.inspect"), grant()
        )
        assertFalse(result.allowed)
        assertEquals("grant_verification_failed", result.reason)
    }

    @Test fun duplicateHandlerRegistrationFails() {
        val registry = CapabilityRegistry(Verifier(), Audit()) { 100L }
        registry.register(Handler())
        try {
            registry.register(Handler())
            fail("duplicate handler should be rejected")
        } catch (_: IllegalArgumentException) {
            // expected
        }
    }

    @Test fun unregisteredCapabilityCannotExecute() {
        val registry = CapabilityRegistry(Verifier(), Audit()) { 100L }
        val result = registry.dispatch(
            CapabilityRequest(CapabilityId.CREATE_LOCAL_REPORT, "reports.create"),
            grant(id = CapabilityId.CREATE_LOCAL_REPORT, scope = "reports.create")
        )
        assertFalse(result.allowed)
        assertEquals("capability_unavailable", result.reason)
    }
}
