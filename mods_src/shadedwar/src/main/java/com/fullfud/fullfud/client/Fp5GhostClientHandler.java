package com.fullfud.fullfud.client;

import com.fullfud.fullfud.client.particle.Fp5ClientVfx;
import com.fullfud.fullfud.client.render.DistantModelRendering;
import com.fullfud.fullfud.client.sound.Fp5SoundHandler;
import com.fullfud.fullfud.client.vfx.LongRangeVisibility;
import com.fullfud.fullfud.client.vfx.VfxRenderPipeline;
import com.fullfud.fullfud.common.entity.ClientFlightSmoothing;
import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.common.entity.Geran5Entity;
import com.fullfud.fullfud.core.DroneEntityIndex;
import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.network.packet.Fp5GhostUpdatePacket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "fullfud",
   value = {Dist.CLIENT}
)
public final class Fp5GhostClientHandler {
   private static final Map<UUID, Fp5GhostClientHandler.Ghost> GHOSTS = new HashMap<>();
   private static ClientLevel lastLevel;

   private Fp5GhostClientHandler() {
   }

   public static void clear() {
      for (UUID id : GHOSTS.keySet()) {
         Fp5ClientVfx.remove(id);
      }

      GHOSTS.clear();
      lastLevel = null;
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut event) {
      clear();
      DroneEntityIndex.clearClient();
   }

   @SubscribeEvent
   public static void onUnload(Unload event) {
      if (event.getLevel() == lastLevel) {
         clear();
      }
   }

   public static void handle(Fp5GhostUpdatePacket packet) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && packet != null && packet.id() != null) {
         if (Double.isFinite(packet.x()) && Double.isFinite(packet.y()) && Double.isFinite(packet.z())) {
            if (lastLevel != minecraft.level) {
               clear();
               lastLevel = minecraft.level;
            }

            if (packet.removed()) {
               GHOSTS.remove(packet.id());
               Fp5ClientVfx.remove(packet.id());
               Fp5SoundHandler.stopForFlamingo(packet.id());
            } else {
               GHOSTS.computeIfAbsent(packet.id(), ignored -> new Fp5GhostClientHandler.Ghost(minecraft.level, packet))
                  .update(packet, minecraft.level.getGameTime());
            }
         }
      }
   }

   public static List<Fp5FlamingoEntity> audibleGhosts(Set<UUID> loadedIds) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && minecraft.getCameraEntity() != null && lastLevel == minecraft.level) {
         long now = minecraft.level.getGameTime();
         Vec3 listener = minecraft.getCameraEntity().position();
         List<Fp5FlamingoEntity> audible = new ArrayList<>();

         for (Entry<UUID, Fp5GhostClientHandler.Ghost> entry : GHOSTS.entrySet()) {
            Fp5GhostClientHandler.Ghost ghost = entry.getValue();
            if (!loadedIds.contains(entry.getKey())
               && ghost.current.launched()
               && now - ghost.lastUpdateTick <= 40L
               && !(listener.distanceToSqr(ghost.entity.position()) > 360000.0)) {
               audible.add(ghost.entity);
            }
         }

         return audible;
      } else {
         return List.of();
      }
   }

   public static List<Geran5Entity> collisionGerans(AABB area, Set<UUID> loadedIds) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && lastLevel == minecraft.level) {
         long now = minecraft.level.getGameTime();
         List<Geran5Entity> result = new ArrayList<>();

         for (Entry<UUID, Fp5GhostClientHandler.Ghost> entry : GHOSTS.entrySet()) {
            Fp5GhostClientHandler.Ghost ghost = entry.getValue();
            if (!loadedIds.contains(entry.getKey()) && now - ghost.lastUpdateTick <= 16L && ghost.entity instanceof Geran5Entity geran) {
               ghost.advance(now);
               Fp5GhostUpdatePacket data = ghost.current;
               float blend = data.launched()
                  ? 1.0F + Mth.clamp((float)(now - ghost.lastUpdateTick), 0.0F, 1.0F)
                  : Mth.clamp((float)(now - ghost.lastUpdateTick) / 4.0F, 0.0F, 1.0F);
               geran.applyClientGhostState(
                  ghost.render.x,
                  ghost.render.y,
                  ghost.render.z,
                  Mth.rotLerp(blend, ghost.previous.yaw(), data.yaw()),
                  Mth.rotLerp(blend, ghost.previous.pitch(), data.pitch()),
                  Mth.rotLerp(blend, ghost.previous.roll(), data.roll()),
                  data.onLauncher(),
                  data.launched(),
                  data.booster(),
                  data.damageHits()
               );
               geran.applyClientDamageVariant(data.damageVariant());
               if (geran.getBoundingBox().intersects(area)) {
                  result.add(geran);
               }
            }
         }

         return result;
      } else {
         return List.of();
      }
   }

   public static void render(RenderLevelStageEvent event, Minecraft minecraft) {
      if (lastLevel != minecraft.level) {
         clear();
         lastLevel = minecraft.level;
      }

      if (minecraft.level != null && minecraft.player != null && !GHOSTS.isEmpty()) {
         long now = minecraft.level.getGameTime();
         GHOSTS.entrySet().removeIf(entryx -> {
            boolean expired = now - ((Fp5GhostClientHandler.Ghost)entryx.getValue()).lastUpdateTick > 40L;
            if (expired) {
               Fp5ClientVfx.remove((UUID)entryx.getKey());
            }

            return expired;
         });
         Set<UUID> loaded = new HashSet<>();

         for (Entity entity : DroneEntityIndex.flamingos(minecraft.level)) {
            if (entity instanceof Fp5FlamingoEntity flamingo && flamingo.isAlive() && !flamingo.isRemoved()) {
               loaded.add(flamingo.getUUID());
            }
         }

         Vec3 camera = event.getCamera().getPosition();
         LongRangeVisibility visibility = VfxRenderPipeline.isShaderShadowPass()
            ? null
            : new LongRangeVisibility(
               event.getPoseStack().last().pose(), event.getProjectionMatrix(), camera.x, camera.y, camera.z
            );
         BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
         boolean renderedAny = false;

         for (Entry<UUID, Fp5GhostClientHandler.Ghost> entry : GHOSTS.entrySet()) {
            if (!loaded.contains(entry.getKey())) {
               Fp5GhostClientHandler.Ghost ghost = entry.getValue();
               Fp5GhostUpdatePacket data = ghost.current;
               ghost.advance(now);
               float blend = data.launched()
                  ? 1.0F + Mth.clamp((float)(now - ghost.lastUpdateTick) + event.getPartialTick(), 0.0F, 1.0F)
                  : Mth.clamp(((float)(now - ghost.lastUpdateTick) + event.getPartialTick()) / 4.0F, 0.0F, 1.0F);
               double x = Mth.lerp(event.getPartialTick(), ghost.previousRender.x, ghost.render.x);
               double y = Mth.lerp(event.getPartialTick(), ghost.previousRender.y, ghost.render.y);
               double z = Mth.lerp(event.getPartialTick(), ghost.previousRender.z, ghost.render.z);
               double dx = x - camera.x;
               double dy = y - camera.y;
               double dz = z - camera.z;
               if (!(dx * dx + dy * dy + dz * dz > 1.6777216E7)) {
                  float yaw = Mth.rotLerp(blend, ghost.previous.yaw(), data.yaw());
                  float pitch = Mth.rotLerp(blend, ghost.previous.pitch(), data.pitch());
                  float roll = Mth.rotLerp(blend, ghost.previous.roll(), data.roll());
                  ghost.entity.applyClientGhostState(x, y, z, yaw, pitch, roll, data.onLauncher(), data.launched(), data.booster(), data.damageHits());
                  ghost.entity.applyClientDamageVariant(data.damageVariant());
                  if (data.launched() && ghost.lastParticleTick != now) {
                     ghost.lastParticleTick = now;
                     Fp5ClientVfx.tick(ghost.entity, false);
                  }

                  if (visibility == null || visibility.visible(x, y, z, 12.0)) {
                     int packedLight = LightTexture.pack(15, 15);
                     DistantModelRendering.renderPicture(
                        event, ghost.entity, dx, dy, dz, data.launched() && !data.onLauncher() ? 6.0F : 0.0F, bufferSource, packedLight
                     );
                     renderedAny = true;
                  }
               }
            }
         }

         if (renderedAny) {
            bufferSource.endBatch();
         }
      }
   }

   private static final class Ghost {
      private final Fp5FlamingoEntity entity;
      private Fp5GhostUpdatePacket previous;
      private Fp5GhostUpdatePacket current;
      private Vec3 render;
      private Vec3 previousRender;
      private Vec3 velocity = Vec3.ZERO;
      private boolean pendingPacket;
      private long lastRenderTick;
      private long lastUpdateTick;
      private long lastParticleTick = Long.MIN_VALUE;

      private Ghost(ClientLevel level, Fp5GhostUpdatePacket packet) {
         this.entity = (Fp5FlamingoEntity)(packet.geran5()
            ? new Geran5Entity((EntityType<? extends Geran5Entity>)FullfudRegistries.GERAN_5_ENTITY.get(), level)
            : new Fp5FlamingoEntity((EntityType<? extends Fp5FlamingoEntity>)FullfudRegistries.FP5_FLAMINGO_ENTITY.get(), level));
         this.entity.setUUID(packet.id());
         this.entity.noCulling = true;
         this.previous = packet;
         this.current = packet;
         this.render = new Vec3(packet.x(), packet.y(), packet.z());
         this.previousRender = this.render;
         this.lastRenderTick = level.getGameTime() - 1L;
      }

      private void update(Fp5GhostUpdatePacket packet, long tick) {
         Vec3 displacement = new Vec3(packet.x() - this.current.x(), packet.y() - this.current.y(), packet.z() - this.current.z());
         if (displacement.lengthSqr() > 1.0E-6) {
            this.velocity = ClientFlightSmoothing.packetVelocity(displacement, this.velocity);
         }

         this.previous = this.current;
         this.current = packet;
         this.pendingPacket = true;
         this.lastUpdateTick = tick;
         this.entity
            .applyClientGhostState(
               packet.x(),
               packet.y(),
               packet.z(),
               packet.yaw(),
               packet.pitch(),
               packet.roll(),
               packet.onLauncher(),
               packet.launched(),
               packet.booster(),
               packet.damageHits()
            );
         this.entity.applyClientDamageVariant(packet.damageVariant());
      }

      private void advance(long tick) {
         if (tick - this.lastRenderTick > 4L) {
            this.render = new Vec3(this.current.x(), this.current.y(), this.current.z());
            this.previousRender = this.render;
            this.lastRenderTick = tick - 1L;
         }

         for (int i = 0; i < 4 && this.lastRenderTick < tick; i++) {
            this.previousRender = this.render;
            Vec3 latest = new Vec3(this.current.x(), this.current.y(), this.current.z());
            this.render = this.current.onLauncher() ? latest : ClientFlightSmoothing.advance(this.render, latest, this.velocity, this.pendingPacket);
            this.pendingPacket = false;
            this.lastRenderTick++;
         }
      }
   }
}
