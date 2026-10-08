package com.galad.smoothanimations.network;

import com.galad.smoothanimations.anim.AnimationController;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.Optional;

public final class NetworkHandler {

    private NetworkHandler() {}

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(NetworkHandler::onRegisterPayloads);
    }

    private static void onRegisterPayloads(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar reg = event.registrar("1");

        reg.playToClient(AnimPacket.TYPE,              AnimPacket.STREAM_CODEC,              NetworkHandler::handlePlay);
        reg.playToClient(AnimQueuePacket.TYPE,         AnimQueuePacket.STREAM_CODEC,         NetworkHandler::handleQueue);
        reg.playToClient(AnimStopPacket.TYPE,          AnimStopPacket.STREAM_CODEC,          NetworkHandler::handleStop);
        reg.playToClient(AnimPhasePacket.TYPE,         AnimPhasePacket.STREAM_CODEC,         NetworkHandler::handlePhase);
        reg.playToClient(AnimBoneOverridePacket.TYPE,  AnimBoneOverridePacket.STREAM_CODEC,  NetworkHandler::handleBoneOverride);
        reg.playToClient(AnimClearOverridesPacket.TYPE,AnimClearOverridesPacket.STREAM_CODEC,NetworkHandler::handleClearOverrides);
    }

    private static void handlePlay(AnimPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() ->
            AnimationController.INSTANCE.startAnimation(
                pkt.playerId(), pkt.animationId(), pkt.blockVanilla(), pkt.blendInMs(),
                pkt.holdAtTick().orElse(null), pkt.enableBanking()
            )
        );
    }

    private static void handleQueue(AnimQueuePacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() ->
            AnimationController.INSTANCE.queueAnimation(
                pkt.playerId(), pkt.animationId(), pkt.blockVanilla(), pkt.blendInMs(),
                pkt.holdAtTick().orElse(null), pkt.enableBanking(), pkt.blendOutMs()
            )
        );
    }

    private static void handleStop(AnimStopPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() ->
            AnimationController.INSTANCE.stopAnimation(pkt.playerId(), pkt.blendOutMs())
        );
    }

    private static void handlePhase(AnimPhasePacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (pkt.isAdvance()) {
                AnimationController.INSTANCE.advancePhase(pkt.playerId());
            } else {
                AnimationController.INSTANCE.setPhase(pkt.playerId(), pkt.phaseName());
            }
        });
    }

    private static void handleBoneOverride(AnimBoneOverridePacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (pkt.clear()) {
                AnimationController.INSTANCE.clearBoneOverride(pkt.playerId(), pkt.bone(), pkt.channel());
            } else {
                AnimationController.INSTANCE.setBoneOverride(pkt.playerId(), pkt.bone(), pkt.channel(), pkt.value());
            }
        });
    }

    private static void handleClearOverrides(AnimClearOverridesPacket pkt, IPayloadContext ctx) {
        ctx.enqueueWork(() ->
            AnimationController.INSTANCE.clearAllBoneOverrides(pkt.playerId())
        );
    }
    // These send to all clients that are tracking the target player including the player themselves.

    public static void broadcastPlay(ServerPlayer target, String animationId,
                                     boolean blockVanilla, int blendInMs,
                                     Float holdAtTick, boolean enableBanking) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(target,
            new AnimPacket(target.getUUID(), animationId, blockVanilla, blendInMs,
                Optional.ofNullable(holdAtTick), enableBanking));
    }

    public static void broadcastQueue(ServerPlayer target, String animationId,
                                      boolean blockVanilla, int blendInMs,
                                      Float holdAtTick, boolean enableBanking, int blendOutMs) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(target,
            new AnimQueuePacket(target.getUUID(), animationId, blockVanilla, blendInMs,
                Optional.ofNullable(holdAtTick), enableBanking, blendOutMs));
    }

    public static void broadcastStop(ServerPlayer target, int blendOutMs) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(target,
            new AnimStopPacket(target.getUUID(), blendOutMs));
    }

    public static void broadcastAdvancePhase(ServerPlayer target) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(target,
            new AnimPhasePacket(target.getUUID(), null));
    }

    public static void broadcastSetPhase(ServerPlayer target, String phaseName) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(target,
            new AnimPhasePacket(target.getUUID(), phaseName));
    }

    public static void broadcastSetBoneOverride(ServerPlayer target,
                                                String bone, String channel, float value) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(target,
            new AnimBoneOverridePacket(target.getUUID(), bone, channel, value, false));
    }

    public static void broadcastClearBoneOverride(ServerPlayer target,
                                                  String bone, String channel) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(target,
            new AnimBoneOverridePacket(target.getUUID(), bone, channel, 0f, true));
    }

    public static void broadcastClearAllBoneOverrides(ServerPlayer target) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(target,
            new AnimClearOverridesPacket(target.getUUID()));
    }
}
