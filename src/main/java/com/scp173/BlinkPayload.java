package com.scp173;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record BlinkPayload(int ticks) implements CustomPayload {
    public static final CustomPayload.Id<BlinkPayload> ID = new CustomPayload.Id<>(Scp173Mod.id("blink"));
    public static final PacketCodec<RegistryByteBuf, BlinkPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, BlinkPayload::ticks, BlinkPayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
