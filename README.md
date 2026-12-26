# Kaktus RunView 0.4.0 — Minecraft Java 26.3 (Fabric)

Client-side mod that separates horizontal camera yaw and pitch from the player's rendered body orientation while movement input is active.

## Current behavior

- Independent camera rotation is active only while movement input is present. When movement stops, camera control returns to Minecraft's vanilla mouse-look.
- In third person, the idle model follows the camera normally. While moving, the model faces the actual world-space movement direction.
- W+A and W+D are recalculated every tick from the current camera yaw. Rotating the camera while holding a diagonal updates the model's movement-facing direction continuously.
- Walking rotation can be configured separately for first and third person. Sprint rotation remains enabled.
- In water, body yaw follows the current horizontal travel direction, including while the camera is turned during a held movement key. Swimming pitch follows forward/back input: W uses camera pitch, S reverses it, and A/D alone do not add vertical steering.
- While sneaking or using a shield, RunView leaves the original movement vector and key flags untouched and hands rotation back to vanilla. Vanilla sneak and item-use speed modifiers remain in effect.
- Ender Pearl, Wind Charge, snowball, egg, splash/lingering potion and experience bottle use the independent camera rotation instead of the body's movement-facing rotation.
- Camera view rotation remains separate from body rotation while RunView is active.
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

GitHub Actions successfully compiles the project and publishes a runtime JAR. A successful compile verifies signatures, but does not confirm that every Mixin injection applies or that behavior is correct in a live Minecraft session. In-game testing is still required for first/third person, camera idle hand-off, movement vectors in all directions, diagonal movement while rotating the camera, water yaw/pitch for W/S/A/D, vanilla sneak/shield movement, throwable aim while moving backwards, elytra takeoff/landing, hand animation, Sodium dynamic option enablement, and mod compatibility.
