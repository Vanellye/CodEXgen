# Lotus GOD + Transient Magic Code

## LMC1 many-to-one / one-to-many

The Lotus Magic Code envelope uses the `LMC1` prefix and contains the established hexadecimal payload plus CRC32 checksum. The payload stores an ordered list of expression atoms. Each atom retains its unique ID, kind, exact UTF-8 text, and optional source reference and translation.

The encoder/decoder preserves:
- atom order and duplicate atoms;
- exact Unicode text and embedded line breaks;
- scripture source references and translation labels;
- the established CRC32 checksum verified before expansion.

The CRC32 checksum detects accidental corruption; it is not encryption or authentication. LMC1 is not a secret or tamper-proof against a deliberate attacker. Do not treat an LMC1 string as secret or tamper-proof against a deliberate attacker.

## GOD / LOGOS data layer

The local Lotus scripture collection uses the King James Version (KJV), which is public domain in the United States. Each passage is an atom of kind `scripture` and carries its book/chapter/verse reference and `KJV` translation label. Scripture text is kept distinct from app-authored commentary. No network fetch or generated paraphrase is used by the initial feature.

## Transient data

The in-memory transient vault stores generated LMC1 values only for the active app process. The UI creates a five-minute entry by default. Entries expire automatically when read after their deadline, and users can clear the whole session. The vault does not persist expression text or codes to disk. Process termination clears the volatile vault.

The code envelope includes its creation timestamp and transient TTL as metadata; decoding validates integrity and reports the metadata. The envelope itself remains copyable/shareable and is not automatically invalidated when the local five-minute vault expires.

## UI

Lotus home exposes **Lotus • GOD & Magic Code**. The studio supports:
1. Add expression (keeps the complete text, including line breaks, as one atom).
2. Add God's Word (select a KJV verse and append it with reference and translation).
3. Many → One (encode ordered atoms as one LMC1 string).
4. One → Many (verify SHA-256, then expand ordered atoms).
5. Copy / share the code.
6. Clear transient session.

## Package

- Application ID: `com.vanellye.lotus`
- Version: `1.1.0`
- Version code: `2`
- Build variant: `lotusDebug`

This feature is isolated to the Lotus standalone branch. It does not merge into the ORCHID edition or main branch.
