package com.raiiiden.taczadditions.network;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent.Context;

public class MuzzleFlashPacket {
    public final BlockPos pos;
    public final int lightLevel;

    public MuzzleFlashPacket(BlockPos pos, int lightLevel) {
        this.pos = pos;
        this.lightLevel = lightLevel;
    }

    public static void encode(MuzzleFlashPacket msg, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(msg.pos);
        buffer.writeInt(msg.lightLevel);
    }

    public static MuzzleFlashPacket decode(FriendlyByteBuf buffer) {
        return new MuzzleFlashPacket(buffer.readBlockPos(), buffer.readInt());
    }

    public static void handle(MuzzleFlashPacket msg, Supplier<Context> contextSupplier) {
        contextSupplier.get().setPacketHandled(true);
    }
}
