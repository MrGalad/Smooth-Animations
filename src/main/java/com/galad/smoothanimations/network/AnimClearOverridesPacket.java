package com.galad.smoothanimations.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public record AnimClearOverridesPacket(UUID playerId) implements CustomPacketPayload {

    public static final Type<AnimClearOverridesPacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("smoothanimations", "clear_overrides")
    );

    public static final StreamCodec<FriendlyByteBuf, AnimClearOverridesPacket> STREAM_CODEC =
            StreamCodec.composite(
                    StreamCodec.<FriendlyByteBuf, UUID>of(
                            (buf, uuid) -> buf.writeUUID(uuid),
                            buf         -> buf.readUUID()
                    ),
                    AnimClearOverridesPacket::playerId,
                    AnimClearOverridesPacket::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
