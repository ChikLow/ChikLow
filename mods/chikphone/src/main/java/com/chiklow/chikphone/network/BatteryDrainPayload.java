package com.chiklow.chikphone.network;

import com.chiklow.chikphone.ChikPhone;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/**
 * Client -> server request to spend battery charge. The client UI is the only thing that knows
 * an app was actually used, but the item damage has to change on the server to be persisted.
 */
public record BatteryDrainPayload(int amount) implements CustomPayload {
    public static final CustomPayload.Id<BatteryDrainPayload> ID =
            new CustomPayload.Id<>(ChikPhone.id("battery_drain"));

    public static final PacketCodec<RegistryByteBuf, BatteryDrainPayload> CODEC =
            PacketCodecs.VAR_INT.xmap(BatteryDrainPayload::new, BatteryDrainPayload::amount).cast();

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
