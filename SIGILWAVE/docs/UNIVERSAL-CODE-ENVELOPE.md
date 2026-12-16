# Universal Code Envelope v0.1

UTF-8 is the interchange encoding. Preserve exact original bytes: no Unicode normalization, transliteration, spelling correction, case folding, or whitespace rewriting. A token's visible surface, script, language tag, semantic role, and grammar version are separate fields.

Any token may be Latin, non-Latin, mathematical, punctuation, emoji, sigil, or application-defined symbol. There is no privileged fixed A–Z alphabet. Unknown tokens must round-trip unchanged and be marked unknown rather than replaced by visually similar characters.

Parsing, translation, correction, and interpretation are versioned derivatives; they never replace source text. SHA-256 identifies bytes but does not prove authorship or safety. Imported executable code is inert data until separately authorized and sandboxed.
