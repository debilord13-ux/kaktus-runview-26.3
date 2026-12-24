# Kaktus RunView — Minecraft Java 26.3 (Fabric)

A client-side prototype that separates horizontal camera yaw from the player's body yaw. Intended to preserve independent camera look while the player's model faces the movement direction in first and rear third-person views.

## Get a JAR without installing build tools

The repository includes a GitHub Actions workflow at `.github/workflows/build.yml`. Upload this project to a GitHub repository and Actions will compile it in the cloud, then attach the runtime JAR as a downloadable artifact.

**Russian step-by-step guide:** see [`ONLINE-BUILD-RU.md`](ONLINE-BUILD-RU.md).

## Intended behavior

- Mouse movement updates the independent camera yaw.
- WASD movement is interpreted relative to that camera direction.
- The body turns toward the resulting movement direction. When no directional input is held, the body aligns with the camera yaw.
- The same world movement is re-expressed as forward input relative to the body.
- Elytra flight is handed back to vanilla: the independent camera/movement rewrite is bypassed while gliding, and RunView resumes after landing.
- Camera sine/cosine values are cached and recalculated only when camera yaw changes.
- Intended example: look north, hold `S` + sprint; the camera stays aimed north while the body faces and runs south.

## Build requirements

- Minecraft target: `26.3`
- Fabric Loader: `0.20.1` or newer
- JDK: `25` or newer
- Gradle: `9.9.4` or newer

Manual build, from a machine with the requirements installed:

```bash
gradle --no-daemon clean build
```

The runtime JAR should appear in `build/libs/` (the `*-sources.jar` is not the installable mod).

## Install

Copy the runtime JAR into the `mods` folder of the Minecraft 26.3 Fabric instance. This is a client-only mod; do not put it on the server.

Test it in a new single-player world first. Avoid running it together with another mod that independently rewrites camera or movement rotation, because they may conflict.

## Status and limitations

This is an experimental clean-room prototype. It has **not yet been compiled or tested in Minecraft**. A successful GitHub Actions build only confirms compilation; in-game behavior still needs testing.

Front-facing third-person, vehicles, and swimming are not targeted by the current movement rewrite. Elytra flight is explicitly excluded and handed back to vanilla. Standard first-person and rear third-person views use the same independent-yaw logic. Multiplayer behavior depends on server movement rules. Because the server receives body-facing yaw rather than independent camera yaw, server-side look and interaction checks can differ from the local crosshair while looking and moving in different directions.
