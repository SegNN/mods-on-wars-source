package dev.mcsrts.net;

import dev.mcsrts.fort.FortType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public record FortPlanView(
        int id,
        FortType type,
        List<BlockPos> footprints,
        int builtCount,
        int totalCount
) {
    public boolean isComplete() {
        return this.builtCount >= this.totalCount;
    }

    static void write(FriendlyByteBuf buf, FortPlanView plan) {
        buf.writeVarInt(plan.id);
        buf.writeEnum(plan.type);
        buf.writeVarInt(plan.footprints.size());
        plan.footprints.forEach(buf::writeBlockPos);
        buf.writeVarInt(plan.builtCount);
        buf.writeVarInt(plan.totalCount);
    }

    static FortPlanView read(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        FortType type = buf.readEnum(FortType.class);
        int count = buf.readVarInt();
        List<BlockPos> footprints = new ArrayList<>(Math.min(count, 256));
        for (int i = 0; i < count; i++) {
            footprints.add(buf.readBlockPos());
        }
        return new FortPlanView(id, type, footprints, buf.readVarInt(), buf.readVarInt());
    }
}
