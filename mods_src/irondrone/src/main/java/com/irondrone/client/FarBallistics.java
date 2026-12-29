package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import com.irondrone.entity.HimarsRocketEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.common.NeoForge;

public final class FarBallistics {
    private static final int GONE_KEPT = 200;
    private static final Map<Integer, HimarsRocketEntity> ghosts = new HashMap<>();
    private static final Map<Integer, Long> gone = new HashMap<>();
    private static ClientLevel lastLevel;
    private static long ticks;

    private FarBallistics() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> tick());
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> {
            if (event.getStage() == Stage.AFTER_ENTITIES) {
                draw(event.getCamera().getPosition(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> clear());
    }

    public static void gone(int id) {
        gone.put(id, ticks);
        HimarsRocketEntity ghost = ghosts.remove(id);
        if (ghost != null) {
            ghost.discard();
        }
    }

    public static void untracked(HimarsRocketEntity real) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && real.level() == level && !gone.containsKey(real.getId()) && !ghosts.containsKey(real.getId())) {
            if (real.getType().create(level) instanceof HimarsRocketEntity ghost) {
                ghost.followOn(real);
                if (!ghost.flightOver()) {
                    SmokeTrails.handOver(real, ghost);
                    ghosts.put(real.getId(), ghost);
                }
            }
        }
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != lastLevel) {
            clear();
            lastLevel = level;
        }

        if (level != null && !mc.isPaused()) {
            ticks++;
            gone.values().removeIf(t -> ticks - t > 200L);
            Iterator<Entry<Integer, HimarsRocketEntity>> it = ghosts.entrySet().iterator();

            while (it.hasNext()) {
                Entry<Integer, HimarsRocketEntity> e = it.next();
                HimarsRocketEntity ghost = e.getValue();
                if (level.getEntity(e.getKey()) instanceof HimarsRocketEntity real) {
                    SmokeTrails.handOver(ghost, real);
                    ghost.discard();
                    it.remove();
                } else {
                    ghost.setOldPosAndRot();
                    ghost.tickCount++;
                    ghost.tick();
                    if (ghost.flightOver() || ghost.isRemoved()) {
                        ghost.discard();
                        it.remove();
                    }
                }
            }
        }
    }

    private static void draw(Vec3 cam, float partialTick) {
        if (!ghosts.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            BufferSource buffers = mc.renderBuffers().bufferSource();
            PoseStack pose = new PoseStack();
            float fogStart = RenderSystem.getShaderFogStart();
            float fogEnd = RenderSystem.getShaderFogEnd();
            RenderSystem.setShaderFogStart(1.0E7F);
            RenderSystem.setShaderFogEnd(2.0E7F);

            for (HimarsRocketEntity g : ghosts.values()) {
                double x = Mth.lerp(partialTick, g.xo, g.getX()) - cam.x;
                double y = Mth.lerp(partialTick, g.yo, g.getY()) - cam.y;
                double z = Mth.lerp(partialTick, g.zo, g.getZ()) - cam.z;
                mc.getEntityRenderDispatcher().render(g, x, y, z, Mth.rotLerp(partialTick, g.yRotO, g.getYRot()), partialTick, pose, buffers, 15728880);
            }

            buffers.endBatch();
            RenderSystem.setShaderFogStart(fogStart);
            RenderSystem.setShaderFogEnd(fogEnd);
        }
    }

    private static void clear() {
        for (HimarsRocketEntity g : ghosts.values()) {
            g.discard();
        }

        ghosts.clear();
        gone.clear();
    }
}
