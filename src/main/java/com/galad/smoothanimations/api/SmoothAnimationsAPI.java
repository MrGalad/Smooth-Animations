package com.galad.smoothanimations.api;

import com.galad.smoothanimations.anim.AnimationController;
import com.galad.smoothanimations.network.NetworkHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Public API for the SmoothAnimations mod.
 *
 * <p>This is the only class other mods need to import.
 * All networking is handled internally — no packets, no channel registration,
 * no {@code @EventBusSubscriber} required in your mod.
 *
 * <h2>Two sides, same API shape</h2>
 * <ul>
 *   <li><b>Global</b> methods take a {@link ServerPlayer} and send the command
 *       to all clients tracking that player (including the player themselves).
 *       Call these from server-side event handlers.</li>
 *   <li><b>Local</b> methods take any {@link Player} and execute immediately
 *       on the current client only.  Call these from {@code Dist.CLIENT} code
 *       such as client tick events or key-binding handlers.</li>
 * </ul>
 *
 * <h2>Quick start</h2>
 * <pre>{@code
 * // ── SERVER-SIDE ───────────────────────────────────────────────────────────
 *
 * // Start an animation with a 200 ms blend-in
 * SmoothAnimationsAPI.playGlobal(serverPlayer, "roll", true, 200);
 *
 * // Crossfade: current animation blends out while new one blends in
 * SmoothAnimationsAPI.queueGlobal(serverPlayer, "hover", true, 300, 300);
 *
 * // Fade out and return to idle
 * SmoothAnimationsAPI.stopGlobal(serverPlayer, 300);
 *
 * // Phase control (multi-phase .smanim files only)
 * SmoothAnimationsAPI.advancePhaseGlobal(serverPlayer);         // next phase
 * SmoothAnimationsAPI.setPhaseGlobal(serverPlayer, "hold");     // jump to phase
 *
 * // Bone overrides — set arm rotation absolutely, every tick
 * SmoothAnimationsAPI.setBoneOverrideGlobal(serverPlayer, "right_arm", "rotX", -45f);
 * SmoothAnimationsAPI.clearAllBoneOverridesGlobal(serverPlayer); // reset
 *
 * // ── CLIENT-SIDE ──────────────────────────────────────────────────────────
 *
 * SmoothAnimationsAPI.playLocal(player,  "roll",  true, 200);
 * SmoothAnimationsAPI.queueLocal(player, "hover", true, 300, 300);
 * SmoothAnimationsAPI.stopLocal(player, 300);
 * SmoothAnimationsAPI.advancePhaseLocal(player);
 * SmoothAnimationsAPI.setPhaseLocal(player, "release");
 * SmoothAnimationsAPI.setBoneOverrideLocal(player, "right_arm", "rotX", -45f);
 * SmoothAnimationsAPI.clearAllBoneOverridesLocal(player);
 * }</pre>
 */
public final class SmoothAnimationsAPI {

    private SmoothAnimationsAPI() {}

    /**
     * Immediately starts an animation on all clients tracking {@code player}.
     * Replaces whatever is currently playing with no crossfade.
     * Use {@link #queueGlobal} for a smooth transition.
     *
     * @param player       Must be a {@link ServerPlayer} (server-side call only).
     * @param animationId  The {@code name:} field from the {@code .smanim} file.
     * @param blockVanilla {@code true} to suppress vanilla arm/leg swing animations.
     * @param blendInMs    Milliseconds for the blend weight to ramp 0 → 1. {@code 0} = instant.
     */
    public static void playGlobal(Player player, String animationId,
                                  boolean blockVanilla, int blendInMs) {
        if (player instanceof ServerPlayer sp) {
            NetworkHandler.broadcastPlay(sp, animationId, blockVanilla, blendInMs, null, false);
        }
    }

    /**
     * Crossfades to a new animation on all clients tracking {@code player}.
     *
     * <p>The current animation blends <em>out</em> over {@code blendOutMs} while the new
     * animation blends <em>in</em> over {@code blendInMs} — simultaneously.
     * Bones travel directly between the two poses with no pop or snap.
     *
     * @param blendOutMs Milliseconds for the current animation to fade to weight 0.
     *                   Typically the same as {@code blendInMs}.
     */
    public static void queueGlobal(Player player, String animationId,
                                   boolean blockVanilla, int blendInMs, int blendOutMs) {
        if (player instanceof ServerPlayer sp) {
            NetworkHandler.broadcastQueue(sp, animationId, blockVanilla, blendInMs, null, false, blendOutMs);
        }
    }

    /**
     * Blends out and stops the current animation on all clients tracking {@code player}.
     *
     * @param blendOutMs Milliseconds to fade. {@code 0} = instant stop.
     */
    public static void stopGlobal(Player player, int blendOutMs) {
        if (player instanceof ServerPlayer sp) {
            NetworkHandler.broadcastStop(sp, blendOutMs);
        }
    }

    /**
     * Advances the active multi-phase animation to its next phase on all clients
     * tracking {@code player}.
     *
     * <p>If the animation is on its last phase, it automatically blends out (300 ms)
     * and returns to idle. Has no effect if the current animation has no phases.
     */
    public static void advancePhaseGlobal(Player player) {
        if (player instanceof ServerPlayer sp) {
            NetworkHandler.broadcastAdvancePhase(sp);
        }
    }

    /**
     * Jumps the active multi-phase animation to a specific named phase on all clients
     * tracking {@code player}.
     *
     * <p>The phase clock resets so the new phase plays from its beginning.
     * Has no effect if no phase with that name exists in the current animation.
     *
     * @param phaseName Exact name as written after {@code phase:} in the {@code .smanim} file
     *                  (e.g. {@code "hold"}, {@code "release"}).
     */
    public static void setPhaseGlobal(Player player, String phaseName) {
        if (player instanceof ServerPlayer sp) {
            NetworkHandler.broadcastSetPhase(sp, phaseName);
        }
    }

    /**
     * Sets a real-time absolute override on one bone channel for all clients
     * tracking {@code player}.
     *
     * <p>The override is applied every render frame, <em>after</em> vanilla poses and
     * all animation scripts, so it always wins. Call this every server tick to drive a
     * bone toward a moving target.
     *
     * @param bone    Bone name: {@code "right_arm"}, {@code "left_arm"}, {@code "head"}, etc.
     * @param channel {@code "rotX"} / {@code "rotY"} / {@code "rotZ"} in degrees,
     *                or {@code "posX"} / {@code "posY"} / {@code "posZ"} in model units.
     * @param value   Absolute value for the channel.
     */
    public static void setBoneOverrideGlobal(Player player, String bone, String channel, float value) {
        if (player instanceof ServerPlayer sp) {
            NetworkHandler.broadcastSetBoneOverride(sp, bone, channel, value);
        }
    }

    /**
     * Removes the override for a single bone channel on all clients tracking {@code player}.
     * The channel returns to being driven by vanilla poses and animations.
     */
    public static void clearBoneOverrideGlobal(Player player, String bone, String channel) {
        if (player instanceof ServerPlayer sp) {
            NetworkHandler.broadcastClearBoneOverride(sp, bone, channel);
        }
    }

    /**
     * Removes all real-time bone overrides for {@code player} on all nearby clients.
     * Full control of every bone channel returns to vanilla + animations.
     */
    public static void clearAllBoneOverridesGlobal(Player player) {
        if (player instanceof ServerPlayer sp) {
            NetworkHandler.broadcastClearAllBoneOverrides(sp);
        }
    }

    /**
     * Immediately starts an animation on this client only (no crossfade).
     * Must be called from {@code Dist.CLIENT} code.
     */
    public static void playLocal(Player player, String animationId,
                                 boolean blockVanilla, int blendInMs) {
        AnimationController.INSTANCE.startAnimation(
                player.getUUID(), animationId, blockVanilla, blendInMs);
    }

    /**
     * Crossfades to a new animation on this client only.
     * Must be called from {@code Dist.CLIENT} code.
     */
    public static void queueLocal(Player player, String animationId,
                                  boolean blockVanilla, int blendInMs, int blendOutMs) {
        AnimationController.INSTANCE.queueAnimation(
                player.getUUID(), animationId, blockVanilla, blendInMs, null, false, blendOutMs);
    }

    /**
     * Stops the current animation on this client only.
     * Must be called from {@code Dist.CLIENT} code.
     *
     * @param blendOutMs Fade duration in ms. {@code 0} = instant.
     */
    public static void stopLocal(Player player, int blendOutMs) {
        AnimationController.INSTANCE.stopAnimation(player.getUUID(), blendOutMs);
    }

    /**
     * Advances the active multi-phase animation to its next phase on this client only.
     * Must be called from {@code Dist.CLIENT} code.
     */
    public static void advancePhaseLocal(Player player) {
        AnimationController.INSTANCE.advancePhase(player.getUUID());
    }

    /**
     * Jumps the active multi-phase animation to a named phase on this client only.
     * Must be called from {@code Dist.CLIENT} code.
     *
     * @param phaseName Exact name as written after {@code phase:} in the {@code .smanim} file.
     */
    public static void setPhaseLocal(Player player, String phaseName) {
        AnimationController.INSTANCE.setPhase(player.getUUID(), phaseName);
    }

    /**
     * Sets a real-time absolute override on one bone channel on this client only.
     * Must be called from {@code Dist.CLIENT} code.
     *
     * @param bone    Bone name (e.g. {@code "right_arm"}).
     * @param channel {@code "rotX"}/{@code "rotY"}/{@code "rotZ"} or
     *                {@code "posX"}/{@code "posY"}/{@code "posZ"}.
     * @param value   Degrees (rotation) or model units (position).
     */
    public static void setBoneOverrideLocal(Player player, String bone, String channel, float value) {
        AnimationController.INSTANCE.setBoneOverride(player.getUUID(), bone, channel, value);
    }

    /**
     * Removes the override for one bone channel on this client only.
     * Must be called from {@code Dist.CLIENT} code.
     */
    public static void clearBoneOverrideLocal(Player player, String bone, String channel) {
        AnimationController.INSTANCE.clearBoneOverride(player.getUUID(), bone, channel);
    }

    /**
     * Removes all bone overrides for a player on this client only.
     * Must be called from {@code Dist.CLIENT} code.
     */
    public static void clearAllBoneOverridesLocal(Player player) {
        AnimationController.INSTANCE.clearAllBoneOverrides(player.getUUID());
    }
    // Legacy overloads (kept for backward compatibility)

    /** @deprecated Use {@link #playGlobal(Player, String, boolean, int)} */
    @Deprecated public static void playGlobal(Player p, String id, boolean bv, int bi, Float h, boolean eb) { playGlobal(p, id, bv, bi); }
    /** @deprecated Use {@link #playGlobal(Player, String, boolean, int)} */
    @Deprecated public static void playGlobal(Player p, String id, boolean bv, int bi, Float h) { playGlobal(p, id, bv, bi); }
    /** @deprecated Use {@link #playGlobal(Player, String, boolean, int)} */
    @Deprecated public static void playGlobal(Player p, String id) { playGlobal(p, id, false, 0); }
    /** @deprecated Use {@link #queueGlobal(Player, String, boolean, int, int)} */
    @Deprecated public static void queueGlobal(Player p, String id, boolean bv, int bi, Float h, boolean eb, int bo) { queueGlobal(p, id, bv, bi, bo); }
    /** @deprecated Use {@link #stopGlobal(Player, int)} */
    @Deprecated public static void stopGlobal(Player p) { stopGlobal(p, 0); }
    /** @deprecated Use {@link #playLocal(Player, String, boolean, int)} */
    @Deprecated public static void playLocal(Player p, String id, boolean bv, int bi, Float h, boolean eb) { playLocal(p, id, bv, bi); }
    /** @deprecated Use {@link #playLocal(Player, String, boolean, int)} */
    @Deprecated public static void playLocal(Player p, String id, boolean bv, int bi, Float h) { playLocal(p, id, bv, bi); }
    /** @deprecated Use {@link #playLocal(Player, String, boolean, int)} */
    @Deprecated public static void playLocal(Player p, String id) { playLocal(p, id, false, 0); }
    /** @deprecated Use {@link #queueLocal(Player, String, boolean, int, int)} */
    @Deprecated public static void queueLocal(Player p, String id, boolean bv, int bi, Float h, boolean eb, int bo) { queueLocal(p, id, bv, bi, bo); }
    /** @deprecated Use {@link #stopLocal(Player, int)} */
    @Deprecated public static void stopLocal(Player p) { stopLocal(p, 0); }
}
