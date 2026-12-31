package com.galad.smoothanimations.anim;

import com.galad.smoothanimations.SmoothAnimations;
import com.galad.smoothanimations.client.FirstPersonCameraMode;
import com.galad.smoothanimations.smanim.SmanimBoneOp;
import com.galad.smoothanimations.smanim.SmanimContext;
import com.galad.smoothanimations.smanim.SmanimPhase;
import com.galad.smoothanimations.smanim.SmanimScript;
import com.galad.smoothanimations.smanim.SmanimRuntimeMetadata;
import com.galad.smoothanimations.smanim.SmanimRuntimeMetadataRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import com.galad.smoothanimations.smanim.FirstPersonPose;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.util.Mth;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AnimationController {

    public static final AnimationController INSTANCE = new AnimationController();

    private final ConcurrentHashMap<UUID, AnimationState> active = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, AnimationState> outgoing = new ConcurrentHashMap<>();

    private final ConcurrentHashMap<UUID, float[]> smoothMotion = new ConcurrentHashMap<>();

    private final ConcurrentHashMap<UUID, ConcurrentHashMap<String, Float>> boneOverrides =
            new ConcurrentHashMap<>();

    private AnimationController() {
    }

    public void startAnimation(UUID playerId, String animationId,
                               boolean blockVanilla, int blendInMs) {
        if (AnimationRegistry.INSTANCE.get(animationId).isEmpty()) {
            SmoothAnimations.LOGGER.warn("[SmoothAnimations] Unknown animation '{}'", animationId);
            return;
        }
        outgoing.remove(playerId);
        active.put(playerId, new AnimationState(animationId, blockVanilla, blendInMs));
        smoothMotion.computeIfAbsent(playerId, k -> new float[10]);
    }

    public void startAnimation(UUID playerId, String animationId,
                               boolean blockVanilla, int blendInMs,
                               @SuppressWarnings("unused") Float holdAtTick,
                               @SuppressWarnings("unused") boolean enableBanking) {
        startAnimation(playerId, animationId, blockVanilla, blendInMs);
    }

    public void queueAnimation(UUID playerId, String animationId,
                               boolean blockVanilla, int blendInMs,
                               @SuppressWarnings("unused") Float holdAtTick,
                               @SuppressWarnings("unused") boolean enableBanking,
                               int blendOutMs) {
        if (AnimationRegistry.INSTANCE.get(animationId).isEmpty()) {
            SmoothAnimations.LOGGER.warn("[SmoothAnimations] Unknown animation '{}'", animationId);
            return;
        }

        AnimationState current = active.get(playerId);

        if (current == null || current.finished) {
            startAnimation(playerId, animationId, blockVanilla, blendInMs);
            return;
        }

        outgoing.remove(playerId);
        outgoing.put(playerId, current);
        current.triggerBlendOut(blendOutMs);

        active.put(playerId, new AnimationState(animationId, blockVanilla, blendInMs));
        smoothMotion.computeIfAbsent(playerId, k -> new float[10]);
    }

    public void stopAnimation(UUID playerId, int blendOutMs) {
        AnimationState state = active.get(playerId);
        if (state == null) return;
        if (blendOutMs <= 0) {
            active.remove(playerId);
            outgoing.remove(playerId);
            smoothMotion.remove(playerId);
        } else {
            state.triggerBlendOut(blendOutMs);
        }
    }

    public void stopAnimation(UUID playerId) {
        stopAnimation(playerId, 0);
    }

    public void advancePhase(UUID playerId) {
        AnimationState state = active.get(playerId);
        if (state == null || state.finished) return;
        SmanimScript script = AnimationRegistry.INSTANCE.get(state.animationId).orElse(null);
        if (script == null || !script.isPhased()) return;
        state.advancePhase(script.phases().size());
    }

    public void setPhase(UUID playerId, String phaseName) {
        AnimationState state = active.get(playerId);
        if (state == null || state.finished) return;
        SmanimScript script = AnimationRegistry.INSTANCE.get(state.animationId).orElse(null);
        if (script == null || !script.isPhased()) return;
        List<SmanimPhase> phases = script.phases();
        for (int i = 0; i < phases.size(); i++) {
            if (phases.get(i).name().equals(phaseName)) {
                state.setPhase(i, phases.size());
                return;
            }
        }
        SmoothAnimations.LOGGER.warn(
                "[SmoothAnimations] setPhase: phase '{}' not found in '{}'",
                phaseName, state.animationId);
    }

    public void setBoneOverride(UUID playerId, String bone, String channel, float value) {
        boneOverrides
                .computeIfAbsent(playerId, k -> new ConcurrentHashMap<>())
                .put(bone.toLowerCase() + ":" + channel, value);
    }

    public void clearBoneOverride(UUID playerId, String bone, String channel) {
        ConcurrentHashMap<String, Float> m = boneOverrides.get(playerId);
        if (m != null) m.remove(bone.toLowerCase() + ":" + channel);
    }

    public void clearAllBoneOverrides(UUID playerId) {
        boneOverrides.remove(playerId);
    }

    private static boolean hasFirstPersonAnimation(AnimationState activeState, AnimationState outgoingState) {
        return isFirstPersonScript(activeState) || isFirstPersonScript(outgoingState);
    }

    private static boolean isFirstPersonScript(AnimationState state) {
        return state != null && !state.finished
                && AnimationRegistry.INSTANCE.get(state.animationId)
                .map(SmanimScript::firstPersonCamera).orElse(false);
    }

    private static boolean shouldShowLeftArm(AnimationState activeState,
                                             AnimationState outgoingState) {
        AnimationState state = isFirstPersonScript(activeState) ? activeState
                : (isFirstPersonScript(outgoingState) ? outgoingState : null);
        return state == null || AnimationRegistry.INSTANCE.get(state.animationId)
                .map(SmanimScript::showLeftArm).orElse(true);
    }

    private static boolean isFirstPersonView() {
        Minecraft minecraft = Minecraft.getInstance();
        return FirstPersonCameraMode.isForced()
                || FirstPersonCameraMode.isManualOverride()
                || minecraft.options.getCameraType() == CameraType.FIRST_PERSON;
    }

    private static boolean isRenderable(AnimationState state) {
        return state != null && !state.finished && state.currentWeight() > 0f;
    }

    public boolean hasActiveAnimation(UUID playerId) {
        AnimationState s = active.get(playerId);
        return s != null && !s.finished;
    }

    public boolean shouldUseFirstPersonModelView(UUID playerId) {
        AnimationState current = active.get(playerId);
        if (current != null && !current.finished
                && AnimationRegistry.INSTANCE.get(current.animationId)
                .map(SmanimScript::firstPersonCamera).orElse(false)) {
            return true;
        }
        AnimationState previous = outgoing.get(playerId);
        return previous != null && !previous.finished
                && AnimationRegistry.INSTANCE.get(previous.animationId)
                .map(SmanimScript::firstPersonCamera).orElse(false);
    }

    public String getCurrentPhaseName(UUID playerId) {
        AnimationState state = active.get(playerId);
        if (state == null || state.finished) return null;
        SmanimScript script = AnimationRegistry.INSTANCE.get(state.animationId).orElse(null);
        if (script == null || !script.isPhased()) return null;
        int idx = state.getCurrentPhaseIndex();
        List<SmanimPhase> phases = script.phases();
        return (idx < phases.size()) ? phases.get(idx).name() : null;
    }

    public boolean shouldBlockVanilla(UUID playerId) {
        AnimationState a = active.get(playerId);
        AnimationState o = outgoing.get(playerId);
        boolean aBlocks = a != null && !a.finished && a.blockVanilla && a.currentWeight() > 0f;
        boolean oBlocks = o != null && !o.finished && o.blockVanilla && o.currentWeight() > 0f;
        return aBlocks || oBlocks;
    }

    public void applyFirstPersonAnimations(ModelPart arm, ModelPart sleeve,
                                           AbstractClientPlayer player,
                                           String armBone) {
        UUID uid = player.getUUID();
        AnimationState activeState = active.get(uid);
        AnimationState outgoingState = outgoing.get(uid);
        if (activeState == null && outgoingState == null) return;

        maybeTriggerAutomaticReturn(activeState);
        maybeTriggerAutomaticReturn(outgoingState);

        float[] m = updateMotion(uid, player);


        if (hasFirstPersonLimbAnimation(outgoingState, armBone)
                || hasFirstPersonLimbAnimation(activeState, armBone)) {
            zeroPart(arm);
        }

        if (armBone.equalsIgnoreCase("left_arm")
                && hasFirstPersonAnimation(activeState, outgoingState)
                && !shouldShowLeftArm(activeState, outgoingState)) {
            arm.visible = false;
        }

        if (outgoingState != null) {
            float w = outgoingState.currentWeight();
            if (w <= 0f || outgoingState.finished) {
                outgoing.remove(uid);
            } else {
                SmanimScript script = AnimationRegistry.INSTANCE.get(outgoingState.animationId).orElse(null);
                if (script != null) {
                    applyScript(script, outgoingState, arm, sleeve,
                            new SmanimContext(w, m[0], m[1], m[2], m[3], m[4], m[5], m[6], m[7]), armBone);
                }
            }
        }

        if (activeState != null) {
            float w = activeState.currentWeight();
            if (w <= 0f && (activeState.isBlendingOut() || activeState.finished)) {
                active.remove(uid);
            } else if (!activeState.finished) {
                SmanimScript script = AnimationRegistry.INSTANCE.get(activeState.animationId).orElse(null);
                if (script != null) {
                    applyScript(script, activeState, arm, sleeve,
                            new SmanimContext(w, m[0], m[1], m[2], m[3], m[4], m[5], m[6], m[7]), armBone);
                }
            }
        }
        // slim arm fix test
        if (String.valueOf(player.getSkin().model()).equalsIgnoreCase("SLIM")) {
            if ("right_arm".equalsIgnoreCase(armBone)) arm.x -= 0.5F;
            else arm.x += 0.5F;
        }

        ConcurrentHashMap<String, Float> overrides = boneOverrides.get(uid);
        if (overrides != null && !overrides.isEmpty()) {
            for (Map.Entry<String, Float> entry : overrides.entrySet()) {
                String key = entry.getKey();
                int colon = key.indexOf(':');
                if (colon < 0) continue;
                String bone = key.substring(0, colon);
                if (!bone.equalsIgnoreCase(armBone)
                        && !bone.replace("_", "").equalsIgnoreCase(armBone.replace("_", ""))) {
                    continue;
                }
                SmanimBoneOp.applyAbsolute(arm, sleeve, key.substring(colon + 1), entry.getValue());
            }
        }
    }

    public void applyFirstPersonModelPose(ModelPart armPart,
                                          ModelPart sleevePart,
                                          AbstractClientPlayer player,
                                          HumanoidArm arm) {
        UUID uid = player.getUUID();
        AnimationState activeState = active.get(uid);
        AnimationState outgoingState = outgoing.get(uid);
        if (activeState == null && outgoingState == null) return;
        float[] m = updateMotion(uid, player);

        String armBone = arm == HumanoidArm.LEFT ? "left_arm" : "right_arm";
        FirstPersonPose pose = FirstPersonPose.ZERO;
        if (outgoingState != null && !outgoingState.finished) {
            SmanimScript script = AnimationRegistry.INSTANCE
                    .get(outgoingState.animationId).orElse(null);
            if (script != null) {
                float w = outgoingState.currentWeight();
                pose = pose.add(evaluateFirstPerson(script, outgoingState,
                        new SmanimContext(w, m[0], m[1], m[2], m[3], m[4], m[5], m[6], m[7]), armBone));
            }
        }
        if (activeState != null && !activeState.finished) {
            SmanimScript script = AnimationRegistry.INSTANCE
                    .get(activeState.animationId).orElse(null);
            if (script != null) {
                float w = activeState.currentWeight();
                pose = pose.add(evaluateFirstPerson(script, activeState,
                        new SmanimContext(w, m[0], m[1], m[2], m[3], m[4], m[5], m[6], m[7]), armBone));
            }
        }

        if (hasFirstPersonLimbAnimation(outgoingState, armBone)
                || hasFirstPersonLimbAnimation(activeState, armBone)) {
            zeroPart(armPart);
        }
        if (hasFirstPersonAnimation(activeState, outgoingState)) {
            pose = pose.add(new FirstPersonPose(0.0F, 0.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        }
        SmanimBoneOp.applyDirect(armPart, null, "posX", pose.posX());
        SmanimBoneOp.applyDirect(armPart, null, "posY", pose.posY());
        SmanimBoneOp.applyDirect(armPart, null, "posZ", pose.posZ());
        SmanimBoneOp.applyDirect(armPart, null, "rotX", pose.rotX());
        SmanimBoneOp.applyDirect(armPart, null, "rotY", pose.rotY());
        SmanimBoneOp.applyDirect(armPart, null, "rotZ", pose.rotZ());
    }

    private static FirstPersonPose evaluateFirstPerson(SmanimScript script,
                                                       AnimationState state,
                                                       SmanimContext ctx,
                                                       String armBone) {
        if (script.isPhased()) {
            int index = state.getCurrentPhaseIndex();
            if (index >= script.phases().size()) return FirstPersonPose.ZERO;
            var phase = script.phases().get(index);
            return script.evaluateFirstPersonPhase(index, ctx,
                    state.getPhasePlaybackTime(phase.duration(), phase.loop()), armBone);
        }
        return script.evaluateFirstPerson(ctx,
                state.getPlaybackTime(script.duration(), script.loop()), armBone);
    }

    private static void zeroPart(ModelPart part) {
        if (part == null) return;
        part.xRot = 0f;
        part.yRot = 0f;
        part.zRot = 0f;
    }

    private static void maybeTriggerAutomaticReturn(AnimationState state) {
        if (state == null || state.finished || state.isBlendingOut()) return;
        SmanimScript script = AnimationRegistry.INSTANCE.get(state.animationId).orElse(null);
        if (script == null || !script.isKeyframed() || script.loop() || script.isPhased()) return;
        if (state.isReturnComplete(script.duration())) {
            state.triggerBlendOut(script.returnTicks() * 50);
        }
    }

    public void applyAnimations(PlayerModel model, AbstractClientPlayer player) {
        UUID uid = player.getUUID();

        AnimationState activeState = active.get(uid);
        AnimationState outgoingState = outgoing.get(uid);
        if (activeState == null && outgoingState == null) return;

        maybeTriggerAutomaticReturn(activeState);
        maybeTriggerAutomaticReturn(outgoingState);
        if (!isRenderable(activeState) && !isRenderable(outgoingState)) return;

        float[] m = updateMotion(uid, player);

        resetAnimatedModelParts(model, activeState, outgoingState);

        float totalWeight = 0f;

        if (outgoingState != null) {
            float w = outgoingState.currentWeight();
            if (w <= 0f || outgoingState.finished) {
                outgoing.remove(uid);
            } else {
                SmanimScript script = AnimationRegistry.INSTANCE.get(outgoingState.animationId).orElse(null);
                if (script != null) {
                    SmanimContext ctx = new SmanimContext(w, m[0], m[1], m[2], m[3], m[4], m[5], m[6], m[7]);
                    applyScript(script, outgoingState, model, ctx);
                }
                totalWeight += w;
            }
        }

        if (activeState != null) {
            float w = activeState.currentWeight();
            if (w <= 0f && (activeState.isBlendingOut() || activeState.finished)) {
                active.remove(uid);
                if (!outgoing.containsKey(uid)) smoothMotion.remove(uid);
            } else if (!activeState.finished) {
                SmanimScript script = AnimationRegistry.INSTANCE.get(activeState.animationId).orElse(null);
                if (script != null) {
                    SmanimContext ctx = new SmanimContext(w, m[0], m[1], m[2], m[3], m[4], m[5], m[6], m[7]);
                    applyScript(script, activeState, model, ctx);
                }
                totalWeight += w;
            }
        }

        if (FirstPersonCameraMode.isForced()
                && hasFirstPersonAnimation(activeState, outgoingState)) {
            model.rightArm.y += 2.0F;
            model.rightArm.y -= 4.0F;
            model.leftArm.y += 2.0F;
            model.leftArm.y -= 4.0F;
            if (!shouldShowLeftArm(activeState, outgoingState)) {
                model.leftArm.visible = false;
            }
        }

        if (isRenderable(activeState) || isRenderable(outgoingState)) {
            float strafe = Mth.clamp(m[0], -1f, 1f);
            float forward = Mth.clamp(m[1], -1f, 1f);
            float movementMomentum = m[7];
            SmanimRuntimeMetadata movementModifiers = activeState == null
                    ? SmanimRuntimeMetadata.DEFAULT
                    : SmanimRuntimeMetadataRegistry.get(activeState.animationId);
            float adStrafeScale = movementModifiers.adStrafe();
            float wsStrafeScale = movementModifiers.wsStrafe();
            float weight = totalWeight > 0f ? Math.min(1f, totalWeight) : 1f;
            float bankScale = 7f;
            float yawScale = 2f;
            float bank = (float) Math.toRadians(Mth.clamp(m[8] * bankScale * adStrafeScale, -bankScale, bankScale)) * weight;
            float wholeBodyPitch = (float) Math.toRadians(
                    Mth.clamp(movementMomentum * 14f * wsStrafeScale, -12f, 12f)) * weight;
            float yaw = (float) Math.toRadians(Mth.clamp(strafe * yawScale + forward * 2f, -7f, 7f)) * weight;
            rotateWholeSelection(model, wholeBodyPitch, yaw, bank);
            applyLateralArmSwing(model, strafe * adStrafeScale, weight);
            moveWholeSelection(model, m[9] * Math.max(Math.abs(adStrafeScale), Math.abs(wsStrafeScale)));
        }

        float hw = Math.min(1f, totalWeight);
        if (hw > 0f) {
            float headYawDegrees = Mth.clamp(m[2] * 0.65f, -25f, 25f);
            float headPitchDegrees = Mth.clamp(m[3] * 0.45f, -15f, 15f);
            float headYaw = (float) Math.toRadians(headYawDegrees) * hw;
            float headPitch = (float) Math.toRadians(headPitchDegrees) * hw;
            if (model.head != null) {
                model.head.yRot += headYaw;
                model.head.xRot += headPitch;
            }
        }

        ConcurrentHashMap<String, Float> overrides = boneOverrides.get(uid);
        if (overrides != null && !overrides.isEmpty()) {
            for (Map.Entry<String, Float> entry : overrides.entrySet()) {
                String key = entry.getKey();
                int colon = key.indexOf(':');
                if (colon < 0) continue;
                String bone = key.substring(0, colon);
                String channel = key.substring(colon + 1);
                SmanimBoneOp.applyAbsolute(model, bone, channel, entry.getValue());
            }
        }

        if (Minecraft.getInstance().player == player
                && FirstPersonCameraMode.isForced()) {
            model.rightSleeve.visible = false;
            model.leftSleeve.visible = false;
        }

    }

    private static void resetAnimatedModelParts(PlayerModel model,
                                                AnimationState activeState,
                                                AnimationState outgoingState) {
        if (outgoingState != null && outgoingState.isBlendingOut()) return;
        if (hasModelLimbAnimation(activeState, outgoingState, "head")) {
            zeroPart(model.head);
        }
        if (hasModelLimbAnimation(activeState, outgoingState, "body")) {
            zeroPart(model.body);
            zeroPart(model.jacket);
        }
        if (hasModelLimbAnimation(activeState, outgoingState, "right_arm")) {
            zeroPart(model.rightArm);
            zeroPart(model.rightSleeve);
        }
        if (hasModelLimbAnimation(activeState, outgoingState, "left_arm")) {
            zeroPart(model.leftArm);
            zeroPart(model.leftSleeve);
        }
        if (hasModelLimbAnimation(activeState, outgoingState, "right_leg")) {
            zeroPart(model.rightLeg);
            zeroPart(model.rightPants);
        }
        if (hasModelLimbAnimation(activeState, outgoingState, "left_leg")) {
            zeroPart(model.leftLeg);
            zeroPart(model.leftPants);
        }
    }

    private static boolean hasModelLimbAnimation(AnimationState activeState,
                                             AnimationState outgoingState,
                                             String bone) {
        return hasModelBoneAnimation(activeState, bone) || hasModelBoneAnimation(outgoingState, bone);
    }

    private static boolean hasModelBoneAnimation(AnimationState state, String bone) {
        if (state == null || state.finished) return false;
        SmanimScript script = AnimationRegistry.INSTANCE.get(state.animationId).orElse(null);
        return script != null && script.animatesBone(bone);
    }

    private static boolean hasFirstPersonLimbAnimation(AnimationState state, String armBone) {
        if (state == null || state.finished) return false;
        SmanimScript script = AnimationRegistry.INSTANCE.get(state.animationId).orElse(null);
        return script != null && script.animatesFirstPersonBone(armBone);
    }

    private void applyScript(SmanimScript script, AnimationState state,
                             PlayerModel model, SmanimContext ctx) {
        applyScript(script, state, model, ctx, null);
    }

    private void applyScript(SmanimScript script, AnimationState state,
                             ModelPart arm, ModelPart sleeve,
                             SmanimContext ctx, String onlyBone) {
        if (script.isPhased()) {
            List<SmanimPhase> phases = script.phases();
            int idx = state.getCurrentPhaseIndex();
            if (idx < phases.size()) {
                SmanimPhase phase = phases.get(idx);
                float t = state.getPhasePlaybackTime(phase.duration(), phase.loop());
                script.applyPhase(idx, arm, sleeve, ctx, t, onlyBone);
                if (!phase.loop() && phase.duration() > 0f
                        && state.isPhaseComplete(phase.duration())
                        && !state.isBlendingOut()
                        && idx < phases.size() - 1) {
                    state.advancePhase(phases.size());
                }
            }
        } else if (script.isKeyframed()) {
            float t = state.getPlaybackTime(script.duration(), script.loop());
            script.applyFirstPerson(arm, sleeve, ctx, t, onlyBone);
        } else {
            script.applyFirstPerson(arm, sleeve, ctx, 0f, onlyBone);
        }
    }

    private void applyScript(SmanimScript script, AnimationState state,
                             PlayerModel model, SmanimContext ctx,
                             String onlyBone) {
        if (script.isPhased()) {
            List<SmanimPhase> phases = script.phases();
            int idx = state.getCurrentPhaseIndex();
            if (idx < phases.size()) {
                SmanimPhase phase = phases.get(idx);
                float t = state.getPhasePlaybackTime(phase.duration(), phase.loop());
                if (onlyBone == null) {
                    script.applyPhase(idx, model, ctx, t);
                } else {
                    script.applyPhase(idx, model, ctx, t, onlyBone);
                }
                if (!phase.loop()
                        && phase.duration() > 0f
                        && state.isPhaseComplete(phase.duration())
                        && !state.isBlendingOut()
                        && idx < phases.size() - 1) {
                    state.advancePhase(phases.size());
                }
            }
        } else if (script.isKeyframed()) {
            float t = state.getPlaybackTime(script.duration(), script.loop());
            if (onlyBone == null) {
                script.apply(model, ctx, t);
            } else {
                script.applyFirstPerson(model, ctx, t, onlyBone);
            }
        } else {
            if (onlyBone == null) script.apply(model, ctx);
            else script.applyFirstPerson(model, ctx, 0f, onlyBone);
        }
    }

    private float[] updateMotion(UUID uid, AbstractClientPlayer player) {
        float[] m = smoothMotion.computeIfAbsent(uid, k -> new float[10]);
        float oldStrafe = m[0];
        float oldForward = m[1];
        m[2] = Mth.lerp(0.18f, m[2], Mth.wrapDegrees(player.getYRot() - player.yBodyRot));
        m[3] = Mth.lerp(0.18f, m[3], player.getXRot());
        double yawRadians = Math.toRadians(player.yBodyRot);
        float cosa = (float) Math.cos(yawRadians);
        float sina = (float) Math.sin(yawRadians);
        var velocity = player.getDeltaMovement();
        float localStrafe = (float) (velocity.x * cosa + velocity.z * sina);
        float localForward = (float) (velocity.z * cosa - velocity.x * sina);
        float strafeTarget = Math.abs(player.xxa) > 0.01f
                ? curvedSigned(localStrafe / 0.35f) : 0f;
        float forwardTarget = Math.abs(player.zza) > 0.01f
                ? curvedSigned(localForward / 0.35f) : 0f;
        m[0] = dampAsymmetric(m[0], strafeTarget, 0.28f, 0.025f);
        m[1] = dampAsymmetric(m[1], forwardTarget, 0.10f, 0.025f);
        m[4] = Mth.lerp(0.22f, m[4], (m[0] - oldStrafe) * 8f);
        m[5] = Mth.lerp(0.22f, m[5], (m[1] - oldForward) * 8f);
        m[6] = Mth.lerp(0.18f, m[6], Mth.wrapDegrees(m[2] - player.getYRot() + player.yBodyRot));
        m[7] = dampAsymmetric(m[7], forwardTarget, 0.08f, 0.025f);
        m[8] = dampAsymmetric(m[8], m[0], 0.34f, 0.035f);
        float flightActivity = Math.max(Math.abs(m[0]), Math.abs(m[7]));
        float wobbleTarget = (float) Math.sin(player.tickCount * 0.15708f)
                * flightActivity * 0.35f;
        m[9] = Mth.lerp(0.16f, m[9], wobbleTarget);
        return m;
    }

    private static float curvedSigned(float value) {
        float x = Mth.clamp(value, -1f, 1f);
        float magnitude = Math.abs(x);
        float curve = (float) ((Math.sin((magnitude * 2f - 1f) * Math.PI / 2f) + 1f) / 2f);
        return Math.copySign(curve, x);
    }

    private static float dampAsymmetric(float current, float target, float attack, float release) {
        float factor = Math.abs(target) > Math.abs(current) ? attack : release;
        return Mth.lerp(factor, current, target);
    }

    private static void addLean(ModelPart part, float zRot, float yRot) {
        if (part != null) {
            part.zRot += zRot;
            part.yRot += yRot;
        }
    }

    private static void addPitch(ModelPart part, float xRot) {
        if (part != null) part.xRot += xRot;
    }

    private static void applyLateralArmSwing(PlayerModel model, float strafe, float weight) {
        float swing = (float) Math.toRadians(strafe * 6f) * weight;
        if (model.leftArm != null) model.leftArm.zRot += swing;
        if (model.leftSleeve != null) model.leftSleeve.zRot += swing;
        if (model.rightArm != null) model.rightArm.zRot -= swing;
        if (model.rightSleeve != null) model.rightSleeve.zRot -= swing;
        if (model.leftLeg != null) model.leftLeg.zRot += swing * 0.65f;
        if (model.rightLeg != null) model.rightLeg.zRot -= swing * 0.65f;
    }

    private static void moveWholeSelection(PlayerModel model, float yOffset) {
        ModelPart[] parts = {
                model.head,
                model.body, model.jacket,
                model.leftArm, model.leftSleeve,
                model.rightArm, model.rightSleeve,
                model.leftLeg, model.leftPants,
                model.rightLeg, model.rightPants
        };
        for (ModelPart part : parts) {
            if (part != null) part.y += yOffset;
        }
    }

    private static void rotateWholeSelection(PlayerModel model, float pitch, float yaw, float roll) {
        float pivotX = model.body.x;
        float pivotY = model.body.y;
        float pivotZ = model.body.z;
        ModelPart[] parts = {
                model.head,
                model.body, model.jacket,
                model.leftArm, model.leftSleeve,
                model.rightArm, model.rightSleeve,
                model.leftLeg, model.leftPants,
                model.rightLeg, model.rightPants
        };
        for (ModelPart part : parts) {
            if (part == null) continue;
            if (part != model.body) {
                float dx = part.x - pivotX;
                float dy = part.y - pivotY;
                float dz = part.z - pivotZ;
                float[] rotated = rotatePoint(dx, dy, dz, pitch, yaw, roll);
                part.x = pivotX + rotated[0];
                part.y = pivotY + rotated[1];
                part.z = pivotZ + rotated[2];
            }
            part.xRot += pitch;
            part.yRot += yaw;
            part.zRot += roll;
        }
    }

    private static float[] rotatePoint(float x, float y, float z,
                                       float pitch, float yaw, float roll) {
        float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
        float x1 = x * cy + z * sy;
        float z1 = -x * sy + z * cy;
        float cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
        float y2 = y * cp - z1 * sp;
        float z2 = y * sp + z1 * cp;
        float cr = (float) Math.cos(roll), sr = (float) Math.sin(roll);
        return new float[]{x1 * cr - y2 * sr, x1 * sr + y2 * cr, z2};
    }
}
