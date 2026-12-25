package dev.kaktus.runview;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * Runtime state for separating the camera heading from the player's body.
 *
 * Independent camera mode is only active while there is movement input.
 * When input stops, the stored view heading is copied back to the vanilla
 * player yaw once; from then on vanilla mouse-look owns the camera again.
 */
public final class RunViewState {
    private static LocalPlayer trackedPlayer;

    private static float cameraYaw;
    private static float cameraSin;
    private static float cameraCos = 1.0F;

    private static boolean initialized;
    private static boolean independentCameraActive;
    private static boolean wasFallFlying;

    private static boolean idleThirdPersonPoseLocked;
    private static float idleBodyYaw;
    private static float idleBodyYawOld;
    private static float idleHeadYaw;
    private static float idleHeadYawOld;

    private RunViewState() {
    }

    public static void reset() {
        trackedPlayer = null;
        initialized = false;
        independentCameraActive = false;
        wasFallFlying = false;
        idleThirdPersonPoseLocked = false;

        cameraYaw = 0.0F;
        idleBodyYaw = 0.0F;
        idleBodyYawOld = 0.0F;
        idleHeadYaw = 0.0F;
        idleHeadYawOld = 0.0F;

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
            independentCameraActive = false;
            wasFallFlying = player.isFallFlying();
            idleThirdPersonPoseLocked = false;
            updateTrigCache();
        }
    }

    /**
     * Elytra flight is a full vanilla hand-off. On takeoff we restore the
     * current view heading to the player's real yaw, then stop intercepting
     * camera input until the player has landed.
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
            player.setYRot(viewYaw);
            player.yRotO = viewYaw;
            independentCameraActive = false;
            idleThirdPersonPoseLocked = false;
            setCameraYaw(player, viewYaw);
        } else if (!fallFlying && wasFallFlying) {
            independentCameraActive = false;
            idleThirdPersonPoseLocked = false;
            setCameraYaw(player, player.getYRot());
        }

        wasFallFlying = fallFlying;
        if (fallFlying) {
            independentCameraActive = false;
            idleThirdPersonPoseLocked = false;
            setCameraYaw(player, player.getYRot());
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

    /**
     * True only while movement input is present and RunView currently owns
     * the independent camera. Merely enabling the mod does not intercept
     * vanilla mouse-look.
     */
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
            independentCameraActive = true;
            idleThirdPersonPoseLocked = false;
        }
    }

    /** Clears stale independent-camera state without changing a non-camera player. */
    public static void stopWithoutRestoring(LocalPlayer player) {
        if (player == null) {
            reset();
            return;
        }

        ensurePlayer(player);
        independentCameraActive = false;
        idleThirdPersonPoseLocked = false;
        setCameraYaw(player, player.getYRot());
    }

    /**
     * Ends independent camera mode. The view yaw is copied to vanilla player
     * yaw exactly once so the camera does not snap. In third person, the
     * visible body/head pose is held at its last movement orientation while
     * vanilla mouse-look continues changing the camera yaw.
     */
    public static void deactivateToVanilla(LocalPlayer player) {
        if (player == null) {
            reset();
            return;
        }

        ensurePlayer(player);

        boolean preserveThirdPersonPose = shouldLockIdleThirdPersonPose(player);

        if (independentCameraActive) {
            if (preserveThirdPersonPose) {
                captureIdleThirdPersonPose(player);
            }

            float viewYaw = cameraYaw;
            player.setYRot(viewYaw);
            player.yRotO = viewYaw;
            independentCameraActive = false;
        }

        setCameraYaw(player, player.getYRot());

        if (preserveThirdPersonPose && !idleThirdPersonPoseLocked) {
            captureIdleThirdPersonPose(player);
        } else if (!preserveThirdPersonPose) {
            idleThirdPersonPoseLocked = false;
        }
    }

    /**
     * Called after LocalPlayer.tick. It prevents the vanilla head/body follow
     * update from turning the third-person model toward idle camera movement.
     * The actual view yaw remains vanilla and is not overridden here.
     */
    public static void restoreIdleThirdPersonPose(LocalPlayer player) {
        if (player == null || !shouldLockIdleThirdPersonPose(player)
                || independentCameraActive || player.isFallFlying()) {
            idleThirdPersonPoseLocked = false;
            return;
        }

        if (!idleThirdPersonPoseLocked) {
            captureIdleThirdPersonPose(player);
        }

        player.yBodyRot = idleBodyYaw;
        player.yBodyRotO = idleBodyYawOld;
        player.yHeadRot = idleHeadYaw;
        player.yHeadRotO = idleHeadYawOld;
    }

    private static boolean shouldLockIdleThirdPersonPose(LocalPlayer player) {
        if (player == null || !RunViewConfig.isEnabled()) {
            return false;
        }

        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player == player
                && minecraft.getCameraEntity() == player
                && !minecraft.options.getCameraType().isFirstPerson()
                && RunViewConfig.isThirdPersonEnabled()
                && !player.isPassenger()
                && !player.isSpectator()
                && !player.isFallFlying();
    }

    private static void captureIdleThirdPersonPose(LocalPlayer player) {
        idleBodyYaw = player.yBodyRot;
        idleBodyYawOld = player.yBodyRotO;
        idleHeadYaw = player.yHeadRot;
        idleHeadYawOld = player.yHeadRotO;
        idleThirdPersonPoseLocked = true;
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

    private static void updateTrigCache() {
        float radians = (float) Math.toRadians(cameraYaw);
        cameraSin = (float) Math.sin(radians);
        cameraCos = (float) Math.cos(radians);
    }
}
