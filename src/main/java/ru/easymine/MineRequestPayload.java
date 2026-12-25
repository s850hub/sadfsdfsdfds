package ru.easymine;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.BlockPos;

public record MineRequestPayload(
        BlockPos origin,
        int mode,
        int width,
        int height
) implements CustomPayload {

    public static final Id<MineRequestPayload> ID =
            CustomPayload.id("easymine:mine_request");

    public static final PacketCodec<RegistryByteBuf, MineRequestPayload> CODEC =
            PacketCodec.tuple(
                    BlockPos.PACKET_CODEC, MineRequestPayload::origin,
                    PacketCodecs.VAR_INT, MineRequestPayload::mode,
                    PacketCodecs.VAR_INT, MineRequestPayload::width,
                    PacketCodecs.VAR_INT, MineRequestPayload::height,
                    MineRequestPayload::new
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
