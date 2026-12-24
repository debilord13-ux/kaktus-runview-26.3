package dev.kaktus.runview;

import net.minecraft.client.player.LocalPlayer;

/** Stores the camera's horizontal angle separately from the player's body angle. */
public final class RunViewState {
    private static LocalPlayer trackedPlayer;
    private static float cameraYaw;
    private static boolean initialized;

    private RunViewState() {
    }

    public static void reset() {
        trackedPlayer = null;
        initialized = false;
        cameraYaw = 0.0F;
    }

    public static void ensurePlayer(LocalPlayer player) {
        if (player == null) {
            reset();
            return;
        }

        if (!initialized || trackedPlayer != player) {
            trackedPlayer = player;
            cameraYaw = wrapDegrees(player.getYRot());
            initialized = true;
        }
    }

    public static float getCameraYaw(LocalPlayer player) {
        ensurePlayer(player);
        return cameraYaw;
    }

    public static void setCameraYaw(LocalPlayer player, float yaw) {
        ensurePlayer(player);
        cameraYaw = wrapDegrees(yaw);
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
