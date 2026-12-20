# YARO

YARO/1 is the candidate native language baseline. Start with:

```bash
cd language/yaro
cargo test
cargo run -- examples/yaro-seed.yaro
cargo run -- examples/crossbreeds.yaro
```

The current Rust program is a bootstrap compiler/validator, not a production VM. It parses declarative .yaro files and emits a deterministic manifest. It never evaluates host commands.
