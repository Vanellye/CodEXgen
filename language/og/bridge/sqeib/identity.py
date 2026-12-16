#!/usr/bin/env python3
"""Endpoint identity + packet signing for SQEIB (Stage 3).

Crypto choice, stated plainly: this environment has no
`cryptography`, `nacl`, or `Crypto` module (checked 2026-12-12),
and Ed25519 is not in the Python standard library. Rather than
invent a primitive or shell out to a system binary with secrets in
temp files, Stage 3 uses **HMAC-SHA256 symmetric authentication**
(stdlib `hmac` + `hashlib`, constant-time compare). That is real,
standard authentication — but it is NOT public-key signatures:

- The verifier must hold the same secret as the signer. Anyone who
  can verify can also forge. There is no non-repudiation and no
  public verifiability (an exported lineage bundle can only be
  signature-checked by a holder of the shared secret).
- What it does close: the Stage 1/2 hole where the correlation
  tag's outcome was a 1-bit guess. Forging a packet now requires
  the endpoint's 256-bit secret, not a coin flip.

Upgrade path (documented, not faked): when `cryptography` is
available, add an `ed25519` alg beside `hmac-sha256` — Identity
gains a private key, Keyring stores public keys, `sig.alg` selects
the verifier, and bundles become publicly verifiable. The packet
format already carries `alg` + `key_id` for exactly this.

Keys are generated locally (`secrets.token_bytes(32)`), stored in
JSON key files with 0600 permissions (load refuses group/other-
readable files), and never committed to GitHub or printed. Only
key_id / fingerprint (truncated SHA-256 of the secret — safe for a
256-bit random secret) ever appear in packets, bundles, or logs.

Rotation: an identity rotates to a fresh secret; the old key_id
stays in peers' keyrings verify-only until explicitly revoked.
Revoked key_ids are rejected even with a valid MAC. Packets signed
before revocation remain in lineage history (never erased) and are
flagged, not rewritten.
"""
from __future__ import annotations

import hashlib
import hmac
import json
import os
import secrets
from dataclasses import dataclass, field
from pathlib import Path

from .quarantine import assert_bridge_not_quarantined

ALG = "hmac-sha256"
_KEY_BYTES = 32
_DOMAIN = "sqeib-sig-v1:"


class IdentityError(Exception):
    """Key file / identity problem — never silently repaired."""


def _canonical(obj) -> str:
    return json.dumps(obj, sort_keys=True, separators=(",", ":"),
                      ensure_ascii=False)


def key_id_for(secret: bytes) -> str:
    return hashlib.sha256(secret).hexdigest()[:16]


def fingerprint_for(secret: bytes) -> str:
    return hashlib.sha256(secret).hexdigest()[:32]


def signing_payload(packet: dict) -> bytes:
    """Canonical bytes the MAC covers: identity + content + bind."""
    body = {
        "id": packet["id"],
        "from": packet["from"],
        "supersedes": packet["supersedes"],
        "payload_og": packet["payload_og"],
        "bind": packet["correlation"]["bind"],
    }
    return (_DOMAIN + _canonical(body)).encode("utf-8")


def mac_for(secret: bytes, packet: dict) -> str:
    return hmac.new(secret, signing_payload(packet),
                    hashlib.sha256).hexdigest()


@dataclass
class Identity:
    """One endpoint's signing identity (symmetric secret, Stage 3)."""

    name: str
    secret: bytes = field(repr=False)

    @property
    def key_id(self) -> str:
        return key_id_for(self.secret)

    @property
    def fingerprint(self) -> str:
        return fingerprint_for(self.secret)

    def public_meta(self) -> dict:
        """Safe to publish: no secret material."""
        return {"name": self.name, "alg": ALG, "key_id": self.key_id,
                "fingerprint": self.fingerprint}

    def sign(self, packet: dict) -> dict:
        assert_bridge_not_quarantined("SQEIB packet signing")
        return {"alg": ALG, "key_id": self.key_id,
                "mac": mac_for(self.secret, packet)}

    def rotate(self) -> "Identity":
        """Fresh secret, same name. Old key_id stays verify-only in
        peers' keyrings until revoked; this object is unchanged."""
        assert_bridge_not_quarantined("SQEIB identity rotation")
        return Identity(self.name, secrets.token_bytes(_KEY_BYTES))

    def save(self, path: str | Path) -> None:
        assert_bridge_not_quarantined("SQEIB identity file creation")
        path = Path(path)
        data = {"format": "sqeib-identity/1", "name": self.name,
                "alg": ALG, "key_id": self.key_id,
                "secret_hex": self.secret.hex()}
        fd = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
        try:
            os.fchmod(fd, 0o600)  # enforce even if file pre-existed
            os.write(fd, (_canonical(data) + "\n").encode("utf-8"))
        finally:
            os.close(fd)

    @classmethod
    def load(cls, path: str | Path) -> "Identity":
        path = Path(path)
        mode = path.stat().st_mode & 0o777
        if mode & 0o077:
            raise IdentityError(
                f"key file {path} is group/other-accessible "
                f"(mode {mode:03o}); refusing to load — chmod 600")
        data = json.loads(path.read_text(encoding="utf-8"))
        if data.get("format") != "sqeib-identity/1" or data.get("alg") != ALG:
            raise IdentityError(f"unrecognised identity file {path}")
        secret = bytes.fromhex(data["secret_hex"])
        ident = cls(data["name"], secret)
        if ident.key_id != data.get("key_id"):
            raise IdentityError(
                f"key file {path}: key_id does not match secret")
        return ident


def generate_identity(name: str) -> Identity:
    assert_bridge_not_quarantined("SQEIB identity generation")
    return Identity(name, secrets.token_bytes(_KEY_BYTES))


class Keyring:
    """Secrets this endpoint can verify with, plus revocations.

    Symmetric reality, labelled: holding a peer's secret here means
    this endpoint could forge that peer's packets. That is the
    HMAC limit Stage 3 accepts and documents; Ed25519 (public keys
    in the keyring) is the upgrade that removes it.
    """

    def __init__(self):
        self._secrets: dict[tuple[str, str], bytes] = {}
        self.revoked: set[str] = set()

    def add_identity(self, identity: Identity) -> None:
        self._secrets[(identity.name, identity.key_id)] = identity.secret

    def add_secret(self, name: str, key_id: str, secret: bytes) -> None:
        if key_id_for(secret) != key_id:
            raise IdentityError("key_id does not match secret")
        self._secrets[(name, key_id)] = secret

    def revoke(self, key_id: str) -> None:
        self.revoked.add(key_id)

    def knows(self, name: str, key_id: str) -> bool:
        return (name, key_id) in self._secrets

    def public_meta(self) -> list[dict]:
        return [{"name": name, "alg": ALG, "key_id": key_id,
                 "fingerprint": fingerprint_for(secret),
                 "revoked": key_id in self.revoked}
                for (name, key_id), secret in sorted(self._secrets.items())]

    def verify(self, packet: dict) -> tuple[bool, str]:
        """Verify packet['sig'] against the keyring. Never raises."""
        sig = packet.get("sig")
        if not isinstance(sig, dict) or set(sig) != {"alg", "key_id", "mac"}:
            return False, "signature-schema-reject: sig field set"
        if not all(isinstance(sig[k], str) for k in sig):
            return False, "signature-schema-reject: sig fields must be strings"
        if sig["alg"] != ALG:
            return False, f"signature-alg-reject: unsupported alg {sig['alg']!r}"
        if sig["key_id"] in self.revoked:
            return False, f"signature-revoked: key {sig['key_id']} revoked"
        secret = self._secrets.get((packet.get("from"), sig["key_id"]))
        if secret is None:
            return False, (
                f"signature-unknown-key: no key {sig['key_id']} "
                f"for {packet.get('from')!r} in keyring")
        expected = mac_for(secret, packet)
        if not hmac.compare_digest(expected, sig["mac"]):
            return False, "signature-mismatch: MAC does not verify"
        return True, "signature-ok"

    # -- keyring file (for the standalone bundle verifier) --------
    def save(self, path: str | Path) -> None:
        assert_bridge_not_quarantined("SQEIB keyring file creation")
        data = {"format": "sqeib-keyring/1",
                "keys": {f"{name}/{key_id}": secret.hex()
                         for (name, key_id), secret
                         in sorted(self._secrets.items())},
                "revoked": sorted(self.revoked)}
        fd = os.open(path, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
        try:
            os.fchmod(fd, 0o600)
            os.write(fd, (_canonical(data) + "\n").encode("utf-8"))
        finally:
            os.close(fd)

    @classmethod
    def load(cls, path: str | Path) -> "Keyring":
        path = Path(path)
        mode = path.stat().st_mode & 0o777
        if mode & 0o077:
            raise IdentityError(
                f"keyring file {path} is group/other-accessible "
                f"(mode {mode:03o}); refusing to load — chmod 600")
        data = json.loads(path.read_text(encoding="utf-8"))
        if data.get("format") != "sqeib-keyring/1":
            raise IdentityError(f"unrecognised keyring file {path}")
        ring = cls()
        for label, secret_hex in data["keys"].items():
            name, key_id = label.rsplit("/", 1)
            ring.add_secret(name, key_id, bytes.fromhex(secret_hex))
        ring.revoked = set(data.get("revoked", []))
        return ring
