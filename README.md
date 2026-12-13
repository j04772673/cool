# REALWORLD — Phase 3 (final)

Real-world GPS courier game for Android. Walk, ride, or drive to complete delivery missions, mark hazards, unlock abilities, and level up.

## What's new in Phase 3

- **Compact map HUD** — speed is a small top-left pill (expand for avg/max). Bottom bar stays slim so landscape no longer covers the map.
- **Working Garage** — spend coins on abilities, permanent upgrades, boosts, and cosmetic titles.
- **Progression** — XP, levels 1–50, ranks (Rookie → Legend of the Road). Missions get longer and pay more as you level.
- **Hazard zones** — mark ponds, swamps, rocks, buildings on the map. Mission generation avoids them (especially with Pathfinder).
- **Satellite map** — toggle street / Esri World Imagery so you can see water and structures while marking.
- **Sandbox mode** — drop your own waypoints on the map and run that route for rewards.
- **Surprise abilities** — Eagle Eye, Iron Legs, Night Owl, Second Wind, Pathfinder, Lucky Crate, Ghost Trail, Turbo Mark.
- **Profile** — trips, reward log, play areas, hazards.

## Get an APK

No Android SDK needed locally. Push this folder to a GitHub repo on branch `main`.

GitHub Actions builds `app-debug.apk`:

1. Actions tab → latest run → Artifacts → **REALWORLD-debug-apk**
2. Install on your phone (allow “install unknown apps”)
3. Debug builds are re-signed each run — uninstall any older install first (this clears local data)

## Or build in Android Studio

Open the folder, let Gradle sync, press Run. Needs JDK 17.

## Quick play

1. Open app → Garage → pick a vehicle.
2. Map → allow location → **Start**.
3. Missions → **Generate near me** → Accept one → Check in at each stop.
4. Mark hazards with the warning button (use satellite view to see ponds/buildings).
5. Spend coins in Garage on abilities.

## Map notes

- Street tiles: OpenFreeMap (free, no key).
- Satellite: Esri World Imagery raster tiles (free, no key, needs internet).
- Offline tiles are not included.

## Safety

Travel only where you are allowed. The app never encourages trespassing, speeding, or unsafe riding. Hazard markers are a personal planning tool — they do not replace judgment.
