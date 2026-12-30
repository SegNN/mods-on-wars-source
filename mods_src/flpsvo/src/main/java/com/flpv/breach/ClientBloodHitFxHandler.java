package com.flpv.breach;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@OnlyIn(Dist.CLIENT)
public final class ClientBloodHitFxHandler {
   private static final ResourceLocation BLOOD_DECAL_TEXTURE = new ResourceLocation("flpv", "textures/breach/blood_cruor_atlas.png");
   private static final double MAX_VISIBLE_DISTANCE_SQR = 4096.0;
   private static final double MAX_DECAL_RENDER_DISTANCE_SQR = 5184.0;
   private static final double SURFACE_OFFSET = 0.0035;
   private static final int MAX_MIST_PARTICLES_PER_SECOND = 180;
   private static final int MAX_ACTIVE_DROPLETS = 420;
   private static final double DROPLET_GRAVITY = 0.0245;
   private static final double DROPLET_DRAG = 0.985;
   private static final double STRING_BREAK = 0.34;
   private static final int CELL_TEAR = 3;
   private static final int CELL_SPECKS = 4;
   private static final int CELL_STREAK = 5;
   private static final int CELL_DROP = 6;
   private static final int CELL_STRAND = 7;
   private static final Map<Integer, ClientBloodHitFxHandler.Wound> WOUNDS = new HashMap<>();
   private static final Map<ChunkPos, ArrayDeque<ClientBloodHitFxHandler.BloodDecal>> DECALS = new HashMap<>();
   private static final ArrayDeque<ClientBloodHitFxHandler.BloodDroplet> DROPLETS = new ArrayDeque<>();
   private static long particleLimiterSecond = -1L;
   private static int particlesThisSecond;
   private static long lastTrailScanTick = -1L;
   private static long lastCleanupMs;
   private static final float HALF_PI = (float) (Math.PI / 2);
   private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
   private static Vec3 lit = UP;
   private static Matrix3f normalMatrix;

   private ClientBloodHitFxHandler() {
   }

   public static void handle(BloodHitFxPacket var0) {
      if ((Boolean)BallisticBlockConfig.BLOOD_EFFECTS_ENABLED.get()) {
         Minecraft var1 = Minecraft.getInstance();
         ClientLevel var2 = var1.level;
         LocalPlayer var3 = var1.player;
         if (var2 != null && var3 != null) {
            Vec3 var4 = new Vec3(var0.x(), var0.y(), var0.z());
            if (!(var3.distanceToSqr(var4) > 4096.0)) {
               Vec3 var5 = new Vec3(var0.dirX(), var0.dirY(), var0.dirZ());
               var5 = var5.lengthSqr() < 0.001 ? var3.getLookAngle() : var5.normalize();
               RandomSource var6 = var2.random;
               double var7 = bloodAmountScale(var2, var4, var0);
               if (!(var7 <= 0.01)) {
                  if ((Boolean)BallisticBlockConfig.ENABLE_BLOOD_MIST.get()) {
                     spawnMist(var2, var6, var4, var5, var0, var7);
                     if ((Boolean)BallisticBlockConfig.BLOOD_PHYSICS_ENABLED.get()) {
                        spawnPhysicsDroplets(var2, var6, var4, var5, var0, var7);
                     } else {
                        spawnFallingDroplets(var2, var6, var4, var5, var0, var7);
                     }
                  }

                  if ((Boolean)BallisticBlockConfig.ENABLE_WALL_SPLATTER.get() && var6.nextDouble() < splatterChance(var2, var4, var0)) {
                     addWallSplatter(var2, var6, var4, var5, var0);
                  }

                  if ((Boolean)BallisticBlockConfig.ENABLE_WALL_SPLATTER.get()) {
                     addGroundSplatter(var2, var6, var4, var5, var0);
                  }
               }
            }
         }
      }
   }

   public static void render(PoseStack var0, Camera var1) {
      if ((Boolean)BallisticBlockConfig.BLOOD_EFFECTS_ENABLED.get() && (!DECALS.isEmpty() || !DROPLETS.isEmpty())) {
         long var2 = System.currentTimeMillis();
         if (var2 - lastCleanupMs >= 500L) {
            lastCleanupMs = var2;
            cleanup(Minecraft.getInstance().level, var2);
         }

         Vec3 var4 = var1.getPosition();
         float var5 = Minecraft.getInstance().getFrameTime();
         Matrix4f var6 = var0.last().pose();
         normalMatrix = var0.last().normal();
         BufferSource var7 = Minecraft.getInstance().renderBuffers().bufferSource();
         RenderType var8 = RenderType.entityCutoutNoCullZOffset(BLOOD_DECAL_TEXTURE);
         VertexConsumer var9 = var7.getBuffer(var8);
         if ((Boolean)BallisticBlockConfig.ENABLE_WALL_SPLATTER.get()) {
            for (ArrayDeque<ClientBloodHitFxHandler.BloodDecal> var11 : DECALS.values()) {
               for (ClientBloodHitFxHandler.BloodDecal var13 : var11) {
                  if (!(var13.position.distanceToSqr(var4) > 5184.0)) {
                     renderDecal(var9, var6, var4, var13);
                  }
               }
            }
         }

         if ((Boolean)BallisticBlockConfig.BLOOD_PHYSICS_ENABLED.get()) {
            for (ClientBloodHitFxHandler.BloodDroplet var15 : DROPLETS) {
               if (!(var15.position.distanceToSqr(var4) > 4096.0)) {
                  renderDroplet(var9, var6, var4, var15, var5);
               }
            }
         }

         var7.endBatch(var8);
      }
   }

   public static boolean bleed(double var0, double var2, double var4, double var6, double var8, double var10, double var12) {
      if ((Boolean)BallisticBlockConfig.BLOOD_EFFECTS_ENABLED.get() && (Boolean)BallisticBlockConfig.BLOOD_PHYSICS_ENABLED.get()) {
         addDroplet(new ClientBloodHitFxHandler.BloodDroplet(new Vec3(var0, var2, var4), new Vec3(var6, var8, var10), var12, 0, 160, false, false));
         return true;
      } else {
         return false;
      }
   }

   public static void forgetWound(int var0) {
      WOUNDS.remove(var0);
   }

   public static void clear() {
      DECALS.clear();
      DROPLETS.clear();
      WOUNDS.clear();
      particleLimiterSecond = -1L;
      particlesThisSecond = 0;
      lastTrailScanTick = -1L;
   }

   public static void tick() {
      if (!(Boolean)BallisticBlockConfig.BLOOD_EFFECTS_ENABLED.get()) {
         clear();
      } else {
         Minecraft var0 = Minecraft.getInstance();
         ClientLevel var1 = var0.level;
         LocalPlayer var2 = var0.player;
         if (var1 != null && var2 != null) {
            if ((Boolean)BallisticBlockConfig.BLOOD_PHYSICS_ENABLED.get()) {
               tickWounds(var1);
               tickDroplets(var1, var2);
            } else {
               DROPLETS.clear();
            }

            if ((Boolean)BallisticBlockConfig.BLOOD_TRAILS_ENABLED.get() && (Boolean)BallisticBlockConfig.BLOOD_PHYSICS_ENABLED.get()) {
               tickBloodTrails(var1, var2);
            }
         } else {
            clear();
         }
      }
   }

   private static void spawnMist(ClientLevel var0, RandomSource var1, Vec3 var2, Vec3 var3, BloodHitFxPacket var4, double var5) {
      if (!(var5 <= 0.01)) {
         int var7 = (int)Math.ceil(28.0 * var5);
         int var8 = (Integer)BallisticBlockConfig.MAX_BLOOD_PARTICLES_PER_IMPACT.get();
         int var9 = reserveParticles(Math.min(Math.min(Math.max(8, var7), var4.shotgun() ? 42 : 30), var8));
         if (var9 > 0) {
            DustParticleOptions var10 = new DustParticleOptions(new Vector3f(0.62F, 0.018F, 0.014F), 0.92F);

            for (int var11 = 0; var11 < var9; var11++) {
               Vec3 var12 = randomSpread(var1, var4.shotgun() ? 0.16 : 0.085);
               Vec3 var13 = var3.scale(0.055 + var1.nextDouble() * 0.105).add(var12).add(0.0, 0.005 + var1.nextDouble() * 0.018, 0.0);
               Vec3 var14 = var2.add(randomSpread(var1, 0.105));
               if (var11 % 4 == 0) {
                  Particle var15 = Minecraft.getInstance()
                     .particleEngine
                     .createParticle(ParticleTypes.SMOKE, var14.x, var14.y, var14.z, var13.x, var13.y, var13.z);
                  if (var15 != null) {
                     var15.setColor(0.52F + var1.nextFloat() * 0.16F, 0.018F, 0.014F);
                     var15.scale(0.48F + var1.nextFloat() * 0.32F);
                     var15.setLifetime(8 + var1.nextInt(10));
                  }
               } else {
                  var0.addParticle(var10, var14.x, var14.y, var14.z, var13.x, var13.y, var13.z);
               }
            }
         }
      }
   }

   private static void spawnPhysicsDroplets(ClientLevel var0, RandomSource var1, Vec3 var2, Vec3 var3, BloodHitFxPacket var4, double var5) {
      int var7 = Math.min(
         (Integer)BallisticBlockConfig.MAX_BLOOD_PARTICLES_PER_HIT.get() * 2, (Integer)BallisticBlockConfig.MAX_BLOOD_PARTICLES_PER_IMPACT.get()
      );
      int var8 = Math.min(8 + (int)Math.ceil(26.0 * Math.min(1.4, var5)), var7);
      if (var8 > 2) {
         double var9 = (var4.highCaliber() ? 1.35 : 1.0) * (var4.shotgun() ? 1.15 : 1.0);
         int var11 = Math.max(2, var8 / 4);
         double var12 = 0.12;
         if (var0.getEntity(var4.targetId()) instanceof LivingEntity var14) {
            var12 = var14.getBbWidth() * 0.4;
            ClientBloodHitFxHandler.Wound var16 = WOUNDS.computeIfAbsent(var4.targetId(), var0x -> new ClientBloodHitFxHandler.Wound());
            var16.offset = var2.subtract(var14.position());
            var16.total = var16.left = Math.min(200, var16.left + (int)(60.0 + 80.0 * Math.min(1.0, var5)));
         }

         jet(var1, var2.add(var3.scale(var12)), var3, var8 - var11, var9, var4.highCaliber(), var4.shotgun());
         jet(var1, var2.subtract(var3.scale(var12 * 0.6)), var3.scale(-1.0), var11, var9 * 0.6, var4.highCaliber(), var4.shotgun());
      }
   }

   private static void jet(RandomSource var0, Vec3 var1, Vec3 var2, int var3, double var4, boolean var6, boolean var7) {
      double var8 = var7 ? 0.55 : 0.36;
      Vec3 var10 = new Vec3((var0.nextDouble() - 0.5) * var8, (var0.nextDouble() - 0.2) * var8, (var0.nextDouble() - 0.5) * var8);
      long[] var11 = new long[2];
      ClientBloodHitFxHandler.BloodDroplet var12 = null;

      for (int var13 = 0; var13 < var3; var13++) {
         double var14 = var3 > 1 ? (double)var13 / (var3 - 1) : 1.0;
         Vec3 var16 = var2.add(0.0, 0.12, 0.0).add(var10.scale(var14)).add(randomSpread(var0, var8 * 0.5)).normalize();
         double var17 = (0.07 + 0.24 * var14) * (0.9 + var0.nextDouble() * 0.2) * var4;
         double var19 = (0.02 + var0.nextDouble() * 0.026) * (var6 ? 1.25 : 1.0);
         ClientBloodHitFxHandler.BloodDroplet var21 = new ClientBloodHitFxHandler.BloodDroplet(
            var1.add(var16.scale(0.05 * var14)), var16.scale(var17), var19, 0, 160, var6, var7, var11
         );
         var21.next = var12;
         var12 = var21;
         addDroplet(var21);
      }
   }

   private static void tickWounds(ClientLevel var0) {
      Iterator var1 = WOUNDS.entrySet().iterator();

      while (var1.hasNext()) {
         Entry var2 = (Entry)var1.next();
         ClientBloodHitFxHandler.Wound var3 = (ClientBloodHitFxHandler.Wound)var2.getValue();
         if (--var3.left > 0 && var0.getEntity((Integer)var2.getKey()) instanceof LivingEntity var4) {
            RandomSource var6 = var0.random;
            if (!var4.isInvisible() && !(var6.nextFloat() > 0.22F * var3.left / Math.max(1, var3.total) + 0.05F)) {
               addDroplet(
                  new ClientBloodHitFxHandler.BloodDroplet(
                     var4.position().add(var3.offset),
                     new Vec3((var6.nextDouble() - 0.5) * 0.025, -var6.nextDouble() * 0.03, (var6.nextDouble() - 0.5) * 0.025),
                     0.014 + var6.nextDouble() * 0.014,
                     0,
                     160,
                     false,
                     false
                  )
               );
            }
         } else {
            var1.remove();
         }
      }
   }

   private static void spawnFallingDroplets(ClientLevel var0, RandomSource var1, Vec3 var2, Vec3 var3, BloodHitFxPacket var4, double var5) {
      int var7 = Math.max(0, (Integer)BallisticBlockConfig.MAX_BLOOD_PARTICLES_PER_IMPACT.get() / 2);
      int var8 = reserveParticles(Math.min(Math.min(Math.max(5, (int)Math.ceil(18.0 * var5)), var4.shotgun() ? 28 : 18), var7));
      if (var8 > 0) {
         DustParticleOptions var9 = new DustParticleOptions(new Vector3f(0.52F, 0.0F, 0.0F), 1.05F);

         for (int var10 = 0; var10 < var8; var10++) {
            Vec3 var11 = var3.scale(0.018 + var1.nextDouble() * 0.05);
            Vec3 var12 = randomSpread(var1, var4.shotgun() ? 0.1 : 0.055);
            Vec3 var13 = var11.add(var12).add(0.0, -0.085 - var1.nextDouble() * 0.12, 0.0);
            Vec3 var14 = var2.add(randomSpread(var1, 0.12)).add(0.0, var1.nextDouble() * 0.12, 0.0);
            Particle var15 = Minecraft.getInstance()
               .particleEngine
               .createParticle(var9, var14.x, var14.y, var14.z, var13.x, var13.y, var13.z);
            if (var15 != null) {
               var15.setColor(0.48F + var1.nextFloat() * 0.18F, 0.0F, 0.0F);
               var15.scale(0.72F + var1.nextFloat() * 0.42F);
               var15.setLifetime(16 + var1.nextInt(12));
            }
         }
      }
   }

   private static void addWallSplatter(ClientLevel var0, RandomSource var1, Vec3 var2, Vec3 var3, BloodHitFxPacket var4) {
      int var5 = (Integer)BallisticBlockConfig.MAX_BLOOD_DECALS_PER_CHUNK.get();
      if (var5 > 0 && !(var4.armorReduction() < 0.18F)) {
         Vec3 var6 = var2.add(var3.scale(0.2));
         Vec3 var7 = var2.add(var3.scale(!var4.highCaliber() && !var4.shotgun() ? 3.2 : 4.6));
         BlockHitResult var8 = var0.clip(new ClipContext(var6, var7, Block.COLLIDER, Fluid.NONE, Minecraft.getInstance().player));
         if (var8.getType() == Type.BLOCK) {
            Vec3 var9 = Vec3.atLowerCornerOf(var8.getDirection().getNormal()).normalize();
            Vec3 var10 = var8.getLocation().add(var9.scale(0.0035));
            double var11 = 0.18 + var1.nextDouble() * 0.12;
            if (var4.highCaliber()) {
               var11 *= 1.3;
            }

            if (var4.shotgun()) {
               var11 *= 1.18;
            }

            var11 *= Math.max(0.45, (double)var4.armorReduction());
            splat(var0, var1, var10, var9, var3.scale(0.4), var11, true);
         }
      }
   }

   private static void addGroundSplatter(ClientLevel var0, RandomSource var1, Vec3 var2, Vec3 var3, BloodHitFxPacket var4) {
      int var5 = (Integer)BallisticBlockConfig.MAX_BLOOD_DECALS_PER_CHUNK.get();
      if (var5 > 0 && !(var4.armorReduction() < 0.16F)) {
         Vec3 var6 = var2.add(var3.scale(0.18)).add(0.0, 0.12, 0.0);
         Vec3 var7 = var6.add(var3.scale(var4.shotgun() ? 0.55 : 0.32)).add(0.0, -3.2, 0.0);
         BlockHitResult var8 = var0.clip(new ClipContext(var6, var7, Block.COLLIDER, Fluid.NONE, Minecraft.getInstance().player));
         if (var8.getType() == Type.BLOCK) {
            Vec3 var9 = Vec3.atLowerCornerOf(var8.getDirection().getNormal()).normalize();
            if (!(var9.y < 0.45)) {
               Vec3 var10 = var8.getLocation().add(var9.scale(0.0035));
               double var11 = 0.22 + var1.nextDouble() * 0.18;
               if (var4.highCaliber()) {
                  var11 *= 1.25;
               }

               if (var4.shotgun()) {
                  var11 *= 1.45;
               }

               var11 *= Math.max(0.42, (double)var4.armorReduction());
               splat(var0, var1, var10, var9, new Vec3(var3.x * 0.12, -0.2, var3.z * 0.12), var11 * 0.8, true);
            }
         }
      }
   }

   private static double splatterChance(ClientLevel var0, Vec3 var1, BloodHitFxPacket var2) {
      double var3 = (Double)BallisticBlockConfig.BLOOD_SPLATTER_CHANCE.get() * var2.armorReduction();
      if (var2.highCaliber()) {
         var3 *= 1.35;
      }

      if (var2.shotgun()) {
         var3 *= 1.45;
      }

      if (var2.armorPiercing() && var2.armored()) {
         var3 *= 0.72;
      }

      if (isIndoor(var0, var1)) {
         var3 *= 1.12;
      }

      return Math.max(0.0, Math.min(0.85, var3));
   }

   private static void add(ClientBloodHitFxHandler.BloodDecal var0) {
      ChunkPos var1 = new ChunkPos((int)Math.floor(var0.position.x) >> 4, (int)Math.floor(var0.position.z) >> 4);
      ArrayDeque var2 = DECALS.computeIfAbsent(var1, var0x -> new ArrayDeque<>());
      var2.addLast(var0);
      int var3 = (Integer)BallisticBlockConfig.MAX_BLOOD_DECALS_PER_CHUNK.get();

      while (var2.size() > var3) {
         var2.removeFirst();
      }
   }

   private static void addDroplet(ClientBloodHitFxHandler.BloodDroplet var0) {
      if (var0.lifetimeTicks > 0 && !(var0.size <= 0.0)) {
         DROPLETS.addLast(var0);

         while (DROPLETS.size() > 420) {
            DROPLETS.removeFirst().done = true;
         }
      }
   }

   private static void tickDroplets(ClientLevel var0, Player var1) {
      if (!DROPLETS.isEmpty()) {
         Iterator var2 = DROPLETS.iterator();

         while (var2.hasNext()) {
            ClientBloodHitFxHandler.BloodDroplet var3 = (ClientBloodHitFxHandler.BloodDroplet)var2.next();
            if (++var3.ageTicks <= var3.lifetimeTicks && !(var1.distanceToSqr(var3.position) > 4096.0)) {
               BlockPos var4 = BlockPos.containing(var3.position);
               if (!var0.hasChunkAt(var4)) {
                  var2.remove();
               } else {
                  Vec3 var5 = var3.position;
                  var3.previous = var5;
                  if (var3.next != null) {
                     Vec3 var6 = var3.next.position.subtract(var5);
                     if (!var3.next.done && !(var6.lengthSqr() > 0.11560000000000002)) {
                        Vec3 var7 = var6.scale(0.022);
                        var3.velocity = var3.velocity.add(var7);
                        var3.next.velocity = var3.next.velocity.subtract(var7);
                     } else {
                        var3.next = null;
                     }
                  }

                  Vec3 var8 = var5.add(var3.velocity);
                  BlockHitResult var9 = var0.clip(new ClipContext(var5, var8, Block.COLLIDER, Fluid.NONE, var1));
                  if (var9.getType() == Type.BLOCK) {
                     addDropletImpactDecal(var0, var9, var3);
                     var3.done = true;
                     var2.remove();
                  } else {
                     var3.position = var8;
                     var3.velocity = var3.velocity.scale(0.985).add(0.0, -0.0245, 0.0);
                  }
               }
            } else {
               var3.done = true;
               var2.remove();
            }
         }
      }
   }

   private static void addDropletImpactDecal(ClientLevel var0, BlockHitResult var1, ClientBloodHitFxHandler.BloodDroplet var2) {
      if ((Boolean)BallisticBlockConfig.ENABLE_WALL_SPLATTER.get() && (Integer)BallisticBlockConfig.MAX_BLOOD_DECALS_PER_CHUNK.get() > 0) {
         Vec3 var3 = Vec3.atLowerCornerOf(var1.getDirection().getNormal()).normalize();
         Vec3 var4 = var1.getLocation().add(var3.scale(0.0035));
         splat(var0, var0.random, var4, var3, var2.velocity, Mth.clamp(var2.size * 4.6, 0.05, 0.24), false);
      }
   }

   private static void splat(ClientLevel var0, RandomSource var1, Vec3 var2, Vec3 var3, Vec3 var4, double var5, boolean var7) {
      double var8 = Math.abs(var4.dot(var3));
      Vec3 var10 = var4.subtract(var3.scale(var4.dot(var3)));
      double var11 = var10.length();
      double var13 = var4.length();
      if (var3.y > 0.5) {
         var2 = onSnow(var0, var2);
      }

      if (backed(var0, var2, var3)) {
         if (!(var3.y > 0.5) || !joinPool(var0, var2, var5)) {
            BlockPos var15 = backingBlockPos(var2, var3);
            double var16 = Mth.clamp((1.0 + 1.2 * var11 / (var8 + 0.06)) * (0.85 + var1.nextDouble() * 0.3), 1.0, 3.2);
            ClientBloodHitFxHandler.Basis var18 = ClientBloodHitFxHandler.Basis.fromNormal(var3);
            float var19 = var1.nextFloat() * (float) (Math.PI * 2);
            Vec3 var20 = var11 > 0.01 ? var10.scale(1.0 / var11) : var18.tangent;
            if (var11 > 0.01) {
               var19 = (float)Math.atan2(var20.dot(var18.bitangent), var20.dot(var18.tangent));
            }

            int var21 = var16 > 1.9 && !var7 ? 3 : (!(var13 > 0.22) && !var7 ? var1.nextInt(2) : 2 - var1.nextInt(2));
            var16 = 1.0;
            var19 = Math.round(var19 / (float) (Math.PI / 2)) * (float) (Math.PI / 2);
            var2 = grid(var2, var3);

            for (int var22 = 0; var22 < 4 && !lies(var0, var2, var3, var18, var5); var22++) {
               var5 *= 0.7;
            }

            long var31 = System.currentTimeMillis();
            add(new ClientBloodHitFxHandler.BloodDecal(var2, var15, var3, var18.rotated(var19), var21, var5, var16, var31, 0.0));
            if (var7 || var13 > 0.16 && var1.nextInt(2) == 0) {
               Vec3 var24 = var2.add(var20.scale(var5 * (0.6 + var1.nextDouble() * 0.8)));
               BlockPos var25 = backingBlockPos(var24, var3);
               if (lies(var0, var24, var3, var18, var5)) {
                  add(new ClientBloodHitFxHandler.BloodDecal(var24, var25, var3, var18.rotated(var19), 4, var5 * 1.3, Math.min(2.0, var16), var31, 0.0));
               }
            }

            if (Math.abs(var3.y) < 0.5 && var5 > 0.1 && var1.nextFloat() < (var7 ? 0.8F : 0.4F)) {
               double var32 = 0.0;
               double var26 = Math.min(0.9, var5 * (1.5 + var1.nextDouble() * 3.0));

               while (
                  var32 < var26
                     && backed(var0, var2.add(0.0, -var32 - 0.1, 0.0), var3)
                     && !solid(var0, BlockPos.containing(var2.add(var3.scale(0.05)).add(0.0, -var32 - 0.1, 0.0)))
               ) {
                  var32 += 0.1;
               }

               if (var32 > 0.1) {
                  add(new ClientBloodHitFxHandler.BloodDecal(var2.add(var3.scale(6.0E-4)), var15, var3, var18, 5, var5, 1.0, var31, var32));
               }
            }
         }
      }
   }

   private static Vec3 grid(Vec3 var0, Vec3 var1) {
      return new Vec3(
         Math.abs(var1.x) > 0.5 ? var0.x : Math.round(var0.x * 32.0) / 32.0,
         Math.abs(var1.y) > 0.5 ? var0.y : Math.round(var0.y * 32.0) / 32.0,
         Math.abs(var1.z) > 0.5 ? var0.z : Math.round(var0.z * 32.0) / 32.0
      );
   }

   private static double pixels(double var0) {
      return var0 < 0.03 ? 0.0 : (var0 < 0.09 ? 0.0625 : Math.round(var0 * 8.0) / 8.0);
   }

   private static boolean solid(ClientLevel var0, BlockPos var1) {
      return var0.hasChunkAt(var1) && !var0.getBlockState(var1).getCollisionShape(var0, var1).isEmpty();
   }

   private static boolean backed(ClientLevel var0, Vec3 var1, Vec3 var2) {
      BlockPos var3 = backingBlockPos(var1, var2);
      if (!var0.hasChunkAt(var3)) {
         return false;
      } else {
         BlockState var4 = var0.getBlockState(var3);
         if (var4.getRenderShape() == RenderShape.INVISIBLE) {
            return false;
         } else {
            Vec3 var5 = var1.subtract(var2.scale(0.03)).subtract(var3.getX(), var3.getY(), var3.getZ());

            for (AABB var7 : (var4.getBlock() instanceof SnowLayerBlock ? var4.getShape(var0, var3) : var4.getCollisionShape(var0, var3)).toAabbs()) {
               if (var7.contains(var5)) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   private static boolean lies(ClientLevel var0, Vec3 var1, Vec3 var2, ClientBloodHitFxHandler.Basis var3, double var4) {
      Vec3 var6 = var3.tangent.scale(var4 * 0.8);
      Vec3 var7 = var3.bitangent.scale(var4 * 0.8);
      return backed(var0, var1.add(var6), var2)
         && backed(var0, var1.subtract(var6), var2)
         && backed(var0, var1.add(var7), var2)
         && backed(var0, var1.subtract(var7), var2);
   }

   private static Vec3 onSnow(ClientLevel var0, Vec3 var1) {
      BlockPos var2 = BlockPos.containing(var1);
      BlockState var3 = var0.getBlockState(var2);
      return var3.getBlock() instanceof SnowLayerBlock
         ? new Vec3(var1.x, var2.getY() + ((Integer)var3.getValue(SnowLayerBlock.LAYERS)).intValue() / 8.0 + 0.0035, var1.z)
         : var1;
   }

   private static boolean joinPool(ClientLevel var0, Vec3 var1, double var2) {
      ArrayDeque<ClientBloodHitFxHandler.BloodDecal> var4 = DECALS.get(new ChunkPos((int)Math.floor(var1.x) >> 4, (int)Math.floor(var1.z) >> 4));
      if (var4 == null) {
         return false;
      } else {
         for (ClientBloodHitFxHandler.BloodDecal var6 : var4) {
            if (var6.normal.y > 0.5
               && var6.cell < 3
               && Math.abs(var6.position.y - var1.y) < 0.02
               && var6.position.distanceToSqr(var1) < var6.target * var6.target * 0.12) {
               double var7 = Math.min(0.85, Math.sqrt(var6.target * var6.target + var2 * var2 * 0.35));
               if (lies(var0, var6.position, var6.normal, var6.basis, var7)) {
                  var6.target = var7;
               }

               return true;
            }
         }

         return false;
      }
   }

   private static void tickBloodTrails(ClientLevel var0, Player var1) {
      long var2 = var0.getGameTime();
      if (var2 - lastTrailScanTick >= 10L) {
         lastTrailScanTick = var2;
         int var4 = 0;
         int var5 = 0;

         for (LivingEntity var7 : var0.getEntitiesOfClass(LivingEntity.class, var1.getBoundingBox().inflate(18.0), var0x -> var0x.isAlive() && var0x.getMaxHealth() > 0.0F)) {
            if (var4++ >= 8 || var5 >= 2) {
               break;
            }

            if (!(var7.getHealth() / var7.getMaxHealth() > 0.32F)) {
               Vec3 var8 = var7.getDeltaMovement();
               if (!(var8.lengthSqr() < 4.0E-4) && !(var0.random.nextFloat() > 0.35F)) {
                  Vec3 var9 = var7.position().add(0.0, 0.18, 0.0);
                  Vec3 var10 = var8.scale(0.035).add(randomSpread(var0.random, 0.018)).add(0.0, -0.025, 0.0);
                  addDroplet(
                     new ClientBloodHitFxHandler.BloodDroplet(
                        var9,
                        var10,
                        0.032 + var0.random.nextDouble() * 0.018,
                        0,
                        Math.min((Integer)BallisticBlockConfig.BLOOD_LIFETIME_TICKS.get(), 240),
                        false,
                        false
                     )
                  );
                  var5++;
               }
            }
         }
      }
   }

   private static void cleanup(ClientLevel var0, long var1) {
      long var3 = bloodLifetimeMillis();
      Iterator var5 = DECALS.entrySet().iterator();

      while (var5.hasNext()) {
         ArrayDeque var6 = (ArrayDeque)((Entry)var5.next()).getValue();

         while (!var6.isEmpty() && var1 - ((ClientBloodHitFxHandler.BloodDecal)var6.peekFirst()).createdMillis > var3) {
            var6.removeFirst();
         }

         var6.removeIf(var1x -> !hasBackingBlock(var0, (ClientBloodHitFxHandler.BloodDecal)var1x));
         if (var6.isEmpty()) {
            var5.remove();
         }
      }
   }

   private static long bloodLifetimeMillis() {
      long var0 = Math.max(1L, (long)((Integer)BallisticBlockConfig.BLOOD_LIFETIME_TICKS.get()).intValue()) * 50L;
      long var2 = Math.max(1L, (long)((Integer)BallisticBlockConfig.BLOOD_DECAL_LIFETIME_SECONDS.get()).intValue()) * 1000L;
      return Math.min(var0, var2);
   }

   private static boolean hasBackingBlock(ClientLevel var0, ClientBloodHitFxHandler.BloodDecal var1) {
      if (var0 != null && var0.hasChunkAt(var1.backingPos)) {
         BlockState var2 = var0.getBlockState(var1.backingPos);
         if (var1.backing == null) {
            var1.backing = var2;
         }

         return var2 == var1.backing && !var2.isAir();
      } else {
         return false;
      }
   }

   private static void renderDecal(VertexConsumer var0, Matrix4f var1, Vec3 var2, ClientBloodHitFxHandler.BloodDecal var3) {
      float var4 = fadeAlpha(var3);
      if (!(var4 <= 0.01F)) {
         if (var3.target > var3.size) {
            var3.size = Math.min(var3.target, var3.size + (var3.target - var3.size) * 0.01 + 2.0E-4);
         }

         float var5 = (float)(System.currentTimeMillis() - var3.createdMillis) / 1000.0F;
         int var6 = lightAt(var3.vis, var3.position);
         lit = var3.normal;
         float var7 = Mth.lerp(Mth.clamp(var5 / 45.0F, 0.0F, 1.0F), 0.62F, 0.3F);
         float var8 = 0.014F;
         float var9 = 0.012F;
         double var10 = Math.sqrt(var4);
         if (var3.run > 0.0) {
            double var16 = Math.round(var3.run * (1.0 - Math.exp(-var5 * 0.35)) * 32.0) / 32.0;
            if (!(var16 <= 0.0) && !(var10 < 0.4)) {
               Vec3 var17 = new Vec3(0.0, var16 * 0.5, 0.0);
               quad(var0, var1, var2, var3.position.subtract(var17), var3.basis.tangent.scale(0.03125), var17, var7 * 0.85F, var8, var9, var6, 7);
               quad(
                  var0,
                  var1,
                  var2,
                  var3.position.subtract(0.0, var16, 0.0),
                  var3.basis.tangent.scale(0.0625),
                  new Vec3(0.0, 0.0625, 0.0),
                  var7,
                  var8,
                  var9,
                  var6,
                  6
               );
            }
         } else {
            double var12 = pixels(var3.size * var10);
            if (!(var12 <= 0.0)) {
               Vec3 var14 = var3.basis.tangent.scale(var12);
               Vec3 var15 = var3.basis.bitangent.scale(var12);
               quad(var0, var1, var2, var3.position, var14, var15, var7, var8, var9, var6, var3.cell);
            }
         }
      }
   }

   private static void renderDroplet(VertexConsumer var0, Matrix4f var1, Vec3 var2, ClientBloodHitFxHandler.BloodDroplet var3, float var4) {
      Vec3 var5 = var3.previous.lerp(var3.position, var4);
      Vec3 var6 = var2.subtract(var5);
      if (!(var6.lengthSqr() < 0.01)) {
         var6 = var6.normalize();
         int var7 = lightAt(var3.vis, var5);
         lit = UP;
         float var8 = 0.62F;
         float var9 = 0.014F;
         float var10 = 0.012F;
         double var11 = var3.velocity.length();
         Vec3 var13 = var11 > 1.0E-4 ? var3.velocity.scale(1.0 / var11) : new Vec3(0.0, -1.0, 0.0);
         Vec3 var14 = var13.cross(var6);
         if (var14.lengthSqr() < 1.0E-4) {
            var14 = var6.cross(new Vec3(0.3, 1.0, 0.2));
         }

         var14 = var14.normalize();
         Vec3 var15 = var6.cross(var14).normalize();
         double var16 = var3.size * 0.36;
         quad(var0, var1, var2, var5, var15.scale(var16 * (1.4 + Math.min(2.2, var11 * 9.0))), var14.scale(var16 * 1.3), var8, var9, var10, var7, 6);
         ClientBloodHitFxHandler.BloodDroplet var18 = var3.next;
         if (var18 != null && !var18.done) {
            Vec3 var19 = var18.previous.lerp(var18.position, var4).subtract(var5).scale(0.5);
            double var20 = var19.length() * 2.0;
            Vec3 var22 = var19.cross(var6);
            if (var20 > 0.02 && var20 < 0.34 && var22.lengthSqr() > 1.0E-8) {
               double var23 = var16 * 0.5 * (1.0 - var20 / 0.34 * 0.85);
               quad(var0, var1, var2, var5.add(var19), var19, var22.normalize().scale(var23), var8, var9, var10, var7, 7);
            }
         }
      }
   }

   private static void quad(
      VertexConsumer var0, Matrix4f var1, Vec3 var2, Vec3 var3, Vec3 var4, Vec3 var5, float var6, float var7, float var8, int var9, int var10
   ) {
      float var11 = var10 % 4 * 0.25F + 0.004F;
      float var12 = var11 + 0.242F;
      float var13 = var10 / 4 * 0.5F + 0.008F;
      float var14 = var13 + 0.484F;
      Vec3 var15 = var3.subtract(var2);
      vertex(var0, var1, var15.subtract(var4).subtract(var5), var6, var7, var8, var9, var11, var14);
      vertex(var0, var1, var15.add(var4).subtract(var5), var6, var7, var8, var9, var12, var14);
      vertex(var0, var1, var15.add(var4).add(var5), var6, var7, var8, var9, var12, var13);
      vertex(var0, var1, var15.subtract(var4).add(var5), var6, var7, var8, var9, var11, var13);
   }

   private static int lightAt(long[] var0, Vec3 var1) {
      long var2 = System.currentTimeMillis();
      ClientLevel var4 = Minecraft.getInstance().level;
      if (var2 - var0[0] >= 300L && var4 != null) {
         var0[0] = var2;
         var0[1] = LevelRenderer.getLightColor(var4, BlockPos.containing(var1));
      }

      return (int)var0[1];
   }

   private static float fadeAlpha(ClientBloodHitFxHandler.BloodDecal var0) {
      double var1 = Math.max(50.0, (double)bloodLifetimeMillis());
      double var3 = System.currentTimeMillis() - var0.createdMillis;
      double var5 = Math.max(0.0, Math.min(1.0, var3 / var1));
      if (var5 <= 0.12) {
         return 1.0F;
      } else {
         double var7 = (var5 - 0.12) / 0.88;
         return (float)Math.max(0.0, Math.pow(1.0 - var7, 1.18));
      }
   }

   private static void vertex(VertexConsumer var0, Matrix4f var1, Vec3 var2, float var3, float var4, float var5, int var6, float var7, float var8) {
      var0.vertex(var1, (float)var2.x, (float)var2.y, (float)var2.z)
         .color(var3, var4, var5, 1.0F)
         .uv(var7, var8)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(var6)
         .normal(normalMatrix, (float)lit.x, (float)lit.y, (float)lit.z)
         .endVertex();
   }

   private static double bloodAmountScale(ClientLevel var0, Vec3 var1, BloodHitFxPacket var2) {
      double var3 = (Double)BallisticBlockConfig.BLOOD_MIST_INTENSITY.get() * (Double)BallisticBlockConfig.BLOOD_DENSITY.get() * var2.armorReduction();
      if (var2.damageAmount() > 0.0F) {
         var3 *= Mth.clamp(var2.damageAmount() / 6.0, 0.45, 2.35);
      }

      if (isIndoor(var0, var1)) {
         var3 *= 1.14;
      }

      if (var2.highCaliber()) {
         var3 *= 1.35;
      }

      if (var2.shotgun()) {
         var3 *= 1.45;
      }

      if (var2.helmetHit()) {
         var3 *= 0.82;
      }

      if (var2.armored() && !var2.armorPiercing()) {
         var3 *= 0.72;
      }

      return Math.max(0.0, var3);
   }

   private static int reserveParticles(int var0) {
      if (var0 <= 0) {
         return 0;
      } else {
         long var1 = System.currentTimeMillis() / 1000L;
         if (var1 != particleLimiterSecond) {
            particleLimiterSecond = var1;
            particlesThisSecond = 0;
         }

         int var3 = Math.max(0, 180 - particlesThisSecond);
         int var4 = Math.min(var0, var3);
         particlesThisSecond += var4;
         return var4;
      }
   }

   private static boolean isIndoor(ClientLevel var0, Vec3 var1) {
      BlockPos var2 = BlockPos.containing(var1);
      return var0.hasChunkAt(var2) && !var0.canSeeSky(var2);
   }

   private static Vec3 randomSpread(RandomSource var0, double var1) {
      return new Vec3((var0.nextDouble() - 0.5) * var1, (var0.nextDouble() - 0.5) * var1, (var0.nextDouble() - 0.5) * var1);
   }

   private static Vec3 randomSurfaceOffset(RandomSource var0, ClientBloodHitFxHandler.Basis var1, double var2) {
      return var1.tangent.scale((var0.nextDouble() - 0.5) * var2).add(var1.bitangent.scale((var0.nextDouble() - 0.5) * var2));
   }

   private static BlockPos backingBlockPos(Vec3 var0, Vec3 var1) {
      return BlockPos.containing(var0.subtract(var1.scale(0.03)));
   }

   private record Basis(Vec3 tangent, Vec3 bitangent) {
      static ClientBloodHitFxHandler.Basis fromNormal(Vec3 var0) {
         Vec3 var1 = Math.abs(var0.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
         Vec3 var2 = var1.cross(var0).normalize();
         Vec3 var3 = var0.cross(var2).normalize();
         return new ClientBloodHitFxHandler.Basis(var2, var3);
      }

      ClientBloodHitFxHandler.Basis rotated(float var1) {
         double var2 = Math.cos(var1);
         double var4 = Math.sin(var1);
         Vec3 var6 = this.tangent.scale(var2).add(this.bitangent.scale(var4));
         Vec3 var7 = this.bitangent.scale(var2).subtract(this.tangent.scale(var4));
         return new ClientBloodHitFxHandler.Basis(var6, var7);
      }
   }

   private static final class BloodDecal {
      private final Vec3 position;
      private final BlockPos backingPos;
      private final Vec3 normal;
      private final ClientBloodHitFxHandler.Basis basis;
      private final int cell;
      private final double stretch;
      private final long createdMillis;
      private final double run;
      private double size;
      private double target;
      private final long[] vis = new long[2];
      private BlockState backing;

      private BloodDecal(Vec3 var1, BlockPos var2, Vec3 var3, ClientBloodHitFxHandler.Basis var4, int var5, double var6, double var8, long var10, double var12) {
         this.position = var1;
         this.backingPos = var2;
         this.normal = var3;
         this.basis = var4;
         this.cell = var5;
         this.size = var6;
         this.target = var6;
         this.stretch = var8;
         this.createdMillis = var10;
         this.run = var12;
      }
   }

   private static final class BloodDroplet {
      private Vec3 position;
      private Vec3 velocity;
      private final double size;
      private int ageTicks;
      private final int lifetimeTicks;
      private final boolean highCaliber;
      private final boolean shotgun;
      private final long[] vis;
      private Vec3 previous;
      private ClientBloodHitFxHandler.BloodDroplet next;
      private boolean done;

      private BloodDroplet(Vec3 var1, Vec3 var2, double var3, int var5, int var6, boolean var7, boolean var8) {
         this(var1, var2, var3, var5, var6, var7, var8, new long[2]);
      }

      private BloodDroplet(Vec3 var1, Vec3 var2, double var3, int var5, int var6, boolean var7, boolean var8, long[] var9) {
         this.vis = var9;
         this.previous = var1;
         this.position = var1;
         this.velocity = var2;
         this.size = var3;
         this.ageTicks = var5;
         this.lifetimeTicks = var6;
         this.highCaliber = var7;
         this.shotgun = var8;
      }
   }

   private static final class Wound {
      private Vec3 offset = Vec3.ZERO;
      private int left;
      private int total = 1;
   }
}
