package com.galad.smoothanimations.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;
import java.util.UUID;

public record AnimPacket(
        UUID            playerId,
        String          animationId,
        boolean         blockVanilla,
        int             blendInMs,
        Optional<Float> holdAtTick,
        boolean         enableBanking
) implements CustomPacketPayload {

    public static final Type<AnimPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("smoothanimations", "play_anim")
    );

    public static final StreamCodec<FriendlyByteBuf, AnimPacket> STREAM_CODEC =
            StreamCodec.of(AnimPacket::encode, AnimPacket::decode);

    private static void encode(FriendlyByteBuf buf, AnimPacket pkt) {
        buf.writeUUID(pkt.playerId());
        buf.writeUtf(pkt.animationId());
        buf.writeBoolean(pkt.blockVanilla());
        buf.writeVarInt(pkt.blendInMs());
        buf.writeBoolean(pkt.holdAtTick().isPresent());
        pkt.holdAtTick().ifPresent(buf::writeFloat);
        buf.writeBoolean(pkt.enableBanking());
    }

    private static AnimPacket decode(FriendlyByteBuf buf) {
        UUID            playerId      = buf.readUUID();
        String          animationId   = buf.readUtf();
        boolean         blockVanilla  = buf.readBoolean();
        int             blendInMs     = buf.readVarInt();
        Optional<Float> holdAtTick    = buf.readBoolean() ? Optional.of(buf.readFloat()) : Optional.empty();
        boolean         enableBanking = buf.readBoolean();
        return new AnimPacket(playerId, animationId, blockVanilla, blendInMs,
                holdAtTick, enableBanking);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
