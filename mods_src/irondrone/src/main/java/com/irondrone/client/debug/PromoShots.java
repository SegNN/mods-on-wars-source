package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.client.TabletScreen;
import com.irondrone.entity.AirDefence;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.entity.StrelaMissileEntity;
import com.irondrone.item.MissionPlan;
import com.irondrone.mission.ClientTracks;
import com.irondrone.network.StrelaCommandPayload;
import com.irondrone.network.TrackPayload;
import com.irondrone.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

final class PromoShots {
    private final Minecraft mc = Minecraft.getInstance();
    private final List<PromoShots.Phase> phases = new ArrayList<>();
    private final List<UUID> spawned = new CopyOnWriteArrayList<>();
    private int phase;
    private int t;
    private Vec3 start;
    private float startYaw;
    private GameType startMode;
    private long startTime;
    private volatile Vec3 missileAt;
    private volatile Vec3 burstAt;
    private volatile boolean detonated;
    private int mark = -1;
    private final Map<UUID, Strela10Entity.Mode> silenced = new ConcurrentHashMap<>();

    PromoShots() {
        this.phases.add(this::prepare);
        this.phases
            .add(
                this.flyby((EntityType<? extends GuidedMunition>)ModEntities.GERAN2.get(), "geran2", 12700L, new Vec3(-4.5, 0.6, 6.5), new Vec3(6.5, -1.2, 4.5))
            );
        this.phases
            .add(
                this.flyby((EntityType<? extends GuidedMunition>)ModEntities.GERAN4.get(), "geran4", 6000L, new Vec3(-6.0, -2.5, 4.5), new Vec3(5.0, 1.5, -6.0))
            );
        this.phases
            .add(
                this.flyby(
                    (EntityType<? extends GuidedMunition>)ModEntities.BANDEROL.get(), "banderol", 11800L, new Vec3(-5.0, 1.2, -5.5), new Vec3(6.0, -1.0, 5.0)
                )
            );
        this.phases.add(this::salvo);
        this.phases.add(this::strela);
        this.phases.add(this::strike);
        this.phases.add(this::operator);
        this.phases.add(this::laptop);
        this.phases.add(this::finish);
    }

    void tick() {
        if (this.phase < this.phases.size()) {
            if (this.phase < this.phases.size() - 1) {
                this.server(
                    level -> {
                        for (Strela10Entity s : List.copyOf(AirDefence.LOADED)
                            .stream()
                            .filter(Strela10Entity.class::isInstance)
                            .map(Strela10Entity.class::cast)
                            .toList()) {
                            if (!this.spawned.contains(s.getUUID()) && !this.silenced.containsKey(s.getUUID())) {
                                this.silenced.put(s.getUUID(), s.mode());
                                s.setMode(Strela10Entity.Mode.OFF);
                            }
                        }
                    }
                );
            }

            if (this.phases.get(this.phase).tick(this.t++)) {
                this.phase++;
                this.t = 0;
                this.mark = -1;
            }
        }
    }

    private boolean prepare(int t) {
        if (t == 0) {
            this.start = this.mc.player.position();
            this.startYaw = this.mc.player.getYRot();
            this.startMode = this.mc.gameMode.getPlayerMode();
            this.startTime = this.mc.level.getDayTime();
            this.mc.options.hideGui = true;
            this.server(level -> {
                level.setWeatherParameters(12000, 0, false, false);
                this.player().setGameMode(GameType.SPECTATOR);
            });
        }

        return t > 20;
    }

    private PromoShots.Phase flyby(EntityType<? extends GuidedMunition> type, String name, long time, Vec3 side, Vec3 front) {
        return t -> {
            if (t == 0) {
                this.server(level -> {
                    level.setDayTime(time);
                    double y = ground(level, this.start.x - 90.0, this.start.z) + 32.0;
                    GuidedMunition m = (GuidedMunition)type.create(level);
                    m.moveTo(this.start.x - 90.0, y, this.start.z, -90.0F, 0.0F);
                    level.addFreshEntity(m);
                    m.launch(List.of(), new Vec3(this.start.x + 600.0, 0.0, this.start.z), 32.0, null);
                    this.spawned.add(m.getUUID());
                });
            } else {
                if (t >= 90) {
                    this.cleanUp();
                    return t > 92;
                }

                Vec3 offset = t < 72 ? side : front;
                this.follow(this.last(0), offset);
                if (t == 66) {
                    this.grab("promo_" + name + "_flyby");
                } else if (t == 88) {
                    this.grab("promo_" + name + "_front");
                }
            }

            return false;
        };
    }

    private boolean salvo(int t) {
        if (t == 0) {
            this.server(level -> {
                level.setDayTime(1200L);

                for (int ix = 0; ix < 6; ix++) {
                    double x = this.start.x + 8.0 + ix * 3.5;
                    double z = this.start.z + 10.0;
                    GuidedMunition m = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(level);
                    m.moveTo(x, ground(level, x, z), z, -60.0F, 0.0F);
                    level.addFreshEntity(m);
                    this.spawned.add(m.getUUID());
                }
            });
        }

        if (t >= 10 && t < 52 && (t - 10) % 7 == 0) {
            int i = (t - 10) / 7;
            this.server(level -> {
                if (this.spawned.size() > i && level.getEntity(this.spawned.get(i)) instanceof GuidedMunition m) {
                    m.launch(List.of(), new Vec3(this.start.x + 400.0, 0.0, this.start.z - 260.0), 40.0, null);
                }
            });
        }

        this.server(level -> {
            double gy = ground(level, this.start.x + 2.0, this.start.z + 26.0);
            this.camera(new Vec3(this.start.x + 2.0, gy + 1.6, this.start.z + 26.0), new Vec3(this.start.x + 22.0, gy + 9.0, this.start.z + 6.0));
        });
        if (t == 66) {
            this.grab("promo_salvo");
        }

        if (t == 80) {
            this.cleanUp();
        }

        return t > 82;
    }

    private boolean strela(int t) {
        if (t == 0) {
            this.missileAt = null;
            this.burstAt = null;
            this.server(level -> {
                level.setDayTime(11300L);
                double sx = this.start.x;
                double sz = this.start.z + 30.0;
                Strela10Entity s = (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(level);
                s.moveTo(sx, ground(level, sx, sz), sz, 180.0F, 0.0F);
                level.addFreshEntity(s);
                this.spawned.add(s.getUUID());
                GuidedMunition m = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(level);
                double y = ground(level, sx + 120.0, sz - 55.0) + 30.0;
                m.moveTo(sx + 120.0, y, sz - 55.0, 90.0F, 0.0F);
                level.addFreshEntity(m);
                m.launch(List.of(), new Vec3(sx - 400.0, 0.0, sz - 55.0), 30.0, null);
                this.spawned.add(m.getUUID());
            });
        }

        this.server(level -> {
            Vec3 site = new Vec3(this.start.x, ground(level, this.start.x, this.start.z + 30.0), this.start.z + 30.0);
            List<StrelaMissileEntity> missiles = level.getEntitiesOfClass(StrelaMissileEntity.class, new AABB(site, site).inflate(250.0));
            if (!missiles.isEmpty()) {
                this.missileAt = missiles.get(0).position();
            } else if (this.missileAt != null && this.burstAt == null) {
                this.burstAt = this.missileAt;
            }

            if (this.burstAt == null) {
                this.camera(site.add(-11.0, 1.8, 13.0), site.add(8.0, 7.0, -16.0));
            } else {
                this.camera(this.burstAt.add(-22.0, -6.0, 20.0), this.burstAt);
            }
        });
        if (this.missileAt != null && this.mark < 0) {
            this.mark = t;
        }

        if (this.mark >= 0 && t == this.mark + 5) {
            this.grab("promo_strela_launch");
        }

        if (this.burstAt != null && this.mark >= 0 && this.mark < 10000) {
            this.mark = 10000 + t;
        }

        if (this.mark >= 10000 && t == this.mark - 10000 + 3) {
            this.grab("promo_intercept");
        } else if (this.mark >= 10000 && t == this.mark - 10000 + 30) {
            this.grab("promo_intercept_smoke");
        }

        boolean done = this.mark >= 10000 && t > this.mark - 10000 + 32 || t > 500;
        if (done) {
            this.cleanUp();
        }

        return done;
    }

    private boolean strike(int t) {
        if (t == 0) {
            this.detonated = false;
            this.server(level -> {
                level.setDayTime(12900L);
                double tx = this.start.x - 10.0;
                double tz = this.start.z - 50.0;
                Vec3 target = new Vec3(tx, ground(level, tx, tz), tz);
                GuidedMunition m = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(level);
                m.moveTo(tx + 80.0, target.y + 24.0, tz, 90.0F, 0.0F);
                level.addFreshEntity(m);
                m.launch(List.of(), target, 22.0, null);
                this.spawned.add(m.getUUID());
            });
        }

        this.server(level -> {
            double tx = this.start.x - 10.0;
            double tz = this.start.z - 50.0;
            Vec3 target = new Vec3(tx, ground(level, tx, tz), tz);
            this.camera(target.add(-20.0, 5.0, 22.0), target.add(0.0, 4.0, 0.0));
            if (this.last(0) != null && level.getEntity(this.last(0)) instanceof GuidedMunition m && m.getState() == GuidedMunition.State.DETONATED) {
                this.detonated = true;
            }
        });
        if (this.detonated && this.mark < 0) {
            this.mark = t;
        }

        if (this.mark >= 0 && t == this.mark + 3) {
            this.grab("promo_strike");
        } else if (this.mark >= 0 && t == this.mark + 50) {
            this.grab("promo_strike_smoke");
        }

        boolean done = this.mark >= 0 && t > this.mark + 52 || t > 400;
        if (done) {
            this.cleanUp();
        }

        return done;
    }

    private boolean operator(int t) {
        if (t == 0) {
            this.mc.options.hideGui = false;
            this.server(level -> {
                level.setDayTime(5000L);
                this.player().setGameMode(GameType.SURVIVAL);
                double sx = this.start.x;
                double sz = this.start.z + 4.0;
                Strela10Entity sxx = (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(level);
                sxx.moveTo(sx, ground(level, sx, sz), sz, 180.0F, 0.0F);
                sxx.setMode(Strela10Entity.Mode.OFF);
                level.addFreshEntity(sxx);
                this.spawned.add(sxx.getUUID());
                GuidedMunition m = (GuidedMunition)((EntityType)ModEntities.GERAN2.get()).create(level);
                m.moveTo(sx + 90.0, ground(level, sx + 90.0, sz - 70.0) + 32.0, sz - 70.0, 90.0F, 0.0F);
                level.addFreshEntity(m);
                m.launch(List.of(), new Vec3(sx - 400.0, 0.0, sz - 70.0), 32.0, null);
                this.spawned.add(m.getUUID());
            });
        } else if (t == 5) {
            this.server(level -> {
                if (this.last(1) != null && level.getEntity(this.last(1)) instanceof Strela10Entity sx) {
                    this.player().startRiding(sx);
                }
            });
        } else if (t > 8) {
            Entity drone = this.last(0) == null ? null : this.clientEntity(this.last(0));
            if (drone != null) {
                this.mc.player.lookAt(Anchor.EYES, drone.getBoundingBox().getCenter());
            }

            if (this.mc.player.getVehicle() instanceof Strela10Entity s && s.locked() && this.mark < 0) {
                this.mark = t;
            }

            if (this.mark >= 0 && t == this.mark + 4) {
                this.grab("promo_operator");
                PacketDistributor.sendToServer(new StrelaCommandPayload(this.mc.player.getVehicle().getId(), (byte)3, (byte)0), new CustomPacketPayload[0]);
            } else if (this.mark >= 0 && t == this.mark + 14) {
                this.grab("promo_operator_launch");
            }
        }

        boolean done = this.mark >= 0 && t > this.mark + 16 || t > 300;
        if (done) {
            this.server(level -> this.player().stopRiding());
            this.cleanUp();
        }

        return done;
    }

    private boolean laptop(int t) {
        if (t == 0) {
            this.server(level -> {
                this.player().setGameMode(GameType.SPECTATOR);
                this.player().teleportTo(level, this.start.x, this.start.y, this.start.z, this.startYaw, 0.0F);
            });
        } else if (t == 10) {
            BlockPos p = BlockPos.containing(this.start);
            MissionPlan plan = new MissionPlan(
                "geran2",
                Optional.of(p.offset(-60, 0, 40)),
                List.of(p.offset(-20, 0, -30), p.offset(40, 0, -50), p.offset(90, 0, -10)),
                Optional.of(p.offset(120, 0, 50)),
                60,
                new MissionPlan.Salvo(6, 10, 3)
            );
            TabletScreen.setPanels(true, true);
            ClientTracks.accept(
                List.of(
                    new TrackPayload.Track(-1, "geran2", p.getX() + 30, p.getY() + 60, p.getZ() - 42, 250.0F, (byte)2, p.getX() + 120, p.getZ() + 50),
                    new TrackPayload.Track(-2, "geran4", p.getX() + 95, p.getY() + 40, p.getZ() + 25, 340.0F, (byte)3, p.getX() + 120, p.getZ() + 50),
                    new TrackPayload.Track(-3, "banderol", p.getX() - 40, p.getY() + 20, p.getZ() + 20, 200.0F, (byte)1, p.getX() + 120, p.getZ() + 50)
                )
            );
            this.mc.setScreen(new TabletScreen(InteractionHand.MAIN_HAND, null, plan));
        } else if (t == 30) {
            this.grab("promo_laptop");
        } else if (t == 32) {
            this.mc.setScreen(null);
        }

        return t > 34;
    }

    private boolean finish(int t) {
        if (t == 0) {
            this.mc.options.hideGui = false;
            this.server(
                level -> {
                    level.setDayTime(this.startTime);
                    this.player().setGameMode(this.startMode);

                    for (Strela10Entity s : List.copyOf(AirDefence.LOADED)
                        .stream()
                        .filter(Strela10Entity.class::isInstance)
                        .map(Strela10Entity.class::cast)
                        .toList()) {
                        Strela10Entity.Mode mode = this.silenced.get(s.getUUID());
                        if (mode != null) {
                            s.setMode(mode);
                        }
                    }

                    this.player().teleportTo(level, this.start.x, this.start.y, this.start.z, this.startYaw, 0.0F);
                }
            );
        } else if (t == 10) {
            this.mc.stop();
        }

        return false;
    }

    private ServerPlayer player() {
        return this.mc.getSingleplayerServer().getPlayerList().getPlayer(this.mc.player.getUUID());
    }

    private void server(Consumer<ServerLevel> action) {
        IntegratedServer server = this.mc.getSingleplayerServer();
        server.execute(() -> action.accept(this.player().serverLevel()));
    }

    private static double ground(ServerLevel level, double x, double z) {
        return level.getHeight(Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
    }

    private void camera(Vec3 eye, Vec3 at) {
        Vec3 d = at.subtract(eye);
        float yaw = (float)(Mth.atan2(-d.x, d.z) * 180.0F / (float)Math.PI);
        float pitch = (float)(-Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 180.0F / (float)Math.PI);
        ServerPlayer p = this.player();
        p.teleportTo(p.serverLevel(), eye.x, eye.y - p.getEyeHeight(), eye.z, yaw, pitch);
    }

    private void follow(UUID id, Vec3 offset) {
        Entity e = id == null ? null : this.clientEntity(id);
        if (e != null) {
            LocalPlayer p = this.mc.player;
            Vec3 centre = e.getBoundingBox().getCenter();
            Vec3 eye = centre.add(offset).subtract(0.0, p.getEyeHeight(), 0.0);
            Vec3 eyeO = eye.add(e.xo - e.getX(), e.yo - e.getY(), e.zo - e.getZ());
            Vec3 d = offset.scale(-1.0);
            float yaw = (float)(Mth.atan2(-d.x, d.z) * 180.0F / (float)Math.PI);
            float pitch = (float)(-Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 180.0F / (float)Math.PI);
            p.setDeltaMovement(Vec3.ZERO);
            p.setPos(eye.x, eye.y, eye.z);
            p.xo = eyeO.x;
            p.yo = eyeO.y;
            p.zo = eyeO.z;
            p.setYRot(yaw);
            p.setXRot(pitch);
            p.yRotO = yaw;
            p.xRotO = pitch;
        }
    }

    private UUID last(int back) {
        int i = this.spawned.size() - 1 - back;
        return i >= 0 ? this.spawned.get(i) : null;
    }

    private Entity clientEntity(UUID id) {
        for (Entity e : this.mc.level.entitiesForRendering()) {
            if (e.getUUID().equals(id)) {
                return e;
            }
        }

        return null;
    }

    private void cleanUp() {
        List<UUID> ids = List.copyOf(this.spawned);
        this.spawned.clear();
        this.server(level -> {
            for (UUID id : ids) {
                Entity e = level.getEntity(id);
                if (e != null) {
                    e.discard();
                }
            }

            for (StrelaMissileEntity m : level.getEntitiesOfClass(StrelaMissileEntity.class, new AABB(this.start, this.start).inflate(400.0))) {
                m.discard();
            }
        });
    }

    private void grab(String name) {
        Screenshot.grab(this.mc.gameDirectory, name + ".png", this.mc.getMainRenderTarget(), msg -> IronDrone.LOGGER.info("Promo shot: {}", msg.getString()));
    }

    private interface Phase {
        boolean tick(int var1);
    }
}
