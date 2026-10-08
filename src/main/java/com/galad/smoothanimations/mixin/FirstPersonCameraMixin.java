package com.galad.smoothanimations.mixin;

import com.galad.smoothanimations.client.FirstPersonCameraMode;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class FirstPersonCameraMixin {

    @Inject(method = "getMaxZoom", at = @At("RETURN"), cancellable = true)
    private void smoothAnimations$keepEyePosition(
            float requestedDistance,
            CallbackInfoReturnable<Float> cir
    ) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && FirstPersonCameraMode.isForced()) {
            cir.setReturnValue(0f);
        }
    }
}
