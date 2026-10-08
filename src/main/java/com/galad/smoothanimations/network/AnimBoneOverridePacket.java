package com.galad.smoothanimations.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public record AnimBoneOverridePacket(
        UUID    playerId,
        String  bone,
        String  channel,
        float   value,
        boolean clear
) implements CustomPacketPayload {

    public static final Type<AnimBoneOverridePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("smoothanimations", "bone_override")
    );

    public static final StreamCodec<FriendlyByteBuf, AnimBoneOverridePacket> STREAM_CODEC =
            StreamCodec.of(AnimBoneOverridePacket::encode, AnimBoneOverridePacket::decode);

    private static void encode(FriendlyByteBuf buf, AnimBoneOverridePacket pkt) {
        buf.writeUUID(pkt.playerId());
        buf.writeUtf(pkt.bone());
        buf.writeUtf(pkt.channel());
        buf.writeFloat(pkt.value());
        buf.writeBoolean(pkt.clear());
    }

    private static AnimBoneOverridePacket decode(FriendlyByteBuf buf) {
        UUID    playerId = buf.readUUID();
        String  bone     = buf.readUtf();
        String  channel  = buf.readUtf();
        float   value    = buf.readFloat();
        boolean clear    = buf.readBoolean();
        return new AnimBoneOverridePacket(playerId, bone, channel, value, clear);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
