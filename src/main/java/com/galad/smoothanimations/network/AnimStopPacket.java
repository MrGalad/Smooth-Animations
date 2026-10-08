package com.galad.smoothanimations.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public record AnimStopPacket(UUID playerId, int blendOutMs)
        implements CustomPacketPayload {

    public static final Type<AnimStopPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("smoothanimations", "stop_anim")
    );

    public static final StreamCodec<FriendlyByteBuf, AnimStopPacket> STREAM_CODEC =
            StreamCodec.composite(
                    StreamCodec.<FriendlyByteBuf, UUID>of(
                            (buf, uuid) -> buf.writeUUID(uuid),
                            buf         -> buf.readUUID()
                    ),
                    AnimStopPacket::playerId,

                    ByteBufCodecs.VAR_INT,
                    AnimStopPacket::blendOutMs,

                    AnimStopPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
