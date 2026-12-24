# Kaktus RunView 0.3.0 — Minecraft Java 26.3 (Fabric)

Client-side prototype that separates horizontal camera yaw from player body yaw and maps keyboard movement relative to the view. The model turns toward movement while the camera can continue looking independently.

## Features in this source revision

- Independent horizontal camera yaw in first person and rear third person.
- Movement is converted from camera-relative input to the world direction, then represented relative to the body when the body-turn mode is active.
- Idle behavior: when no movement keys are held, body/head yaw follow the camera in both supported perspectives.
- Sprinting always turns the body toward the movement direction, even when walking-turn is disabled.
- Separate walking-turn options for first and third person.
- A master option can disable RunView in third person while leaving first-person behavior enabled.
- While the player is actually fall-flying with elytra, RunView yields control to vanilla; on landing it resumes.
- First-person hand bob uses interpolated body yaw for the vanilla render-state yaw-bob calculation. This changes only the temporary hand render state; camera yaw and world look direction remain unchanged.
- Three persistent Boolean options are exposed on a dedicated RunView page in Sodium's Video Settings screen. All default to ON.

## Sodium settings

Sodium is optional at runtime. The project compiles against the Sodium 0.9.4 API/mod artifact for Minecraft 26.3 but does not bundle Sodium. With Sodium installed, the RunView page contains:

1. **Enable RunView in third person** — default ON. OFF means the mod only operates in first person.
2. **Turn body while walking (first person)** — default ON. OFF keeps the body yaw during regular walking, but sprinting still turns the body.
3. **Turn body while walking (third person)** — default ON. Same behavior, for third person.

The Boolean controls are Sodium's own checkbox controls. Settings are persisted to `config/runview.properties`.

Without Sodium, the mod still loads and uses the saved/default values, but this revision does not provide a fallback in-game configuration screen.

## Build

- Minecraft: `26.3`
- Fabric Loader: `0.20.1` or newer
- Java: `25` or newer
- Gradle: `9.9.4` or newer

Run `gradle --no-daemon clean build`. The installable runtime JAR is in `build/libs/`; do not install the `*-sources.jar`.

For cloud build, upload the project to GitHub with `.github/workflows/build.yml` at the repository root. GitHub Actions installs JDK 25 and Gradle 9.9.4, runs the build, and uploads the runtime JAR as an artifact.

## Testing status and caveats

This is an experimental source update. It has not been compiled in this environment and has not been tested in a live Minecraft session. A successful CI build verifies compilation only. In-game testing is still needed for hand positioning/animation, Sodium controls, perspective switching, sprint/walk toggles, elytra takeoff/landing, and mod compatibility.

The target third-person mode is the regular rear third-person camera. Front-facing third person, vehicles, swimming, spectator camera, and unusual camera-altering mods may need separate testing. Multiplayer acceptance is ultimately controlled by the server.
