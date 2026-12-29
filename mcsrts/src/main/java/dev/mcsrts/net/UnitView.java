package dev.mcsrts.net;

import dev.mcsrts.SquadType;
import dev.mcsrts.Stances;
import dev.mcsrts.UnitRole;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

public record UnitView(
        int entityId,
        boolean ally,
        UnitRole role,
        int squadId,
        SquadType squadType,
        float health,
        float maxHealth,
        Vec3 pos,
        OrderMode order,
        Vec3 targetPos,
        int attackTargetId,
        List<Vec3> path,
        boolean incapacitated,
        Stances.Stance stance,
        Stances.StanceOrder stanceOrder,
        int ammoPercent
) {
    static void write(FriendlyByteBuf buf, UnitView view) {
        buf.writeVarInt(view.entityId);
        buf.writeBoolean(view.ally);
        buf.writeEnum(view.role);
        buf.writeVarInt(view.squadId);
        buf.writeEnum(view.squadType);
        buf.writeFloat(view.health);
        buf.writeFloat(view.maxHealth);
        writeVec3(buf, view.pos);
        buf.writeEnum(view.order);
        writeVec3(buf, view.targetPos);
        buf.writeVarInt(view.attackTargetId);
        buf.writeVarInt(view.path.size());
        view.path.forEach(pt -> writeVec3(buf, pt));
        buf.writeBoolean(view.incapacitated);
        buf.writeEnum(view.stance);
        buf.writeEnum(view.stanceOrder);
        buf.writeByte(view.ammoPercent);
    }

    static UnitView read(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        boolean ally = buf.readBoolean();
        UnitRole role = buf.readEnum(UnitRole.class);
        int squadId = buf.readVarInt();
        SquadType squadType = buf.readEnum(SquadType.class);
        float health = buf.readFloat();
        float maxHealth = buf.readFloat();
        Vec3 pos = readVec3(buf);
        OrderMode order = buf.readEnum(OrderMode.class);
        Vec3 targetPos = readVec3(buf);
        int attackTargetId = buf.readVarInt();
        int pathCount = buf.readVarInt();
        List<Vec3> path = new ArrayList<>(Math.min(pathCount, 64));
        for (int i = 0; i < pathCount; i++) {
            path.add(readVec3(buf));
        }
        return new UnitView(
                entityId,
                ally,
                role,
                squadId,
                squadType,
                health,
                maxHealth,
                pos,
                order,
                targetPos,
                attackTargetId,
                path,
                buf.readBoolean(),
                buf.readEnum(Stances.Stance.class),
                buf.readEnum(Stances.StanceOrder.class),
                buf.readUnsignedByte()
        );
    }

    static void writeVec3(FriendlyByteBuf buf, Vec3 vec) {
        buf.writeDouble(vec.x);
        buf.writeDouble(vec.y);
        buf.writeDouble(vec.z);
    }

    static Vec3 readVec3(FriendlyByteBuf buf) {
        return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public enum OrderMode {
        FREE,
        MOVE,
        ATTACK,
        HOLD,
        BUILD
    }
}
