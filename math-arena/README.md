# Math Arena
Standalone Android physics battle prototype. Arena 01: Gojo vs Heatblast.

Open this directory in Android Studio, or run from repository root:
`./gradlew -p math-arena :app:assembleDebug`

APK output: `math-arena/app/build/outputs/apk/debug/app-debug.apk`

- Circular arena; each wall collision grants +1 energy (maximum 15).
- Gojo: Infinity (8), Blue (10), Red (6).
- Heatblast: Fireball (5), Ember Aura (10), Shockwave (8).
- Both fighters start at 40 HP and use autonomous tactical AI.
- Pause, rematch and help controls.
- Native Canvas rendering; no network access or external runtime dependencies.
