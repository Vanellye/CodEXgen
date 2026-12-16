# Universal Pet Presence — ERIA integration

## Scope
ERIA is the canonical identity and local companion runtime for DIG.tool. This integration introduces a registered-pet profile model and an explicitly user-started Android floating companion overlay.

## Shared identity contract
Each pet has a stable `id`, display `name`, `species`, `personality`, and `firstDream`. Yaro is seeded as `YARO-∞-001`. Additional pets can be registered through `PetRegistry.register`.

## Android overlay behavior
- Floating companion is opt-in and requires the user to grant Android's `SYSTEM_ALERT_WINDOW` permission.
- The overlay is draggable, displays the active pet, expands to show its dream, and has a close control.
- A foreground notification remains visible while the overlay service runs.
- The overlay can be stopped by the user at any time.
- No automatic launch, hidden monitoring, accessibility scraping, or interaction with other apps' private data is performed.

## Cross-application contract
Participating apps should consume the same identity fields and render their own embedded or floating presentation. Cross-app synchronization is not enabled by this local registry; it requires an authenticated, permission-scoped transport and per-destination consent.

## Time model
Past events are immutable attributed records; present activity is timestamped; future dreams are intentions or plans and must never be presented as completed achievements.

## Safety and privacy
Pet identities are fictional digital companion profiles, not claims of literal consciousness or souls. No personal data is stored in the pet profile. External apps receive only the pet fields the user explicitly chooses to share.
