package dev.kaktus.runview;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Stores camera yaw independently from the local player's body yaw. */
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
        cameraYaw = 0.0F;
        updateTrigCache();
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
            wasFallFlying = player.isFallFlying();
            updateTrigCache();
        }
    }

    /**
     * Updates the elytra transition state. RunView yields full control to vanilla
     * while actually fall-flying, then resumes with the vanilla yaw after landing.
     */
    public static boolean updateFallFlyingState(LocalPlayer player) {
        if (player == null) {
            reset();
            return false;
        }

        ensurePlayer(player);
        boolean fallFlying = player.isFallFlying();

        if (fallFlying && !wasFallFlying) {
            // Preserve the visible camera heading as vanilla takes over flight.
            float yaw = cameraYaw;
            player.setYRot(yaw);
            player.setYHeadRot(yaw);
            player.setYBodyRot(yaw);
        } else if (!fallFlying && wasFallFlying) {
            // Rejoin the independent-camera mode from the direction vanilla used in flight.
            setCameraYaw(player, player.getYRot());
        }

        wasFallFlying = fallFlying;
        if (fallFlying) {
            // Mouse-look is vanilla again during flight; keep our stored value current.
            setCameraYaw(player, player.getYRot());
        }
        return fallFlying;
    }

    /** True when the current view mode is allowed to use independent yaw. */
    public static boolean isEnabledInCurrentPerspective(LocalPlayer player) {
        if (player == null) {
            return false;
        }
        ensurePlayer(player);

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != player || minecraft.getCameraEntity() != player) {
            return false;
        }
        if (player.isPassenger() || player.isSwimming() || player.isSpectator()) {
            // Keep the stored view synchronized while another vanilla movement mode
            // owns the camera, so RunView can resume without a stale-yaw jump.
            setCameraYaw(player, player.getYRot());
            return false;
        }
        if (updateFallFlyingState(player)) {
            return false;
        }

        boolean firstPerson = minecraft.options.getCameraType().isFirstPerson();
        if (!firstPerson && !RunViewConfig.isThirdPersonEnabled()) {
            // Avoid retaining an old independent yaw while the feature is disabled in third person.
            setCameraYaw(player, player.getYRot());
            return false;
        }
        return true;
    }

    public static boolean isFirstPerson() {
        return Minecraft.getInstance().options.getCameraType().isFirstPerson();
    }

    /** Returns whether walking (non-sprint movement) should turn the body. */
    public static boolean shouldRotateWhileWalking() {
        return isFirstPerson()
                ? RunViewConfig.isFirstPersonRotateWhileWalking()
                : RunViewConfig.isThirdPersonRotateWhileWalking();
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
        float wrapped = wrapDegrees(yaw);
        if (Math.abs(wrapDegrees(wrapped - cameraYaw)) > 1.0E-4F) {
            cameraYaw = wrapped;
            updateTrigCache();
        }
    }

    /** Interpolates the player's body yaw along the shortest angular path. */
    public static float interpolateBodyYaw(LocalPlayer player, float partialTick) {
        float previous = player.yRotO;
        float delta = wrapDegrees(player.getYRot() - previous);
        return previous + delta * partialTick;
    }

    public static float wrapDegrees(float degrees) {
        float wrapped = degrees % 360.0F;
        if (wrapped >= 180.0F) {
            wrapped -= 360.0F;
        } else if (wrapped < -180.0F) {
            wrapped += 360.0F;
        }
        return wrapped;
    }

    private static void updateTrigCache() {
        float radians = (float) Math.toRadians(cameraYaw);
        cameraSin = (float) Math.sin(radians);
        cameraCos = (float) Math.cos(radians);
    }
}
