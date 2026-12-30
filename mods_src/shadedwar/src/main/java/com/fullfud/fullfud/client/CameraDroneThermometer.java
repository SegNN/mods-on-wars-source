package com.fullfud.fullfud.client;

import com.fullfud.fullfud.common.entity.CameraDroneEntity;
import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class CameraDroneThermometer {
   private static final double RANGE = 600.0;
   private static final double AIR_LOSS_PER_BLOCK = 4.0E-4;

   private CameraDroneThermometer() {
   }

   static float measure(CameraDroneEntity drone, Vec3 from, Vec3 direction) {
      Level level = drone.level();
      Vec3 to = from.add(direction.scale(600.0));
      BlockHitResult blockHit = level.clip(new ClipContext(from, to, Block.OUTLINE, Fluid.ANY, drone));
      Vec3 end = blockHit.getType() == Type.MISS ? to : blockHit.getLocation();
      EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
         level, drone, from, end, new AABB(from, end).inflate(1.0), entity -> !entity.isSpectator() && entity != drone
      );
      float air = air(level, BlockPos.containing(from));
      float surface;
      double distance;
      if (entityHit != null) {
         surface = entityTemperature(entityHit.getEntity(), entityHit.getLocation(), level);
         distance = from.distanceTo(entityHit.getLocation());
      } else {
         if (blockHit.getType() == Type.MISS) {
            return sky(level, from, direction) + sensorNoise(level);
         }

         BlockPos pos = blockHit.getBlockPos();
         surface = blockTemperature(level, pos, level.getBlockState(pos));
         distance = from.distanceTo(blockHit.getLocation());
      }

      double transmitted = Math.exp(-4.0E-4 * distance);
      return (float)(air + (surface - air) * transmitted) + sensorNoise(level);
   }

   static float air(Level level, BlockPos pos) {
      float biome = ((Biome)level.getBiome(pos).value()).getBaseTemperature();
      double base = biome <= 0.8F ? -8.0 + 32.0 * biome : 17.6 + (biome - 0.8) * 12.0;
      double lapse = -(pos.getY() - level.getSeaLevel()) * 0.0065;
      double day = level.getDayTime() % 24000L / 24000.0;
      double diurnal = (3.5 + 3.5 * (1.0 - downfall(level, pos))) * Math.cos((Math.PI * 2) * (day - 0.333));
      double rain = level.isRaining() ? -3.0 : 0.0;
      return (float)(base + lapse + diurnal + rain);
   }

   private static double downfall(Level level, BlockPos pos) {
      return Mth.clamp(((Biome)level.getBiome(pos).value()).getModifiedClimateSettings().downfall(), 0.0F, 1.0F);
   }

   private static double climate(Level level, BlockPos pos) {
      float temperature = ((Biome)level.getBiome(pos).value()).getBaseTemperature();
      return 0.7 + 0.6 * (1.0 - downfall(level, pos)) + 0.25 * Mth.clamp(temperature - 0.8, 0.0, 1.2);
   }

   private static double sun(Level level) {
      double day = level.getDayTime() % 24000L / 24000.0;
      double height = Math.sin((Math.PI * 2) * day);
      return Math.max(0.0, height) * (level.isRaining() ? 0.15 : (level.isThundering() ? 0.05 : 1.0));
   }

   private static float sky(Level level, Vec3 from, Vec3 direction) {
      float air = air(level, BlockPos.containing(from));
      if (level.isRaining()) {
         return air - 4.0F - (float)Math.max(0.0, direction.y) * 4.0F;
      } else {
         double elevation = Math.max(0.0, direction.y);
         return (float)(air - 18.0 - 30.0 * Math.sqrt(elevation));
      }
   }

   private static float entityTemperature(Entity entity, Vec3 hit, Level level) {
      float air = air(level, entity.blockPosition());
      float spread = (unit(entity.getId(), 7) - 0.5F) * 0.8F;
      if (entity instanceof FpvDroneEntity) {
         return air + 24.0F + spread * 6.0F;
      } else if (entity instanceof CameraDroneEntity drone) {
         return air + (drone.isFlying() ? 14.0F : 4.0F) + spread * 3.0F;
      } else if (entity.isOnFire()) {
         return 380.0F + spread * 40.0F;
      } else {
         double up = (hit.y - entity.getY()) / Math.max(0.1, (double)entity.getBbHeight());
         boolean head = up > 0.78;
         if (entity instanceof Player player) {
            if (head) {
               return (player.getItemBySlot(EquipmentSlot.HEAD).isEmpty() ? 34.6F : 30.0F) + spread;
            } else {
               int armour = 0;

               for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                  if (!player.getItemBySlot(slot).isEmpty()) {
                     armour++;
                  }
               }

               float clothed = Mth.lerp(0.25F, 33.0F, air);
               return Mth.lerp(armour / 4.0F, clothed, Mth.lerp(0.55F, 33.0F, air)) + spread;
            }
         } else if (!(entity instanceof AbstractVillager) && !(entity instanceof AbstractIllager)) {
            if (entity instanceof LivingEntity living) {
               if (living.getMobType() == MobType.UNDEAD) {
                  return air + 0.6F + spread;
               } else if (entity.fireImmune()) {
                  return 240.0F + spread * 30.0F;
               } else if (entity instanceof IronGolem) {
                  return air + (float)sun(level) * 9.0F + spread;
               } else if (entity instanceof SnowGolem) {
                  return Math.min(air, -1.5F) + spread;
               } else if (entity instanceof Creeper) {
                  return air + 1.4F + spread;
               } else {
                  return entity instanceof Sheep sheep && !sheep.isSheared()
                     ? (head ? 33.5F : air + 5.5F) + spread
                     : (head ? 35.5F : Mth.lerp(0.62F, air, 38.5F)) + spread;
               }
            } else {
               return air + spread;
            }
         } else {
            return (head ? 34.2F : Mth.lerp(0.25F, 33.0F, air)) + spread;
         }
      }
   }

   private static float blockTemperature(Level level, BlockPos pos, BlockState state) {
      float spread = (unit(pos.hashCode(), 3) - 0.5F) * 1.2F;
      if (state.getFluidState().is(Fluids.LAVA) || state.getFluidState().is(Fluids.FLOWING_LAVA)) {
         return 1000.0F + spread * 40.0F;
      } else if (!state.is(BlockTags.FIRE) && (!(state.getBlock() instanceof CampfireBlock) || !(Boolean)state.getValue(CampfireBlock.LIT))) {
         if (state.is(Blocks.MAGMA_BLOCK)) {
            return 450.0F + spread * 20.0F;
         } else if (state.getBlock() instanceof AbstractFurnaceBlock && (Boolean)state.getValue(AbstractFurnaceBlock.LIT)) {
            return 155.0F + spread * 10.0F;
         } else {
            int light = state.getLightEmission(level, pos);
            if (light >= 10) {
               return 55.0F + light * 7.5F + spread * 5.0F;
            } else {
               float air = air(level, pos);
               if (!state.getFluidState().isEmpty()) {
                  return air - 3.0F * (float)Math.cos((Math.PI * 2) * (level.getDayTime() % 24000L / 24000.0 - 0.333)) + spread * 0.3F;
               } else if (!state.is(BlockTags.ICE) && !state.is(BlockTags.SNOW)) {
                  boolean open = level.canSeeSky(pos.above());
                  double sun = open ? sun(level) : 0.0;
                  MapColor color = state.getMapColor(level, pos);
                  int rgb = color.col;
                  double luminance = (0.299 * (rgb >> 16 & 0xFF) + 0.587 * (rgb >> 8 & 0xFF) + 0.114 * (rgb & 0xFF)) / 255.0;
                  double absorbed = 1.0 - 0.75 * luminance;
                  double nightCooling = 3.0;
                  double heating;
                  if (state.is(BlockTags.LEAVES)
                     || state.is(Blocks.GRASS_BLOCK)
                     || state.is(BlockTags.FLOWERS)
                     || state.is(BlockTags.CROPS)
                     || state.is(Blocks.GRASS)
                     || state.is(Blocks.TALL_GRASS)) {
                     heating = 4.0;
                  } else if (state.is(BlockTags.SAND)) {
                     heating = 42.0;
                     nightCooling = 4.5;
                  } else if (state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS)) {
                     heating = 12.0;
                  } else if (state.is(BlockTags.DIRT)) {
                     heating = 14.0;
                  } else if (!state.is(BlockTags.BASE_STONE_OVERWORLD)
                     && !state.is(Blocks.COBBLESTONE)
                     && !state.is(Blocks.STONE_BRICKS)
                     && !state.is(Blocks.BRICKS)) {
                     if (state.is(Blocks.IRON_BLOCK)
                        || state.is(Blocks.GOLD_BLOCK)
                        || state.is(BlockTags.RAILS)
                        || state.is(Blocks.IRON_BARS)
                        || state.is(Blocks.COPPER_BLOCK)) {
                        return air - (open && !level.isRaining() ? 14.0F : 3.0F) + spread;
                     }

                     if (state.is(BlockTags.IMPERMEABLE)) {
                        return air - (open && !level.isRaining() ? 9.0F : 2.0F) + spread;
                     }

                     if (state.is(BlockTags.WOOL)) {
                        heating = 10.0;
                     } else {
                        heating = 13.0;
                     }
                  } else {
                     heating = 16.0;
                     nightCooling = 0.5;
                  }

                  double day = level.getDayTime() % 24000L / 24000.0;
                  boolean night = Math.sin((Math.PI * 2) * day) < 0.0;
                  double climate = climate(level, pos);
                  double cooling = open && night && !level.isRaining() ? nightCooling * climate : 0.0;
                  return (float)(air + heating * absorbed * sun * climate - cooling) + spread;
               } else {
                  return Math.min(air, -0.5F) + spread * 0.5F;
               }
            }
         }
      } else {
         return 640.0F + spread * 60.0F;
      }
   }

   private static float sensorNoise(Level level) {
      return (unit((int)(level.getGameTime() / 4L), 11) - 0.5F) * 0.12F;
   }

   private static float unit(int seed, int salt) {
      int value = seed * -1640531527 + salt * -2048144789;
      value ^= value >>> 16;
      value *= 2146121005;
      value ^= value >>> 15;
      value *= -2073254261;
      value ^= value >>> 16;
      return (value >>> 8) * 5.9604645E-8F;
   }
}
