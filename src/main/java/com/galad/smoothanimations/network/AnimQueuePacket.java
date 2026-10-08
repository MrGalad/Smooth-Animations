package com.galad.smoothanimations.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;
import java.util.UUID;

public record AnimQueuePacket(
        UUID            playerId,
        String          animationId,
        boolean         blockVanilla,
        int             blendInMs,
        Optional<Float> holdAtTick,
        boolean         enableBanking,
        int             blendOutMs
) implements CustomPacketPayload {

    public static final Type<AnimQueuePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("smoothanimations", "queue_anim")
    );

    public static final StreamCodec<FriendlyByteBuf, AnimQueuePacket> STREAM_CODEC =
            StreamCodec.of(AnimQueuePacket::encode, AnimQueuePacket::decode);

    private static void encode(FriendlyByteBuf buf, AnimQueuePacket pkt) {
        buf.writeUUID(pkt.playerId());
        buf.writeUtf(pkt.animationId());
        buf.writeBoolean(pkt.blockVanilla());
        buf.writeVarInt(pkt.blendInMs());
        buf.writeBoolean(pkt.holdAtTick().isPresent());
        pkt.holdAtTick().ifPresent(buf::writeFloat);
        buf.writeBoolean(pkt.enableBanking());
        buf.writeVarInt(pkt.blendOutMs());
    }

    private static AnimQueuePacket decode(FriendlyByteBuf buf) {
        UUID            playerId      = buf.readUUID();
        String          animationId   = buf.readUtf();
        boolean         blockVanilla  = buf.readBoolean();
        int             blendInMs     = buf.readVarInt();
        Optional<Float> holdAtTick    = buf.readBoolean() ? Optional.of(buf.readFloat()) : Optional.empty();
        boolean         enableBanking = buf.readBoolean();
        int             blendOutMs    = buf.readVarInt();
        return new AnimQueuePacket(playerId, animationId, blockVanilla, blendInMs,
                holdAtTick, enableBanking, blendOutMs);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
