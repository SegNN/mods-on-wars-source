package dev.mcsrts.server;

import dev.mcsrts.McsRts;
import dev.mcsrts.SpeechLine;
import dev.mcsrts.SquadType;
import dev.mcsrts.TeamColor;
import dev.mcsrts.block.CapturePointBlock;
import dev.mcsrts.block.ModBlocks;
import dev.mcsrts.net.RtsNetwork;
import dev.mcsrts.net.UnitView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = McsRts.MOD_ID)
public final class Pve {
    static final int DEFAULT_SQUADS = 2;
    static final int DEFAULT_SCORE = 300;
    private static final double CAPTURE_RADIUS = 5.0;
    private static final double CAPTURE_Y_TOLERANCE = 3.0;
    private static final int INITIAL_DELAY = 60;
    private static final int RESPAWN_TICKS = 400;
    private static final int DEFEND_COMMIT_TICKS = 2400;
    private static final int ATTACK_RUSH_TICKS = 200;
    private static final int COMBAT_PAUSE_TICKS = 160;
    private static final double NEARBY_COMBAT_DIST = 14.0;
    private static final int SHOT_RECENT_TICKS = 60;
    private static final int DAMAGED_RECENT_TICKS = 60;
    private static final int MAX_FORCED_CHUNKS = 400;
    private static final SquadType[] ROTATION = {
            SquadType.RIFLE, SquadType.ASSAULT, SquadType.MG, SquadType.RECON
    };

    private static Match activeMatch;
    private static final Map<GlobalPos, AiFortifier> FORTIFIERS = new HashMap<>();

    private Pve() {
    }

    static int start(CommandSourceStack source, int squads, int targetScore, boolean fortify) {
        ServerLevel level = source.getLevel();
        PveWorldData data = PveWorldData.get(level);
        Match match = new Match();
        match.level = level;
        match.commandSource = source;
        match.targetScore = targetScore;
        match.fortifyAi = fortify;

        for (PveWorldData.MarkerType type : PveWorldData.MarkerType.values()) {
            for (BlockPos pos : List.copyOf(data.getMarkers(type))) {
                Block expected = switch (type) {
                    case POINT -> ModBlocks.CAPTURE_POINT.get();
                    case BLUE -> ModBlocks.SPAWN_BLUE.get();
                    case RED -> ModBlocks.SPAWN_RED.get();
                    case SUPPLY -> ModBlocks.AMMO_CRATE.get();
                };
                if (!level.getBlockState(pos).is(expected)) {
                    data.removeMarker(pos);
                } else {
                    switch (type) {
                        case POINT -> {
                            if (match.points.size() < 26) {
                                match.points.add(new CapturePoint(pos));
                            }
                        }
                        case BLUE -> match.blueSpawns.add(pos);
                        case RED -> match.redSpawns.add(pos);
                        case SUPPLY -> {}
                    }
                }
            }
        }

        if (match.points.isEmpty() || match.blueSpawns.isEmpty() || match.redSpawns.isEmpty()) {
            source.sendFailure(Component.translatable(
                    "commands.mcsrts.pve.missing",
                    match.points.size(),
                    match.blueSpawns.size(),
                    match.redSpawns.size()));
            return 0;
        }

        Units.clearAll(source.getServer());
        for (int i = 0; i < squads; ++i) {
            SquadType type = ROTATION[i % ROTATION.length];
            match.squadSlots.add(new SquadSlot(TeamColor.BLUE, type, i));
            match.squadSlots.add(new SquadSlot(TeamColor.RED, type, i));
        }

        match.spawnStartTick = level.getGameTime() + INITIAL_DELAY;
        activeMatch = match;
        match.points.forEach(point -> updatePointBlock(level, point));
        forceChunks(match);
        source.sendSuccess(
                () -> Component.translatable("commands.mcsrts.pve.started", match.points.size(), targetScore), true);
        syncState(match);
        return match.points.size();
    }

    static int stop(CommandSourceStack source) {
        if (activeMatch == null) {
            source.sendFailure(Component.translatable("commands.mcsrts.pve.none"));
            return 0;
        }
        stopMatch();
        source.sendSuccess(() -> Component.translatable("commands.mcsrts.pve.stopped"), true);
        return 1;
    }

    static void stopMatch() {
        if (activeMatch == null) {
            return;
        }
        Match stopped = activeMatch;
        activeMatch = null;
        unforceChunks(stopped.level);
        for (ServerPlayer player : stopped.level.getServer().getPlayerList().getPlayers()) {
            RtsNetwork.sendToPlayer(player, RtsNetwork.EMPTY_PVE);
        }
    }

    static int status(CommandSourceStack source) {
        if (activeMatch == null) {
            source.sendFailure(Component.translatable("commands.mcsrts.pve.none"));
            return 0;
        }
        StringBuilder pointsText = new StringBuilder();
        for (int i = 0; i < activeMatch.points.size(); ++i) {
            if (i > 0) {
                pointsText.append(", ");
            }
            pointsText.append(pointLetter(i)).append('=').append(activeMatch.points.get(i).owner.getSerializedName());
        }
        source.sendSuccess(
                () -> Component.translatable(
                        "commands.mcsrts.pve.status",
                        activeMatch.blueScore,
                        activeMatch.redScore,
                        activeMatch.targetScore,
                        pointsText.toString()),
                false);
        return 1;
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || activeMatch == null || event.level != activeMatch.level) {
            return;
        }
        Match match = activeMatch;
        long gameTime = match.level.getGameTime();
        if (!match.initialSpawned) {
            if (gameTime < match.spawnStartTick) {
                return;
            }
            match.initialSpawned = true;
            match.squadSlots.forEach(slot -> spawnSlotSquad(match, slot));
        }

        if (gameTime % 10L == 0L) {
            tickCapturePoints(match);
        }
        if (gameTime % 20L == 0L && checkWin(match)) {
            return;
        }
        if (gameTime % 40L == 0L) {
            tickRespawns(match, gameTime);
            tickAi(match, gameTime);
        }
        if (gameTime % 10L == 0L) {
            syncState(match);
        }
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            unforceChunks(level);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        stopMatch();
        FORTIFIERS.clear();
    }

    private static void spawnSlotSquad(Match match, SquadSlot slot) {
        List<BlockPos> spawns = slot.team == TeamColor.BLUE ? match.blueSpawns : match.redSpawns;
        BlockPos pad = spawns.get(slot.index % spawns.size());

        Vec3 pointsSum = Vec3.ZERO;
        for (CapturePoint point : match.points) {
            pointsSum = pointsSum.add(point.center());
        }
        Vec3 toPoints = pointsSum.scale(1.0 / match.points.size()).subtract(Vec3.atBottomCenterOf(pad));
        Vec3 flatDir = new Vec3(toPoints.x, 0.0, toPoints.z);
        Vec3 forward = flatDir.lengthSqr() < 0.01 ? new Vec3(0.0, 0.0, 1.0) : flatDir.normalize();

        int laneOffset = slot.index / spawns.size();
        Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
        Vec3 desired = Vec3.atBottomCenterOf(pad).add(right.scale(laneOffset * 6));
        Vec3 ground = new GridPathfinder(match.level).snapToGround(desired.x, desired.y, desired.z);
        if (ground == null) {
            ground = Vec3.atBottomCenterOf(pad);
        }

        float yaw = (float) (Mth.atan2(-forward.x, forward.z) * (180.0 / Math.PI));
        List<Mob> spawned = RtsCommands.spawnSquad(
                match.commandSource.withLevel(match.level),
                ground,
                yaw,
                slot.team == TeamColor.BLUE,
                slot.type);
        if (spawned.isEmpty()) {
            McsRts.LOGGER.warn("No {} {} squad appeared at {}", slot.team, slot.type.key, ground);
            slot.squadId = -1;
        } else {
            slot.squadId = Units.getState(spawned.get(0)).squadId;
            slot.deadSinceTick = -1L;
            slot.engagedSinceTick = -1L;
            slot.objective = null;
            slot.defendPoint = null;
            slot.defendUntilTick = 0L;
        }
    }

    private static void tickRespawns(Match match, long gameTime) {
        for (SquadSlot slot : match.squadSlots) {
            boolean anySeen = false;
            boolean anyActive = false;
            for (UnitState state : Units.allStates()) {
                if (state.squadId == slot.squadId) {
                    anySeen = true;
                    anyActive |= !state.incapacitated;
                }
            }
            if (anyActive) {
                slot.deadSinceTick = -1L;
            } else if (slot.deadSinceTick < 0L) {
                slot.deadSinceTick = gameTime;
            } else if (gameTime - slot.deadSinceTick >= (long) ((anySeen ? 3 : 1) * RESPAWN_TICKS)) {
                slot.deadSinceTick = gameTime;
                spawnSlotSquad(match, slot);
            }
        }
    }

    private static List<Mob> activeSquadMobs(Match match, int squadId) {
        List<Mob> mobs = new ArrayList<>();
        for (UnitState state : Units.allStates()) {
            if (state.squadId == squadId && !state.incapacitated
                    && match.level.getEntity(state.entityId) instanceof Mob mob
                    && mob.isAlive()) {
                mobs.add(mob);
            }
        }
        return mobs;
    }

    private static void tickCapturePoints(Match match) {
        for (int i = 0; i < match.points.size(); ++i) {
            CapturePoint point = match.points.get(i);
            int blueCount = 0;
            int redCount = 0;
            Mob lastBlue = null;
            Mob lastRed = null;

            for (UnitState state : Units.allStates()) {
                if (!state.incapacitated
                        && match.level.getEntity(state.entityId) instanceof Mob mob
                        && mob.isAlive()
                        && point.contains(mob.position())) {
                    if (state.ally) {
                        ++blueCount;
                        lastBlue = mob;
                    } else {
                        ++redCount;
                        lastRed = mob;
                    }
                }
            }

            for (ServerPlayer player : match.level.players()) {
                if (player.isAlive() && !player.isCreative() && !player.isSpectator()
                        && point.contains(player.position())) {
                    ++blueCount;
                }
            }

            point.contested = blueCount > 0 && redCount > 0;
            float prevProgress = point.progress;
            if (blueCount > 0 && redCount == 0) {
                point.progress = Math.min(100.0F, point.progress + 3 * Math.min(blueCount, 4));
                if (point.owner != TeamColor.BLUE && lastBlue != null) {
                    speak(lastBlue, SpeechLine.CAPTURING);
                }
            } else if (redCount > 0 && blueCount == 0) {
                point.progress = Math.max(-100.0F, point.progress - 3 * Math.min(redCount, 4));
                if (point.owner != TeamColor.RED && lastRed != null) {
                    speak(lastRed, SpeechLine.CAPTURING);
                }
            } else if (blueCount == 0 && redCount == 0) {
                float neutralTarget = point.owner == TeamColor.BLUE ? 100.0F : (point.owner == TeamColor.RED ? -100.0F : 0.0F);
                point.progress = Mth.approach(point.progress, neutralTarget, 2.0F);
            }

            TeamColor nextOwner = point.owner;
            if (point.progress >= 100.0F) {
                nextOwner = TeamColor.BLUE;
            } else if (point.progress <= -100.0F) {
                nextOwner = TeamColor.RED;
            } else if ((nextOwner == TeamColor.BLUE && point.progress <= 0.0F && prevProgress > 0.0F)
                    || (nextOwner == TeamColor.RED && point.progress >= 0.0F && prevProgress < 0.0F)) {
                nextOwner = TeamColor.NONE;
            }

            if (nextOwner != point.owner) {
                point.owner = nextOwner;
                updatePointBlock(match.level, point);
                String letter = pointLetter(i);
                broadcast(match, Component.translatable("mcsrts.pve.point." + nextOwner.getSerializedName(), letter));
                match.level.playSound(
                        null,
                        point.pos,
                        SoundEvents.NOTE_BLOCK_BELL.value(),
                        SoundSource.BLOCKS,
                        3.0F,
                        nextOwner == TeamColor.RED ? 0.7F : 1.2F);
                Mob capturer = nextOwner == TeamColor.BLUE ? lastBlue : (nextOwner == TeamColor.RED ? lastRed : null);
                if (capturer != null) {
                    speak(capturer, SpeechLine.CAPTURED);
                }
            }
        }
    }

    private static void speak(Mob mob, SpeechLine line) {
        Behaviour.speak(mob, Units.getState(mob), line);
    }

    private static void updatePointBlock(ServerLevel level, CapturePoint point) {
        BlockState state = level.getBlockState(point.pos);
        if (state.is(ModBlocks.CAPTURE_POINT.get()) && state.getValue(CapturePointBlock.TEAM) != point.owner) {
            level.setBlock(point.pos, state.setValue(CapturePointBlock.TEAM, point.owner), 3);
        }
    }

    private static boolean checkWin(Match match) {
        for (CapturePoint point : match.points) {
            if (point.owner == TeamColor.BLUE) {
                ++match.blueScore;
            } else if (point.owner == TeamColor.RED) {
                ++match.redScore;
            }
        }

        if ((match.blueScore >= match.targetScore || match.redScore >= match.targetScore)
                && match.blueScore != match.redScore) {
            TeamColor winner = match.blueScore > match.redScore ? TeamColor.BLUE : TeamColor.RED;
            broadcast(
                    match,
                    Component.translatable(
                            "mcsrts.pve.won." + winner.getSerializedName(), match.blueScore, match.redScore));
            for (ServerPlayer player : match.level.players()) {
                player.connection.send(new ClientboundSetTitleTextPacket(
                        Component.translatable(winner == TeamColor.BLUE ? "mcsrts.pve.victory" : "mcsrts.pve.defeat")));
                player.playNotifySound(
                        SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                        SoundSource.MASTER,
                        0.8F,
                        winner == TeamColor.BLUE ? 1.0F : 0.6F);
            }
            stopMatch();
            return true;
        }
        return false;
    }

    private static void tickAi(Match match, long gameTime) {
        List<SquadSlot> redSquads = match.squadSlots.stream().filter(s -> s.team == TeamColor.RED).toList();
        for (SquadSlot slot : redSquads) {
            List<Mob> mobs = activeSquadMobs(match, slot.squadId);
            if (mobs.isEmpty()) {
                continue;
            }
            Vec3 squadCenter = Units.squadCenter(mobs);
            if (tryResupplyAi(match, slot, mobs, squadCenter)) {
                continue;
            }

            CapturePoint chosenPoint = null;
            double bestCost = Double.MAX_VALUE;
            for (CapturePoint point : match.points) {
                double cost = Math.sqrt(point.center().distanceToSqr(squadCenter));
                for (SquadSlot sibling : redSquads) {
                    if (sibling != slot && sibling.objective == point) {
                        cost += 40.0;
                    }
                }
                if (point.owner == TeamColor.RED) {
                    cost += !point.contested && !(point.progress > -100.0F) ? 150.0 : -10.0;
                } else if (point.owner == TeamColor.NONE) {
                    cost -= 10.0;
                }
                if (point == slot.objective) {
                    cost -= 12.0;
                }
                if (point == slot.defendPoint && gameTime < slot.defendUntilTick) {
                    cost -= 10000.0;
                }
                if (cost < bestCost) {
                    chosenPoint = point;
                    bestCost = cost;
                }
            }

            slot.objective = chosenPoint;
            boolean atObjective = chosenPoint.contains(squadCenter)
                    || (slot.defendPoint == chosenPoint
                    && Math.hypot(squadCenter.x - chosenPoint.center().x, squadCenter.z - chosenPoint.center().z) <= NEARBY_COMBAT_DIST);

            boolean engaged = false;
            boolean underPressure = false;
            for (Mob mob : mobs) {
                UnitState state = Units.getState(mob);
                Mob visibleEnemy = Units.findVisibleEnemy(match.level, mob, state);
                engaged |= visibleEnemy != null && mob.distanceTo(visibleEnemy) < state.role.engageRange * 0.8;
                underPressure |= gameTime - state.lastDamagedTick < DAMAGED_RECENT_TICKS
                        || (visibleEnemy != null && mob.distanceTo(visibleEnemy) < NEARBY_COMBAT_DIST);
            }

            if (underPressure) {
                for (Mob mob : mobs) {
                    UnitState state = Units.getState(mob);
                    if (state.order == UnitView.OrderMode.BUILD) {
                        state.setOrder(UnitView.OrderMode.HOLD, mob.position(), null);
                    }
                }
            }

            if (!engaged) {
                slot.engagedSinceTick = -1L;
            } else if (slot.engagedSinceTick < 0L) {
                slot.engagedSinceTick = gameTime;
            }

            if (engaged && !atObjective && gameTime - slot.engagedSinceTick < ATTACK_RUSH_TICKS) {
                for (Mob mob : mobs) {
                    UnitState state = Units.getState(mob);
                    if (state.order == UnitView.OrderMode.MOVE && !state.occupyingFort) {
                        state.setOrder(UnitView.OrderMode.HOLD, mob.position(), null);
                    }
                }
            } else {
                if (engaged && gameTime - slot.engagedSinceTick >= 600L) {
                    slot.engagedSinceTick = gameTime;
                }
                if (atObjective) {
                    if (match.fortifyAi) {
                        tickPointFortification(match, slot, chosenPoint, mobs, underPressure, gameTime);
                    }
                } else {
                    Vec3 dest = chosenPoint.center();
                    boolean alreadyMoving = mobs.stream().anyMatch(mob -> {
                        UnitState state = Units.getState(mob);
                        return state.order == UnitView.OrderMode.MOVE && state.targetPos.distanceToSqr(dest) < 100.0;
                    });
                    if (!alreadyMoving) {
                        Units.issueMoveOrder(match.level, mobs, dest);
                    }
                }
            }
        }
    }

    private static boolean tryResupplyAi(Match match, SquadSlot slot, List<Mob> mobs, Vec3 center) {
        if (!AmmoManager.isAmmoLimited(match.level)) {
            return false;
        }
        double avgPct = mobs.stream()
                .mapToInt(mob -> AmmoManager.ammoPercent(Units.getState(mob)))
                .average()
                .orElse(100.0);
        if (avgPct < 25.0) {
            slot.resupplying = true;
        } else if (avgPct >= 80.0) {
            slot.resupplying = false;
        }
        if (!slot.resupplying) {
            return false;
        }

        Vec3 supplyPos = AmmoManager.findNearestSupply(match.level, false, center, Double.MAX_VALUE);
        if (supplyPos == null) {
            return false;
        }
        slot.engagedSinceTick = -1L;
        List<Mob> needMove = new ArrayList<>();
        for (Mob mob : mobs) {
            UnitState state = Units.getState(mob);
            if (mob.position().distanceTo(supplyPos) < 6.0) {
                if (state.order != UnitView.OrderMode.HOLD) {
                    state.setOrder(UnitView.OrderMode.HOLD, mob.position(), null);
                }
            } else if (state.order != UnitView.OrderMode.MOVE || state.targetPos.distanceToSqr(supplyPos) > 36.0) {
                needMove.add(mob);
            }
        }
        if (!needMove.isEmpty()) {
            Units.issueMoveOrder(match.level, needMove, supplyPos);
        }
        return true;
    }

    private static void tickPointFortification(
            Match match, SquadSlot slot, CapturePoint point, List<Mob> mobs, boolean underPressure, long gameTime) {
        if (point.fortifier == null) {
            GlobalPos key = GlobalPos.of(match.level.dimension(), point.pos);
            AiFortifier cached = FORTIFIERS.get(key);
            if (cached != null && cached.ensureValid(match.level)) {
                point.fortifier = cached;
            } else {
                if (underPressure) {
                    return;
                }
                point.fortifier = new AiFortifier(point.center(), directionTowardAllies(match, point));
                FORTIFIERS.put(key, point.fortifier);
                speak(mobs.get(0), SpeechLine.BUILDING);
            }
        }

        if (slot.defendPoint != point) {
            slot.defendPoint = point;
            slot.defendUntilTick = gameTime + DEFEND_COMMIT_TICKS;
        }
        if (underPressure) {
            point.combatCooldownUntilTick = gameTime + COMBAT_PAUSE_TICKS;
        }

        FortBuilder.FortPlan nextPlan = gameTime < point.combatCooldownUntilTick ? null : point.fortifier.nextPlan(match.level);
        if (nextPlan != null) {
            List<Mob> idle = mobs.stream().filter(mob -> {
                UnitState state = Units.getState(mob);
                return state.order != UnitView.OrderMode.BUILD || state.buildPlanId != nextPlan.id;
            }).toList();
            FortBuilder.assignBuilders(idle, nextPlan);
        } else {
            point.fortifier.assignGarrison(match.level, mobs);
            if (point.fortifier.isComplete()) {
                slot.defendUntilTick = Math.min(slot.defendUntilTick, gameTime + ATTACK_RUSH_TICKS);
            }
        }
    }

    private static Vec3 directionTowardAllies(Match match, CapturePoint point) {
        List<Mob> allies = new ArrayList<>();
        for (UnitState state : Units.allStates()) {
            if (state.ally && match.level.getEntity(state.entityId) instanceof Mob mob && mob.isAlive()) {
                allies.add(mob);
            }
        }
        Vec3 allyPos = allies.isEmpty() ? Vec3.atBottomCenterOf(match.blueSpawns.get(0)) : Units.squadCenter(allies);
        return allyPos.subtract(point.center());
    }

    private static void forceChunks(Match match) {
        List<BlockPos> anchors = new ArrayList<>();
        match.points.forEach(p -> anchors.add(p.pos));
        anchors.addAll(match.blueSpawns);
        anchors.addAll(match.redSpawns);

        int minCx = Integer.MAX_VALUE;
        int minCz = Integer.MAX_VALUE;
        int maxCx = Integer.MIN_VALUE;
        int maxCz = Integer.MIN_VALUE;
        for (BlockPos pos : anchors) {
            minCx = Math.min(minCx, (pos.getX() >> 4) - 1);
            minCz = Math.min(minCz, (pos.getZ() >> 4) - 1);
            maxCx = Math.max(maxCx, (pos.getX() >> 4) + 1);
            maxCz = Math.max(maxCz, (pos.getZ() >> 4) + 1);
        }

        Set<ChunkPos> chunks = new LinkedHashSet<>();
        if ((long) (maxCx - minCx + 1) * (long) (maxCz - minCz + 1) <= MAX_FORCED_CHUNKS) {
            for (int cx = minCx; cx <= maxCx; ++cx) {
                for (int cz = minCz; cz <= maxCz; ++cz) {
                    chunks.add(new ChunkPos(cx, cz));
                }
            }
        } else {
            for (BlockPos pos : anchors) {
                for (int dx = -1; dx <= 1; ++dx) {
                    for (int dz = -1; dz <= 1; ++dz) {
                        chunks.add(new ChunkPos((pos.getX() >> 4) + dx, (pos.getZ() >> 4) + dz));
                    }
                }
            }
        }

        PveWorldData data = PveWorldData.get(match.level);
        for (ChunkPos chunk : chunks) {
            if (!match.level.getForcedChunks().contains(chunk.toLong())) {
                match.level.setChunkForced(chunk.x, chunk.z, true);
                data.forcedChunks.add(chunk.toLong());
            }
        }
        data.setDirty();
    }

    private static void unforceChunks(ServerLevel level) {
        PveWorldData data = PveWorldData.get(level);
        if (data.forcedChunks.isEmpty()) {
            return;
        }
        for (long chunkLong : data.forcedChunks) {
            level.setChunkForced(ChunkPos.getX(chunkLong), ChunkPos.getZ(chunkLong), false);
        }
        data.forcedChunks.clear();
        data.setDirty();
    }

    private static void syncState(Match match) {
        List<RtsNetwork.PvePointView> pointViews = new ArrayList<>();
        for (CapturePoint point : match.points) {
            pointViews.add(new RtsNetwork.PvePointView(
                    point.pos, point.owner, Math.round(point.progress), point.contested));
        }
        RtsNetwork.PveStatePacket packet = new RtsNetwork.PveStatePacket(
                true, match.blueScore, match.redScore, match.targetScore, pointViews);
        for (ServerPlayer player : match.level.players()) {
            RtsNetwork.sendToPlayer(player, packet);
        }
    }

    private static void broadcast(Match match, Component message) {
        for (ServerPlayer player : match.level.players()) {
            player.sendSystemMessage(message);
        }
    }

    private static String pointLetter(int index) {
        return String.valueOf((char) ('A' + index));
    }

    private static final class CapturePoint {
        final BlockPos pos;
        float progress;
        TeamColor owner = TeamColor.NONE;
        boolean contested;
        AiFortifier fortifier;
        long combatCooldownUntilTick;

        CapturePoint(BlockPos pos) {
            this.pos = pos;
        }

        Vec3 center() {
            return Vec3.atBottomCenterOf(this.pos);
        }

        boolean contains(Vec3 vec) {
            return Math.hypot(vec.x - this.pos.getX() - 0.5, vec.z - this.pos.getZ() - 0.5) <= CAPTURE_RADIUS
                    && Math.abs(vec.y - this.pos.getY()) <= CAPTURE_Y_TOLERANCE;
        }
    }

    private static final class SquadSlot {
        final TeamColor team;
        final SquadType type;
        final int index;
        int squadId = -1;
        long deadSinceTick = -1L;
        long engagedSinceTick = -1L;
        boolean resupplying;
        CapturePoint objective;
        CapturePoint defendPoint;
        long defendUntilTick;

        SquadSlot(TeamColor team, SquadType type, int index) {
            this.team = team;
            this.type = type;
            this.index = index;
        }
    }

    private static final class Match {
        ServerLevel level;
        CommandSourceStack commandSource;
        final List<CapturePoint> points = new ArrayList<>();
        final List<BlockPos> blueSpawns = new ArrayList<>();
        final List<BlockPos> redSpawns = new ArrayList<>();
        final List<SquadSlot> squadSlots = new ArrayList<>();
        int blueScore;
        int redScore;
        int targetScore;
        long spawnStartTick;
        boolean initialSpawned;
        boolean fortifyAi;
    }
}
