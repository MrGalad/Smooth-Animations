package com.galad.smoothanimations.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public record AnimPhasePacket(UUID playerId, String phaseName) implements CustomPacketPayload {

    private static final String ADVANCE_SENTINEL = "";

    public static final Type<AnimPhasePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("smoothanimations", "anim_phase")
    );

    public static final StreamCodec<FriendlyByteBuf, AnimPhasePacket> STREAM_CODEC =
            StreamCodec.of(AnimPhasePacket::encode, AnimPhasePacket::decode);

    public boolean isAdvance() { return phaseName == null || phaseName.isEmpty(); }

    private static void encode(FriendlyByteBuf buf, AnimPhasePacket pkt) {
        buf.writeUUID(pkt.playerId());
        buf.writeUtf(pkt.phaseName() == null ? ADVANCE_SENTINEL : pkt.phaseName());
    }

    private static AnimPhasePacket decode(FriendlyByteBuf buf) {
        UUID   playerId  = buf.readUUID();
        String name      = buf.readUtf();
        return new AnimPhasePacket(playerId, name.isEmpty() ? null : name);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
