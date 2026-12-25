# Kaktus RunView 0.4.0 — Minecraft Java 26.3 (Fabric)

Client-side prototype that separates horizontal camera yaw from player body yaw while movement input is active.

## Behavior in this source revision

- Independent camera yaw is only active while there is movement input.
- When movement stops, the mod returns camera control to Minecraft's vanilla mouse-look path; it does not force-update the camera yaw every tick.
- In third person, the local player model keeps its last body/head orientation while the idle camera is moved.
- Walking rotation can be configured separately for first and third person. Sprint rotation remains enabled except for forward diagonals and shield use.
- W+A and W+D keep the current body orientation while preserving the intended world-space movement vector.
- Swimming input is transformed into body-local axes rather than disabling RunView entirely, so backward swimming can be represented independently of body yaw.
- While using a shield, body rotation is suppressed and normal movement input is preserved.
- The camera view yaw remains the source of vanilla view direction and crosshair targeting while independent camera mode is active.
- While the player is actually fall-flying with elytra, RunView yields control to vanilla; after landing it can resume.
- First-person hand render state uses interpolated body yaw while moving independently, and vanilla render-state yaw at rest.

## Sodium settings

Sodium is optional at runtime. The project compiles against the Sodium Config API artifact for Minecraft 26.3 but does not bundle Sodium.

The RunView page contains:
1. **Enable RunView** — master switch, default ON. When OFF, the other RunView settings are disabled.
2. **Enable RunView in third person** — default ON.
3. **Turn body while walking (first person)** — default ON.
4. **Turn body while walking (third person)** — default ON.

The Boolean controls use Sodium's own options API. Settings are persisted to `config/runview.properties`.

Without Sodium, the mod still loads and uses the saved/default values, but this project revision does not provide a fallback in-game configuration screen.

## Build

- Minecraft: `26.3`
- Fabric Loader: `0.20.1` or newer
- Java: `25` or newer
- Gradle: `9.9.4` or newer

Run `gradle --no-daemon clean build`. The installable runtime JAR is in `build/libs/`; do not install the `*-sources.jar`.

## Testing status and caveats

This source update has not been compiled or tested in a live Minecraft session in this environment. A successful compile verifies signatures and mixin application at startup only. In-game testing is still required for first/third person, camera idle hand-off, movement vectors in all directions, swimming backwards, shield use, diagonal movement, attack targeting while moving backwards, elytra takeoff/landing, hand animation, Sodium dynamic option enablement, and mod compatibility.

The idle third-person pose lock is client-side. Other clients on a multiplayer server may still receive the vanilla player yaw packets and render remote head/body orientation according to their own vanilla state.
