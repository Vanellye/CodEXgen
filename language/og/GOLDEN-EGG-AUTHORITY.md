# .og Authority and Golden Egg Lineage

Status: authority model defined; historical Ɣơ/1 source and golden fixtures not recovered.

## 1. What .og means
The .og extension identifies an OLPIRT/OG source artifact or package. The extension alone does not define a byte codec, alphabet, grammar version, or authority level. Each artifact must declare its own profile and provenance.

The following are separate identifiers and must not be conflated:
- OG/0 — verified base-5 syllable envelope: four base-5 digits per byte using ba be bi bo bu. Its known fixtures and adapter are preserved.
- Ɣơ/2 — verified star/bit-glyph codec: eight ☆ / k symbols per byte, dot-separated byte groups, with the Ɣơ/2: prefix. Its known fixtures and adapters are preserved.
- yoro-star-exchange/1 — a later exchange-view profile described in a PANTHEON workbench README. It is not evidence of the historical Ɣơ/1 codec.
- Ɣơ/1 — unresolved. No authoritative original source plus golden fixture set has yet been authenticated.

A .og file can be a grammar, mapping, policy, history record, adapter declaration, or test fixture. It must not silently inherit OG/0 or Ɣơ/2 semantics from its extension.

## 2. The Golden Egg
The Golden Egg is an immutable genesis manifest, not a replacement for the original source bytes.
It records the original source URI/repository, commit and exact path; source content digest and byte length; verifiable author/date/provenance; explicitly declared grammar/profile identifier and version; golden fixture paths, digests, expected bytes, and test provenance; unresolved fields as unknown; and child-version references with exact transformation manifests.
The original source and fixtures remain preserved byte-for-byte. The Egg points to them and seals their identity; it does not overwrite, rewrite, normalize, or reinterpret them.

## 3. Constant evolution without erasure
Evolution occurs only through immutable successor versions: Egg(root) -> Variant(n) -> Variant(n+1).
Each successor has a parent digest, its own version identifier, a change description, an inverse operation where reversible, and compatibility results. The root never changes.
Candidate operations such as flip, rotate, fold, unfold, and permutation are transformations over typed byte/symbol sequences, not claims about physical dimensions. Each operation must specify input/output profile and version, exact domain and parameters, deterministic forward transform, inverse or explicit lossy declaration, exact round-trip vectors (including empty input, zero bytes, leading zeros, all byte values, malformed input, and boundary lengths), and preservation of source digest, offsets, and payload length where required.
A transform is reversible only when its inverse returns the exact original bytes for every accepted input. A new variant never silently replaces an existing profile.

## 4. Ɣơ/1 recovery decision
Ɣơ/1 remains parked until all of the following are found and independently verified:
1. The original source file or repository revision explicitly identifying Ɣơ/1.
2. The original encoder and decoder, or an unambiguous complete algorithm specification.
3. Historical golden fixtures with expected encoded strings and decoded bytes.
4. Provenance tying those files to the original release/history.
5. Independent cross-implementation round-trip results.
A later exchange profile, a filename containing Gamma, a binary sample, or a newly invented mapping does not satisfy this gate.

## 5. Search inventory and evidence classification
Historical CodEXgen commit 13ee45d58449041e85e84535533850480efff6cb contains two archive leads:
- ERIA-OG-Adapters-Ashhsa-Kit.zip — blob b99ae1275a05b84f7efd8e41cfe53549b029aefe, 27,922 bytes.
- ERIA-Genesis-Language-Polyglot-SQLite-Sandbox.zip — blob 8409cc1ae3bc5ab56b4b0f29359ab8d4ef5528ab, 13,074 bytes.
The adapter archive ZIP directory lists OG-PACKAGE-SPEC.md, source-target.og, generation-policy.og, history/transformations.og, adapter declarations, Kotlin runtime files, and the existing Ɣơ/2 vector file. The compressed text payloads have not yet been extracted and audited; these filenames do not prove Ɣơ/1 authority.

Historical commit 4412dc714bf35296a9e751e2b8c30e0cd6cadede contains:
- GAMMA-Language-Genesis.zip — blob cbe3249f055f25401e0dc2a1a33013f33374d224, 6,915 bytes. Its archive directory lists a grammar, syntax, architecture, foundation, examples, and checker, but no obvious byte-vector fixture.
- gamma-versioned-protocol.zip — blob 4ab41a29419bee650d1209ff4c81499ef6b2e394, 3,163 bytes. Its directory lists forward/reverse binary and GYA samples plus a manifest. The contents have not been shown to identify Ɣơ/1.
- gamma-versioned-protocol-v2.zip — blob d5f02c575f34527f22074b0fc3dd4415b14a5e82, 12,260 bytes. Its directory lists V2 decoder implementations, dictionaries, and samples; it is not Ɣơ/1 evidence without a verified lineage link.
- 1.111111-binary-possibilities.zip — blob 9ecfb282607597d94f8be0a4866ca6d3cc34c369, 3,290 bytes. Its directory lists numeric binary samples and a manifest; no Ɣơ/1 identity is established.

The PANTHEON workbench snapshot at commit 1185dc391b0a622c2d4bd0b42e9acfde35ee43f2 describes og-base5-syllables/0.1, og-nibble-pairs/0.2, yoro-star-exchange/1, and pantheon-positive-possibility/1, and separately preserves Ɣơ/2. This is evidence of later experimental profiles, not proof of the original Ɣơ/1 mapping. Its validation report describes a local workbench and does not authenticate missing historical fixtures.

## 6. Authority rule
Until Ɣơ/1 recovery passes the gate above, OG/0 and Ɣơ/2 remain independent preserved profiles; no candidate mapping is promoted to Ɣơ/1; no historical source is replaced by a generated artifact; new reversible variants may be designed as separate future profiles, but implementation and promotion wait for authority review and Genesis38 gate-C approval where they integrate with particle/runtime work.

## 7. Verified draft specification discovered in branch history

An earlier branch, feature/og-glyphic-language-spec, contains the following source files:
- docs/OG-LANGUAGE-SPEC.md (blob fb86873fb98c83f63da2b5de9f19b0c8285262e7): draft specification, explicitly marked DRAFT and describing Ɣơ as a working name Gamma-O with .og as its proposed source extension.
- language/og/ENCODING.md (blob 797b0bd8e73203902319ef3e87417a62a532871e): specifies og-base5-syllables/0.1 and OG/0.
- language/og/fixtures/byte-vectors.json (blob 8783605409ce607fc464a998c8dfb04fbc3d2d12): five OG/0 byte vectors, including empty input, zero, leading zeroes, and boundary bytes.
- language/og/GRAMMAR.md (blob 943c724602297e9642858cfc2ba663ca5ac33638): draft envelope grammar with OG/0 header.

The OG/0 codec tests explicitly reject an OG/1 header as unsupported. This establishes the draft authority boundary for the current package; it does not establish or recover a historical Ɣơ/1 profile. The specification is subordinate to the repository governance documents and is not a final language-wide authority declaration.

## 8. GY-v1 archive extraction result

The GY archive was extracted and its README, decoder, manifest, and both binary/armored samples were inspected. The decoder validates the GY signature and truncated SHA-256 integrity field, then reconstructs exact decimal values from signed coefficients and scales. The two samples demonstrate forward and reverse directions for 1.111111. The README itself says the digest is not a digital signature and the sample provenance is descriptive text, not authenticated identity. This archive is therefore a real historical protocol candidate worth retaining in the Golden Egg inventory, but it does not by itself establish that GY-v1 is Ɣơ/1. The original Ɣơ/1 source/fixtures gate remains open until a provenance link explicitly joins the language and protocol artifacts.


## 9. Complete ERIA OG adapter archive extraction and provenance review

Archive: `ERIA-OG-Adapters-Ashhsa-Kit.zip`  
Repository: `Vanellye/CodEXgen`  
Commit: `13ee45d58449041e85e84535533850480efff6cb`  
Path: repository root  
Git blob SHA: `b99ae1275a05b84f7efd8e41cfe53549b029aefe`  
Stored archive size: 27,922 bytes

The ZIP central directory was parsed and all 26 non-directory entries were extracted for inspection. The inventory includes:
- Package README and `OG-PACKAGE-SPEC.md`.
- Package JSON schema, generation policy, source/target policy, canonical IR contract, dependency manifest, and adapter/module templates.
- Kotlin, C++, Java, JavaScript, and Bash adapter descriptors.
- Shared adapter fixtures and the `yoro-star-v2.tsv` fixture file.
- Kotlin/JVM runtime sources, CLI, and runtime tests.
- Transformation history, Python-retirement migration plan, shell test runner, GitHub Actions workflow, and `.Ashhsa/hashes.hashes`.

### Findings that affect authority

1. The package's `ERIA-OG/1` identifier is the **package/descriptor format**, not proof of a Ɣơ/1 byte codec. The package README and package specification explicitly describe the package as a declarative adapter system.
2. The only byte codec implemented in the inspected Kotlin runtime is Ɣơ/2 (`Ɣơ/2:`, ☆/k glyphs). Its seven shared vectors cover empty input, zero, one, leading zeroes, high bit, max byte, and mixed bytes.
3. Adapter descriptors are marked `LEXICAL_ONLY`; source-to-target mappings permit identity preservation and explicitly block cross-language generation pending semantic backends and equivalence fixtures.
4. The shared adapter fixtures include a Ɣơ/2 round-trip vector, but no historical Ɣơ/1 golden fixture set.
5. The transformation history references `legacy-yoro-adapter-profiles` only as a source label with `repository-tree-inspection` evidence. It does not identify an original Ɣơ/1 source file, commit, encoder, decoder, or fixture lineage.
6. The archive contains an `.Ashhsa/hashes.hashes` SHA-256 manifest. Its presence is recorded; independent recomputation of every listed file digest and package digest remains a separate verification task.
7. The included Kotlin test source asserts adapter validation, exact lexical reconstruction, blocked cross-language mappings, seven Ɣơ/2 vectors, exhaustive one-byte Ɣơ/2 round trips, leading-zero preservation, and deterministic hash-manifest generation. These test sources were inspected but were not executed from the extracted archive in this review.

### Provenance conclusion

The archive's Git blob identity and containing commit are verified repository provenance for this ZIP artifact. Its internal claims do not establish historical Ɣơ/1 authority. In particular, `ERIA-OG/1` must not be renamed or reinterpreted as Ɣơ/1. The archive is a later adapter/package implementation that preserves and tests Ɣơ/2 while referring generally to legacy adapter profiles. Ɣơ/1 remains unresolved and parked pending an independently authenticated origin and original golden fixtures.


## 10. GY-v1 adjacency and resemblance hypothesis — non-authoritative

A new repository-history observation strengthens the reason to retain GY-v1 as a lineage candidate, without authenticating it as Ɣơ/1:

- The adapter archive commit `13ee45d58449041e85e84535533850480efff6cb` was authored by Vanellye at `2026-11-20T21:36:38Z`.
- The GY-v1 / Gamma archive commit `4412dc714bf35296a9e751e2b8c30e0cd6cadede` was authored by the same repository identity at `2026-11-20T21:41:53Z`.
- The GY-v1 commit is a direct child of the adapter archive commit, and both Git commits report verified signatures.

This establishes a verified chronological and commit-parent relationship between the two archive submissions. It does **not** establish that GY-v1 implements Ɣơ/1: the GY archive has a decimal-record format (GY signature, direction, scale/coefficient, provenance and truncated digest), while the adapter archive implements Ɣơ/2 and labels its package format ERIA-OG/1. Neither archive explicitly declares that GY-v1 is the Ɣơ/1 byte/glyph codec, and no matching historical Ɣơ/1 golden vectors have been authenticated.

Resemblance may therefore be used only to create a **lineage hypothesis**:
- shared repository history and direct commit adjacency: verified;
- related Gamma/Ɣ naming and version-1 labels: observed but weak;
- shared algorithm, byte mapping, or parent/child codec relationship: not established;
- historical Ɣơ/1 source and fixtures: still missing.

The hypothesis must remain non-authoritative. Do not rename GY-v1 to Ɣơ/1, reinterpret its decimal samples as byte fixtures, or create a compatibility suite from resemblance alone. To upgrade the hypothesis, locate an explicit source reference, release note, author-authenticated mapping, or original fixture that bridges the two formats; then independently reproduce exact bytes and round trips. The Golden Egg root remains unchanged in authority status.
