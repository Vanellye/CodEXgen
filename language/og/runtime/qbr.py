"""Provider contracts for the Ɣơ QBR/0.1 research profile.

No hardware, quantum device, cryptographic primitive, or network access is
implemented here. Concrete providers must be independently validated.
"""
from __future__ import annotations

from dataclasses import dataclass
from typing import Protocol, runtime_checkable


PROFILE = "yoro-quantum-root/0.1"
MAX_ENTROPY_BYTES = 4096
MIN_CHALLENGE_BYTES = 32


class QBRError(ValueError):
    """Invalid or insufficient QBR provider evidence."""


@dataclass(frozen=True)
class AttestationStatement:
    """Opaque signed hardware-attestation evidence returned by a provider."""
    provider_id: str
    hardware_backed: bool
    challenge: bytes
    statement: bytes
    format: str

    def __post_init__(self) -> None:
        if not isinstance(self.provider_id, str) or not isinstance(self.format, str):
            raise QBRError("attestation provider and format must be strings")
        if not self.provider_id.strip() or not self.format.strip():
            raise QBRError("attestation provider and format must be identified")
        if not isinstance(self.hardware_backed, bool):
            raise QBRError("hardware_backed must be a boolean")
        if not isinstance(self.challenge, bytes) or len(self.challenge) < MIN_CHALLENGE_BYTES:
            raise QBRError("attestation challenge must contain at least 32 bytes")
        if not isinstance(self.statement, bytes) or not self.statement:
            raise QBRError("attestation statement cannot be empty")


@dataclass(frozen=True)
class AttestationPolicy:
    """Verifier expectations; hardware binding is explicit, never implied."""
    accepted_providers: frozenset[str]
    require_hardware_backed: bool = True
    accepted_formats: frozenset[str] = frozenset()

    def __post_init__(self) -> None:
        if not isinstance(self.accepted_providers, frozenset) or any(
            not isinstance(item, str) or not item.strip()
            for item in self.accepted_providers
        ):
            raise QBRError("accepted_providers must be a frozenset of non-empty strings")
        if not isinstance(self.accepted_formats, frozenset) or any(
            not isinstance(item, str) or not item.strip()
            for item in self.accepted_formats
        ):
            raise QBRError("accepted_formats must be a frozenset of non-empty strings")
        if not isinstance(self.require_hardware_backed, bool):
            raise QBRError("require_hardware_backed must be a boolean")
        if not self.accepted_providers:
            raise QBRError("at least one trusted provider must be configured")


@runtime_checkable
class HardwareIdentityProvider(Protocol):
    """Adapter boundary for a real hardware identity/attestation provider."""

    provider_id: str

    def create_challenge(self) -> bytes:
        """Return a fresh unpredictable verifier challenge."""
        ...

    def attest(self, challenge: bytes) -> AttestationStatement:
        """Return hardware evidence bound to the supplied challenge."""
        ...

    def verify(
        self,
        evidence: AttestationStatement,
        policy: AttestationPolicy,
    ) -> bool:
        """Verify evidence against independently provisioned trust anchors."""
        ...


def obtain_verified_attestation(
    provider: HardwareIdentityProvider,
    policy: AttestationPolicy,
) -> AttestationStatement:
    """Obtain and validate evidence; reject software-only or stale responses."""
    if not isinstance(policy, AttestationPolicy):
        raise QBRError("an explicit attestation policy is required")
    if not isinstance(getattr(provider, "provider_id", None), str) or not provider.provider_id.strip():
        raise QBRError("provider identity must be a non-empty string")
    challenge = provider.create_challenge()
    if not isinstance(challenge, bytes) or len(challenge) < MIN_CHALLENGE_BYTES:
        raise QBRError("provider returned an invalid challenge")
    evidence = provider.attest(challenge)
    if not isinstance(evidence, AttestationStatement):
        raise QBRError("provider returned an unsupported evidence type")
    if evidence.provider_id != provider.provider_id or evidence.challenge != challenge:
        raise QBRError("attestation identity or challenge mismatch")
    if evidence.provider_id not in policy.accepted_providers:
        raise QBRError("attestation provider is not trusted by policy")
    if policy.require_hardware_backed and not evidence.hardware_backed:
        raise QBRError("hardware-backed identity is required")
    if policy.accepted_formats and evidence.format not in policy.accepted_formats:
        raise QBRError("attestation format is not accepted")
    if provider.verify(evidence, policy) is not True:
        raise QBRError("attestation verification failed")
    return evidence


@dataclass(frozen=True)
class EntropySample:
    """Entropy bytes with explicit provenance and health state."""
    data: bytes
    source_id: str
    physical_source: bool
    health_status: str

    def __post_init__(self) -> None:
        if not isinstance(self.data, bytes):
            raise QBRError("entropy data must be bytes")
        if not isinstance(self.source_id, str) or not self.source_id.strip():
            raise QBRError("entropy source must be identified")
        if not isinstance(self.physical_source, bool):
            raise QBRError("physical_source must be a boolean")
        if not isinstance(self.health_status, str) or self.health_status not in {"healthy", "failed", "unknown"}:
            raise QBRError("unsupported entropy health status")


@runtime_checkable
class QuantumEntropyProvider(Protocol):
    """Adapter boundary for a validated physical quantum entropy source."""

    source_id: str

    def get_entropy(self, length: int) -> EntropySample:
        """Return exactly length bytes plus source and health metadata."""
        ...


def obtain_entropy(
    provider: QuantumEntropyProvider,
    length: int,
    *,
    require_physical: bool = True,
) -> EntropySample:
    """Validate provider output; deterministic test sources cannot pass as physical."""
    if not isinstance(getattr(provider, "source_id", None), str) or not provider.source_id.strip():
        raise QBRError("entropy provider identity must be a non-empty string")
    if isinstance(length, bool) or not isinstance(length, int):
        raise TypeError("length must be an integer")
    if length < 1 or length > MAX_ENTROPY_BYTES:
        raise QBRError("entropy request is outside the permitted size")
    sample = provider.get_entropy(length)
    if not isinstance(sample, EntropySample):
        raise QBRError("provider returned an unsupported entropy sample")
    if sample.source_id != provider.source_id:
        raise QBRError("entropy source identity mismatch")
    if len(sample.data) != length:
        raise QBRError("entropy provider returned the wrong number of bytes")
    if sample.health_status != "healthy":
        raise QBRError("entropy source health is not healthy")
    if require_physical and not sample.physical_source:
        raise QBRError("physical entropy source required; test source rejected")
    return sample
