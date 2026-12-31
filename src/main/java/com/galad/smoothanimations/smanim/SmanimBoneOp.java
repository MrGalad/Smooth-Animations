package com.galad.smoothanimations.smanim;

import com.galad.smoothanimations.SmoothAnimations;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;

public record SmanimBoneOp(String bone, String channel, char op, SmanimExpr expr) {
    public boolean isRotation() {
        return channel.startsWith("rot");
    }

    public void apply(PlayerModel model, SmanimContext ctx) {
        apply(resolveBone(model, bone), null, ctx);
    }

    public void apply(ModelPart primary, ModelPart overlay, SmanimContext ctx) {
        float raw = expr.eval(ctx);
        float value = isRotation() ? (float) Math.toRadians(raw) : raw;
        if (primary != null) applyToChannel(primary, value);
        if (overlay != null) applyToChannel(overlay, value);
    }

    public static void applyDirect(PlayerModel model, String bone, String channel, float value) {
        applyDirect(resolveBone(model, bone), null, channel, value);
    }

    public static void applyDirect(ModelPart primary, ModelPart overlay,
                                   String channel, float value) {
        float applied = channel.startsWith("rot") ? (float) Math.toRadians(value) : value;
        if (primary != null) applyChannelAdditive(primary, channel, applied);
        if (overlay != null) applyChannelAdditive(overlay, channel, applied);
    }

    private static void applyChannelAdditive(ModelPart part, String channel, float value) {
        switch (channel) {
            case "rotX" -> part.xRot += value;
            case "rotY" -> part.yRot += value;
            case "rotZ" -> part.zRot += value;
            case "posX" -> part.x += value;
            case "posY" -> part.y += value;
            case "posZ" -> part.z += value;
        }
    }

    public static void applyAbsolute(PlayerModel model, String bone, String channel, float value) {
        applyAbsolute(resolveBone(model, bone), null, channel, value);
    }

    public static void applyAbsolute(ModelPart primary, ModelPart overlay,
                                     String channel, float value) {
        float applied = channel.startsWith("rot") ? (float) Math.toRadians(value) : value;
        if (primary != null) applyChannelAbsolute(primary, channel, applied);
        if (overlay != null) applyChannelAbsolute(overlay, channel, applied);
    }

    private static void applyChannelAbsolute(ModelPart part, String channel, float value) {
        switch (channel) {
            case "rotX" -> part.xRot = value;
            case "rotY" -> part.yRot = value;
            case "rotZ" -> part.zRot = value;
            case "posX" -> part.x = value;
            case "posY" -> part.y = value;
            case "posZ" -> part.z = value;
        }
    }

    private void applyToChannel(ModelPart part, float value) {
        switch (channel) {
            case "rotX" -> {
                if (op == '+') part.xRot += value;
                else if (op == '-') part.xRot -= value;
                else part.xRot = value;
            }
            case "rotY" -> {
                if (op == '+') part.yRot += value;
                else if (op == '-') part.yRot -= value;
                else part.yRot = value;
            }
            case "rotZ" -> {
                if (op == '+') part.zRot += value;
                else if (op == '-') part.zRot -= value;
                else part.zRot = value;
            }
            case "posX" -> {
                if (op == '+') part.x += value;
                else if (op == '-') part.x -= value;
                else part.x = value;
            }
            case "posY" -> {
                if (op == '+') part.y += value;
                else if (op == '-') part.y -= value;
                else part.y = value;
            }
            case "posZ" -> {
                if (op == '+') part.z += value;
                else if (op == '-') part.z -= value;
                else part.z = value;
            }
        }
    }

    static ModelPart resolveBone(PlayerModel model, String bone) {
        return switch (bone.toLowerCase().replace("_", "")) {
            case "head" -> model.head;
            case "body" -> model.body;
            case "jacket" -> model.jacket;
            case "rightarm" -> model.rightArm;
            case "leftarm" -> model.leftArm;
            case "rightsleeve" -> model.rightSleeve;
            case "leftsleeve" -> model.leftSleeve;
            case "rightleg" -> model.rightLeg;
            case "leftleg" -> model.leftLeg;
            case "rightpants" -> model.rightPants;
            case "leftpants" -> model.leftPants;
            default -> {
                SmoothAnimations.LOGGER.warn("[SmoothAnimations] Unknown bone '{}' in script.", bone);
                yield null;
            }
        };
    }
}
