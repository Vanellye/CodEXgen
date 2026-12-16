# ERIA expression engine generations

## Status language

- **Previously designed** means the concept is present in prior ERIA design work. It does not mean every operation is implemented in this APK.
- **Design proposal** means a new architecture proposed for implementation. The catalog and reader expose the concept, not a claim of a completed runtime engine.

## Foundation generation

### INTER-CROSS
Semantic operation sequence: CROSS, EXCHANGE, INTERPRET, RECONCILE, PROPAGATE, RETURN. Every output should distinguish Known, Inferred, and Predicted knowledge states and retain provenance, uncertainty, privacy boundaries, and authorization.

### Ɣơ Parserless Expression Engine
A parserless expression system built around a semantic registry, expression composer, transient memory, and keyboard API. Registry data is data, not executable code. Private expression data remains local unless explicitly exported.

### ORCHID Dimensional Expression Engine
A canonical symbol and word-expression registry. Alternate or dimensional glyph projections are representations of canonical identities, not replacements for those identities. Original 2D identity remains recoverable.

## Next generation proposals

### LOGOS Scripture Engine
A scripture-aware retrieval and study layer. It resolves exact references, preserves translation labels, separates quotation from commentary, and prevents generated interpretations from being presented as canonical scripture. A quotation is accepted only with a known source reference and translation.

### SCROLLSHIP Archive Engine
A source-linked library for scripture scrolls, reading collections, annotations, and reading paths. The original source layer is immutable. Annotations and revisions are appended as separate, versioned records with authorship and provenance.

### PALIMPSEST Layer Engine
A comparison layer for translations, editions, and revisions. It presents source layers side by side and never silently substitutes one text for another.

### CANTICLE Multimodal Expression Engine
A representation layer that can produce glyph, visual, spoken, musical, MIDI, or WAV outputs from user-authorized text. Original text remains recoverable, and generated media is labeled as an interpretation. Music generation must not imitate protected compositions without authorization.

### LEXICON Language Bridge
A language layer for morphology, transliteration, pronunciation, and semantic relationships. It preserves original script and spelling and distinguishes transliteration from translation.

### CHRONOGRAPH Context Engine
A temporal layer for versioned expressions and interpretations. It records timestamps, edition context, and lineage without rewriting historical records.

## Scripture and Scrollship source policy

The initial in-app sample uses the King James Version (KJV) and attributes each quotation by book, chapter, verse, and translation. KJV text is used as a public-domain US baseline. The app-authored reflection prompt is always visibly labeled as a reflection, not scripture.

Future translation additions must record the translation name, source or licensing basis, reference, and exact text. If the source or translation is unknown, do not invent a quotation or citation.

## Scrollship record invariants

1. Never overwrite canonical scripture text with generated paraphrase.
2. Keep book, chapter, verse, and translation attached to every quotation.
3. Separate scripture text from commentary, interpretation, and user annotations.
4. Represent edits as new versions or overlays with provenance; preserve earlier records.
5. Do not fabricate a citation when a source reference is unknown.

## Current implementation boundary

Version 1.4.0 adds an offline Scripture / Scrollship reader, a small attributed KJV sample collection, a curated Scrollship shelf, and an engine catalog. The next-generation engine entries are architectural proposals, not yet executable semantic runtimes. The APK does not fetch scripture from the network and does not silently modify scripture text.
