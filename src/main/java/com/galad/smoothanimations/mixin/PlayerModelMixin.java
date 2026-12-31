package com.galad.smoothanimations.mixin;

import com.galad.smoothanimations.anim.AnimationController;
import com.galad.smoothanimations.client.FirstPersonCameraMode;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public class PlayerModelMixin {
    @Unique private boolean smoothAnimations$visibilitySnapped = false;
    @Unique private boolean smoothAnimations$headVisible = true;
    @Unique private boolean smoothAnimations$hatVisible = true;
    @Unique private boolean smoothAnimations$bodyVisible = true;
    @Unique private boolean smoothAnimations$jacketVisible = true;
    @Unique private boolean smoothAnimations$rightLegVisible = true;
    @Unique private boolean smoothAnimations$rightPantsVisible = true;
    @Unique private boolean smoothAnimations$leftLegVisible = true;
    @Unique private boolean smoothAnimations$leftPantsVisible = true;
    @Unique private boolean smoothAnimations$rightSleeveVisible = true;
    @Unique private boolean smoothAnimations$leftSleeveVisible = true;

    @Unique private float smoothAnimations$head_x, smoothAnimations$head_y, smoothAnimations$head_z;
    @Unique private float smoothAnimations$hat_x, smoothAnimations$hat_y, smoothAnimations$hat_z;
    @Unique private float smoothAnimations$body_x, smoothAnimations$body_y, smoothAnimations$body_z;
    @Unique private float smoothAnimations$jkt_x, smoothAnimations$jkt_y, smoothAnimations$jkt_z;
    @Unique private float smoothAnimations$ra_x, smoothAnimations$ra_y, smoothAnimations$ra_z;
    @Unique private float smoothAnimations$rs_x, smoothAnimations$rs_y, smoothAnimations$rs_z;
    @Unique private float smoothAnimations$la_x, smoothAnimations$la_y, smoothAnimations$la_z;
    @Unique private float smoothAnimations$ls_x, smoothAnimations$ls_y, smoothAnimations$ls_z;
    @Unique private float smoothAnimations$rl_x, smoothAnimations$rl_y, smoothAnimations$rl_z;
    @Unique private float smoothAnimations$rp_x, smoothAnimations$rp_y, smoothAnimations$rp_z;
    @Unique private float smoothAnimations$ll_x, smoothAnimations$ll_y, smoothAnimations$ll_z;
    @Unique private float smoothAnimations$lp_x, smoothAnimations$lp_y, smoothAnimations$lp_z;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("RETURN"))
    private void smoothAnimations$onSetupAnim(AvatarRenderState state, CallbackInfo ci) {
        if (Minecraft.getInstance().level == null) return;
        if (!(Minecraft.getInstance().level.getEntity(state.id) instanceof AbstractClientPlayer player)) return;

        PlayerModel model = (PlayerModel) (Object) this;

        if (AnimationController.INSTANCE.hasActiveAnimation(player.getUUID())) {
            smoothAnimations$restorePositions(model);
        }
        smoothAnimations$snapshotPositions(model);
        if (!smoothAnimations$visibilitySnapped) {
            smoothAnimations$headVisible = model.head.visible;
            smoothAnimations$hatVisible = model.hat.visible;
            smoothAnimations$bodyVisible = model.body.visible;
            smoothAnimations$jacketVisible = model.jacket.visible;
            smoothAnimations$rightLegVisible = model.rightLeg.visible;
            smoothAnimations$rightPantsVisible = model.rightPants.visible;
            smoothAnimations$leftLegVisible = model.leftLeg.visible;
            smoothAnimations$leftPantsVisible = model.leftPants.visible;
            smoothAnimations$rightSleeveVisible = model.rightSleeve.visible;
            smoothAnimations$leftSleeveVisible = model.leftSleeve.visible;
            smoothAnimations$visibilitySnapped = true;
        }

        boolean localPlayer = Minecraft.getInstance().player == player;
        boolean firstPerson = Minecraft.getInstance().options.getCameraType() == CameraType.FIRST_PERSON;
        boolean hideHead = localPlayer && (firstPerson || FirstPersonCameraMode.isForced());
        model.head.visible = hideHead ? false : smoothAnimations$headVisible;
        model.hat.visible = hideHead ? false : smoothAnimations$hatVisible;
        model.body.visible = hideHead ? false : smoothAnimations$bodyVisible;
        model.jacket.visible = hideHead ? false : smoothAnimations$jacketVisible;
        model.rightLeg.visible = hideHead ? false : smoothAnimations$rightLegVisible;
        model.rightPants.visible = hideHead ? false : smoothAnimations$rightPantsVisible;
        model.leftLeg.visible = hideHead ? false : smoothAnimations$leftLegVisible;
        model.leftPants.visible = hideHead ? false : smoothAnimations$leftPantsVisible;
        model.rightSleeve.visible = hideHead ? false : smoothAnimations$rightSleeveVisible;
        model.leftSleeve.visible = hideHead ? false : smoothAnimations$leftSleeveVisible;

        if (AnimationController.INSTANCE.shouldBlockVanilla(player.getUUID())) {
            smoothAnimations$resetRotations(model);
        }
        if (localPlayer && AnimationController.INSTANCE.hasActiveAnimation(player.getUUID())) {
            smoothAnimations$resetArmPivots(model);
        }
        AnimationController.INSTANCE.applyAnimations(model, player);
    }

    @Unique
    private static void smoothAnimations$resetArmPivots(PlayerModel model) {
        boolean slim = ((PlayerModelAccessor) model).smoothAnimations$isSlim();
        model.rightArm.x = slim ? -5.5F : -5.0F;
        model.rightArm.y = 2.0F;
        model.rightArm.z = 0.0F;
        model.leftArm.x = slim ? 5.5F : 5.0F;
        model.leftArm.y = 2.0F;
        model.leftArm.z = 0.0F;
    }

    @Unique
    private void smoothAnimations$snapshotPositions(PlayerModel model) {
        smoothAnimations$head_x = model.head.x;
        smoothAnimations$head_y = model.head.y;
        smoothAnimations$head_z = model.head.z;
        smoothAnimations$hat_x = model.hat.x;
        smoothAnimations$hat_y = model.hat.y;
        smoothAnimations$hat_z = model.hat.z;
        smoothAnimations$body_x = model.body.x;
        smoothAnimations$body_y = model.body.y;
        smoothAnimations$body_z = model.body.z;
        smoothAnimations$jkt_x = model.jacket.x;
        smoothAnimations$jkt_y = model.jacket.y;
        smoothAnimations$jkt_z = model.jacket.z;
        smoothAnimations$ra_x = model.rightArm.x;
        smoothAnimations$ra_y = model.rightArm.y;
        smoothAnimations$ra_z = model.rightArm.z;
        smoothAnimations$rs_x = model.rightSleeve.x;
        smoothAnimations$rs_y = model.rightSleeve.y;
        smoothAnimations$rs_z = model.rightSleeve.z;
        smoothAnimations$la_x = model.leftArm.x;
        smoothAnimations$la_y = model.leftArm.y;
        smoothAnimations$la_z = model.leftArm.z;
        smoothAnimations$ls_x = model.leftSleeve.x;
        smoothAnimations$ls_y = model.leftSleeve.y;
        smoothAnimations$ls_z = model.leftSleeve.z;
        smoothAnimations$rl_x = model.rightLeg.x;
        smoothAnimations$rl_y = model.rightLeg.y;
        smoothAnimations$rl_z = model.rightLeg.z;
        smoothAnimations$rp_x = model.rightPants.x;
        smoothAnimations$rp_y = model.rightPants.y;
        smoothAnimations$rp_z = model.rightPants.z;
        smoothAnimations$ll_x = model.leftLeg.x;
        smoothAnimations$ll_y = model.leftLeg.y;
        smoothAnimations$ll_z = model.leftLeg.z;
        smoothAnimations$lp_x = model.leftPants.x;
        smoothAnimations$lp_y = model.leftPants.y;
        smoothAnimations$lp_z = model.leftPants.z;
    }

    @Unique
    private void smoothAnimations$restorePositions(PlayerModel model) {
        model.head.x = smoothAnimations$head_x;
        model.head.y = smoothAnimations$head_y;
        model.head.z = smoothAnimations$head_z;
        model.hat.x = smoothAnimations$hat_x;
        model.hat.y = smoothAnimations$hat_y;
        model.hat.z = smoothAnimations$hat_z;
        model.body.x = smoothAnimations$body_x;
        model.body.y = smoothAnimations$body_y;
        model.body.z = smoothAnimations$body_z;
        model.jacket.x = smoothAnimations$jkt_x;
        model.jacket.y = smoothAnimations$jkt_y;
        model.jacket.z = smoothAnimations$jkt_z;
        model.rightArm.x = smoothAnimations$ra_x;
        model.rightArm.y = smoothAnimations$ra_y;
        model.rightArm.z = smoothAnimations$ra_z;
        model.rightSleeve.x = smoothAnimations$rs_x;
        model.rightSleeve.y = smoothAnimations$rs_y;
        model.rightSleeve.z = smoothAnimations$rs_z;
        model.leftArm.x = smoothAnimations$la_x;
        model.leftArm.y = smoothAnimations$la_y;
        model.leftArm.z = smoothAnimations$la_z;
        model.leftSleeve.x = smoothAnimations$ls_x;
        model.leftSleeve.y = smoothAnimations$ls_y;
        model.leftSleeve.z = smoothAnimations$ls_z;
        model.rightLeg.x = smoothAnimations$rl_x;
        model.rightLeg.y = smoothAnimations$rl_y;
        model.rightLeg.z = smoothAnimations$rl_z;
        model.rightPants.x = smoothAnimations$rp_x;
        model.rightPants.y = smoothAnimations$rp_y;
        model.rightPants.z = smoothAnimations$rp_z;
        model.leftLeg.x = smoothAnimations$ll_x;
        model.leftLeg.y = smoothAnimations$ll_y;
        model.leftLeg.z = smoothAnimations$ll_z;
        model.leftPants.x = smoothAnimations$lp_x;
        model.leftPants.y = smoothAnimations$lp_y;
        model.leftPants.z = smoothAnimations$lp_z;
    }

    @Unique
    private static void smoothAnimations$resetRotations(PlayerModel model) {
        smoothAnimations$zeroPart(model.head);
        smoothAnimations$zeroPart(model.body);
        smoothAnimations$zeroPart(model.jacket);
        smoothAnimations$zeroPart(model.rightArm);
        smoothAnimations$zeroPart(model.rightSleeve);
        smoothAnimations$zeroPart(model.leftArm);
        smoothAnimations$zeroPart(model.leftSleeve);
        smoothAnimations$zeroPart(model.rightLeg);
        smoothAnimations$zeroPart(model.rightPants);
        smoothAnimations$zeroPart(model.leftLeg);
        smoothAnimations$zeroPart(model.leftPants);
    }

    @Unique
    private static void smoothAnimations$zeroPart(ModelPart part) {
        part.xRot = 0f;
        part.yRot = 0f;
        part.zRot = 0f;
    }
}
