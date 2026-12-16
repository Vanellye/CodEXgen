# Termux Ɣơ integration verification

Run from the CodEXgen repository root on Termux:

```sh
bash tools/termux/verify-gho-integration.sh
```

Set a strict run to fail if an optional runtime or suite is missing:

```sh
GHO_STRICT=1 bash tools/termux/verify-gho-integration.sh
```

If the repository is not the current directory:

```sh
GHO_REPO_ROOT="$HOME/path/to/CodEXgen" bash "$HOME/path/to/CodEXgen/tools/termux/verify-gho-integration.sh"
```

The script is read-only. It validates the integration manifest and runs the available existing JavaScript, Python, Kotlin, and C contract suites. It reports missing runtimes as skipped unless strict mode is enabled.

It does not install dependencies, alter shell profiles, modify source files, connect to gateways, or publish artifacts. A PASS means only that the listed local tests ran successfully in that Termux environment. It does not establish that other Termux projects or integrations are already migrated.
