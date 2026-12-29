package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.client.MarkingLayer;
import com.irondrone.client.MarkingScreen;
import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.Markable;
import com.irondrone.entity.Marking;
import com.irondrone.entity.Markings;
import com.irondrone.entity.Packable;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.BakedGeoModel;

final class MarkingShots {
    private static final int HALF = 18;
    private static final int STEP = 100;
    private static final List<Supplier<? extends EntityType<?>>> TYPES = List.of(
        ModEntities.KAMAZ::get,
        ModEntities.HMMWV::get,
        ModEntities.TOR::get,
        ModEntities.M109::get,
        ModEntities.PANTSIR::get,
        ModEntities.GEPARD::get,
        ModEntities.HIMARS::get,
        ModEntities.DERIVATSIYA::get,
        ModEntities.STRELA10::get,
        ModEntities.SU24M::get,
        ModEntities.AVENGER::get,
        ModEntities.TORNADO::get,
        ModEntities.SHILKA::get,
        ModEntities.MAN::get
    );
    private static final Marking SIDES = new Marking("Z", 0, Marking.COLORS[0], 0.0F, 0.0F, 0.0F, -1.0F, 0.0F, 0.0F, 16.0F, 0.0F, true);
    private static final Marking FRONT = new Marking("V", 2, Marking.COLORS[0], 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 14.0F, 0.0F, false);
    private static final Marking REAR = new Marking("▲", 0, Marking.COLORS[3], 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 12.0F, 0.0F, false);
    private static final Marking TOP = new Marking("✚", 0, Marking.COLORS[0], 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 24.0F, 0.0F, false);
    private static Vec3 start;
    private static Vec3 site;
    private static Entity vehicle;
    private static volatile int vehicleId = -1;
    private static int screenAt = -1;

    private MarkingShots() {
    }

    static void tick(Minecraft mc, int ticks) {
        IntegratedServer server = mc.getSingleplayerServer();
        UUID uuid = mc.player.getUUID();
        if (ticks == 40) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                ServerLevel level = sp.serverLevel();
                level.setDayTime(6000L);
                level.setWeatherParameters(6000, 0, false, false);
                sp.setGameMode(GameType.CREATIVE);
                sp.getAbilities().flying = true;
                sp.onUpdateAbilities();
                sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)ModItems.MARKING_KIT.get()));
                start = sp.position();
                site = new Vec3(Mth.floor(start.x) + 0.5, Mth.floor(start.y) + 40, Mth.floor(start.z) - 14 + 0.5);
                floor(level, true);
            });
        } else {
            int k = ticks - 60;
            if (k >= 0 && site != null) {
                int i = k / 100;
                int t = k % 100;
                if (i < TYPES.size()) {
                    vehicleShots(mc, server, uuid, i, t);
                } else {
                    screenShots(mc, server, uuid, k - TYPES.size() * 100);
                }
            }
        }
    }

    private static void vehicleShots(Minecraft mc, MinecraftServer server, UUID uuid, int i, int t) {
        String name = EntityType.getKey(TYPES.get(i).get()).getPath();
        if (t == 0) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                vehicle = TYPES.get(i).get().create(sp.serverLevel());
                vehicle.moveTo(site.x, site.y, site.z, 180.0F, 0.0F);
                if (vehicle instanceof Strela10Entity s) {
                    s.setMode(Strela10Entity.Mode.OFF);
                }

                sp.serverLevel().addFreshEntity(vehicle);
                vehicleId = vehicle.getId();
                look(sp, eye(-0.55, 0.35, -0.75), site.add(0.0, 1.5, 0.0));
            });
        } else if (t == 15) {
            Entity seen = mc.level.getEntity(vehicleId);
            MarkingLayer.capture(seen);
        } else if (t == 25) {
            BakedGeoModel model = MarkingLayer.capturedModel();
            if (model == null) {
                IronDrone.LOGGER.warn("markings: {} not drawn yet, no model", name);
                return;
            }

            char emblem = Marking.EMBLEMS.charAt(i * 3 % Marking.EMBLEMS.length());
            char flag = Marking.FLAGS.charAt(i % Marking.FLAGS.length());
            char picto = Marking.PICTOGRAMS.charAt(i % Marking.PICTOGRAMS.length());
            Markings laid = MarkingLayer.laidOut(
                model,
                MarkingLayer.capturedTexture(),
                SIDES.withText(String.valueOf(emblem)),
                FRONT.withText("" + flag + (i + 1)).withFrame(0),
                REAR.withText(String.valueOf(picto)),
                TOP
            );
            IronDrone.LOGGER.info("markings: {} laid {} signs: {}", new Object[]{name, laid.signs().size(), laid.signs()});
            server.execute(() -> ((Markable)vehicle).setMarkings(laid));
        } else if (t == 45) {
            grab(mc, "markings_" + name + "_fl");
            server.execute(() -> look(server.getPlayerList().getPlayer(uuid), eye(0.6, 0.3, 0.8), site.add(0.0, 1.5, 0.0)));
        } else if (t == 60) {
            grab(mc, "markings_" + name + "_rr");
            server.execute(() -> look(server.getPlayerList().getPlayer(uuid), eye(-0.05, 1.6, 0.4), site.add(0.0, 0.5, 0.0)));
        } else if (t == 75) {
            grab(mc, "markings_" + name + "_top");
            server.execute(() -> look(server.getPlayerList().getPlayer(uuid), eye(-1.0, 0.25, 0.02), site.add(0.0, 1.5, 0.0)));
        } else if (t == 88) {
            grab(mc, "markings_" + name + "_left");
            MarkingLayer.capture(null);
            server.execute(() -> {
                if (vehicle != null) {
                    vehicle.discard();
                }
            });
        }
    }

    private static Vec3 eye(double right, double up, double back) {
        double size = vehicle instanceof GroundVehicle v ? Math.max(v.body.front() + v.body.rear(), 4.0) : 18.0;
        return site.add(right * size, up * size, back * size);
    }

    private static void screenShots(Minecraft mc, MinecraftServer server, UUID uuid, int t) {
        if (t == 0) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                vehicle = ((EntityType)ModEntities.TIGR.get()).create(sp.serverLevel());
                vehicle.moveTo(site.x, site.y, site.z, 180.0F, 0.0F);
                sp.serverLevel().addFreshEntity(vehicle);
                vehicleId = vehicle.getId();
                look(sp, site.add(-4.0, 0.2, -5.0), site.add(0.0, 1.2, 0.0));
            });
        } else if (t == 20) {
            Entity seen = mc.level.getEntity(vehicleId);
            mc.options.hideGui = false;
            if (seen != null) {
                MarkingScreen.showTab(5);
                mc.setScreen(new MarkingScreen(seen));
                screenAt = t;
            } else {
                IronDrone.LOGGER.warn("markings: the Tigr is not here on the client");
            }
        } else if (t == 60) {
            grab(mc, "markings_screen_empty");
            if (mc.screen instanceof MarkingScreen screen) {
                screen.layOutAll();
            }
        } else if (t == 80) {
            grab(mc, "markings_screen_laid");
        } else if (t == 95) {
            if (mc.screen instanceof MarkingScreen screen) {
                screen.onClose();
            }
        } else if (t == 115) {
            grab(mc, "markings_tigr_done");
            server.execute(() -> {
                Markings onServer = ((Markable)vehicle).markings();
                IronDrone.LOGGER.info("markings: the server's Tigr carries {} signs", onServer.signs().size());
                ((Packable)vehicle).packUp();
            });
        } else if (t == 125) {
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);

                for (ItemEntity item : sp.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(site, site).inflate(8.0))) {
                    ItemStack stack = item.getItem();
                    IronDrone.LOGGER.info("markings: packed up into {} carrying {} signs", stack, Markings.of(stack).signs().size());
                    item.discard();
                }

                floor(sp.serverLevel(), false);
                sp.teleportTo(sp.serverLevel(), start.x, start.y, start.z, sp.getYRot(), 0.0F);
            });
        } else if (t == 135) {
            mc.stop();
        }
    }

    private static void floor(ServerLevel level, boolean on) {
        BlockPos c = BlockPos.containing(site.x, site.y - 1.0, site.z);

        for (int x = -18; x <= 18; x++) {
            for (int z = -18; z <= 18; z++) {
                level.setBlock(c.offset(x, 0, z), on ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    private static void look(ServerPlayer sp, Vec3 feet, Vec3 at) {
        Vec3 d = at.subtract(feet.add(0.0, sp.getEyeHeight(), 0.0));
        float yaw = (float)(Mth.atan2(-d.x, d.z) * 180.0F / (float)Math.PI);
        float pitch = (float)(-Mth.atan2(d.y, d.horizontalDistance()) * 180.0F / (float)Math.PI);
        sp.teleportTo(sp.serverLevel(), feet.x, feet.y, feet.z, yaw, pitch);
    }

    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> IronDrone.LOGGER.info("UI screenshot: {}", msg.getString()));
    }
}
