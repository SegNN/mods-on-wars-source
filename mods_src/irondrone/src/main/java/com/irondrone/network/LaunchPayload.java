package com.irondrone.network;

import com.irondrone.IronDrone;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.JetAutopilot;
import com.irondrone.entity.LaunchRail;
import com.irondrone.entity.Markings;
import com.irondrone.entity.MunitionChunkLoader;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.Stores;
import com.irondrone.item.MissionPlan;
import com.irondrone.item.TabletLink;
import com.irondrone.mission.SalvoScheduler;
import com.irondrone.registry.ModComponents;
import com.irondrone.registry.ModItems;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

public record LaunchPayload(
    boolean mainHand, MissionPlan plan, List<UUID> ramps, List<Integer> load, int speed, int jetAltitude, int jetMission, List<Long> aims, boolean free
) implements CustomPacketPayload {
    public static final Type<LaunchPayload> TYPE = new Type(IronDrone.id("launch"));
    public static final int MAX_RAMPS = 32;
    static final StreamCodec<ByteBuf, List<UUID>> RAMPS = UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list(32));
    static final StreamCodec<ByteBuf, List<Integer>> LOAD = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(8));
    static final StreamCodec<ByteBuf, List<Long>> AIMS = ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list(16));
    public static final long NO_AIM = Long.MIN_VALUE;
    public static final StreamCodec<ByteBuf, LaunchPayload> STREAM_CODEC = StreamCodec.of(
        (buf, p) -> {
            ByteBufCodecs.BOOL.encode(buf, p.mainHand());
            MissionPlan.STREAM_CODEC.encode(buf, p.plan());
            RAMPS.encode(buf, p.ramps());
            LOAD.encode(buf, p.load());
            ByteBufCodecs.VAR_INT.encode(buf, p.speed());
            ByteBufCodecs.VAR_INT.encode(buf, p.jetAltitude());
            ByteBufCodecs.VAR_INT.encode(buf, p.jetMission());
            AIMS.encode(buf, p.aims());
            ByteBufCodecs.BOOL.encode(buf, p.free());
        },
        buf -> new LaunchPayload(
            (Boolean)ByteBufCodecs.BOOL.decode(buf),
            (MissionPlan)MissionPlan.STREAM_CODEC.decode(buf),
            (List<UUID>)RAMPS.decode(buf),
            (List<Integer>)LOAD.decode(buf),
            (Integer)ByteBufCodecs.VAR_INT.decode(buf),
            (Integer)ByteBufCodecs.VAR_INT.decode(buf),
            (Integer)ByteBufCodecs.VAR_INT.decode(buf),
            (List<Long>)AIMS.decode(buf),
            (Boolean)ByteBufCodecs.BOOL.decode(buf)
        )
    );
    public static final int MAX_RANGE = 30000;
    public static final int MIN_RANGE = 4000;
    public static final int MIN_CRUISE_RANGE = 6000;
    public static final int MIN_CLEAR = 200;
    public static final int MIN_CRUISE_CLEAR = 1000;
    public static final int MIN_JET_CLEAR = 400;
    private static final double SALVO_SPREAD = 2.0;
    private static final int NEPTUNE_GAP = 30;
    static final Component SILENT = Component.empty();
    private static final Map<UUID, Entry<UUID, Long>> FAR_LINKS = new HashMap<>();
    private static final int ASK_AGAIN = 600;

    public static boolean dropTooClose(MunitionTypes type, Vec3 from, Vec3 target) {
        return !type.hasCamera() && Math.hypot(target.x - from.x, target.z - from.z) < 200.0;
    }

    public static int minRange(MunitionTypes type) {
        return minRange(type, false);
    }

    public static int minRange(MunitionTypes type, boolean free) {
        if (type.group() == MunitionTypes.Group.BALLISTIC) {
            return 2000;
        } else if (type.group() == MunitionTypes.Group.MISSILE) {
            return free ? 1000 : 6000;
        } else {
            return !free && limited(type) ? 4000 : 200;
        }
    }

    public static boolean limited(MunitionTypes type) {
        return type.group() == MunitionTypes.Group.MISSILE || type.group() == MunitionTypes.Group.STRIKE && !type.cameraFirst();
    }

    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(LaunchPayload payload, IPayloadContext context) {
        context.enqueueWork(
            () -> {
                if (context.player() instanceof ServerPlayer player) {
                    ItemStack tablet = player.getItemInHand(payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
                    if (!tablet.is((Item)ModItems.CONTROL_TABLET.get())) {
                        return;
                    }

                    tablet.set((DataComponentType)ModComponents.MISSION_PLAN.get(), payload.plan());
                    Component stopped = send(
                        player,
                        tablet,
                        true,
                        payload.plan(),
                        payload.ramps(),
                        payload.load(),
                        payload.aims(),
                        payload.speed(),
                        payload.jetAltitude(),
                        payload.jetMission(),
                        payload.free()
                    );
                    if (stopped != null && stopped != SILENT) {
                        player.displayClientMessage(stopped, true);
                    }
                }
            }
        );
    }

    public static void clear() {
        FAR_LINKS.clear();
    }

    private static boolean askedAgain(ServerPlayer player, UUID munition) {
        long now = player.level().getGameTime();
        Entry<UUID, Long> told = FAR_LINKS.put(player.getUUID(), Map.entry(munition, now));
        return told != null && told.getKey().equals(munition) && now >= told.getValue() && now - told.getValue() < 600L;
    }

    @Nullable
    static Component send(
        ServerPlayer player,
        ItemStack tablet,
        boolean linked,
        MissionPlan plan,
        List<UUID> ramps,
        List<Integer> load,
        List<Long> aims,
        int sentSpeed,
        int sentJetAltitude,
        int sentJetMission,
        boolean free
    ) {
        int speed = Mth.clamp(sentSpeed, 0, 1000);
        int jetAltitude = Mth.clamp(sentJetAltitude, 250, 1000);
        JetAutopilot.Mission jetMission = JetAutopilot.Mission.values()[Mth.clamp(sentJetMission, 0, JetAutopilot.Mission.values().length - 1)];
        if (plan.target().isEmpty()) {
            return Component.translatable("message.irondrone.no_target");
        } else {
            ServerLevel level = player.serverLevel();
            Vec3 target = groundNow(level, plan.target().get());
            if (!MunitionChunkLoader.loaded(level, plan.target().get())) {
                SalvoScheduler.guessedTarget(target);
            }

            boolean ballistic = MunitionTypes.byId(plan.munition()).group() == MunitionTypes.Group.BALLISTIC;
            int reach = ballistic ? '鱀' : 30000;
            if (outOfRange(player, target, reach)) {
                return Component.translatable("message.irondrone.too_far", new Object[]{reach});
            } else {
                List<Vec3> route = plan.route().stream().map(p -> new Vec3(p.getX() + 0.5, 0.0, p.getZ() + 0.5)).toList();
                MissionPlan.Salvo salvo = plan.salvo();
                long start = level.getGameTime() + salvo.delay() * 20L;
                if (!ramps.isEmpty()) {
                    List<GuidedMunition> going = new ArrayList<>();
                    boolean near = false;
                    int least = 200;

                    for (UUID id : ramps) {
                        if (level.getEntity(id) instanceof GuidedMunition m
                            && m.isIdle()
                            && m.getVehicle() instanceof LaunchRail
                            && !outOfRange(player, m.position())
                            && going.size() < 32) {
                            if (tooClose(MunitionTypes.of(m), m.position(), target, free)) {
                                near = true;
                                least = Math.max(least, minRange(MunitionTypes.of(m), free));
                            } else {
                                going.add(m);
                            }
                        }
                    }

                    if (going.isEmpty()) {
                        return near
                            ? Component.translatable("message.irondrone.too_close", new Object[]{least})
                            : Component.translatable("message.irondrone.ramps_gone");
                    } else {
                        for (int i = 0; i < going.size(); i++) {
                            GuidedMunition g = going.get(i);
                            SalvoScheduler.schedule(
                                new SalvoScheduler.Launch(
                                    level.dimension(),
                                    start + (long)i * salvo.interval() * 20L,
                                    player.getUUID(),
                                    null,
                                    g.getUUID(),
                                    g.position(),
                                    g.getYRot(),
                                    route,
                                    target,
                                    plan.altitude()
                                )
                            );
                        }

                        return null;
                    }
                } else {
                    TabletLink link = linked ? (TabletLink)tablet.get((DataComponentType)ModComponents.TABLET_LINK.get()) : null;
                    if (link != null) {
                        if (level.getEntity(link.munition()) instanceof GuidedMunition mx && mx.isAlive()) {
                            if (!mx.isIdle()) {
                                tablet.remove((DataComponentType)ModComponents.TABLET_LINK.get());
                                return Component.translatable("message.irondrone.already_launched");
                            } else if (mx.getVehicle() == null && !mx.groundLaunch()) {
                                return SILENT;
                            } else if (tooClose(MunitionTypes.of(mx), mx.position(), target, free)) {
                                return Component.translatable("message.irondrone.too_close", new Object[]{minRange(MunitionTypes.of(mx), free)});
                            } else {
                                tablet.remove((DataComponentType)ModComponents.TABLET_LINK.get());
                                SalvoScheduler.schedule(
                                    new SalvoScheduler.Launch(
                                        level.dimension(),
                                        start,
                                        player.getUUID(),
                                        null,
                                        mx.getUUID(),
                                        mx.position(),
                                        mx.getYRot(),
                                        route,
                                        target,
                                        plan.altitude()
                                    )
                                );
                                return null;
                            }
                        } else if (!GuidedMunition.gone(link.munition()) && !askedAgain(player, link.munition())) {
                            return Component.translatable("message.irondrone.link_far");
                        } else {
                            tablet.remove((DataComponentType)ModComponents.TABLET_LINK.get());
                            return Component.translatable("message.irondrone.out_of_range");
                        }
                    } else {
                        MunitionTypes type = MunitionTypes.byId(plan.munition());
                        if (!MunitionTypes.ALL.contains(type) && !MunitionTypes.EXTRA.contains(type)) {
                            return SILENT;
                        } else {
                            Vec3 site = plan.launch().map(p -> groundNow(level, p)).orElse(player.position());
                            if (outOfRange(player, site)) {
                                return Component.translatable("message.irondrone.too_far", new Object[]{30000});
                            } else if (tooClose(type, site, target, free)) {
                                return Component.translatable("message.irondrone.too_close", new Object[]{minRange(type, free)});
                            } else if (type.group() == MunitionTypes.Group.BALLISTIC) {
                                return sendBallistic(player, level, type, site, target, salvo, start);
                            } else {
                                int count = salvo.count();
                                List<Markings> signs = type.jet() ? signs(player, type) : List.of();
                                if (!player.getAbilities().instabuild) {
                                    count = Math.min(count, player.getInventory().countItem(type.item()));
                                    if (count == 0) {
                                        return Component.translatable("message.irondrone.no_munition", new Object[]{type.item().getDescription()});
                                    }

                                    take(player, type, count);
                                }

                                Stores.Spec spec = Stores.of(type);
                                int[] each = spec == null ? new int[0] : spec.clamp(load.stream().mapToInt(Integer::intValue).toArray());
                                int[] stock = new int[each.length];
                                int[] aimFrom = new int[each.length];

                                for (int k = 1; k < each.length; k++) {
                                    aimFrom[k] = aimFrom[k - 1] + each[k - 1];
                                }

                                for (int k = 0; k < each.length; k++) {
                                    stock[k] = each[k] * count;
                                    if (stock[k] > 0 && !player.getAbilities().instabuild) {
                                        MunitionTypes kind = spec.kinds().get(k);
                                        stock[k] = Math.min(stock[k], player.getInventory().countItem(kind.item()));
                                        take(player, kind, stock[k]);
                                    }
                                }

                                BlockPos first = plan.route().isEmpty() ? plan.target().get() : plan.route().get(0);
                                double dx = first.getX() + 0.5 - site.x;
                                double dz = first.getZ() + 0.5 - site.z;
                                float yaw = (float)(Mth.atan2(-dx, dz) * 180.0F / (float)Math.PI);
                                double len = Math.max(0.001, Math.sqrt(dx * dx + dz * dz));
                                Vec3 across = new Vec3(dz / len, 0.0, -dx / len);
                                long gap = type == MunitionTypes.NEPTUNE ? Math.max(30L, salvo.interval() * 20L) : salvo.interval() * 20L;

                                for (int i = 0; i < count; i++) {
                                    double offset = (i % 3 - 1) * 2.0;
                                    Vec3 ground = site.add(across.scale(offset));
                                    List<MunitionTypes> stores = new ArrayList<>();
                                    List<BlockPos> own = new ArrayList<>();

                                    for (int kx = 0; kx < each.length; kx++) {
                                        int n = Math.min(each[kx], stock[kx]);
                                        stock[kx] -= n;

                                        for (int j = 0; j < n; j++) {
                                            stores.add(spec.kinds().get(kx));
                                            own.add(aimAt(player, aims, aimFrom[kx] + j));
                                        }
                                    }

                                    SalvoScheduler.schedule(
                                        new SalvoScheduler.Launch(
                                            level.dimension(),
                                            start + i * gap,
                                            player.getUUID(),
                                            type,
                                            null,
                                            ground,
                                            yaw,
                                            route,
                                            target,
                                            type.jet() ? jetAltitude : plan.altitude(),
                                            stores,
                                            speed,
                                            jetMission.ordinal(),
                                            own,
                                            i < signs.size() ? signs.get(i) : Markings.EMPTY
                                        )
                                    );
                                }

                                return null;
                            }
                        }
                    }
                }
            }
        }
    }

    @Nullable
    private static Component sendBallistic(
        ServerPlayer player, ServerLevel level, MunitionTypes type, Vec3 site, Vec3 target, MissionPlan.Salvo salvo, long start
    ) {
        int items = salvo.count();
        if (!player.getAbilities().instabuild) {
            items = Math.min(items, player.getInventory().countItem(type.item()));
            if (items == 0) {
                return Component.translatable("message.irondrone.no_munition", new Object[]{type.item().getDescription()});
            }

            take(player, type, items);
        }

        double dx = target.x - site.x;
        double dz = target.z - site.z;
        float yaw = (float)(Mth.atan2(-dx, dz) * 180.0F / (float)Math.PI);
        double len = Math.max(0.001, Math.hypot(dx, dz));
        Vec3 across = new Vec3(dz / len, 0.0, -dx / len);
        long gap = Math.max(30L, salvo.interval() * 20L);

        for (int i = 0; i < items; i++) {
            Vec3 ground = site.add(across.scale((i % 3 - 1) * 3.0));
            SalvoScheduler.schedule(
                new SalvoScheduler.Launch(level.dimension(), start + i * gap, player.getUUID(), type, null, ground, yaw, List.of(), target, 0)
            );
        }

        return null;
    }

    @Nullable
    private static BlockPos aimAt(ServerPlayer player, List<Long> aims, int i) {
        if (i < aims.size() && aims.get(i) != Long.MIN_VALUE) {
            BlockPos p = BlockPos.of(aims.get(i));
            return outOfRange(player, Vec3.atBottomCenterOf(p)) ? null : new BlockPos(p.getX(), 0, p.getZ());
        } else {
            return null;
        }
    }

    private static List<Markings> signs(ServerPlayer player, MunitionTypes type) {
        List<Markings> out = new ArrayList<>();

        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(type.item())) {
                Markings on = Markings.of(stack);

                for (int i = 0; i < stack.getCount(); i++) {
                    out.add(on);
                }
            }
        }

        return out;
    }

    private static void take(ServerPlayer player, MunitionTypes type, int count) {
        for (int slot = 0; slot < player.getInventory().getContainerSize() && count > 0; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(type.item())) {
                int n = Math.min(count, stack.getCount());
                stack.shrink(n);
                count -= n;
            }
        }
    }

    static Vec3 groundNow(ServerLevel level, BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, MunitionChunkLoader.groundNow(level, pos.getX(), pos.getZ()), pos.getZ() + 0.5);
    }

    static Vec3 surface(ServerLevel level, BlockPos pos) {
        level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        int y = level.getHeight(Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
        return new Vec3(pos.getX() + 0.5, y, pos.getZ() + 0.5);
    }

    static boolean sane(double x, double y, double z, Vec3 from, double reach) {
        return Double.isFinite(x) && Double.isFinite(z) && !Double.isInfinite(y) && Math.hypot(x - from.x, z - from.z) <= reach;
    }

    public static boolean tooClose(MunitionTypes type, Vec3 site, Vec3 target) {
        return tooClose(type, site, target, false);
    }

    public static boolean tooClose(MunitionTypes type, Vec3 site, Vec3 target, boolean free) {
        return !type.hasCamera() && Math.hypot(target.x - site.x, target.z - site.z) < minRange(type, free);
    }

    private static boolean outOfRange(ServerPlayer player, Vec3 point) {
        return outOfRange(player, point, 30000);
    }

    private static boolean outOfRange(ServerPlayer player, Vec3 point, int reach) {
        double dx = point.x - player.getX();
        double dz = point.z - player.getZ();
        return dx * dx + dz * dz > (double)reach * reach;
    }
}
