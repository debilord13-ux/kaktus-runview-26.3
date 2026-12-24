package dev.kaktus.runview;

import net.minecraft.client.player.LocalPlayer;

/** Stores camera yaw independently from the player's body yaw. */
public final class RunViewState {
    private static LocalPlayer trackedPlayer;
    private static float cameraYaw;
    private static float cameraSin;
    private static float cameraCos = 1.0F;
    private static boolean initialized;
    private static boolean wasFallFlying;

    private RunViewState() {
    }

    public static void reset() {
        trackedPlayer = null;
        initialized = false;
        wasFallFlying = false;
        updateCachedCameraYaw(0.0F);
    }

    public static void ensurePlayer(LocalPlayer player) {
        if (player == null) {
            reset();
            return;
        }

        if (!initialized || trackedPlayer != player) {
            trackedPlayer = player;
            initialized = true;
            wasFallFlying = player.isFallFlying();
            updateCachedCameraYaw(player.getYRot());
        }
    }

    /**
     * Updates the elytra-flight transition and reports whether RunView must be
     * bypassed. On entering flight, transfer the independent camera yaw to the
     * vanilla player rotation before handing control back to Minecraft. On
     * leaving flight, adopt the yaw reached during normal elytra steering.
     */
    public static boolean updateFallFlyingState(LocalPlayer player) {
        if (player == null) {
            reset();
            return false;
        }

        ensurePlayer(player);
        boolean fallFlying = player.isFallFlying();
        if (fallFlying == wasFallFlying) {
            return fallFlying;
        }

        if (fallFlying) {
            // The camera has been independent while running. Give vanilla the
            // camera's current heading before it takes over elytra steering.
            float flightYaw = cameraYaw;
            player.setYRot(flightYaw);
            player.setYHeadRot(flightYaw);
            player.setYBodyRot(flightYaw);
        } else {
            // Vanilla controlled the view during flight; resume from its final yaw.
            updateCachedCameraYaw(player.getYRot());
        }

        wasFallFlying = fallFlying;
        return fallFlying;
    }

    public static float getCameraYaw(LocalPlayer player) {
        ensurePlayer(player);
        return cameraYaw;
    }

    public static float getCameraSin(LocalPlayer player) {
        ensurePlayer(player);
        return cameraSin;
    }

    public static float getCameraCos(LocalPlayer player) {
        ensurePlayer(player);
        return cameraCos;
    }

    public static void setCameraYaw(LocalPlayer player, float yaw) {
        ensurePlayer(player);
        updateCachedCameraYaw(yaw);
    }

    private static void updateCachedCameraYaw(float yaw) {
        cameraYaw = wrapDegrees(yaw);
        float radians = (float) Math.toRadians(cameraYaw);
        cameraSin = (float) Math.sin(radians);
        cameraCos = (float) Math.cos(radians);
    }

    private static float wrapDegrees(float degrees) {
        float wrapped = degrees % 360.0F;
        if (wrapped >= 180.0F) {
            wrapped -= 360.0F;
        } else if (wrapped < -180.0F) {
            wrapped += 360.0F;
        }
        return wrapped;
    }
}
