package dev.kaktus.runview;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * Runtime state for separating the camera heading/pitch from the player's
 * rendered body rotation while movement input is active.
 */
public final class RunViewState {
    private static LocalPlayer trackedPlayer;

    private static float cameraYaw;
    private static float cameraPitch;
    private static float cameraSin;
    private static float cameraCos = 1.0F;
    private static float swimForwardFactor;

    private static boolean initialized;
    private static boolean independentCameraActive;
    private static boolean wasFallFlying;

    private RunViewState() {
    }

    public static void reset() {
        trackedPlayer = null;
        initialized = false;
        independentCameraActive = false;
        wasFallFlying = false;

        cameraYaw = 0.0F;
        cameraPitch = 0.0F;
        swimForwardFactor = 0.0F;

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
            cameraPitch = clampPitch(player.getXRot());
            swimForwardFactor = 0.0F;
            initialized = true;
            independentCameraActive = false;
            wasFallFlying = player.isFallFlying();
            updateTrigCache();
        }
    }

    /**
     * Elytra flight is a full vanilla hand-off. On takeoff, restore the
     * current camera yaw and pitch to the player before vanilla takes over.
     */
    public static boolean updateFallFlyingState(LocalPlayer player) {
        if (player == null) {
            reset();
            return false;
        }

        ensurePlayer(player);
        boolean fallFlying = player.isFallFlying();

        if (fallFlying && !wasFallFlying) {
            float viewYaw = independentCameraActive ? cameraYaw : player.getYRot();
            float viewPitch = independentCameraActive ? cameraPitch : player.getXRot();
            player.setYRot(viewYaw);
            player.yRotO = viewYaw;
            player.setXRot(viewPitch);
            player.xRotO = viewPitch;
            independentCameraActive = false;
            setCameraYaw(player, viewYaw);
            setCameraPitch(player, viewPitch);
            swimForwardFactor = 0.0F;
        } else if (!fallFlying && wasFallFlying) {
            independentCameraActive = false;
            setCameraYaw(player, player.getYRot());
            setCameraPitch(player, player.getXRot());
            swimForwardFactor = 0.0F;
        }

        wasFallFlying = fallFlying;
        if (fallFlying) {
            independentCameraActive = false;
            setCameraYaw(player, player.getYRot());
            setCameraPitch(player, player.getXRot());
            swimForwardFactor = 0.0F;
        }

        return fallFlying;
    }

    /** Whether RunView may operate for this player and current perspective. */
    public static boolean isEnabledInCurrentPerspective(LocalPlayer player) {
        if (player == null) {
            return false;
        }

        ensurePlayer(player);

        if (!RunViewConfig.isEnabled()) {
            return false;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != player || minecraft.getCameraEntity() != player) {
            return false;
        }
        if (player.isPassenger() || player.isSpectator()) {
            return false;
        }
        if (updateFallFlyingState(player)) {
            return false;
        }

        boolean firstPerson = minecraft.options.getCameraType().isFirstPerson();
        return firstPerson || RunViewConfig.isThirdPersonEnabled();
    }

    /** True only while movement input is present and RunView owns the camera. */
    public static boolean isIndependentCameraActive(LocalPlayer player) {
        if (player == null || !independentCameraActive) {
            return false;
        }
        return isEnabledInCurrentPerspective(player);
    }

    /** Starts independent camera mode, seeded from the current vanilla view. */
    public static void activateIndependentCamera(LocalPlayer player) {
        if (player == null) {
            return;
        }

        ensurePlayer(player);
        if (!independentCameraActive) {
            setCameraYaw(player, player.getYRot());
            setCameraPitch(player, player.getXRot());
            independentCameraActive = true;
        }
    }

    /** Clears stale independent-camera state without changing another camera entity. */
    public static void stopWithoutRestoring(LocalPlayer player) {
        if (player == null) {
            reset();
            return;
        }

        ensurePlayer(player);
        independentCameraActive = false;
        setCameraYaw(player, player.getYRot());
        setCameraPitch(player, player.getXRot());
        swimForwardFactor = 0.0F;
    }

    /**
     * Ends independent camera mode. The saved view rotation is copied back to
     * vanilla player rotation once; subsequent mouse-look is fully vanilla.
     */
    public static void deactivateToVanilla(LocalPlayer player) {
        if (player == null) {
            reset();
            return;
        }

        ensurePlayer(player);
        if (independentCameraActive) {
            float viewYaw = cameraYaw;
            float viewPitch = cameraPitch;
            player.setYRot(viewYaw);
            player.yRotO = viewYaw;
            player.setXRot(viewPitch);
            player.xRotO = viewPitch;
            independentCameraActive = false;
        }
        setCameraYaw(player, player.getYRot());
        setCameraPitch(player, player.getXRot());
        swimForwardFactor = 0.0F;
    }

    /** Applies immediate hand-off when a Sodium option changes. */
    public static void onOptionsChanged() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            return;
        }

        if (!RunViewConfig.isEnabled() || !isEnabledInCurrentPerspective(player)) {
            deactivateToVanilla(player);
        }
    }

    public static boolean isFirstPerson() {
        return Minecraft.getInstance().options.getCameraType().isFirstPerson();
    }

    /** Whether regular walking (not sprinting) should turn the body. */
    public static boolean shouldRotateWhileWalking() {
        return isFirstPerson()
                ? RunViewConfig.isFirstPersonRotateWhileWalking()
                : RunViewConfig.isThirdPersonRotateWhileWalking();
    }

    public static float getCameraYaw(LocalPlayer player) {
        ensurePlayer(player);
        return cameraYaw;
    }

    public static float getCameraPitch(LocalPlayer player) {
        ensurePlayer(player);
        return cameraPitch;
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

    public static void setCameraPitch(LocalPlayer player, float pitch) {
        ensurePlayer(player);
        cameraPitch = clampPitch(pitch);
    }

    public static float getSwimForwardFactor() {
        return swimForwardFactor;
    }

    public static void setSwimForwardFactor(float factor) {
        swimForwardFactor = Math.max(-1.0F, Math.min(1.0F, factor));
    }

    /** Interpolates the actual model body yaw, not the camera/player view yaw. */
    public static float interpolateBodyYaw(LocalPlayer player, float partialTick) {
        float previous = player.yBodyRotO;
        float delta = wrapDegrees(player.yBodyRot - previous);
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

    private static float clampPitch(float pitch) {
        return Math.max(-90.0F, Math.min(90.0F, pitch));
    }

    private static void updateTrigCache() {
        float radians = (float) Math.toRadians(cameraYaw);
        cameraSin = (float) Math.sin(radians);
        cameraCos = (float) Math.cos(radians);
    }
}
