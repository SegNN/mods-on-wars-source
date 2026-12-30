package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.FLPVSoundEvents;
import com.flpv.compat.MtsProjectileCompat;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.explosives.Explosives;
import com.flpv.explosives.entity.ShrapnelEntity;
import com.flpv.explosives.network.ExplosivesChannel;
import com.flpv.explosives.network.GrenadeExplosionS2CPacket;
import com.flpv.industry.FLPVIndustry;
import com.flpv.network.FLPVAirstrikeFxPacket;
import com.flpv.network.FLPVConcussionPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.server.combat.FLPVBlastZones;
import com.flpv.vehicledmg.VehicleBlastPolicy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;
import net.minecraftforge.registries.ForgeRegistries;

public final class FLPVAirstrikeBlast {
   private static final double CORE_RADIUS = 14.0;
   private static final double SATELLITE_RADIUS = 9.0;
   private static final int SATELLITES = 6;
   private static final double SATELLITE_SPREAD = 10.0;
   public static final float LETHAL_RADIUS = 30.0F;
   public static final float DAMAGE_RADIUS = 64.0F;
   public static final float CONCUSSION_RADIUS = 140.0F;
   private static final double CONCUSSION_RADIUS_SQ = 19600.0;
   private static final double DAMAGE_RADIUS_SQ = 4096.0;
   public static final float WINDOW_RADIUS = 52.0F;
   private static final int WINDOW_HEIGHT_RANGE = 36;
   private static final float BASE_DAMAGE = 600.0F;
   private static final int MAX_WINDOWS = 12000;
   private static final int MAX_CRATER_BLOCKS = 24000;
   private static final int CRATER_BATCH = 300;
   private static final int WINDOW_BATCH = 300;
   private static final int BREAK_EVENT_EVERY = 80;
   private static final int WINDOW_EVENT_EVERY = 40;
   private static final int WINDOW_START_DELAY = 1;
   private static final int CRATER_START_DELAY = 1;
   private static final int FX_BUDGET_PER_TICK = 130;
   private static final int FX_CHUNK = 18;
   private static final List<FLPVAirstrikeBlast.BreakJob> BREAK_JOBS = new ArrayList<>();
   private static final List<FLPVAirstrikeBlast.ServerFxJob> FX_JOBS = new ArrayList<>();
   private static final int FLASH_TICKS = 16;
   private static final Set<Long> FLASH_POSITIONS = new HashSet<>();
   private static final List<FLPVAirstrikeBlast.FlashJob> FLASH_JOBS = new ArrayList<>();
   private static final ResourceLocation RES_DEAFENED = new ResourceLocation("lrtactical", "deafened");
   private static final ResourceLocation RES_BLIND = new ResourceLocation("lrtactical", "blind");
   private static final ResourceLocation RES_BLINDED = new ResourceLocation("lrtactical", "blinded");
   private static MobEffect cachedDeafEffect = null;
   private static MobEffect cachedBlindEffect = null;
   private static boolean checkedTacticalEffects = false;

   private FLPVAirstrikeBlast() {
   }

   public static void detonate(ServerLevel var0, Vec3 var1, FLPVTeam var2, Entity var3, ServerPlayer var4) {
      if (!FLPVExplosions.off()) {
         playImpactSound(var0, var1);
         scheduleFlash(var0, var1);

         try {
            ExplosivesChannel.CHANNEL
               .send(
                  PacketDistributor.NEAR.with(TargetPoint.p(var1.x, var1.y, var1.z, 500.0, var0.dimension())),
                  new GrenadeExplosionS2CPacket(var1.x, var1.y, var1.z, (byte)2)
               );
         } catch (Throwable var10) {
         }

         try {
            FLPVServerEvents.triggerExplosionSuppression(var0, var1, 140.0, 12.0F);
         } catch (Throwable var9) {
         }

         FLPVNetwork.CHANNEL
            .send(PacketDistributor.DIMENSION.with(var0::dimension), new FLPVAirstrikeFxPacket(var1.x, var1.y, var1.z, 14.0F));
         damageEntities(var0, var1, var2, var3, var4);
         spawnShrapnel(var0, var1, var3, var4);
         boolean var5 = VehicleBlastPolicy.terrainProtectedAt(var0, var1.x, var1.y, var1.z);
         int var6 = var5 ? 0 : scheduleCrater(var0, var1);
         int var7 = var5 ? 0 : scheduleWindows(var0, var1);
         Object var8 = var4 != null ? var4 : var3;
         if (var8 != null) {
            MtsProjectileCompat.attackMultipartGrenadeBlast((Entity)var8, var4, var1, 30.0, 400.0F);
         }

         FLPV.LOGGER
            .info(
               "[Airstrike] Подрыв в X={} Y={} Z={}: снесено блоков {}, стёкол {}",
               new Object[]{(int)var1.x, (int)var1.y, (int)var1.z, var6, var7}
            );
      }
   }

   public static void tick(MinecraftServer var0) {
      int var1 = var0.getTickCount();
      if (!FX_JOBS.isEmpty()) {
         int var2 = 130;
         Iterator var3 = FX_JOBS.iterator();

         while (var3.hasNext() && var2 > 0) {
            FLPVAirstrikeBlast.ServerFxJob var4 = (FLPVAirstrikeBlast.ServerFxJob)var3.next();
            if (var4.level.getServer() != var0) {
               var3.remove();
            } else {
               var3.remove();
               var4.send();
               var2 -= var4.count;
            }
         }
      }

      if (!BREAK_JOBS.isEmpty()) {
         Iterator var5 = BREAK_JOBS.iterator();

         while (var5.hasNext()) {
            FLPVAirstrikeBlast.BreakJob var6 = (FLPVAirstrikeBlast.BreakJob)var5.next();
            if (var6.level.getServer() != var0) {
               var5.remove();
            } else if (var6.delayTicks > 0) {
               var6.delayTicks--;
            } else {
               if (!var6.started) {
                  var6.started = true;
                  var6.level
                     .playSound(
                        null, var6.centerX, var6.centerY, var6.centerZ, (SoundEvent)FLPVSoundEvents.AIRSTRIKE_DEBRIS.get(), SoundSource.BLOCKS, 10.0F, 1.0F
                     );
               }

               if (var6.breakBatch()) {
                  var5.remove();
               }
            }
         }

         if (!FLASH_JOBS.isEmpty()) {
            Iterator var7 = FLASH_JOBS.iterator();

            while (var7.hasNext()) {
               FLPVAirstrikeBlast.FlashJob var8 = (FLPVAirstrikeBlast.FlashJob)var7.next();
               if (var8.level.getServer() != var0) {
                  var7.remove();
                  FLASH_POSITIONS.remove(var8.pos.asLong());
               } else if (var1 >= var8.removeTick) {
                  var7.remove();
                  FLASH_POSITIONS.remove(var8.pos.asLong());
                  var8.level.setBlock(var8.pos, Blocks.AIR.defaultBlockState(), 2);
               }
            }
         }
      }
   }

   private static void playImpactSound(ServerLevel var0, Vec3 var1) {
      var0.playSound(null, var1.x, var1.y, var1.z, (SoundEvent)FLPVSoundEvents.AIRSTRIKE_BOOM_MAIN.get(), SoundSource.PLAYERS, 16.0F, 1.0F);
      var0.playSound(
         null, var1.x, var1.y, var1.z, (SoundEvent)FLPVSoundEvents.AIRSTRIKE_BOOM_DISTANT.get(), SoundSource.PLAYERS, 32.0F, 0.85F
      );
   }

   private static void scheduleFlash(ServerLevel var0, Vec3 var1) {
      int var2 = var0.getServer().getTickCount();
      addFlashBlock(var0, var2, BlockPos.containing(var1.x, var1.y + 2.0, var1.z));
      addFlashBlock(var0, var2, BlockPos.containing(var1.x, var1.y + 9.0, var1.z));
      addFlashBlock(var0, var2, BlockPos.containing(var1.x, var1.y + 16.0, var1.z));
      addFlashBlock(var0, var2, BlockPos.containing(var1.x, var1.y + 26.0, var1.z));
   }

   private static void addFlashBlock(ServerLevel var0, int var1, BlockPos var2) {
      if (var0.isLoaded(var2)) {
         var0.setBlock(var2, (BlockState)Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15), 2);
         FLASH_POSITIONS.add(var2.asLong());
         FLASH_JOBS.add(new FLPVAirstrikeBlast.FlashJob(var0, var2, var1 + 16));
      }
   }

   private static void resolveTacticalEffects() {
      if (!checkedTacticalEffects) {
         checkedTacticalEffects = true;

         try {
            cachedDeafEffect = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(RES_DEAFENED);
            cachedBlindEffect = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(RES_BLIND);
            if (cachedBlindEffect == null) {
               cachedBlindEffect = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(RES_BLINDED);
            }
         } catch (Throwable var1) {
         }
      }
   }

   private static void damageEntities(ServerLevel var0, Vec3 var1, FLPVTeam var2, Entity var3, ServerPlayer var4) {
      MtsProjectileCompat.attackMultipartAirstrikeBlast(var0, var1, 64.0, 2400.0F, (Entity)(var4 != null ? var4 : var3));
      AABB var5 = new AABB(var1, var1).inflate(140.0);
      List<Entity> var6 = var0.getEntities(var3, var5, var0x -> var0x.isAlive());
      resolveTacticalEffects();

      for (Entity var8 : var6) {
         double var9 = var8.getX() - var1.x;
         double var11 = var8.getY() + var8.getEyeHeight() * 0.5 - var1.y;
         double var13 = var8.getZ() - var1.z;
         double var15 = var9 * var9 + var11 * var11 + var13 * var13;
         if (!(var15 > 19600.0)) {
            double var17 = Math.sqrt(var15);
            if (var15 <= 4096.0 && !var8.ignoreExplosion() && !MtsProjectileCompat.isExplosionShieldedByVehicle(var1, var8)) {
               boolean var19 = var8 instanceof ServerPlayer var20 && isProtectedFriendly(var20, var2)
                  || FLPVBlastZones.inBase(var8) && FLPVBlastZones.isVehicle(var8);
               if (!var19) {
                  float var26;
                  if (var17 <= 30.0) {
                     var26 = 600.0F;
                  } else {
                     float var21 = (float)((var17 - 30.0) / 34.0);
                     var26 = 600.0F * (1.0F - var21);
                  }

                  if (var17 > 30.0 && !hasLineOfSight(var0, var1, var8)) {
                     var26 *= 0.25F;
                  }

                  if (var26 > 0.0F) {
                     var8.invulnerableTime = 0;
                     if (!var8.hurt(var0.damageSources().explosion(var3, var4), var26)) {
                        var8.hurt(var0.damageSources().generic(), var26);
                     }
                  }
               }
            }

            if (var8 instanceof LivingEntity var25 && var25.isAlive()) {
               float var27 = (float)Math.max(0.0, 1.0 - var17 / 140.0);
               if (var27 > 0.001F) {
                  if (cachedDeafEffect != null) {
                     int var28 = Math.round(var27 * 300.0F);
                     if (var28 > 0) {
                        var25.addEffect(new MobEffectInstance(cachedDeafEffect, var28, 0, false, false));
                     }
                  }

                  if (cachedBlindEffect != null && var17 <= 45.0) {
                     int var29 = Math.round((1.0F - (float)(var17 / 45.0)) * 160.0F);
                     if (var29 > 0) {
                        var25.addEffect(new MobEffectInstance(cachedBlindEffect, var29, 0, false, false));
                     }
                  }

                  int var30 = Math.round(60.0F + var27 * 220.0F);
                  int var22 = var27 > 0.65F ? 2 : (var27 > 0.3F ? 1 : 0);
                  var25.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, var30, var22, false, false));
                  int var23 = Math.round(80.0F + var27 * 240.0F);
                  var25.addEffect(new MobEffectInstance(MobEffects.CONFUSION, var23, 0, false, false));
                  if (var25 instanceof ServerPlayer var24) {
                     FLPVNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> var24), new FLPVConcussionPacket(var27));
                  }
               }
            }
         }
      }
   }

   private static boolean isProtectedFriendly(ServerPlayer var0, FLPVTeam var1) {
      if (var1 != null && var1.isPlayable()) {
         return FLPVTeams.teamOf(var0) != var1 ? false : isInsideAnyBase(var0.getX(), var0.getZ());
      } else {
         return false;
      }
   }

   private static boolean hasLineOfSight(ServerLevel var0, Vec3 var1, Entity var2) {
      Vec3 var3 = var2 instanceof LivingEntity var4 ? var4.getEyePosition() : var2.getBoundingBox().getCenter();
      ClipContext var7 = new ClipContext(var1, var3, Block.COLLIDER, Fluid.NONE, var2);
      if (var0.clip(var7).getType() == Type.MISS) {
         return true;
      } else {
         Vec3 var5 = var2.getBoundingBox().getCenter();
         if (var5.distanceToSqr(var3) > 0.04) {
            ClipContext var6 = new ClipContext(var1, var5, Block.COLLIDER, Fluid.NONE, var2);
            return var0.clip(var6).getType() == Type.MISS;
         } else {
            return false;
         }
      }
   }

   private static void spawnShrapnel(ServerLevel var0, Vec3 var1, Entity var2, ServerPlayer var3) {
      short var4 = 140;

      for (int var5 = 0; var5 < var4; var5++) {
         double var6 = (Math.PI * 2) * var0.random.nextDouble();
         double var8 = Math.acos(2.0 * var0.random.nextDouble() - 1.0);
         double var10 = Math.sin(var8) * Math.cos(var6);
         double var12 = Math.sin(var8) * Math.sin(var6);
         double var14 = Math.cos(var8);
         ShrapnelEntity var16 = new ShrapnelEntity(
            (EntityType<? extends ThrowableItemProjectile>)Explosives.SHRAPNEL_ENTITY.get(), var1.x, var1.y + 0.5, var1.z, var0
         );
         Object var17 = var3 != null ? var3 : (var2 instanceof LivingEntity var18 ? var18 : null);
         if (var17 != null) {
            var16.setOwner((Entity)var17);
         }

         var16.setDamage(24.0F);
         var16.setMaxDamage(15.0F);
         var16.setMaxRange(85.0);
         var16.setStartPos(var1);
         float var19 = 2.0F + var0.random.nextFloat() * 4.5F;
         var16.shoot(var10, var12, var14, var19, 3.0F);
         var0.addFreshEntity(var16);
      }
   }

   private static int scheduleCrater(ServerLevel var0, Vec3 var1) {
      HashSet<Long> var2 = new HashSet<>();
      ArrayList<double[]> var3 = new ArrayList<>();
      var3.add(new double[]{var1.x, var1.y, var1.z, 14.0});

      for (int var4 = 0; var4 < 6; var4++) {
         double var5 = (Math.PI * 2) * var4 / 6.0 + var0.random.nextDouble() * 0.5;
         double var7 = 10.0 * (0.55 + var0.random.nextDouble() * 0.45);
         var3.add(
            new double[]{
               var1.x + Math.cos(var5) * var7, var1.y + (var0.random.nextDouble() - 0.35) * 2.5, var1.z + Math.sin(var5) * var7, 9.0
            }
         );
      }

      ArrayList var20 = new ArrayList();
      MutableBlockPos var21 = new MutableBlockPos();
      String var6 = var0.dimension().location().toString();
      List var22 = FLPVIndustry.zonesOf(var6);
      if (var22.isEmpty()) {
         return 0;
      } else {
         for (double[] var9 : var3) {
            int var10 = (int)Math.ceil(var9[3]);
            BlockPos var11 = BlockPos.containing(var9[0], var9[1], var9[2]);

            for (int var12 = -var10; var12 <= var10; var12++) {
               for (int var13 = -var10; var13 <= var10; var13++) {
                  for (int var14 = -var10; var14 <= var10 && var20.size() < 24000; var14++) {
                     double var15 = Math.sqrt(var12 * var12 + var13 * var13 + var14 * var14);
                     double var17 = var9[3] * (0.75 + var0.random.nextDouble() * 0.35);
                     if (!(var15 > var17)) {
                        var21.set(var11.getX() + var12, var11.getY() + var13, var11.getZ() + var14);
                        if (var2.add(var21.asLong()) && var0.isLoaded(var21)) {
                           BlockState var19 = var0.getBlockState(var21);
                           if (!var19.isAir() && !(var19.getBlock().getExplosionResistance() >= 1000.0F) && FLPVIndustry.blastBreaks(var22, var6, var21)) {
                              var20.add(var21.asLong());
                           }
                        }
                     }
                  }
               }
            }
         }

         if (!var20.isEmpty()) {
            BREAK_JOBS.add(new FLPVAirstrikeBlast.BreakJob(var0, var1, var20, true));
         }

         return var20.size();
      }
   }

   private static int scheduleWindows(ServerLevel var0, Vec3 var1) {
      int var2 = (int)Math.ceil(52.0);
      double var3 = 2704.0;
      BlockPos var5 = BlockPos.containing(var1);
      MutableBlockPos var6 = new MutableBlockPos();
      ArrayList var7 = new ArrayList();
      String var8 = var0.dimension().location().toString();
      List var9 = FLPVIndustry.zonesOf(var8);
      if (var9.isEmpty()) {
         return 0;
      } else {
         for (int var10 = -var2; var10 <= var2 && var7.size() < 12000; var10++) {
            for (int var11 = -var2; var11 <= var2 && var7.size() < 12000; var11++) {
               double var12 = var10 * var10 + var11 * var11;
               if (!(var12 > var3)) {
                  var6.set(var5.getX() + var10, var5.getY(), var5.getZ() + var11);
                  if (var0.isLoaded(var6)) {
                     for (int var14 = -36; var14 <= 36 && var7.size() < 12000; var14++) {
                        if (!(var12 + var14 * var14 > var3)) {
                           var6.set(var5.getX() + var10, var5.getY() + var14, var5.getZ() + var11);
                           BlockState var15 = var0.getBlockState(var6);
                           if (!var15.isAir()
                              && (
                                 var15.is(net.minecraftforge.common.Tags.Blocks.GLASS)
                                    || var15.is(net.minecraftforge.common.Tags.Blocks.GLASS_PANES)
                              )
                              && FLPVIndustry.blastBreaks(var9, var8, var6)) {
                              var7.add(var6.asLong());
                           }
                        }
                     }
                  }
               }
            }
         }

         if (!var7.isEmpty()) {
            BREAK_JOBS.add(new FLPVAirstrikeBlast.BreakJob(var0, var1, var7, false));
         }

         return var7.size();
      }
   }

   private static boolean isInsideAnyBase(double var0, double var2) {
      for (MapBase var5 : FLPVBases.all()) {
         if (var0 >= var5.minX() && var0 <= var5.maxX() && var2 >= var5.minZ() && var2 <= var5.maxZ()) {
            return true;
         }
      }

      return false;
   }

   private static final class BreakJob {
      private final ServerLevel level;
      private final double centerX;
      private final double centerY;
      private final double centerZ;
      private final List<Long> positions;
      private final boolean crater;
      private final int batch;
      private final MutableBlockPos cursor = new MutableBlockPos();
      private final BlockState air = Blocks.AIR.defaultBlockState();
      private int delayTicks;
      private int index;
      private int broken;
      private boolean started;

      private BreakJob(ServerLevel var1, Vec3 var2, List<Long> var3, boolean var4) {
         this.level = var1;
         this.centerX = var2.x;
         this.centerY = var2.y;
         this.centerZ = var2.z;
         this.positions = var3;
         this.crater = var4;
         this.batch = var4 ? 300 : 300;
         this.delayTicks = var4 ? 1 : 1;
      }

      private boolean breakBatch() {
         int var1 = 0;

         while (this.index < this.positions.size() && var1 < this.batch) {
            long var2 = this.positions.get(this.index++);
            int var4 = BlockPos.getX(var2);
            int var5 = BlockPos.getY(var2);
            int var6 = BlockPos.getZ(var2);
            this.cursor.set(var4, var5, var6);
            if (this.level.isLoaded(this.cursor) && !FLPVAirstrikeBlast.FLASH_POSITIONS.contains(var2)) {
               BlockState var7 = this.level.getBlockState(this.cursor);
               if (!var7.isAir() && !FLPVAirstrikeBlast.isInsideAnyBase((double)var4, (double)var6)) {
                  if (this.crater) {
                     if (var7.getBlock().getExplosionResistance() >= 1000.0F) {
                        continue;
                     }

                     if (this.broken % 80 == 0) {
                        this.level.levelEvent(2001, this.cursor, net.minecraft.world.level.block.Block.getId(var7));
                     }

                     this.level.setBlock(this.cursor, this.air, 2);
                     this.broken++;
                  } else {
                     if (!var7.is(net.minecraftforge.common.Tags.Blocks.GLASS) && !var7.is(net.minecraftforge.common.Tags.Blocks.GLASS_PANES)) {
                        continue;
                     }

                     if (this.broken % 40 == 0) {
                        this.level.levelEvent(2001, this.cursor, net.minecraft.world.level.block.Block.getId(var7));
                     }

                     this.level.setBlock(this.cursor, this.air, 2);
                     this.broken++;
                  }

                  var1++;
               }
            }
         }

         return this.index >= this.positions.size();
      }
   }

   private static final class FlashJob {
      private final ServerLevel level;
      private final BlockPos pos;
      private final int removeTick;

      private FlashJob(ServerLevel var1, BlockPos var2, int var3) {
         this.level = var1;
         this.pos = var2;
         this.removeTick = var3;
      }
   }

   private static final class ServerFxJob {
      private final ServerLevel level;
      private final ParticleOptions type;
      private final double x;
      private final double y;
      private final double z;
      private final int count;
      private final double dx;
      private final double dy;
      private final double dz;
      private final double speed;

      private ServerFxJob(
         ServerLevel var1, ParticleOptions var2, double var3, double var5, double var7, int var9, double var10, double var12, double var14, double var16
      ) {
         this.level = var1;
         this.type = var2;
         this.x = var3;
         this.y = var5;
         this.z = var7;
         this.count = var9;
         this.dx = var10;
         this.dy = var12;
         this.dz = var14;
         this.speed = var16;
      }

      private void send() {
         for (ServerPlayer var2 : this.level.players()) {
            if (var2.distanceToSqr(this.x, this.y, this.z) <= 160000.0) {
               this.level.sendParticles(var2, this.type, true, this.x, this.y, this.z, this.count, this.dx, this.dy, this.dz, this.speed);
            }
         }
      }
   }
}
