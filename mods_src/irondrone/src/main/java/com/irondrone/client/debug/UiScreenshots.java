package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.client.AirDefenceConsoleScreen;
import com.irondrone.client.BakedModels;
import com.irondrone.client.BukConsoleScreen;
import com.irondrone.client.ClientAirPicture;
import com.irondrone.client.ClientHooks;
import com.irondrone.client.GroundFires;
import com.irondrone.client.MunitionEffects;
import com.irondrone.client.OrionCameraView;
import com.irondrone.client.RadarClient;
import com.irondrone.client.TabletScreen;
import com.irondrone.client.ThermalSight;
import com.irondrone.client.map.TabletMapView;
import com.irondrone.entity.ArmyTruckEntity;
import com.irondrone.entity.BukEntity;
import com.irondrone.entity.CannonAirDefence;
import com.irondrone.entity.CommandPostEntity;
import com.irondrone.entity.GepardEntity;
import com.irondrone.entity.Geran2Entity;
import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.LaunchRail;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.OrionEntity;
import com.irondrone.entity.SkynexEntity;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.entity.StrelaMissileEntity;
import com.irondrone.item.GepardItem;
import com.irondrone.item.MissionPlan;
import com.irondrone.item.TabletLink;
import com.irondrone.mission.ClientTracks;
import com.irondrone.mission.OrionCamera;
import com.irondrone.mission.SalvoScheduler;
import com.irondrone.network.AirDefenceReportPayload;
import com.irondrone.network.AirPicturePayload;
import com.irondrone.network.RadarContactsPayload;
import com.irondrone.network.SitesPayload;
import com.irondrone.network.TrackPayload;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import com.irondrone.registry.ModTabs;
import com.mojang.blaze3d.platform.InputConstants.Key;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class UiScreenshots {
    private static final String NAME = System.getProperty("irondrone.uiShot");
    private static final int[] SCALES = new int[]{2, 3, 4};
    private static int ticks = -1;
    private static int shot;
    private static PromoShots promo;
    private static int mark = -1;
    private static UUID sceneStrela;
    private static UUID sceneDrone;
    private static int showMark = -1;
    private static Vec3 playLast;
    private static Vec3 playLastServer;
    private static final Vec3 PLAY_HOME = new Vec3(923.5, 72.0, -269.5);
    private static float playLastHeave;
    private static final List<BlockPos> scenePlaced = new ArrayList<>();
    private static Vec3 sceneEdge;
    private static final List<UUID> benchSpawned = new ArrayList<>();
    private static final List<Integer> benchFps = new ArrayList<>();
    private static final List<Double> benchMspt = new ArrayList<>();
    private static Vec3 benchEye = Vec3.ZERO;
    private static float benchYaw;
    private static final List<Entity> rampsSpawned = new ArrayList<>();
    private static final List<BlockPos> rampDeck = new ArrayList<>();
    private static UUID tabletOrion = new UUID(0L, 0L);
    private static final List<Entity> impactsSpawned = new ArrayList<>();
    private static Vec3 impactsBack = Vec3.ZERO;
    private static Vec3 nfxHit = Vec3.ZERO;
    private static int camOrion = -1;
    private static ArmyTruckEntity overturned;
    private static final List<Entity> effectsSpawned = new ArrayList<>();
    private static ItemStack manpadsKept = ItemStack.EMPTY;
    private static final List<UiScreenshots.Ride> RIDES = List.of(
        new UiScreenshots.Ride(ModEntities.HMMWV, 0, "hmmwv_driver"),
        new UiScreenshots.Ride(ModEntities.HMMWV, 3, "hmmwv_rear"),
        new UiScreenshots.Ride(ModEntities.KAMAZ, 0, "kamaz_driver"),
        new UiScreenshots.Ride(ModEntities.KAMAZ, 1, "kamaz_passenger"),
        new UiScreenshots.Ride(ModEntities.KAMAZ, 2, "kamaz_bench"),
        new UiScreenshots.Ride(ModEntities.KAMAZ_KP, 3, "kamaz_kp_console"),
        new UiScreenshots.Ride(ModEntities.MAN, 0, "man_driver"),
        new UiScreenshots.Ride(ModEntities.MAN, 3, "man_bench"),
        new UiScreenshots.Ride(ModEntities.MAN_KP, 2, "man_kp_console"),
        new UiScreenshots.Ride(ModEntities.SKYNEX, 1, "skynex_driver"),
        new UiScreenshots.Ride(ModEntities.SKYNEX, 0, "skynex_gunner"),
        new UiScreenshots.Ride(ModEntities.GEPARD, 0, "gepard_gunner")
    );
    private static Vec3 ridersFrom;
    private static Vec3 ridersSpot;
    private static CommandPostEntity consolePost;
    private static AirDefenceConsoleScreen console;

    private UiScreenshots() {
    }

    public static boolean enabled() {
        return NAME != null;
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null) {
            ticks++;
            mc.options.pauseOnLostFocus = false;
            if ("strela".equals(NAME)) {
                strelaScene(mc);
            } else if ("buk".equals(NAME)) {
                bukScene(mc);
            } else if ("console".equals(NAME)) {
                consoleScene(mc);
            } else if ("effects".equals(NAME)) {
                effectsScene(mc);
            } else if ("lamps".equals(NAME)) {
                lampsScene(mc);
            } else if ("manpads".equals(NAME)) {
                manpadsScene(mc);
            } else if ("laptop".equals(NAME)) {
                LaptopShots.tick(mc, ticks);
            } else if ("container".equals(NAME)) {
                ContainerShots.tick(mc, ticks);
            } else if ("markings".equals(NAME)) {
                MarkingShots.tick(mc, ticks);
            } else if ("ghost".equals(NAME)) {
                GhostShots.tick(mc, ticks);
            } else if ("tilt".equals(NAME)) {
                TiltShots.tick(mc, ticks);
            } else if ("blast".equals(NAME)) {
                BlastShots.tick(mc, ticks);
            } else if ("ballistic".equals(NAME)) {
                BallisticShots.tick(mc, ticks);
            } else if ("nightblast".equals(NAME)) {
                NightBlastShots.tick(mc, ticks);
            } else if ("strike".equals(NAME)) {
                StrikeShots.tick(mc, ticks);
            } else if ("groundblast".equals(NAME)) {
                GroundBlastShots.tick(mc, ticks);
            } else if ("salvoload".equals(NAME)) {
                SalvoLoadShots.tick(mc, ticks);
            } else if ("rocketcheck".equals(NAME)) {
                RocketCheckShots.tick(mc, ticks);
            } else if ("glowcheck".equals(NAME)) {
                GlowCheckShots.tick(mc, ticks);
            } else if ("reload".equals(NAME)) {
                ReloadShots.tick(mc, ticks);
            } else if ("store".equals(NAME)) {
                StoreShots.tick(mc, ticks);
            } else if ("look".equals(NAME)) {
                LookShots.tick(mc, ticks);
            } else if ("orion".equals(NAME)) {
                OrionShots.tick(mc, ticks);
            } else if ("orionstrike".equals(NAME)) {
                OrionStrikeShots.tick(mc, ticks);
            } else if ("riders".equals(NAME)) {
                ridersScene(mc);
            } else if ("dash".equals(NAME)) {
                dashScene(mc);
            } else if ("board".equals(NAME)) {
                boardScene(mc);
            } else if ("pc".equals(NAME)) {
                pcScene(mc);
            } else if ("skyturn".equals(NAME)) {
                skynexTurnScene(mc);
            } else if ("overturn".equals(NAME)) {
                overturnScene(mc);
            } else if ("vehicles".equals(NAME)) {
                VehicleShots.tick(mc, ticks);
            } else if ("promo".equals(NAME)) {
                if (promo == null) {
                    promo = ticks > 60 ? new PromoShots() : null;
                }

                if (promo != null) {
                    promo.tick();
                }
            } else if ("mapicons".equals(NAME)) {
                mapIcons(mc);
            } else if ("orioncam".equals(NAME)) {
                orionCam(mc);
            } else if ("creative".equals(NAME)) {
                creativeTab(mc);
            } else if ("nightfx".equals(NAME)) {
                nightEffects(mc);
            } else if ("impacts".equals(NAME)) {
                impacts(mc);
            } else if ("tabletramps".equals(NAME)) {
                tabletRamps(mc);
            } else if ("mapbench".equals(NAME)) {
                mapBench(mc);
            } else if ("bench".equals(NAME)) {
                bench(mc);
            } else if ("bench50".equals(NAME)) {
                bench50(mc);
            } else if ("gepard".equals(NAME)) {
                gepardScene(mc);
            } else if ("gepardlist".equals(NAME)) {
                if (ticks == 60) {
                    IntegratedServer server = mc.getSingleplayerServer();
                    UUID uuid = mc.player.getUUID();
                    server.execute(
                        () -> {
                            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                            IronDrone.LOGGER.info("GLIST player at {}", sp.position());

                            for (GepardEntity g : sp.serverLevel().getEntitiesOfClass(GepardEntity.class, sp.getBoundingBox().inflate(400.0))) {
                                IronDrone.LOGGER
                                    .info(
                                        "GLIST {} at {} yaw {} owner {} wreck {} age {}",
                                        new Object[]{g.getUUID(), g.position(), g.getYRot(), g.owner(), g.isWreck(), g.tickCount}
                                    );
                            }
                        }
                    );
                } else if (ticks == 70) {
                    mc.stop();
                }
            } else if ("strelashow".equals(NAME)) {
                strelaShow(mc);
            } else if ("gepardplay".equals(NAME)) {
                gepardPlay(mc);
            } else if ("gepardrive".equals(NAME)) {
                gepardDrive(mc);
            } else if ("strelaui".equals(NAME)) {
                strelaControls(mc);
            } else {
                if (ticks == 60) {
                    setScale(mc, SCALES[0]);
                    open(mc);
                } else if (ticks > 60 && shot < SCALES.length && (ticks - 60) % 30 == 20) {
                    Screenshot.grab(
                        mc.gameDirectory,
                        NAME + "_s" + SCALES[shot] + ".png",
                        mc.getMainRenderTarget(),
                        msg -> IronDrone.LOGGER.info("UI screenshot: {}", msg.getString())
                    );
                    shot++;
                    if (shot < SCALES.length) {
                        setScale(mc, SCALES[shot]);
                        open(mc);
                    }
                } else if (shot >= SCALES.length && ticks == 156 && mc.screen instanceof TabletScreen ts) {
                    ts.debugClickField();
                } else if (shot >= SCALES.length && ticks == 162 && mc.screen instanceof TabletScreen ts) {
                    IronDrone.LOGGER.info("UI pick: FP-2 tile {}", ts.debugClickTile(MunitionTypes.FP2) ? "clicked" : "not drawn");
                } else if (shot >= SCALES.length && ticks == 170 && mc.screen instanceof TabletScreen ts) {
                    IronDrone.LOGGER.info("UI pick: the plan's munition is now {}", ts.plan().munition());
                    grab(mc, "tablet_pick_fp2");
                } else if (shot >= SCALES.length && ticks >= 179) {
                    mc.stop();
                }
            }
        }
    }

    private static void strelaScene(Minecraft mc) {
        if (ticks == 60) {
            mc.options.hideGui = true;
            IntegratedServer server = mc.getSingleplayerServer();
            UUID uuid = mc.player.getUUID();
            float yaw = mc.player.getYRot();
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(6000L);
                Vec3 fwd = Vec3.directionFromRotation(0.0F, yaw);
                Vec3 right = new Vec3(-fwd.z, 0.0, fwd.x).scale(-1.0);
                Vec3 base = sp.position().add(fwd.scale(14.0));
                int y = level.getHeight(Types.MOTION_BLOCKING, (int)base.x, (int)base.z);
                Strela10Entity strela = (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(level);
                strela.moveTo(base.x, y, base.z, yaw + 90.0F, 0.0F);
                level.addFreshEntity(strela);
                sceneStrela = strela.getUUID();
                Geran2Entity drone = (Geran2Entity)((EntityType)ModEntities.GERAN2.get()).create(level);
                Vec3 from = base.add(right.scale(90.0)).add(fwd.scale(40.0));
                drone.moveTo(from.x, y + 30, from.z, yaw + 90.0F, 0.0F);
                level.addFreshEntity(drone);
                drone.launch(List.of(), base.add(right.scale(-150.0)).add(fwd.scale(40.0)), 30.0, null);
                sceneDrone = drone.getUUID();
            });
            mc.player.setXRot(8.0F);
        } else if (ticks == 165) {
            IntegratedServer server = mc.getSingleplayerServer();
            UUID uuid = mc.player.getUUID();
            float yaw = mc.player.getYRot();
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                Vec3 fwd = Vec3.directionFromRotation(0.0F, yaw);
                Vec3 right = new Vec3(-fwd.z, 0.0, fwd.x).scale(-1.0);
                Vec3 at = sp.position().add(fwd.scale(24.0)).add(right.scale(-7.0));
                int y = level.getHeight(Types.MOTION_BLOCKING, (int)at.x, (int)at.z);
                Geran2Entity drone = (Geran2Entity)((EntityType)ModEntities.GERAN2.get()).create(level);
                drone.moveTo(at.x, y + 0.5, at.z, yaw, 0.0F);
                level.addFreshEntity(drone);
                drone.detonate();
            });
        } else if (ticks == 120 || ticks == 135 || ticks == 150 || ticks == 168 || ticks == 175 || ticks == 220) {
            String name = switch (ticks) {
                case 120 -> "aim";
                case 135 -> "trail";
                case 150 -> "fire";
                case 168 -> "blast";
                case 175 -> "blast2";
                default -> "smoke";
            };
            Screenshot.grab(
                mc.gameDirectory, "strela_" + name + ".png", mc.getMainRenderTarget(), msg -> IronDrone.LOGGER.info("UI screenshot: {}", msg.getString())
            );
        } else if (ticks == 225) {
            cleanUp(mc);
        } else if (ticks == 230) {
            mc.stop();
        }
    }

    private static void strelaControls(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 60) {
            setScale(mc, 2);
            float yaw = mc.player.getYRot();
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(6000L);
                Vec3 fwd = Vec3.directionFromRotation(0.0F, yaw);
                Vec3 right = new Vec3(-fwd.z, 0.0, fwd.x).scale(-1.0);
                Vec3 base = sp.position().add(fwd.scale(5.0));
                int y = level.getHeight(Types.MOTION_BLOCKING, (int)base.x, (int)base.z);
                Strela10Entity strela = (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(level);
                strela.moveTo(base.x, y, base.z, yaw, 0.0F);
                strela.setMode(Strela10Entity.Mode.OFF);
                level.addFreshEntity(strela);
                sceneStrela = strela.getUUID();
                Geran2Entity drone = (Geran2Entity)((EntityType)ModEntities.GERAN2.get()).create(level);
                Vec3 from = base.add(right.scale(70.0)).add(fwd.scale(70.0));
                drone.moveTo(from.x, y + 35, from.z, yaw + 90.0F, 0.0F);
                level.addFreshEntity(drone);
                drone.launch(List.of(), base.add(right.scale(-200.0)).add(fwd.scale(70.0)), 35.0, null);
                sceneDrone = drone.getUUID();
            });
        } else if (ticks == 95) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                if (sp.serverLevel().getEntity(sceneStrela) instanceof Strela10Entity s) {
                    sp.startRiding(s);
                }
            });
        } else if (ticks > 100 && ticks < 160) {
            mc.level
                .getEntitiesOfClass(GuidedMunition.class, mc.player.getBoundingBox().inflate(300.0))
                .stream()
                .findFirst()
                .ifPresent(d -> mc.player.lookAt(Anchor.EYES, d.getBoundingBox().getCenter()));
            if (ticks == 112) {
                grab(mc, "strela_hud_locking");
            } else if (ticks == 150) {
                grab(mc, "strela_hud");
            }
        } else if (ticks == 165) {
            cleanUp(mc);
        } else if (ticks == 175) {
            mc.stop();
        }
    }

    private static void gepardScene(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 60) {
            mc.options.hideGui = true;
            float yaw = Math.round(mc.player.getYRot() / 90.0F) * 90.0F;
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(5000L);
                Vec3 fwd = Vec3.directionFromRotation(0.0F, yaw);
                Vec3 right = new Vec3(-fwd.z, 0.0, fwd.x).scale(-1.0);
                Vec3 eye = flatSpot(level, sp.position().add(fwd.scale(-40.0)), fwd);
                Types type = Types.MOTION_BLOCKING_NO_LEAVES;
                int ey = level.getHeight(type, (int)eye.x, (int)eye.z);
                Vec3 base = eye.add(fwd.scale(10.0)).add(right.scale(2.0));
                int y = level.getHeight(type, (int)base.x, (int)base.z);
                sp.teleportTo(level, eye.x, ey + 3, eye.z, yaw + 12.0F, 8.0F);
                GepardEntity gepard = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(level);
                gepard.moveTo(base.x, y, base.z, yaw + 90.0F, 0.0F);
                level.addFreshEntity(gepard);
                sceneStrela = gepard.getUUID();
                Geran2Entity drone = (Geran2Entity)((EntityType)ModEntities.GERAN2.get()).create(level);
                Vec3 from = base.add(right.scale(110.0)).add(fwd.scale(60.0));
                drone.moveTo(from.x, y + 30, from.z, yaw + 90.0F, 0.0F);
                level.addFreshEntity(drone);
                drone.launch(List.of(), base.add(right.scale(-200.0)).add(fwd.scale(60.0)), 30.0, null);
                sceneDrone = drone.getUUID();
            });
        } else if (ticks == 100 || ticks == 112) {
            grab(mc, ticks == 100 ? "gepard_bot" : "gepard_bot2");
        } else if (ticks == 125) {
            mc.options.hideGui = false;
        } else if (ticks == 140) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                if (level.getEntity(sceneStrela) instanceof GepardEntity g) {
                    g.setMode(Strela10Entity.Mode.OFF);
                    sp.startRiding(g);
                }

                Vec3 p = sp.position();
                Geran2Entity drone = (Geran2Entity)((EntityType)ModEntities.GERAN2.get()).create(level);
                drone.moveTo(p.x + 50.0, p.y + 18.0, p.z + 35.0, 90.0F, 0.0F);
                level.addFreshEntity(drone);
                drone.launch(List.of(), new Vec3(p.x - 300.0, 0.0, p.z + 35.0), 18.0, null);
            });
        } else if (ticks > 145 && ticks < 200) {
            mc.level
                .getEntitiesOfClass(GuidedMunition.class, mc.player.getBoundingBox().inflate(200.0), GuidedMunition::isFlying)
                .stream()
                .findFirst()
                .ifPresent(d -> mc.player.lookAt(Anchor.EYES, d.getBoundingBox().getCenter()));
            if (ticks == 155) {
                grab(mc, "gepard_lead");
                KeyMapping.click(ThermalSight.KEY.getKey());
            } else if (ticks == 163) {
                grab(mc, "gepard_thermal");
                KeyMapping.click(ThermalSight.KEY.getKey());
            } else if (ticks == 170) {
                KeyMapping.set(mc.options.keyAttack.getKey(), true);
            } else if (ticks == 180) {
                grab(mc, "gepard_sight");
                KeyMapping.set(mc.options.keyAttack.getKey(), false);
            }
        } else if (ticks == 205) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.stopRiding();
                ServerLevel level = sp.serverLevel();
                if (level.getEntity(sceneStrela) instanceof GepardEntity g) {
                    Vec3 at = g.position();
                    Vec3 side = Vec3.directionFromRotation(0.0F, g.getYRot() + 90.0F);
                    Vec3 eye = at.add(side.scale(13.0)).add(0.0, 4.0, 0.0);
                    sp.teleportTo(level, eye.x, eye.y, eye.z, g.getYRot() - 90.0F, 14.0F);
                    Geran2Entity drone = (Geran2Entity)((EntityType)ModEntities.GERAN2.get()).create(level);
                    drone.moveTo(at.x + 40.0, at.y + 20.0, at.z + 10.0, 0.0F, 0.0F);
                    level.addFreshEntity(drone);
                    drone.launch(List.of(), at, 20.0, null);
                    sceneDrone = drone.getUUID();
                }
            });
        } else if (ticks > 205 && ticks < 420) {
            Optional<GepardEntity> wreck = mc.level
                .getEntitiesOfClass(GepardEntity.class, mc.player.getBoundingBox().inflate(40.0))
                .stream()
                .filter(GroundVehicle::isWreck)
                .findFirst();
            if (wreck.isPresent() && mark < 0) {
                mark = ticks;
            }

            if (mark > 0 && ticks == mark + 6) {
                grab(mc, "gepard_destroy");
            } else if (mark > 0 && ticks == mark + 70) {
                grab(mc, "gepard_wreck");
            } else if (mark > 0 && ticks == mark + 75) {
                cleanUp(mc);
            } else if (mark > 0 && ticks == mark + 85) {
                mc.stop();
            }
        } else if (ticks == 420) {
            cleanUp(mc);
        } else if (ticks == 430) {
            mc.stop();
        }
    }

    private static void strelaShow(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        Options keys = mc.options;
        if (ticks == 50) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.teleportTo(sp.serverLevel(), PLAY_HOME.x, PLAY_HOME.y, PLAY_HOME.z, -90.0F, 10.0F);
            });
        } else if (ticks == 60) {
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(5000L);
                Vec3 fwd = new Vec3(1.0, 0.0, 0.0);
                Vec3 at = flatSpot(level, sp.position().add(fwd.scale(-30.0)), fwd);
                int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(at.x), (int)Math.floor(at.z));
                Strela10Entity strela = (Strela10Entity)((EntityType)ModEntities.STRELA10.get()).create(level);
                strela.moveTo(Math.floor(at.x) + 0.5, y, Math.floor(at.z) + 0.5, -90.0F, 0.0F);
                strela.setMode(Strela10Entity.Mode.OFF);
                level.addFreshEntity(strela);
                sceneStrela = strela.getUUID();
            });
        } else if (ticks == 70) {
            withStrela(server, uuid, s -> s.autopilot(1.0F, 0.0F));
        } else if (ticks == 128) {
            withStrela(server, uuid, s -> s.autopilot(0.0F, 0.0F));
        }

        if (ticks > 60 && ticks < 150) {
            double away = ticks < 112 ? 10.0 : 4.2;
            double up = ticks < 112 ? 2.5 : 0.5;
            double ahead = ticks < 112 ? 2.5 : -0.5;
            server.execute(
                () -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    if (sp.serverLevel().getEntity(sceneStrela) instanceof Strela10Entity g) {
                        Vec3 fwd = Vec3.directionFromRotation(0.0F, g.getYRot());
                        Vec3 left = new Vec3(fwd.z, 0.0, -fwd.x);
                        Vec3 eye = g.position().add(left.scale(away)).add(fwd.scale(ahead)).add(0.0, up, 0.0);
                        Vec3 look = g.position().add(0.0, ticks < 112 ? 1.3 : 0.5, 0.0).subtract(eye);
                        sp.teleportTo(
                            sp.serverLevel(),
                            eye.x,
                            eye.y,
                            eye.z,
                            (float)(Math.atan2(-look.x, look.z) * 180.0 / Math.PI),
                            (float)(-Math.atan2(look.y, Math.hypot(look.x, look.z)) * 180.0 / Math.PI)
                        );
                    }
                }
            );
        }

        if (ticks == 105) {
            grab(mc, "strela_drive");
        } else if (ticks == 122) {
            grab(mc, "strela_tracks");
        } else if (ticks == 150) {
            server.execute(
                () -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    ServerLevel level = sp.serverLevel();
                    if (level.getEntity(sceneStrela) instanceof Strela10Entity g) {
                        g.setMode(Strela10Entity.Mode.ALL);
                        Vec3 fwd = Vec3.directionFromRotation(0.0F, g.getYRot());
                        Vec3 left = new Vec3(fwd.z, 0.0, -fwd.x);
                        Vec3 eye = g.position().add(fwd.scale(9.0)).add(left.scale(7.0)).add(0.0, 2.5, 0.0);
                        Vec3 look = g.position().add(0.0, 1.8, 0.0).subtract(eye);
                        sp.teleportTo(
                            level,
                            eye.x,
                            eye.y,
                            eye.z,
                            (float)(Math.atan2(-look.x, look.z) * 180.0 / Math.PI),
                            (float)(-Math.atan2(look.y, Math.hypot(look.x, look.z)) * 180.0 / Math.PI)
                        );
                        Geran2Entity drone = (Geran2Entity)((EntityType)ModEntities.GERAN2.get()).create(level);
                        Vec3 from = g.position().add(fwd.scale(110.0)).add(left.scale(-40.0));
                        drone.moveTo(from.x, g.getY() + 35.0, from.z, 0.0F, 0.0F);
                        level.addFreshEntity(drone);
                        drone.launch(List.of(), g.position().add(fwd.scale(-200.0)), 35.0, null);
                        sceneDrone = drone.getUUID();
                    }
                }
            );
            showMark = -1;
        } else if (ticks > 150 && ticks < 260) {
            List<StrelaMissileEntity> missiles = mc.level.getEntitiesOfClass(StrelaMissileEntity.class, mc.player.getBoundingBox().inflate(40.0));
            if (ticks == 170) {
                grab(mc, "strela_lids");
            }

            if (!missiles.isEmpty() && showMark < 0) {
                showMark = ticks;
            }

            if (showMark > 0 && ticks == showMark + 2) {
                grab(mc, "strela_launch");
            } else if (showMark > 0 && ticks == showMark + 8) {
                grab(mc, "strela_launch2");
            }
        } else if (ticks == 262) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                if (sp.serverLevel().getEntity(sceneStrela) instanceof Strela10Entity g) {
                    g.setMode(Strela10Entity.Mode.OFF);
                    g.board(sp, 1);
                }
            });
        } else if (ticks > 262 && ticks <= 270 && mc.player.getVehicle() != null) {
            mc.options.hideGui = false;
            mc.player.setYRot(mc.player.getVehicle().getYRot());
            mc.player.setXRot(14.0F);
            if (ticks == 270) {
                KeyMapping.set(keys.keyUp.getKey(), true);
            }
        } else if (ticks == 300) {
            grab(mc, "strela_driver");
            KeyMapping.set(keys.keyUp.getKey(), false);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (ticks == 312) {
            grab(mc, "strela_driver_3p");
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
        } else if (ticks == 320) {
            server.execute(
                () -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    sp.stopRiding();
                    ServerLevel level = sp.serverLevel();
                    level.setDayTime(13200L);
                    if (level.getEntity(sceneStrela) instanceof Strela10Entity g) {
                        Vec3 fwd = Vec3.directionFromRotation(0.0F, g.getYRot());
                        Vec3 left = new Vec3(fwd.z, 0.0, -fwd.x);
                        Vec3 eye = g.position().add(left.scale(10.0)).add(fwd.scale(5.0)).add(0.0, 4.0, 0.0);
                        Vec3 look = g.position().add(0.0, 1.0, 0.0).subtract(eye);
                        sp.teleportTo(
                            level,
                            eye.x,
                            eye.y,
                            eye.z,
                            (float)(Math.atan2(-look.x, look.z) * 180.0 / Math.PI),
                            (float)(-Math.atan2(look.y, Math.hypot(look.x, look.z)) * 180.0 / Math.PI)
                        );
                    }
                }
            );
        } else if (ticks == 326) {
            withStrela(server, uuid, s -> s.hurt(s.level().damageSources().explosion(null, null), 500.0F));
        } else if (ticks == 334) {
            grab(mc, "strela_destroy");
        } else if (ticks == 400) {
            grab(mc, "strela_wreck");
        } else if (ticks == 410) {
            cleanUp(mc);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.serverLevel().setDayTime(5000L);
                sp.teleportTo(sp.serverLevel(), PLAY_HOME.x, PLAY_HOME.y, PLAY_HOME.z, -90.0F, 10.0F);
            });
        } else if (ticks == 420) {
            mc.stop();
        }
    }

    private static void withStrela(MinecraftServer server, UUID player, Consumer<Strela10Entity> action) {
        server.execute(() -> {
            if (server.getPlayerList().getPlayer(player).serverLevel().getEntity(sceneStrela) instanceof Strela10Entity s) {
                action.accept(s);
            }
        });
    }

    private static void gepardPlay(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        Options keys = mc.options;
        if (ticks == 50) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.teleportTo(sp.serverLevel(), PLAY_HOME.x, PLAY_HOME.y, PLAY_HOME.z, -90.0F, 10.0F);
            });
        } else if (ticks == 60) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            server.execute(
                () -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    ServerLevel level = sp.serverLevel();
                    level.setDayTime(5000L);
                    sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)ModItems.GEPARD.get()));
                    HashSet<UUID> before = new HashSet<>();
                    level.getEntitiesOfClass(GepardEntity.class, sp.getBoundingBox().inflate(60.0)).forEach(g -> before.add(g.getUUID()));

                    for (int tries = 0; tries < 24; tries++) {
                        float look = sp.getYRot() + (tries % 3 - 1) * 25;
                        Vec3 at = sp.position().add(Vec3.directionFromRotation(0.0F, look).scale(8 + tries / 3 * 3));
                        int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(at.x), (int)Math.floor(at.z));
                        BlockPos ground = BlockPos.containing(at.x, y - 1, at.z);
                        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(ground).add(0.0, 0.5, 0.0), Direction.UP, ground, false);
                        sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)ModItems.GEPARD.get()));
                        InteractionResult result = ((GepardItem)ModItems.GEPARD.get()).useOn(new UseOnContext(sp, InteractionHand.MAIN_HAND, hit));
                        IronDrone.LOGGER.info("GPLAY placed: {} at {}", result, ground.above());
                        if (result.consumesAction()) {
                            break;
                        }
                    }

                    sceneStrela = null;
                    level.getEntitiesOfClass(GepardEntity.class, sp.getBoundingBox().inflate(60.0), g -> !before.contains(g.getUUID()))
                        .stream()
                        .findFirst()
                        .ifPresent(g -> sceneStrela = g.getUUID());
                    if (sceneStrela == null) {
                        IronDrone.LOGGER.info("GPLAY nothing placed, stopping");
                    }
                }
            );
        } else {
            if (ticks == 66 && sceneStrela == null) {
                mc.stop();
                return;
            }

            if (ticks == 70) {
                server.execute(() -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    if (sceneStrela != null && sp.serverLevel().getEntity(sceneStrela) instanceof GepardEntity g) {
                        IronDrone.LOGGER.info("GPLAY boarded: {}", g.board(sp, 1));
                    }
                });
            } else if (ticks == 76 && mc.player.getVehicle() != null) {
                mc.player.setYRot(mc.player.getVehicle().getYRot());
                mc.player.setXRot(20.0F);
            }
        }

        if (ticks == 80) {
            KeyMapping.set(keys.keyUp.getKey(), true);
        } else if (ticks == 130) {
            KeyMapping.set(keys.keyLeft.getKey(), true);
        } else if (ticks == 170) {
            KeyMapping.set(keys.keyLeft.getKey(), false);
            KeyMapping.set(keys.keyRight.getKey(), true);
        } else if (ticks == 210) {
            KeyMapping.set(keys.keyRight.getKey(), false);
            KeyMapping.set(keys.keyUp.getKey(), false);
            KeyMapping.set(keys.keyDown.getKey(), true);
        } else if (ticks == 260) {
            KeyMapping.set(keys.keyDown.getKey(), false);
            KeyMapping.set(keys.keyUp.getKey(), true);
            KeyMapping.set(keys.keyRight.getKey(), true);
        } else if (ticks == 300) {
            KeyMapping.set(keys.keyUp.getKey(), false);
            KeyMapping.set(keys.keyRight.getKey(), false);
        } else if (ticks == 330) {
            IronDrone.LOGGER.info("GPLAY getting out");
            KeyMapping.set(keys.keyShift.getKey(), true);
        } else if (ticks == 335) {
            KeyMapping.set(keys.keyShift.getKey(), false);
        }

        if (ticks > 60 && ticks < 390 && sceneStrela != null) {
            GepardEntity client = null;

            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof GepardEntity g && g.getUUID().equals(sceneStrela)) {
                    client = g;
                }
            }

            Entity serverSide = server.getPlayerList().getPlayer(uuid).serverLevel().getEntity(sceneStrela);
            if (client != null && serverSide != null) {
                Vec3 c = client.position();
                Vec3 sv = serverSide.position();
                float heave = client.heaveOffset(1.0F);
                double step = playLast == null ? 0.0 : c.distanceTo(playLast);
                double sstep = playLastServer == null ? 0.0 : sv.distanceTo(playLastServer);
                boolean jump = step > 0.6 || sstep > 0.6 || Math.abs(heave - playLastHeave) > 0.3;
                IronDrone.LOGGER
                    .info(
                        "GPLAY t{} {} client {} {} {} yaw {} | server {} {} {} | gap {} | heave {} pitch {} roll {} speed {} driver {}",
                        new Object[]{
                            ticks,
                            jump ? "JUMP" : "",
                            String.format("%.2f", c.x),
                            String.format("%.2f", c.y),
                            String.format("%.2f", c.z),
                            String.format("%.1f", client.getYRot()),
                            String.format("%.2f", sv.x),
                            String.format("%.2f", sv.y),
                            String.format("%.2f", sv.z),
                            String.format("%.2f", c.distanceTo(sv)),
                            String.format("%.2f", heave),
                            String.format("%.1f", client.pitch),
                            String.format("%.1f", client.roll),
                            String.format("%.3f", client.speed()),
                            client.driver() != null
                        }
                    );
                playLast = c;
                playLastServer = sv;
                playLastHeave = heave;
            }
        }

        if (ticks == 120 || ticks == 160 || ticks == 200 || ticks == 240 || ticks == 300) {
            grab(mc, "gplay_" + ticks);
        }

        if (ticks == 390) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            cleanUp(mc);
        } else if (ticks == 395) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.teleportTo(sp.serverLevel(), PLAY_HOME.x, PLAY_HOME.y, PLAY_HOME.z, -90.0F, 10.0F);
            });
        } else if (ticks == 400) {
            mc.stop();
        }
    }

    private static void gepardDrive(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        int seat = 150;
        if (ticks == 60) {
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            float yaw = Math.round(mc.player.getYRot() / 90.0F) * 90.0F;
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(5000L);
                Vec3 fwd = Vec3.directionFromRotation(0.0F, yaw);
                Vec3 base = flatSpot(level, sp.position().add(fwd.scale(-40.0)), fwd);
                Types type = Types.MOTION_BLOCKING_NO_LEAVES;
                int y = level.getHeight(type, (int)Math.floor(base.x), (int)Math.floor(base.z));
                scenePlaced.clear();

                for (int back = -12; back < 5; back++) {
                    for (int side = -4; side <= 4; side++) {
                        Vec3 q = base.add(fwd.scale(back + 0.5)).add(-fwd.z * side, 0.0, fwd.x * side);
                        BlockPos at = BlockPos.containing(q.x, y, q.z);
                        if (level.getBlockState(at).canBeReplaced() && !scenePlaced.contains(at)) {
                            level.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
                            scenePlaced.add(at);
                        }
                    }
                }

                sceneEdge = base.add(fwd.scale(5.0)).add(0.0, y + 1 - base.y, 0.0);
                GepardEntity gepard = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(level);
                gepard.moveTo(base.x, y + 1, base.z, yaw, 0.0F);
                gepard.setMode(Strela10Entity.Mode.OFF);
                level.addFreshEntity(gepard);
                sceneStrela = gepard.getUUID();
            });
        } else if (ticks == 80) {
            server.execute(() -> {
                if (server.getPlayerList().getPlayer(uuid).serverLevel().getEntity(sceneStrela) instanceof GepardEntity g) {
                    g.autopilot(1.0F, 0.0F);
                }
            });
        } else if (ticks == 120) {
            server.execute(() -> {
                if (server.getPlayerList().getPlayer(uuid).serverLevel().getEntity(sceneStrela) instanceof GepardEntity g) {
                    g.autopilot(0.0F, 0.0F);
                }
            });
        }

        if (ticks > 60 && ticks < seat) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                if (sceneEdge != null && sp.serverLevel().getEntity(sceneStrela) instanceof GepardEntity g) {
                    Vec3 fwd = Vec3.directionFromRotation(0.0F, g.getYRot());
                    Vec3 left = new Vec3(fwd.z, 0.0, -fwd.x);
                    Vec3 eye = sceneEdge.add(left.scale(-9.0)).add(fwd.scale(-0.5)).add(0.0, 1.2, 0.0);
                    Vec3 look = sceneEdge.add(fwd.scale(-0.5)).subtract(eye);
                    float lyaw = (float)(Math.atan2(-look.x, look.z) * 180.0 / Math.PI);
                    float lpitch = (float)(-Math.atan2(look.y, Math.hypot(look.x, look.z)) * 180.0 / Math.PI);
                    sp.teleportTo(sp.serverLevel(), eye.x, eye.y, eye.z, lyaw, lpitch);
                }
            });
        }

        if (ticks >= 96 && ticks <= 132 && ticks % 4 == 0) {
            grab(mc, "gepard_edge_" + ticks);
        }

        if (ticks == seat) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                if (sp.serverLevel().getEntity(sceneStrela) instanceof GepardEntity g) {
                    g.board(sp, 1);
                }
            });
        } else if (ticks > seat && ticks <= seat + 8 && mc.player.getVehicle() != null) {
            mc.options.hideGui = false;
            mc.player.setYRot(mc.player.getVehicle().getYRot());
            mc.player.setXRot(14.0F);
            if (ticks == seat + 8) {
                KeyMapping.set(mc.options.keyUp.getKey(), true);
            }
        } else if (ticks == seat + 40) {
            grab(mc, "gepard_driver");
            KeyMapping.set(mc.options.keyLeft.getKey(), true);
        } else if (ticks == seat + 52) {
            grab(mc, "gepard_driver_turn");
            KeyMapping.set(mc.options.keyLeft.getKey(), false);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (ticks == seat + 66) {
            grab(mc, "gepard_driver_3p");
            KeyMapping.set(mc.options.keyUp.getKey(), false);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        } else if (ticks == seat + 70) {
            cleanUp(mc);
            server.execute(() -> {
                ServerLevel level = server.getPlayerList().getPlayer(uuid).serverLevel();

                for (BlockPos at : scenePlaced) {
                    level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
                }
            });
        } else if (ticks == seat + 80) {
            mc.stop();
        }
    }

    private static void bench50(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 60) {
            mc.options.hideGui = true;
            mc.options.enableVsync().set(false);
            mc.options.framerateLimit().set(260);
            mc.getWindow().updateVsync(false);
            float yaw = Math.round(mc.player.getYRot() / 90.0F) * 90.0F;
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(6000L);
                Types type = Types.MOTION_BLOCKING_NO_LEAVES;
                Vec3 fwd = Vec3.directionFromRotation(0.0F, yaw);
                Vec3 eye = flatSpot(level, sp.position(), fwd);
                benchEye = eye;
                benchYaw = yaw;
                sp.teleportTo(level, eye.x, level.getHeight(type, (int)eye.x, (int)eye.z) + 14, eye.z, yaw, 12.0F);
            });
        } else if (ticks > 100 && ticks <= 200 && ticks % 20 == 0) {
            benchFps.add(mc.getFps());
            benchMspt.add((double)server.getCurrentSmoothedTickTime());
            if (ticks == 200) {
                report("BENCH50 empty ground", 0);
                grab(mc, "bench50_empty");
            }
        } else if (ticks == 205) {
            server.execute(
                () -> {
                    ServerLevel level = server.getPlayerList().getPlayer(uuid).serverLevel();
                    Types type = Types.MOTION_BLOCKING_NO_LEAVES;
                    Vec3 fwd = Vec3.directionFromRotation(0.0F, benchYaw);
                    Vec3 right = new Vec3(-fwd.z, 0.0, fwd.x).scale(-1.0);
                    List<EntityType<?>> kinds = List.of(
                        (EntityType<?>)ModEntities.SU24M.get(),
                        (EntityType<?>)ModEntities.ROLAND.get(),
                        (EntityType<?>)ModEntities.PANTSIR.get(),
                        (EntityType<?>)ModEntities.TOR.get(),
                        (EntityType<?>)ModEntities.TUNGUSKA.get(),
                        (EntityType<?>)ModEntities.GEPARD.get(),
                        (EntityType<?>)ModEntities.STRELA10.get(),
                        (EntityType<?>)ModEntities.AVENGER.get(),
                        (EntityType<?>)ModEntities.SKYNEX.get(),
                        (EntityType<?>)ModEntities.HIMARS.get()
                    );

                    for (int i = 0; i < 50; i++) {
                        int row = i / 10;
                        int col = i % 10;
                        Vec3 at = benchEye.add(fwd.scale(60 + row * 16)).add(right.scale((col - 4.5) * 12.0));
                        int y = level.getHeight(type, (int)Math.floor(at.x), (int)Math.floor(at.z));
                        Entity e = kinds.get(col).create(level);
                        if (e != null) {
                            e.moveTo(at.x, y, at.z, benchYaw + 180.0F, 0.0F);
                            level.addFreshEntity(e);
                            benchSpawned.add(e.getUUID());
                        }
                    }
                }
            );
        } else if (ticks > 300 && ticks <= 500 && ticks % 20 == 0) {
            benchFps.add(mc.getFps());
            benchMspt.add((double)server.getCurrentSmoothedTickTime());
            if (ticks == 500) {
                report("BENCH50 fifty models", benchSpawned.size());
                grab(mc, "bench50");
            }
        } else if (ticks == 505) {
            server.execute(() -> {
                ServerLevel level = server.getPlayerList().getPlayer(uuid).serverLevel();

                for (UUID id : benchSpawned) {
                    Entity e = level.getEntity(id);
                    if (e != null) {
                        e.discard();
                    }
                }
            });
        } else if (ticks == 530) {
            mc.stop();
        }
    }

    private static void bench(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 60) {
            mc.options.hideGui = true;
            mc.options.enableVsync().set(false);
            mc.options.framerateLimit().set(260);
            mc.getWindow().updateVsync(false);
            float yaw = Math.round(mc.player.getYRot() / 90.0F) * 90.0F;
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(6000L);
                Types type = Types.MOTION_BLOCKING_NO_LEAVES;
                Vec3 fwd = Vec3.directionFromRotation(0.0F, yaw);
                Vec3 right = new Vec3(-fwd.z, 0.0, fwd.x).scale(-1.0);
                Vec3 eye = flatSpot(level, sp.position(), fwd);
                sp.teleportTo(level, eye.x, level.getHeight(type, (int)eye.x, (int)eye.z) + 6, eye.z, yaw, 14.0F);

                for (int i = 0; i < 40; i++) {
                    int row = i / 10;
                    int col = i % 10;
                    Vec3 at = eye.add(fwd.scale(16 + row * 9)).add(right.scale((col - 4.5) * 8.0));
                    int y = level.getHeight(type, (int)Math.floor(at.x), (int)Math.floor(at.z));
                    Entity e = row < 2 ? ((EntityType)ModEntities.GEPARD.get()).create(level) : ((EntityType)ModEntities.STRELA10.get()).create(level);
                    e.moveTo(at.x, y, at.z, yaw + 180.0F, 0.0F);
                    level.addFreshEntity(e);
                    benchSpawned.add(e.getUUID());
                }
            });
        } else if (ticks == 120) {
            BakedModels.enabled = false;
        } else if (ticks > 140 && ticks <= 340 && ticks % 20 == 0) {
            benchFps.add(mc.getFps());
            benchMspt.add((double)server.getCurrentSmoothedTickTime());
            if (ticks == 240) {
                report("without GPU cache", benchSpawned.size());
                grab(mc, "bench_old");
                BakedModels.enabled = true;
            } else if (ticks == 340) {
                report("with GPU cache", benchSpawned.size());
                grab(mc, "bench");
            }
        } else if (ticks == 345) {
            server.execute(() -> {
                ServerLevel level = server.getPlayerList().getPlayer(uuid).serverLevel();

                for (UUID id : benchSpawned) {
                    Entity e = level.getEntity(id);
                    if (e != null) {
                        e.discard();
                    }
                }
            });
        } else if (ticks > 400 && ticks <= 560 && ticks % 20 == 0) {
            benchMspt.add((double)server.getCurrentSmoothedTickTime());
            if (ticks == 560) {
                IronDrone.LOGGER
                    .info(
                        "BENCH vehicles removed: server {} ms per tick",
                        String.format("%.2f", benchMspt.stream().mapToDouble(Double::doubleValue).average().orElse(0.0))
                    );
            }
        } else if (ticks == 565) {
            mc.stop();
        }
    }

    private static void mapBench(Minecraft mc) {
        double[] zooms = new double[]{1.0, 3.0, 8.0};
        if (ticks == 60) {
            mc.options.enableVsync().set(false);
            mc.options.framerateLimit().set(260);
            mc.getWindow().updateVsync(false);
            BlockPos p = mc.player.blockPosition();
            List<SitesPayload.Site> sites = new ArrayList<>();

            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6.0;
                sites.add(
                    new SitesPayload.Site(
                        1000 + i,
                        (byte)(i % 2),
                        (float)(p.getX() + Math.cos(a) * 150.0),
                        (float)(p.getZ() + Math.sin(a) * 150.0),
                        i * 30,
                        (short)4,
                        (byte)1,
                        false,
                        true
                    )
                );
            }

            ClientTracks.acceptSites(sites);
        } else if (ticks > 60 && ticks < 78 && ticks % 4 == 0) {
            benchFps.add(mc.getFps());
        } else if (ticks == 78) {
            IronDrone.LOGGER.info("MAPBENCH laptop closed: {} FPS", benchFps.stream().mapToInt(Integer::intValue).average().orElse(0.0));
            open(mc);
        }

        int phase = (ticks - 80) / 100;
        if (ticks >= 80 && phase < zooms.length) {
            int t = (ticks - 80) % 100;
            if (t == 0) {
                TabletMapView.setScale(zooms[phase]);
                benchFps.clear();
            } else if (t > 20 && t % 10 == 0) {
                benchFps.add(mc.getFps());
            }

            if (t == 99) {
                IronDrone.LOGGER
                    .info(
                        "MAPBENCH zoom {}: average {} FPS",
                        zooms[phase],
                        String.format("%.1f", benchFps.stream().mapToInt(Integer::intValue).average().orElse(0.0))
                    );
                grab(mc, "mapbench_" + phase);
            }
        } else if (ticks == 80 + zooms.length * 100 + 5) {
            mc.stop();
        }
    }

    private static void impacts(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 40) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                int x = sp.getBlockX();
                int z = sp.getBlockZ();
                int h = sp.getBlockY() + 40;

                for (int dx = -4; dx <= 46; dx++) {
                    for (int dz = -8; dz <= 18; dz++) {
                        BlockPos deck = new BlockPos(x + dx, h - 1, z + dz);
                        level.setBlockAndUpdate(deck, Blocks.GRASS_BLOCK.defaultBlockState());
                        rampDeck.add(deck);
                    }
                }

                for (int dx = 8; dx <= 17; dx++) {
                    for (int dz = 5; dz <= 6; dz++) {
                        BlockPos bank = new BlockPos(x + dx, h, z + dz);
                        level.setBlockAndUpdate(bank, Blocks.GRASS_BLOCK.defaultBlockState());
                        rampDeck.add(bank);
                    }
                }

                GepardEntity gepard = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(level);
                gepard.moveTo(x + 12.5, h + 0.5, z + 7.5, -90.0F, 0.0F);
                level.addFreshEntity(gepard);
                ArmyTruckEntity truck = (ArmyTruckEntity)((EntityType)ModEntities.KAMAZ.get()).create(level);
                truck.moveTo(x + 34.5, h, z + 7.5, 0.0F, 0.0F);
                level.addFreshEntity(truck);
                impactsSpawned.add(gepard);
                impactsSpawned.add(truck);
                sp.teleportTo(level, x + 0.5, h, z + 0.5, -68.0F, 8.0F);
            });
        } else if (ticks >= 60 && ticks < 96 && mc.level != null) {
            GepardEntity gepard = null;
            ArmyTruckEntity truck = null;

            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof GepardEntity g && g.distanceTo(mc.player) < 30.0F) {
                    gepard = g;
                } else if (e instanceof ArmyTruckEntity t && t.distanceTo(mc.player) < 50.0F) {
                    truck = t;
                }
            }

            if (gepard != null && truck != null) {
                RandomSource r = mc.level.random;
                boolean right = ticks % 2 == 0;
                Vec3 muzzle = gepard.muzzle(right);
                MunitionEffects.cannonShot(mc.level, muzzle, gepard.gunDirection(), ticks % 3 == 0);
                AABB box = truck.getBoundingBox();
                if (ticks % 2 != 0) {
                    Vec3 at = new Vec3(
                        box.minX, box.minY + 0.8 + r.nextDouble() * 1.8, box.getCenter().z + (r.nextDouble() - 0.5) * (box.maxZ - box.minZ) * 0.8
                    );
                    MunitionEffects.impact(mc.level, at, new Vec3(-0.8, 0.2, 0.3).normalize(), true, true, null, 1.0F);
                } else {
                    double gx = box.minX - 2.0 - r.nextDouble() * 5.0;
                    double gz = box.getCenter().z + (r.nextDouble() - 0.5) * 4.0;
                    BlockPos top = BlockPos.containing(gx, box.minY + 2.0, gz);

                    while (top.getY() > box.minY - 4.0 && mc.level.getBlockState(top).getCollisionShape(mc.level, top).isEmpty()) {
                        top = top.below();
                    }

                    MunitionEffects.impact(mc.level, new Vec3(gx, top.getY() + 1, gz), new Vec3(0.0, 1.0, 0.0), false, true, mc.level.getBlockState(top), 1.0F);
                }
            }

            if (ticks == 80) {
                grab(mc, "impacts_burst");
            }
        } else if (ticks == 104) {
            grab(mc, "impacts_after");
        } else if (ticks == 106) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                Entity gx = impactsSpawned.get(0);
                impactsBack = sp.position();
                sp.teleportTo(sp.serverLevel(), gx.getX() + 5.0, gx.getY() + 3.2, gx.getZ() - 11.0, 0.0F, 4.0F);
            });
        } else if (ticks >= 116 && ticks < 140 && mc.level != null) {
            for (Entity ex : mc.level.entitiesForRendering()) {
                if (ex instanceof GepardEntity g && g.distanceTo(mc.player) < 20.0F && (ticks < 124 || ticks == 128)) {
                    MunitionEffects.cannonShot(mc.level, g.muzzle(ticks % 2 == 0), g.gunDirection(), ticks % 3 == 0);
                }
            }

            if (ticks == 122) {
                grab(mc, "impacts_gun");
            } else if (ticks >= 129 && ticks <= 132) {
                grab(mc, "flash_" + (ticks - 129));
            }
        } else if (ticks == 140) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                GepardEntity gx = (GepardEntity)impactsSpawned.get(0);
                Vec3 eye = gx.trunnion().subtract(gx.gunDirection().scale(1.2)).add(0.0, 0.9, 0.0);
                sp.teleportTo(sp.serverLevel(), eye.x, eye.y - sp.getEyeHeight(), eye.z, gx.bearing(), -gx.gunPitch());
            });
        } else if (ticks >= 150 && ticks < 172 && mc.level != null) {
            for (Entity exx : mc.level.entitiesForRendering()) {
                if (exx instanceof GepardEntity g && g.distanceTo(mc.player) < 20.0F) {
                    MunitionEffects.cannonShot(mc.level, g.muzzle(ticks % 2 == 0), g.gunDirection(), ticks % 3 == 0);
                }
            }

            if (ticks == 170) {
                grab(mc, "impacts_gunner");
            }
        } else if (ticks == 174) {
            server.execute(() -> {
                impactsSpawned.forEach(Entity::discard);
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                rampDeck.forEach(b -> level.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState()));
                sp.teleportTo(level, impactsBack.x, impactsBack.y - 40.0, impactsBack.z, 0.0F, 0.0F);
            });
        } else if (ticks == 182) {
            mc.stop();
        }
    }

    private static void tabletRamps(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 40) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                int x = sp.getBlockX() + 4;
                int z = sp.getBlockZ() - 9;
                int h = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                OrionEntity orion = (OrionEntity)((EntityType)ModEntities.ORION.get()).create(level);
                orion.moveTo(x + 0.5, h, z + 0.5, 90.0F, 0.0F);
                level.addFreshEntity(orion);
                orion.hangBanderol();
                rampsSpawned.add(orion);
                rampsSpawned.addAll(orion.getPassengers());
                tabletOrion = orion.getUUID();
            });
        } else if (ticks == 60) {
            BlockPos p = mc.player.blockPosition();
            MissionPlan plan = new MissionPlan("orion", Optional.empty(), List.of(), Optional.of(p.offset(120, 0, 50)), 60, new MissionPlan.Salvo(1, 0, 3));
            TabletScreen.setPanels(true, false);
            setScale(mc, 2);
            mc.setScreen(new TabletScreen(InteractionHand.MAIN_HAND, new TabletLink(tabletOrion, "entity.irondrone.orion"), plan));
            TabletMapView.setScale(7.0);
        } else if (ticks == 80) {
            grab(mc, "tab_ramps");
        } else if (ticks == 82) {
            server.execute(() -> {
                for (Entity e : List.copyOf(rampsSpawned)) {
                    if (e instanceof LaunchRail rail && rail.hasRoom()) {
                        rail.loadNew(MunitionTypes.GERAN2);
                        rampsSpawned.addAll(e.getPassengers());
                    }
                }
            });
        } else if (ticks == 100) {
            grab(mc, "tab_ramps_loaded");
        } else if (ticks == 105) {
            mc.setScreen(null);
            setScale(mc, 0);
            server.execute(() -> rampsSpawned.forEach(Entity::discard));
        } else if (ticks == 115) {
            mc.stop();
        }
    }

    private static void nightEffects(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        Vec3 eye = mc.player.getEyePosition();
        if (ticks == 40) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.serverLevel().setDayTime(18000L);
                sp.serverLevel().setWeatherParameters(6000, 0, false, false);
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
                sp.teleportTo(sp.serverLevel(), sp.getX(), sp.getY() + 16.0, sp.getZ(), 0.0F, 30.0F);
            });
        } else if (ticks == 70) {
            grab(mc, "nfx_before");
        } else if (ticks == 72) {
            BlockHitResult hit = mc.level.clip(new ClipContext(eye, eye.add(mc.player.getLookAngle().scale(120.0)), Block.COLLIDER, Fluid.NONE, mc.player));
            ClientHooks.blast(mc.level, hit.getLocation().add(0.0, 0.5, 0.0), 6.0F);
            GroundFires.start(hit.getLocation().add(5.0, 0.0, 2.0), 5.0F);
            nfxHit = hit.getLocation();
        } else if (ticks == 73) {
            grab(mc, "nfx_flash");
        } else if (ticks == 75) {
            grab(mc, "nfx_flash2");
        } else if (ticks == 78) {
            grab(mc, "nfx_haze");
        } else if (ticks == 80) {
            grab(mc, "nfx_glow");
        } else if (ticks == 92) {
            grab(mc, "nfx_cloud");
        } else if (ticks == 110) {
            grab(mc, "nfx_fire");
        } else if (ticks == 140) {
            ClientHooks.blast(mc.level, nfxHit.add(-8.0, 18.0, 0.0), 6.0F);
        } else if (ticks == 156) {
            grab(mc, "nfx_embers");
        } else if (ticks == 200) {
            grab(mc, "nfx_fire_late");
        } else if (ticks == 202) {
            mc.player.setXRot(-12.0F);
        } else if (ticks >= 205 && ticks <= 215) {
            RandomSource r = mc.level.random;
            Vec3 gun = eye.add(-420.0, -20.0, 380.0);
            Vec3 sky = eye.add(0.0, 40.0, 220.0);

            for (int i = 0; i < 2; i++) {
                Vec3 dir = sky.add(r.nextGaussian() * 6.0, r.nextGaussian() * 6.0, r.nextGaussian() * 6.0).subtract(gun).normalize();
                MunitionEffects.farShot(mc.level, gun, dir, true);
            }

            ClientHooks.airburst(
                eye.x + r.nextGaussian() * 30.0, eye.y + 40.0 + r.nextGaussian() * 8.0, eye.z + 220.0 + r.nextGaussian() * 20.0, ticks % 3 == 0 ? 1.7F : 1.0F
            );
            if (ticks == 213) {
                grab(mc, "nfx_flak");
            }
        } else if (ticks == 216) {
            mc.player.setYRot(0.0F);
            mc.player.setXRot(3.0F);
        } else if (ticks == 218) {
            Vec3 spot = null;

            for (double far = 120.0; far < 260.0 && spot == null; far += 10.0) {
                Vec3 flat = eye.add(mc.player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(far));
                int h = mc.level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(flat.x), (int)Math.floor(flat.z));
                Vec3 p = new Vec3(flat.x, h + 0.5, flat.z);
                BlockHitResult hit = mc.level.clip(new ClipContext(eye, p, Block.COLLIDER, Fluid.NONE, mc.player));
                if (hit.getType() == Type.MISS || hit.getLocation().distanceToSqr(p) < 4.0) {
                    spot = p;
                }
            }

            if (spot == null) {
                spot = eye.add(mc.player.getLookAngle().scale(150.0));
            }

            IronDrone.LOGGER.info("NFX mid blast {} blocks off", Math.round(spot.distanceTo(eye)));
            ClientHooks.blast(mc.level, spot, 6.0F);
        } else if (ticks == 219) {
            grab(mc, "nfx_mid_flash");
        } else if (ticks == 221) {
            grab(mc, "nfx_mid_flash2");
        } else if (ticks == 224) {
            grab(mc, "nfx_mid_flash3");
        } else if (ticks == 228) {
            grab(mc, "nfx_mid_glow");
        } else if (ticks == 236) {
            grab(mc, "nfx_mid_fire");
            mc.player.setYRot(0.0F);
            mc.player.setXRot(-2.0F);
        } else if (ticks == 240) {
            ClientHooks.blast(mc.level, new Vec3(eye.x + 40.0, 70.0, eye.z + 900.0), 6.0F);
        } else if (ticks == 241) {
            grab(mc, "nfx_far_flash");
        } else if (ticks == 250) {
            grab(mc, "nfx_far_glow");
        } else if (ticks == 270) {
            grab(mc, "nfx_far_after");
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.teleportTo(sp.serverLevel(), nfxHit.x - 4.0, nfxHit.y + 60.0, nfxHit.z - 14.0, 0.0F, 62.0F);
            });
        } else if (ticks == 285) {
            Vec3 spot = null;

            for (int ring = 6; ring < 40 && spot == null; ring += 2) {
                for (int k = 0; k < 16 && spot == null; k++) {
                    double a = (Math.PI * 2) * k / 16.0;
                    int x = (int)Math.floor(nfxHit.x + Math.cos(a) * ring);
                    int z = (int)Math.floor(nfxHit.z + 20.0 + Math.sin(a) * ring);
                    int top = mc.level.getHeight(Types.MOTION_BLOCKING, x, z);
                    BlockState under = mc.level.getBlockState(new BlockPos(x, top - 1, z));
                    if (!under.is(BlockTags.LEAVES) && !under.is(BlockTags.LOGS) && under.getFluidState().isEmpty()) {
                        spot = new Vec3(x + 0.5, top + 0.5, z + 0.5);
                    }
                }
            }

            if (spot != null) {
                IronDrone.LOGGER.info("NFX top blast at {}", spot);
                ClientHooks.blast(mc.level, spot, 6.0F);
            }
        } else if (ticks == 286) {
            grab(mc, "nfx_top_flash");
        } else if (ticks == 292) {
            grab(mc, "nfx_top_ball");
        } else if (ticks == 310) {
            grab(mc, "nfx_top_cool");
        } else if (ticks == 345) {
            grab(mc, "nfx_top_fire");
        } else if (ticks == 350) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                int hx = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, sp.getBlockX(), sp.getBlockZ());
                sp.getAbilities().flying = false;
                sp.onUpdateAbilities();
                sp.teleportTo(level, sp.getX(), hx, sp.getZ(), 0.0F, 0.0F);
                level.setDayTime(6000L);
            });
        } else if (ticks == 360) {
            mc.stop();
        }
    }

    private static void creativeTab(Minecraft mc) {
        if (ticks == 50) {
            UUID uuid = mc.player.getUUID();
            IntegratedServer server = mc.getSingleplayerServer();
            server.execute(() -> server.getPlayerList().getPlayer(uuid).setGameMode(GameType.CREATIVE));
        } else if (ticks == 70) {
            setScale(mc, 4);
            CreativeModeInventoryScreen screen = new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), false);
            mc.setScreen(screen);

            try {
                Method select = CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", CreativeModeTab.class);
                select.setAccessible(true);
                select.invoke(screen, ModTabs.MAIN.get());
            } catch (ReflectiveOperationException var3) {
                throw new IllegalStateException(var3);
            }
        } else if (ticks == 90) {
            grab(mc, "creative_4");
        } else if (ticks == 95) {
            setScale(mc, 2);
        } else if (ticks == 110) {
            grab(mc, "creative_2");
        } else if (ticks == 115) {
            setScale(mc, 0);
            mc.setScreen(null);
        } else if (ticks == 125) {
            mc.stop();
        }
    }

    private static void orionCam(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 50) {
            server.execute(
                () -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    Vec3 site = sp.position();
                    IronDrone.LOGGER
                        .info(
                            "OCAM rule spectatorsGenerateChunks {} view {}",
                            sp.serverLevel().getGameRules().getBoolean(GameRules.RULE_SPECTATORSGENERATECHUNKS),
                            server.getPlayerList().getViewDistance()
                        );
                    SalvoScheduler.schedule(
                        new SalvoScheduler.Launch(
                            sp.level().dimension(),
                            sp.level().getGameTime() + 5L,
                            uuid,
                            MunitionTypes.ORION,
                            null,
                            site,
                            -90.0F,
                            List.of(),
                            site.add(6000.0, 0.0, 0.0),
                            120
                        )
                    );
                }
            );
        } else if (ticks == 80) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                List<OrionEntity> found = sp.serverLevel().getEntitiesOfClass(OrionEntity.class, sp.getBoundingBox().inflate(64.0, 400.0, 64.0));
                if (!found.isEmpty()) {
                    camOrion = found.get(0).getId();
                    mc.execute(() -> OrionCameraView.request(camOrion));
                    OrionCamera.watch(sp, found.get(0));
                }
            });
        } else if (ticks > 80 && ticks <= 1000 && ticks % 20 == 0 && camOrion >= 0) {
            Entity cam = mc.getCameraEntity();

            try {
                Field aim = OrionCameraView.class.getDeclaredField("aim");
                aim.setAccessible(true);
                aim.set(null, new Vec3(cam.getX() + 400.0, 64.0, cam.getZ()));
            } catch (ReflectiveOperationException var6) {
                throw new IllegalStateException(var6);
            }

            ChunkPos c = new ChunkPos(cam.blockPosition());
            IronDrone.LOGGER
                .info(
                    "OCAM client t{} cam {} at {} player at {} chunks r2 {} r8 {} r16 {} sections {}",
                    new Object[]{
                        ticks,
                        cam.getClass().getSimpleName(),
                        cam.blockPosition().toShortString(),
                        mc.player.blockPosition().toShortString(),
                        loaded(mc.level.getChunkSource(), c, 2),
                        loaded(mc.level.getChunkSource(), c, 8),
                        loaded(mc.level.getChunkSource(), c, 16),
                        mc.levelRenderer.getSectionStatistics()
                    }
                );
            int t = ticks;
            server.execute(
                () -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    Entity e = sp.serverLevel().getEntity(camOrion);
                    if (e == null) {
                        IronDrone.LOGGER.info("OCAM server t{} no Orion", t);
                    } else {
                        ChunkPos s = new ChunkPos(e.blockPosition());
                        IronDrone.LOGGER
                            .info(
                                "OCAM server t{} orion at {} v {} player at {} camera {} chunks r2 {} r8 {} r16 {}",
                                new Object[]{
                                    t,
                                    e.blockPosition().toShortString(),
                                    String.format("%.2f", e.getDeltaMovement().horizontalDistance()),
                                    sp.blockPosition().toShortString(),
                                    sp.getCamera() == e,
                                    loaded(sp.serverLevel().getChunkSource(), s, 2),
                                    loaded(sp.serverLevel().getChunkSource(), s, 8),
                                    loaded(sp.serverLevel().getChunkSource(), s, 16)
                                }
                            );
                    }
                }
            );
            if (ticks % 300 == 0) {
                grab(mc, "orioncam_" + ticks);
            }
        } else if (ticks == 1010) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                Entity e = sp.serverLevel().getEntity(camOrion);
                OrionCamera.leave(sp);
                if (e != null) {
                    e.discard();
                }
            });
        } else if (ticks == 1060) {
            mc.stop();
        }
    }

    private static String loaded(ChunkSource chunks, ChunkPos c, int r) {
        int have = 0;
        int all = 0;

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz <= r * r) {
                    all++;
                    have += chunks.hasChunk(c.x + dx, c.z + dz) ? 1 : 0;
                }
            }
        }

        return have + "/" + all;
    }

    private static void mapIcons(Minecraft mc) {
        if (ticks >= 55 && ticks < 200) {
            BlockPos p = mc.player.blockPosition();
            float x = p.getX();
            float z = p.getZ();
            List<SitesPayload.Site> sites = List.of(
                new SitesPayload.Site(9001, (byte)0, x - 45.0F, z - 22.0F, 30.0F, (short)4, (byte)1, false, true),
                new SitesPayload.Site(9002, (byte)1, x + 35.0F, z + 30.0F, 200.0F, (short)480, (byte)1, false, true),
                new SitesPayload.Site(9003, (byte)0, x - 10.0F, z + 45.0F, 300.0F, (short)2, (byte)1, true, true),
                new SitesPayload.Site(9004, (byte)1, x + 70.0F, z - 40.0F, 0.0F, (short)640, (byte)0, false, true),
                new SitesPayload.Site(9005, (byte)0, x - 75.0F, z + 35.0F, 90.0F, (short)3, (byte)1, false, false),
                new SitesPayload.Site(9006, (byte)1, x + 5.0F, z - 60.0F, 0.0F, (short)600, (byte)1, false, true),
                new SitesPayload.Site(9007, (byte)0, x + 8.0F, z - 58.0F, 0.0F, (short)4, (byte)1, false, true),
                new SitesPayload.Site(9008, (byte)0, x + 3.0F, z - 63.0F, 0.0F, (short)4, (byte)1, false, true),
                new SitesPayload.Site(9009, (byte)2, x - 40.0F, z - 70.0F, 0.0F, (short)200, (byte)1, false, true),
                new SitesPayload.Site(9010, (byte)3, x + 75.0F, z + 55.0F, 0.0F, (short)120, (byte)2, false, true),
                new SitesPayload.Site(9011, (byte)10, x - 20.0F, z - 30.0F, 0.0F, (short)0, (byte)1, false, true),
                new SitesPayload.Site(9012, (byte)10, x + 95.0F, z - 10.0F, 0.0F, (short)0, (byte)1, false, false, 30, 120.0F),
                new SitesPayload.Site(9013, (byte)11, x + 45.0F, z - 5.0F, 30.0F, (short)12, (byte)0, false, true, -1, 30.0F),
                new SitesPayload.Site(9015, (byte)11, x + 48.0F, z - 5.0F, 30.0F, (short)8, (byte)0, false, true, -1, 30.0F),
                new SitesPayload.Site(9016, (byte)11, x + 51.0F, z - 5.0F, 30.0F, (short)0, (byte)0, false, true, -1, 30.0F),
                new SitesPayload.Site(9014, (byte)11, x - 85.0F, z - 60.0F, 0.0F, (short)0, (byte)0, false, false, 120, 90.0F)
            );
            ClientTracks.acceptSites(sites);
            RadarClient.accept(
                new RadarContactsPayload(
                    List.of(),
                    List.of(
                        new RadarContactsPayload.Radar((byte)1, x - 62.0F, z + 8.0F, 30.0F, 1500.0F, true),
                        new RadarContactsPayload.Radar((byte)0, x + 25.0F, z + 70.0F, -60.0F, 2000.0F, false)
                    )
                )
            );
            List<TrackPayload.Track> tracks = new ArrayList<>(
                List.of(
                    new TrackPayload.Track(-1, "geran2", x + 22.0F, p.getY() + 60, z - 25.0F, 250.0F, (byte)2, x + 60.0F, z + 10.0F),
                    new TrackPayload.Track(-2, "geran4", x + 52.0F, p.getY() + 30, z + 2.0F, 330.0F, (byte)3, x + 60.0F, z + 10.0F),
                    new TrackPayload.Track(-3, "banderol", x - 30.0F, p.getY() + 20, z + 12.0F, 200.0F, (byte)1, x + 60.0F, z + 10.0F),
                    new TrackPayload.Track(-4, "geran2", x - 58.0F, p.getY() + 10, z - 48.0F, 120.0F, (byte)4, x - 70.0F, z - 55.0F)
                )
            );
            if (ticks == 60) {
                tracks.add(new TrackPayload.Track(-5, "geran2", x + 40.0F, p.getY(), z + 52.0F, 0.0F, (byte)5, x + 40.0F, z + 52.0F));
            }

            ClientTracks.accept(tracks);
        }

        if (ticks == 60) {
            BlockPos p = mc.player.blockPosition();
            MissionPlan plan = new MissionPlan(
                "geran2",
                Optional.of(p.offset(-25, 0, 20)),
                List.of(p.offset(-5, 0, -15), p.offset(25, 0, -25), p.offset(48, 0, -8)),
                Optional.of(p.offset(60, 0, 10)),
                60,
                new MissionPlan.Salvo(6, 10, 3)
            );
            TabletScreen.setPanels(false, false);
            mc.setScreen(new TabletScreen(InteractionHand.MAIN_HAND, null, plan));
            TabletMapView.setScale(3.2);
        } else if (ticks == 90) {
            grab(mc, "mapicons_" + (int)mc.getWindow().getGuiScale());
        } else if (ticks == 95) {
            TabletMapView.setScale(7.0);
        } else if (ticks == 115) {
            grab(mc, "mapicons_close");
        } else if (ticks == 120) {
            TabletMapView.setScale(3.2);
            setScale(mc, 2);
        } else if (ticks == 140) {
            grab(mc, "mapicons_2");
        } else if (ticks == 145) {
            setScale(mc, 0);
            mc.setScreen(null);
            ClientTracks.clear();
        } else if (ticks == 150) {
            mc.stop();
        }
    }

    private static void lampsScene(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 40) {
            GroundVehicle.previewLights = true;
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                Vec3 spot = flatSpot(level, sp.position(), new Vec3(1.0, 0.0, 0.0));
                int h = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(spot.x), (int)Math.floor(spot.z));
                double x = Math.floor(spot.x) + 0.5;
                double z = Math.floor(spot.z) + 0.5;
                ArmyTruckEntity kamaz = (ArmyTruckEntity)((EntityType)ModEntities.KAMAZ.get()).create(level);
                kamaz.moveTo(x, h, z, -90.0F, 0.0F);
                level.addFreshEntity(kamaz);
                effectsSpawned.add(kamaz);
                ArmyTruckEntity man = (ArmyTruckEntity)((EntityType)ModEntities.MAN.get()).create(level);
                man.moveTo(x, h, z + 5.0, -90.0F, 0.0F);
                level.addFreshEntity(man);
                effectsSpawned.add(man);
                sp.teleportTo(level, x + 11.0, h + 1.4, z + 2.5, 90.0F, 6.0F);
                level.setDayTime(18000L);
                level.setWeatherParameters(6000, 0, false, false);
            });
        } else if (ticks == 75) {
            grab(mc, "lamps_front");
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                Entity kamaz = effectsSpawned.get(0);
                sp.teleportTo(sp.serverLevel(), kamaz.getX() - 12.0, kamaz.getY() + 1.4, kamaz.getZ() + 2.5, -90.0F, 6.0F);
            });
        } else if (ticks == 100) {
            grab(mc, "lamps_rear");
        } else if (ticks == 105) {
            GroundVehicle.previewLights = false;
            server.execute(() -> {
                effectsSpawned.forEach(Entity::discard);
                effectsSpawned.clear();
            });
        } else if (ticks == 110) {
            mc.stop();
        }
    }

    private static void manpadsScene(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        Key use = mc.options.keyUse.getKey();
        if (ticks == 40) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.getInventory().selected = 0;
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(5000L);
                level.setWeatherParameters(6000, 0, false, false);
                manpadsKept = sp.getInventory().getItem(0).copy();
                sp.getInventory().selected = 0;
                sp.getInventory().setItem(0, new ItemStack((ItemLike)ModItems.IGLA.get()));
                sp.teleportTo(level, sp.getX(), sp.getY(), sp.getZ(), 0.0F, -8.0F);
                Geran2Entity dronex = (Geran2Entity)((EntityType)ModEntities.GERAN2.get()).create(level);
                Vec3 from = sp.position().add(-120.0, 40.0, 160.0);
                dronex.moveTo(from.x, from.y, from.z, -90.0F, 0.0F);
                level.addFreshEntity(dronex);
                dronex.launch(List.of(), sp.position().add(400.0, 0.0, 160.0), 40.0, null);
                effectsSpawned.add(dronex);
            });
        } else if (ticks == 70) {
            grab(mc, "manpads_igla_hip");
            KeyMapping.set(use, true);
        } else if (ticks == 85) {
            grab(mc, "manpads_igla_eye");
        } else if (ticks >= 86 && ticks < 200 && !effectsSpawned.isEmpty()) {
            Entity drone = effectsSpawned.get(0);
            Vec3 d = drone.getBoundingBox().getCenter().subtract(mc.player.getEyePosition());
            float yaw = (float)(Mth.atan2(-d.x, d.z) * 180.0F / (float)Math.PI);
            float pitch = (float)(-Mth.atan2(d.y, d.horizontalDistance()) * 180.0F / (float)Math.PI);
            mc.player.setYRot(yaw);
            mc.player.setXRot(pitch);
            mc.player.setYHeadRot(yaw);
            if (ticks == 130) {
                grab(mc, "manpads_igla_locking");
            } else if (ticks == 185) {
                grab(mc, "manpads_igla_locked");
            }
        } else if (ticks == 200) {
            KeyMapping.set(use, false);
            server.execute(() -> server.getPlayerList().getPlayer(uuid).getInventory().setItem(0, new ItemStack((ItemLike)ModItems.STINGER.get())));
        } else if (ticks == 225) {
            grab(mc, "manpads_stinger_hip");
            KeyMapping.set(use, true);
        } else if (ticks == 240) {
            grab(mc, "manpads_stinger_eye");
            KeyMapping.set(use, false);
        } else if (ticks == 244) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        } else if (ticks == 250) {
            grab(mc, "manpads_third_person");
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (ticks == 255) {
            grab(mc, "manpads_third_person_back");
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server.execute(() -> {
                server.getPlayerList().getPlayer(uuid).getInventory().setItem(0, manpadsKept);
                effectsSpawned.forEach(Entity::discard);
                effectsSpawned.clear();
            });
        } else if (ticks == 265) {
            mc.stop();
        }
    }

    private static void ridersScene(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        int step = (ticks - 50) / 50;
        int at = (ticks - 50) % 50;
        if (ticks == 40) {
            server.execute(
                () -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    ServerLevel level = sp.serverLevel();
                    level.setDayTime(5000L);
                    level.setWeatherParameters(6000, 0, false, false);
                    ridersFrom = sp.position();
                    Vec3 spot = flatSpot(level, sp.position(), new Vec3(1.0, 0.0, 0.0));
                    int h = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(spot.x), (int)Math.floor(spot.z));
                    ridersSpot = new Vec3(Math.floor(spot.x) + 0.5, h, Math.floor(spot.z) + 0.5);

                    for (int dx = -9; dx <= 9; dx++) {
                        for (int dz = -9; dz <= 9; dz++) {
                            for (int dy = -1; dy <= 8; dy++) {
                                level.setBlockAndUpdate(
                                    BlockPos.containing(ridersSpot.x + dx, h + dy, ridersSpot.z + dz),
                                    (dy < 0 ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState()
                                );
                            }
                        }
                    }
                }
            );
        } else if (ticks >= 50 && step < RIDES.size()) {
            UiScreenshots.Ride ride = RIDES.get(step);
            if (at == 0) {
                server.execute(() -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    ServerLevel level = sp.serverLevel();
                    sp.stopRiding();
                    effectsSpawned.forEach(Entity::discard);
                    effectsSpawned.clear();
                    Entity vehicle = ride.type().get().create(level);
                    vehicle.moveTo(ridersSpot.x, ridersSpot.y, ridersSpot.z, -90.0F, 0.0F);
                    level.addFreshEntity(vehicle);
                    effectsSpawned.add(vehicle);
                    sp.teleportTo(level, ridersSpot.x - 4.0, ridersSpot.y, ridersSpot.z + 3.0, -90.0F, 0.0F);
                });
            } else if (at == 8) {
                server.execute(
                    () -> {
                        ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                        Entity vehicle = effectsSpawned.get(0);
                        boolean in = vehicle instanceof CannonAirDefence c
                            ? c.board(sp, ride.seat())
                            : (
                                vehicle instanceof Strela10Entity s
                                    ? s.board(sp, ride.seat())
                                    : vehicle instanceof ArmyTruckEntity t && t.board(sp, ride.seat())
                            );
                        IronDrone.LOGGER.info("RIDERS {} boarded: {}", ride.name(), in);
                    }
                );
            } else if (at == 14) {
                look(mc, CameraType.THIRD_PERSON_FRONT, -90.0F, 10.0F);
            } else if (at == 30) {
                grab(mc, "ride_" + ride.name() + "_front");
                look(mc, CameraType.THIRD_PERSON_BACK, 0.0F, 15.0F);
            } else if (at == 38) {
                grab(mc, "ride_" + ride.name() + "_left");
                look(mc, CameraType.THIRD_PERSON_BACK, 180.0F, 15.0F);
            } else if (at == 46) {
                grab(mc, "ride_" + ride.name() + "_right");
            }
        } else if (ticks == 50 + RIDES.size() * 50) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.stopRiding();
                effectsSpawned.forEach(Entity::discard);
                effectsSpawned.clear();
                sp.teleportTo(sp.serverLevel(), ridersFrom.x, ridersFrom.y, ridersFrom.z, sp.getYRot(), sp.getXRot());
            });
        } else if (ticks == 60 + RIDES.size() * 50) {
            mc.stop();
        }
    }

    private static void dashScene(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        Key up = mc.options.keyUp.getKey();
        int at = ticks % 50;
        int step = ticks / 50 - 1;
        if (ticks == 40) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(5000L);
                level.setWeatherParameters(6000, 0, false, false);
                ridersFrom = sp.position();
                Vec3 spot = flatSpot(level, sp.position(), new Vec3(1.0, 0.0, 0.0));
                int h = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(spot.x), (int)Math.floor(spot.z));
                ridersSpot = new Vec3(Math.floor(spot.x) + 0.5, h, Math.floor(spot.z) + 0.5);
            });
        } else if (step >= 0 && step < 2) {
            if (at == 0) {
                server.execute(
                    () -> {
                        ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                        ServerLevel level = sp.serverLevel();
                        sp.stopRiding();
                        effectsSpawned.forEach(Entity::discard);
                        effectsSpawned.clear();
                        GroundVehicle vehicle = (GroundVehicle)(step == 0 ? (EntityType)ModEntities.GEPARD.get() : (EntityType)ModEntities.TIGR.get())
                            .create(level);
                        vehicle.moveTo(ridersSpot.x, ridersSpot.y, ridersSpot.z, -90.0F, 0.0F);
                        level.addFreshEntity(vehicle);
                        effectsSpawned.add(vehicle);
                        sp.teleportTo(level, ridersSpot.x, ridersSpot.y, ridersSpot.z + 3.0, -90.0F, 0.0F);
                    }
                );
            } else if (at == 6) {
                server.execute(() -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    Entity vehicle = effectsSpawned.get(0);
                    if (vehicle instanceof GepardEntity gepard) {
                        gepard.setMode(Strela10Entity.Mode.OFF);
                        gepard.board(sp, 1);
                    } else if (vehicle instanceof ArmyTruckEntity truck) {
                        truck.board(sp, 0);
                    }
                });
            } else if (at == 12) {
                mc.player.setYRot(-90.0F);
                mc.player.setXRot(8.0F);
                KeyMapping.set(up, true);
            } else if (at == 40) {
                grab(mc, step == 0 ? "dash_gepard" : "dash_tigr");
                KeyMapping.set(up, false);
            }
        } else if (ticks == 150) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.stopRiding();
                effectsSpawned.forEach(Entity::discard);
                effectsSpawned.clear();
                sp.teleportTo(sp.serverLevel(), ridersFrom.x, ridersFrom.y, ridersFrom.z, sp.getYRot(), sp.getXRot());
            });
        } else if (ticks == 160) {
            mc.stop();
        }
    }

    private static void bukScene(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 40) {
            setScale(mc, 2);
            server.execute(
                () -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    ServerLevel level = sp.serverLevel();
                    level.setDayTime(6000L);
                    level.setWeatherParameters(6000, 0, false, false);
                    ridersFrom = sp.position();
                    Vec3 at = sp.position().add(6.0, 0.0, 0.0);
                    int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)at.x, (int)at.z);
                    BukEntity buk = (BukEntity)((EntityType)ModEntities.BUK.get()).create(level);
                    buk.moveTo(at.x, y, at.z, 180.0F, 0.0F);
                    buk.setMode(Strela10Entity.Mode.OFF);
                    level.addFreshEntity(buk);
                    effectsSpawned.add(buk);
                    buk.board(sp, 0);
                    double[][] spots = new double[][]{
                        {-180.0, 120.0, 40.0}, {150.0, -90.0, -60.0}, {60.0, 260.0, 170.0}, {-240.0, -200.0, 90.0}, {300.0, 40.0, -120.0}
                    };

                    for (double[] s : spots) {
                        Geran2Entity drone = (Geran2Entity)((EntityType)ModEntities.GERAN2.get()).create(level);
                        drone.moveTo(at.x + s[0], y + 60 + s[2] / 4.0, at.z + s[1], 0.0F, 0.0F);
                        level.addFreshEntity(drone);
                        drone.launch(List.of(), new Vec3(at.x - s[0] * 3.0, 0.0, at.z - s[1] * 3.0), 30.0, null);
                        effectsSpawned.add(drone);
                    }
                }
            );
        } else if (ticks == 150) {
            grab(mc, "buk_console_s2");
        } else if (ticks == 152 && mc.screen instanceof BukConsoleScreen screen) {
            screen.pick(1);
        } else if (ticks == 170) {
            grab(mc, "buk_target_s2");
            setScale(mc, 3);
        } else if (ticks == 190) {
            grab(mc, "buk_target_s3");
        } else if (ticks == 195) {
            mc.setScreen(null);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.stopRiding();
                effectsSpawned.forEach(Entity::discard);
                effectsSpawned.clear();
                sp.teleportTo(sp.serverLevel(), ridersFrom.x, ridersFrom.y, ridersFrom.z, sp.getYRot(), sp.getXRot());
            });
        } else if (ticks == 205) {
            mc.stop();
        }
    }

    private static void boardScene(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 40) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(5000L);
                level.setWeatherParameters(6000, 0, false, false);
                ridersFrom = sp.position();
                Vec3 spot = flatSpot(level, sp.position(), new Vec3(1.0, 0.0, 0.0));
                int h = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(spot.x), (int)Math.floor(spot.z));
                ridersSpot = new Vec3(Math.floor(spot.x) + 0.5, h, Math.floor(spot.z) + 0.5);
                GepardEntity gepard = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(level);
                gepard.moveTo(ridersSpot.x, ridersSpot.y, ridersSpot.z, 180.0F, 0.0F);
                gepard.setMode(Strela10Entity.Mode.OFF);
                level.addFreshEntity(gepard);
                effectsSpawned.add(gepard);
                sp.teleportTo(level, ridersSpot.x - 3.6, ridersSpot.y, ridersSpot.z, -90.0F, 15.0F);
            });
        } else if (ticks == 60) {
            grab(mc, "board_hint");
            server.execute(() -> ((GepardEntity)effectsSpawned.get(0)).boardAny(server.getPlayerList().getPlayer(uuid)));
        } else if (ticks == 64) {
            grab(mc, "board_glide");
        } else if (ticks == 80) {
            grab(mc, "board_in");
            server.execute(() -> server.getPlayerList().getPlayer(uuid).stopRiding());
        } else if (ticks == 95) {
            grab(mc, "board_out");
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.stopRiding();
                effectsSpawned.forEach(Entity::discard);
                effectsSpawned.clear();
                sp.teleportTo(sp.serverLevel(), ridersFrom.x, ridersFrom.y, ridersFrom.z, sp.getYRot(), sp.getXRot());
            });
        } else if (ticks == 105) {
            mc.stop();
        }
    }

    private static void pcScene(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 40) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(5000L);
                level.setWeatherParameters(6000, 0, false, false);
                ridersFrom = sp.position();
                Vec3 spot = flatSpot(level, sp.position(), new Vec3(1.0, 0.0, 0.0));
                int h = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(spot.x), (int)Math.floor(spot.z));
                ridersSpot = new Vec3(Math.floor(spot.x) + 0.5, h, Math.floor(spot.z) + 0.5);
                SkynexEntity skynex = (SkynexEntity)((EntityType)ModEntities.SKYNEX.get()).create(level);
                skynex.moveTo(ridersSpot.x, ridersSpot.y, ridersSpot.z, -90.0F, 0.0F);
                skynex.setMode(Strela10Entity.Mode.OFF);
                level.addFreshEntity(skynex);
                effectsSpawned.add(skynex);
                sp.teleportTo(level, ridersSpot.x, ridersSpot.y, ridersSpot.z + 3.0, -90.0F, 0.0F);
            });
        } else if (ticks == 50) {
            server.execute(() -> ((SkynexEntity)effectsSpawned.get(0)).board(server.getPlayerList().getPlayer(uuid), 0));
        } else if (ticks == 60) {
            mc.player.setYRot(-60.0F);
            mc.player.setXRot(-15.0F);
        } else if (ticks == 70) {
            grab(mc, "pc_sight_stowed");
            server.execute(() -> ((SkynexEntity)effectsSpawned.get(0)).deploy(true));
        } else if (ticks == 80) {
            grab(mc, "pc_sight_deploying");
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                ((SkynexEntity)effectsSpawned.get(0)).deploy(true);
                Geran2Entity dronex = (Geran2Entity)((EntityType)ModEntities.GERAN2.get()).create(level);
                Vec3 from = sp.position().add(-80.0, 40.0, -160.0);
                dronex.moveTo(from.x, from.y, from.z, 0.0F, 0.0F);
                level.addFreshEntity(dronex);
                dronex.launch(List.of(), sp.position().add(-80.0, 0.0, 300.0), 40.0, null);
                effectsSpawned.add(dronex);
            });
        } else if (ticks > 170 && ticks < 200 && effectsSpawned.size() > 1) {
            Entity drone = effectsSpawned.get(1);
            mc.player.lookAt(Anchor.EYES, drone.getBoundingBox().getCenter());
            if (ticks == 195) {
                grab(mc, "pc_sight_deployed");
            }
        } else if (ticks == 200) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.stopRiding();
                effectsSpawned.forEach(Entity::discard);
                effectsSpawned.clear();
                sp.teleportTo(sp.serverLevel(), ridersFrom.x, ridersFrom.y, ridersFrom.z, sp.getYRot(), sp.getXRot());
            });
        } else if (ticks == 210) {
            mc.stop();
        }
    }

    private static void skynexTurnScene(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 40) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(5000L);
                ridersFrom = sp.position();
                Vec3 spot = flatSpot(level, sp.position(), new Vec3(1.0, 0.0, 0.0));
                int h = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(spot.x), (int)Math.floor(spot.z));
                SkynexEntity skynex = (SkynexEntity)((EntityType)ModEntities.SKYNEX.get()).create(level);
                skynex.moveTo(Math.floor(spot.x) + 0.5, h, Math.floor(spot.z) + 0.5, -90.0F, 0.0F);
                skynex.setMode(Strela10Entity.Mode.OFF);
                level.addFreshEntity(skynex);
                effectsSpawned.add(skynex);
                sp.teleportTo(level, skynex.getX(), skynex.getY(), skynex.getZ() + 3.0, -90.0F, 0.0F);
            });
        } else if (ticks == 50) {
            server.execute(() -> ((SkynexEntity)effectsSpawned.get(0)).board(server.getPlayerList().getPlayer(uuid), 0));
        } else if (ticks == 60) {
            turn(mc, -90.0F, 20.0F);
        } else if (ticks == 70) {
            skyLog(mc, "stowed");
            server.execute(() -> ((SkynexEntity)effectsSpawned.get(0)).deploy(true));
        } else if (ticks == 180) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            turn(mc, 0.0F, 0.0F);
        } else if (ticks == 215) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            turn(mc, -90.0F, 20.0F);
        } else if (ticks == 235) {
            skyLog(mc, "held_side");
        } else if (ticks == 240) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            turn(mc, -90.0F, 15.0F);
        } else if (ticks == 290) {
            skyLog(mc, "against_cab");
            turn(mc, -90.0F, -40.0F);
        } else if (ticks == 330) {
            skyLog(mc, "over_cab");
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (ticks == 345) {
            grab(mc, "skyturn_over_cab");
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            turn(mc, -90.0F, 15.0F);
        } else if (ticks == 385) {
            skyLog(mc, "on_roof");
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (ticks == 400) {
            grab(mc, "skyturn_on_roof");
        } else if (ticks == 450) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                sp.stopRiding();
                effectsSpawned.forEach(Entity::discard);
                effectsSpawned.clear();
                sp.teleportTo(sp.serverLevel(), ridersFrom.x, ridersFrom.y, ridersFrom.z, sp.getYRot(), sp.getXRot());
            });
        } else if (ticks == 460) {
            mc.stop();
        }
    }

    private static void turn(Minecraft mc, float yaw, float pitch) {
        mc.player.setYRot(yaw);
        mc.player.setYHeadRot(yaw);
        mc.player.setXRot(pitch);
    }

    private static void skyLog(Minecraft mc, String name) {
        SkynexEntity v = (SkynexEntity)effectsSpawned.get(0);
        IronDrone.LOGGER.info("SKYTURN {} stance {} turret {} gun {}", new Object[]{name, v.stance(), v.turretYaw(), v.gunPitch()});
        grab(mc, "skyturn_" + name);
    }

    private static void look(Minecraft mc, CameraType camera, float yaw, float pitch) {
        mc.options.setCameraType(camera);
        mc.player.setYRot(yaw);
        mc.player.setYHeadRot(yaw);
        mc.player.setXRot(pitch);
    }

    private static void effectsScene(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 40) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                Vec3 spot = flatSpot(level, sp.position(), new Vec3(1.0, 0.0, 0.0));
                int h = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(spot.x), (int)Math.floor(spot.z));
                double x = Math.floor(spot.x) + 0.5;
                double z = Math.floor(spot.z) + 0.5;
                ArmyTruckEntity truck = (ArmyTruckEntity)((EntityType)ModEntities.KAMAZ.get()).create(level);
                truck.moveTo(x + 14.0, h, z, 90.0F, 0.0F);
                level.addFreshEntity(truck);
                effectsSpawned.add(truck);
                GepardEntity gepard = (GepardEntity)((EntityType)ModEntities.GEPARD.get()).create(level);
                gepard.moveTo(x - 7.0, h, z - 6.0, 0.0F, 0.0F);
                gepard.setMode(Strela10Entity.Mode.OFF);
                level.addFreshEntity(gepard);
                effectsSpawned.add(gepard);
                sp.teleportTo(level, x, h + 1.6, z - 10.0, 0.0F, 8.0F);
                level.setDayTime(6000L);
                level.setWeatherParameters(6000, 0, false, false);
                truck.autopilot(1.0F, 0.0F);
            });
        } else if (ticks == 75) {
            grab(mc, "fx_day_drive");
        } else if (ticks >= 76 && ticks <= 84 && ticks % 2 == 0) {
            GepardEntity gepard = (GepardEntity)mc.level.getEntity(effectsSpawned.get(1).getId());
            if (gepard != null) {
                ClientHooks.gepardShot(gepard, ticks % 4 == 0, true);
            }

            if (ticks == 84) {
                grab(mc, "fx_day_gunfire");
            }
        } else if (ticks == 86) {
            Vec3 eye = mc.player.position();
            ClientHooks.blast(mc.level, eye.add(-3.0, 0.5, 14.0), 6.0F);
        } else if (ticks == 88) {
            grab(mc, "fx_day_blast");
        } else if (ticks == 104) {
            grab(mc, "fx_day_blast_smoke");
        } else if (ticks == 106) {
            GroundVehicle.previewLights = true;
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                GroundVehicle truck = (GroundVehicle)effectsSpawned.get(0);
                truck.autopilot(0.0F, 0.0F);
                Vec3 ahead = truck.position().add(UiScreenshots.Vec3Help.ahead(truck.getYRot(), 12.0)).add(0.0, 1.6, 3.0);
                sp.teleportTo(level, ahead.x, ahead.y, ahead.z, truck.getYRot() + 180.0F + 12.0F, 8.0F);
                level.setDayTime(18000L);
            });
        } else if (ticks == 130) {
            grab(mc, "fx_night_lights");
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                Entity truck = effectsSpawned.get(0);
                Vec3 at = truck.position().add(UiScreenshots.Vec3Help.ahead(truck.getYRot() + 60.0F, 6.0));
                Geran2Entity drone = (Geran2Entity)((EntityType)ModEntities.GERAN2.get()).create(level);
                drone.moveTo(at.x, truck.getY(), at.z, truck.getYRot() + 90.0F, 0.0F);
                level.addFreshEntity(drone);
                effectsSpawned.add(drone);
                drone.launch(List.of(), at.add(UiScreenshots.Vec3Help.ahead(truck.getYRot() + 90.0F, 300.0)), 40.0, uuid);
            });
        } else if (ticks == 136) {
            grab(mc, "fx_night_launch");
        } else if (ticks == 146) {
            grab(mc, "fx_night_launch_late");
        } else if (ticks == 150) {
            GroundVehicle.previewLights = false;
            server.execute(() -> {
                effectsSpawned.forEach(Entity::discard);
                effectsSpawned.clear();
            });
        } else if (ticks == 155) {
            mc.stop();
        }
    }

    private static void overturnScene(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 40) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                Vec3 spot = flatSpot(level, sp.position(), new Vec3(1.0, 0.0, 0.0));
                int h = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, (int)Math.floor(spot.x), (int)Math.floor(spot.z));
                overturned = (ArmyTruckEntity)((EntityType)ModEntities.KAMAZ.get()).create(level);
                overturned.moveTo(Math.floor(spot.x) + 0.5, h, Math.floor(spot.z) + 0.5, -90.0F, 0.0F);
                level.addFreshEntity(overturned);
                sp.teleportTo(level, Math.floor(spot.x) + 0.5, h + 1.5, Math.floor(spot.z) + 13.5, 180.0F, 12.0F);
                level.setDayTime(6000L);
            });
        } else if (ticks == 70) {
            server.execute(() -> overturned.suspension.setRoll(Math.toRadians(-50.0)));
        } else if (ticks == 110) {
            grab(mc, "over_right");
        } else if (ticks == 115) {
            server.execute(() -> overturned.putBackUp());
        } else if (ticks == 150) {
            grab(mc, "over_upright");
            server.execute(() -> overturned.suspension.setRoll(Math.toRadians(50.0)));
        } else if (ticks == 190) {
            grab(mc, "over_left");
        } else if (ticks == 195) {
            server.execute(() -> overturned.discard());
        } else if (ticks == 200) {
            mc.stop();
        }
    }

    private static void consoleScene(Minecraft mc) {
        if (ticks == 40) {
            consolePost = (CommandPostEntity)((EntityType)ModEntities.KAMAZ_KP.get()).create(mc.level);
            consolePost.setPos(mc.player.getX(), mc.player.getY(), mc.player.getZ());
            mc.level.addEntity(consolePost);
            AirDefenceConsoleScreen.preview(true);
            setScale(mc, 3);
        }

        if (consolePost != null) {
            if (ticks % 10 == 0) {
                float x = (float)consolePost.getX();
                float y = (float)consolePost.getY();
                float z = (float)consolePost.getZ();
                List<AirPicturePayload.Unit> units = List.of(
                    new AirPicturePayload.Unit(9101, (byte)1, x + 3.0F, z + 48.0F, 0.0F, (short)640, (short)680, (byte)1, (byte)0, true, 400.0F, -1, -1, 1360),
                    new AirPicturePayload.Unit(9102, (byte)0, x + 9.0F, z + 64.0F, 0.0F, (short)4, (short)4, (byte)1, (byte)0, false, 450.0F, -1, -1, 8),
                    new AirPicturePayload.Unit(9103, (byte)1, x + 24.0F, z + 150.0F, 0.0F, (short)480, (short)680, (byte)2, (byte)0, false, 400.0F, 502, 502, 0),
                    new AirPicturePayload.Unit(9104, (byte)2, x - 30.0F, z + 330.0F, 0.0F, (short)252, (short)252, (byte)1, (byte)1, false, 400.0F, -1, -1, 504)
                );
                boolean clear = ticks >= 175;
                List<AirPicturePayload.Blip> blips = clear
                    ? List.of()
                    : List.of(
                        new AirPicturePayload.Blip(501, "geran2", x - 160.0F, y + 110.0F, z - 120.0F, -45.0F, 50.0F, false, false),
                        new AirPicturePayload.Blip(502, "geran2", x + 190.0F, y + 90.0F, z + 60.0F, 90.0F, 50.0F, false, false),
                        new AirPicturePayload.Blip(503, "orion", x + 80.0F, y + 800.0F, z - 220.0F, -90.0F, 40.0F, true, false),
                        new AirPicturePayload.Blip(504, "geran4", x - 260.0F, y + 150.0F, z + 140.0F, -60.0F, 120.0F, false, false)
                    );
                ClientAirPicture.accept(
                    new AirPicturePayload(
                        consolePost.getId(),
                        blips,
                        units,
                        List.of(new AirPicturePayload.Radar(9201, (byte)0, x + 60.0F, z - 40.0F, 2000.0F, false)),
                        List.of(new AirPicturePayload.Depot(9301, x - 70.0F, z + 90.0F, 30.0F, 14, 512)),
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of()
                    )
                );
            }

            if (ticks == 50) {
                console = new AirDefenceConsoleScreen(consolePost);
                mc.setScreen(console);
            } else if (ticks == 90) {
                grab(mc, "console_overview_s3");
            } else if (ticks == 95) {
                console.pick(9103, -1);
            } else if (ticks == 115) {
                grab(mc, "console_unit_s3");
            } else if (ticks == 120) {
                console.pick(9103, 501);
            } else if (ticks == 140) {
                grab(mc, "console_target_s3");
            } else if (ticks == 145) {
                console.pick(9103, -1);
                setScale(mc, 4);
            } else if (ticks == 170) {
                grab(mc, "console_unit_s4");
            } else if (ticks == 195) {
                grab(mc, "console_clear_s4");
            } else if (ticks == 197) {
                setScale(mc, 3);
                AirDefenceReportPayload.preview(
                    new AirDefenceReportPayload(
                        consolePost.getId(), 41L, List.of(38, 17, 9, 2, 1, 0), List.of(55, 21, 14, 3, 0, 1), List.of(204, 88, 47, 11, 3, 2)
                    )
                );
                console.showReport(true);
            } else if (ticks == 215) {
                grab(mc, "console_report_s3");
                setScale(mc, 2);
            } else if (ticks == 232) {
                grab(mc, "console_report_s2");
                AirDefenceReportPayload.preview(
                    new AirDefenceReportPayload(consolePost.getId(), 0L, List.of(0, 0, 0, 0, 0, 0), List.of(0, 0, 0, 0, 0, 0), List.of(0, 0, 0, 0, 0, 0))
                );
            } else if (ticks == 240) {
                grab(mc, "console_report_empty_s2");
                console.showReport(false);
                console.pick(9104, -1);
            } else if (ticks == 248) {
                grab(mc, "console_skynex_s2");
                console.pickRadar(9201);
            } else if (ticks == 256) {
                grab(mc, "console_radar_s2");
                console.showEconomyTip(2);
            } else if (ticks == 262) {
                grab(mc, "console_economy_tip_s2");
                console.showEconomyTip(-1);
                console.pickStore(9301);
            } else if (ticks == 270) {
                grab(mc, "console_store_s2");
                setScale(mc, 3);
                console.showDetail(true);
            } else if (ticks == 282) {
                grab(mc, "console_detail_s3");
                console.showDetail(false);
            } else if (ticks == 286) {
                AirDefenceConsoleScreen.preview(false);
                setScale(mc, 0);
                mc.setScreen(null);
                mc.stop();
            }
        }
    }

    private static void report(String label, int vehicles) {
        List<Integer> fps = benchFps.subList(1, benchFps.size());
        List<Double> mspt = benchMspt.subList(1, benchMspt.size());
        IronDrone.LOGGER
            .info(
                "BENCH {}: {} vehicles, average {} FPS (min {}), server {} ms per tick",
                new Object[]{
                    label,
                    vehicles,
                    String.format("%.1f", fps.stream().mapToInt(Integer::intValue).average().orElse(0.0)),
                    fps.stream().mapToInt(Integer::intValue).min().orElse(0),
                    String.format("%.2f", mspt.stream().mapToDouble(Double::doubleValue).average().orElse(0.0))
                }
            );
        benchFps.clear();
        benchMspt.clear();
    }

    private static Vec3 flatSpot(ServerLevel level, Vec3 from, Vec3 fwd) {
        Types type = Types.MOTION_BLOCKING_NO_LEAVES;

        for (int r = 0; r <= 160; r += 6) {
            for (int k = 0; k < Math.max(1, r); k++) {
                double a = (Math.PI * 2) * k / Math.max(1, r);
                Vec3 c = from.add(Math.cos(a) * r, 0.0, Math.sin(a) * r);
                int min = Integer.MAX_VALUE;
                int max = Integer.MIN_VALUE;
                boolean dry = true;

                for (int i = 0; i <= 12 && dry; i += 2) {
                    for (int j = -3; j <= 3; j += 3) {
                        Vec3 q = c.add(fwd.scale(i)).add(-fwd.z * j, 0.0, fwd.x * j);
                        int h = level.getHeight(type, (int)Math.floor(q.x), (int)Math.floor(q.z));
                        min = Math.min(min, h);
                        max = Math.max(max, h);
                        dry &= level.getFluidState(BlockPos.containing(q.x, h - 1, q.z)).isEmpty()
                            && level.getHeight(Types.MOTION_BLOCKING, (int)Math.floor(q.x), (int)Math.floor(q.z)) == h;
                    }
                }

                if (dry && max - min <= 1) {
                    return c;
                }
            }
        }

        return from;
    }

    private static void cleanUp(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            sp.stopRiding();

            for (UUID id : new UUID[]{sceneStrela, sceneDrone}) {
                Entity e = id == null ? null : sp.serverLevel().getEntity(id);
                if (e != null) {
                    e.discard();
                }
            }

            AABB area = sp.getBoundingBox().inflate(300.0);
            sp.serverLevel().getEntitiesOfClass(Strela10Entity.class, area, s -> s.owner() == null).forEach(Entity::discard);
            sp.serverLevel().getEntitiesOfClass(GepardEntity.class, area, g -> g.owner() == null).forEach(Entity::discard);
            sp.serverLevel().getEntitiesOfClass(GuidedMunition.class, area, m -> m.ownerId() == null && m.isFlying()).forEach(Entity::discard);
        });
    }

    private static Optional<Strela10Entity> strela(Minecraft mc) {
        return mc.level
            .getEntitiesOfClass(Strela10Entity.class, mc.player.getBoundingBox().inflate(16.0))
            .stream()
            .filter(s -> s.getUUID().equals(sceneStrela))
            .findFirst();
    }

    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> IronDrone.LOGGER.info("UI screenshot: {}", msg.getString()));
    }

    private static void setScale(Minecraft mc, int scale) {
        mc.options.guiScale().set(scale);
        mc.resizeDisplay();
    }

    private static void open(Minecraft mc) {
        BlockPos p = mc.player.blockPosition();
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
                new TrackPayload.Track(-2, "geran2", p.getX() + 95, p.getY() + 40, p.getZ() + 25, 340.0F, (byte)3, p.getX() + 120, p.getZ() + 50),
                new TrackPayload.Track(-3, "banderol", p.getX() - 40, p.getY() + 20, p.getZ() + 20, 200.0F, (byte)1, p.getX() + 120, p.getZ() + 50)
            )
        );
        mc.setScreen(new TabletScreen(InteractionHand.MAIN_HAND, null, plan));
    }

    private record Ride(Supplier<? extends EntityType<?>> type, int seat, String name) {
    }

    private static final class Vec3Help {
        static Vec3 ahead(float yaw, double distance) {
            return Vec3.directionFromRotation(0.0F, yaw).scale(distance);
        }
    }
}
