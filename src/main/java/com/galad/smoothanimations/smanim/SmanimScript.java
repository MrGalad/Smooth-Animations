package com.galad.smoothanimations.smanim;

import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class SmanimScript {

    private final String             name;
    private final boolean            blockVanilla;
    private final boolean            firstPersonCamera;
    private final int                returnTicks;
    private final boolean            showLeftArm;
    private final List<SmanimBoneOp> ops;
    private final boolean                   keyframed;
    private final boolean                   loop;
    private final float                     duration;
    private final List<SmanimKeyframeBlock> keyframes;
    private final List<SmanimKeyframeBlock> firstPersonKeyframes;
    private final List<SmanimPhase> phases;

    private SmanimScript(
            String name, boolean blockVanilla, boolean firstPersonCamera,
            int returnTicks, boolean showLeftArm, List<SmanimBoneOp> ops,
            boolean keyframed, boolean loop, float duration,
            List<SmanimKeyframeBlock> keyframes,
            List<SmanimKeyframeBlock> firstPersonKeyframes,
            List<SmanimPhase> phases) {
        this.name         = name;
        this.blockVanilla = blockVanilla;
        this.firstPersonCamera = firstPersonCamera;
        this.returnTicks = Math.max(0, returnTicks);
        this.showLeftArm = showLeftArm;
        this.ops          = ops;
        this.keyframed    = keyframed;
        this.loop         = loop;
        this.duration     = duration;
        this.keyframes            = keyframes;
        this.firstPersonKeyframes = firstPersonKeyframes;
        this.phases               = phases;
    }

    public static SmanimScript legacy(String name, boolean blockVanilla, List<SmanimBoneOp> ops) {
        return legacy(name, blockVanilla, ops, false, 5, true);
    }

    public static SmanimScript legacy(String name, boolean blockVanilla,
                                     List<SmanimBoneOp> ops,
                                     boolean firstPersonCamera,
                                     int returnTicks,
                                     boolean showLeftArm) {
        return new SmanimScript(name, blockVanilla, firstPersonCamera, returnTicks, showLeftArm, ops,
                false, false, 0f,
                Collections.emptyList(), Collections.emptyList(), Collections.emptyList());
    }

    public static SmanimScript keyframed(String name, boolean blockVanilla,
                                         boolean loop, float duration,
                                         List<SmanimKeyframeBlock> keyframes) {
        return keyframed(name, blockVanilla, loop, duration, keyframes, Collections.emptyList());
    }

    public static SmanimScript keyframed(String name, boolean blockVanilla,
                                         boolean loop, float duration,
                                         List<SmanimKeyframeBlock> keyframes,
                                         List<SmanimKeyframeBlock> firstPersonKeyframes) {
        return new SmanimScript(name, blockVanilla, false, 5, true, Collections.emptyList(),
                true, loop, duration, keyframes, firstPersonKeyframes, Collections.emptyList());
    }

    public static SmanimScript keyframed(String name, boolean blockVanilla,
                                         boolean loop, float duration,
                                         List<SmanimKeyframeBlock> keyframes,
                                         List<SmanimKeyframeBlock> firstPersonKeyframes,
                                         boolean firstPersonCamera) {
        return keyframed(name, blockVanilla, loop, duration, keyframes,
                firstPersonKeyframes, firstPersonCamera, 5, true);
    }

    public static SmanimScript keyframed(String name, boolean blockVanilla,
                                         boolean loop, float duration,
                                         List<SmanimKeyframeBlock> keyframes,
                                         List<SmanimKeyframeBlock> firstPersonKeyframes,
                                         boolean firstPersonCamera,
                                         int returnTicks,
                                         boolean showLeftArm) {
        return new SmanimScript(name, blockVanilla, firstPersonCamera, returnTicks, showLeftArm,
                Collections.emptyList(), true, loop, duration,
                keyframes, firstPersonKeyframes, Collections.emptyList());
    }

    public static SmanimScript phased(String name, boolean blockVanilla,
                                      List<SmanimPhase> phases) {
        return phased(name, blockVanilla, phases, false, 5, true);
    }

    public static SmanimScript phased(String name, boolean blockVanilla,
                                      List<SmanimPhase> phases,
                                      boolean firstPersonCamera,
                                      int returnTicks,
                                      boolean showLeftArm) {
        return new SmanimScript(name, blockVanilla, firstPersonCamera, returnTicks, showLeftArm,
                Collections.emptyList(),
                true, false, 0f,
                Collections.emptyList(), Collections.emptyList(), phases);
    }

    public String  name()         { return name; }
    public boolean blockVanilla() { return blockVanilla; }
    public boolean firstPersonCamera() { return firstPersonCamera; }
    public boolean showLeftArm() { return showLeftArm; }
    public int returnTicks() { return returnTicks; }
    public boolean isKeyframed()  { return keyframed; }
    public boolean loop()         { return loop; }
    public float   duration()     { return duration; }
    public boolean isPhased()     { return !phases.isEmpty(); }

    public List<SmanimPhase> phases() { return phases; }

    public List<SmanimKeyframeBlock> firstPersonKeyframes() { return firstPersonKeyframes; }

    public boolean animatesBone(String bone) {
        if (isPhased()) {
            return phases.stream().anyMatch(phase -> containsBone(phase.keyframes(), bone));
        }
        if (!keyframed) {
            return ops.stream().anyMatch(op -> sameBone(op.bone(), bone));
        }
        return containsBone(keyframes, bone);
    }

    public boolean animatesFirstPersonBone(String bone) {
        if (isPhased()) {
            return phases.stream().anyMatch(phase -> containsBone(phase.keyframes(), bone));
        }
        if (!keyframed) {
            return ops.stream().anyMatch(op -> sameBone(op.bone(), bone));
        }
        List<SmanimKeyframeBlock> track = firstPersonKeyframes.isEmpty()
                ? keyframes : firstPersonKeyframes;
        return containsBone(track, bone);
    }

    private static boolean containsBone(List<SmanimKeyframeBlock> track, String bone) {
        return track.stream().anyMatch(block -> block.boneChannels().keySet().stream()
                .anyMatch(candidate -> sameBone(candidate, bone)));
    }

    public void apply(PlayerModel model, SmanimContext ctx) {
        if (keyframed) return;
        for (SmanimBoneOp op : ops) {
            op.apply(model, ctx);
        }
    }

    public void apply(PlayerModel model, SmanimContext ctx, float animTime) {
        if (!keyframed) {
            apply(model, ctx);
            return;
        }
        applyKeyframes(keyframes, model, ctx, animTime);
    }

    public void applyPhase(int phaseIndex, PlayerModel model,
                           SmanimContext ctx, float animTime) {
        applyPhase(phaseIndex, model, ctx, animTime, null);
    }

    public void applyPhase(int phaseIndex, PlayerModel model,
                           SmanimContext ctx, float animTime, String onlyBone) {
        if (phaseIndex < 0 || phaseIndex >= phases.size()) return;
        applyKeyframes(phases.get(phaseIndex).keyframes(), model, ctx, animTime, onlyBone);
    }

    public void applyPhase(int phaseIndex, ModelPart arm, ModelPart sleeve,
                           SmanimContext ctx, float animTime, String onlyBone) {
        if (phaseIndex < 0 || phaseIndex >= phases.size()) return;
        applyKeyframes(phases.get(phaseIndex).keyframes(), null,
                arm, sleeve, ctx, animTime, onlyBone);
    }

    public void applyFirstPerson(PlayerModel model, SmanimContext ctx,
                                 float animTime, String armBone) {
        if (!keyframed) {
            for (SmanimBoneOp op : ops) {
                if (sameBone(op.bone(), armBone)) op.apply(model, ctx);
            }
            return;
        }
        List<SmanimKeyframeBlock> track = firstPersonKeyframes.isEmpty()
                ? keyframes : firstPersonKeyframes;
        applyKeyframes(track, model, null, null, ctx, animTime, armBone);
    }

    public void applyFirstPerson(ModelPart arm, ModelPart sleeve,
                                 SmanimContext ctx, float animTime,
                                 String armBone) {
        if (!keyframed) {
            for (SmanimBoneOp op : ops) {
                if (sameBone(op.bone(), armBone)) op.apply(arm, sleeve, ctx);
            }
            return;
        }
        List<SmanimKeyframeBlock> track = firstPersonKeyframes.isEmpty()
                ? keyframes : firstPersonKeyframes;
        applyKeyframes(track, null, arm, sleeve, ctx, animTime, armBone);
    }

    public FirstPersonPose evaluateFirstPerson(SmanimContext ctx,
                                               float animTime, String armBone) {
        if (isPhased()) return FirstPersonPose.ZERO;
        if (!keyframed) return evaluateLegacyFirstPerson(ctx, armBone);
        boolean explicitFirstPersonTrack = !firstPersonKeyframes.isEmpty();
        List<SmanimKeyframeBlock> track = explicitFirstPersonTrack
                ? firstPersonKeyframes : keyframes;
        return evaluateTrack(track, ctx, animTime, armBone, true);
    }

    public FirstPersonPose evaluateFirstPersonPhase(int phaseIndex,
                                                    SmanimContext ctx,
                                                    float animTime,
                                                    String armBone) {
        if (phaseIndex < 0 || phaseIndex >= phases.size()) return FirstPersonPose.ZERO;
        return evaluateTrack(phases.get(phaseIndex).keyframes(), ctx, animTime, armBone, true);
    }

    private FirstPersonPose evaluateLegacyFirstPerson(SmanimContext ctx, String armBone) {
        float px = 0f, py = 0f, pz = 0f, rx = 0f, ry = 0f, rz = 0f;
        for (SmanimBoneOp op : ops) {
            if (!sameBone(op.bone(), armBone)) continue;
            float value = op.expr().eval(ctx);
            if (op.op() == '-') value = -value;
            switch (op.channel()) {
                case "posX" -> px += value;
                case "posY" -> py += value;
                case "posZ" -> pz += value;
                case "rotX" -> rx += value;
                case "rotY" -> ry += value;
                case "rotZ" -> rz += value;
            }
        }
        float w = ctx.get(SmanimContext.D0);
        return new FirstPersonPose(px * w, py * w, pz * w,
                rx * w, ry * w, rz * w);
    }

    private static FirstPersonPose evaluateTrack(List<SmanimKeyframeBlock> track,
                                                 SmanimContext ctx,
                                                 float animTime,
                                                 String onlyBone,
                                                 boolean includePosition) {
        if (track.isEmpty()) return FirstPersonPose.ZERO;
        float d0 = ctx.get(SmanimContext.D0);
        if (d0 <= 0f) return FirstPersonPose.ZERO;

        SmanimKeyframeBlock lower = track.get(0);
        SmanimKeyframeBlock upper = null;
        for (SmanimKeyframeBlock block : track) {
            if (block.time() <= animTime) lower = block;
            else { upper = block; break; }
        }

        float px = 0f, py = 0f, pz = 0f, rx = 0f, ry = 0f, rz = 0f;
        Map<String, Float> lowerCh = lower.boneChannels()
                .getOrDefault(onlyBone, Collections.emptyMap());
        Map<String, Float> upperCh = upper == null
                ? Collections.emptyMap()
                : upper.boneChannels().getOrDefault(onlyBone, Collections.emptyMap());

        Set<String> channels = new LinkedHashSet<>(lowerCh.keySet());
        channels.addAll(upperCh.keySet());
        for (String channel : channels) {
            float a = lowerCh.getOrDefault(channel, 0f);
            float b = upperCh.isEmpty() ? a : upperCh.getOrDefault(channel, 0f);
            float value;
            if (upper == null || lower.time() >= upper.time()) value = a;
            else {
                float t = Math.clamp((animTime - lower.time())
                        / (upper.time() - lower.time()), 0f, 1f);
                value = a + (b - a) * t;
            }
            switch (channel) {
                case "posX" -> { if (includePosition) px += value; }
                case "posY" -> { if (includePosition) py += value; }
                case "posZ" -> { if (includePosition) pz += value; }
                case "rotX" -> rx += value;
                case "rotY" -> ry += value;
                case "rotZ" -> rz += value;
            }
        }
        return new FirstPersonPose(px * d0, py * d0, pz * d0,
                rx * d0, ry * d0, rz * d0);
    }

    private static void applyKeyframes(List<SmanimKeyframeBlock> keyframes,
                                       PlayerModel model,
                                       SmanimContext ctx, float animTime) {
        applyKeyframes(keyframes, model, null, null, ctx, animTime, null);
    }

    private static void applyKeyframes(List<SmanimKeyframeBlock> keyframes,
                                       PlayerModel model,
                                       SmanimContext ctx, float animTime,
                                       String onlyBone) {
        applyKeyframes(keyframes, model, null, null, ctx, animTime, onlyBone);
    }

    private static void applyKeyframes(List<SmanimKeyframeBlock> keyframes,
                                       PlayerModel model,
                                       ModelPart exactArm,
                                       ModelPart exactSleeve,
                                       SmanimContext ctx, float animTime,
                                       String onlyBone) {
        if (keyframes.isEmpty()) return;

        float d0 = ctx.get(SmanimContext.D0);
        if (d0 <= 0f) return;

        SmanimKeyframeBlock lower = keyframes.get(0);
        SmanimKeyframeBlock upper = null;

        for (SmanimKeyframeBlock block : keyframes) {
            if (block.time() <= animTime) {
                lower = block;
            } else {
                upper = block;
                break;
            }
        }

        Set<String> bones = new LinkedHashSet<>(lower.boneChannels().keySet());
        if (upper != null) bones.addAll(upper.boneChannels().keySet());

        for (String bone : bones) {
            if (onlyBone != null && !sameBone(bone, onlyBone)) continue;

            Map<String, Float> lowerCh = lower.boneChannels().getOrDefault(bone, Collections.emptyMap());
            Map<String, Float> upperCh = upper != null
                    ? upper.boneChannels().getOrDefault(bone, Collections.emptyMap())
                    : Collections.emptyMap();

            Set<String> channels = new LinkedHashSet<>(lowerCh.keySet());
            channels.addAll(upperCh.keySet());

            for (String channel : channels) {
                float valA = lowerCh.getOrDefault(channel, 0f);
                float valB = upperCh.isEmpty() ? valA : upperCh.getOrDefault(channel, 0f);

                float interpolated;
                if (upper == null || lower.time() >= upper.time()) {
                    interpolated = valA;
                } else {
                    float t = (animTime - lower.time()) / (upper.time() - lower.time());
                    t = Math.clamp(t, 0f, 1f);
                    interpolated = valA + (valB - valA) * t;
                }

                if (exactArm != null) {
                    SmanimBoneOp.applyDirect(exactArm, exactSleeve, channel, interpolated * d0);
                } else {
                    SmanimBoneOp.applyDirect(model, bone, channel, interpolated * d0);
                }
            }
        }
    }

    private static boolean sameBone(String a, String b) {
        return a.equalsIgnoreCase(b)
                || a.replace("_", "").equalsIgnoreCase(b.replace("_", ""));
    }
}
