package dev.mcsrts.server;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import dev.mcsrts.ArmorLevel;
import dev.mcsrts.McsRts;
import dev.mcsrts.SquadType;
import dev.mcsrts.Stances;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = McsRts.MOD_ID)
public final class RtsCommands {
    private static final int DEFAULT_ALLY_DIST = 6;
    private static final int DEFAULT_ENEMY_DIST = 45;
    private static final int[] LATERAL_OFFSETS = {0, 11, -11, 22, -22};

    private RtsCommands() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("rts")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("spawn")
                                .then(spawnBranch("ally", true, DEFAULT_ALLY_DIST))
                                .then(spawnBranch("enemy", false, DEFAULT_ENEMY_DIST)))
                        .then(Commands.literal("pve")
                                .then(Commands.literal("start")
                                        .executes(ctx -> Pve.start(ctx.getSource(), Pve.DEFAULT_SQUADS, Pve.DEFAULT_SCORE, true))
                                        .then(Commands.argument("squads", IntegerArgumentType.integer(1, 4))
                                                .executes(ctx -> Pve.start(
                                                        ctx.getSource(),
                                                        IntegerArgumentType.getInteger(ctx, "squads"),
                                                        Pve.DEFAULT_SCORE,
                                                        true))
                                                .then(Commands.argument("score", IntegerArgumentType.integer(20, 5000))
                                                        .executes(ctx -> Pve.start(
                                                                ctx.getSource(),
                                                                IntegerArgumentType.getInteger(ctx, "squads"),
                                                                IntegerArgumentType.getInteger(ctx, "score"),
                                                                true))
                                                        .then(Commands.argument("fortify", BoolArgumentType.bool())
                                                                .executes(ctx -> Pve.start(
                                                                        ctx.getSource(),
                                                                        IntegerArgumentType.getInteger(ctx, "squads"),
                                                                        IntegerArgumentType.getInteger(ctx, "score"),
                                                                        BoolArgumentType.getBool(ctx, "fortify")))))))
                                .then(Commands.literal("stop")
                                        .executes(ctx -> Pve.stop(ctx.getSource())))
                                .then(Commands.literal("status")
                                        .executes(ctx -> Pve.status(ctx.getSource()))))
                        .then(armorBranch())
                        .then(Commands.literal("ammo")
                                .then(Commands.literal("on").executes(ctx -> setAmmoLimited(ctx.getSource(), true)))
                                .then(Commands.literal("off").executes(ctx -> setAmmoLimited(ctx.getSource(), false))))
                        .then(Commands.literal("clear")
                                .executes(ctx -> {
                                    int cleared = Units.clearAll(ctx.getSource().getServer());
                                    ctx.getSource().sendSuccess(
                                            () -> Component.translatable("commands.mcsrts.cleared", cleared), true);
                                    return cleared;
                                })));
    }

    private static int setAmmoLimited(CommandSourceStack source, boolean limited) {
        PveWorldData.get(source.getServer().overworld()).setAmmoLimited(limited);
        source.sendSuccess(
                () -> Component.translatable("commands.mcsrts.ammo." + (limited ? "on" : "off")), false);
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> armorBranch() {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("armor");
        for (ArmorLevel allyLevel : ArmorLevel.values()) {
            LiteralArgumentBuilder<CommandSourceStack> allyNode = Commands.literal(allyLevel.key);
            for (ArmorLevel enemyLevel : ArmorLevel.values()) {
                allyNode.then(Commands.literal(enemyLevel.key).executes(ctx -> {
                    PveWorldData.get(ctx.getSource().getServer().overworld()).setArmors(allyLevel, enemyLevel);
                    ctx.getSource().sendSuccess(
                            () -> Component.translatable(
                                    "commands.mcsrts.armor",
                                    Component.translatable("mcsrts.armor." + allyLevel.key),
                                    Component.translatable("mcsrts.armor." + enemyLevel.key)),
                            false);
                    return 1;
                }));
            }
            root.then(allyNode);
        }
        return root;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> spawnBranch(String name, boolean ally, int defaultDist) {
        LiteralArgumentBuilder<CommandSourceStack> root =
                withDistanceArg(Commands.literal(name), ally, SquadType.RIFLE, defaultDist);
        for (SquadType type : SquadType.values()) {
            root.then(withDistanceArg(Commands.literal(type.key), ally, type, defaultDist));
        }
        return root;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> withDistanceArg(
            LiteralArgumentBuilder<CommandSourceStack> node, boolean ally, SquadType type, int defaultDist) {
        return node.executes(ctx -> executeSpawn(ctx, ally, type, defaultDist))
                .then(Commands.argument("distance", IntegerArgumentType.integer(0, 96))
                        .executes(ctx -> executeSpawn(ctx, ally, type, IntegerArgumentType.getInteger(ctx, "distance"))));
    }

    private static int executeSpawn(CommandContext<CommandSourceStack> ctx, boolean ally, SquadType type, int dist) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        float yaw = source.getRotation().y;
        Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
        Vec3 spawnPos = source.getPosition().add(forward.scale(dist));
        Vec3 right = new Vec3(-forward.z, 0.0, forward.x);

        for (int lateral : LATERAL_OFFSETS) {
            Vec3 candidate = spawnPos.add(right.scale(lateral));
            AABB searchBox = new AABB(candidate, candidate).inflate(5.0, 8.0, 5.0);
            if (level.getEntitiesOfClass(Mob.class, searchBox, Units::isTracked).isEmpty()) {
                spawnPos = candidate;
                break;
            }
        }

        BlockPos blockPos = BlockPos.containing(spawnPos);
        if (!level.hasChunkAt(blockPos)) {
            source.sendFailure(Component.translatable("commands.mcsrts.unloaded"));
            return 0;
        }
        int groundY = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, blockPos.getX(), blockPos.getZ());
        List<Mob> spawned = spawnSquad(
                source,
                new Vec3(spawnPos.x, groundY, spawnPos.z),
                ally ? yaw : yaw + 180.0F,
                ally,
                type);
        if (spawned.isEmpty()) {
            source.sendFailure(Component.translatable("commands.mcsrts.failed", squadDefName(ally, type)));
            return 0;
        }
        source.sendSuccess(
                () -> Component.translatable(
                        ally ? "commands.mcsrts.ally" : "commands.mcsrts.enemy",
                        Component.translatable("mcsrts.squad." + type.key),
                        spawned.size()),
                true);
        return spawned.size();
    }

    private static String squadDefName(boolean ally, SquadType type) {
        return McsRts.MOD_ID + (ally ? ":blue_" : ":red_") + type.key;
    }

    static List<Mob> spawnSquad(CommandSourceStack source, Vec3 pos, float yaw, boolean ally, SquadType type) {
        ServerLevel level = source.getLevel();
        String defName = squadDefName(ally, type);
        CommandSourceStack execSource = source.withPosition(pos)
                .withRotation(new Vec2(0.0F, yaw))
                .withPermission(4)
                .withSuppressedOutput();
        source.getServer().getCommands().performPrefixedCommand(execSource, "mcs squad " + defName);

        AABB searchBox = new AABB(pos, pos).inflate(32.0, 16.0, 32.0);
        List<Mob> mobs = level.getEntitiesOfClass(
                Mob.class,
                searchBox,
                mob -> Stances.isSquadMember(mob) && !Units.isTracked(mob) && defName.equals(readSquadDefinition(mob)));
        if (!mobs.isEmpty()) {
            int squadId = Units.nextSquadId();
            ArmorLevel armor = PveWorldData.get(source.getServer().overworld()).getArmor(ally);
            mobs.forEach(mob -> {
                Units.registerSpawnedUnit(mob, ally, squadId, type);
                ArmorHelper.equip(mob, armor);
            });
        }
        return mobs;
    }

    private static String readSquadDefinition(Mob mob) {
        return mob.saveWithoutId(new CompoundTag()).getCompound("McsSquadMember").getString("SquadDefinition");
    }
}
