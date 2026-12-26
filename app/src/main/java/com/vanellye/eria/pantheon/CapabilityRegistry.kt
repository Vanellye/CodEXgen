package com.vanellye.eria.pantheon

/**
 * A deliberately narrow dynamic-dispatch boundary.
 *
 * Only handlers registered by trusted application code can execute. Requests
 * cannot supply code, shell text, class names, reflection targets, or URLs.
 * This registry is not an Android root broker and grants no OS privileges.
 */
enum class CapabilityId {
    INSPECT_RUNTIME,
    READ_SCOPED_METADATA,
    CREATE_LOCAL_REPORT
}

data class CapabilityRequest(
    val capabilityId: CapabilityId,
    val scope: String,
    val parameters: Map<String, String> = emptyMap()
)

data class CapabilityGrant(
    val capabilityId: CapabilityId,
    val scope: String,
    val approvalReference: String,
    val expiresAtEpochSeconds: Long,
    val humanApproved: Boolean,
    val revoked: Boolean = false
)

data class CapabilityResult(
    val allowed: Boolean,
    val reason: String,
    val output: Map<String, String> = emptyMap(),
    val actionTaken: Boolean = false
)

interface CapabilityGrantVerifier {
    /** Must verify an authentic grant and its current revocation state. */
    fun verify(grant: CapabilityGrant): Boolean
}

interface CapabilityHandler {
    val capabilityId: CapabilityId
    fun execute(request: CapabilityRequest): Map<String, String>
}

interface CapabilityAuditSink {
    /** Implementations should append a non-secret decision record. */
    fun record(capabilityId: CapabilityId, scope: String, allowed: Boolean, reason: String)
}

class CapabilityRegistry(
    private val verifier: CapabilityGrantVerifier,
    private val audit: CapabilityAuditSink,
    private val nowEpochSeconds: () -> Long
) {
    private val handlers = mutableMapOf<CapabilityId, CapabilityHandler>()

    @Synchronized
    fun register(handler: CapabilityHandler) {
        require(!handlers.containsKey(handler.capabilityId)) {
            "Capability handler already registered: ${handler.capabilityId}"
        }
        handlers[handler.capabilityId] = handler
    }

    fun dispatch(request: CapabilityRequest, grant: CapabilityGrant?): CapabilityResult {
        fun deny(reason: String): CapabilityResult {
            audit.record(request.capabilityId, request.scope, false, reason)
            return CapabilityResult(false, reason)
        }

        if (request.scope.isBlank()) return deny("scope_missing")
        val handler = handlers[request.capabilityId] ?: return deny("capability_unavailable")
        if (grant == null) return deny("grant_missing")
        if (!grant.humanApproved) return deny("human_approval_missing")
        if (grant.revoked) return deny("grant_revoked")
        if (grant.capabilityId != request.capabilityId || grant.scope != request.scope) {
            return deny("grant_scope_mismatch")
        }
        if (grant.approvalReference.isBlank()) return deny("approval_reference_missing")
        if (grant.expiresAtEpochSeconds <= nowEpochSeconds()) return deny("grant_expired")

        val verified = try {
            verifier.verify(grant)
        } catch (_: Exception) {
            false
        }
        if (!verified) return deny("grant_verification_failed")

        return try {
            val output = handler.execute(request)
            audit.record(request.capabilityId, request.scope, true, "handler_completed")
            CapabilityResult(true, "handler_completed", output, actionTaken = true)
        } catch (_: Exception) {
            audit.record(request.capabilityId, request.scope, false, "handler_failed")
            CapabilityResult(false, "handler_failed")
        }
    }
}
