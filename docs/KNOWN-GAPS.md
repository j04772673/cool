# Known gaps (Phase 3 final)

- Not compiled in this environment. Phase 1 was phone-tested; Phase 2/3 are larger and may need small CI fixes on first build.
- Hazard / play-area polygons are manual. There is still no automatic land-use data.
- Mission stops are random points constrained by area + hazards — not snapped to doors or roads.
- No turn-by-turn routing; dashed lines are straight.
- GPS spoofing is not detected.
- Coins buy garage items; there is no multiplayer or cloud sync.
- Past trips show stats only (no full route replay map).
- Units are MPH / miles only.
- Map tiles need internet. OpenFreeMap and Esri have no SLA in this project.
- Debug APKs from GitHub are signed with a fresh key each run — uninstall before updating.
