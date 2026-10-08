package com.galad.smoothanimations.client;

import com.galad.smoothanimations.SmoothAnimations;
import com.galad.smoothanimations.anim.AnimationController;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = SmoothAnimations.MOD_ID, value = Dist.CLIENT)
public final class FirstPersonCameraMode {
    private static CameraType previousPerspective;
    private static boolean fakeCameraActive;
    private static boolean manualOverride;
    private static boolean f5WasDown;

    private FirstPersonCameraMode() {
    }

    public static boolean isForced() {
        return fakeCameraActive && !manualOverride;
    }

    public static boolean isManualOverride() {
        return manualOverride;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.player == null) {
            restoreCamera(minecraft);
            f5WasDown = false;
            return;
        }

        boolean f5Down = minecraft.options.keyTogglePerspective.isDown();
        boolean f5Pressed = f5Down && !f5WasDown;
        f5WasDown = f5Down;

        boolean requested = AnimationController.INSTANCE
                .shouldUseFirstPersonModelView(minecraft.player.getUUID());

        if (!requested) {
            restoreCamera(minecraft);
            manualOverride = false;
            return;
        }

        // Capture the perspective only once, when this animation begins. If the player was already in third person, leave vanilla's normal camera completely alone.
        if (previousPerspective == null) {
            previousPerspective = minecraft.options.getCameraType();
            fakeCameraActive = previousPerspective == CameraType.FIRST_PERSON;
        }

        if (!fakeCameraActive) {
            return;
        }

        if (f5Pressed) {
            minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            previousPerspective = null;
            fakeCameraActive = false;
            manualOverride = true;
            return;
        }

        if (!manualOverride) {
            minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    private static void restoreCamera(Minecraft minecraft) {
        if (fakeCameraActive && previousPerspective != null) {
            minecraft.options.setCameraType(previousPerspective);
        }
        previousPerspective = null;
        fakeCameraActive = false;
    }
}
