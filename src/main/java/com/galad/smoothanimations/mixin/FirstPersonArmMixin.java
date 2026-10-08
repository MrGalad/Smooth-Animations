package com.galad.smoothanimations.mixin;

import com.galad.smoothanimations.anim.AnimationController;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class FirstPersonArmMixin {
    @Unique private ModelPart smoothAnimations$capturedArm;
    @Unique private float smoothAnimations$armX;
    @Unique private float smoothAnimations$armY;
    @Unique private float smoothAnimations$armZ;
    @Unique private float smoothAnimations$armRotX;
    @Unique private float smoothAnimations$armRotY;
    @Unique private float smoothAnimations$armRotZ;
    @Unique private boolean smoothAnimations$armVisible;
    @Unique private ModelPart smoothAnimations$capturedRightSleeve;
    @Unique private ModelPart smoothAnimations$capturedLeftSleeve;
    @Unique private boolean smoothAnimations$rightSleeveVisible;
    @Unique private boolean smoothAnimations$leftSleeveVisible;

    @Inject(
            method = "renderHand(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/ResourceLocation;Lnet/minecraft/client/model/geom/ModelPart;Z)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/geom/ModelPart;resetPose()V", shift = At.Shift.AFTER),
            remap = false
    )
    private void smoothAnimations$applyArm(
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int packedLight,
            ResourceLocation texture,
            ModelPart armPart,
            boolean sleeve,
            CallbackInfo ci
    ) {
        AbstractClientPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        PlayerModel model = ((AvatarRenderer<?>) (Object) this).getModel();
        // Detect arm by reference — vanilla passes model.rightArm or model.leftArm directly.
        // resetPose() already restored the correct baked pivot (±5.0 wide, ±5.5 slim),
        // so we do not need to correct it here. Just snapshot and animate.
        HumanoidArm arm = (armPart == model.rightArm) ? HumanoidArm.RIGHT : HumanoidArm.LEFT;
        smoothAnimations$snapshot(armPart);
        smoothAnimations$capturedRightSleeve = model.rightSleeve;
        smoothAnimations$capturedLeftSleeve = model.leftSleeve;
        smoothAnimations$rightSleeveVisible = model.rightSleeve.visible;
        smoothAnimations$leftSleeveVisible = model.leftSleeve.visible;
        model.rightSleeve.visible = false;
        model.leftSleeve.visible = false;
        AnimationController.INSTANCE.applyFirstPersonAnimations(
                armPart, null, player,
                arm == HumanoidArm.LEFT ? "left_arm" : "right_arm");
    }

    @Inject(
            method = "renderHand(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/ResourceLocation;Lnet/minecraft/client/model/geom/ModelPart;Z)V",
            at = @At("RETURN"),
            remap = false
    )
    private void smoothAnimations$restoreArm(
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int packedLight,
            ResourceLocation texture,
            ModelPart armPart,
            boolean sleeve,
            CallbackInfo ci
    ) {
        smoothAnimations$restore();
    }


    @Unique
    private void smoothAnimations$snapshot(ModelPart arm) {
        smoothAnimations$capturedArm = arm;
        smoothAnimations$armX = arm.x;
        smoothAnimations$armY = arm.y;
        smoothAnimations$armZ = arm.z;
        smoothAnimations$armRotX = arm.xRot;
        smoothAnimations$armRotY = arm.yRot;
        smoothAnimations$armRotZ = arm.zRot;
        smoothAnimations$armVisible = arm.visible;
    }

    @Unique
    private void smoothAnimations$restore() {
        if (smoothAnimations$capturedArm == null) return;
        restorePart(smoothAnimations$capturedArm);
        smoothAnimations$capturedArm = null;
        if (smoothAnimations$capturedRightSleeve != null) {
            smoothAnimations$capturedRightSleeve.visible = smoothAnimations$rightSleeveVisible;
            smoothAnimations$capturedRightSleeve = null;
        }
        if (smoothAnimations$capturedLeftSleeve != null) {
            smoothAnimations$capturedLeftSleeve.visible = smoothAnimations$leftSleeveVisible;
            smoothAnimations$capturedLeftSleeve = null;
        }
    }

    @Unique
    private void restorePart(ModelPart arm) {
        arm.x = smoothAnimations$armX;
        arm.y = smoothAnimations$armY;
        arm.z = smoothAnimations$armZ;
        arm.xRot = smoothAnimations$armRotX;
        arm.yRot = smoothAnimations$armRotY;
        arm.zRot = smoothAnimations$armRotZ;
        arm.visible = smoothAnimations$armVisible;
    }
}
