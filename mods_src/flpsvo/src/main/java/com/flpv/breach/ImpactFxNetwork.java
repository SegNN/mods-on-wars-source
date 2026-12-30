package com.flpv.breach;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;
import net.minecraftforge.registries.ForgeRegistries;

final class ImpactFxNetwork {
   private static final double SEND_RADIUS = 48.0;

   private ImpactFxNetwork() {
   }

   static void sendImpact(
      ServerLevel var0, Vec3 var1, Direction var2, BlockState var3, BlockPos var4, boolean var5, boolean var6, boolean var7, boolean var8, boolean var9
   ) {
      sendImpact(var0, var1, var2, var3, var4, var5, var6, var7, var8, var9, false);
   }

   static void sendImpact(
      ServerLevel var0,
      Vec3 var1,
      Direction var2,
      BlockState var3,
      BlockPos var4,
      boolean var5,
      boolean var6,
      boolean var7,
      boolean var8,
      boolean var9,
      boolean var10
   ) {
      if (BreachBudget.allow(var0, 0)) {
         ImpactMaterial var11 = ImpactMaterial.classify(var3);
         boolean var12 = (Boolean)BallisticBlockConfig.ENABLE_IMPACT_SMOKE.get()
            && (!(Boolean)BallisticBlockConfig.IMPACT_SMOKE_ONLY_ON_HARD_BLOCKS.get() || ImpactMaterial.isHardEnoughForSmoke(var0, var4, var3));
         boolean var13 = var11 == ImpactMaterial.WOOD && (Boolean)BallisticBlockConfig.ENABLE_WOOD_SPLINTERS.get();
         boolean var14 = var11 == ImpactMaterial.METAL && (Boolean)BallisticBlockConfig.ENABLE_METAL_SPARKS.get();
         boolean var15 = var11 == ImpactMaterial.GLASS && (Boolean)BallisticBlockConfig.ENABLE_GLASS_SHARDS.get();
         boolean var16 = var11 == ImpactMaterial.WOOD && (Boolean)BallisticBlockConfig.ENABLE_WOOD_IMPACT_SOUND.get()
            || var11 == ImpactMaterial.METAL && (Boolean)BallisticBlockConfig.ENABLE_METAL_RICOCHET_SOUND.get()
            || (Boolean)BallisticBlockConfig.ENABLE_RICOCHET_SOUNDS.get() && (var11 == ImpactMaterial.METAL || var11 == ImpactMaterial.STONE);
         if ((Boolean)BallisticBlockConfig.ENABLE_BULLET_DECALS.get() || var12 || var13 || var14 || var15 || var16) {
            ImpactFxPacket var17 = new ImpactFxPacket(
               var1.x,
               var1.y,
               var1.z,
               var2.getStepX(),
               var2.getStepY(),
               var2.getStepZ(),
               var11.id(),
               isGlassPane(var3),
               var10,
               var5,
               var6,
               var7,
               var8,
               var9
            );
            BreachNetwork.CHANNEL.send(PacketDistributor.NEAR.with(TargetPoint.p(var1.x, var1.y, var1.z, 48.0, var0.dimension())), var17);
         }
      }
   }

   private static boolean isGlassPane(BlockState var0) {
      if (var0.getBlock() instanceof StainedGlassPaneBlock) {
         return true;
      } else {
         ResourceLocation var1 = ForgeRegistries.BLOCKS.getKey(var0.getBlock());
         String var2 = var1 == null ? "" : var1.getPath().toLowerCase(Locale.ROOT);
         return var2.equals("glass_pane") || var2.endsWith("_glass_pane");
      }
   }
}
