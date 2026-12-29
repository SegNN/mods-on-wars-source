package com.irondrone.client.debug;

import com.irondrone.IronDrone;
import com.irondrone.entity.ContainerEntity;
import com.irondrone.registry.ModEntities;
import com.irondrone.registry.ModItems;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class BlastShots {
    private static final int HALF = 18;
    private static final int DEEP = 8;
    private static Vec3 start;
    private static Vec3 site;
    private static ContainerEntity store;

    private BlastShots() {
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
                level.setDayTime(13400L);
                level.setWeatherParameters(6000, 0, false, false);
                start = sp.position();
                site = new Vec3(Mth.floor(start.x) + 0.5, Mth.floor(start.y) + 40, Mth.floor(start.z) - 30 + 0.5);
                earth(level, true);
                store = (ContainerEntity)((EntityType)ModEntities.CONTAINER_CAMO.get()).create(level);
                store.moveTo(site.x, site.y, site.z, 0.0F, 0.0F);
                level.addFreshEntity(store);

                for (int i = 0; i < 5; i++) {
                    store.store().setItem(i, new ItemStack((ItemLike)ModItems.AMMO_CRATE.get(), 60));
                }

                look(sp, site.add(0.0, 6.0, 44.0), site.add(0.0, 12.0, 0.0));
            });
        } else if (ticks == 70) {
            server.execute(() -> store.hurt(server.overworld().damageSources().explosion(null, null), 12.0F));
        } else if (ticks == 73) {
            grab(mc, "blast_0_flash");
            server.execute(() -> look(server.getPlayerList().getPlayer(uuid), site.add(0.0, 6.0, 44.0), site.add(0.0, 12.0, 0.0)));
        } else if (ticks == 85) {
            grab(mc, "blast_1_fountain");
            server.execute(() -> look(server.getPlayerList().getPlayer(uuid), site.add(0.0, 6.0, 44.0), site.add(0.0, 12.0, 0.0)));
        } else if (ticks == 100) {
            grab(mc, "blast_2_peak");
            server.execute(() -> look(server.getPlayerList().getPlayer(uuid), site.add(0.0, 6.0, 44.0), site.add(0.0, 12.0, 0.0)));
        } else if (ticks == 130) {
            grab(mc, "blast_3_cloud");
            server.execute(() -> look(server.getPlayerList().getPlayer(uuid), site.add(0.0, 6.0, 44.0), site.add(0.0, 12.0, 0.0)));
        } else if (ticks == 200) {
            grab(mc, "blast_4_burning");
            server.execute(() -> look(server.getPlayerList().getPlayer(uuid), site.add(0.0, 6.0, 44.0), site.add(0.0, 12.0, 0.0)));
        } else if (ticks == 300) {
            grab(mc, "blast_5_late");
            server.execute(() -> look(server.getPlayerList().getPlayer(uuid), site.add(0.0, 6.0, 44.0), site.add(0.0, 12.0, 0.0)));
        } else if (ticks == 380) {
            server.execute(() -> look(server.getPlayerList().getPlayer(uuid), site.add(0.0, 24.0, 16.0), site.add(0.0, -2.0, 0.0)));
        } else if (ticks == 390) {
            grab(mc, "blast_6_crater");
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                if (!store.isRemoved()) {
                    store.discard();
                }

                earth(sp.serverLevel(), false);
                sp.serverLevel().setDayTime(6000L);
                sp.teleportTo(sp.serverLevel(), start.x, start.y, start.z, sp.getYRot(), 0.0F);
            });
        } else if (ticks == 400) {
            mc.options.hideGui = false;
            mc.stop();
        }
    }

    private static void earth(ServerLevel level, boolean on) {
        BlockPos c = BlockPos.containing(site.x, site.y - 1.0, site.z);

        for (int x = -18; x <= 18; x++) {
            for (int z = -18; z <= 18; z++) {
                for (int y = -7; y <= (on ? 0 : 6); y++) {
                    BlockState state = on && y <= 0
                        ? (y == 0 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.DIRT.defaultBlockState())
                        : Blocks.AIR.defaultBlockState();
                    level.setBlock(c.offset(x, y, z), state, 2);
                }
            }
        }
    }

    private static void look(ServerPlayer sp, Vec3 feet, Vec3 at) {
        Vec3 d = at.subtract(feet.add(0.0, sp.getEyeHeight(), 0.0));
        float yaw = (float)(Mth.atan2(-d.x, d.z) * 180.0F / (float)Math.PI);
        float pitch = (float)(-Mth.atan2(d.y, d.horizontalDistance()) * 180.0F / (float)Math.PI);
        sp.teleportTo(sp.serverLevel(), feet.x, feet.y, feet.z, yaw, pitch);
        sp.getAbilities().flying = true;
        sp.onUpdateAbilities();
    }

    private static void grab(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> IronDrone.LOGGER.info("UI screenshot: {}", msg.getString()));
    }
}
