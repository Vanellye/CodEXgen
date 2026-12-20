# Ɣơ/2 cross-platform adapter validation

The canonical byte corpus is `test-vectors/yoro-star-v2.tsv`. Each row contains a name, source bytes as hexadecimal, and the expected canonical encoding. Python, Kotlin/JVM, and JavaScript adapters must consume this exact file; do not maintain platform-specific copies.

## Run

From the repository root:

```bash
python3 language/og/python/yoro_star_codec.py language/og/test-vectors/yoro-star-v2.tsv
node language/og/javascript/test-yoro.mjs
kotlinc language/og/kotlin/YoroStarCodec.kt -include-runtime -d /tmp/yoro-codec.jar
java -jar /tmp/yoro-codec.jar language/og/test-vectors/yoro-star-v2.tsv
```

The vector set covers empty input, zero, one, boundary values, mixed bytes, and ASCII bytes. Each adapter also round-trips all 256 possible one-byte values. The Python unit test additionally checks malformed input. Kotlin/JVM and JavaScript require the same vector file path supplied at runtime.

A successful local run is evidence only for the environment in which it ran. CI should run the three commands on their respective supported runtimes before this branch is considered merge-ready.


## Positive-possibility profile

The shared corpus is language-neutral: language/og/test-vectors/yoro-positive-possibility-v1.tsv.

Run from the repository root:

```bash
node --test language/og/javascript/test-positive-possibility.mjs
python -m unittest language/og/tests/test_positive_possibility.py -v
kotlinc language/og/kotlin/YoroPositivePossibility.kt -include-runtime -d /tmp/yoro-positive.jar
java -jar /tmp/yoro-positive.jar language/og/test-vectors/yoro-positive-possibility-v1.tsv
```

Each adapter validates the same five vectors and performs exhaustive single-byte round trips. The exchange layer is separate from the original Ɣơ/2: encoder and decoder. Do not update or regenerate the legacy vector file as part of these tests.
