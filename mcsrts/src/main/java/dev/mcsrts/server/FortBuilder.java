package dev.mcsrts.server;

import dev.mcsrts.SpeechLine;
import dev.mcsrts.TeamColor;
import dev.mcsrts.block.AmmoCrateBlock;
import dev.mcsrts.block.ModBlocks;
import dev.mcsrts.fort.FortTemplates;
import dev.mcsrts.fort.FortType;
import dev.mcsrts.fort.LineRasterizer;
import dev.mcsrts.net.FortPlanView;
import dev.mcsrts.net.RtsNetwork;
import dev.mcsrts.net.UnitView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FortBuilder {
    private static final double BUILD_REACH = 4.2;
    private static final int BUILD_TICKS_PER_BLOCK = 14;
    private static final int ACTIVE_LOOKAHEAD = 10;
    private static final int STEP_TIMEOUT_TICKS = 160;

    private static final Map<Integer, FortPlan> PLANS = new HashMap<>();
    private static int nextPlanId = 1;

    private FortBuilder() {
    }

    static void clear() {
        PLANS.clear();
    }

    private static long xzKey(int x, int z) {
        return ((long) x << 32) ^ ((long) z & 0xFFFFFFFFL);
    }

    static FortPlan findPlanAt(ServerLevel level, int x, int z) {
        for (FortPlan plan : PLANS.values()) {
            if (plan.dimension == level.dimension() && plan.groundHeights.containsKey(xzKey(x, z))) {
                return plan;
            }
        }
        return null;
    }

    static FortType getCoverAt(ServerLevel level, Mob mob) {
        FortPlan plan = findPlanAt(level, mob.getBlockX(), mob.getBlockZ());
        if (plan == null) {
            return null;
        }
        double relY = mob.getY() - plan.groundHeights.get(xzKey(mob.getBlockX(), mob.getBlockZ()));
        boolean inside = switch (plan.type) {
            case TRENCH, COMM, DUGOUT, DZOT -> relY < -0.9;
            case NEST -> Math.abs(relY) <= 0.5;
            case TOWER -> relY > 2.0;
            case SANDBAGS, WIRE, MEDPOST, OUTPOST -> false;
        };
        return inside ? plan.type : null;
    }

    public static void placePlan(ServerPlayer player, RtsNetwork.PlacePlanPacket packet) {
        if (!player.hasPermissions(2) || packet.points().isEmpty()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        for (Vec3 point : packet.points()) {
            if (!Double.isFinite(point.x)
                    || !Double.isFinite(point.y)
                    || !Double.isFinite(point.z)
                    || Math.hypot(point.x - player.getX(), point.z - player.getZ()) > 256.0
                    || !level.hasChunkAt(BlockPos.containing(point))) {
                return;
            }
        }

        FortPlan plan = new FortPlan(nextPlanId, packet.type(), level.dimension());
        String errorKey = populatePlan(level, plan, packet.points(), packet.rotation());
        if (errorKey != null) {
            player.displayClientMessage(Component.translatable("mcsrts.build." + errorKey), true);
            return;
        }

        registerPlan(plan);
        List<Mob> builders = Units.resolveUnitsByIds(level, packet.unitIds());
        if (builders.isEmpty()) {
            builders = Units.findNearestIdleAllySquad(level, Vec3.atCenterOf(plan.anchor));
        }
        plan.returnPos = builders.isEmpty() ? player.position() : Units.squadCenter(builders);
        assignBuilders(builders, plan);
        if (!builders.isEmpty()) {
            Behaviour.speak(builders.get(0), Units.getState(builders.get(0)), SpeechLine.BUILDING);
        }
        player.displayClientMessage(
                Component.translatable(
                        builders.isEmpty() ? "mcsrts.build.waiting" : "mcsrts.build.started",
                        Component.translatable("mcsrts.fort." + plan.type.key)),
                true);
        RtsNetwork.sendToPlayer(player, new RtsNetwork.PlansSyncPacket(getClientPlans(level)));
    }

    private static String populatePlan(ServerLevel level, FortPlan plan, List<Vec3> points, int rotation) {
        return switch (plan.type) {
            case TRENCH -> populateTrench(level, plan, points);
            case COMM -> populateCommTrench(level, plan, points);
            case DUGOUT, DZOT, NEST, TOWER, MEDPOST, OUTPOST -> populateTemplate(level, plan, points.get(0), rotation);
            case SANDBAGS -> populateWallLine(level, plan, points, ModBlocks.SANDBAGS.get().defaultBlockState());
            case WIRE -> populateWallLine(level, plan, points, ModBlocks.BARBED_WIRE.get().defaultBlockState());
        };
    }

    private static void registerPlan(FortPlan plan) {
        Map<BlockPos, PlanStep> byPos = new HashMap<>();
        for (PlanStep step : plan.steps) {
            step.dependsOn = byPos.put(step.pos, step);
        }
        for (PlanStep step : plan.steps) {
            if (step.state.is(Blocks.LADDER)) {
                step.dependsOn = byPos.get(step.pos.relative(step.state.getValue(LadderBlock.FACING).getOpposite()));
            }
        }
        PLANS.put(nextPlanId++, plan);
    }

    static FortPlan createAiPlan(
            ServerLevel level, FortType type, List<Vec3> points, int rotation, Vec3 anchorPos, Vec3 facingHint) {
        FortPlan plan = new FortPlan(nextPlanId, type, level.dimension());
        plan.aiOwned = true;
        if (populatePlan(level, plan, points, rotation) != null) {
            return null;
        }
        if (plan.footprints.stream().anyMatch(pos ->
                Math.abs(pos.getY() - anchorPos.y) > 1.0
                        || level.getBlockState(pos.below()).is(ModBlocks.SANDBAGS.get())
                        || hasNearbyObstacle(level, pos, Mth.floor(anchorPos.y)))) {
            return null;
        }
        plan.slots.replaceAll(slot -> slot.facing() != null ? slot : new SlotPose(slot.pos(), facingHint));
        plan.returnPos = anchorPos;
        registerPlan(plan);
        return plan;
    }

    private static boolean hasNearbyObstacle(ServerLevel level, BlockPos center, int groundY) {
        for (int x = center.getX() - 2; x <= center.getX() + 2; ++x) {
            for (int z = center.getZ() - 2; z <= center.getZ() + 2; ++z) {
                if (findPlanAt(level, x, z) != null) {
                    continue;
                }
                BlockState state = level.getBlockState(new BlockPos(x, groundY, z));
                if (surfaceY(level, x, z) < groundY - 1
                        || state.is(ModBlocks.SANDBAGS.get())
                        || level.getBlockState(new BlockPos(x, groundY - 2, z)).is(Blocks.SPRUCE_PLANKS)
                        || state.is(ModBlocks.BARBED_WIRE.get())
                        || state.is(ModBlocks.MEDPOST.get())
                        || state.is(ModBlocks.AMMO_CRATE.get())) {
                    return true;
                }
            }
        }
        return false;
    }

    static boolean isPlanStillValid(ServerLevel level, FortPlan plan) {
        int totalFinalBlocks = 0;
        int intactBlocks = 0;
        for (PlanStep step : plan.steps) {
            if (!step.done) {
                continue;
            }
            boolean overwrittenLater = plan.steps.stream().anyMatch(other -> other.done && other.dependsOn == step);
            if (overwrittenLater) {
                continue;
            }
            ++totalFinalBlocks;
            BlockState worldState = level.getBlockState(step.pos);
            if (step.state.isAir()) {
                if (!worldState.isAir()) {
                    continue;
                }
            } else if (!worldState.is(step.state.getBlock())) {
                continue;
            }
            ++intactBlocks;
        }
        return intactBlocks * 5 >= totalFinalBlocks * 4;
    }

    static void readdPlan(FortPlan plan) {
        PLANS.put(plan.id, plan);
    }

    static boolean isAiFortAt(ServerLevel level, BlockPos pos) {
        FortPlan plan = findPlanAt(level, pos.getX(), pos.getZ());
        return plan != null && plan.aiOwned;
    }

    public static void cancelPlan(ServerPlayer player, int planId) {
        if (!player.hasPermissions(2)) {
            return;
        }
        FortPlan plan = PLANS.get(planId);
        if (plan == null || plan.isDone() || plan.dimension != player.serverLevel().dimension()) {
            return;
        }
        PLANS.remove(planId);
        for (UnitState state : Units.allStates()) {
            if (state.order == UnitView.OrderMode.BUILD && state.buildPlanId == planId) {
                if (player.serverLevel().getEntity(state.entityId) instanceof Mob mob) {
                    state.setOrder(UnitView.OrderMode.HOLD, mob.position(), null);
                }
            }
        }
        RtsNetwork.sendToPlayer(player, new RtsNetwork.PlansSyncPacket(getClientPlans(player.serverLevel())));
    }

    static void assignBuilders(List<Mob> units, FortPlan plan) {
        for (Mob mob : units) {
            UnitState state = Units.getState(mob);
            state.setOrder(UnitView.OrderMode.BUILD, Vec3.atBottomCenterOf(plan.anchor), null);
            state.buildPlanId = plan.id;
        }
    }

    static List<FortPlanView> getClientPlans(ServerLevel level) {
        List<FortPlanView> list = new ArrayList<>();
        for (FortPlan plan : PLANS.values()) {
            if (plan.dimension == level.dimension() && !plan.aiOwned) {
                list.add(new FortPlanView(plan.id, plan.type, plan.footprints, plan.builtCount, plan.steps.size()));
            }
        }
        return list;
    }

    private static int surfaceY(ServerLevel level, int x, int z) {
        return level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static boolean isDiggable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.getFluidState().isEmpty() || state.hasBlockEntity()) {
            return false;
        }
        return state.isAir()
                || state.canBeReplaced()
                || state.is(BlockTags.MINEABLE_WITH_SHOVEL)
                || state.is(BlockTags.BASE_STONE_OVERWORLD);
    }

    private static boolean isSolid(ServerLevel level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static void clearCoverAbove(ServerLevel level, FortPlan plan, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.isAir() && state.canBeReplaced() && state.getFluidState().isEmpty()) {
            plan.steps.add(new PlanStep(pos, Blocks.AIR.defaultBlockState()));
        }
    }

    private static String populateTrench(ServerLevel level, FortPlan plan, List<Vec3> points) {
        List<LineRasterizer.Cell> cells = LineRasterizer.traceTrench(points);
        if (cells.isEmpty()) {
            return "short";
        }
        BlockState duckboard = Blocks.SPRUCE_SLAB.defaultBlockState();
        List<Vec3> staggeredSlots = new ArrayList<>();
        int prevY = surfaceY(level, cells.get(0).x(), cells.get(0).z());

        for (int i = 0; i < cells.size(); ++i) {
            int cx = cells.get(i).x();
            int cz = cells.get(i).z();
            if (findPlanAt(level, cx, cz) != null) {
                return "overlap";
            }
            int groundY = surfaceY(level, cx, cz);
            if (Math.abs(groundY - prevY) > 1) {
                return "steep";
            }
            prevY = groundY;

            if (plan.aiOwned) {
                if (!canDigDepth(level, cx, groundY, cz, 2)) {
                    return "ground";
                }
                digColumn(level, plan, cx, groundY, cz, 1);
                plan.steps.add(new PlanStep(new BlockPos(cx, groundY - 2, cz), Blocks.SPRUCE_PLANKS.defaultBlockState()));
                if (i % 2 == 0) {
                    plan.addSlot(cx + 0.5, groundY - 1, cz + 0.5);
                } else {
                    staggeredSlots.add(new Vec3(cx + 0.5, groundY - 1, cz + 0.5));
                }
            } else {
                boolean endCell = i == 0 || i == cells.size() - 1;
                int depth = endCell ? 1 : 2;
                if (!canDigDepth(level, cx, groundY, cz, depth)) {
                    return "ground";
                }
                digColumn(level, plan, cx, groundY, cz, depth);
                if (i % 2 == 0 && i >= 2 && i <= cells.size() - 3) {
                    plan.steps.add(new PlanStep(new BlockPos(cx, groundY - 2, cz), duckboard));
                    plan.addSlot(cx + 0.5, groundY - 1.5, cz + 0.5);
                } else if (!endCell) {
                    staggeredSlots.add(new Vec3(cx + 0.5, groundY - 2, cz + 0.5));
                }
            }
        }

        staggeredSlots.forEach(s -> plan.addSlot(s.x, s.y, s.z));
        plan.anchor = plan.footprints.get(0);
        return null;
    }

    private static String populateCommTrench(ServerLevel level, FortPlan plan, List<Vec3> points) {
        List<LineRasterizer.Cell> cells = LineRasterizer.traceLine(points);
        if (cells.isEmpty()) {
            return "short";
        }
        int prevY = Integer.MIN_VALUE;
        for (int i = 0; i < cells.size(); ++i) {
            int cx = cells.get(i).x();
            int cz = cells.get(i).z();
            FortPlan existing = findPlanAt(level, cx, cz);
            if (existing != null) {
                if (existing.type != FortType.TRENCH && existing.type != FortType.COMM) {
                    return "overlap";
                }
                prevY = existing.groundHeights.get(xzKey(cx, cz));
            } else {
                int groundY = surfaceY(level, cx, cz);
                if (prevY != Integer.MIN_VALUE && Math.abs(groundY - prevY) > 1) {
                    return "steep";
                }
                prevY = groundY;
                boolean endCell = i == 0 || i == cells.size() - 1;
                int depth = endCell ? 1 : 2;
                if (!canDigDepth(level, cx, groundY, cz, depth)) {
                    return "ground";
                }
                digColumn(level, plan, cx, groundY, cz, depth);
                if (!endCell) {
                    plan.addSlot(cx + 0.5, groundY - 2, cz + 0.5);
                }
            }
        }

        if (plan.footprints.isEmpty()) {
            return "overlap";
        }
        plan.anchor = plan.footprints.get(0);
        return null;
    }

    private static String populateWallLine(
            ServerLevel level, FortPlan plan, List<Vec3> points, BlockState blockState) {
        List<LineRasterizer.Cell> cells = LineRasterizer.traceLine(points);
        if (cells.isEmpty()) {
            return "short";
        }
        int prevY = surfaceY(level, cells.get(0).x(), cells.get(0).z());
        for (LineRasterizer.Cell cell : cells) {
            if (findPlanAt(level, cell.x(), cell.z()) != null) {
                return "overlap";
            }
            int groundY = surfaceY(level, cell.x(), cell.z());
            if (Math.abs(groundY - prevY) > 1) {
                return "steep";
            }
            prevY = groundY;
            BlockPos pos = new BlockPos(cell.x(), groundY, cell.z());
            if (!isFreeAbove(level, pos) || !isSolid(level, pos.below())) {
                return "ground";
            }
            plan.addFootprint(cell.x(), groundY, cell.z());
            plan.steps.add(new PlanStep(pos, blockState));
        }
        plan.anchor = plan.footprints.get(0);
        return null;
    }

    private static boolean canDigDepth(ServerLevel level, int x, int groundY, int z, int depth) {
        for (int dy = 1; dy <= depth; ++dy) {
            if (!isDiggable(level, new BlockPos(x, groundY - dy, z))) {
                return false;
            }
        }
        return isSolid(level, new BlockPos(x, groundY - depth - 1, z));
    }

    private static void digColumn(ServerLevel level, FortPlan plan, int x, int groundY, int z, int depth) {
        plan.addFootprint(x, groundY, z);
        clearCoverAbove(level, plan, new BlockPos(x, groundY, z));
        for (int dy = 1; dy <= depth; ++dy) {
            plan.steps.add(new PlanStep(new BlockPos(x, groundY - dy, z), Blocks.AIR.defaultBlockState()));
        }
    }

    private static boolean isFreeAbove(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().isEmpty() && (state.isAir() || state.canBeReplaced());
    }

    private static String populateTemplate(ServerLevel level, FortPlan plan, Vec3 originPos, int rotation) {
        FortTemplates.Template template = FortTemplates.template(plan.type);
        int ox = Mth.floor(originPos.x);
        int oz = Mth.floor(originPos.z);
        int oy = surfaceY(level, ox, oz);
        List<LineRasterizer.Cell> cells = FortTemplates.footprints(plan.type, ox, oz, rotation);

        for (LineRasterizer.Cell cell : cells) {
            if (findPlanAt(level, cell.x(), cell.z()) != null) {
                return "overlap";
            }
        }
        for (LineRasterizer.Cell cell : cells) {
            if (surfaceY(level, cell.x(), cell.z()) != oy) {
                return "flat";
            }
            if (!isSolid(level, new BlockPos(cell.x(), oy - 1, cell.z()))) {
                return "ground";
            }
        }

        for (FortTemplates.BlockPart part : template.parts()) {
            BlockPos worldPos = offsetPos(ox, oy, oz, rotation, part);
            if (part.up() < 0) {
                if (!isDiggable(level, worldPos)
                        || !isSolid(level, new BlockPos(worldPos.getX(), worldPos.getY() - 1, worldPos.getZ()))) {
                    return "ground";
                }
            } else if (!isFreeAbove(level, worldPos)) {
                return "ground";
            }
        }

        for (LineRasterizer.Cell cell : cells) {
            plan.addFootprint(cell.x(), oy, cell.z());
            clearCoverAbove(level, plan, new BlockPos(cell.x(), oy, cell.z()));
        }

        Direction forwardDir = FortTemplates.facing(rotation);
        BlockState spruceLog = Blocks.SPRUCE_LOG.defaultBlockState();
        BlockState roofBeam = spruceLog.setValue(RotatedPillarBlock.AXIS, forwardDir.getClockWise().getAxis());

        for (FortTemplates.BlockPart part : template.parts()) {
            BlockPos worldPos = offsetPos(ox, oy, oz, rotation, part);
            BlockState blockState = switch (part.kind()) {
                case DIG -> Blocks.AIR.defaultBlockState();
                case WALL -> spruceLog;
                case ROOF -> roofBeam;
                case EARTH -> Blocks.COARSE_DIRT.defaultBlockState();
                case SANDBAG -> ModBlocks.SANDBAGS.get().defaultBlockState();
                case PILLAR -> Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
                case PLANKS -> Blocks.SPRUCE_PLANKS.defaultBlockState();
                case SHIELD, POLE -> Blocks.SPRUCE_FENCE.defaultBlockState();
                case LADDER -> Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, forwardDir.getOpposite());
                case CANVAS -> Blocks.WHITE_WOOL.defaultBlockState();
                case RED_CANVAS -> Blocks.RED_WOOL.defaultBlockState();
                case CRATE -> ModBlocks.MEDPOST.get().defaultBlockState();
                case AMMO -> ModBlocks.AMMO_CRATE.get().defaultBlockState()
                        .setValue(AmmoCrateBlock.TEAM, plan.aiOwned ? TeamColor.RED : TeamColor.BLUE);
            };
            plan.steps.add(new PlanStep(worldPos, blockState));
        }

        boolean forwardFacing = plan.type == FortType.NEST || plan.type == FortType.DZOT || plan.type == FortType.TOWER;
        Vec3 slotFacing = forwardFacing ? new Vec3(forwardDir.getStepX(), 0.0, forwardDir.getStepZ()) : null;
        for (FortTemplates.GridOffset slot : template.slots()) {
            int[] offset = FortTemplates.rotateOffset(rotation, slot.right(), slot.forward());
            plan.slots.add(new SlotPose(
                    new Vec3(ox + offset[0] + 0.5, oy + slot.up(), oz + offset[1] + 0.5), slotFacing));
        }

        int[] anchorOffset = FortTemplates.rotateOffset(rotation, template.origin().right(), template.origin().forward());
        plan.anchor = new BlockPos(ox + anchorOffset[0], oy, oz + anchorOffset[1]);

        if (plan.type == FortType.TOWER) {
            for (FortTemplates.BlockPart part : template.parts()) {
                if (part.kind() == FortTemplates.PartKind.LADDER && part.up() == 0) {
                    plan.ladderEntry = Vec3.atBottomCenterOf(offsetPos(ox, oy, oz, rotation, part));
                }
            }
        }
        return null;
    }

    private static BlockPos offsetPos(int ox, int oy, int oz, int rotation, FortTemplates.BlockPart part) {
        int[] rotated = FortTemplates.rotateOffset(rotation, part.right(), part.forward());
        return new BlockPos(ox + rotated[0], oy + part.up(), oz + rotated[1]);
    }

    static List<SlotPose> getSlots(ServerLevel level, FortPlan plan, Vec3 approachPos) {
        if (plan.type != FortType.SANDBAGS) {
            return plan.slots;
        }
        List<SlotPose> ordered = new ArrayList<>();
        Set<Vec3> seen = new HashSet<>();
        for (int i = 0; i < plan.footprints.size(); ++i) {
            BlockPos pos = plan.footprints.get(i);
            BlockPos prev = plan.footprints.get(Math.max(0, i - 3));
            BlockPos next = plan.footprints.get(Math.min(plan.footprints.size() - 1, i + 3));
            boolean horizontalWall = Math.abs(next.getX() - prev.getX()) >= Math.abs(next.getZ() - prev.getZ());

            for (boolean alongZ : new boolean[]{horizontalWall, !horizontalWall}) {
                double delta = alongZ
                        ? approachPos.z - (pos.getZ() + 0.5)
                        : approachPos.x - (pos.getX() + 0.5);
                int sign = delta < 0.0 ? -1 : 1;
                int sx = pos.getX() + (alongZ ? 0 : sign);
                int sz = pos.getZ() + (alongZ ? sign : 0);
                if (!plan.groundHeights.containsKey(xzKey(sx, sz))) {
                    Vec3 stand = findStandPos(level, sx, pos.getY(), sz);
                    if (stand != null && seen.add(stand)) {
                        ordered.add(new SlotPose(stand, new Vec3(pos.getX() - sx, 0.0, pos.getZ() - sz)));
                    }
                    break;
                }
            }
        }

        List<SlotPose> staggered = new ArrayList<>();
        for (int pass = 0; pass < 2; ++pass) {
            for (int i = pass; i < ordered.size(); i += 2) {
                staggered.add(ordered.get(i));
            }
        }
        return staggered;
    }

    private static Vec3 findStandPos(ServerLevel level, int x, int baseY, int z) {
        for (int y : new int[]{baseY, baseY - 1, baseY + 1}) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!isSolid(level, pos) && !isSolid(level, pos.above()) && isSolid(level, pos.below())) {
                return new Vec3(x + 0.5, y, z + 0.5);
            }
        }
        return null;
    }

    static void tickUnitBuild(ServerLevel level, Mob mob, UnitState state) {
        FortPlan plan = PLANS.get(state.buildPlanId);
        if (plan == null) {
            state.setOrder(UnitView.OrderMode.HOLD, mob.position(), null);
            return;
        }
        long gameTime = level.getGameTime();
        if (state.buildStep == null || state.buildStep.done || !mob.getUUID().equals(state.buildStep.builderId)) {
            state.buildStep = claimStep(plan, mob, gameTime);
            state.buildTicks = 0;
        }
        PlanStep step = state.buildStep;
        if (step == null) {
            Units.plantUnit(mob, state);
            return;
        }

        Vec3 targetCenter = Vec3.atCenterOf(step.pos);
        double horizDist = Math.hypot(targetCenter.x - mob.getX(), targetCenter.z - mob.getZ());
        double reach = step.failures >= 2 ? 10.5 : BUILD_REACH;
        if (horizDist <= reach && Math.abs(mob.getY() - step.pos.getY()) <= 4.5) {
            Units.plantUnit(mob, state);
            step.lastProgressTick = gameTime;
            mob.getLookControl().setLookAt(targetCenter.x, targetCenter.y, targetCenter.z);
            if (++state.buildTicks % 7 == 0) {
                mob.swing(InteractionHand.MAIN_HAND);
            }
            if (state.buildTicks % BUILD_TICKS_PER_BLOCK == 3) {
                playWorkEffect(level, step);
            }
            if (state.buildTicks >= BUILD_TICKS_PER_BLOCK) {
                if (placeStepBlock(level, plan, step)) {
                    step.done = true;
                    ++plan.builtCount;
                } else {
                    ++step.failures;
                    step.builderId = null;
                }
                state.buildStep = null;
            }
        } else if (gameTime - step.lastProgressTick > STEP_TIMEOUT_TICKS) {
            ++step.failures;
            step.builderId = null;
            state.buildStep = null;
        } else {
            double standY = plan.groundHeights.getOrDefault(xzKey(step.pos.getX(), step.pos.getZ()), step.pos.getY());
            Units.moveUnitAlongPath(mob, state, new Vec3(targetCenter.x, standY, targetCenter.z), 1.0, 2.5);
        }
    }

    private static PlanStep claimStep(FortPlan plan, Mob mob, long gameTime) {
        PlanStep best = null;
        double bestDistSq = Double.MAX_VALUE;
        int inspected = 0;
        for (PlanStep step : plan.steps) {
            if (step.done) {
                continue;
            }
            if (++inspected > ACTIVE_LOOKAHEAD) {
                break;
            }
            if ((step.dependsOn == null || step.dependsOn.done)
                    && (step.builderId == null
                    || step.builderId.equals(mob.getUUID())
                    || gameTime - step.lastProgressTick > STEP_TIMEOUT_TICKS)) {
                double distSq = mob.position().distanceToSqr(Vec3.atCenterOf(step.pos));
                if (distSq < bestDistSq) {
                    best = step;
                    bestDistSq = distSq;
                }
            }
        }
        if (best != null) {
            best.builderId = mob.getUUID();
            best.lastProgressTick = gameTime;
        }
        return best;
    }

    private static void playWorkEffect(ServerLevel level, PlanStep step) {
        BlockState state = step.state.isAir() ? level.getBlockState(step.pos) : step.state;
        if (state.isAir()) {
            return;
        }
        SoundType soundType = state.getSoundType();
        level.playSound(
                null,
                step.pos,
                soundType.getHitSound(),
                SoundSource.BLOCKS,
                soundType.getVolume() * 0.5F,
                soundType.getPitch() * 0.8F);
        if (step.state.isAir()) {
            level.sendParticles(
                    new BlockParticleOption(ParticleTypes.BLOCK, state),
                    step.pos.getX() + 0.5,
                    step.pos.getY() + 1.05,
                    step.pos.getZ() + 0.5,
                    8,
                    0.25,
                    0.05,
                    0.25,
                    0.05);
        }
    }

    private static boolean placeStepBlock(ServerLevel level, FortPlan plan, PlanStep step) {
        BlockState existing = level.getBlockState(step.pos);
        if (step.state.isAir()) {
            if (!existing.isAir() && existing.getDestroySpeed(level, step.pos) >= 0.0F && !existing.hasBlockEntity()) {
                level.levelEvent(2001, step.pos, Block.getId(existing));
                level.setBlock(step.pos, step.state, 3);
            }
            return true;
        }

        List<LivingEntity> blocking = step.state.getCollisionShape(level, step.pos).isEmpty()
                ? List.of()
                : level.getEntitiesOfClass(LivingEntity.class, new AABB(step.pos), LivingEntity::isAlive);
        if (!blocking.isEmpty()) {
            if (step.failures < 4) {
                return false;
            }
            Vec3 ejectPos = plan.type.line && plan.type != FortType.TRENCH && plan.type != FortType.COMM
                    ? null
                    : Vec3.atBottomCenterOf(plan.anchor);
            blocking.forEach(entity -> entity.teleportTo(
                    ejectPos == null ? entity.getX() : ejectPos.x,
                    ejectPos == null ? (double) (step.pos.getY() + 1) : ejectPos.y,
                    ejectPos == null ? entity.getZ() : ejectPos.z));
        }

        BlockState updated = Block.updateFromNeighbourShapes(step.state, level, step.pos);
        level.setBlock(step.pos, updated.isAir() ? step.state : updated, 3);
        SoundType soundType = step.state.getSoundType();
        level.playSound(
                null,
                step.pos,
                soundType.getPlaceSound(),
                SoundSource.BLOCKS,
                soundType.getVolume() * 0.8F,
                soundType.getPitch());
        return true;
    }

    static void tickCompletion(ServerLevel level) {
        for (FortPlan plan : PLANS.values()) {
            if (plan.completed || plan.dimension != level.dimension() || !plan.isDone()) {
                continue;
            }
            plan.completed = true;
            List<Mob> builders = new ArrayList<>();
            Set<UUID> seen = new HashSet<>();
            for (UnitState state : Units.allStates()) {
                if (state.order == UnitView.OrderMode.BUILD
                        && state.buildPlanId == plan.id
                        && level.getEntity(state.entityId) instanceof Mob mob
                        && mob.isAlive()
                        && seen.add(state.entityId)) {
                    builders.add(mob);
                }
            }

            if (!builders.isEmpty()) {
                Behaviour.speak(builders.get(0), Units.getState(builders.get(0)), SpeechLine.BUILT);
                if (plan.type != FortType.WIRE && !plan.aiOwned) {
                    Units.assignFortGarrison(level, builders, plan, plan.returnPos);
                } else {
                    builders.forEach(mob -> Units.getState(mob).setOrder(UnitView.OrderMode.HOLD, mob.position(), null));
                }
            }
        }
    }

    static final class PlanStep {
        final BlockPos pos;
        final BlockState state;
        PlanStep dependsOn;
        boolean done;
        UUID builderId;
        long lastProgressTick;
        int failures;

        PlanStep(BlockPos pos, BlockState state) {
            this.pos = pos;
            this.state = state;
        }
    }

    record SlotPose(Vec3 pos, Vec3 facing) {
    }

    static final class FortPlan {
        final int id;
        final FortType type;
        final ResourceKey<Level> dimension;
        final List<BlockPos> footprints = new ArrayList<>();
        final Map<Long, Integer> groundHeights = new HashMap<>();
        final List<PlanStep> steps = new ArrayList<>();
        final List<SlotPose> slots = new ArrayList<>();
        BlockPos anchor;
        Vec3 ladderEntry;
        Vec3 returnPos;
        int builtCount;
        boolean completed;
        boolean aiOwned;

        FortPlan(int id, FortType type, ResourceKey<Level> dimension) {
            this.id = id;
            this.type = type;
            this.dimension = dimension;
        }

        boolean isDone() {
            return this.builtCount >= this.steps.size();
        }

        void addFootprint(int x, int y, int z) {
            this.footprints.add(new BlockPos(x, y, z));
            this.groundHeights.put(xzKey(x, z), y);
        }

        void addSlot(double x, double y, double z) {
            this.slots.add(new SlotPose(new Vec3(x, y, z), null));
        }
    }
}
