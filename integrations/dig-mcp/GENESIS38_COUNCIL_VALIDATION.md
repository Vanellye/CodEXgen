# DIG ↔ Genesis38 council validation

This branch extends the existing DIG Termux verification runner to validate the Genesis38 38-agent council when the Genesis38 source checkout is present.

## Expected checkout
Run DIG from the root of the `olpirt-stride-next` working tree. The runner's default root remains `$HOME/olpirt-stride-next`.

## New validation gate
- Confirms the Genesis38 registry contains 38 unique creature IDs.
- Syntax-checks the main app and 38-agent council modules.
- Runs `android-app/tools/test-agent-council.mjs`.
- Requires Node.js 20+ for the built-in test runner and modern syntax.
- Skips the Genesis38 gate if the source tree is not present, preserving use of DIG for the CANIS-only checkout.

## Safety and execution boundary
This adds source validation only. DIG does not start agent conversations, execute model prompts, access quantum hardware, or submit billable jobs. Quantum hardware remains brokered through Genesis38's existing explicit approval UI.
