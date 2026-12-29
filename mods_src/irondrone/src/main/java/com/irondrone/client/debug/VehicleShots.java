package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.entity.AirDefence;
import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.entity.Trailer;
import com.irondrone.registry.ModEntities;
import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.registries.DeferredHolder;

final class VehicleShots {
    private static final long EVENING = 11700L;
    private static final double FACE = 290.0;
    private static final double CAM_FRONT = 250.0;
    private static final double REAR_FACE = 150.0;
    private static final double CAM_REAR = 290.0;
    private static final double TRAILER_REACH = 11.5;
    private static final int FOV = 40;
    private static final double SPACING = 7.5;
    private static final int STEP = 82;
    private static final String[] AIR_DEFENCE = new String[]{
        "strela10", "gepard", "shilka", "tunguska", "pantsir", "tor_m2km", "skynex", "iris_t", "s300_5p85"
    };
    private static final String[] GUNS = new String[]{"akatsiya", "m109", "pzh2000", "himars", "tornado", "tos2"};
    private static final List<EntityType<?>> TYPES = new ArrayList<>();
    private static final List<Entity> placed = new CopyOnWriteArrayList<>();
    private static final List<Vec3> rowAt = new CopyOnWriteArrayList<>();
    private static Vec3 start;
    private static Vec3 spotFront;
    private static Vec3 spotRear;
    private static Vec3 line;
    private static float startYaw;
    private static int oldFov;
    private static int index;
    private static int t;
    private static volatile boolean ready;
    private static int stage;

    private VehicleShots() {
    }

    static void tick(Minecraft mc, int ticks) {
        if (ticks >= 60) {
            if (ticks == 60) {
                prepare(mc);
            } else if (ready) {
                switch (stage) {
                    case 1:
                        single(mc);
                        break;
                    case 2:
                        lineUp(mc, AIR_DEFENCE, "lineup_air_defence");
                        break;
                    case 3:
                        lineUp(mc, GUNS, "lineup_guns");
                        break;
                    case 4:
                        finish(mc);
                        break;
                    default:
                        if (t++ > 40) {
                            stage = 1;
                            t = 0;
                        }
                }
            }
        }
    }

    private static void prepare(Minecraft mc) {
        new File(mc.gameDirectory, "screenshots/show").mkdirs();
        mc.options.hideGui = true;
        oldFov = (Integer)mc.options.fov().get();
        mc.options.fov().set(40);
        start = mc.player.position();
        startYaw = mc.player.getYRot();
        server(mc, (level, sp) -> {
            level.setWeatherParameters(24000, 0, false, false);
            ((BooleanValue)level.getGameRules().getRule(GameRules.RULE_DAYLIGHT)).set(false, level.getServer());
            ((BooleanValue)level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, level.getServer());
            level.setDayTime(11700L);
            level.getServer().forceTimeSynchronization();

            for (Entity e : level.getEntities((Entity)null, new AABB(start, start).inflate(220.0), ex -> !(ex instanceof Player))) {
                e.discard();
            }

            List<GroundVehicle> made = new ArrayList<>();

            for (DeferredHolder<EntityType<?>, ? extends EntityType<?>> holder : ModEntities.REGISTRY.getEntries()) {
                if (((EntityType)holder.get()).create(level) instanceof GroundVehicle v) {
                    made.add(v);
                }
            }

            made.sort(Comparator.comparingDouble(vx -> (front(vx) + rear(vx)) * vx.body.halfWidth()));
            made.forEach(vx -> TYPES.add(vx.getType()));
            sp.setGameMode(GameType.SPECTATOR);
            line = open(level, start, 38, 14, List.of());
            Vec3 seed = line == null ? start : line.add(dir(290.0).scale(-60.0));
            spotFront = open(level, seed, 21, 21, line == null ? List.of() : List.of(line));
            spotFront = spotFront == null ? start : spotFront;
            spotRear = open(level, spotFront.add(dir(130.0).scale(46.0)), 21, 21, line == null ? List.of(spotFront) : List.of(spotFront, line));
            spotRear = spotRear == null ? spotFront : spotRear;
            IronDrone.LOGGER.info("SHOW {} vehicles, the spots {} and {}, the line {}", new Object[]{TYPES.size(), spotFront, spotRear, line});
            ready = true;
        });
    }

    private static void single(Minecraft mc) {
        if (index >= TYPES.size()) {
            stage = line == null ? 4 : 2;
            t = 0;
        } else {
            EntityType<?> type = TYPES.get(index);
            String name = EntityType.getKey(type).getPath();
            if (t == 0) {
                server(mc, (level, sp) -> put(level, type, spotFront, 290.0));
            } else if (t == 4) {
                server(mc, (level, sp) -> aim(sp, spotFront, 290.0, 250.0));
            } else if (t == 34) {
                grab(mc, "show/" + name + "_front");
            } else if (t == 36) {
                server(mc, (level, sp) -> {
                    clear();
                    put(level, type, spotRear, 150.0);
                });
            } else if (t == 40) {
                server(mc, (level, sp) -> aim(sp, spotRear, 150.0, 290.0));
            } else if (t == 72) {
                grab(mc, "show/" + name + "_rear");
            } else if (t == 74) {
                server(mc, (level, sp) -> clear());
            } else if (t >= 82) {
                index++;
                t = 0;
                return;
            }

            t++;
        }
    }

    private static void lineUp(Minecraft mc, String[] names, String shot) {
        if (t == 0) {
            server(mc, (level, sp) -> {
                Vec3 right = dir(380.0);
                List<EntityType<?>> row = new ArrayList<>();

                for (String n : names) {
                    TYPES.stream().filter(e -> EntityType.getKey(e).getPath().equals(n)).findFirst().ifPresent(row::add);
                }

                rowAt.clear();
                Vec3 first = line.add(right.scale(-(row.size() - 1) * 7.5 / 2.0));

                for (int i = 0; i < row.size(); i++) {
                    Vec3 p = first.add(right.scale(i * 7.5)).add(dir(290.0).scale(i % 2 * 1.5));
                    put(level, row.get(i), p, 290.0);
                    rowAt.add(new Vec3(p.x, ground(level, p.x, p.z) + 2.5, p.z));
                }

                Vec3 mid = new Vec3(line.x, ground(level, line.x, line.z) + 1.2, line.z);
                double span = (row.size() - 1) * 7.5;
                Vec3 eye = view(level, mid, 255.0, new double[]{span * 0.78, span * 0.88, span * 0.98, span * 0.7}, 4.5, rowAt);
                look(sp, eye, mid);
            });
        } else if (t == 45) {
            grab(mc, "show/" + shot + "_low");
        } else if (t == 47) {
            server(mc, (level, sp) -> {
                Vec3 mid = new Vec3(line.x, ground(level, line.x, line.z) + 0.5, line.z);
                double span = rowAt.size() * 7.5;
                Vec3 eye = view(level, mid, 262.0, new double[]{span * 0.62, span * 0.7, span * 0.8}, 15.0, rowAt);
                look(sp, eye, mid);
            });
        } else if (t == 80) {
            grab(mc, "show/" + shot + "_high");
        } else if (t == 82) {
            server(mc, (level, sp) -> clear());
        } else if (t >= 90) {
            stage++;
            t = 0;
            return;
        }

        t++;
    }

    private static void finish(Minecraft mc) {
        if (t == 0) {
            mc.options.fov().set(oldFov);
            mc.options.hideGui = false;
            server(mc, (level, sp) -> {
                level.setDayTime(6000L);
                sp.setGameMode(GameType.CREATIVE);
                sp.teleportTo(level, start.x, start.y, start.z, startYaw, 0.0F);
            });
        } else if (t == 15) {
            IronDrone.LOGGER.info("SHOW done");
            mc.stop();
        }

        t++;
    }

    private static double front(GroundVehicle v) {
        return v.body.front();
    }

    private static double rear(GroundVehicle v) {
        return v instanceof Trailer.Carrier ? Math.max(v.body.rear(), 11.5) : v.body.rear();
    }

    private static GroundVehicle put(ServerLevel level, EntityType<?> type, Vec3 at, double bearing) {
        if (type.create(level) instanceof GroundVehicle v) {
            double var9 = ground(level, at.x, at.z);
            v.moveTo(at.x, var9, at.z, (float)(bearing + 180.0), 0.0F);
            if (v instanceof AirDefence site) {
                site.setMode(Strela10Entity.Mode.OFF);
            }

            mow(level, v, at, var9, bearing);
            level.addFreshEntity(v);
            placed.add(v);
            return v;
        } else {
            return null;
        }
    }

    private static void mow(ServerLevel level, GroundVehicle v, Vec3 at, double y, double bearing) {
        Vec3 f = dir(bearing);
        Vec3 r = dir(bearing + 90.0);
        double ahead = front(v);
        double behind = rear(v);
        double half = v.body.halfWidth();
        int reach = (int)Math.ceil(Math.max(ahead, behind) + 2.0);

        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double fx = dx * f.x + dz * f.z;
                double rx = dx * r.x + dz * r.z;
                if (!(fx < -behind - 0.8) && !(fx > ahead + 0.8) && !(Math.abs(rx) > half + 0.8)) {
                    for (int dy = 0; dy <= 1; dy++) {
                        BlockPos p = BlockPos.containing(at.x + dx, y + dy, at.z + dz);
                        BlockState s = level.getBlockState(p);
                        if (!s.isAir() && s.canBeReplaced() && s.getFluidState().isEmpty()) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
            }
        }
    }

    private static void aim(ServerPlayer sp, Vec3 at, double facing, double bearing) {
        if (!placed.isEmpty() && placed.get(0) instanceof GroundVehicle v) {
            double var19 = front(v) + rear(v);
            double width = 2.0 * v.body.halfWidth();
            double across = 0.643 * var19 + 0.766 * width + 0.6;
            double dist = Math.max(across / 0.8, v.body.roof() / 0.45);
            Vec3 centre = at.add(dir(facing).scale((front(v) - rear(v)) / 2.0));
            Vec3 eye = centre.add(dir(bearing).scale(dist));
            double gy = Math.max(ground(sp.serverLevel(), eye.x, eye.z), at.y);
            eye = new Vec3(eye.x, gy + 1.6 + dist * 0.07, eye.z);
            look(sp, eye, new Vec3(centre.x, at.y + v.body.roof() * 0.42, centre.z));
        }
    }

    private static Vec3 view(ServerLevel level, Vec3 from, double bearing, double[] dists, double up, List<Vec3> targets) {
        for (double dist : dists) {
            for (double off : new double[]{0.0, -8.0, 8.0, -16.0, 16.0, -24.0, 24.0}) {
                Vec3 e = from.add(dir(bearing + off).scale(dist));
                e = new Vec3(e.x, ground(level, e.x, e.z) + up, e.z);
                if (sees(level, e, targets)) {
                    return e;
                }
            }
        }

        Vec3 e = from.add(dir(bearing).scale(dists[0]));
        return new Vec3(e.x, ground(level, e.x, e.z) + up, e.z);
    }

    private static boolean sees(ServerLevel level, Vec3 eye, List<Vec3> targets) {
        BlockPos p = BlockPos.containing(eye);
        if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
            return false;
        } else {
            for (Vec3 target : targets) {
                BlockHitResult hit = level.clip(new ClipContext(eye, target, Block.COLLIDER, Fluid.NONE, CollisionContext.empty()));
                if (hit.getType() != Type.MISS && hit.getLocation().distanceTo(target) > 5.0) {
                    return false;
                }
            }

            return true;
        }
    }

    private static void clear() {
        for (Entity e : placed) {
            e.discard();
        }

        placed.clear();
    }

    private static void look(ServerPlayer sp, Vec3 eye, Vec3 at) {
        Vec3 d = at.subtract(eye);
        float yaw = (float)(Mth.atan2(-d.x, d.z) * 180.0F / (float)Math.PI);
        float pitch = (float)(-Mth.atan2(d.y, d.horizontalDistance()) * 180.0F / (float)Math.PI);
        sp.teleportTo(sp.serverLevel(), eye.x, eye.y - sp.getEyeHeight(), eye.z, yaw, pitch);
    }

    private static Vec3 dir(double bearing) {
        double a = Math.toRadians(bearing);
        return new Vec3(Math.sin(a), 0.0, -Math.cos(a));
    }

    private static double ground(ServerLevel level, double x, double z) {
        return level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
    }

    private static Vec3 open(ServerLevel level, Vec3 from, int halfLong, int halfWide, List<Vec3> avoid) {
        Vec3 along = dir(380.0);
        Vec3 across = dir(290.0);

        for (int r = 0; r <= 160; r += 4) {
            int n = Math.max(1, r / 2);

            for (int k = 0; k < n; k++) {
                double a = (Math.PI * 2) * k / n;
                Vec3 c = from.add(Math.cos(a) * r, 0.0, Math.sin(a) * r);
                if (!avoid.stream().anyMatch(qx -> qx.multiply(1.0, 0.0, 1.0).distanceTo(c.multiply(1.0, 0.0, 1.0)) < 45.0)) {
                    int min = Integer.MAX_VALUE;
                    int max = Integer.MIN_VALUE;
                    boolean ok = true;

                    for (int i = -halfLong; i <= halfLong && ok; i += 3) {
                        for (int j = -halfWide; j <= halfWide && ok; j += 3) {
                            Vec3 q = c.add(along.scale(i)).add(across.scale(j));
                            int x = Mth.floor(q.x);
                            int z = Mth.floor(q.z);
                            int h = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                            min = Math.min(min, h);
                            max = Math.max(max, h);
                            ok = max - min <= 1
                                && level.getHeight(Types.MOTION_BLOCKING, x, z) == h
                                && level.getFluidState(new BlockPos(x, h - 1, z)).isEmpty()
                                && !level.getBlockState(new BlockPos(x, h - 1, z)).is(Blocks.SAND);
                        }
                    }

                    if (ok) {
                        return new Vec3(Mth.floor(c.x) + 0.5, min, Mth.floor(c.z) + 0.5);
                    }
                }
            }
        }

        return null;
    }

    private static void server(Minecraft mc, BiConsumer<ServerLevel, ServerPlayer> action) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            action.accept(sp.serverLevel(), sp);
        });
    }

    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> IronDrone.LOGGER.info("SHOW shot: {}", msg.getString()));
    }
}
