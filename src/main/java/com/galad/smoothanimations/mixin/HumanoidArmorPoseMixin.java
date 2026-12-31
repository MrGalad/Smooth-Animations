package com.galad.smoothanimations.mixin;

import com.galad.smoothanimations.anim.AnimationController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidArmorPoseMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("RETURN"))
    private void smoothAnimations$followPlayerAnimation(HumanoidRenderState state, CallbackInfo ci) {
        HumanoidModel<?> self = (HumanoidModel<?>) (Object) this;
        if (self instanceof PlayerModel || !(state instanceof AvatarRenderState avatar)) return;

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        Entity entity = minecraft.level.getEntity(avatar.id);
        if (!(entity instanceof AbstractClientPlayer player)) return;
        if (!AnimationController.INSTANCE.hasActiveAnimation(player.getUUID())) return;
        Object playerRenderer = minecraft.getEntityRenderDispatcher().getRenderer(player);
        if (!(playerRenderer instanceof AvatarRenderer<?> renderer)) return;

        PlayerModel source = renderer.getModel();
        self.head.loadPose(source.head.storePose());
        self.body.loadPose(source.body.storePose());
        self.rightArm.loadPose(source.rightArm.storePose());
        self.leftArm.loadPose(source.leftArm.storePose());
        self.rightLeg.loadPose(source.rightLeg.storePose());
        self.leftLeg.loadPose(source.leftLeg.storePose());
    }
}
